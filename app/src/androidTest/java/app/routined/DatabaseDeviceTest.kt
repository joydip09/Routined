package app.routined

import androidx.test.platform.app.InstrumentationRegistry
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class DatabaseDeviceTest {
    private val context=InstrumentationRegistry.getInstrumentation().targetContext.also { require(it.packageName.endsWith(".integration")) }
    private val db=PlannerStore.db(context)
    private val plan=Plan(Term(name="Semester",zone="UTC",start="2026-01-01",holidays=listOf(5,6)),
        listOf(Course("A","Analysis")),listOf(Teacher("T","Taylor",phone="private")),
        listOf(Slot("a","A",1,"09:00","10:00",listOf("T"))),
        listOf(BreakPeriod(start="2027-04-10",end="2027-04-12")),listOf(Skip("a","2027-01-04")))
    @Test fun marksAndNotesSurviveAnEditButNotReplacement() {
        try {
            val a=db.commit(plan,0)
            val mark=plan.progress(Study(),Instant.parse("2026-01-06T00:00:00Z")).past.single().copy(status="Absent")
            val study=Study(rows=listOf(mark),notes=listOf(Memo(course="A",text="Private")))
            val b=db.changeStudy(a,study)
            assertEquals(b,db.data().load())
            val c=db.commit(plan.copy(slots=emptyList(),skips=emptyList()),b.revision.number)
            assertTrue(mark in c.study.rows)
            assertEquals(study.notes,c.study.notes)
            assertEquals(Study(),db.commit(plan,c.revision.number,replacement=Study()).study)
        } finally { db.clearAllTables() }
    }
    @Test fun privateTeacherCorrectionAndMinimumSurviveRestore() {
        try {
            val initial=db.commit(plan,0,minimum=75)
            val row=plan.progress(initial.study,Instant.parse("2026-01-06T00:00:00Z")).past.single()
            assertEquals(listOf("T"),row.teacherIds)
            val updated=db.changeStudy(initial,initial.study.copy(rows=listOf(row.copy(teacherIds=emptyList(),status="Absent"))))
            val data=Transfer.readArchive(Transfer.archive(Archive(3,plan,Portable(),updated.study,false)))
            db.commit(plan,updated.revision.number,replacement=data.study)
            assertEquals(updated.study,db.data().load()!!.study)
            assertEquals(75,db.data().load()!!.study.minimum)
        } finally { db.clearAllTables() }
    }
    @Test fun staleWriteAndInterruptedSavePreserveCommittedRows() {
        try {
            val first=db.commit(plan,0,step=3)
            assertEquals(first,db.data().load())
            try { db.runInTransaction(Runnable { db.data().clearTeachers();db.data().clearTerm();error("interrupted") });fail() }
            catch(e:IllegalStateException) { assertEquals("interrupted",e.message) }
            assertEquals(first,db.data().load())
            try { db.commit(Plan(plan.term),0);fail() } catch(e:IllegalStateException) { assertTrue(e.message.orEmpty().contains("changed")) }
            assertEquals(first,db.data().load())
            assertTrue(first.revision.pending)
        } finally { db.clearAllTables() }
    }
    @Test fun backupRestoresPreferencesWithoutOldSnooze() {
        val before=context.portable()
        try {
            val options=Portable("Dark","Coral",false,15,false,50,false,5,setOf("2027-01-02"))
            val backup=Transfer.restore(Transfer.backup(Backup(1,plan,options)))
            context.wakePrefs().edit().putString("snoozeCourse","old").commit()
            db.commit(backup.routine,0,backup.preferences)
            assertEquals(plan,PlannerStore.load(context)!!.plan)
            assertEquals(options,context.portable());assertNull(context.wakeOptions().snooze)
            assertEquals("",db.data().revision()!!.restore)
            assertTrue(cachedSchedule(context)!!.lessonsOn(LocalDate.parse("2027-01-04")).isEmpty())
        } finally { context.applyPortable(before);db.clearAllTables() }
    }
}
