package app.routined

import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime

data class ClassOccurrence(val lesson: Lesson, val start: ZonedDateTime, val end: ZonedDateTime)
data class Timeline(val today: List<ClassOccurrence>, val current: ClassOccurrence?, val next: ClassOccurrence?,
                    val displayDate: LocalDate, val displayClasses: List<ClassOccurrence>, val showingTomorrow: Boolean)

internal fun weekDate(anchor:LocalDate,day:java.time.DayOfWeek) =
    anchor.plusDays((day.value%7 - anchor.dayOfWeek.value%7).toLong())

object ScheduleTimeline {
    fun onDate(schedule: Schedule, date: LocalDate): List<ClassOccurrence> = schedule.lessonsOn(date).mapNotNull { lesson ->
        val start = date.atTime(lesson.start).atZone(schedule.timezone)
        val end = date.atTime(lesson.end).atZone(schedule.timezone)
        if (end.toInstant() <= start.toInstant()) null else ClassOccurrence(lesson,start,end)
    }.sortedBy { it.start.toInstant() }

    // Skip weeks of cancellations, but don't scan arbitrary empty years for makeup-only files.
    fun upcoming(schedule: Schedule, after: Instant): Sequence<ClassOccurrence> = sequence {
        val first = maxOf(after.atZone(schedule.timezone).toLocalDate(),schedule.start)
        if (schedule.classes.isEmpty()) {
            for (date in schedule.overrides.keys.sorted()) if (date >= first) yieldAll(onDate(schedule,date))
        } else {
            var date = first
            var normalDays = 0
            while (normalDays <= 14 && (schedule.end == null || date <= schedule.end)) {
                if (schedule.onVacation(date)) {
                    val last = requireNotNull(schedule.breakAt(date)).endInclusive
                    if (last == LocalDate.MAX) break
                    date = last.plusDays(1)
                    normalDays = 0
                    continue
                }
                yieldAll(onDate(schedule,date))
                if (date !in schedule.overrides) normalDays++ else normalDays=0
                if (date == LocalDate.MAX) break
                date = date.plusDays(1)
            }
        }
    }.filter { it.start.toInstant() > after }

    fun at(schedule: Schedule, now: Instant): Timeline {
        val today = now.atZone(schedule.timezone).toLocalDate()
        val classes = onDate(schedule,today)
        val current = classes.firstOrNull { now >= it.start.toInstant() && now < it.end.toInstant() }
        val next = upcoming(schedule,now).firstOrNull()
        val tomorrow = classes.isNotEmpty() && classes.all { now >= it.end.toInstant() }
        val display = if (tomorrow) today.plusDays(1) else today
        return Timeline(classes,current,next,display,if (tomorrow) onDate(schedule,display) else classes,tomorrow)
    }
}
