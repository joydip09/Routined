package app.routined

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import java.time.Instant
import java.time.format.DateTimeFormatter

internal data class AlarmUi(val options:WakeOptions,val next:Wake?,val allowed:Boolean,val full:Boolean,val failed:Boolean,val overlay:Boolean)

@Composable internal fun alarmUi(schedule:Schedule?,now:Instant,resumed:Boolean,exact:Boolean):AlarmUi {
    val c=LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    val state=c.getSharedPreferences("scheduled_alarms",0)
    DisposableEffect(c) {
        val listener=SharedPreferences.OnSharedPreferenceChangeListener { _,_ -> revision++ }
        c.wakePrefs().registerOnSharedPreferenceChangeListener(listener)
        state.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            c.wakePrefs().unregisterOnSharedPreferenceChangeListener(listener)
            state.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }
    val options=remember(revision,resumed) { c.wakeOptions() }
    val allowed=remember(revision,resumed) { c.wakeNotifications() }
    val full=remember(resumed) { c.fullScreenAllowed() }
    val next=remember(schedule,now,revision,exact,allowed) {
        if(schedule==null || !exact || !allowed) null else nextWake(schedule,now,options)?.takeIf {
            it.at.toEpochMilli()==state.getLong("wakeAt",0)
        }
    }
    val overlay=remember(resumed) { Settings.canDrawOverlays(c) }
    return AlarmUi(options,next,allowed,full,c.wakePrefs().getBoolean("failed",false),overlay)
}
@Composable internal fun Wake.label():String {
    val time=at.atZone(event.start.zone).format(displayFormat())
    return "${if(snoozed) "Snoozed" else "Next alarm"} · $time"
}

@Composable internal fun WakeControls(ui:AlarmUi,exact:Boolean,allow:()->Unit,notifications:()->Unit,access:()->Unit) {
    val c=LocalContext.current
    val o=ui.options
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if(result.resultCode==Activity.RESULT_OK) {
            @Suppress("DEPRECATION") val uri=result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            c.saveWake(c.wakeOptions().copy(sound=uri?.takeUnless(RingtoneManager::isDefault)?.toString()))
        }
    }
    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
        Text("Wake me before the first class",Modifier.weight(1f))
        Switch(o.enabled,{ c.ensureAlarmChannel(); c.saveWake(o.copy(enabled=it)) },Modifier.semantics { contentDescription="First class wake-up" })
    }
    Text("One ringing alarm per class day. Regular reminders are separate.",style=MaterialTheme.typography.bodySmall)
    accessSummary(o.enabled,ui.allowed,exact,true)?.let { Sub(it) }
    if(!o.enabled) return
    Options(listOf("30 min","40 min","50 min"),"${o.minutes} min") { c.saveWake(o.copy(minutes=it.substringBefore(' ').toInt())) }
    if(!exact) NavRow("Allow precise alarms to schedule",cue=Cue.EXTERNAL,click=access)
    if(!ui.allowed) {
        Text("Wake-up notifications blocked. No alarm scheduled.")
        LinkAction("Allow notifications",click=allow)
        NavRow("Alarm notification settings",cue=Cue.EXTERNAL) {
            c.ensureAlarmChannel()
            try { c.startActivity(Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,c.packageName).putExtra(Settings.EXTRA_CHANNEL_ID,WAKE_CHANNEL)) }
            catch (_:android.content.ActivityNotFoundException) { notifications() }
        }
    }
    if(!ui.full && Build.VERSION.SDK_INT>=34) {
        Text("Lock-screen popup off. Use the notification to dismiss or snooze.",style=MaterialTheme.typography.bodySmall)
        NavRow("Allow full-screen alarms",cue=Cue.EXTERNAL) { try { c.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:${c.packageName}"))) }
            catch (_:android.content.ActivityNotFoundException) { notifications() } }
    }
    if (ui.full) {
        val granted = ui.overlay
        Text(if (granted) "Alarm screen enabled over other apps. Your phone stays locked."
            else "To open the alarm screen automatically even while unlocked, allow Display over other apps. Otherwise Android may show only a notification.",
            style=MaterialTheme.typography.bodySmall)
        NavRow(if(granted) "Manage display over other apps" else "Allow display over other apps",cue=Cue.EXTERNAL) {
            try { c.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:${c.packageName}"))) }
            catch (_:android.content.ActivityNotFoundException) {
                c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:${c.packageName}")))
            }
        }
    }
    if(ui.failed) Text("The last alarm could not play. Check your alarm sound and test it.",color=MaterialTheme.colorScheme.error)
    val next=ui.next
    if(next!=null) {
        Text(next.label(),style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
        Text("${next.event.lesson.course} · ${next.event.start.format(displayFormat("EEE "))} · ${next.event.start.zone.id}")
        OutlinedButton({
            if(next.at>Instant.now()) { c.consumeDay(next.day.toString());RoutineAlarmScheduler.requestRebuild(c) }
        }) { Text("Skip next alarm") }
    } else if(exact && ui.allowed) Text("No wake-up scheduled")
    HorizontalDivider()
    val name=remember(o.sound) { o.sound?.let { runCatching { RingtoneManager.getRingtone(c,Uri.parse(it))?.getTitle(c) }.getOrNull() } ?: "Device default" }
    var missing by remember { mutableStateOf(false) }
    NavRow("Alarm sound",name,Cue.EXTERNAL) {
        val intent=Intent(RingtoneManager.ACTION_RINGTONE_PICKER).putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,RingtoneManager.TYPE_ALARM)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,false).putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,o.sound?.let(Uri::parse) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        try { picker.launch(intent) } catch (_:android.content.ActivityNotFoundException) { missing=true }
    }
    if(missing) Text("No sound picker installed. Using the current alarm sound.")
    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
        Text("Vibrate",Modifier.weight(1f)); Switch(o.vibrate,{c.saveWake(o.copy(vibrate=it))},Modifier.semantics { contentDescription="Vibrate" })
    }
    Text("Stop ringing after")
    Options(listOf("1 min","3 min","5 min"),"${o.timeout} min") { c.saveWake(o.copy(timeout=it.substringBefore(' ').toInt())) }
    FilledTonalButton({WakeService.ring(c,null)},enabled=ui.allowed){ Text("Test alarm") }
    Text("Plays for up to 15 seconds at alarm volume. Does not change the next wake-up.",style=MaterialTheme.typography.bodySmall)
}
