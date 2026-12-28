package app.routined

import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime

data class ClassOccurrence(val lesson: Lesson, val start: ZonedDateTime, val end: ZonedDateTime)
data class Timeline(val today: List<ClassOccurrence>, val current: ClassOccurrence?, val next: ClassOccurrence?,
                    val displayDate: LocalDate, val displayClasses: List<ClassOccurrence>, val showingTomorrow: Boolean)

object ScheduleTimeline {
    fun at(schedule: Schedule, now: Instant): Timeline {
        val today = now.atZone(schedule.timezone).toLocalDate()
        fun onDate(date: LocalDate): List<ClassOccurrence> {
            if (date < schedule.start || (schedule.end != null && date > schedule.end)) return emptyList()
            return schedule.classes.filter { it.day == date.dayOfWeek }.mapNotNull { lesson ->
                val start = date.atTime(lesson.start).atZone(schedule.timezone)
                val end = date.atTime(lesson.end).atZone(schedule.timezone)
                if (!end.toInstant().isAfter(start.toInstant())) null else ClassOccurrence(lesson, start, end)
            }.sortedBy { it.start.toInstant() }
        }
        val todaysClasses = onDate(today)
        val current = todaysClasses.firstOrNull { !now.isBefore(it.start.toInstant()) && now.isBefore(it.end.toInstant()) }
        val firstDate = maxOf(today, schedule.start)
        // Include a second week: a DST gap can invalidate this week's only occurrence.
        val next = (0L..14L).asSequence().flatMap { onDate(firstDate.plusDays(it)).asSequence() }
            .filter { it.start.toInstant().isAfter(now) }.minByOrNull { it.start.toInstant() }
        val showingTomorrow = todaysClasses.isNotEmpty() && todaysClasses.all { !now.isBefore(it.end.toInstant()) }
        val displayDate = if (showingTomorrow) today.plusDays(1) else today
        val displayClasses = if (showingTomorrow) onDate(displayDate) else todaysClasses
        return Timeline(todaysClasses, current, next, displayDate, displayClasses, showingTomorrow)
    }
}
