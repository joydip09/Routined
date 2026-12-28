package app.routined

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import java.time.Instant
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

enum class WidgetDesign { STRIP, STANDARD, FUNKY, COMPACT }
private data class WidgetRenderState(val summary:WidgetSummary,val background:Color,val foreground:Color,val accent:Color)
private object WidgetRevision { val changes=MutableStateFlow(0L) }

abstract class BaseRoutineWidget(private val design:WidgetDesign):GlanceAppWidget() {
    override val sizeMode:SizeMode=SizeMode.Exact
    override suspend fun provideGlance(context:Context,id:GlanceId) {
        val initial=withContext(Dispatchers.IO){ readWidgetState(context) }
        provideContent {
            val revision by WidgetRevision.changes.collectAsState()
            val state by produceState(initialValue=initial,key1=revision){
                value=withContext(Dispatchers.IO){readWidgetState(context)}
            }
            WidgetLayout(state.summary,design,state.background,state.foreground,state.accent)
        }
    }
}
private fun readWidgetState(context:Context):WidgetRenderState {
    val prefs=context.getSharedPreferences("MainActivity",Context.MODE_PRIVATE)
    val settings=AppearanceSettings(prefs.getString("appearance_mode",null)?:"System",prefs.getString("appearance_accent",null)?:"System")
    val p=palette(context,settings)
    return WidgetRenderState(WidgetPresenter.build(cachedSchedule(context),Instant.now()),lerp(p.surfaceContainer,p.primary,.065f),p.onSurface,p.primary)
}
class RoutineWidget:BaseRoutineWidget(WidgetDesign.FUNKY)
class StripRoutineWidget:BaseRoutineWidget(WidgetDesign.STRIP)
class StandardRoutineWidget:BaseRoutineWidget(WidgetDesign.STANDARD)
class CompactRoutineWidget:BaseRoutineWidget(WidgetDesign.COMPACT)

@Composable private fun Line(value:String,ink:Color,size:Int,bold:Boolean=false,lines:Int=1,mono:Boolean=false,mod:GlanceModifier=GlanceModifier) {
    Text(value,modifier=mod,maxLines=lines,style=TextStyle(color=ColorProvider(ink),fontSize=size.sp,
        fontWeight=if(bold) FontWeight.Bold else FontWeight.Normal,fontFamily=if(mono) FontFamily.Monospace else FontFamily.SansSerif))
}
@Composable internal fun WidgetLayout(summary:WidgetSummary,design:WidgetDesign,background:Color,foreground:Color,accentText:Color) {
    val s=summary
    val size=LocalSize.current
    val short=size.height<155.dp
    val tall=size.height>=195.dp
    val narrow=size.width<155.dp
    val studio=design==WidgetDesign.FUNKY
    val bg=if(studio) accentText else background
    val fg=if(studio) background else foreground
    val accent=if(studio) background else accentText
    val soft=lerp(bg,accent,.15f)
    val base=GlanceModifier.fillMaxSize().background(bg).cornerRadius(24.dp).clickable(actionStartActivity(Intent(LocalContext.current,MainActivity::class.java)))
    val room=s.location.substringAfterLast(',').trim()
    val date=s.time.substringBefore(" · ")
    val range=s.time.substringAfter(" · ",s.time)
    if(s.courseCode.isBlank()) {
        Column(base.padding(horizontal=12.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically) {
            Line(s.title,fg,14,true,2)
            if(size.height>65.dp) Line(s.subtitle,accent,11,lines=2)
        }; return
    }
    when(design) {
        WidgetDesign.STRIP -> Row(base.padding(horizontal=13.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight()) {
                Line(s.label,accent,10,true)
                Line(s.courseCode,fg,if(size.width<300.dp) 13 else 16,true)
            }
            Box(GlanceModifier.width(2.dp).height(30.dp).background(soft)){}
            Spacer(GlanceModifier.width(10.dp))
            Column(GlanceModifier.width(if(size.width<300.dp) 125.dp else 177.dp)) {
                Line("${date.substringBefore(',')}  $range",fg,13,true)
                Line("${s.lecturerInitials}  ·  $room",accent,11)
            }
        }
        WidgetDesign.STANDARD -> Column(base.padding(horizontal=if(short) 11.dp else 17.dp,vertical=if(short) 6.dp else 14.dp),verticalAlignment=Alignment.CenterVertically) {
            Row(GlanceModifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Line(s.label,accent,10,true,mod=GlanceModifier.defaultWeight())
                Line(s.courseCode,accent,11,true,mod=GlanceModifier.background(soft).cornerRadius(12.dp).padding(horizontal=8.dp,vertical=2.dp))
            }
            Spacer(GlanceModifier.height(if(short) 2.dp else 7.dp))
            Line(s.title,fg,if(short) 15 else 19,true,if(tall) 3 else if(short) 1 else 2)
            Line(s.time,accent,if(short) 12 else 14,true)
            if(!short) Column(GlanceModifier.fillMaxWidth().padding(vertical=7.dp)) {
                Box(GlanceModifier.fillMaxWidth().height(1.dp).background(soft)){}
            }
            Line(s.lecturerNames,fg,if(short) 11 else 13,lines=if(tall) 2 else 1)
            Line(if(short) room else s.location,accent,12,lines=if(tall) 2 else 1)
        }
        WidgetDesign.FUNKY -> Column(base.padding(if(short) 9.dp else 16.dp),verticalAlignment=Alignment.CenterVertically) {
            Line(s.label,fg,11,true,mono=true)
            Spacer(GlanceModifier.height(if(short) 2.dp else 10.dp))
            Line(s.courseCode,fg,if(short || size.width<225.dp) 22 else 30,true,mono=true)
            Line(s.time,fg,if(short) 11 else 13,true)
            Spacer(GlanceModifier.height(if(short) 3.dp else 12.dp))
            Line(s.lecturerInitials,bg,if(short) 12 else 16,true,mono=true,mod=GlanceModifier.background(fg).cornerRadius(18.dp).padding(horizontal=11.dp,vertical=3.dp))
        }
        WidgetDesign.COMPACT -> Column(base.padding(if(short || narrow) 8.dp else 14.dp),verticalAlignment=Alignment.CenterVertically) {
            Line(s.label,accent,10,true)
            Spacer(GlanceModifier.height(if(short) 2.dp else 8.dp))
            Line(s.courseCode,fg,if(narrow || short) 15 else 19,true)
            Line(date,accent,11)
            Line(range,fg,if(narrow) 12 else 15,true)
            Spacer(GlanceModifier.height(if(short) 2.dp else 8.dp))
            if(tall) { Line(s.lecturerInitials,accent,13,true); Line(room,fg,12) }
            else Line("${s.lecturerInitials} · $room",accent,11)
        }
    }
}
abstract class BaseRoutineWidgetReceiver:GlanceAppWidgetReceiver() {
    override fun onEnabled(context:Context) { super.onEnabled(context); RoutineAlarmScheduler.requestRebuild(context) }
}
class RoutineWidgetReceiver:BaseRoutineWidgetReceiver(){override val glanceAppWidget:GlanceAppWidget=RoutineWidget()}
class StripRoutineWidgetReceiver:BaseRoutineWidgetReceiver(){override val glanceAppWidget:GlanceAppWidget=StripRoutineWidget()}
class StandardRoutineWidgetReceiver:BaseRoutineWidgetReceiver(){override val glanceAppWidget:GlanceAppWidget=StandardRoutineWidget()}
class CompactRoutineWidgetReceiver:BaseRoutineWidgetReceiver(){override val glanceAppWidget:GlanceAppWidget=CompactRoutineWidget()}
suspend fun updateAllRoutineWidgets(context:Context) {
    WidgetRevision.changes.update { it+1 }
    listOf(RoutineWidget(),StripRoutineWidget(),StandardRoutineWidget(),CompactRoutineWidget()).forEach { widget ->
        try { widget.updateAll(context) } catch(e:Exception){Log.w("RoutinedWidget","Widget update failed",e)}
    }
}
fun refreshWidgets(context:Context) {
    val app=context.applicationContext
    CoroutineScope(Dispatchers.IO).launch { updateAllRoutineWidgets(app) }
}
