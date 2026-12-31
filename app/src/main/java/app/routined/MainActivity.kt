package app.routined

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import java.util.concurrent.Executors

internal data class Preview(val plan:Plan,val preferences:Portable?,val message:String,val migration:Boolean=false,val study:Study=Study(),val twelve:Boolean?=null)

class MainActivity:ComponentActivity() {
    private val worker=Executors.newSingleThreadExecutor()
    private var loading by mutableStateOf(true)
    internal var busy by mutableStateOf(false)
        private set
    private var saved by mutableStateOf<Saved?>(null)
    private var legacy by mutableStateOf<RoutineSnapshot?>(null)
    private var schedule by mutableStateOf<Schedule?>(null)
    private var preview by mutableStateOf<Preview?>(null)
    private var message by mutableStateOf("")
    private var pendingTarget by mutableStateOf<ClassTarget?>(null)
    private var resumed by mutableStateOf(false)
    private var notificationAllowed by mutableStateOf(false)
    private var exactAllowed by mutableStateOf(false)
    private var prompt by mutableStateOf(false)
    private var appearance by mutableStateOf(AppearanceSettings())
    private var reminders by mutableStateOf(true)
    private var lead by mutableIntStateOf(10)
    internal val plan get()=saved?.plan
    internal val currentSchedule get()=schedule
    private val guidance by lazy { getSharedPreferences("first_use",0) }
    internal var tips by mutableStateOf(emptySet<Tip>())
        private set
    private fun persistTips(value:Set<Tip>) {
        tips=value
        guidance.edit().putString("term",plan?.term?.id).putStringSet("remaining",value.map { it.name }.toSet()).apply()
    }
    internal fun retire(tip:Tip) { if(tip in tips) persistTips(tips-tip) }
    internal val twelve get()=saved?.twelve ?: false
    internal val study get()=saved?.study ?: Study()
    internal var noteTarget by mutableStateOf<String?>(null)
    internal var undoTeacher by mutableStateOf<Pair<Past,Past>?>(null)
    internal fun changeStudy(value:Study,clock:Boolean=twelve,after:()->Unit={}) {
        val before=saved ?: return
        task({ synchronized(RoutineAlarmScheduler) {
            PlannerStore.db(this).changeStudy(before,value,clock).also {
                if(before.study.notes!=value.notes || before.twelve!=clock) RoutineAlarmScheduler.requestRebuild(this)
            }
        } }) { saved=it;undoTeacher=null;if(before.study.rows!=value.rows) retire(Tip.ATTENDANCE);after() }
    }
    internal val step get()=saved?.revision?.step ?: 0
    internal val hasLegacy get()=legacy!=null
    internal var route by mutableStateOf("")
    internal var editId by mutableStateOf("")
    internal var date by mutableStateOf("")
    internal var weekday by mutableIntStateOf(1)
    internal fun edit(screen:String,id:String="",on:String="") { editId=id;date=on;route=screen }
    internal fun tell(text:String) { message=text }
    private fun prefs() {
        val p=portable();appearance=AppearanceSettings(p.mode,p.accent);reminders=p.reminders;lead=p.lead
    }
    private fun <T> task(work:()->T,done:(T)->Unit) {
        if(busy) return
        busy=true
        worker.execute {
            val result=runCatching(work)
            runOnUiThread {
                if(!isDestroyed && !isFinishing) {
                    busy=false;loading=false
                    result.onSuccess(done).onFailure { message=it.message?.take(400) ?: "Unable to complete this action" }
                }
            }
        }
    }
    private fun load() {
        task({
            val s=PlannerStore.load(this)
            val old=if(s==null) RoutineCache.read(this) else null
            Triple(s,old,s?.plan?.withHistory(s.study,java.time.Instant.now()) ?: old?.display(this))
        }) { (s,old,data) ->
            saved=s;legacy=old;schedule=data;prefs()
            if(s!=null && guidance.getString("term",null)==s.plan.term.id) {
                val remaining=guidance.getStringSet("remaining",emptySet()).orEmpty()
                tips=Tip.entries.filter { it.name in remaining }.toSet()
            }
            if(data==null && java.io.File(filesDir,"last-valid.md").exists()) message="The old cache could not be read. Import a working copy or restore a backup. The original file is unchanged."
            if(data!=null) RoutineAlarmScheduler.requestRebuild(this)
        }
    }
    internal fun save(value:Plan,next:Int=step,options:Portable?=null,minimum:Int?=null,after:()->Unit={ route="" }) {
        val expected=saved?.revision?.number ?: 0L
        val incoming=preview
        task({
            val updated=PlannerStore.save(applicationContext,value,expected,options,next,incoming?.study,incoming?.twelve,minimum)
            updated to updated.plan.withHistory(updated.study,java.time.Instant.now())
        }) { (s,data) ->
            saved=s;legacy=null;schedule=data;preview=null;undoTeacher=null;prefs()
            // Opt in only at the first manual semester commit, never on upgrade or restore.
            if(incoming!=null) persistTips(emptySet())
            else if(expected==0L && next==2) persistTips(Tip.entries.toSet())
            after()
        }
    }
    internal fun migrate() {
        val old=legacy ?: return
        task({PlannerStore.migrate(this,old)}) { (p,unmatched) ->
            preview=Preview(p,null,"The saved copy becomes editable. Your original file will not change."+
                if(unmatched>0) "\n$unmatched expired or unmatched cancellations will not carry over. Review before continuing." else "",true)
        }
    }
    private fun cancel(target:ClassTarget,yes:Boolean) {
        fun clear() { if(yes) getSystemService(NotificationManager::class.java).cancel("routined://class/${target.epochSecond}".hashCode()) }
        val p=plan
        if(p==null) {
            legacy?.let { schedule=it.change(this,target,yes);clear();RoutineAlarmScheduler.requestRebuild(this) };return
        }
        runCatching { p.cancel(target,yes) }.onSuccess { save(it) { clear() } }.onFailure { message=it.message.orEmpty() }
    }
    private val importFile=registerForActivityResult(ActivityResultContracts.OpenDocument()) { read(it,false) }
    private val restoreFile=registerForActivityResult(ActivityResultContracts.OpenDocument()) { read(it,true) }
    private val writeBackup=registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { write(it,"backup") }
    private val writeShare=registerForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { write(it,"share") }
    private val writeOld=registerForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { write(it,"classic") }
    private fun read(uri:Uri?,restore:Boolean) {
        if(uri==null) return
        task({
            val text=requireNotNull(contentResolver.openInputStream(uri)) { "Cannot open this document" }.bufferedReader().use { reader->
                val buf=CharArray(8192)
                buildString { while(true) { val n=reader.read(buf);if(n<0) break;require(length+n<=12_000_000) { "Document too large" };append(buf,0,n) } }
            }
            if(restore) Transfer.readArchive(text).let { Preview(it.routine,it.preferences,"${it.study.rows.size} history records · ${it.study.notes.size} notes. Check permissions and choose a sound again. Active snoozes are not restored.",study=it.study,twelve=it.twelve) }
            else Preview(Transfer.markdown(text),null,"Imports a local copy only. Changes to the file will not sync.")
        }) { preview=it }
    }
    private fun write(uri:Uri?,kind:String) {
        if(uri==null) return
        val p=plan ?: return
        task({
            val data=when(kind) { "backup"->Transfer.archive(Archive(3,p,portable(),study,twelve));"classic"->Transfer.classic(p);else->Transfer.share(p) }
            requireNotNull(contentResolver.openOutputStream(uri,"wt")) { "Cannot write document" }.use { it.write(data.toByteArray()) }
        }) { message="Export saved." }
    }
    internal fun file(action:String) {
        try {
            when(action) {
                "import"->importFile.launch(arrayOf("*/*")); "restore"->restoreFile.launch(arrayOf("*/*"))
                "share"->writeShare.launch("Routine.md"); "backup"->writeBackup.launch("Routined-backup.json")
                "classic"->{Transfer.classic(requireNotNull(plan));writeOld.launch("Routine-v1.md")}
            }
        } catch(e:Exception) { message=e.message ?: "File picker unavailable" }
    }
    private val permission=registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationAllowed=notificationsAllowed(this);RoutineAlarmScheduler.requestRebuild(this)
    }
    internal fun allow() {
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
            permission.launch(Manifest.permission.POST_NOTIFICATIONS) else notificationSettings()
    }
    private fun notificationSettings()=startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,packageName))
    private fun precise() {
        if(Build.VERSION.SDK_INT>=31) try { startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:$packageName"))) }
        catch (_:android.content.ActivityNotFoundException) { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName"))) }
    }
    internal fun finishSetup(notify:Boolean,wake:Boolean) {
        save(requireNotNull(plan),0) {
            route="";reminders=notify;settings().edit().putBoolean("reminders_enabled",notify).apply()
            if(wake) ensureAlarmChannel()
            saveWake(wakeOptions().copy(enabled=wake))
            prompt=(notify || wake) && (!notificationAllowed || !exactAllowed)
        }
    }
    override fun onNewIntent(intent:Intent) {
        super.onNewIntent(intent);setIntent(intent);pendingTarget=intent.classTarget();noteTarget=intent.getStringExtra("note")
    }
    override fun onSaveInstanceState(out:Bundle) {
        out.putString("editor",route);out.putString("id",editId);out.putString("day",date);out.putInt("weekday",weekday)
        super.onSaveInstanceState(out)
    }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        if(state==null) { pendingTarget=intent.classTarget();noteTarget=intent.getStringExtra("note") } else {
            route=state.getString("editor").orEmpty();editId=state.getString("id").orEmpty();date=state.getString("day").orEmpty();weekday=state.getInt("weekday",1)
        }
        prefs();load()
        setContent {
            ReportDrawnWhen { !loading }
            RoutinedTheme(appearance) { dark ->
                SideEffect {
                    WindowCompat.getInsetsController(window,window.decorView).apply {
                        isAppearanceLightStatusBars=!dark;isAppearanceLightNavigationBars=!dark
                    }
                }
                if(loading) Surface(Modifier.fillMaxSize()) {} else {
                    CompositionLocalProvider(LocalPlanner provides this@MainActivity) {
                        if(schedule==null || step!=0) Setup(this@MainActivity)
                        else RoutinedApp(schedule=schedule,target=pendingTarget,consumeTarget={pendingTarget=null},
                            setCanceled=::cancel,resumed=resumed,appearance=appearance,onAppearance={
                                appearance=it;settings().edit().putString("appearance_mode",it.mode).putString("appearance_accent",it.accent).apply();refreshWidgets(applicationContext)
                            },reminderSettings=ReminderSettings(reminders,lead,notificationAllowed,exactAllowed),onRemindersChanged={enabled,minutes->
                                reminders=enabled;lead=minutes;settings().edit().putBoolean("reminders_enabled",enabled).putInt("reminder_minutes",minutes).apply()
                                RoutineAlarmScheduler.requestRebuild(this@MainActivity)
                            },onAllowNotifications=::allow,onNotificationSettings=::notificationSettings,onExactAlarmSettings=::precise)
                        PlannerEditor(this@MainActivity)
                    }
                }
                if(prompt) PermissionOnboardingDialog(notificationAllowed,exactAllowed,::allow,::notificationSettings,::precise,{prompt=false})
                preview?.let { item ->
                    AlertDialog(onDismissRequest={preview=null},title={Text(if(item.migration) "Use saved routine?" else "Review routine")},
                        text={Column(Modifier.verticalScroll(rememberScrollState())) {
                            Text(item.plan.summary()+"\n\n"+item.message)
                            if(schedule!=null && !item.migration) Text("\nThis replaces your routine, cancellations, attendance, notes and personal reminders. Save a private backup first.",color=MaterialTheme.colorScheme.error)
                        }},confirmButton={TextButton({save(item.plan,0,item.preferences) { route="";prompt=!item.migration && (reminders || wakeOptions().enabled) && (!notificationAllowed || !exactAllowed) }},enabled=!busy) { Text(if(item.migration) "Use saved routine" else if(schedule!=null) "Replace routine" else "Import") }},
                        dismissButton={TextButton({preview=null}){Text("Cancel")}})
                }
                if(message.isNotEmpty()) AlertDialog(onDismissRequest={message=""},title={Text("Routined")},text={Text(message)},confirmButton={TextButton({message=""}){Text("OK")}})
                if(busy) LinearProgressIndicator(Modifier.fillMaxWidth().statusBarsPadding())
            }
        }
    }
    override fun onPause() { resumed=false;super.onPause() }
    override fun onResume() {
        super.onResume();resumed=true;notificationAllowed=notificationsAllowed(this);exactAllowed=canUseExactAlarms(this)
        if(notificationAllowed && exactAllowed) prompt=false
        if(!loading) RoutineAlarmScheduler.requestRebuild(this)
    }
    override fun onDestroy() {worker.shutdown();super.onDestroy()}
}

internal val LocalPlanner=staticCompositionLocalOf<MainActivity> { error("Planner not available") }
