package app.routined

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class WidgetPresenterTest {
    @Test fun `compact design exposes course code and lecturer initials`() {
        val zone = ZoneId.of("Asia/Dhaka")
        val one = Lesson(DayOfWeek.SUNDAY, LocalTime.of(10,0), LocalTime.of(11,0), "LAB 101", "Example", "Lecturer A + Lecturer B", "Room", listOf("AA", "BB"))
        val s = Schedule(zone, LocalDate.parse("2026-01-01"), null, listOf(one))
        val summary = WidgetPresenter.build(s, ZonedDateTime.of(2027,1,3,9,0,0,0,zone).toInstant())
        assertEquals("LAB 101", summary.courseCode)
        assertEquals("AA · BB", summary.lecturerInitials)
        assertEquals("Lecturer A + Lecturer B", summary.lecturerNames)
    }

    @Test fun `current class takes priority over upcoming class`() {
        val zone = ZoneId.of("Asia/Dhaka")
        val one = Lesson(DayOfWeek.SUNDAY, LocalTime.of(10,0), LocalTime.of(11,0), "A", "Example", "Teacher", "Room")
        val two = one.copy(start = LocalTime.of(12,0), end = LocalTime.of(13,0), course = "B", courseName = "Next")
        val s = Schedule(zone, LocalDate.parse("2026-01-01"), null, listOf(one, two))
        val summary = WidgetPresenter.build(s, ZonedDateTime.of(2027,1,3,10,30,0,0,zone).toInstant())
        assertEquals("IN PROGRESS", summary.label)
        assertEquals("Example", summary.title)
        assertTrue(summary.detail.contains("Teacher"))
    }
}
