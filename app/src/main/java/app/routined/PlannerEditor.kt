package app.routined

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.*

private val gap=Arrangement.spacedBy(12.dp)
private val full=Modifier.fillMaxWidth()
private val shape=RoundedCornerShape(18.dp)
private val days=listOf(7,1,2,3,4,5,6)
internal fun Int.dayName()=DayOfWeek.of(this).name.lowercase().replaceFirstChar { it.uppercase() }
@Composable internal fun field(initial:String="")=rememberSaveable { mutableStateOf(initial) }
@Composable internal fun Input(label:String,value:String,change:(String)->Unit) {
    OutlinedTextField(value,{ change(it.take(240)) },full,label={Text(label)},singleLine=true,shape=shape)
}
@Composable internal fun Sub(text:String) { Text(text,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant) }
@Composable internal fun Action(title:String,enabled:Boolean=true,click:()->Unit) {
    Button(click,full.heightIn(min=50.dp),enabled=enabled && !LocalPlanner.current.busy) { Text(title) }
}
@Composable internal fun Item(title:String,subtitle:String="",click:()->Unit) {
    Surface(modifier=full,shape=shape,color=MaterialTheme.colorScheme.surfaceContainerHigh) {
        Box(Modifier.padding(horizontal=8.dp)) { NavRow(title,subtitle,click=click) }
    }
}
@Composable internal fun Form(title:String,close:()->Unit,content:@Composable ColumnScope.()->Unit) {
    Dialog(close,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.surface) {
            Column(Modifier.safeDrawingPadding().imePadding().widthIn(max=640.dp).padding(horizontal=20.dp)) {
                Row(full,verticalAlignment=Alignment.CenterVertically) {
                    Text(title,Modifier.weight(1f),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                    TextButton(close) { Text("Close") }
                }
                Column(full.verticalScroll(rememberScrollState()).padding(vertical=16.dp),verticalArrangement=gap,content=content)
            }
        }
    }
}
@Composable internal fun PickDate(label:String,value:String,onChange:(String)->Unit) {
    val c=LocalContext.current
    OutlinedButton({
        val d=value.takeIf { it.isNotBlank() }?.asDate() ?: LocalDate.now()
        DatePickerDialog(c,{ _,y,m,day->onChange(LocalDate.of(y,m+1,day).toString()) },d.year,d.monthValue-1,d.dayOfMonth).show()
    },Modifier.heightIn(min=48.dp)) { Icon(painterResource(R.drawable.ic_week),null,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("$label  ·  ${value.ifBlank { "Not set" }}") }
}
@Composable internal fun Clock(label:String,value:String,onChange:(String)->Unit) {
    val c=LocalContext.current
    val twelve=LocalPlanner.current.twelve
    OutlinedButton({
        val t=LocalTime.parse(value)
        TimePickerDialog(c,{ _,h,m->onChange(LocalTime.of(h,m).toString()) },t.hour,t.minute,!twelve).show()
    },Modifier.heightIn(min=48.dp)) { Icon(painterResource(R.drawable.ic_today),null,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("$label  ${clockText(value,twelve)}") }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Week(selected:List<Int>,multi:Boolean,change:(List<Int>)->Unit) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        days.forEach { d -> FilterChip(d in selected,{change(if(!multi) listOf(d) else if(d in selected) selected-d else selected+d)},label={Text(d.dayName().take(3))}) }
    }
}
@Composable internal fun Setup(a:MainActivity) {
    val p=a.plan
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Spacer(Modifier.height(32.dp))
            Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_week),null,Modifier.size(54.dp),tint=MaterialTheme.colorScheme.primary)
            if(p==null) {
                Text("Routined",style=MaterialTheme.typography.displaySmall,fontWeight=FontWeight.Bold)
                Text("Your classes, organized.",style=MaterialTheme.typography.headlineSmall)
                Sub("Plan your week on this device. No account, connection or file required.")
                Spacer(Modifier.height(16.dp))
                Action("Create a routine") { a.edit("semester") }
                NavRow("Import from Markdown","Use a shared timetable",Cue.IMPORT){a.file("import")}
                HorizontalDivider()
                NavRow("Restore backup","Bring back your private data",Cue.IMPORT){a.file("restore")}
            } else key(a.step) {
                val step=a.step
                val title=when(step) { 2->"Add courses";3->"Add teachers";4->"Schedule classes";else->"Stay on schedule" }
                Text(if(step<=4) "${p.term.name}  ·  $step of 4" else p.term.name,color=MaterialTheme.colorScheme.primary)
                Text(title,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
                if(step<5) {
                    Sub(when(step) {
                        2 -> "A course is a subject. A class is when it meets. You can add a course while scheduling."
                        3 -> "Teachers are optional. Add a name now or fill in details later."
                        else -> "Choose all the weekdays a class meets. You can add more classes in Routine."
                    })
                    val kind=when(step){2->"course";3->"teacher";else->"class"}
                    OutlinedButton({a.edit(kind)},full){Text("+ Add $kind")}
                    Action(when { step==4 -> "Finish setup";step==3 && p.teachers.isEmpty() -> "Continue without a teacher";else -> "Continue" }) {a.save(p,step+1)}
                    LinkAction("Back"){if(step==2) a.edit("semester") else a.save(p,step-1)}
                    if(step<4) NavRow("Finish setup later","Go to alert choices now. Add classes later in Routine."){a.save(p,5)}
                    when(step) {
                        2->p.courses.forEach { Item(it.name,it.code){a.edit("course",it.id)} }
                        3->p.teachers.forEach { Item(it.name,it.initial){a.edit("teacher",it.id)} }
                        else->SlotList(a,p)
                    }
                } else {
                    var notify by rememberSaveable { mutableStateOf(true) }
                    var wake by rememberSaveable { mutableStateOf(false) }
                    val next=a.currentSchedule?.let { ScheduleTimeline.at(it,Instant.now()).next }
                    Text(when(p.slots.size) { 0 -> "No classes yet · Add one later in Routine";1 -> "1 class saved";else -> "${p.slots.size} classes saved" },style=MaterialTheme.typography.titleMedium)
                    if(next!=null) Sub("Next: ${next.lesson.courseName} · ${next.start.format(displayFormat())}")
                    LinkAction("Back to classes"){a.save(p,4)}
                    HorizontalDivider()
                    Row(full,verticalAlignment=Alignment.CenterVertically) { Text("Class reminders",Modifier.weight(1f));Switch(notify,{notify=it},Modifier.semantics { contentDescription="Class reminders" }) }
                    Sub("10 minutes before each class")
                    Row(full,verticalAlignment=Alignment.CenterVertically) { Text("First class alarm",Modifier.weight(1f));Switch(wake,{wake=it},Modifier.semantics { contentDescription="First class alarm" }) }
                    Sub("40 minutes before your first class. Check full-screen access in Settings before relying on it.")
                    if(notify || wake) Action("Enable selected") { a.finishSetup(notify,wake) }
                    OutlinedButton({a.finishSetup(false,false)},full.heightIn(min=48.dp),enabled=!a.busy){Text("Not now")}
                }
            }
        }
    }
}

@Composable internal fun PlannerEditor(a:MainActivity) {
    val close:()->Unit={a.route=""}
    val p=a.plan
    key(a.route,a.editId,a.date) {
        if(a.route=="help") GettingStarted(close)
        else if(a.route=="semester") SemesterForm(a,p,close)
        else if(p!=null) when(a.route) {
            "note"->NoteForm(a,p,close)
            "teacher","course"->DirectoryForm(a,p,a.route,a.editId,close)
            "class","once","makeup"->ClassForm(a,p,close)
            "classes"->Form("Manage classes",close) {
                Action("+ Weekly class") {a.edit("class")}
                OutlinedButton({a.edit("makeup")},full){Text("+ Makeup or extra class")}
                SlotList(a,p)
                p.skips.forEach { skip ->
                    val row=p.slots.first { it.id==skip.slot }
                    val course=p.courses.first { it.id==row.course }
                    val end=skip.date.asDate().atTime(LocalTime.parse(row.until)).atZone(ZoneId.of(p.term.zone))
                    if(end.toInstant()>Instant.now()) {
                        Text("Canceled · ${course.label} · ${skip.date} ${displayTime(row.from)}")
                        OutlinedButton({ a.save(p.copy(skips=p.skips-skip)) }){Text("Restore class")}
                    }
                }
            }
            "vacations"->Form("Vacations",close) {
                Sub("No classes, class reminders or wake-ups through the last day. Personal note reminders still run.")
                Action("Add vacation"){a.edit("break")}
                p.breaks.sortedBy { it.start }.forEach { Item(it.name.ifBlank { "Vacation" },"${it.start} – ${it.end}"){a.edit("break",it.id)} }
            }
            "break"->BreakForm(a,p,close)
            "archive"->Form("Archived entries",close) {
                Sub("Tap an entry to edit or restore it. Linked classes are kept.")
                p.courses.filter { it.archived }.forEach { Item(it.name,"Course"){a.edit("course",it.id)} }
                p.teachers.filter { it.archived }.forEach { Item(it.name,"Teacher"){a.edit("teacher",it.id)} }
            }
        }
    }
}
@Composable internal fun SlotList(a:MainActivity,p:Plan) {
    p.slots.sortedWith(compareBy({it.date},{it.day},{it.from})).forEach { row ->
        val course=p.courses.first { it.id==row.course }
        Item("${row.date.ifEmpty { row.day.dayName() }} · ${displayTime(row.from)}–${displayTime(row.until)}","${course.label} · ${row.room.ifBlank { "Room not assigned" }}"){a.edit("class",row.id)}
    }
}
@Composable internal fun SemesterForm(a:MainActivity,p:Plan?,close:()->Unit) {
    val t=p?.term
    var name by field(t?.name.orEmpty());var zone by field(t?.zone ?: ZoneId.systemDefault().id)
    var start by field(t?.start ?: LocalDate.now().toString());var end by field(t?.end.orEmpty())
    var weeks by field()
    var threshold by field(a.study.minimum.toString())
    val minimum=threshold.toIntOrNull()?.takeIf { it in 1..100 && threshold.all(Char::isDigit) }
    val through=if(weeks.isBlank()) end else semesterEnd(start,weeks)
    var holidays by rememberSaveable { mutableStateOf(t?.holidays.orEmpty()) }
    Form(if(t==null) "Create routine · 1 of 4" else "Semester details",close) {
        Input("Semester name",name){name=it}
        PickDate("Starts",start){start=it}
        Sub("Choose a duration or end date to see remaining classes. Leave both blank for an open semester.")
        Input("Duration in weeks (optional)",weeks){weeks=it.trim()}
        if(through==null) Sub("Enter a positive whole number of weeks within the calendar range.")
        PickDate("Ends (optional)",through.orEmpty()){end=it;weeks=""}
        if(end.isNotEmpty() || weeks.isNotEmpty()) LinkAction("Clear end date"){end="";weeks=""}
        var expanded by rememberSaveable { mutableStateOf(false) }
        NavRow("Timezone",zone,if(expanded) Cue.COLLAPSE else Cue.EXPAND){expanded=!expanded}
        if(expanded) Input("Semester timezone",zone){zone=it}
        if(runCatching { ZoneId.of(zone) }.isFailure) {
            ZoneId.getAvailableZoneIds().filter { it.contains(zone,true) }.sorted().take(4).forEach { z->TextButton({zone=z}) {Text(z)} }
        }
        Text("Weekly days off",style=MaterialTheme.typography.titleMedium)
        Week(holidays,true){holidays=it}
        Sub("Weekly classes are hidden on days off. Explicit makeup classes still run.")
        OutlinedTextField(threshold,{threshold=it.trim()},full,label={Text("Minimum attendance (%)")},singleLine=true,
            keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Number),
            isError=minimum==null,shape=shape)
        Sub(if(minimum==null) "Enter a whole number from 1 to 100." else "Applies separately to each teacher. Changing this won’t change your marks.")
        if(name.isBlank()) Sub("Enter a semester name to continue.")
        Action(if(t==null) "Continue" else "Save semester",name.isNotBlank() && through!=null && minimum!=null) {
            val term=Term(t?.id ?: uid(),name.trim(),zone.trim(),start,requireNotNull(through),holidays)
            if(p==null) a.save(Plan(term),2,minimum=minimum) else a.save(p.copy(term=term),minimum=minimum)
        }
    }
}
@Composable internal fun BreakForm(a:MainActivity,p:Plan,close:()->Unit) {
    val b=p.breaks.find { it.id==a.editId }
    var name by field(b?.name.orEmpty());var start by field(b?.start ?: LocalDate.now(ZoneId.of(p.term.zone)).toString());var end by field(b?.end ?: start)
    Form("Vacation",close) {
        Input("Name (optional)",name){name=it}
        PickDate("Starts",start){start=it;if(end<it) end=it};PickDate("Through",end){end=it}
        Action("Save vacation") { val v=BreakPeriod(b?.id ?: uid(),start,end,name.trim());a.save(p.copy(breaks=p.breaks.put(v){it.id})) }
        if(b!=null) Remove("Remove vacation") {a.save(p.copy(breaks=p.breaks-b))}
    }
}
@Composable internal fun Remove(label:String,action:()->Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    HorizontalDivider()
    TextButton({confirm=true},Modifier.heightIn(min=48.dp)) { Text(label,color=MaterialTheme.colorScheme.error,textDecoration=androidx.compose.ui.text.style.TextDecoration.Underline) }
    if(confirm) AlertDialog(onDismissRequest={confirm=false},title={Text("$label?")},text={Text("This change cannot be undone.")},
        confirmButton={TextButton({confirm=false;action()}){Text("Remove")}},dismissButton={TextButton({confirm=false}){Text("Keep")}})
}
@Composable internal fun DirectoryForm(a:MainActivity,p:Plan,kind:String,id:String,close:()->Unit,added:((String)->Unit)?=null) {
    val teacher=kind=="teacher";val t=p.teachers.find { it.id==id };val c=p.courses.find { it.id==id }
    var name by field(t?.name ?: c?.name.orEmpty());var code by field(t?.initial ?: c?.code.orEmpty())
    var phone by field(t?.phone.orEmpty());var email by field(t?.email.orEmpty());var office by field(t?.office.orEmpty())
    var dep by field(t?.department.orEmpty());var role by field(t?.designation.orEmpty())
    var type by field(c?.type.orEmpty());var credits by field(c?.credits.orEmpty())
    var more by rememberSaveable { mutableStateOf(id.isNotEmpty()) }
    val links=p.slots.filter { it.course==id || id in it.teachers }
    val archived=t?.archived ?: c?.archived ?: false
    fun save(hide:Boolean) {
        val key=id.ifEmpty { uid() }
        val value=if(teacher) p.copy(teachers=p.teachers.put(Teacher(key,name.trim(),code.trim(),phone,email,office,dep,role,hide)){it.id})
            else p.copy(courses=p.courses.put(Course(key,name.trim(),code.trim(),type,credits.trim(),hide)){it.id})
        a.save(value) { added?.invoke(key);close() }
    }
    Form("${if(id.isEmpty()) "Add" else "Edit"} $kind",close) {
        Input(if(teacher) "Full name" else "Course title",name){name=it}
        Input(if(teacher) "Initials (optional)" else "Course code (optional)",code){code=it}
        NavRow(if(more) "Hide details" else "More details",cue=if(more) Cue.COLLAPSE else Cue.EXPAND){more=!more}
        if(more) if(teacher) {
            Input("Phone",phone){phone=it};Input("Email",email){email=it};Input("Office",office){office=it}
            Input("Department",dep){dep=it};Input("Designation",role){role=it}
        } else { Input("Type",type){type=it};Input("Credits",credits){credits=it} }
        if(name.isBlank()) Sub(if(teacher) "Enter a teacher’s name to save." else "Enter a course title to save.")
        Action("Save $kind",name.isNotBlank()){ save(archived) }
        if(id.isNotEmpty()) {
            Sub("${links.size} linked classes. Archiving hides this entry from new selections without removing classes.")
            links.forEach { Sub("${it.date.ifEmpty { it.day.dayName() }} · ${displayTime(it.from)} · ${it.room}") }
            OutlinedButton({save(!archived)}) {Text(if(archived) "Restore" else "Archive $kind")}
            if(a.study.notes.any { it.course==id } || a.study.rows.any { it.course==id || id in it.teacherIds } || id in a.study.carry?.teacherIds.orEmpty()) Sub("Archive to keep notes and attendance history.")
            else if(links.isEmpty()) Remove("Delete $kind") { a.save(p.copy(courses=p.courses.filterNot { it.id==id },teachers=p.teachers.filterNot { it.id==id })) }
        }
    }
}
