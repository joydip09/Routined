package app.routined

import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class LocalCancellationDeviceTest {
    @Test fun canceledSessionSurvivesRefreshAndStaysWithItsSource() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        require(context.packageName.endsWith(".integration"))
        val text = """
            ## Settings
            | Key | Value |
            | --- | --- |
            | version | 1 |
            | timezone | UTC |
            | start | 2020-01-01 |
            ## Courses
            | Code | Name |
            | --- | --- |
            | A | Analysis |
            ## Faculty
            | Initial | Name |
            | --- | --- |
            | T | Taylor |
            ## Classes
            | Day | Start | End | Course | Lecturers | Location |
            | --- | --- | --- | --- | --- | --- |
            | Monday | 10:00 | 11:00 | A | T | Room 1 |
        """.trimIndent()
        val a = RoutineCache.parse("fixture:a",text)
        val now = Instant.now()
        val first = ScheduleTimeline.upcoming(a.base,now).first().target()
        try {
            assertNull(first.resolve(a.change(context,first,true)))
            val edited = RoutineCache.parse(a.source,text.replace("Room 1","Room 2"))
            assertNull(first.resolve(edited.display(context)))
            assertNotNull(first.resolve(a.copy(source="fixture:b").display(context)))
            assertEquals("Room 2",first.resolve(edited.change(context,first,false))?.lesson?.location)
        } finally { a.change(context,first,false) }
    }
}
