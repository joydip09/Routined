package app.routined

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.*
import java.time.temporal.ChronoUnit
import org.junit.Assert.*
import org.junit.Test

class WakeDeliveryDeviceTest {
    private fun waitFor(label:String,seconds:Long=8,condition:()->Boolean) {
        val end=android.os.SystemClock.elapsedRealtime()+seconds*1000
        while(!condition()) {
            if(android.os.SystemClock.elapsedRealtime()>end) fail(label)
            Thread.sleep(100)
        }
    }
    @Test fun exactWakeRingsOnceAndSnoozeCanBeDisabled() {
        val inst=InstrumentationRegistry.getInstrumentation()
        val c=inst.targetContext
        require(c.packageName.endsWith(".integration"))
        if(Build.VERSION.SDK_INT>=33) inst.uiAutomation.grantRuntimePermission(c.packageName,Manifest.permission.POST_NOTIFICATIONS)
        android.os.ParcelFileDescriptor.AutoCloseInputStream(inst.uiAutomation.executeShellCommand("cmd appops set --uid ${c.packageName} SCHEDULE_EXACT_ALARM allow")).use { it.readBytes() }
        c.ensureAlarmChannel()
        val silent=File(c.filesDir,"silence.wav")
        val wav=ByteBuffer.allocate(16044).order(ByteOrder.LITTLE_ENDIAN)
        wav.put("RIFF".toByteArray()).putInt(16036).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(8000).putInt(16000).putShort(2).putShort(16).put("data".toByteArray()).putInt(16000)
        silent.writeBytes(wav.array())
        val source=File(c.filesDir,"last-valid.md")
        val prefs=c.wakePrefs()
        val alarms=c.getSharedPreferences("scheduled_alarms",0)
        val nm=c.getSystemService(NotificationManager::class.java)
        fun notice()=nm.activeNotifications.firstOrNull { it.id==5001 }?.notification
        val now=Instant.now()
        val due=now.plusSeconds(75).truncatedTo(ChronoUnit.MINUTES)
        val time=due.plusSeconds(2400)
        val start=listOf("UTC","Asia/Dhaka").map { time.atZone(ZoneId.of(it)) }.first { it.hour in 1..22 }
        val date=start.toLocalDate()
        try {
            source.writeText("""
                ## Settings
                | Key | Value |
                | --- | --- |
                | version | 1 |
                | timezone | ${start.zone.id} |
                | start | ${date.minusDays(10)} |
                | vacation_start | ${date.minusDays(7)} |
                | vacation_end | ${date.minusDays(1)} |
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
                | ${start.dayOfWeek} | ${start.toLocalTime()} | ${start.plusMinutes(30).toLocalTime()} | A | T | Studio |
            """.trimIndent())
            c.getSharedPreferences("MainActivity",0).edit().putBoolean("reminders_enabled",false).commit()
            prefs.edit().clear().putString("sound",Uri.fromFile(silent).toString()).putBoolean("vibrate",false).putBoolean("enabled",true).commit()
            RoutineAlarmScheduler.requestRebuild(c)
            waitFor("not scheduled") { alarms.getLong("wakeAt",0)==due.toEpochMilli() }
            waitFor("alarm date not consumed",95) { date.toString() in c.wakeOptions().consumed }
            waitFor("no foreground alarm after vacation") { notice()!=null }
            Thread.sleep(1000)
            assertNotNull("expired vacation stopped ringing",notice())
            assertTrue(c.wakeOptions().consumed.contains(date.toString()))
            assertTrue(Instant.now()>=due)
            val snooze=notice()!!.actions.first { it.title.toString().contains("Snooze") }
            snooze.actionIntent.send()
            waitFor("no snooze") { notice()==null && c.wakeOptions().snooze!=null && alarms.getLong("wakeAt",0)==c.wakeOptions().snooze?.at?.toEpochMilli() }
            c.saveWake(c.wakeOptions().copy(enabled=false))
            waitFor("disabled snooze still active") { alarms.getLong("wakeAt",0)==0L && c.wakeOptions().snooze==null }
            c.saveWake(c.wakeOptions().copy(enabled=true))
            waitFor("same day rang twice") { alarms.getLong("wakeAt",0)>time.toEpochMilli() }
            val next=alarms.getLong("wakeAt",0)
            val activity=inst.startActivitySync(Intent(c,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            try {
                inst.runOnMainSync { WakeService.ring(c,null) }
                waitFor("preview not running") { notice()!=null }
                notice()!!.actions.first { it.title.toString()=="Dismiss" }.actionIntent.send()
                waitFor("dismiss failed") { notice()==null }
                val previewStart=android.os.SystemClock.elapsedRealtime()
                inst.runOnMainSync { WakeService.ring(c,null) }
                waitFor("second preview not running") { notice()!=null }
                waitFor("preview did not time out",20) { notice()==null }
                assertTrue(android.os.SystemClock.elapsedRealtime()-previewStart>=14500L)
                assertEquals(next,alarms.getLong("wakeAt",0))
            } finally { inst.runOnMainSync { activity.finish() } }
        } finally {
            c.stopService(Intent(c,WakeService::class.java));prefs.edit().clear().commit()
            source.delete();silent.delete();RoutineAlarmScheduler.reconcile(c,null)
        }
    }
}
