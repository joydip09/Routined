package app.routined

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.*
import java.util.UUID

internal fun uid()=UUID.randomUUID().toString()

@Serializable @Entity
data class Term(@PrimaryKey val id:String=uid(), val name:String, val zone:String,
                val start:String, val end:String="", val holidays:List<Int> = emptyList())
@Serializable @Entity
data class Course(@PrimaryKey val id:String=uid(), val name:String, val code:String="",
                  val type:String="", val credits:String="", val archived:Boolean=false) {
    val label get()=code.ifBlank { name }
}
@Serializable @Entity
data class Teacher(@PrimaryKey val id:String=uid(), val name:String, val initial:String="",
                   val phone:String="", val email:String="", val office:String="", val department:String="",
                   val designation:String="", val archived:Boolean=false) {
    val label get()=initial.ifBlank { name }
}
// Weekly when date is empty. A replacement masks origin on original, including when moved.
@Serializable @Entity
data class Slot(@PrimaryKey val id:String=uid(), val course:String, val day:Int, val from:String,
                val until:String, val teachers:List<String> = emptyList(), val room:String="",
                val date:String="", val origin:String="", val original:String="", val joins:String="", val type:String="")
@Serializable @Entity(primaryKeys=["slot","date"])
data class Skip(val slot:String,val date:String,val personal:Boolean=true)
@Serializable @Entity
data class BreakPeriod(@PrimaryKey val id:String=uid(),val start:String,val end:String,val name:String="")

internal fun String.asDate():LocalDate = LocalDate.parse(this).also { require(it.year in 1..9999) { "Use a four-digit year" } }
// Store one inclusive end date regardless of the entry method.
internal fun semesterEnd(start:String,weeks:String):String? {
    val count=weeks.toIntOrNull()?.takeIf { it>0 } ?: return null
    return runCatching { start.asDate().plusWeeks(count.toLong()).minusDays(1) }
        .getOrNull()?.takeIf { it.year in 1..9999 }?.toString()
}
private fun String.clock():LocalTime {
    require(matches(Regex("[0-9]{2}:[0-9]{2}"))) { "Use HH:mm" }
    return LocalTime.parse(this)
}
internal fun <T> List<T>.put(value:T, id:(T)->String):List<T> =
    if(none { id(it)==id(value) }) this+value else map { if(id(it)==id(value)) value else it }

@Serializable
data class Plan(val term:Term, val courses:List<Course> = emptyList(),val teachers:List<Teacher> = emptyList(),
                val slots:List<Slot> = emptyList(),val breaks:List<BreakPeriod> = emptyList(),val skips:List<Skip> = emptyList()) {
    fun summary():String = buildString {
        fun count(n:Int,label:String,plural:String=label+"s")="$n ${if(n==1) label else plural}"
        appendLine("${term.name} · ${term.zone}")
        appendLine("${term.start} – ${term.end.ifEmpty { "No end date" }}")
        appendLine("Days off: "+term.holidays.joinToString { DayOfWeek.of(it).name.lowercase().replaceFirstChar { c -> c.uppercase() } }.ifEmpty { "None" })
        appendLine(count(courses.size,"course")+" · "+count(teachers.size,"teacher"))
        val weekly=slots.count { it.date.isEmpty() }
        appendLine(count(weekly,"weekly class","weekly classes")+" · "+count(slots.size-weekly,"dated class","dated classes"))
        append(count(breaks.size,"vacation")+" · "+count(skips.size,"cancellation"))
        breaks.forEach { append("\n${it.start} – ${it.end}") }
    }
    fun datesFor(id:String) = (slots.filter { it.origin==id }.map { it.original }+skips.filter { it.slot==id }.map { it.date }).distinct().sorted()
    fun cancel(target:ClassTarget, cancel:Boolean):Plan {
        val s=schedule()
        val event=if(cancel) target.resolve(s) else s.canceled.find { it.target()==target }
        require(event!=null && event.end.toInstant()>Instant.now()) { "This class has changed or ended" }
        val key=Skip(event.lesson.slotId,event.start.toLocalDate().toString())
        return copy(skips=if(cancel) skips+key else skips-key)
    }
    fun schedule():Schedule {
        val start=term.start.asDate(); val end=term.end.takeIf(String::isNotEmpty)?.asDate()
        require(term.name.isNotBlank() && (end==null || end>=start)) { "Enter a semester name and a valid date range" }
        require(term.holidays.all { it in 1..7 }) { "Invalid weekday" }
        val zone=ZoneId.of(term.zone)
        val ids=listOf(term.id)+courses.map { it.id }+teachers.map { it.id }+slots.map { it.id }+breaks.map { it.id }
        val pattern=Regex("[a-zA-Z0-9_-]{1,80}")
        require(ids.all { it.matches(pattern) } && ids.distinct().size==ids.size) { "Invalid or duplicate record ID" }
        require(courses.all { it.name.isNotBlank() && (it.credits.isEmpty() || it.credits.toDoubleOrNull()?.let { n-> n.isFinite() && n>=0 }==true) }) { "Check course name and credits" }
        require(teachers.all { it.name.isNotBlank() }) { "Enter a teacher name" }
        require(courses.distinctBy { it.label }.size==courses.size) { "Course already exists. Use a different code." }
        require(teachers.distinctBy { it.label }.size==teachers.size) { "Teacher already exists. Use different initials." }
        val subjects=courses.associateBy { it.id }; val staff=teachers.associateBy { it.id }
        val all=slots.associateBy { it.id }
        fun date(text:String):LocalDate = text.asDate().also { require(it>=start && (end==null || it<=end)) { "$text is outside the semester" } }
        fun checkRef(id:String,d:LocalDate):Slot {
            val ref=all[id]
            require(ref!=null && ref.day==d.dayOfWeek.value && (ref.date.isEmpty() || ref.date==d.toString())) { "Resolve linked changes for $d before changing weekdays or deleting this class" }
            return ref
        }
        val blocked=mutableSetOf<Pair<String,LocalDate>>()
        val lessons=slots.associate { row ->
            val course=requireNotNull(subjects[row.course]) { "Choose an existing course" }
            val people=row.teachers.map { requireNotNull(staff[it]) { "Unknown teacher" } }
            require(row.joins.isEmpty() || row.joins.length==people.size-1 && row.joins.all { it=='+' || it=='/' }) { "Invalid teacher list" }
            val names=people.mapIndexed { i,t -> (if(i==0) "" else " ${row.joins.getOrNull(i-1) ?: '+'} ")+t.name }.joinToString("")
            val a=row.from.clock(); val b=row.until.clock()
            require(b>a) { "Class must end after it starts on the same day" }
            if(row.date.isNotEmpty()) require(date(row.date).dayOfWeek.value==row.day) { "Weekday does not match date" }
            if(row.origin.isNotEmpty()) {
                val old=date(row.original)
                require(row.date.isNotEmpty() && checkRef(row.origin,old).date.isEmpty() && blocked.add(row.origin to old)) { "Duplicate or invalid replacement on $old" }
            } else require(row.original.isEmpty()) { "Missing original class" }
            row.id to Lesson(DayOfWeek.of(row.day),a,b,course.label,course.name,names.ifBlank { "Teacher not assigned" },
                row.room.ifBlank { "Room not assigned" },people.map { it.label },row.id,
                row.joins.ifEmpty { "+".repeat((people.size-1).coerceAtLeast(0)) })
        }
        fun checked(rows:List<Lesson>,label:String):List<Lesson> {
            val sorted=rows.sortedBy { it.start }
            sorted.zipWithNext().forEach { (a,b) -> require(a.end<=b.start) { "$label: ${a.course} ${a.start}–${a.end} overlaps ${b.course} ${b.start}–${b.end}" } }
            return sorted
        }
        val weekly=slots.filter { it.date.isEmpty() }.groupBy { it.day }.mapValues { (day,rows)-> checked(rows.map { lessons.getValue(it.id) },DayOfWeek.of(day).name) }
        val active=weekly.filterKeys { it !in term.holidays }
        val extra=slots.filter { it.date.isNotEmpty() }.groupBy { date(it.date) }
        val personal=mutableSetOf<Pair<String,LocalDate>>()
        for(skip in skips) {
            val d=date(skip.date); checkRef(skip.slot,d)
            require(blocked.add(skip.slot to d)) { "Conflicting changes on $d" }
            if(skip.personal) personal.add(skip.slot to d)
        }
        val canceled=mutableListOf<ClassOccurrence>()
        val changes=(extra.keys+blocked.map { it.second }).associateWith { d ->
            val items=active[d.dayOfWeek.value].orEmpty()+extra[d].orEmpty().map { lessons.getValue(it.id) }
            checked(items.filterNot { lesson ->
                val key=lesson.slotId to d
                if(key in personal) canceled.add(ClassOccurrence(lesson,d.atTime(lesson.start).atZone(zone),d.atTime(lesson.end).atZone(zone)))
                key in blocked
            },d.toString())
        }
        val ranges=mutableListOf<ClosedRange<LocalDate>>()
        for(v in breaks.sortedBy { it.start }) {
            val a=v.start.asDate(); val b=v.end.asDate()
            require(b>=a) { "Vacation ends before it starts" }
            val prev=ranges.lastOrNull()
            if(prev!=null && a<=prev.endInclusive.plusDays(1)) ranges[ranges.lastIndex]=prev.start..maxOf(b,prev.endInclusive)
            else ranges.add(a..b)
        }
        return Schedule(zone,start,end,active.toSortedMap().values.flatten(),courses.filterNot { it.archived }.associate { it.label to it.name },
            teachers.filterNot { it.archived }.associate { it.label to it.name },changes,
            canceled.filterNot { event -> ranges.any { event.start.toLocalDate() in it } },vacations=ranges)
    }
}
