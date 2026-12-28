package app.routined

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.AtomicFile
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val CLASS_ALARM = "app.routined.CLASS_ALARM"
private const val WIDGET_ALARM = "app.routined.WIDGET_ALARM"
private const val REBUILD_ALARMS = "app.routined.REBUILD_ALARMS"
private const val CHANNEL = "class_reminders"

fun cachedSchedule(context: Context): Schedule? = try {
    RoutineParser.parse(AtomicFile(File(context.filesDir, "last-valid.md")).openRead().bufferedReader().use { it.readText() })
} catch (_: Exception) { null }

fun canUseExactAlarms(context: Context): Boolean = Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
fun notificationsAllowed(context: Context): Boolean {
    val manager = context.getSystemService(NotificationManager::class.java)
    val channelBlocked = manager.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE
    return NotificationAccess.isUsable(
        appEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
        runtimeGranted = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
        channelBlocked = channelBlocked
    )
}

object RoutineAlarmScheduler {
    private fun pending(context: Context, action: String, data: Uri? = null, fill: Intent.() -> Unit = {}): PendingIntent {
        val intent = Intent(context, RoutineAlarmReceiver::class.java).setAction(action).setData(data).apply(fill)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
    private fun schedule(alarm: AlarmManager, context: Context, at: Long, operation: PendingIntent) {
        try {
            if (canUseExactAlarms(context)) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
            else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
        } catch (_: SecurityException) { alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation) }
    }
    @Synchronized
    fun reconcile(context: Context, schedule: Schedule?) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val state = context.getSharedPreferences("scheduled_alarms", Context.MODE_PRIVATE)
        state.getStringSet("ids", emptySet()).orEmpty().forEach { id ->
            manager.cancel(pending(context, CLASS_ALARM, Uri.parse(id)))
        }
        val ids = mutableSetOf<String>()
        val prefs = context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE)
        val now = Instant.now()
        if (schedule != null && prefs.getBoolean("reminders_enabled", true)) {
            val lead = prefs.getInt("reminder_minutes", 10).coerceIn(0, 1440)
            ReminderPlanner.plan(schedule, now, lead).forEach { entry ->
                val id = "routined://class/${entry.startsAt.epochSecond}"
                val operation = pending(context, CLASS_ALARM, Uri.parse(id)) {
                    putExtra("course", entry.lesson.course)
                    putExtra("title", entry.lesson.courseName)
                    putExtra("lecturers", entry.lesson.lecturers)
                    putExtra("location", entry.lesson.location)
                    putExtra("start", entry.startsAt.toEpochMilli())
                    putExtra("zone", schedule.timezone.id)
                }
                schedule(manager, context, entry.fireAt.toEpochMilli(), operation)
                ids.add(id)
            }
        }
        state.edit().putStringSet("ids", ids).apply()
        val widgetAlarm = pending(context, WIDGET_ALARM)
        manager.cancel(widgetAlarm)
        if (schedule != null) {
            val timeline = ScheduleTimeline.at(schedule, now)
            val boundary = listOfNotNull(timeline.current?.end?.toInstant(), timeline.next?.start?.toInstant()).filter { it.isAfter(now) }.minOrNull()
            if (boundary != null) schedule(manager, context, boundary.toEpochMilli(), widgetAlarm)
        }
    }
    fun requestRebuild(context: Context) {
        context.sendBroadcast(Intent(context, RoutineAlarmReceiver::class.java).setAction(REBUILD_ALARMS))
    }
}

class RoutineAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent.action == CLASS_ALARM) notifyClass(context, intent)
                RoutineAlarmScheduler.reconcile(context, cachedSchedule(context))
                updateAllRoutineWidgets(context)
            } finally { pending.finish() }
        }
    }
    private fun notifyClass(context: Context, intent: Intent) {
        if (!context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE).getBoolean("reminders_enabled", true)) return
        if (!notificationsAllowed(context)) return
        val start = intent.getLongExtra("start", 0L)
        if (start <= System.currentTimeMillis()) return // Never post a stale reminder after class begins.
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Class reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val zone = try { ZoneId.of(intent.getStringExtra("zone")) } catch (_: Exception) { ZoneId.systemDefault() }
        val time = Instant.ofEpochMilli(start).atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm"))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val course = intent.getStringExtra("course").orEmpty()
        val title = intent.getStringExtra("title").orEmpty()
        val text = "$time · ${intent.getStringExtra("location").orEmpty()} · ${intent.getStringExtra("lecturers").orEmpty()}"
        val notification = NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_week)
            .setContentTitle("$course · $title").setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_DEFAULT).build()
        try { manager.notify(intent.dataString.hashCode(), notification) } catch (_: SecurityException) { /* Permission changed while receiving. */ }
    }
}
