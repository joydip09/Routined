package app.routined

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.*
import java.time.format.DateTimeFormatter

@Composable internal fun report(now:Instant):Progress? {
    val a=LocalPlanner.current
    val plan=a.plan ?: return null
    val study=a.study
    var result by remember(plan,study.minimum) { mutableStateOf<Progress?>(null) }
    LaunchedEffect(plan,study,now.epochSecond/60) {
        try { result=withContext(Dispatchers.Default) { plan.progress(study,now) } }
        catch(e:IllegalArgumentException) { a.tell(e.message.orEmpty()) }
    }
    return result
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun AttendanceCard(entry:Past,showDate:Boolean=false) {
    val a=LocalPlanner.current
    val row=a.study.rows.find { it.key()==entry.key() } ?: entry
    val course=a.plan?.courses?.find { it.id==row.course } ?: return
    var dialog by rememberSaveable(row.slot,row.date) { mutableStateOf(false) }
    var teacher by rememberSaveable(row.slot,row.date) { mutableStateOf(false) }
    if(teacher) CorrectTeacher(row){teacher=false}
    var confirm by rememberSaveable(row.slot,row.date) { mutableStateOf(false) }
    fun apply(change:Past) {
        if(change.end()>Instant.now()) { a.tell("This class has not ended.");return }
        a.changeStudy(a.study.mark(change,Instant.now())) { dialog=false;confirm=false }
    }
    val colors=MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().animateContentSize(),shape=RoundedCornerShape(22.dp),color=colors.surfaceContainer) {
        Column(Modifier.padding(horizontal=16.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            val day=if(showDate) row.date.asDate().format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))+" · " else ""
            Text("$day${displayTime(row.from)}–${displayTime(row.until)}",style=MaterialTheme.typography.labelLarge,color=colors.primary)
            Text(course.name,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
            Sub(listOf(course.code,row.staff,row.room.substringAfterLast(',').trim()).filter { it.isNotBlank() }.joinToString(" · "))
            if(row.unmarked()) FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                FilledTonalButton({apply(row.copy(status="Attended"))},enabled=!a.busy){Text("Attended")}
                OutlinedButton({apply(row.copy(status="Absent"))},enabled=!a.busy){Text("Absent")}
                LinkAction("More"){dialog=true}
            } else FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Text(if(row.canceled) "Canceled" else row.status,Modifier.padding(vertical=14.dp),style=MaterialTheme.typography.titleSmall)
                if(!row.canceled) LinkAction("Change"){dialog=true}
                LinkAction(if(row.canceled) "Restore" else "Clear",!a.busy){apply(if(row.canceled) row.copy(canceled=false) else row.copy(status="Unmarked"))}
            }
        }
    }
    if(dialog) AlertDialog(onDismissRequest={dialog=false;confirm=false},title={Text(if(confirm) "Class wasn’t held?" else course.label)},text={
        Column {
            Sub("${row.date} · ${displayTime(row.from)}–${displayTime(row.until)} · ${row.zone}")
            if(confirm) Text("Exclude this session from attendance and progress. Restoring it brings back your previous mark.")
            else if(row.canceled) Text("This session does not count toward attendance.") else {
                Options(listOf("Attended","Absent","Unmarked"),row.status){ apply(row.copy(status=it)) }
                NavRow("Who taught this class?",row.staff){dialog=false;teacher=true}
                LinkAction("Class was canceled"){confirm=true}
                Sub("Absent means you missed a class that took place.")
            }
        }
    },confirmButton={TextButton({if(confirm || row.canceled) apply(row.copy(canceled=!row.canceled)) else dialog=false}) { Text(if(confirm) "Exclude class" else if(row.canceled) "Restore" else "Done") }},dismissButton={if(confirm || row.canceled) TextButton({dialog=false;confirm=false}){Text("Back")}})
}

@Composable internal fun History(progress:Progress,course:String?,teacher:String?=null,close:()->Unit) {
    var filter by field(if(course==null) "Unmarked" else "All")
    val entries=progress.past.asReversed().filter { (course==null || course==it.course) && (filter=="All" || it.unmarked()) &&
        (teacher==null || teacher in it.teacherIds || teacher.isEmpty() && it.teacherIds.isEmpty()) }
    Dialog(close,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(horizontal=18.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("Attendance history",Modifier.weight(1f),style=MaterialTheme.typography.headlineSmall)
                    TextButton(close){Text("Close")}
                }
                if(teacher!=null) Sub(LocalPlanner.current.plan?.teachers?.find { it.id==teacher }?.name ?: "Review teacher")
                UndoTeacher()
                Options(listOf("All","Unmarked"),filter){filter=it}
                if(entries.isEmpty()) Text(if(filter=="All") "No completed classes yet." else "All caught up. No unmarked classes.")
                key(filter) { LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(vertical=12.dp)) {
                    items(entries,key={it.slot+":"+it.date}) { AttendanceCard(it,true) }
                } }
            }
        }
    }
}

@Composable internal fun CourseProgress(c:Course,progress:Progress,now:Instant) {
    val a=LocalPlanner.current
    val t=progress.stats(c.id)
    var history by rememberSaveable { mutableStateOf(false) }
    val ratio by animateFloatAsState(if(t.held==0) 0f else t.attended.toFloat()/t.held,label="Attendance")
    Surface(shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Attendance",Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
                Text(percentText(t.attended,t.held),style=MaterialTheme.typography.headlineSmall,color=MaterialTheme.colorScheme.primary)
            }
            LinearProgressIndicator(progress={ratio},modifier=Modifier.fillMaxWidth())
            Text("${t.attended} / ${t.held} attended · ${t.absent} absent")
            if(t.unmarked>0) Sub("Provisional · ${t.unmarked} unmarked. Unmarked classes aren’t absences.")
            if(t.remaining!=null) {
                HorizontalDivider()
                Text("Semester progress",style=MaterialTheme.typography.titleSmall)
                val total=t.held+t.remaining
                LinearProgressIndicator(progress={t.held.toFloat()/total.coerceAtLeast(1)},modifier=Modifier.fillMaxWidth())
                Sub("${t.held} of $total completed · ${t.remaining} remaining")
            } else NavRow("Set semester end for progress"){a.edit("semester")}
            OutlinedButton({history=true},Modifier.fillMaxWidth()){Text("Attendance history")}
        }
    }
    if(history) History(progress,c.id){history=false}
    TeacherPanel(c.id,progress)
    val notes=a.study.notes.filter { it.course==c.id }.sortedWith(compareBy({it.done},{it.due.isEmpty()},{it.due}))
    Row(verticalAlignment=Alignment.CenterVertically) {
        Text("Notes & reminders",Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
        FilledTonalButton({a.edit("note",c.id)}) {Text("+ Add note")}
    }
    val zone=ZoneId.of(a.plan!!.term.zone)
    notes.forEach { n ->
        val at=n.trigger(zone)
        val label=when {
            n.done -> "Completed"
            at==null -> "Private note"
            else -> (if(at<=now) "Overdue · " else "Reminder · ")+at.atZone(zone).format(displayFormat())
        }
        Item(n.text.take(120),label) { a.edit("note",c.id,n.id) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun NoteForm(a:MainActivity,p:Plan,close:()->Unit) {
    val course=p.courses.find { it.id==a.editId }
    val old=a.study.notes.find { it.id==a.date && it.course==a.editId }
    if(course==null || (a.date.isNotEmpty() && old==null)) { LaunchedEffect(Unit){close()};return }
    val zone=ZoneId.of(p.term.zone)
    val default=remember { LocalDateTime.now(zone).plusHours(1).withSecond(0).withNano(0) }
    val dateTime=old?.due?.takeIf { it.isNotBlank() }?.let { LocalDateTime.parse(it) } ?: default
    var text by field(old?.text.orEmpty())
    var date by field(dateTime.toLocalDate().toString());var time by field(dateTime.toLocalTime().toString())
    var alert by rememberSaveable { mutableStateOf(!old?.due.isNullOrEmpty()) }
    var done by rememberSaveable { mutableStateOf(old?.done==true) }
    val due=if(alert) "${date}T$time" else ""
    val scheduled=LocalDateTime.parse("${date}T$time")
    val invalid=alert && !done && (zone.rules.getValidOffsets(scheduled).isEmpty() || (due!=old?.due && scheduled.atZone(zone).toInstant()<=Instant.now()))
    val others=a.study.notes.filterNot { it.id==old?.id }
    Form(if(old==null) "Add note" else "Course note",close) {
        Text(course.name,style=MaterialTheme.typography.titleLarge)
        OutlinedTextField(text,{text=it.take(5000)},Modifier.fillMaxWidth(),minLines=4,maxLines=10,label={Text("Private note")})
        Row(verticalAlignment=Alignment.CenterVertically) { Text("Remind me",Modifier.weight(1f));Switch(alert,{alert=it}) }
        AnimatedVisibility(alert) {
            Column {
                FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) { PickDate("Date",date){date=it};Clock("Time",time){time=it} }
                Sub("$zone · Personal reminders also run during vacations.")
                if(!a.noteAccess()) {
                    Sub("Notifications are off. Your note will still be saved.")
                    LinkAction("Allow notifications"){a.allow()}
                } else if(!canUseExactAlarms(a)) Sub("Android may delay delivery without precise alarms.")
                if(invalid) Text("Choose a valid future time.",color=MaterialTheme.colorScheme.error)
            }
        }
        if(old!=null) Row(verticalAlignment=Alignment.CenterVertically) { Checkbox(done,{done=it});Text("Completed") }
        Action("Save note",text.isNotBlank() && !invalid) {
            val n=Memo(old?.id ?: uid(),course.id,text.trim(),due,done)
            a.changeStudy(a.study.copy(notes=others+n),after=close)
        }
        if(old!=null) Remove("Delete note"){a.changeStudy(a.study.copy(notes=others),after=close)}
        Sub("Only in private backups. Never shared with Markdown.")
    }
}
