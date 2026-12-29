package app.routined

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import java.time.Instant

internal const val WAKE_CHANNEL = "first_class_alarm"
internal fun Context.wakePrefs() = getSharedPreferences("wake",Context.MODE_PRIVATE)
internal fun Context.wakeOptions(): WakeOptions = with(wakePrefs()) {
    val course = getString("snoozeCourse",null)
    val snooze = course?.let { SleepUntil(ClassTarget(getLong("snoozeStart",0),it),Instant.ofEpochMilli(getLong("snoozeAt",0))) }
    WakeOptions(getBoolean("enabled",false),getInt("minutes",40),getBoolean("vibrate",true),
        getInt("timeout",3),getString("sound",null),getStringSet("consumed",emptySet()).orEmpty().toSet(),snooze)
}
internal fun Context.saveWake(value: WakeOptions) {
    wakePrefs().edit().putBoolean("enabled",value.enabled).putInt("minutes",value.minutes)
        .putBoolean("vibrate",value.vibrate).putInt("timeout",value.timeout).putString("sound",value.sound)
        .apply { if (!value.enabled) remove("snoozeCourse") }.apply()
    if (!value.enabled) stopService(android.content.Intent(this,WakeService::class.java))
    RoutineAlarmScheduler.requestRebuild(this)
}
internal fun Context.consumeDay(day: String) {
    val prefs = wakePrefs()
    prefs.edit().putStringSet("consumed",prefs.getStringSet("consumed",emptySet()).orEmpty()+day)
        .remove("snoozeCourse").apply()
}
internal fun Context.ensureAlarmChannel() {
    val manager = getSystemService(NotificationManager::class.java)
    if (manager.getNotificationChannel(WAKE_CHANNEL) == null) {
        manager.createNotificationChannel(NotificationChannel(WAKE_CHANNEL,"First class alarm",NotificationManager.IMPORTANCE_HIGH).apply {
            description="Ringing alarm controls. Sound and vibration are managed in Routined."
            setSound(null,null)
            enableVibration(false)
        })
    }
}
internal fun Context.wakeNotifications(): Boolean {
    val manager=getSystemService(NotificationManager::class.java)
    return manager.areNotificationsEnabled() && manager.getNotificationChannel(WAKE_CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
}
internal fun Context.fullScreenAllowed() = Build.VERSION.SDK_INT < 34 || getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
