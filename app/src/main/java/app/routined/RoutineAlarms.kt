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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import java.time.Instant
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val CLASS_ALARM = "app.routined.CLASS_ALARM"
private const val WIDGET_ALARM = "app.routined.WIDGET_ALARM"
private const val WAKE_ALARM = "app.routined.WAKE_ALARM"
private const val REBUILD_ALARMS = "app.routined.REBUILD_ALARMS"
private const val CHANNEL = "class_reminders"

fun cachedSchedule(context: Context): Schedule? = PlannerStore.schedule(context)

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
    fun reconcile(context: Context, schedule: Schedule?, force: Boolean = false) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val state = context.getSharedPreferences("scheduled_alarms", Context.MODE_PRIVATE)
        val previous = state.getStringSet("ids", emptySet()).orEmpty()
        val edit = state.edit()
        val exact = canUseExactAlarms(context)
        var operations = state.getLong("operations",0)
        fun update(action: String, id: String, at: Long, course: String = "", start: Long = 0L): Boolean {
            val uri = if (action == CLASS_ALARM) Uri.parse(id) else null
            val signature = "$at:$exact:$start:$course"
            if (!force && at != 0L && state.getString(id,null) == signature) {
                val intent = Intent(context,RoutineAlarmReceiver::class.java).setAction(action).setData(uri)
                if (PendingIntent.getBroadcast(context,0,intent,PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE) != null) return true
            }
            if (at == 0L && !force && !state.contains(id) && id !in previous) return false
            operations++
            val op = pending(context,action,uri) {
                putExtra("course",course); putExtra("start",start); putExtra("due",at)
            }
            if (at == 0L) {
                manager.cancel(op); op.cancel(); edit.remove(id)
                return false
            }
            if (action == WAKE_ALARM) {
                val show = PendingIntent.getActivity(context,1,classIntent(context,ClassTarget(start/1000,course)),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                try { manager.setAlarmClock(AlarmManager.AlarmClockInfo(at,show),op) }
                catch (_: SecurityException) { edit.remove(id); return false }
            } else schedule(manager,context,at,op)
            edit.putString(id,signature)
            return true
        }
        val ids = mutableSetOf<String>()
        val prefs = context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE)
        val now = Instant.now()
        if (schedule != null && prefs.getBoolean("reminders_enabled", true)) {
            val lead = prefs.getInt("reminder_minutes", 10).coerceIn(0, 1440)
            ReminderPlanner.plan(schedule, now, lead).forEach { entry ->
                val id = "routined://class/${entry.startsAt.epochSecond}"
                update(CLASS_ALARM,id,entry.fireAt.toEpochMilli(),entry.lesson.key,entry.startsAt.toEpochMilli())
                ids.add(id)
            }
        }
        (previous - ids).forEach { update(CLASS_ALARM,it,0) }
        if (ids != previous) edit.putStringSet("ids",ids)
        val timeline = schedule?.let { ScheduleTimeline.at(it,now) }
        val boundary = listOfNotNull(timeline?.current?.end?.toInstant(),timeline?.next?.start?.toInstant()).minOrNull()
        update(WIDGET_ALARM,"widget",boundary?.toEpochMilli() ?: 0)
        val options = context.wakeOptions()
        val wake = schedule?.let { nextWake(it,now,options) }
        if (options.snooze != null && wake?.snoozed != true && options.snooze.at > now)
            context.wakePrefs().edit().remove("snoozeCourse").apply()
        val candidate = wake?.takeIf { exact && context.wakeNotifications() }
        val at = candidate?.at?.toEpochMilli() ?: 0L
        val installed = update(WAKE_ALARM,"wake",at,candidate?.event?.lesson?.key.orEmpty(),candidate?.event?.start?.toInstant()?.toEpochMilli() ?: 0L)
        edit.putBoolean("registrationFailed",candidate!=null && !installed)
        val wakeAt = if (installed) at else 0L
        if (wakeAt != state.getLong("wakeAt",0)) edit.putLong("wakeAt",wakeAt)
        if (operations != state.getLong("operations",0)) edit.putLong("operations",operations)
        edit.apply()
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
                // A note deadline must not cancel a simultaneous, still-in-flight class alarm.
                if(intent.action==NOTE_ALARM) {
                    synchronized(RoutineAlarmScheduler) { context.syncNotes(Instant.now(),true) }
                    return@launch
                }
                val processed=synchronized(RoutineAlarmScheduler) {
                    val s = cachedSchedule(context)
                    if (s != null && !s.quiet(Instant.now())) {
                        if (intent.action == CLASS_ALARM) notifyClass(context,intent,s)
                        if (intent.action == WAKE_ALARM) deliverWake(context,intent,s)
                    }
                    WakeService.checkActive(context,s)
                    val force = intent.action !in setOf(CLASS_ALARM,WIDGET_ALARM,WAKE_ALARM,REBUILD_ALARMS)
                    RoutineAlarmScheduler.reconcile(context,s,force)
                    context.syncNotes(Instant.now(),force)
                    PlannerStore.db(context).data().revision()
                }
                updateAllRoutineWidgets(context)
                synchronized(RoutineAlarmScheduler) {
                    val dao=PlannerStore.db(context).data()
                    if(processed?.pending==true && dao.revision()==processed && !context.getSharedPreferences("scheduled_alarms",0).getBoolean("registrationFailed",false)) dao.stamp(processed.copy(pending=false))
                }
            } catch (e:Exception) {
                android.util.Log.e("Routined","Could not refresh schedule: ${e.javaClass.simpleName}")
                context.getSharedPreferences("scheduled_alarms",0).edit().putBoolean("registrationFailed",true).apply()
            } finally { pending.finish() }
        }
    }
    private fun deliverWake(c: Context, intent: Intent, s: Schedule) {
        val now = System.currentTimeMillis()
        val due = intent.getLongExtra("due",0)
        if (now-due !in 0L..60000L || !canUseExactAlarms(c) || !c.wakeNotifications()) return
        val wake = nextWake(s,Instant.ofEpochMilli(due-1),c.wakeOptions()) ?: return
        if (wake.at.toEpochMilli()!=due || wake.event.start.toInstant().toEpochMilli()!=intent.getLongExtra("start",0) ||
            wake.event.lesson.key!=intent.getStringExtra("course") || wake.event.start.toInstant().toEpochMilli()<=now) return
        c.consumeDay(wake.day.toString())
        WakeService.ring(c,wake)
    }
    private fun notifyClass(context: Context, intent: Intent, schedule: Schedule) {
        if (!context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE).getBoolean("reminders_enabled", true)) return
        if (!notificationsAllowed(context)) return
        val start = intent.getLongExtra("start", 0L)
        if (start <= System.currentTimeMillis()) return // Never post a stale reminder after class begins.
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Class reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val target = ClassTarget(start/1000,intent.getStringExtra("course") ?: return)
        val due = start-context.getSharedPreferences("MainActivity",0).getInt("reminder_minutes",10)*60000L
        if (intent.getLongExtra("due",due)!=due || schedule.quiet(Instant.ofEpochMilli(due))) return
        val event = target.resolve(schedule) ?: return
        val time = event.start.format(clockFormat("",PlannerStore.db(context).data().state()?.twelve==true))
        val open = PendingIntent.getActivity(context, 0, classIntent(context,target), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val course = event.lesson.course
        val title = event.lesson.courseName
        val text = "$time · ${event.lesson.location} · ${event.lesson.lecturers}"
        val notification = NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_week)
            .setContentTitle("$course · $title").setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_DEFAULT).build()
        try { manager.notify(intent.dataString.hashCode(), notification) } catch (_: SecurityException) { /* Permission changed while receiving. */ }
    }
}
