package app.routined

import java.time.*

data class SleepUntil(val target: ClassTarget, val at: Instant)
data class WakeOptions(
    val enabled: Boolean = false, val minutes: Int = 40, val vibrate: Boolean = true,
    val timeout: Int = 3, val sound: String? = null, val consumed: Set<String> = emptySet(),
    val snooze: SleepUntil? = null
)
data class Wake(val event: ClassOccurrence, val at: Instant, val snoozed: Boolean = false) {
    val day: LocalDate get() = event.start.toLocalDate()
}

// Only the first session of the whole date qualifies, never the next after a missed alarm.
fun nextWake(s: Schedule, now: Instant, options: WakeOptions): Wake? {
    if (!options.enabled) return null
    val snooze = options.snooze
    if (snooze != null && snooze.at > now && !s.quiet(snooze.at)) {
        val event = snooze.target.resolve(s)
        if (event != null && snooze.at < event.start.toInstant() &&
            ScheduleTimeline.onDate(s,event.start.toLocalDate()).firstOrNull() == event)
            return Wake(event,snooze.at,true)
    }
    val firstDate = maxOf(now.atZone(s.timezone).toLocalDate(),s.start)
    var date = firstDate
    var normal = 0
    val exceptional = if (s.classes.isEmpty()) s.overrides.keys.filter { it >= firstDate }.sorted().iterator() else null
    while (normal <= 14) {
        if (exceptional != null) {
            if (!exceptional.hasNext()) break
            date = exceptional.next()
        }
        if (s.end != null && date > s.end) break
        if (s.onVacation(date)) {
            if (exceptional != null) continue
            date = requireNotNull(s.breakAt(date)).endInclusive
            normal = 0
        } else if (date.toString() !in options.consumed) {
            val first = ScheduleTimeline.onDate(s,date).firstOrNull()
            if (first != null) {
                val at = first.start.toInstant().minusSeconds(options.minutes*60L)
                if (at > now && !s.quiet(at)) return Wake(first,at)
            }
            if (date in s.overrides) normal = 0 else normal++
        } else normal = 0
        if (date == LocalDate.MAX) break
        date = date.plusDays(1)
    }
    return null
}
