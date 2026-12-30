package app.routined

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.AtomicFile
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Runs only in a separate test application ID, never against the user's installed routine. */
@RunWith(AndroidJUnit4::class)
class ReminderDeliveryDeviceTest {
    @Test fun exactAlarmDeliversSyntheticReminder() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        assertTrue("Use -PisolatedDeviceTest=true; never run against the personal app", context.packageName.endsWith(".integration"))
        if (Build.VERSION.SDK_INT >= 33) instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        android.os.ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand("cmd appops set --uid ${context.packageName} SCHEDULE_EXACT_ALARM allow")
        ).bufferedReader().use { it.readText() }
        assertTrue("Exact alarm permission was not granted to the isolated test app", canUseExactAlarms(context))
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("class_reminders", "Test reminders", NotificationManager.IMPORTANCE_LOW))
        val zone = listOf(ZoneId.of("Asia/Dhaka"), ZoneId.of("UTC"))
            .first { ZonedDateTime.now(it).plusMinutes(11).hour < 21 }
        val now = ZonedDateTime.now(zone)
        val firstStart = now.plusMinutes(11).truncatedTo(ChronoUnit.MINUTES)
        val start = if (java.time.Duration.between(now.toInstant(), firstStart.toInstant().minusSeconds(600)).seconds < 10) firstStart.plusMinutes(1) else firstStart
        val end = start.plusMinutes(40)
        val later = start.plusHours(1)
        val laterEnd = later.plusMinutes(40)
        assertEquals("Test needs a session on one local calendar day", start.toLocalDate(), end.toLocalDate())
        val day = start.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
        val markdown = """
            # Test
            ## Settings
            | Key | Value |
            | --- | --- |
            | version | 1 |
            | timezone | $zone |
            | start | ${now.toLocalDate()} |
            | end | ${start.toLocalDate()} |
            ## Courses
            | Code | Name |
            | --- | --- |
            | TEST 1 | Synthetic reminder |
            ## Faculty
            | Initial | Name |
            | --- | --- |
            | T | Test Lecturer |
            ## Classes
            | Day | Start | End | Course | Lecturers | Location |
            | --- | --- | --- | --- | --- | --- |
            | $day | ${start.toLocalTime()} | ${end.toLocalTime()} | TEST 1 | T | Test Room |
            | $day | ${later.toLocalTime()} | ${laterEnd.toLocalTime()} | TEST 1 | T | Test Room |
            ## Changes
            | Date | Action | Start | End | Course | Lecturers | Location |
            | --- | --- | --- | --- | --- | --- | --- |
            | ${start.toLocalDate()} | room | ${start.toLocalTime()} | | TEST 1 | | New Studio |
        """.trimIndent()
        val file = AtomicFile(File(context.filesDir, "last-valid.md"))
        val output = file.startWrite()
        try { output.write(markdown.toByteArray()); file.finishWrite(output) } catch (e: Exception) { file.failWrite(output); throw e }
        context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE).edit().putBoolean("reminders_enabled", true).putInt("reminder_minutes", 10).commit()
        val expected = start.toInstant().minusSeconds(600)
        try {
            manager.createNotificationChannel(NotificationChannel("course_notes","Course notes",NotificationManager.IMPORTANCE_LOW))
            val plan=Transfer.markdown(markdown)
            val memo=Memo(course=plan.courses.first().id,text="Private example",due=expected.atZone(zone).toLocalDateTime().toString())
            PlannerStore.save(context,plan,0,replacement=Study(notes=listOf(memo)))
            file.delete()
            val expectedId = "routined://class/${start.toInstant().epochSecond}"
            val alarmState = context.getSharedPreferences("scheduled_alarms", Context.MODE_PRIVATE)
            val setupDeadline = Instant.now().plusSeconds(8)
            while (expectedId !in alarmState.getStringSet("ids", emptySet()).orEmpty() && Instant.now().isBefore(setupDeadline)) Thread.sleep(100)
            assertTrue("The receiver did not rebuild the expected alarm from the cached routine", expectedId in alarmState.getStringSet("ids", emptySet()).orEmpty())
            val laterId = "routined://class/${later.toInstant().epochSecond}"
            assertTrue("The later reminder was not scheduled", laterId in alarmState.getStringSet("ids", emptySet()).orEmpty())
            val deadline = expected.plusSeconds(35)
            var observed: Instant? = null
            while (Instant.now().isBefore(deadline)) {
                if (manager.activeNotifications.any { it.notification.extras.getCharSequence("android.title")?.contains("Synthetic reminder") == true }) {
                    observed = Instant.now(); break
                }
                Thread.sleep(250)
            }
            assertNotNull("A scheduled synthetic reminder did not appear before the deadline", observed)
            val lag = java.time.Duration.between(expected, observed).toMillis()
            Log.i("RoutinedDeviceTest", "Exact reminder delivered; observed lag=${lag}ms")
            assertTrue("Reminder was observed too early or more than 30 seconds late: ${lag}ms", lag in 0..30_000)
            val notification = manager.activeNotifications.first { it.notification.extras.getCharSequence("android.title")?.contains("Synthetic reminder") == true }.notification
            assertTrue(notification.extras.getCharSequence("android.text").toString().contains("New Studio"))
            val cutoff=Instant.now().plusSeconds(10)
            while(manager.activeNotifications.none { it.tag=="posted:${memo.id}" } && Instant.now()<cutoff) Thread.sleep(100)
            val note=manager.activeNotifications.first { it.tag=="posted:${memo.id}" }.notification
            assertFalse(note.extras.getCharSequence("android.text").toString().contains(memo.text))
            val activity = instrumentation.startActivitySync(android.content.Intent(context,MainActivity::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            try {
                notification.contentIntent.send()
                awaitDetail("New Studio")
                note.contentIntent.send()
                awaitDetail("Private example","Save note")
            } finally { instrumentation.runOnMainSync { activity.finish() } }
            context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE).edit().putBoolean("reminders_enabled", false).commit()
            RoutineAlarmScheduler.requestRebuild(context)
            val disableDeadline = Instant.now().plusSeconds(8)
            while (laterId in alarmState.getStringSet("ids", emptySet()).orEmpty() && Instant.now().isBefore(disableDeadline)) Thread.sleep(100)
            assertFalse("Disabling reminders left the later reminder scheduled", laterId in alarmState.getStringSet("ids", emptySet()).orEmpty())
        } finally {
            context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE).edit().putBoolean("reminders_enabled", false).commit()
            RoutineAlarmScheduler.reconcile(context, null)
            manager.cancelAll()
            PlannerStore.db(context).clearAllTables()
            file.delete()
        }
    }
}
