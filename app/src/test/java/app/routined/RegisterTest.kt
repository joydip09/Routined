package app.routined

import org.junit.Test
import org.junit.Assert.*
import java.time.Instant

class RegisterTest {
    @Test fun legacyBackupOnlyResolvesVerifiableHistory() {
        val original=Archive(2,p,Portable(),p.freeze(Study(),now),false)
        val file=Transfer.archive(original)
        assertFalse(file.contains("teacherIds"))
        assertEquals(original,Transfer.readArchive(file))
        val detached=Transfer.readArchive(Transfer.archive(original.copy(routine=p.copy(slots=emptyList()))))
        assertTrue(detached.study.rows.all { it.attribution==2 && it.teacherIds.isEmpty() })
        assertEquals(60,detached.study.minimum)
        assertThrows(Exception::class.java){Transfer.readArchive(Transfer.archive(original.copy(version=3)).replace("\"minimum\":60,",""))}
    }
    @Test fun cancellationsAndDatedExceptionsSkipOriginalTeachers() {
        val substitute=s.copy(id="m",day=2,date="2027-01-19",origin="s",original="2027-01-18",teachers=listOf("b"))
        val plan=p.copy(slots=listOf(s,substitute),skips=listOf(Skip("s","2027-01-25")))
        val report=plan.progress(Study(),now)
        assertEquals(0,report.byTeacher("c","a").remaining)
        assertEquals(1,report.byTeacher("c","b").remaining)
        val row=report.past.first().copy(teacherIds=listOf("b"),status="Absent")
        val hidden=Study().mark(row.copy(canceled=true),now)
        assertEquals(1,plan.progress(hidden,now).byTeacher("c","b").held)
        assertEquals(1,plan.progress(hidden.mark(row,now),now).byTeacher("c","b").absent)
        val vacation=plan.copy(breaks=listOf(BreakPeriod(start=substitute.date,end=substitute.date)))
        assertEquals(0,vacation.progress(Study(),now).byTeacher("c","b").remaining)
    }
    @Test fun previewDoesNotTransferTheRunningClass() {
        assertEquals("2027-01-18" to 2,p.transferWindow("s",now.minusSeconds(30)))
        val edited=p.copy(skips=listOf(Skip("s","2027-01-18")))
        assertEquals("2027-01-25" to 1,edited.transferWindow("s",now))
        assertEquals("55.6%",percentText(5,9))
        assertEquals("59.9%",percentText(5999,10000))
    }
    @Test fun uncertainLegacyNeverClaimsFailure() {
        val r=p.progress(Study(),now).past.first().copy(status="Absent",attribution=0,teacherIds=emptyList())
        assertEquals(listOf("a","b"),p.resolveHistory(listOf(r)).single().teacherIds)
        val old=p.resolveHistory(listOf(r.copy(staff="Someone else"))).single()
        assertEquals(2,old.attribution)
        assertTrue(p.progress(Study(rows=listOf(old)),now).registers.getValue("c").all { it.advice.risk==Risk.REVIEW })
    }
    @Test fun earlierTeacherWarningsAndCourseIsolation() {
        val plan=p.copy(courses=p.courses+Course("other","Art"),slots=listOf(s,s.copy(id="art",day=2,course="other")))
        val records=plan.freeze(Study(),now)
        val marked=records.copy(rows=records.rows.map { it.copy(status=if(it.course=="c") "Absent" else "Attended") })
        val result=plan.copy(slots=plan.slots.drop(1)).progress(marked,now)
        assertTrue(result.registers.getValue("c").all { it.advice.risk==Risk.SHORT && it.next==null })
        assertTrue(result.registers.getValue("other").all { it.advice.risk==Risk.NEXT })
    }
    @Test fun indicatorTracksFractionAndRtl() {
        assertEquals(150f,pillX(listOf(100f,200f,300f),0.5f))
        assertEquals(175f,pillX(listOf(300f,200f,100f),1.25f))
        assertEquals(100f,pillX(listOf(100f,200f),-0.1f))
    }
    private val s=Slot("s","c",1,"09:00","10:00",listOf("a","b"),"R")
    private val p=Plan(Term("term","Winter","UTC","2027-01-04","2027-01-25"),listOf(Course("c","Math","M")),
        listOf(Teacher("a","Taylor","T"),Teacher("b","Smith","S")),listOf(s))
    private val now=Instant.parse("2027-01-11T10:00:00Z")
    @Test fun jointCorrectionAndSubstituteMakeup() {
        val plan=p.copy(slots=listOf(s,s.copy(id="extra",teachers=listOf("b"),day=2,date="2027-01-05")))
        val progress=plan.progress(Study(),now)
        assertEquals(3,progress.stats("c").held)
        assertEquals(2,progress.byTeacher("c","a").held)
        assertEquals(3,progress.byTeacher("c","b").held)
        val r=progress.past.first().copy(teacherIds=listOf("a"),status="Absent")
        val changed=plan.progress(Study().mark(r,now),now)
        assertEquals(1,changed.byTeacher("c","a").absent)
        assertEquals(2,changed.byTeacher("c","b").held)
        assertEquals(3,changed.stats("c").held)
    }
    @Test fun ongoingTransferOnlyChangesFuture() {
        val edited=p.copy(slots=listOf(s.copy(teachers=listOf("b"))))
        val active=now.minusSeconds(60)
        val study=p.historyAfterEdit(edited,Study(),active)
        val current=edited.progress(study,active).byTeacher("c","a")
        assertEquals(1,current.held);assertEquals(1,current.remaining)
        val done=edited.progress(study,now)
        assertEquals(2,done.byTeacher("c","a").held);assertEquals(0,done.byTeacher("c","a").remaining)
        assertEquals(2,done.byTeacher("c","b").remaining)
        assertEquals(2,done.stats("c").held)
    }
    @Test fun longBreakAndDistantOpenEndedMakeup() {
        val plan=p.copy(term=p.term.copy(end=""),slots=listOf(s.copy(teachers=listOf("a")),s.copy(id="m",day=5,date="2027-12-31",teachers=listOf("b"))),breaks=listOf(BreakPeriod(start="2027-01-12",end="2027-02-28")))
        val report=plan.progress(Study(),now)
        assertNull(report.byTeacher("c","a").remaining)
        assertEquals("2027-03-01",report.next["c" to "a"]?.second)
        assertEquals("2027-12-31",report.next["c" to "b"]?.second)
    }
    @Test fun privateMinimumAndAttribution() {
        val data=Archive(3,p,Portable(),p.freeze(Study(minimum=75),now),true)
        assertEquals(data,Transfer.readArchive(Transfer.archive(data)))
        for(file in listOf(Transfer.share(p),Transfer.classic(p))) assertFalse(file.contains("minimum") || file.contains("teacherIds"))
        assertThrows(Exception::class.java){Transfer.readArchive(Transfer.archive(data.copy(study=Study(minimum=0))))}
        assertThrows(Exception::class.java){Study(listOf(data.study.rows.first().copy(teacherIds=listOf("gone")))).validate(p)}
    }
    @Test fun exactMinimumAndRecovery() {
        assertEquals(1,Totals(8,5,3,2).advice(60,true).needed)
        assertEquals(Risk.NEXT,Totals(8,5,3,2).advice(60,true).risk)
        assertEquals(Risk.OK,Totals(9,6,3,1).advice(60,true).risk)
        assertEquals(Risk.NEXT,Totals(10,6,4,null).advice(60,true).risk)
        assertEquals(Risk.OK,Totals(10,6,4,0).advice(60,false).risk)
        assertEquals(Risk.LOW,Totals(8,4,4,2).advice(60,true).risk)
        assertEquals(Risk.SHORT,Totals(8,3,5,2).advice(60,true).risk)
        assertEquals(Risk.REVIEW,Totals(8,4,0,2).advice(60,true).risk)
        assertEquals(2,Totals(8,6,2,2).advice(75,true).needed)
        assertEquals(Risk.OK,Totals(0,0,0,2).advice(100,true).risk)
        assertEquals(Risk.NEXT,Totals(1,1,0,2).advice(100,true).risk)
        assertEquals(Risk.SHORT,Totals(99,59,40,0).advice(60,false).risk)
    }
}
