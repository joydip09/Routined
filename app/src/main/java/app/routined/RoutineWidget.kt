package app.routined

import android.content.Context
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
private data class WidgetRenderState(val summary:WidgetSummary,val background:Color,val foreground:Color,val accent:Color,val fontScale:Float)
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
            WidgetLayout(state.summary,design,state.background,state.foreground,state.accent,state.fontScale)
        }
    }
}
private fun readWidgetState(context:Context):WidgetRenderState {
    val prefs=context.getSharedPreferences("MainActivity",Context.MODE_PRIVATE)
    val settings=AppearanceSettings(prefs.getString("appearance_mode",null)?:"System",prefs.getString("appearance_accent",null)?:"System")
    val p=palette(context,settings)
    return WidgetRenderState(WidgetPresenter.build(cachedSchedule(context),Instant.now(),PlannerStore.db(context).data().state()?.twelve==true),lerp(p.surfaceContainer,p.primary,.065f),p.onSurface,p.primary,context.resources.configuration.fontScale)
}
class RoutineWidget:BaseRoutineWidget(WidgetDesign.FUNKY)
class StripRoutineWidget:BaseRoutineWidget(WidgetDesign.STRIP)
class StandardRoutineWidget:BaseRoutineWidget(WidgetDesign.STANDARD)
class CompactRoutineWidget:BaseRoutineWidget(WidgetDesign.COMPACT)

@Composable private fun Line(value:String,ink:Color,size:Int,bold:Boolean=false,lines:Int=1,mod:GlanceModifier=GlanceModifier) {
    Text(value,modifier=mod,maxLines=lines,style=TextStyle(color=ColorProvider(ink),fontSize=size.sp,
        fontWeight=if(bold) FontWeight.Bold else FontWeight.Normal,fontFamily=FontFamily.SansSerif))
}

@Composable private fun Rule(color:Color) {
    Box(GlanceModifier.fillMaxWidth().height(1.dp).background(color)) {}
}

@Composable internal fun WidgetLayout(summary:WidgetSummary,design:WidgetDesign,background:Color,foreground:Color,accentText:Color,fontScale:Float) {
    val s=summary
    val size=LocalSize.current
    val studio=design==WidgetDesign.FUNKY
    val bg=if(studio) accentText else background
    val fg=if(studio) background else foreground
    val accent=if(studio) background else accentText
    val soft=lerp(bg,accent,.25f)
    val context=LocalContext.current
    val base=GlanceModifier.fillMaxSize().background(bg).cornerRadius(24.dp).clickable(actionStartActivity(classIntent(context,s.target)))
    val room=s.location.substringAfterLast(',').trim()
    val date=s.time.substringBefore(" · ")
    val range=s.time.substringAfter(" · ",s.time)
    val longClock=range.length>11
    // Launcher cells vary considerably in height. Fit the actual allocation, not the grid count.
    val scale=fontScale.coerceAtLeast(1f)
    val h=size.height.value/scale
    val w=size.width.value/scale
    val tall=h>=218
    val short=h<156
    if(s.courseCode.isBlank()) {
        Column(base.padding(horizontal=12.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically) {
            Line(s.title,fg,if(short) 17 else 22,true,2)
            if(h>72) Line(s.subtitle,accent,15,lines=2)
        }; return
    }
    when(design) {
        WidgetDesign.STRIP -> {
            val large=h>=96 && w>=310
            val codeSize=if(s.courseCode.length>=9) 24 else 28
            Row(base.padding(horizontal=12.dp,vertical=if(large) 12.dp else 4.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(GlanceModifier.defaultWeight().fillMaxHeight(),verticalAlignment=Alignment.CenterVertically) {
                    Line(s.label,accent,if(large) 14 else 11,true)
                    if(large) Spacer(GlanceModifier.defaultWeight())
                    Line(s.courseCode,fg,if(large) codeSize else if(w>=310) 20 else 15,true)
                    if(large) {
                        Spacer(GlanceModifier.defaultWeight())
                        Line(date,accent,17,true)
                    }
                }
                Box(GlanceModifier.width(1.dp).fillMaxHeight().background(soft)){}
                Spacer(GlanceModifier.width(11.dp))
                Column(GlanceModifier.defaultWeight().fillMaxHeight(),verticalAlignment=Alignment.CenterVertically) {
                    if(large) {
                        Line(s.lecturerInitials,accent,15,true)
                        Spacer(GlanceModifier.defaultWeight())
                        Line(range,fg,if(longClock) 15 else 23,true)
                        Spacer(GlanceModifier.defaultWeight())
                        Line(room,accent,17,true)
                    } else {
                        if(longClock) Line(range,fg,if(w>=310) 13 else 11,true)
                        else Line("${date.substringAfter(", ")} · $range",fg,if(w>=310) 14 else 11,true)
                        Line("${s.lecturerInitials} · $room",accent,if(w>=310) 13 else 11)
                    }
                }
            }
        }
        WidgetDesign.STANDARD -> {
            val dense=s.title.length>47 || s.lecturerNames.length>34 || w<320
            val paired=s.nextLine.isNotEmpty() && s.nextTarget!=null
            val titleSize=when { short -> 15; paired && !tall -> 17; !tall -> 19; paired && dense -> 20; dense -> 22; paired -> 24; else -> 26 }
            Column(base.padding(horizontal=13.dp,vertical=if(paired) 7.dp else if(tall) 13.dp else 6.dp)) {
                Row(GlanceModifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Line(s.label,accent,if(tall) 15 else 12,true,mod=GlanceModifier.defaultWeight())
                    Line(s.courseCode,accent,if(tall) 17 else 13,true)
                }
                Spacer(GlanceModifier.defaultWeight())
                Line(s.title,fg,titleSize,true,when { paired && short -> 1; tall -> 3; else -> 2 })
                Line(s.time,accent,if(longClock) 13 else if(tall) 19 else if(short) 13 else 16,true)
                Spacer(GlanceModifier.defaultWeight())
                if(!short && !paired) Rule(soft)
                Spacer(GlanceModifier.defaultWeight())
                Line(s.lecturerNames,fg,if(tall && dense) 16 else if(tall) 19 else if(short) 12 else 15,true,if(tall) 2 else 1)
                if(h>=130 && (!paired || h>=170)) {
                    val location=if(tall && w>=320 && s.location.length<=40) s.location else room
                    Line(location,accent,when { !tall -> 13; location.length>32 -> 15; else -> 17 })
                }
                if(paired) {
                    Column(GlanceModifier.fillMaxWidth().clickable(actionStartActivity(classIntent(context,s.nextTarget)))) {
                        if(!short) Spacer(GlanceModifier.height(4.dp))
                        Rule(soft)
                        Line(s.nextLine,accent,if(tall && s.nextLine.length<=36) 16 else 13,true,
                            mod=GlanceModifier.fillMaxWidth().padding(vertical=if(tall) 7.dp else 2.dp))
                    }
                }
            }
        }
        WidgetDesign.FUNKY -> {
            val codeSize=when { short -> 25; w<225 -> 31; s.courseCode.length>=9 -> 38; !tall -> 36; else -> 48 }
            Column(base.padding(horizontal=13.dp,vertical=if(tall) 15.dp else 7.dp)) {
                Row(GlanceModifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Line(s.label,fg,if(tall) 15 else 12,true,mod=GlanceModifier.defaultWeight())
                    Line(s.lecturerInitials,bg,if(tall && s.lecturerInitials.length<=5) 21 else 14,true,
                        mod=GlanceModifier.background(fg).cornerRadius(16.dp).padding(horizontal=9.dp,vertical=3.dp))
                }
                Spacer(GlanceModifier.defaultWeight())
                Line(s.courseCode,fg,codeSize,true)
                Spacer(GlanceModifier.defaultWeight())
                if(!short) Rule(soft)
                Spacer(GlanceModifier.defaultWeight())
                Line(date,fg,if(tall) 19 else 14)
                Line(range,fg,if(longClock) (if(w>=225) 19 else 14) else if(tall && w>=225) 33 else if(short) 18 else 24,true)
            }
        }
        WidgetDesign.COMPACT -> {
            val wide=w>=156
            Column(base.padding(horizontal=if(wide) 11.dp else 7.dp,vertical=if(tall) 14.dp else 6.dp)) {
                Line(s.label,accent,if(tall) 14 else 12,true)
                Spacer(GlanceModifier.defaultWeight())
                Line(s.courseCode,fg,when { short || !wide -> 17; !tall -> 22; s.courseCode.length>=9 -> 24; else -> 29 },true)
                Spacer(GlanceModifier.defaultWeight())
                Line(date,accent,if(tall) 16 else 13)
                if(longClock) Line(range.replace("–","–\n"),fg,if(tall) 17 else 13,true,2)
                else Line(range,fg,if(tall && wide) 21 else if(wide) 18 else 14,true)
                Spacer(GlanceModifier.defaultWeight())
                if(tall) {
                    Rule(soft)
                    Spacer(GlanceModifier.defaultWeight())
                    Column {
                        Line(s.lecturerInitials,accent,18,true)
                        Line(room,fg,17)
                    }
                } else Line("${s.lecturerInitials} · $room",accent,if(short) 11 else 13)
            }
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
