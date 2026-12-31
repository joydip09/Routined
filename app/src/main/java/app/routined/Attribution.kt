package app.routined

import java.time.Instant
import java.time.temporal.ChronoUnit

internal fun Plan.transferWindow(id:String,now:Instant,study:Study=Study()):Pair<String?,Int?> {
    val s=withHistory(study,now)
    if(s.end==null) return ScheduleTimeline.upcoming(s,now).firstOrNull { it.lesson.slotId==id }?.start?.toLocalDate()?.toString() to null
    var day=maxOf(s.start,now.atZone(s.timezone).toLocalDate())
    require(ChronoUnit.DAYS.between(day,s.end)<=36600) { "Choose a shorter semester." }
    var first:String?=null
    var count=0
    while(day<=s.end) {
        if(ScheduleTimeline.onDate(s,day).any { it.lesson.slotId==id && it.start.toInstant()>now }) {
            if(first==null) first=day.toString()
            count++
        }
        day=day.plusDays(1)
    }
    return first to count
}

internal fun Slot.snapshot(event:ClassOccurrence)=Past(id,event.start.toLocalDate().toString(),course,from,until,
    event.start.zone.id,event.lesson.location,event.lesson.lecturers,teacherIds=teachers.distinct())

// Attribution 0: pre-v3, 1: explicit (including no teacher), 2: needs review.
// Resolve only once, before a later edit can make an old name appear to match.
internal fun Plan.resolveHistory(rows:List<Past>):List<Past> {
    if(rows.none { it.attribution==0 }) return rows
    val sources=slots.associateBy { it.id }
    val people=teachers.associateBy { it.id }
    val unique=teachers.groupingBy { it.name }.eachCount()
    return rows.map { r ->
        if(r.attribution!=0) return@map r
        val slot=sources[r.slot]?.takeIf { it.course==r.course && (it.date.isEmpty() || it.date==r.date) && it.day==r.date.asDate().dayOfWeek.value }
        val names=slot?.teachers?.map { people.getValue(it).name }.orEmpty()
        val label=names.mapIndexed { i,name -> (if(i==0) "" else " ${slot?.joins?.getOrNull(i-1) ?: '+'} ")+name }.joinToString("").ifEmpty { "Teacher not assigned" }
        if(slot!=null && label==r.staff && names.all { unique[it]==1 && it!="Teacher not assigned" && " + " !in it && " / " !in it })
            r.copy(teacherIds=slot.teachers.distinct(),attribution=1)
        else r.copy(teacherIds=emptyList(),attribution=2)
    }
}

internal fun Schedule.preserveCurrent(carry:Past?,people:List<Teacher>):Schedule {
    if(carry==null) return this
    val date=carry.date.asDate()
    val ids=people.associateBy { it.id }
    val items=lessonsOn(date).map { lesson ->
        if(lesson.slotId!=carry.slot) lesson else lesson.copy(lecturers=carry.staff,lecturerIds=carry.teacherIds.mapNotNull { ids[it]?.label })
    }
    return copy(overrides=overrides+(date to items))
}
