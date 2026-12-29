package app.routined

import android.Manifest
import android.app.*
import android.content.Context
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import java.time.*
import java.time.temporal.ChronoUnit
import org.junit.Assert.*
import org.junit.Test

class WakeDeviceTest {
    @Test fun independentWakeAlarmIsIncrementalAndSkippable() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val c = inst.targetContext
        require(c.packageName.endsWith(".integration"))
        if (Build.VERSION.SDK_INT >= 33) inst.uiAutomation.grantRuntimePermission(c.packageName,Manifest.permission.POST_NOTIFICATIONS)
        android.os.ParcelFileDescriptor.AutoCloseInputStream(inst.uiAutomation.executeShellCommand("cmd appops set --uid ${c.packageName} SCHEDULE_EXACT_ALARM allow")).use { it.readBytes() }
        val prefs=c.getSharedPreferences("MainActivity",0)
        val wake=c.getSharedPreferences("wake",0)
        val state=c.getSharedPreferences("scheduled_alarms",0)
        val start=ZonedDateTime.now(ZoneOffset.UTC).plusHours(2).truncatedTo(ChronoUnit.MINUTES).let { if(it.hour==23 && it.minute>=30) it.plusHours(1) else it }
        val date=start.toLocalDate()
        val s=Schedule(ZoneOffset.UTC,date,null,listOf(Lesson(date.dayOfWeek,start.toLocalTime(),start.plusMinutes(30).toLocalTime(),"A","Analysis","Taylor","Lab")))
        prefs.edit().putBoolean("reminders_enabled",false).commit()
        wake.edit().clear().putBoolean("enabled",true).commit()
        try {
            synchronized(RoutineAlarmScheduler) {
            RoutineAlarmScheduler.reconcile(c,s)
            val at=start.minusMinutes(40).toInstant().toEpochMilli()
            assertEquals(at,state.getLong("wakeAt",0))
            assertTrue(state.getStringSet("ids",emptySet()).orEmpty().isEmpty())
            val count=state.getLong("operations",0)
            assertTrue(count>0)
            RoutineAlarmScheduler.reconcile(c,s)
            assertEquals(count,state.getLong("operations",0))
            val edited=s.copy(classes=s.classes.map { it.copy(location="West") })
            RoutineAlarmScheduler.reconcile(c,edited)
            assertEquals(count,state.getLong("operations",0))
            val closed=s.copy(vacation=date..date.plusWeeks(4))
            RoutineAlarmScheduler.reconcile(c,closed)
            assertEquals(start.plusWeeks(5).minusMinutes(40).toInstant().toEpochMilli(),state.getLong("wakeAt",0))
            RoutineAlarmScheduler.reconcile(c,s)
            assertEquals(at,state.getLong("wakeAt",0))
            prefs.edit().putBoolean("reminders_enabled",true).putInt("reminder_minutes",10).commit()
            RoutineAlarmScheduler.reconcile(c,s)
            val ids=state.getStringSet("ids",emptySet()).orEmpty().toSet()
            assertTrue(ids.isNotEmpty())
            val withReminders=state.getLong("operations",0)
            prefs.edit().putInt("reminder_minutes",15).commit()
            RoutineAlarmScheduler.reconcile(c,s)
            assertEquals(withReminders+ids.size,state.getLong("operations",0))
            assertEquals(at,state.getLong("wakeAt",0))
            prefs.edit().putBoolean("reminders_enabled",false).putInt("reminder_minutes",10).commit()
            wake.edit().putStringSet("consumed",setOf(date.toString())).commit()
            RoutineAlarmScheduler.reconcile(c,s)
            assertEquals(start.plusWeeks(1).minusMinutes(40).toInstant().toEpochMilli(),state.getLong("wakeAt",0))
            wake.edit().putBoolean("enabled",false).commit()
            RoutineAlarmScheduler.reconcile(c,s)
            assertEquals(0L,state.getLong("wakeAt",0))
            }
        } finally {
            wake.edit().clear().commit()
            RoutineAlarmScheduler.reconcile(c,null)
        }
    }
}
