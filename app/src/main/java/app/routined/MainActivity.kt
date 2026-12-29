package app.routined

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.net.Uri
import android.provider.OpenableColumns
import android.os.Bundle
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.doOnPreDraw
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private var pendingTarget by mutableStateOf<ClassTarget?>(null)
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingTarget = intent.classTarget()
    }
    private val worker = Executors.newSingleThreadExecutor()
    private val syncGate = SyncRequestGate()
    private var schedule by mutableStateOf<Schedule?>(null)
    private var snapshot: RoutineSnapshot? = null
    private var loading by mutableStateOf(true)
    private fun show(value: RoutineSnapshot) {
        snapshot = value
        schedule = value.display(this)
    }
    private fun setCanceled(target: ClassTarget, cancel: Boolean) {
        val current = snapshot ?: return
        schedule = current.change(this, target, cancel)
        if (cancel) getSystemService(android.app.NotificationManager::class.java)
            .cancel("routined://class/${target.epochSecond}".hashCode())
        RoutineAlarmScheduler.requestRebuild(this)
    }
    private var status by mutableStateOf("Choose a version 1 Markdown routine to get started.")
    private var sourceName by mutableStateOf<String?>(null)
    private var lastSync by mutableStateOf<Long?>(null)
    private var appearance by mutableStateOf(AppearanceSettings())
    private var remindersEnabled by mutableStateOf(true)
    private var reminderMinutes by mutableIntStateOf(10)
    private var notificationAllowed by mutableStateOf(false)
    private var exactAllowed by mutableStateOf(false)
    private var showPermissionOnboarding by mutableStateOf(false)
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationAllowed = notificationsAllowed(this)
        maybeShowPermissionOnboarding()
        RoutineAlarmScheduler.requestRebuild(this)
    }
    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                syncGate.invalidate()
                getSharedPreferences("MainActivity", MODE_PRIVATE).edit().putString("source", uri.toString()).apply()
                sourceName = "Selected document"
                refresh(uri)
            } catch (e: SecurityException) { status = "Unable to keep access to this file. Choose another document." }
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) pendingTarget = intent.classTarget()
        val prefs = getSharedPreferences("MainActivity", MODE_PRIVATE)
        appearance = AppearanceSettings(prefs.getString("appearance_mode", "System") ?: "System", prefs.getString("appearance_accent", "System") ?: "System")
        remindersEnabled = prefs.getBoolean("reminders_enabled", true)
        reminderMinutes = prefs.getInt("reminder_minutes", 10)
        sourceName = prefs.getString("source_name", if (sourceUri() != null) "Selected document" else null)
        lastSync = prefs.getLong("last_sync", 0).takeIf { it > 0 }
        // With no provider, the snapshot file itself may have been replaced since the last activity.
        val hasProvider = sourceUri() != null
        val warm = RoutineCache.latest.takeIf { hasProvider }
        if (warm != null) {
            show(warm)
            loading = false
            status = "Showing last valid routine."
        } else worker.execute {
            val saved = RoutineCache.latest.takeIf { hasProvider } ?: RoutineCache.read(applicationContext)
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    loading = false
                    if (saved != null && snapshot == null) {
                        show(saved)
                        if (sourceUri() == null) status = "Showing last valid routine."
                        maybeShowPermissionOnboarding()
                    }
                }
            }
        }
        setContent {
            ReportDrawnWhen { !loading && (schedule != null || status != "Checking source…") }
            RoutinedTheme(appearance) { dark ->
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = !dark
                    controller.isAppearanceLightNavigationBars = !dark
                }
                if (loading && schedule == null) Surface(Modifier.fillMaxSize()) {}
                else RoutinedApp(schedule = schedule, status = status, sourceName = sourceName, lastSync = lastSync,
                    setCanceled = ::setCanceled, resumed = resumed,
                    target = pendingTarget, consumeTarget = { pendingTarget = null },
                    appearance = appearance, onAppearance = { updated ->
                        appearance = updated
                        getSharedPreferences("MainActivity", MODE_PRIVATE).edit().putString("appearance_mode", updated.mode)
                            .putString("appearance_accent", updated.accent).apply()
                        refreshWidgets(applicationContext)
                    }, reminderSettings = ReminderSettings(remindersEnabled, reminderMinutes, notificationAllowed, exactAllowed),
                    onRemindersChanged = { enabled, minutes ->
                        val newlyEnabled = enabled && !remindersEnabled
                        remindersEnabled = enabled; reminderMinutes = minutes
                        getSharedPreferences("MainActivity", MODE_PRIVATE).edit().putBoolean("reminders_enabled", enabled).putInt("reminder_minutes", minutes).apply()
                        RoutineAlarmScheduler.requestRebuild(this)
                        if (newlyEnabled) maybeShowPermissionOnboarding()
                    }, onAllowNotifications = ::requestNotificationPermission, onNotificationSettings = ::openNotificationSettings,
                    onExactAlarmSettings = ::openExactAlarmSettings,
                    onChoose = { picker.launch(arrayOf("text/markdown", "text/plain", "*/*")) },
                    onRefresh = { sourceUri()?.let(::refresh) ?: run { status = "Choose a file first." } })
                if (showPermissionOnboarding) {
                    PermissionOnboardingDialog(notificationAllowed, exactAllowed,
                        onNotifications = ::requestNotificationPermission,
                        onNotificationSettings = ::openNotificationSettings,
                        onExactSettings = ::openExactAlarmSettings,
                        onDismiss = ::dismissPermissionOnboarding)
                }
            }
        }
    }
    private var resumed by mutableStateOf(false)
    override fun onPause() {
        resumed = false
        super.onPause()
    }
    override fun onResume() {
        super.onResume()
        resumed = true
        notificationAllowed = notificationsAllowed(this)
        exactAllowed = canUseExactAlarms(this)
        maybeShowPermissionOnboarding()
        // Let the cache render before starting provider I/O and alarm work.
        val source = sourceUri()
        window.decorView.doOnPreDraw { view ->
            view.post {
                if (!isDestroyed && !isFinishing) {
                    if (source != null && source == sourceUri() && status != "Checking source…") refresh(source)
                    RoutineAlarmScheduler.requestRebuild(applicationContext)
                }
            }
        }
        window.decorView.invalidate()
    }
    private fun maybeShowPermissionOnboarding() {
        if (showPermissionOnboarding && notificationAllowed && exactAllowed) {
            dismissPermissionOnboarding()
            return
        }
        val seen = getSharedPreferences("MainActivity", MODE_PRIVATE).getBoolean("permission_onboarding_seen", false)
        if (PermissionOnboardingPolicy.shouldShow(sourceUri() != null && schedule != null, remindersEnabled, seen, notificationAllowed, exactAllowed)) {
            showPermissionOnboarding = true
        }
    }
    private fun dismissPermissionOnboarding() {
        showPermissionOnboarding = false
        getSharedPreferences("MainActivity", MODE_PRIVATE).edit().putBoolean("permission_onboarding_seen", true).apply()
    }
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else openNotificationSettings()
    }
    private fun openNotificationSettings() {
        startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
    }
    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= 31) {
            try { startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName"))) }
            catch (_: android.content.ActivityNotFoundException) { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }
        }
    }
    override fun onDestroy() { syncGate.invalidate(); worker.shutdown(); super.onDestroy() }
    private fun sourceUri(): Uri? = getSharedPreferences("MainActivity", MODE_PRIVATE).getString("source", null)?.let(Uri::parse)
    private fun displayName(uri: Uri): String = try {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: "Selected document"
    } catch (_: Exception) { "Selected document" }
    private fun refresh(uri: Uri) {
        val token = syncGate.start()
        status = "Checking source…"
        worker.execute {
            if (!syncGate.isCurrent(token)) return@execute
            val name = displayName(uri)
            runOnUiThread {
                if (!isFinishing && !isDestroyed && syncGate.isCurrent(token) && sourceUri() == uri) {
                    sourceName = name
                    getSharedPreferences("MainActivity", MODE_PRIVATE).edit().putString("source_name", name).apply()
                }
            }
            try {
                val input = contentResolver.openInputStream(uri) ?: error("File unavailable")
                val bytes = input.use { stream ->
                    val buffer = ByteArray(8192)
                    val out = java.io.ByteArrayOutputStream()
                    while (true) {
                        val count = stream.read(buffer)
                        if (count < 0) break
                        require(out.size() + count <= 1_000_000) { "File exceeds 1 MB" }
                        out.write(buffer, 0, count)
                    }
                    out.toByteArray()
                }
                val markdown = bytes.toString(Charsets.UTF_8)
                val parsed = RoutineCache.parse(uri.toString(),markdown)
                val changed = RoutineCache.latest != parsed
                val committed = syncGate.commitIfCurrent(token) {
                    if (changed) RoutineCache.save(applicationContext,parsed,bytes)
                }
                if (!committed) return@execute
                val syncedAt = System.currentTimeMillis()
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && syncGate.isCurrent(token) && sourceUri() == uri) {
                        getSharedPreferences("MainActivity", MODE_PRIVATE).edit().putLong("last_sync", syncedAt).putString("valid_name", name).apply()
                        show(parsed); lastSync = syncedAt
                        maybeShowPermissionOnboarding()
                        sourceName = name; status = "Source synced."
                        if (changed) RoutineAlarmScheduler.requestRebuild(applicationContext)
                    }
                }
            } catch (e: Exception) {
                val reason = if (e is SecurityException) "Access was lost; choose the file again" else e.message ?: "cannot read document"
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && syncGate.isCurrent(token) && sourceUri() == uri) {
                        val previous = getSharedPreferences("MainActivity", MODE_PRIVATE).getString("valid_name",null) ?: "the last valid routine"
                        status = "Sync failed: $reason" + if (schedule != null) "\nStill showing $previous." else ""
                    }
                }
            }
        }
    }
}
