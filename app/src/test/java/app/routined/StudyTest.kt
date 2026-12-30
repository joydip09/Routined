package app.routined

import org.junit.Test
import org.junit.Assert.*
import java.time.*

class StudyTest {
    private val course=Course("a","Algebra")
    private val slot=Slot("s","a",1,"09:00","10:00")
    private val plan=Plan(Term("term","Winter","UTC","2027-01-04","2027-01-25"),listOf(course),slots=listOf(slot))
    private val now=Instant.parse("2027-01-11T10:00:00Z")
    @Test fun endBoundaryAndCorrections() {
        val before=plan.progress(Study(),now.minusSeconds(1)).stats("a")
        assertEquals(1,before.held);assertEquals(3,before.remaining)
        val report=plan.progress(Study(),now)
        val row=report.past.first()
        val yes=Study().mark(row.copy(status="Attended"),now)
        val totals=plan.progress(yes,now).stats("a")
        assertEquals(2,totals.held);assertEquals(1,totals.unmarked);assertEquals(50,totals.percent)
        val no=yes.mark(row.copy(status="Absent"),now)
        assertEquals(1,plan.progress(no,now).stats("a").absent)
        assertEquals(1,plan.progress(no.mark(row.copy(canceled=true),now),now).stats("a").held)
        assertThrows(IllegalArgumentException::class.java){yes.mark(row,now.minusSeconds(9999999))}
    }
    @Test fun frozenHistorySurvivesSeriesDeletion() {
        val history=plan.freeze(Study(),now)
        val edited=plan.copy(slots=emptyList())
        assertEquals(2,edited.progress(history,now).stats("a").held)
        assertEquals(0,edited.progress(history,now).stats("a").remaining)
        assertNull(plan.copy(term=plan.term.copy(end="")).progress(Study(),now).stats("a").remaining)
    }
    @Test fun cancellationsVacationAndMakeup() {
        val p=plan.copy(skips=listOf(Skip("s","2027-01-04")),breaks=listOf(BreakPeriod(start="2027-01-11",end="2027-01-18")),slots=listOf(slot,slot.copy(id="m",date="2027-01-09",day=6)))
        val stats=p.progress(Study(),now).stats("a")
        assertEquals(1,stats.held);assertEquals(1,stats.remaining)
        assertNull(plan.progress(Study(),Instant.EPOCH).stats("a").percent)
    }
    @Test fun privateBackupSupportsBothVersions() {
        val history=plan.freeze(Study(notes=listOf(Memo(course="a",text="secret"))),now)
        val data=Archive(2,plan,Portable(),history,true)
        assertEquals(data,Transfer.readArchive(Transfer.archive(data)))
        assertEquals(Study(),Transfer.readArchive(Transfer.backup(Backup(1,plan,Portable()))).study)
        assertFalse(Transfer.share(plan).contains("secret"))
        assertThrows(Exception::class.java) { Transfer.readArchive(Transfer.archive(data).replace("\"course\":\"a\"","\"course\":\"gone\"")) }
    }
    @Test fun displayClockDoesNotChangeSchedule() {
        assertEquals("12:00 AM",clockText("00:00",true));assertEquals("12:00 PM",clockText("12:00",true))
        assertEquals("1:20 PM",clockText("13:20",true));assertEquals("13:20",clockText("13:20",false))
        assertTrue(WidgetPresenter.build(plan.schedule(),Instant.parse("2027-01-04T08:00:00Z"),true).time.contains("9:00 AM"))
    }
    @Test fun notesAreIndependentAndNeverReplayExpiredReminders() {
        val zone=ZoneId.of("Asia/Dhaka")
        val note=Memo(course="a",text="Lab",due="2027-01-11T16:01")
        val notes=listOf(note,note.copy(id="done",done=true),note.copy(id="late",due="2027-01-11T16:00"),note.copy(id="none",due=""))
        assertEquals(mapOf(note.id to now.plusSeconds(60).toEpochMilli()),upcomingNotes(notes,zone,now))
        assertTrue(upcomingNotes(notes,zone,now.plusSeconds(60)).isEmpty())
    }
    @Test fun futureOnlyEditCannotDuplicateCompletedOccurrence() {
        val moved=plan.copy(slots=listOf(slot.copy(from="11:00",until="12:00")))
        val s=plan.historyAfterEdit(moved,Study(),now)
        assertEquals(2,moved.progress(s,now).stats("a").held)
        assertTrue(moved.withHistory(s,now).lessonsOn(now.atZone(ZoneOffset.UTC).toLocalDate()).none { it.start==LocalTime.of(11,0) })
    }
    @Test fun laterSeriesChangeDoesNotInventMissingHistory() {
        val p=plan.copy(slots=listOf(slot.copy(day=2)))
        val saved=plan.historyAfterEdit(p,Study(),now)
        assertEquals(listOf("2027-01-04","2027-01-11"),p.progress(saved,now).past.map { it.date })
    }
    @Test fun oneOffMovedToAnotherCourseCountsOnlyOnce() {
        val p=plan.copy(courses=listOf(course,Course("b","Biology")),slots=listOf(slot,slot.copy(id="m",day=2,course="b",date="2027-01-05",origin="s",original="2027-01-04")))
        val report=p.progress(Study(),now)
        assertEquals(1,report.stats("b").held);assertEquals(1,report.stats("a").held)
        assertEquals(0,report.stats("b").remaining)
    }
    @Test fun invalidHistoryCannotHideTheTerm() {
        assertThrows(Exception::class.java){ Study(through=Long.MAX_VALUE).validate(plan) }
        assertThrows(Exception::class.java){ Study(notes=listOf(Memo(course="a",text=" "))).validate(plan) }
    }
    @Test fun earlierWeekdaysStayInSameWeek() {
        val sunday=LocalDate.parse("2026-12-27")
        for(i in 0L..6) for(j in 0L..6) {
            val anchor=sunday.plusDays(i);val day=sunday.plusDays(j).dayOfWeek
            assertEquals(sunday.plusDays(j),weekDate(anchor,day))
        }
    }
}
