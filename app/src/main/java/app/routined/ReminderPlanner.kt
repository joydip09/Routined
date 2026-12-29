package app.routined

import java.time.Instant

data class PlannedReminder(val lesson: Lesson, val startsAt: Instant, val fireAt: Instant)
object ReminderPlanner {
    fun plan(schedule: Schedule, now: Instant, minutes: Int): List<PlannedReminder> {
        require(minutes in 0..1440) { "Reminder offset must be between 0 and 1440 minutes" }
        val after = now.plusSeconds(minutes * 60L)
        val horizon = maxOf(now.atZone(schedule.timezone).toLocalDate(),schedule.start).plusDays(14)
        val result = mutableListOf<PlannedReminder>()
        for (event in ScheduleTimeline.upcoming(schedule,after)) {
            // Keep at least one alarm even when the next class follows a long closure.
            if (result.isNotEmpty() && event.start.toLocalDate() > horizon) break
            val start = event.start.toInstant()
            val trigger = start.minusSeconds(minutes * 60L)
            if (!schedule.quiet(trigger)) result += PlannedReminder(event.lesson,start,trigger)
        }
        return result
    }
}
