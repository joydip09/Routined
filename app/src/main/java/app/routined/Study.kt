package app.routined

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.*
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

// A completed session keeps its original identity even if its series disappears.
@Serializable @Entity(primaryKeys=["slot","date"])
data class Past(val slot:String,val date:String,val course:String,val from:String,val until:String,
                val zone:String,val room:String,val staff:String,val status:String="Unmarked",val canceled:Boolean=false) {
    fun key()=slot to date
    fun end()=date.asDate().atTime(LocalTime.parse(until)).atZone(ZoneId.of(zone)).toInstant()
    fun unmarked()=!canceled && status=="Unmarked"
}
@Serializable @Entity
data class Memo(@PrimaryKey val id:String=uid(),val course:String,val text:String,val due:String="",val done:Boolean=false) {
    fun trigger(zone:ZoneId):Instant? = if(due.isEmpty() || done) null else LocalDateTime.parse(due).atZone(zone).toInstant()
}
@Serializable data class Study(val rows:List<Past> = emptyList(),val notes:List<Memo> = emptyList(),val through:Long=Long.MIN_VALUE) {
    fun mark(row:Past,now:Instant):Study {
        require(row.end()<=now) { "This session has not ended yet." }
        return copy(rows=rows.filterNot { it.key()==row.key() }+row)
    }
    fun validate(plan:Plan) {
        require(through==Long.MIN_VALUE || Instant.ofEpochMilli(through).atZone(ZoneOffset.UTC).year in 1..9999) { "Invalid history cutoff" }
        val courses=plan.courses.map { it.id }.toSet()
        val valid=Regex("[a-zA-Z0-9_-]{1,80}")
        require(rows.distinctBy { it.key() }.size==rows.size && notes.distinctBy { it.id }.size==notes.size) { "Duplicate personal records" }
        for(r in rows) {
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
data class Progress(val past:List<Past>,val future:Map<String,Int>?) {
    fun stats(id:String):Totals {
        val held=past.filter { it.course==id && !it.canceled }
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
    val first=if(study.through==Long.MIN_VALUE) s.start else maxOf(s.start,Instant.ofEpochMilli(study.through).atZone(s.timezone).toLocalDate().minusDays(1))
    require(ChronoUnit.DAYS.between(first,last)<=36600) { "Choose a semester of 100 years or less for attendance." }
    var date=first
    while(date<=last && slots.isNotEmpty()) {
        for(event in ScheduleTimeline.onDate(s,date)) {
            val l=event.lesson;val slot=slotsById.getValue(l.slotId)
            if(past.containsKey(slot.id to date.toString())) continue
            val end=event.end.toInstant()
            if(end>now) {
                if(remaining!=null) remaining[slot.course]=(remaining[slot.course] ?: 0)+1
            } else if(end.toEpochMilli()>study.through) {
                val row=Past(slot.id,date.toString(),slot.course,slot.from,slot.until,s.timezone.id,l.location,l.lecturers)
                past[row.key()]=row
                require(past.size<=30000) { "Attendance history too large. Check semester dates." }
            }
        }
        date=date.plusDays(1)
    }
    return Progress(past.values.filter { it.end()<=now }.sortedWith(compareBy({it.date},{it.from})),remaining)
}

// Editing a weekly time after today's class must not trigger a second reminder.
internal fun Plan.withHistory(study:Study,now:Instant):Schedule {
    val base=schedule()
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
    val frozen=freeze(study,now)
    val added=next.slots.map { it.id }.toSet()-slots.map { it.id }.toSet()
    if(added.isEmpty()) return frozen
    val extra=next.progress(Study(),now,true).past.filter { it.slot in added }
    return frozen.copy(rows=(frozen.rows+extra).distinctBy { it.key() })
}

internal fun Plan.freeze(study:Study,now:Instant):Study {
    val history=progress(study,now,true).past
    return study.copy(rows=(study.rows+history).distinctBy { it.key() },through=maxOf(study.through,now.toEpochMilli()))
}
