package app.routined

import org.junit.Test
import org.junit.Assert.*
import java.time.*

class PlannerTest {
    val date=LocalDate.parse("2027-01-04")
    val now=Instant.parse("2027-01-04T05:00:00Z")
    val p=Plan(Term(name="Spring",zone="UTC",start=date.toString()),
        listOf(Course(id="A",name="Analysis",code="MA")),listOf(Teacher(id="T",name="Taylor",initial="TT",phone="555private")),
        listOf(Slot(id="one",course="A",day=1,from="08:00",until="09:00",teachers=listOf("T"),room="West")))
    val first=p.slots.first()
    @Test fun wholeWeeksAreInclusive() {
        assertEquals("2027-01-10",semesterEnd("2027-01-04","1"))
        assertEquals("2028-03-05",semesterEnd("2028-02-21","2"))
        assertNull(semesterEnd("2027-01-04","0"))
        assertNull(semesterEnd("9999-12-31","1"))
        assertNull(semesterEnd("2027-01-04","1.5"))
    }
    @Test fun noSourceNeeded() {
        assertEquals("Taylor",p.schedule().lessonsOn(date).single().lecturers)
        assertEquals(0,Plan(p.term).schedule().classes.size)
        assertEquals(1,p.copy(slots=listOf(first.copy(teachers=emptyList(),room=""))).schedule().classes.size)
    }
    @Test fun reviewIncludesTermAndExceptions() {
        val preview=p.copy(term=p.term.copy(holidays=listOf(5)),skips=listOf(Skip("one",date.toString()))).summary()
        assertTrue(preview.contains("2027-01-04"))
        assertTrue(preview.contains("Friday"))
        assertTrue(preview.contains("1 cancellation"))
        assertFalse(preview.contains("1 cancellations"))
    }
    @Test fun preserveIdentity() {
        val target=ScheduleTimeline.at(p.schedule(),now).next!!.target()
        val renamed=p.copy(courses=listOf(p.courses.first().copy(code="New")))
        assertEquals("New",target.resolve(renamed.schedule())!!.lesson.course)
        assertNull(target.resolve(p.copy(slots=listOf(first.copy(id="other"))).schedule()))
    }
    @Test fun conflictsAndAdjacent() {
        val b=first.copy(id="two",from="09:00",until="10:00")
        assertEquals(2,p.copy(slots=listOf(first,b)).schedule().classes.size)
        assertThrows(IllegalArgumentException::class.java){p.copy(slots=listOf(first,b.copy(from="08:59"))).schedule()}
        assertThrows(IllegalArgumentException::class.java){p.copy(teachers=emptyList()).schedule()}
        assertThrows(IllegalArgumentException::class.java){p.copy(slots=listOf(b.copy(until="09:00"))).schedule()}
    }
    @Test fun moveOnceAndCancel() {
        val moved=first.copy(id="extra",date="2027-01-05",day=2,origin="one",original=date.toString())
        val edit=p.copy(slots=p.slots+moved)
        assertTrue(edit.schedule().lessonsOn(date).isEmpty())
        assertEquals(1,edit.schedule().lessonsOn(date.plusWeeks(1)).size)
        val canceled=edit.copy(skips=listOf(Skip("extra",moved.date)))
        assertEquals(1,canceled.schedule().canceled.size)
        assertTrue(canceled.schedule().lessonsOn(date.plusDays(1)).isEmpty())
        assertFalse(edit.schedule().lessonsOn(date.plusDays(1)).isEmpty())
    }
    @Test fun multipleClosuresAndHolidayMakeup() {
        val q=p.copy(term=p.term.copy(holidays=listOf(1)),slots=p.slots+first.copy(id="makeup",date=date.toString()))
        assertEquals(1,q.schedule().lessonsOn(date).size)
        assertTrue(q.schedule().lessonsOn(date.plusWeeks(1)).isEmpty())
        val s=p.copy(breaks=listOf(BreakPeriod(start="2027-01-04",end="2027-01-10"),BreakPeriod(start="2027-01-11",end="2027-03-01"))).schedule()
        assertEquals("2027-03-08",nextWake(s,now,WakeOptions(true))!!.day.toString())
        assertEquals("2027-03-08",ScheduleTimeline.at(s,now).next!!.start.toLocalDate().toString())
    }
    @Test fun safeSharingAndLosslessBackup() {
        val private=p.copy(skips=listOf(Skip("one",date.toString())))
        val file=Transfer.share(private)
        assertFalse(file.contains("555private"))
        assertEquals(1,Transfer.markdown(file).schedule().lessonsOn(date).size)
        val b=Backup(1,private,Portable())
        assertEquals(b,Transfer.restore(Transfer.backup(b)))
        assertThrows(Exception::class.java){Transfer.restore(Transfer.backup(b.copy(version=9)))}
        assertThrows(Exception::class.java){Transfer.restore("{}")}
    }
    @Test fun damagedBackupCannotSilentlyEraseClasses() {
        val text=Transfer.backup(Backup(1,p,Portable()))
        assertThrows(Exception::class.java) { Transfer.restore(text.substringBefore("\"slots\":")+"\"breaks\":"+text.substringAfter("\"breaks\":")) }
        assertThrows(Exception::class.java) { Transfer.restore(text.replace("\"id\":\"one\",","")) }
    }
    @Test fun classicSupportsMultipleAssignedTeachers() {
        val pair=p.copy(teachers=p.teachers+Teacher("U","Uma","UU"),slots=listOf(first.copy(teachers=listOf("T","U"))))
        val roundtrip=Transfer.markdown(Transfer.classic(pair))
        assertEquals("Taylor + Uma",roundtrip.schedule().classes.single().lecturers)
    }
    @Test fun classicRoundtrip() {
        val doc=Transfer.classic(p)
        val hidden=doc.replace("| version | 1 |","| version | 1 |\n| holidays | Monday |")
        val migrated=Transfer.markdown(hidden)
        assertEquals(1,migrated.slots.size)
        assertEquals(0,migrated.schedule().classes.size)
        assertEquals("West",Transfer.markdown(doc).schedule().classes.single().location)
    }
}
