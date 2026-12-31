package app.routined

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.*
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

data class ReminderSettings(val enabled: Boolean, val minutes: Int, val notificationsAllowed: Boolean, val exactAllowed: Boolean)
internal enum class Destination(val label:String,val icon:Int) {
    TODAY("Today",R.drawable.ic_today), ROUTINE("Routine",R.drawable.ic_week),
    DIRECTORY("Courses",R.drawable.ic_book), SETTINGS("Settings",R.drawable.ic_settings)
}
private val colors @Composable get() = MaterialTheme.colorScheme
private val type @Composable get() = MaterialTheme.typography
private val round = RoundedCornerShape(22.dp)
private val gap = Arrangement.spacedBy(12.dp)
private val bottom = PaddingValues(bottom=32.dp)
private fun DayOfWeek.title() = name.lowercase().replaceFirstChar { it.uppercase() }
private fun count(n:Int) = if(n==1) "1 class" else "$n classes"
@Composable private fun Glyph(id:Int, label:String?=null, size:Int=22, tint:Color=LocalContentColor.current) {
    Icon(painterResource(id),label,Modifier.size(size.dp),tint)
}
@Composable private fun Info(icon:Int, text:String, tint:Color=colors.onSurfaceVariant) {
    Row(horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        Box(Modifier.padding(top=2.dp)){ Glyph(icon,size=16,tint=tint) }
        Text(text,style=type.bodyMedium,color=tint)
    }
}
@Composable private fun Heading(text:String, hint:String) {
    Row(Modifier.fillMaxWidth().padding(top=8.dp),verticalAlignment=Alignment.CenterVertically) {
        Text(text,Modifier.weight(1f).semantics { heading() },style=type.titleMedium,fontWeight=FontWeight.Bold)
        Text(hint,style=type.labelMedium,color=colors.onSurfaceVariant)
    }
}
@Composable private fun Panel(body:@Composable ColumnScope.()->Unit) {
    Surface(Modifier.fillMaxWidth(),shape=round,color=colors.surfaceContainer) {
        Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=body)
    }
}
@Composable private fun Empty(title:String, body:String) {
    Panel { Text(title,style=type.titleMedium); Text(body,color=colors.onSurfaceVariant,style=type.bodyMedium) }
}

@Composable
fun RoutinedApp(schedule:Schedule?,appearance:AppearanceSettings,
    target:ClassTarget?, consumeTarget:()->Unit,
    setCanceled:(ClassTarget,Boolean)->Unit,resumed:Boolean,
    onAppearance:(AppearanceSettings)->Unit,reminderSettings:ReminderSettings,onRemindersChanged:(Boolean,Int)->Unit,
    onAllowNotifications:()->Unit,onNotificationSettings:()->Unit,onExactAlarmSettings:()->Unit) {
    val planner=LocalPlanner.current
    val pager=rememberPagerState { Destination.entries.size }
    val scope=rememberCoroutineScope()
    val dest=Destination.entries[pager.settledPage]
    fun navigate(tab:Destination) { scope.launch { pager.glide(tab.ordinal) } }
    var selected by remember(schedule) { mutableStateOf<Lesson?>(null) }
    var linked by remember { mutableStateOf<ClassTarget?>(null) }
    val open:(Lesson)->Unit = { linked=null; selected=it }
    val openEvent:(ClassOccurrence)->Unit = { planner.retire(Tip.ROUTINE);selected=null; linked=it.target() }
    LaunchedEffect(target,schedule) {
        if(target!=null && schedule!=null) {
            selected=null
            linked=target
            consumeTarget()
            if(pager.currentPage!=0) navigate(Destination.TODAY)
        }
    }
    val linkedEvent=linked?.let { link -> schedule?.let { link.resolve(it) } }
    LaunchedEffect(planner.noteTarget,planner.route) {
        val id=planner.noteTarget ?: return@LaunchedEffect
        if(planner.route.isNotEmpty()) return@LaunchedEffect
        val note=planner.study.notes.firstOrNull { it.id==id }
        if(note==null) planner.tell("This note is no longer available.") else {
            selected=null;linked=null;pager.scrollToPage(Destination.DIRECTORY.ordinal)
            planner.edit("note",note.course,note.id)
        }
        planner.noteTarget=null
    }
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(resumed,dest,schedule) {
        if (!resumed) return@LaunchedEffect
        now=Instant.now()
        if (schedule==null) return@LaunchedEffect
        while(true) {
            val local=now.atZone(schedule.timezone)
            val nextMinute=60000L-now.toEpochMilli().mod(60000L)
            val wait=when {
                dest==Destination.ROUTINE || dest==Destination.DIRECTORY -> nextMinute
                dest==Destination.TODAY && ScheduleTimeline.at(schedule,now).current!=null -> minOf(nextMinute,10000L)
                else -> nextMinute
            }
            delay(wait.coerceAtLeast(1L)); now=Instant.now()
        }
    }
    val wake=alarmUi(schedule,now,resumed,reminderSettings.exactAllowed)
    val timeline=remember(schedule,now){ schedule?.let { ScheduleTimeline.at(it,now) } }
    val alarms=planner.getSharedPreferences("scheduled_alarms",0)
    var failed by remember { mutableStateOf(alarms.getBoolean("registrationFailed",false)) }
    DisposableEffect(alarms) {
        val listener=android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs,_ -> failed=prefs.getBoolean("registrationFailed",false) }
        alarms.registerOnSharedPreferenceChangeListener(listener)
        onDispose { alarms.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    BackHandler(dest!=Destination.TODAY && selected==null){ navigate(Destination.TODAY) }
    Scaffold(containerColor=colors.background,bottomBar={
        Surface(color=colors.surfaceContainer) { SlidingBar(pager,dest,::navigate) }
    }) { inner ->
        CompositionLocalProvider(LocalProgress provides report(now)) {
        HorizontalPager(state=pager,modifier=Modifier.fillMaxSize().padding(inner).imePadding(),userScrollEnabled=planner.route.isEmpty()) { page ->
            val dest=Destination.entries[page]
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter) {
            Column(Modifier.widthIn(max=700.dp).fillMaxSize().padding(horizontal=18.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical=15.dp),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        val today=dest==Destination.TODAY
                        val title=when { today && timeline?.showingTomorrow==true -> "Tomorrow"; dest==Destination.DIRECTORY -> "Directory"; else -> dest.label }
                        Text(title,Modifier.semantics { heading() },style=type.headlineLarge,letterSpacing=(-1).sp,fontWeight=FontWeight.Bold)
                        val hint=when(dest) {
                            Destination.TODAY -> timeline?.displayDate?.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")) ?: "Routined"
                            Destination.ROUTINE -> schedule?.let { "${count(it.classes.size)} per week" } ?: "Weekly timetable"
                            Destination.DIRECTORY -> schedule?.let { "${it.courses.size} courses  ·  ${it.faculty.size} faculty" } ?: "Courses and faculty"
                            Destination.SETTINGS -> "Routined  ·  ${BuildConfig.VERSION_NAME}"
                        }
                        Text(hint,style=type.bodyMedium,color=colors.onSurfaceVariant)
                    }
                    if(planner.plan?.slots?.isNotEmpty()==true && dest==Destination.TODAY && timeline?.next==null) FilledTonalButton({planner.edit("class")}) {Text("+ Class")}
                }
                if(planner.hasLegacy) {
                    FilledTonalButton({planner.migrate()},Modifier.fillMaxWidth()) {Text("Use saved routine · enable editing")}
                }
                    if(dest==Destination.SETTINGS) SettingsScreen(schedule,appearance,onAppearance,reminderSettings,onRemindersChanged,onAllowNotifications,onNotificationSettings,onExactAlarmSettings,now,wake)
                    else if(schedule!=null && timeline!=null) when(dest) {
                        Destination.TODAY -> TodayScreen(schedule,timeline,now,if(failed) "Schedule saved. Check alert permissions and retry updates." else null,{RoutineAlarmScheduler.requestRebuild(planner)},openEvent,setCanceled,wake.next)
                        Destination.ROUTINE -> RoutineScreen(schedule,now,open,openEvent,setCanceled)
                        Destination.DIRECTORY -> DirectoryScreen(schedule,open,now)
                        else -> Unit
                    }
                }
                }
            }
        }
    }
    if(linked!=null && linkedEvent==null && schedule!=null) Sheet({linked=null}) {
        Text("This class is no longer on your schedule.",style=type.titleMedium)
    }
    (linkedEvent?.lesson ?: selected)?.let { lesson ->
        Sheet({selected=null;linked=null}) {
            Text(lesson.course,color=colors.primary,style=type.labelLarge)
            Text(lesson.courseName,style=type.headlineSmall,fontWeight=FontWeight.Bold)
            HorizontalDivider(color=colors.outlineVariant)
            val day=linkedEvent?.start?.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")) ?: lesson.day.title()
            Info(R.drawable.ic_today,"$day  ·  ${displayTime(lesson.start)}–${displayTime(lesson.end)}")
            Info(R.drawable.ic_person,lesson.lecturers); Info(R.drawable.ic_pin,lesson.location)
            Info(R.drawable.ic_bell,when { !reminderSettings.enabled -> "Reminders off"; !reminderSettings.notificationsAllowed -> "Notifications blocked"; else -> "${reminderSettings.minutes} min before class" })
            if (linkedEvent != null && now < linkedEvent.end.toInstant()) {
                FilledTonalButton(onClick={
                    linked=null
                    setCanceled(linkedEvent.target(),true)
                },modifier=Modifier.fillMaxWidth()) { Text("Mark canceled") }
                Text("Only this session. Undo before it ends.",style=type.bodySmall,color=colors.onSurfaceVariant)
            }
            planner.plan?.slots?.find { it.id==lesson.slotId }?.let { row ->
                if(row.type.isNotEmpty()) Text(row.type)
                if(linkedEvent!=null && now<linkedEvent.end.toInstant() && row.date.isEmpty()) OutlinedButton({
                    selected=null;linked=null;planner.edit("once",row.id,linkedEvent.start.toLocalDate().toString())
                },Modifier.fillMaxWidth()){ Text("Edit or reschedule this date") }
                OutlinedButton({selected=null;linked=null;planner.edit("class",row.id)},Modifier.fillMaxWidth()) {
                    Text(if(row.date.isEmpty()) "Edit weekly series" else "Edit dated class")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Sheet(close:()->Unit, content:@Composable ColumnScope.()->Unit) {
    ModalBottomSheet(onDismissRequest=close,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),containerColor=colors.surfaceContainer) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start=22.dp,end=22.dp,bottom=24.dp),verticalArrangement=gap) {
            content(); OutlinedButton(close,Modifier.fillMaxWidth()){ Text("Done") }
        }
    }
}

@Composable private fun CanceledRow(event:ClassOccurrence,setCanceled:(ClassTarget,Boolean)->Unit) {
    Surface(shape=round,color=colors.secondaryContainer) {
        Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
            Text("Canceled · ${event.lesson.course}\n${event.start.format(displayFormat())}",Modifier.weight(1f),style=type.labelLarge)
            LinkAction("Undo"){setCanceled(event.target(),false)}
        }
    }
}

@Composable private fun TodayScreen(schedule:Schedule,t:Timeline,now:Instant,error:String?,retry:()->Unit,open:(ClassOccurrence)->Unit,setCanceled:(ClassTarget,Boolean)->Unit,wake:Wake?) {
    val focused=t.current ?: t.next
    val a=LocalPlanner.current
    val empty=a.plan?.slots?.isEmpty()==true
    val today=now.atZone(schedule.timezone).toLocalDate()
    LazyColumn(contentPadding=bottom,verticalArrangement=gap) {
        if(error!=null) item { Surface(shape=round,color=colors.errorContainer) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) { Text(error); LinkAction("Retry",click=retry) }
        } }
        if(empty) {
            item { Panel {
                val (title,body)=dayMessage(schedule,today,true)
                Text(title,style=type.titleLarge);Sub(body)
                Action("Add first class"){a.edit("class")}
            } }
            return@LazyColumn
        }
        if(today<schedule.start) item { Info(R.drawable.ic_today,"Semester starts ${schedule.start}") }
        else schedule.breakAt(today)?.let { period -> item { Info(R.drawable.ic_week,"Vacation through ${period.endInclusive}") } }
        if(wake!=null) item { Info(R.drawable.ic_bell,wake.label()) }
        if(focused!=null) item {
            val onBreak = t.current == null && focused in t.today && t.today.any { !now.isBefore(it.end.toInstant()) }
            Hero(focused,t.current!=null,onBreak,now,open)
            ClassRisk(focused.lesson.slotId,focused.start.toLocalDate().toString())
        }
        else if(schedule.end?.let { today>it }==true) item { Empty("Semester ended","Review attendance in Courses.") }
        else if(today>=schedule.start && !schedule.onVacation(today)) item { Empty("No upcoming classes","Check Routine for schedule changes or add a class.") }
        if(t.current!=null && t.next!=null) item {
            Surface(onClick={open(t.next)},shape=round,color=colors.secondaryContainer) {
                Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
                    Glyph(R.drawable.ic_today); Column(Modifier.weight(1f)) {
                        Text("Up next  ·  ${t.next.start.format(displayFormat())}",style=type.labelMedium)
                        Text(t.next.lesson.courseName,style=type.titleMedium)
                    }; Glyph(R.drawable.ic_right)
                }
            }
        }
        items(schedule.canceled.filter { it.end.toInstant() > now }) { CanceledRow(it,setCanceled) }
        if(t.displayClasses.isNotEmpty()) item { Heading(if(t.showingTomorrow) "Tomorrow’s classes" else "Today’s classes",count(t.displayClasses.size)) }
        else if(focused!=null && today>=schedule.start && !schedule.onVacation(today)) item { Sub("No classes on ${t.displayDate}. See Routine for the week.") }
        items(t.displayClasses) { row ->
            LessonRow(row.lesson,{open(row)},row==t.current,!now.isBefore(row.end.toInstant()))
            if(row!=focused) ClassRisk(row.lesson.slotId,row.start.toLocalDate().toString())
        }
        item { Info(R.drawable.ic_week,"Weekly routine  ·  ${schedule.timezone.id}") }
    }
}

@Composable private fun Hero(event:ClassOccurrence,live:Boolean,onBreak:Boolean,now:Instant,open:(ClassOccurrence)->Unit) {
    val l=event.lesson
    val fg=colors.onPrimary
    val target=if(live) event.end else event.start
    val mins=Duration.between(now,target.toInstant()).minusNanos(1).toMinutes()+1
    val eta=when { mins>=1440 -> event.start.format(DateTimeFormatter.ofPattern("EEE, d MMM")); mins>=60 -> "${mins/60}h ${mins%60}m"; else -> "${mins}m" }
    Surface(onClick={open(event)},shape=RoundedCornerShape(28.dp),color=colors.primary,contentColor=fg) {
        Column(Modifier.fillMaxWidth().drawBehind {
            for(i in 1..5) drawCircle(fg.copy(alpha=.085f),(34+i*14).dp.toPx(),Offset(size.width*.96f,8.dp.toPx()),style=Stroke(2.dp.toPx()))
        }.padding(20.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                val label = when { onBreak -> "ON BREAK"; live -> "IN PROGRESS"; else -> "UP NEXT" }
                Text(label,Modifier.background(fg.copy(alpha=.15f),CircleShape).padding(horizontal=10.dp,vertical=5.dp),style=type.labelSmall,letterSpacing=1.sp,fontWeight=FontWeight.Bold)
                Text(if(live || onBreak) "$eta left" else if(mins<1440) "In $eta" else eta,Modifier.weight(1f),style=type.labelLarge)
                Glyph(R.drawable.ic_right)
            }
            Text(l.courseName,style=type.headlineSmall,letterSpacing=(-.6).sp,fontWeight=FontWeight.Bold)
            Text("${l.course}  ·  ${event.start.format(DateTimeFormatter.ofPattern("EEE, d MMM"))}  ·  ${displayTime(l.start)}–${displayTime(l.end)}",style=type.labelLarge)
            if(live) {
                val elapsed=Duration.between(event.start.toInstant(),now).seconds
                val length=Duration.between(event.start,event.end).seconds.coerceAtLeast(1)
                LinearProgressIndicator(progress={ (elapsed.toFloat()/length).coerceIn(0f,1f) },modifier=Modifier.fillMaxWidth().padding(vertical=3.dp),color=fg,trackColor=fg.copy(alpha=.22f))
            } else HorizontalDivider(color=fg.copy(alpha=.22f))
            if (onBreak) Info(R.drawable.ic_pin,"Next room: ${l.location}",fg)
            Info(R.drawable.ic_person,l.lecturers,fg)
            if (!onBreak) Info(R.drawable.ic_pin,l.location,fg)
        }
    }
}

@Composable private fun LessonRow(l:Lesson,open:(Lesson)->Unit,live:Boolean=false,done:Boolean=false) {
    val detailInk=if(live) colors.onPrimaryContainer else colors.onSurfaceVariant
    Surface(onClick={open(l)},shape=round,color=if(live) colors.primaryContainer else colors.surfaceContainer, contentColor=if(live) colors.onPrimaryContainer else colors.onSurface) {
        Row(Modifier.fillMaxWidth().padding(16.dp),horizontalArrangement=gap) {
            Column { Text(displayTime(l.start),style=type.titleMedium,fontWeight=FontWeight.Bold); Text(displayTime(l.end),style=type.bodySmall,color=detailInk) }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(l.course+when {live -> "  ·  In progress";done -> "  ·  Finished";else -> ""},color=if(live) colors.onPrimaryContainer else colors.primary,style=type.labelMedium,fontWeight=FontWeight.Bold)
                Text(l.courseName,style=type.titleMedium,fontWeight=FontWeight.SemiBold)
                Text("${l.lecturers}  ·  ${l.location.substringAfterLast(',').trim()}",style=type.bodySmall,color=detailInk)
            }
            Glyph(R.drawable.ic_right,size=16,tint=detailInk)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun RoutineScreen(schedule:Schedule,now:Instant,open:(Lesson)->Unit,openEvent:(ClassOccurrence)->Unit,setCanceled:(ClassTarget,Boolean)->Unit) {
    val planner=LocalPlanner.current
    var picked by rememberSaveable(schedule.timezone.id){mutableStateOf("")}
    var dated by rememberSaveable { mutableStateOf(false) }
    val today=now.atZone(schedule.timezone).toLocalDate()
    val date=if(picked.isEmpty()) today else picked.asDate()
    val day=date.dayOfWeek
    val changed=date in schedule.overrides || schedule.onVacation(date)
    val progress=LocalProgress.current
    var review by rememberSaveable { mutableStateOf(false) }
    if(review && progress!=null) History(progress,null){review=false}
    val completed=progress?.past.orEmpty().filter { it.date==date.toString() }
    val unmarked=completed.count { it.unmarked() }
    val allUnmarked=progress?.past.orEmpty().count { it.unmarked() }
    val classes=if(progress==null) schedule.lessonsOn(date) else ScheduleTimeline.onDate(schedule,date)
        .filter { it.end.toInstant()>now && completed.none { past->past.slot==it.lesson.slotId } }.map { it.lesson }
    val days=listOf(DayOfWeek.SUNDAY)+DayOfWeek.entries.dropLast(1)
    Column(verticalArrangement=gap) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cell=maxOf(48.dp,(maxWidth-12.dp)/7)
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                days.forEach { d ->
                    val chosen=day==d
                    Surface(onClick={ dated=false;picked=weekDate(date,d).toString() },modifier=Modifier.width(cell).heightIn(min=48.dp).semantics { selected=chosen; contentDescription=d.title() },shape=RoundedCornerShape(16.dp),color=if(chosen) colors.primary else colors.surfaceContainer) {
                        Column(Modifier.padding(vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)) {
                            Text(d.title().take(2),style=type.labelLarge,fontWeight=FontWeight.Bold)
                            val tabDate=weekDate(date,d)
                            val hasClass=if(progress==null || tabDate>today) schedule.lessonsOn(tabDate).isNotEmpty()
                                else progress.past.any { it.date==tabDate.toString() && !it.canceled } ||
                                    (tabDate==today && ScheduleTimeline.onDate(schedule,today).any { it.end.toInstant()>now })
                            Box(Modifier.size(5.dp).background(if(hasClass) LocalContentColor.current else Color.Transparent,CircleShape))
                        }
                    }
                }
            }
        }
        FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            PickDate("Date",date.toString()){picked=it;dated=true}
            if(planner.plan!=null) FilledTonalButton({planner.weekday=day.value;planner.edit(if(dated) "makeup" else "class",on=date.toString())}) {Text("+ Class")}
        }
        key(date) {
            LazyColumn(contentPadding=bottom,verticalArrangement=gap) {
                item { Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(day.title(),Modifier.weight(1f),style=type.titleLarge,fontWeight=FontWeight.Bold)
                    if(picked.isNotEmpty()) LinkAction("Today"){picked="";dated=false}
                    Text(count(classes.size+completed.count { !it.canceled }),style=type.labelMedium,color=colors.onSurfaceVariant)
                } }
                if(planner.plan!=null) item {
                    Column {
                        NavRow("Manage classes & makeups"){planner.edit("classes")}
                        if(progress!=null && progress.past.isNotEmpty()) NavRow(if(allUnmarked>0) "Review unmarked ($allUnmarked)" else "Attendance history"){review=true}
                    }
                }
                if(changed && !schedule.onVacation(date)) item { Info(R.drawable.ic_week,"Changes for ${date.format(DateTimeFormatter.ofPattern("d MMM yyyy"))} only") }
                if(classes.isEmpty() && completed.isEmpty()) item {
                    val (title,body)=dayMessage(schedule,date,planner.plan?.slots?.isEmpty()==true)
                    Empty(title,body)
                }
                if(planner.undoTeacher!=null) item { UndoTeacher() }
                if(unmarked>0) item { Sub("$unmarked unmarked on this day") }
                items(completed,key={it.slot+":"+it.date}) { AttendanceCard(it) }
                items(classes) { lesson -> LessonRow(lesson,{
                    val event=ScheduleTimeline.onDate(schedule,date).firstOrNull { it.lesson==lesson }
                    if(event!=null) openEvent(event) else open(lesson)
                })
                    ClassRisk(lesson.slotId,date.toString())
                }
                items(schedule.canceled.filter { it.start.toLocalDate()==date && it.end.toInstant()>now }) { CanceledRow(it,setCanceled) }
                if(progress!=null) routineTip(planner.tips,unmarked>0,classes.isNotEmpty())?.let { tip -> item { InlineTip(tip) } }
                item { Info(R.drawable.ic_week,"${if(changed) "Adjusted schedule" else "Weekly pattern"}  ·  ${schedule.timezone.id}") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun DirectoryScreen(schedule:Schedule,open:(Lesson)->Unit,now:Instant) {
    val planner=LocalPlanner.current
    val progress=LocalProgress.current
    var faculty by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var detail by remember(schedule) { mutableStateOf<String?>(null) }
    val entries=if(faculty) schedule.faculty else schedule.courses
    val rows=entries.filter { it.key.contains(query.trim(),true)||it.value.contains(query.trim(),true) }.toSortedMap().entries.toList()
    Column(verticalArrangement=gap) {
        Options(listOf("Courses","Teachers"),if(faculty) "Teachers" else "Courses") { faculty=it=="Teachers"; query=""; detail=null }
        if(planner.plan!=null) FlowRow {
            FilledTonalButton({planner.edit(if(faculty) "teacher" else "course")}) {Text(if(faculty) "+ Add teacher" else "+ Add course")}
            LinkAction("Archived"){planner.edit("archive")}
        }
        OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,shape=round,
            leadingIcon={ Glyph(R.drawable.ic_search) },trailingIcon={ if(query.isNotEmpty()) IconButton({query=""}){Glyph(R.drawable.ic_close,"Clear search")} },
            placeholder={Text(if(faculty) "Name or initials" else "Course name or code")})
        key(faculty,query) { LazyColumn(contentPadding=bottom,verticalArrangement=Arrangement.spacedBy(8.dp)) {
            if(rows.isEmpty()) item {
                if(query.isNotBlank()) Empty("No matches","Try a shorter name or code.")
                else if(faculty) Empty("No teachers yet","Teachers are optional. Use + Add teacher above to save a name or contact details.")
                else Empty("No courses yet","Use + Add course above to save your first subject.")
            }
            if(!faculty && rows.isNotEmpty() && query.isBlank() && Tip.COURSE in planner.tips) item { InlineTip(Tip.COURSE) }
            items(rows,key={it.key}) { e ->
                Surface(onClick={if(!faculty) planner.retire(Tip.COURSE);detail=e.key},shape=round,color=colors.surfaceContainer) {
                    Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
                        Box(Modifier.size(42.dp).background(colors.primaryContainer,CircleShape),contentAlignment=Alignment.Center){Glyph(if(faculty) R.drawable.ic_person else R.drawable.ic_book,tint=colors.onPrimaryContainer)}
                        Column(Modifier.weight(1f)) {
                            Text(e.key,style=type.labelMedium,color=colors.primary); Text(e.value,style=type.titleMedium)
                            if(!faculty && progress!=null) planner.plan?.courses?.find { it.label==e.key }?.let { c ->
                                val t=progress.stats(c.id)
                                Sub(if(t.held==0) "No classes held yet" else "${t.attended}/${t.held} attended · ${percentText(t.attended,t.held)}" + if(t.unmarked>0) " provisional · ${t.unmarked} unmarked" else "")
                                RegisterWarning(progress.registers[c.id].orEmpty())
                            }
                        }
                        Glyph(R.drawable.ic_right,size=18,tint=colors.onSurfaceVariant)
                    }
                }
            }
        } }
    }
    detail?.let { id -> Sheet({detail=null}) {
        Text(id,color=colors.primary,style=type.labelLarge); Text(entries[id].orEmpty(),style=type.headlineSmall,fontWeight=FontWeight.Bold)
        planner.plan?.let { p ->
            val teacher=p.teachers.find { faculty && it.label==id }
            val course=p.courses.find { !faculty && it.label==id }
            if(course!=null && progress!=null) CourseProgress(course,progress,now)
            listOfNotNull(teacher?.designation,teacher?.department,teacher?.office,teacher?.phone,teacher?.email,course?.type,course?.credits?.takeIf { it.isNotBlank() }?.let { "$it credits" }).filter { it.isNotBlank() }.forEach { Text(it) }
            NavRow(if(faculty) "Edit teacher" else "Edit course"){detail=null;planner.edit(if(faculty) "teacher" else "course",teacher?.id ?: course?.id.orEmpty())}
        }
        val related=schedule.classes.filter { if(faculty) id in it.lecturerIds else it.course==id }
        Heading("Weekly schedule",count(related.size))
        related.forEach { l ->
            val who=if(faculty) "${l.course} · ${l.courseName}" else l.lecturers
            Item("${l.day.title()}  ·  ${displayTime(l.start)}–${displayTime(l.end)}","$who\n${l.location}"){detail=null;open(l)}
        }
    } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Options(values:List<String>,current:String,choose:(String)->Unit) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        values.forEach { option ->
            FilterChip(selected=option==current,onClick={choose(option)},shape=CircleShape,label={Text(option)},
                colors=FilterChipDefaults.filterChipColors(selectedContainerColor=colors.primary,selectedLabelColor=colors.onPrimary))
        }
    }
}
@Composable private fun Group(icon:Int,title:String,body:@Composable ColumnScope.()->Unit) {
    Panel {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap){ Glyph(icon,tint=colors.primary); Text(title,style=type.titleMedium,fontWeight=FontWeight.Bold) }
        body()
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun SettingsScreen(schedule:Schedule?,appearance:AppearanceSettings,
    change:(AppearanceSettings)->Unit,r:ReminderSettings,remind:(Boolean,Int)->Unit,allow:()->Unit,notifications:()->Unit,exact:()->Unit,now:Instant,wake:AlarmUi) {
    val planner=LocalPlanner.current
    val context=LocalContext.current
    LazyColumn(contentPadding=bottom,verticalArrangement=gap) {
        planner.plan?.let { p -> item { Group(R.drawable.ic_week,p.term.name) {
            Text("${p.term.start} – ${p.term.end.ifEmpty { "Open ended" }} · ${p.term.zone}")
            NavRow("Semester & weekly days off"){planner.edit("semester")}
            HorizontalDivider()
            NavRow("Vacations (${p.breaks.size})"){planner.edit("vacations")}
        } } }
        item { Group(R.drawable.ic_palette,"Appearance") {
            Options(listOf("System","Light","Dark"),appearance.mode){change(appearance.copy(mode=it))}
            if(planner.plan!=null) {
                Text("Time format",style=type.titleSmall)
                Options(listOf("24-hour","12-hour"),if(planner.twelve) "12-hour" else "24-hour") { planner.changeStudy(planner.study,it=="12-hour") }
            }
            Text("Color palette",style=type.titleSmall)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                val options=if(android.os.Build.VERSION.SDK_INT>=31) listOf("System","Ocean","Violet","Forest","Coral") else listOf("Ocean","Violet","Forest","Coral")
                options.forEach { name ->
                    val p=palette(context,appearance.copy(accent=name))
                    val picked=name==appearance.accent || (name=="Ocean" && appearance.accent !in options)
                    Column(Modifier.clip(RoundedCornerShape(14.dp)).clickable {change(appearance.copy(accent=name))}.semantics { selected=picked }.padding(horizontal=3.dp,vertical=6.dp).widthIn(min=44.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.size(34.dp).background(p.primary,CircleShape),contentAlignment=Alignment.Center){ if(picked) Glyph(R.drawable.ic_check,tint=p.onPrimary) }
                        Text(name,Modifier.padding(top=5.dp),style=type.labelSmall)
                    }
                }
            }
            Text(if(android.os.Build.VERSION.SDK_INT>=31) "System colors follow your device. Widgets use the same palette." else "Widgets use the same colors as the app.",style=type.bodySmall,color=colors.onSurfaceVariant)
        } }
        item { Group(R.drawable.ic_book,"Help") {
            NavRow("Getting started","Classes, attendance, alerts and backups"){planner.edit("help")}
        } }
        item { Group(R.drawable.ic_bell,"Class reminders") {
            Row(verticalAlignment=Alignment.CenterVertically) { Text("Notify before class",Modifier.weight(1f)); Switch(r.enabled,{remind(it,r.minutes)},Modifier.semantics {contentDescription="Class reminders"}) }
            accessSummary(r.enabled,r.notificationsAllowed,r.exactAllowed,false)?.let { Sub(it) }
            if(!r.enabled) return@Group
            if(r.notificationsAllowed && schedule!=null) {
                val alert=remember(schedule,now,r.minutes) { ReminderPlanner.plan(schedule,now,r.minutes).firstOrNull() }
                val description=if(alert==null) "No upcoming alerts" else {
                    val time=alert.fireAt.atZone(schedule.timezone).format(displayFormat())
                    "Next planned alert: ${alert.lesson.course}\n$time · ${schedule.timezone.id}"
                }
                Info(R.drawable.ic_today,description)
            }
            Options(listOf("5 min","10 min","15 min","30 min"),"${r.minutes} min"){remind(true,it.substringBefore(' ').toInt())}
            HorizontalDivider(color=colors.outlineVariant)
            if(r.notificationsAllowed) Info(R.drawable.ic_check,"Notifications allowed") else {
                LinkAction("Allow notifications",click=allow)
                NavRow("Notification settings",cue=Cue.EXTERNAL,click=notifications)
            }
            if(r.exactAllowed) Info(R.drawable.ic_check,"Precise alarms allowed") else {
                NavRow("Allow precise alarms","Android may delay reminders and widget updates.",Cue.EXTERNAL,exact)
            }
        } }
        item { Group(R.drawable.ic_bell,"First class alarm") { WakeControls(wake,r.exactAllowed,allow,notifications,exact) } }
        item { Group(R.drawable.ic_tiles,"Home screen") {
            Text("Long-press an empty spot on your home screen. Choose Widgets, then Routined.",style=type.bodyMedium)
            Text("Strip 4×1   ·   Details 4×2   ·   Studio 3×2   ·   Compact 2×2",style=type.bodySmall,color=colors.onSurfaceVariant)
        } }
        item { Group(R.drawable.ic_file,"Data management") {
            Sub("Back up before uninstalling or replacing a routine. Backups include contacts, attendance and notes and are not encrypted.")
            if(planner.plan!=null) {
                Button({planner.file("backup")}) {Text("Save private backup")}
                HorizontalDivider()
                Text("Share a timetable",style=type.titleSmall)
                Sub("Includes names, rooms and times. Excludes contacts, personal cancellations, attendance and notes.")
                NavRow("Export Markdown v2","Recommended for sharing",Cue.EXPORT){planner.file("share")}
                NavRow("Export classic v1","For simple timetables",Cue.EXPORT){planner.file("classic")}
                HorizontalDivider()
            }
            Text("Replace routine",style=type.titleSmall)
            NavRow("Import Markdown","Use a shared timetable",Cue.IMPORT){planner.file("import")}
            NavRow("Restore backup","Use a private JSON file",Cue.IMPORT){planner.file("restore")}
        } }
    }
}
