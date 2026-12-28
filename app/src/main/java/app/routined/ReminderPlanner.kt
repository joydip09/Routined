package app.routined

import java.time.Instant

data class PlannedReminder(val lesson: Lesson, val startsAt: Instant, val fireAt: Instant)
object ReminderPlanner {
    fun plan(schedule: Schedule, now: Instant, minutes: Int): List<PlannedReminder> {
        require(minutes in 0..1440) { "Reminder offset must be between 0 and 1440 minutes" }
        val first = maxOf(now.atZone(schedule.timezone).toLocalDate(), schedule.start)
        return (0L..14L).flatMap { day ->
            val date = first.plusDays(day)
            if (schedule.end != null && date > schedule.end) emptyList()
            else schedule.classes.filter { it.day == date.dayOfWeek }.mapNotNull { lesson ->
                val start = date.atTime(lesson.start).atZone(schedule.timezone).toInstant()
                val end = date.atTime(lesson.end).atZone(schedule.timezone).toInstant()
                val alarm = start.minusSeconds(minutes * 60L)
                if (end.isAfter(start) && alarm.isAfter(now)) PlannedReminder(lesson, start, alarm) else null
            }
        }.sortedBy { it.fireAt }
    }
}
