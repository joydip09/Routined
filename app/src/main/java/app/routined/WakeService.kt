package app.routined

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.*
import android.net.Uri
import android.os.*
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.time.format.DateTimeFormatter

private data class Ring(val id: Long, val target: ClassTarget?, val title: String, val detail: String) {
    fun canSnooze() = target != null && Instant.now().epochSecond + 300 < target.epochSecond
}
private val active = MutableStateFlow<Ring?>(null)
private const val DISMISS = "dismiss"
private const val SNOOZE = "snooze"
private fun control(c:Context,id:Long,action:String) = Intent(c,WakeService::class.java).setAction(action).putExtra("id",id)

class WakeService : Service() {
    companion object {
        fun ring(c:Context,wake:Wake?) {
            val intent=Intent(c,WakeService::class.java).setAction("ring")
            if (wake!=null) {
                val event=wake.event
                intent.putExtra("start",event.start.toEpochSecond()).putExtra("course",event.lesson.key)
                    .putExtra("title",event.lesson.courseName)
                    .putExtra("detail","${event.start.format(clockFormat("EEE, d MMM · ",PlannerStore.db(c).data().state()?.twelve==true))} · ${event.lesson.location}")
            }
            try { c.startForegroundService(intent) }
            catch (_: IllegalStateException) { c.wakePrefs().edit().putBoolean("failed",true).apply() }
        }
        fun checkActive(c:Context,s:Schedule?) {
            val target=active.value?.target ?: return
            val event=s?.let { target.resolve(it) }
            if (s==null || event==null || s.quiet(Instant.now()) || !c.wakeOptions().enabled || !c.wakeNotifications() ||
                ScheduleTimeline.onDate(s,event.start.toLocalDate()).firstOrNull()!=event) c.stopService(Intent(c,WakeService::class.java))
        }
    }
    private val handler=Handler(Looper.getMainLooper())
    private var audio:MediaPlayer?=null
    private var lock:PowerManager.WakeLock?=null
    private val attrs=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    override fun onBind(intent:Intent?) = null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        val current=active.value
        if (intent?.action!="ring") {
            if(current==null) stopSelf()
            else if(current.id==intent?.getLongExtra("id",0)) {
                val target=current.target
                if(intent.action==SNOOZE && target!=null && current.canSnooze() && wakeOptions().enabled) {
                    wakePrefs().edit().putLong("snoozeAt",System.currentTimeMillis()+300000L)
                        .putLong("snoozeStart",target.epochSecond).putString("snoozeCourse",target.course).apply()
                    RoutineAlarmScheduler.requestRebuild(this)
                }
                stopSelf()
            }
            return START_NOT_STICKY
        }
        val target=intent.getStringExtra("course")?.let { ClassTarget(intent.getLongExtra("start",0),it) }
        if(current?.target!=null && target==null) return START_NOT_STICKY
        cleanup()
        val ring=Ring(SystemClock.elapsedRealtimeNanos(),target,intent.getStringExtra("title") ?: "Test alarm",intent.getStringExtra("detail") ?: "Preview · stops after 15 seconds")
        active.value=ring
        ensureAlarmChannel()
        val piFlags=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val screen=Intent(this,WakeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val open=PendingIntent.getActivity(this,0,screen,piFlags)
        fun button(action:String)=PendingIntent.getService(this,ring.id.toInt(),control(this,ring.id,action),piFlags)
        val notice=NotificationCompat.Builder(this,WAKE_CHANNEL).setSmallIcon(R.drawable.ic_bell)
            .setCategory(NotificationCompat.CATEGORY_ALARM).setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentTitle(ring.title).setContentText(ring.detail).setContentIntent(open).setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0,"Dismiss",button(DISMISS)).setDeleteIntent(button(DISMISS))
        if(ring.canSnooze()) notice.addAction(0,"Snooze 5 min",button(SNOOZE))
        if(target!=null && fullScreenAllowed()) notice.setFullScreenIntent(open,true)
        startForeground(5001,notice.build())
        val options=wakeOptions()
        val s=PlannerStore.latest
        val now=Instant.now()
        if(!wakeNotifications() || (target!=null && (!options.enabled || s==null || s.quiet(now) || target.resolve(s)==null))) {
            stopSelf();return START_NOT_STICKY
        }
        var duration=if(target==null) 15000L else minOf(options.timeout*60000L,target.epochSecond*1000-now.toEpochMilli())
        // A completed vacation must not truncate every later alarm.
        if (target != null && s != null) {
            val cutoff = (s.vacations+listOfNotNull(s.vacation)).map { it.start.atStartOfDay(s.timezone).toInstant() }.filter { it>now }.minOrNull()
            if (cutoff != null && cutoff > now) {
                duration = minOf(duration, cutoff.toEpochMilli() - now.toEpochMilli())
            }
        }
        if(duration<=0) { stopSelf();return START_NOT_STICKY }
        lock=getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Routined:alarm").apply { acquire(duration+2000) }
        handler.postDelayed({stopSelf()},duration)
        wakePrefs().edit().remove("failed").apply()
        play(options.sound?.let(Uri::parse) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),true)
        if(options.vibrate) getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createWaveform(longArrayOf(0,500,500),0),attrs)
        // Android normally downgrades a full-screen intent to a banner while unlocked.
        // Use the explicit special-access grant only for the active alarm. The OS
        // notification remains usable even if the activity launch is refused.
        if (target == null || (fullScreenAllowed() && android.provider.Settings.canDrawOverlays(this))) {
            try { startActivity(screen) }
            catch (_: SecurityException) { /* Access revoked while ringing. */ }
            catch (_: android.content.ActivityNotFoundException) { /* Notification controls remain. */ }
        }
        return START_NOT_STICKY
    }
    private fun play(uri:Uri,retry:Boolean) {
        val player=MediaPlayer()
        audio=player
        fun fallback() {
            if(audio!==player) return
            audio=null;player.release()
            if(retry) play(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),false)
            else wakePrefs().edit().putBoolean("failed",true).apply()
        }
        try {
            player.setAudioAttributes(attrs);player.setDataSource(this,uri);player.isLooping=true
            player.setOnErrorListener { _,_,_ -> fallback();true }
            player.setOnPreparedListener { if(audio===it) it.start() };player.prepareAsync()
        } catch (_:Exception) { fallback() }
    }
    private fun cleanup() {
        handler.removeCallbacksAndMessages(null)
        audio?.release();audio=null
        getSystemService(Vibrator::class.java).cancel()
        lock?.let { if(it.isHeld) it.release() };lock=null
    }
    override fun onDestroy() {
        active.value=null;cleanup();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy()
    }
}

class WakeActivity:ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        if (active.value == null) { finish(); return }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if(Build.VERSION.SDK_INT>=27) { setShowWhenLocked(true);setTurnScreenOn(true) }
        else window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        val prefs=getSharedPreferences("MainActivity",0)
        val appearance=AppearanceSettings(prefs.getString("appearance_mode",null)?:"System",prefs.getString("appearance_accent",null)?:"System")
        setContent {
            val current by active.collectAsState()
            val ring=current
            if(ring==null) LaunchedEffect(Unit) { finish() }
            else RoutinedTheme(appearance) {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(32.dp),verticalArrangement=Arrangement.spacedBy(18.dp,androidx.compose.ui.Alignment.CenterVertically)) {
                        Text("ROUTINED  ·  ALARM",color=MaterialTheme.colorScheme.primary)
                        Text(ring.title,style=MaterialTheme.typography.headlineLarge)
                        Text(ring.detail,style=MaterialTheme.typography.titleMedium)
                        Button({startService(control(this@WakeActivity,ring.id,DISMISS))},Modifier.fillMaxWidth()){Text("Dismiss")}
                        if(ring.canSnooze()) FilledTonalButton({startService(control(this@WakeActivity,ring.id,SNOOZE))},Modifier.fillMaxWidth()){Text("Snooze 5 min")}
                    }
                }
            }
        }
    }
}
