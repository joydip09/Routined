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
        // Device-state tests are opt-in. Never put the phone to sleep in the normal suite.
        val mode=InstrumentationRegistry.getArguments().getString("alarmScreen","normal")
        require(mode in setOf("normal","unlocked","off","locked","fallback"))
        fun shell(cmd:String) = android.os.ParcelFileDescriptor.AutoCloseInputStream(inst.uiAutomation.executeShellCommand(cmd)).use { String(it.readBytes()) }
        val power=c.getSystemService(android.os.PowerManager::class.java)
        val keyguard=c.getSystemService(android.app.KeyguardManager::class.java)
        if(mode!="normal") {
            val access=if(mode=="fallback") "deny" else "allow"
            shell("cmd appops set --uid ${c.packageName} USE_FULL_SCREEN_INTENT $access")
            shell("cmd appops set ${c.packageName} SYSTEM_ALERT_WINDOW $access")
            shell("input keyevent KEYCODE_HOME")
        }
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
            PlannerStore.save(c,Transfer.markdown(source.readText()),0)
            source.delete()
            waitFor("not scheduled") { alarms.getLong("wakeAt",0)==due.toEpochMilli() }
            if(mode=="off" || mode=="locked") {
                shell("input keyevent KEYCODE_SLEEP")
                waitFor("not asleep and locked") { !power.isInteractive && keyguard.isKeyguardLocked }
            }
            if(mode!="normal") {
                val remaining=due.toEpochMilli()-System.currentTimeMillis()-3000L
                if(remaining>0) Thread.sleep(remaining)
                if(mode=="locked") {
                    shell("input keyevent KEYCODE_WAKEUP")
                    waitFor("lock screen did not light",2) { power.isInteractive }
                }
                assertEquals("pre-alarm display",mode!="off",power.isInteractive)
                assertEquals("pre-alarm lock",mode=="locked" || mode=="off",keyguard.isKeyguardLocked)
            }
            waitFor("alarm date not consumed",95) { date.toString() in c.wakeOptions().consumed }
            waitFor("no foreground alarm after vacation") { notice()!=null }
            Thread.sleep(1000)
            assertNotNull("expired vacation stopped ringing",notice())
            assertTrue(c.wakeOptions().consumed.contains(date.toString()))
            assertTrue(Instant.now()>=due)
            if(mode!="normal") {
                fun visible()=power.isInteractive && shell("dumpsys window displays").lineSequence().any {
                    it.contains("mCurrentFocus=") && it.contains(c.packageName) && it.contains("WakeActivity")
                }
                if(mode=="fallback") assertFalse(visible()) else {
                    waitFor("$mode: notification present but no focused alarm; interactive=${power.isInteractive}, full=${c.fullScreenAllowed()}") { visible() }
                    if(mode=="locked" || mode=="off") assertTrue(keyguard.isKeyguardLocked)
                }
                notice()!!.actions.first { it.title.toString()=="Dismiss" }.actionIntent.send()
                waitFor("alarm failed to close") { notice()==null && !visible() }
                return
            }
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
            PlannerStore.db(c).clearAllTables()
        }
    }
}
