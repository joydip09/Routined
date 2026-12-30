package app.routined

import android.app.*
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.core.app.NotificationCompat
import java.time.*

private const val NOTES="course_notes"
internal const val NOTE_ALARM="app.routined.NOTE"
private const val NOTE_ID=706
internal fun upcomingNotes(notes:List<Memo>,zone:ZoneId,now:Instant) = notes.mapNotNull { note ->
    note.trigger(zone)?.takeIf { it>now }?.let { note.id to it.toEpochMilli() }
}.toMap()

internal fun Context.noteAccess():Boolean {
    val manager=getSystemService(NotificationManager::class.java)
    return manager.areNotificationsEnabled() && manager.getNotificationChannel(NOTES)?.importance!=NotificationManager.IMPORTANCE_NONE
}

// Only register the earliest deadline. A group of simultaneous reminders shares one wakeup.
// Called under the same lock as plan writes, including on clock changes and reboot.
internal fun Context.syncNotes(now:Instant,force:Boolean=false) {
    val dao=PlannerStore.db(this).data()
    val notes=dao.notes()
    val prefs=getSharedPreferences(NOTES,0)
    val manager=getSystemService(NotificationManager::class.java)
    val alarm=getSystemService(AlarmManager::class.java)
    val active=notes.filter { !it.done && it.due.isNotEmpty() }
    val zone=if(active.isEmpty()) ZoneOffset.UTC else ZoneId.of(dao.term().zone)
    val pending=upcomingNotes(active,zone,now)
    val due=active.associate { it.id to requireNotNull(it.trigger(zone)).toEpochMilli() }
    val old=prefs.all
    val flags=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    val edit=prefs.edit().clear()
    if(active.isNotEmpty()) manager.createNotificationChannel(NotificationChannel(NOTES,"Course notes",NotificationManager.IMPORTANCE_DEFAULT))
    val allowed=noteAccess()
    val millis=now.toEpochMilli()
    for((key,at) in old) if(key.startsWith("posted:") && due[key.removePrefix("posted:")]!=at) manager.cancel(key,NOTE_ID)
    for((id,at) in due) {
        val tag="posted:$id"
        if(old[tag]==at) { edit.putLong(tag,at); continue }
        // An expired restored note was never armed on this installation.
        if(at<=millis && old["armed:$id"]==at && millis-at<86_400_000L && allowed) {
            val intent=Intent(this,MainActivity::class.java).setData("routined://note/$id".toUri())
                .putExtra("note",id).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val open=PendingIntent.getActivity(this,NOTE_ID,intent,flags)
            val notice=NotificationCompat.Builder(this,NOTES).setSmallIcon(R.drawable.ic_bell)
                .setContentTitle("Course reminder").setContentText("Tap to review your private note")
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setOnlyAlertOnce(true).setAutoCancel(true).setContentIntent(open).build()
            try { manager.notify(tag,NOTE_ID,notice);edit.putLong(tag,at) } catch(_:SecurityException) { /* Permission revoked */ }
        } else if(at>millis && allowed) edit.putLong("armed:$id",at)
    }
    val next=if(allowed) pending.filterNot { (id,at)->old["posted:$id"]==at }.values.minOrNull() else null
    val operation=Intent(this,RoutineAlarmReceiver::class.java).setAction(NOTE_ALARM)
    val prior=PendingIntent.getBroadcast(this,NOTE_ID,operation,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE)
    if(next==null) {
        if(prior!=null) { alarm.cancel(prior);prior.cancel() }
    } else {
        if(force || prior==null || old["next"]!=next) {
            val pi=PendingIntent.getBroadcast(this,NOTE_ID,operation,flags)
            try {
                if(canUseExactAlarms(this)) alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pi)
                else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pi)
            } catch(_:SecurityException) { alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pi) }
        }
        edit.putLong("next",next)
    }
    if(old.isNotEmpty() || active.isNotEmpty()) check(edit.commit())
}
