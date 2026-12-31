package app.routined

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.*
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

// A completed session keeps its original identity even if its series disappears.
@Serializable @Entity(primaryKeys=["slot","date"])
data class Past(val slot:String,val date:String,val course:String,val from:String,val until:String,
                val zone:String,val room:String,val staff:String,val status:String="Unmarked",val canceled:Boolean=false,
                @ColumnInfo(defaultValue="'[]'") val teacherIds:List<String> = emptyList(),
                @ColumnInfo(defaultValue="0") val attribution:Int=1) {
    fun key()=slot to date
    fun end()=date.asDate().atTime(LocalTime.parse(until)).atZone(ZoneId.of(zone)).toInstant()
    fun unmarked()=!canceled && status=="Unmarked"
}
@Serializable @Entity
data class Memo(@PrimaryKey val id:String=uid(),val course:String,val text:String,val due:String="",val done:Boolean=false) {
    fun trigger(zone:ZoneId):Instant? = if(due.isEmpty() || done) null else LocalDateTime.parse(due).atZone(zone).toInstant()
}
@Serializable data class Study(val rows:List<Past> = emptyList(),val notes:List<Memo> = emptyList(),val through:Long=Long.MIN_VALUE,
    val minimum:Int=60,val carry:Past?=null) {
    fun mark(row:Past,now:Instant):Study {
        require(row.end()<=now) { "This session has not ended yet." }
        return copy(rows=rows.filterNot { it.key()==row.key() }+row)
    }
    fun validate(plan:Plan) {
        require(through==Long.MIN_VALUE || Instant.ofEpochMilli(through).atZone(ZoneOffset.UTC).year in 1..9999) { "Invalid history cutoff" }
        val courses=plan.courses.map { it.id }.toSet()
        val valid=Regex("[a-zA-Z0-9_-]{1,80}")
        require(rows.distinctBy { it.key() }.size==rows.size && notes.distinctBy { it.id }.size==notes.size) { "Duplicate personal records" }
        require(minimum in 1..100) { "Minimum attendance must be 1–100%." }
        val teachers=plan.teachers.map { it.id }.toSet()
        if(carry!=null) require(!carry.canceled && carry.status=="Unmarked" && plan.slots.any { it.id==carry.slot && it.course==carry.course })
        for(r in rows+listOfNotNull(carry)) {
            require(r.attribution==1 || r.attribution==2 && r.teacherIds.isEmpty()) { "Invalid teacher attribution" }
            require(r.teacherIds.distinct()==r.teacherIds && teachers.containsAll(r.teacherIds)) { "Archive teachers referenced by history instead of deleting them." }
            require(r.course in courses && valid.matches(r.slot) && r.status in setOf("Unmarked","Attended","Absent")) { "Invalid attendance record" }
            require(LocalTime.parse(r.from)<LocalTime.parse(r.until) && r.from.length==5 && r.until.length==5)
            r.end()
        }
        for(n in notes) {
            require(n.course in courses && valid.matches(n.id) && n.text.isNotBlank() && n.text.length<=5000) { "Invalid course note" }
            if(n.due.isNotEmpty()) require(n.due.length==16 && LocalDateTime.parse(n.due).year in 1..9999)
        }
    }
}

data class Totals(val held:Int,val attended:Int,val absent:Int,val remaining:Int?) {
    val unmarked get()=held-attended-absent
    val percent get()=if(held==0) null else (attended*100.0/held).roundToInt()
}
typealias RegisterKey=Pair<String,String>
data class Progress(val past:List<Past>,val future:Map<String,Int>?,
    val next:Map<RegisterKey,Pair<String,String>> = emptyMap(),val counts:Map<RegisterKey,Int> = emptyMap()) {
    private val records=past.filterNot { it.canceled }.groupBy { it.course }
    internal var registers:Map<String,List<Register>> = emptyMap()
    fun byTeacher(course:String,teacher:String):Totals {
        val held=records[course].orEmpty().filter { teacher in it.teacherIds }
        return Totals(held.size,held.count { it.status=="Attended" },held.count { it.status=="Absent" },future?.let { counts[course to teacher] ?: 0 })
    }
    fun stats(id:String):Totals {
        val held=records[id].orEmpty()
        return Totals(held.size,held.count { it.status=="Attended" },held.count { it.status=="Absent" },future?.getOrDefault(id,0))
    }
}

// Resolve real dated sessions, not the short reminder horizon. Run on a worker.
internal fun Plan.progress(study:Study,now:Instant,historyOnly:Boolean=false):Progress {
    val s=schedule()
    val today=now.atZone(s.timezone).toLocalDate()
    val last=if(historyOnly) minOf(s.end ?: today,today) else s.end ?: today
    val past=study.rows.associateByTo(linkedMapOf()) { it.key() }
    val remaining=if(s.end==null) null else mutableMapOf<String,Int>()
    val slotsById=slots.associateBy { it.id }
    val next=mutableMapOf<RegisterKey,Pair<String,String>>()
    val counts=mutableMapOf<RegisterKey,Int>()
    fun upcoming(slot:Slot,date:String) {
        val key=slot.id to date
        val ids=study.carry?.takeIf { it.key()==key }?.teacherIds ?: slot.teachers.distinct()
        for(id in ids.ifEmpty { listOf("") }) {
            val k=slot.course to id
            counts[k]=(counts[k] ?: 0)+1
            next.putIfAbsent(k,key)
        }
    }
    val first=if(study.through==Long.MIN_VALUE) s.start else maxOf(s.start,Instant.ofEpochMilli(study.through).atZone(s.timezone).toLocalDate().minusDays(1))
    require(ChronoUnit.DAYS.between(first,last)<=36600) { "Choose a semester of 100 years or less for attendance." }
    var date=first
    while(date<=last && slots.isNotEmpty()) {
        for(event in ScheduleTimeline.onDate(s,date)) {
            val l=event.lesson;val slot=slotsById.getValue(l.slotId)
            if(past.containsKey(slot.id to date.toString())) continue
            val end=event.end.toInstant()
            if(end>now) {
                if(!historyOnly) upcoming(slot,date.toString())
                if(remaining!=null) remaining[slot.course]=(remaining[slot.course] ?: 0)+1
            } else if(end.toEpochMilli()>study.through) {
                val row=study.carry?.takeIf { it.slot==slot.id && it.date==date.toString() } ?: slot.snapshot(event)
                past[row.key()]=row
                require(past.size<=30000) { "Attendance history too large. Check semester dates." }
            }
        }
        date=date.plusDays(1)
    }
    if(!historyOnly && s.end==null) {
        // Upcoming covers every weekly slot past the last continuous exception.
        // Dated extras can occur much later, including for a different teacher.
        val days=ScheduleTimeline.upcoming(s,now).map { it.start.toLocalDate() }.toSet()+s.overrides.keys
        for(d in days.sorted()) if(d>today) for(e in ScheduleTimeline.onDate(s,d)) {
            if((e.lesson.slotId to d.toString()) !in past) upcoming(slotsById.getValue(e.lesson.slotId),d.toString())
        }
    }
    return Progress(past.values.filter { it.end()<=now }.sortedWith(compareBy({it.date},{it.from})),remaining,next,counts).also {
        if(!historyOnly) it.registers=it.index(this,study.minimum)
    }
}

// Editing a weekly time after today's class must not trigger a second reminder.
internal fun Plan.withHistory(study:Study,now:Instant):Schedule {
    val base=schedule().preserveCurrent(study.carry,teachers)
    val day=now.atZone(base.timezone).toLocalDate()
    val finished=study.rows.filter { it.date==day.toString() && it.end()<=now }.map { it.slot }.toSet()
    if(finished.isEmpty()) return base
    val duplicate=ScheduleTimeline.onDate(base,day).filter { it.lesson.slotId in finished && it.end.toInstant()>now }
    if(duplicate.isEmpty()) return base
    val retained=base.lessonsOn(day)-duplicate.map { it.lesson }.toSet()
    return base.copy(overrides=base.overrides+(day to retained))
}

internal fun Plan.historyAfterEdit(next:Plan,study:Study,now:Instant):Study {
    if(slots==next.slots && term==next.term && skips==next.skips && breaks==next.breaks) return study
    val current=ScheduleTimeline.at(schedule(),now).current
    val old=current?.let { e -> slots.find { it.id==e.lesson.slotId } }
    val changed=old?.let { previous -> next.slots.find { it.id==previous.id && it.teachers!=previous.teachers && it.date.isEmpty() } }
    val carry=study.carry?.takeIf { row -> row.end()>now && next.slots.any { it.id==row.slot && it.course==row.course } }
        ?: if(changed!=null && old!=null && current!=null && changed.course==old.course) old.snapshot(current) else null
    if(carry!=null) require(next.slots.any { it.id==carry.slot && it.from==carry.from && it.until==carry.until && it.day==carry.date.asDate().dayOfWeek.value } && next.term.zone==carry.zone) { "Keep this session’s time until it ends, then edit the series." }
    val frozen=freeze(study,now).copy(carry=carry)
    val added=next.slots.map { it.id }.toSet()-slots.map { it.id }.toSet()
    if(added.isEmpty()) return frozen
    val extra=next.progress(Study(),now,true).past.filter { it.slot in added }
    return frozen.copy(rows=(frozen.rows+extra).distinctBy { it.key() })
}

internal fun Plan.freeze(study:Study,now:Instant):Study {
    val history=progress(study,now,true).past
    return study.copy(rows=(study.rows+history).distinctBy { it.key() },through=maxOf(study.through,now.toEpochMilli()))
}
