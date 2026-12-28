package app.routined

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.util.AtomicFile
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.io.File
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

enum class WidgetDesign { STRIP, STANDARD, FUNKY, COMPACT }

private data class WidgetRenderState(val summary: WidgetSummary, val background: Color, val foreground: Color, val accentText: Color)
private object WidgetRevision { val changes = MutableStateFlow(0L) }

abstract class BaseRoutineWidget(private val design: WidgetDesign) : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = withContext(Dispatchers.IO) { readWidgetState(context) }
        provideContent {
            val revision by WidgetRevision.changes.collectAsState()
            val state by produceState(initialValue = initial, key1 = revision) {
                value = withContext(Dispatchers.IO) { readWidgetState(context) }
            }
            WidgetLayout(state.summary, design, state.background, state.foreground, state.accentText)
        }
    }
}

private fun readWidgetState(context: Context): WidgetRenderState {
        val schedule = try {
            val text = AtomicFile(File(context.filesDir, "last-valid.md")).openRead().bufferedReader().use { it.readText() }
            RoutineParser.parse(text)
        } catch (_: Exception) { null }
        val summary = WidgetPresenter.build(schedule, Instant.now())
        val prefs = context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE)
        val mode = prefs.getString("appearance_mode", "System") ?: "System"
        val accent = prefs.getString("appearance_accent", "Ocean") ?: "Ocean"
        val dark = when (mode) {
            "Dark" -> true
            "Light" -> false
            else -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        }
        val background = when (accent) {
            "Violet" -> if (dark) Color(0xFF4F378B) else Color(0xFFEADDFF)
            "Forest" -> if (dark) Color(0xFF00513A) else Color(0xFFBAEED4)
            "Coral" -> if (dark) Color(0xFF78332F) else Color(0xFFFFDAD5)
            else -> if (dark) Color(0xFF004D61) else Color(0xFFB5EAFB)
        }
        val foreground = if (dark) Color(0xFFF3F6F7) else Color(0xFF172023)
        val accentText = if (dark) Color(0xFFB4E3E8) else Color(0xFF315E67)
        return WidgetRenderState(summary, background, foreground, accentText)
}

// Keep this class and receiver for widgets placed before the four-style update.
class RoutineWidget : BaseRoutineWidget(WidgetDesign.FUNKY)
class StripRoutineWidget : BaseRoutineWidget(WidgetDesign.STRIP)
class StandardRoutineWidget : BaseRoutineWidget(WidgetDesign.STANDARD)
class CompactRoutineWidget : BaseRoutineWidget(WidgetDesign.COMPACT)

@Composable
internal fun WidgetLayout(summary: WidgetSummary, design: WidgetDesign, background: Color, foreground: Color, accentText: Color) {
    val small = LocalSize.current.height < 75.dp
    val color = ColorProvider(foreground)
    val accent = ColorProvider(accentText)
    val action = actionStartActivity(Intent(LocalContext.current, MainActivity::class.java))
    val base = GlanceModifier.fillMaxSize().background(background).cornerRadius(20.dp).clickable(action)
    if (summary.courseCode.isEmpty()) {
        Column(base.padding(14.dp)) {
            Text(summary.label, style = TextStyle(color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold), maxLines = 1)
            Spacer(GlanceModifier.height(6.dp))
            Text(summary.title, style = TextStyle(color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold), maxLines = 2)
            Text(summary.subtitle, style = TextStyle(color = color, fontSize = 11.sp), maxLines = 1)
        }
        return
    }
    when (design) {
        WidgetDesign.STRIP -> Column(base.padding(horizontal = 14.dp, vertical = if (small) 5.dp else 12.dp)) {
            Text("${summary.label}  /  ${summary.courseCode}", style = TextStyle(color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold), maxLines = 1)
            Spacer(GlanceModifier.height(if (small) 2.dp else 6.dp))
            Text("${summary.time}  ·  ${summary.lecturerInitials}  ·  ${summary.location}", style = TextStyle(color = color, fontSize = 12.sp), maxLines = 1)
            if (!small) {
                Spacer(GlanceModifier.height(5.dp))
                Text(summary.title, style = TextStyle(color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = 1)
            }
        }
        WidgetDesign.STANDARD -> Column(base.padding(16.dp)) {
            Text(summary.label, style = TextStyle(color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold), maxLines = 1)
            Spacer(GlanceModifier.height(5.dp))
            Text(summary.title, style = TextStyle(color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold), maxLines = 2)
            Spacer(GlanceModifier.height(4.dp))
            Text("${summary.courseCode} · ${summary.time}", style = TextStyle(color = color, fontSize = 12.sp), maxLines = 1)
            Spacer(GlanceModifier.height(7.dp))
            Box(GlanceModifier.fillMaxWidth().height(1.dp).background(accentText)) { }
            Spacer(GlanceModifier.height(7.dp))
            Text(summary.lecturerNames, style = TextStyle(color = color, fontSize = 12.sp), maxLines = 2)
            Text(summary.location, style = TextStyle(color = accent, fontSize = 11.sp), maxLines = 1)
        }
        WidgetDesign.FUNKY -> Column(base.padding(16.dp)) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("✦  ${summary.label}", modifier = GlanceModifier.defaultWeight(), style = TextStyle(color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                Text("●", style = TextStyle(color = accent, fontSize = 15.sp), maxLines = 1)
            }
            Spacer(GlanceModifier.height(12.dp))
            Text(summary.courseCode, style = TextStyle(color = color, fontSize = 25.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace), maxLines = 1)
            Spacer(GlanceModifier.height(7.dp))
            Text(summary.time, style = TextStyle(color = color, fontSize = 12.sp), maxLines = 1)
            Spacer(GlanceModifier.height(12.dp))
            Text("✳  ${summary.lecturerInitials}", style = TextStyle(color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace), maxLines = 1)
        }
        WidgetDesign.COMPACT -> Column(base.padding(14.dp)) {
            Text(summary.label, style = TextStyle(color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold), maxLines = 1)
            Spacer(GlanceModifier.height(10.dp))
            Text(summary.courseCode, style = TextStyle(color = color, fontSize = 19.sp, fontWeight = FontWeight.Bold), maxLines = 1)
            Spacer(GlanceModifier.height(8.dp))
            Text(summary.time.substringBefore(" · "), style = TextStyle(color = color, fontSize = 11.sp), maxLines = 1)
            Text(summary.time.substringAfter(" · ", ""), style = TextStyle(color = color, fontSize = 11.sp), maxLines = 1)
            Spacer(GlanceModifier.height(10.dp))
            Text("${summary.lecturerInitials} · ${summary.location}", style = TextStyle(color = accent, fontSize = 11.sp), maxLines = 1)
        }
    }
}

abstract class BaseRoutineWidgetReceiver : GlanceAppWidgetReceiver() {
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        RoutineAlarmScheduler.requestRebuild(context)
    }
}
class RoutineWidgetReceiver : BaseRoutineWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = RoutineWidget() }
class StripRoutineWidgetReceiver : BaseRoutineWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = StripRoutineWidget() }
class StandardRoutineWidgetReceiver : BaseRoutineWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = StandardRoutineWidget() }
class CompactRoutineWidgetReceiver : BaseRoutineWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = CompactRoutineWidget() }

suspend fun updateAllRoutineWidgets(context: Context) {
    // updateAll does not restart an active Glance session, so notify its composition too.
    WidgetRevision.changes.update { it + 1 }
    listOf(RoutineWidget(), StripRoutineWidget(), StandardRoutineWidget(), CompactRoutineWidget()).forEach { widget ->
        try { widget.updateAll(context) } catch (e: Exception) { Log.w("RoutinedWidget", "Widget update failed", e) }
    }
}

fun refreshWidgets(context: Context) {
    val app = context.applicationContext
    CoroutineScope(Dispatchers.IO).launch { updateAllRoutineWidgets(app) }
}
