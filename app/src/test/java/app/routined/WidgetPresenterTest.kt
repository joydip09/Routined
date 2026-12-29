package app.routined

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class WidgetPresenterTest {
    @Test fun `widget switches at the exact end for adjacent classes and shows the next date after the last class`() {
        val a = Lesson(DayOfWeek.SUNDAY, LocalTime.of(9,0), LocalTime.of(10,0), "A", "One", "Teacher", "Room")
        val b = a.copy(start=a.end, end=LocalTime.of(11,0), course="B")
        val s = Schedule(ZoneOffset.UTC, LocalDate.of(2027,1,3), null, listOf(a,b))
        fun at(time:String) = WidgetPresenter.build(s,Instant.parse("2027-01-03T${time}Z"))
        assertEquals("A",at("09:59:59").courseCode)
        assertEquals("B",at("10:00:00").courseCode)
        assertEquals("IN PROGRESS",at("10:00:00").label)
        assertEquals("NEXT CLASS",at("11:00:00").label)
        assertEquals("A",at("11:00:00").courseCode)
        assertTrue(at("11:00:00").time.contains("10 "))
    }
    @Test fun `widget does not imply joint teaching for alternative lecturers`() {
        val lesson = Lesson(DayOfWeek.SUNDAY, LocalTime.NOON, LocalTime.of(13,0), "A", "Studio", "One / Two", "Lab", listOf("A", "B"))
        val s = Schedule(ZoneOffset.UTC, LocalDate.of(2026,1,1), null, listOf(lesson))
        assertEquals("A / B", WidgetPresenter.build(s, Instant.parse("2027-01-03T10:00:00Z")).lecturerInitials)
    }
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
