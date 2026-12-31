package app.routined

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import java.time.Instant

internal val LocalProgress=compositionLocalOf<Progress?> { null }

@Composable internal fun RegisterWarning(list:List<Register>,named:Boolean=true) {
    val alerts=list.filter { it.advice.risk!=Risk.OK }
    val first=alerts.firstOrNull() ?: return
    val prefix=if(named) first.name+": " else ""
    val more=if(alerts.size>1) " · +${alerts.size-1} more" else ""
    val color=if(first.advice.risk==Risk.REVIEW) {
        if(MaterialTheme.colorScheme.surface.luminance()>0.5f) androidx.compose.ui.graphics.Color(0xFF785100) else androidx.compose.ui.graphics.Color(0xFFFFD17A)
    } else MaterialTheme.colorScheme.error
    Text("⚠ $prefix${first.advice.warning}$more",color=color,style=MaterialTheme.typography.labelLarge)
}

@Composable internal fun ClassRisk(slot:String,date:String) {
    val progress=LocalProgress.current ?: return
    val plan=LocalPlanner.current.plan ?: return
    val id=plan.slots.find { it.id==slot }?.course ?: return
    val alerts=progress.registers[id].orEmpty().filter { it.next==(slot to date) && it.advice.risk!=Risk.OK && it.advice.risk!=Risk.REVIEW }
    if(alerts.isEmpty()) return
    var show by rememberSaveable(slot,date) { mutableStateOf(false) }
    Surface(onClick={show=true},shape=MaterialTheme.shapes.medium,color=MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) { RegisterWarning(alerts) }
    }
    if(show) Form("Attendance · $date",{show=false}) { TeacherPanel(id,progress) }
}

@Composable internal fun TeacherPanel(course:String,progress:Progress) {
    val a=LocalPlanner.current
    val rows=progress.registers[course].orEmpty()
    val unknown=progress.past.count { it.course==course && !it.canceled && it.teacherIds.isEmpty() }
    val missing=progress.next.containsKey(course to "")
    var filter by rememberSaveable(course) { mutableStateOf<String?>(null) }
    var expanded by rememberSaveable(course) { mutableStateOf(false) }
    if(rows.isEmpty() && unknown==0 && !missing) return
    Text("By teacher · ${a.study.minimum}% minimum",style=MaterialTheme.typography.titleMedium)
    if(unknown>0) NavRow("Review teacher · $unknown","These classes count only toward the course. Use Change or More to assign a teacher."){filter=""}
    if(missing) Sub("Teacher not set for one or more upcoming classes.")
    val single=rows.size==1 && unknown==0 && !missing && rows.first().totals==progress.stats(course)
    val visible=if(expanded) rows else rows.take(maxOf(3,rows.count { it.advice.risk!=Risk.OK }))
    for(r in visible) {
        val t=r.totals
        val detail=buildList {
            if(!single) {
                add("${t.attended}/${t.held} attended · ${percentText(t.attended,t.held)}"+if(t.unmarked>0) " provisional" else "")
                add("${t.absent} absent · ${t.unmarked} unmarked"+(t.remaining?.let { " · $it remaining" } ?: ""))
            } else add("Same as course total")
            r.next?.let { add("Next session · ${it.second}") }
        }.joinToString("\n")
        Surface(shape=MaterialTheme.shapes.medium,color=MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                NavRow(r.name,detail){filter=r.id}
                RegisterWarning(listOf(r),false)
                if(r.advice.target.isNotEmpty()) Sub(r.advice.target)
            }
        }
    }
    if(visible.size<rows.size) LinkAction("Show all teachers"){expanded=true}
    filter?.let { History(progress,course,it){filter=null} }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun CorrectTeacher(row:Past,close:()->Unit) {
    val a=LocalPlanner.current
    val people=a.plan?.teachers ?: return
    var chosen by rememberSaveable(row.slot,row.date) { mutableStateOf(row.teacherIds) }
    val label=chosen.joinToString(" + ") { id -> people.first { it.id==id }.name }.ifEmpty { "Teacher not assigned" }
    Form("Who taught this class?",close) {
        Text("${row.date} · ${displayTime(row.from)} · ${row.status}")
        Sub("Counts once for the course and once per selected teacher. Only this session changes; your mark stays the same.")
        if(people.isEmpty()) Sub("Add a teacher in Courses → Teachers, then return here.")
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            people.forEach { person ->
                FilterChip(person.id in chosen,{chosen=if(person.id in chosen) chosen-person.id else chosen+person.id},label={
                    Text(person.name+(if(person.initial.isBlank()) "" else " (${person.initial})")+if(person.archived) " · Archived" else "")
                })
            }
        }
        Sub("${row.staff} → $label")
        Action("Save teachers",chosen!=row.teacherIds || row.attribution==2) {
            val changed=row.copy(teacherIds=chosen,staff=label,attribution=1)
            a.changeStudy(a.study.mark(changed,Instant.now())) { a.undoTeacher=row to changed;close() }
        }
    }
}

@Composable internal fun UndoTeacher() {
    val a=LocalPlanner.current
    val (old,changed)=a.undoTeacher ?: return
    if(changed !in a.study.rows) return
    Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
        Text("Teachers updated · ${old.date}",Modifier.weight(1f))
        LinkAction("Undo",!a.busy){ a.changeStudy(a.study.mark(old,Instant.now())) { a.undoTeacher=null } }
        TextButton({a.undoTeacher=null}){Text("Done")}
    }
}
