package app.routined

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.dp
import java.time.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun ClassForm(a:MainActivity,p:Plan,close:()->Unit) {
    val old=p.slots.find { it.id==a.editId }
    val once=a.route=="once" && old!=null && old.date.isEmpty()
    var dated by rememberSaveable { mutableStateOf(once || a.route=="makeup" || !old?.date.isNullOrEmpty()) }
    var day by field(old?.date?.takeIf { it.isNotBlank() } ?: a.date.ifEmpty { maxOf(p.term.start,LocalDate.now(ZoneId.of(p.term.zone)).toString()) })
    var selected by rememberSaveable { mutableStateOf(listOf(old?.day ?: a.weekday)) }
    var course by field(old?.course ?: p.courses.firstOrNull { !it.archived }?.id.orEmpty())
    var teachers by rememberSaveable { mutableStateOf(old?.teachers.orEmpty()) }
    var from by field(old?.from ?: "08:50");var until by field(old?.until ?: "09:40")
    var room by field(old?.room.orEmpty());var type by field(old?.type.orEmpty())
    var inline by field();var confirm by field()
    val affected=old?.let { p.datesFor(it.id) }.orEmpty()
    fun candidate():Plan {
        val joins=if(old?.teachers==teachers) old.joins else ""
        val rows=(if(dated) listOf(day.asDate().dayOfWeek.value) else selected).map { d ->
            Slot(if(once || old==null) uid() else old.id,course,d,from,until,teachers,room.trim(),if(dated) day else "",
                if(once) requireNotNull(old).id else old?.origin.orEmpty(),if(once) a.date else old?.original.orEmpty(),joins,type.trim())
        }
        return p.copy(slots=p.slots.filterNot { !once && it.id==old?.id }+rows)
    }
    fun save()=a.save(candidate())
    val transfer=old!=null && !dated && old.teachers!=teachers
    var preview by remember { mutableStateOf("") }
    LaunchedEffect(confirm) {
        preview=""
        if(confirm.isNotEmpty() && transfer && old!=null) {
            val plan=candidate();val study=a.study
            fun names(ids:List<String>)=ids.joinToString(" + ") { id -> p.teachers.first { it.id==id }.name }.ifEmpty { "Unassigned" }
            try {
                val (first,count)=withContext(Dispatchers.Default) { plan.transferWindow(old.id,Instant.now(),study) }
                preview="${names(old.teachers)} → ${names(teachers)}\n"+
                    (if(first==null) "No upcoming sessions" else "From $first"+(count?.let { " · $it remaining" } ?: ""))+
                    "\nClasses already started keep their teachers. Dated exceptions stay separate.\n\n"
            } catch(e:IllegalArgumentException) { confirm="";a.tell(e.message ?: "Check the class details.") }
        }
    }
    Form(when { once->"Only this date";old!=null && !dated->"Edit weekly series";old!=null->"Edit dated class";else->"Add class" },close) {
        if(old==null) Options(listOf("Weekly","One date"),if(dated) "One date" else "Weekly"){dated=it=="One date"}
        val scope=scopeText(if(dated) day.asDate() else null,selected,old!=null,once)
        Sub(if(dated) "${displayTime(from)}–${displayTime(until)} · $scope" else "$scope · ${displayTime(from)}–${displayTime(until)}")
        if(once) Sub("Replaces only ${a.date}. Select another date to reschedule.")
        if(dated) PickDate("Date",day){day=it} else {
            Text(if(old==null) "Repeat on" else "Weekday")
            Week(selected,old==null){selected=it}
            if(selected.any { it in p.term.holidays }) Sub("Classes on weekly days off are saved but hidden. Use One date for a makeup.")
        }
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Clock("Start",from){from=it};Clock("End",until){until=it}
        }
        Text("Course",style=MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            p.courses.filter { !it.archived || it.id==old?.course }.forEach { c ->
                FilterChip(course==c.id,{course=c.id},label={Text(c.label)})
            }
            LinkAction("+ New course"){inline="course"}
        }
        Text("Teachers · optional",style=MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            p.teachers.filter { !it.archived || it.id in old?.teachers.orEmpty() }.forEach { t ->
                FilterChip(t.id in teachers,{teachers=if(t.id in teachers) teachers-t.id else teachers+t.id},label={Text(t.label)})
            }
            LinkAction("+ New teacher"){inline="teacher"}
        }
        Input("Room or location (optional)",room){room=it}
        Input("Session type (optional)",type){type=it}
        val problem=when {
            !dated && selected.isEmpty() -> "Choose a weekday above."
            course.isBlank() -> "Select a course or use + New course."
            until<=from -> "Choose an end time after the start on the same day."
            else -> null
        }
        if(problem!=null) Sub(problem)
        Action("Save class",problem==null) {
            if(!dated && old!=null) confirm="Update the ${old.day.dayName()} series? Completed sessions keep their original attendance history."+
                if(affected.isEmpty()) "" else "\nExisting exceptions stay linked: ${affected.joinToString()}" else save()
        }
        if(old!=null && !once) {
            if(affected.isEmpty()) Remove(if(old.origin.isNotEmpty()) "Remove change and restore original" else if(dated) "Delete dated class" else "Delete weekly series") {
                a.save(p.copy(slots=p.slots-old))
            } else Sub("Linked changes on ${affected.joinToString()}. Resolve them in Manage classes before deleting this class.")
        }
        if(confirm.isNotEmpty()) AlertDialog(onDismissRequest={confirm=""},title={Text("Edit weekly series?")},text={Text(preview+confirm)},confirmButton={TextButton({confirm="";save()},enabled=!transfer || preview.isNotEmpty()){Text("Update series")}},dismissButton={TextButton({confirm=""}){Text("Cancel")}})
        if(inline.isNotEmpty()) DirectoryForm(a,p,inline,"",{inline=""}) { if(inline=="teacher") teachers=teachers+it else course=it }
    }
}
