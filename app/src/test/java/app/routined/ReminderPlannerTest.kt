package app.routined

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class ReminderPlannerTest {
    private val zone = ZoneId.of("Asia/Dhaka")
    private val lesson = Lesson(DayOfWeek.SUNDAY, LocalTime.of(10,0), LocalTime.of(11,0), "C1", "Example", "Teacher", "Room")
    private val schedule = Schedule(zone, LocalDate.parse("2026-01-01"), LocalDate.parse("2027-01-03"), listOf(lesson))

    @Test fun `a past reminder is not fired late`() {
        val now = ZonedDateTime.of(2027,1,3,9,55,0,0,zone).toInstant()
        assertTrue(ReminderPlanner.plan(schedule, now, 10).isEmpty())
    }
    @Test fun `term end is inclusive and later weeks are excluded`() {
        val now = ZonedDateTime.of(2026,12,31,9,0,0,0,zone).toInstant()
        assertEquals(1, ReminderPlanner.plan(schedule, now, 10).size)
    }
    @Test fun `invalid offset is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { ReminderPlanner.plan(schedule, Instant.EPOCH, -1) }
    }
    @Test fun `reminder is ten minutes before class`() {
        val now = ZonedDateTime.of(2027,1,3,9,0,0,0,zone).toInstant()
        val plan = ReminderPlanner.plan(schedule, now, 10)
        assertEquals(1, plan.size)
        assertEquals(ZonedDateTime.of(2027,1,3,9,50,0,0,zone).toInstant(), plan.single().fireAt)
    }
}
