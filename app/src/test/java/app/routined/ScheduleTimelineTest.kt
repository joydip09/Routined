package app.routined

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class ScheduleTimelineTest {
    private val zone = ZoneId.of("Asia/Dhaka")
    private val lesson = Lesson(DayOfWeek.SUNDAY, LocalTime.of(10, 0), LocalTime.of(11, 0), "C1", "Example", "Lecturer", "Room")
    private val schedule = Schedule(zone, LocalDate.parse("2026-12-20"), LocalDate.parse("2027-02-28"), listOf(lesson))

    @Test fun `next skips a nonpositive DST gap occurrence even beyond one week`() {
        val ny = ZoneId.of("America/New_York")
        val gapLesson = lesson.copy(start = LocalTime.of(2, 15), end = LocalTime.of(3, 0))
        val spring = Schedule(ny, LocalDate.parse("2027-03-08"), null, listOf(gapLesson))
        val now = ZonedDateTime.of(2027, 3, 8, 12, 0, 0, 0, ny).toInstant()
        assertEquals(LocalDate.parse("2027-03-21"), ScheduleTimeline.at(spring, now).next?.start?.toLocalDate())
    }

    @Test fun `at class end it is no longer current and next is following week`() {
        val now = ZonedDateTime.of(2027, 1, 3, 11, 0, 0, 0, zone).toInstant()
        val result = ScheduleTimeline.at(schedule, now)
        assertNull(result.current)
        assertEquals(LocalDate.parse("2027-01-10"), result.next?.start?.toLocalDate())
    }

    @Test fun `future term starts next occurrence on or after start`() {
        val future = schedule.copy(start = LocalDate.parse("2027-01-04"))
        val now = ZonedDateTime.of(2027, 1, 3, 9, 0, 0, 0, zone).toInstant()
        val result = ScheduleTimeline.at(future, now)
        assertTrue(result.today.isEmpty())
        assertEquals(LocalDate.parse("2027-01-10"), result.next?.start?.toLocalDate())
    }

    @Test fun `term end is inclusive and following week is excluded`() {
        val ending = schedule.copy(end = LocalDate.parse("2027-01-03"))
        val before = ZonedDateTime.of(2027, 1, 3, 9, 0, 0, 0, zone).toInstant()
        val after = ZonedDateTime.of(2027, 1, 3, 11, 0, 0, 0, zone).toInstant()
        assertEquals(lesson, ScheduleTimeline.at(ending, before).next?.lesson)
        assertNull(ScheduleTimeline.at(ending, after).next)
    }

    @Test fun `empty timetable has no current or next class`() {
        val result = ScheduleTimeline.at(schedule.copy(classes = emptyList()), Instant.parse("2027-01-03T04:00:00Z"))
        assertTrue(result.today.isEmpty())
        assertNull(result.current)
        assertNull(result.next)
    }

    @Test fun `instant determines day in schedule timezone rather than UTC`() {
        val now = Instant.parse("2027-01-02T19:00:00Z") // Sunday 01:00 in Dhaka
        val result = ScheduleTimeline.at(schedule, now)
        assertEquals(1, result.today.size)
        assertEquals(LocalDate.parse("2027-01-03"), result.next?.start?.toLocalDate())
    }

    @Test fun `back to back classes transition at exact boundary`() {
        val second = lesson.copy(start = LocalTime.of(11, 0), end = LocalTime.of(12, 0), course = "C2")
        val now = ZonedDateTime.of(2027, 1, 3, 11, 0, 0, 0, zone).toInstant()
        val result = ScheduleTimeline.at(schedule.copy(classes = listOf(lesson, second)), now)
        assertEquals(second, result.current?.lesson)
        assertEquals(LocalDate.parse("2027-01-10"), result.next?.start?.toLocalDate())
    }

    @Test fun `next class later on the same day is selected`() {
        val second = lesson.copy(start = LocalTime.of(12, 0), end = LocalTime.of(13, 0), course = "C2")
        val now = ZonedDateTime.of(2027, 1, 3, 10, 30, 0, 0, zone).toInstant()
        val result = ScheduleTimeline.at(schedule.copy(classes = listOf(second, lesson)), now)
        assertEquals(lesson, result.current?.lesson)
        assertEquals(second, result.next?.lesson)
    }

    @Test fun `between classes displayed schedule stays on today`() {
        val later = lesson.copy(start = LocalTime.of(13, 0), end = LocalTime.of(14, 0), course = "C2")
        val now = ZonedDateTime.of(2027, 1, 3, 11, 0, 0, 0, zone).toInstant()
        val result = ScheduleTimeline.at(schedule.copy(classes = listOf(lesson, later)), now)
        assertFalse(result.showingTomorrow)
        assertEquals(LocalDate.parse("2027-01-03"), result.displayDate)
        assertEquals(2, result.displayClasses.size)
    }

    @Test fun `after the last class tomorrow remains empty if no class is scheduled`() {
        val now = ZonedDateTime.of(2027, 1, 3, 11, 0, 0, 0, zone).toInstant()
        val result = ScheduleTimeline.at(schedule, now)
        assertTrue(result.showingTomorrow)
        assertTrue(result.displayClasses.isEmpty())
        assertEquals(LocalDate.parse("2027-01-04"), result.displayDate)
    }

    @Test fun `a day with no classes remains today`() {
        val now = ZonedDateTime.of(2027, 1, 4, 11, 0, 0, 0, zone).toInstant()
        val result = ScheduleTimeline.at(schedule, now)
        assertFalse(result.showingTomorrow)
        assertEquals(LocalDate.parse("2027-01-04"), result.displayDate)
        assertTrue(result.displayClasses.isEmpty())
    }

    @Test fun `after the last class today the displayed schedule advances to tomorrow`() {
        val monday = lesson.copy(day = DayOfWeek.MONDAY, course = "C2")
        val now = ZonedDateTime.of(2027, 1, 3, 11, 0, 0, 0, zone).toInstant()
        val result = ScheduleTimeline.at(schedule.copy(classes = listOf(lesson, monday)), now)
        assertTrue(result.showingTomorrow)
        assertEquals(LocalDate.parse("2027-01-04"), result.displayDate)
        assertEquals(listOf(monday), result.displayClasses.map { it.lesson })
    }

    @Test fun `class is current at its start in schedule timezone`() {
        val now = ZonedDateTime.of(2027, 1, 3, 10, 0, 0, 0, zone).toInstant()
        val result = ScheduleTimeline.at(schedule, now)
        assertEquals(lesson, result.current?.lesson)
        assertEquals(LocalDate.parse("2027-01-03"), result.current?.start?.toLocalDate())
    }
}
