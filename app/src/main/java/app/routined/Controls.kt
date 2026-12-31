package app.routined

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

// A single focus target for a whole row. The cue says where the action leads.
internal enum class Cue { OPEN, EXTERNAL, EXPAND, COLLAPSE, IMPORT, EXPORT }
@Composable internal fun NavRow(title:String,detail:String="",cue:Cue=Cue.OPEN,click:()->Unit) {
    val colors=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
        .clickable(role=Role.Button,onClick=click).semantics {
            when(cue) {
                Cue.EXPAND -> stateDescription="Collapsed"
                Cue.COLLAPSE -> stateDescription="Expanded"
                else -> Unit
            }
        }.heightIn(min=48.dp).padding(horizontal=6.dp,vertical=8.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title,style=MaterialTheme.typography.titleSmall,color=colors.onSurface)
            if(detail.isNotEmpty()) Sub(detail)
        }
        val icon=when(cue) {
            Cue.EXTERNAL -> R.drawable.ic_external
            Cue.IMPORT, Cue.EXPORT -> R.drawable.ic_transfer
            else -> R.drawable.ic_right
        }
        val angle=when(cue) { Cue.EXPAND->90f; Cue.COLLAPSE->-90f; Cue.EXPORT->180f; else->0f }
        Icon(painterResource(icon),null,Modifier.size(22.dp).rotate(angle),tint=colors.primary)
    }
}

@Composable internal fun LinkAction(label:String,enabled:Boolean=true,click:()->Unit) {
    TextButton(click,Modifier.sizeIn(minHeight=48.dp,minWidth=48.dp),enabled=enabled) {
        Text(label,textDecoration=TextDecoration.Underline)
    }
}

@Composable internal fun InlineTip(tip:Tip) {
    val a=LocalPlanner.current
    Surface(shape=RoundedCornerShape(16.dp),color=MaterialTheme.colorScheme.secondaryContainer) {
        Row(Modifier.fillMaxWidth().padding(start=14.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(tip.message,Modifier.weight(1f).padding(vertical=10.dp),style=MaterialTheme.typography.bodyMedium)
            IconButton({a.retire(tip)}) { Icon(painterResource(R.drawable.ic_close),"Dismiss tip",Modifier.size(20.dp)) }
        }
    }
}

private val topics=listOf(
    "Add your first class" to "In Routine, choose a weekday and tap + Class. Select Weekly, check the days and times, then choose a course or tap + New course. Teachers and rooms are optional. Save class, then check the date in Routine.",
    "Add an extra class or move one" to "For an extra session, choose Date → + Class → One date. To move a lecture instead, open the original upcoming class and choose Edit or reschedule this date. Edit weekly series changes the repeating timetable.",
    "Find a missing class" to "Check the selected week and tap Today inside Routine to return. Check semester dates, days off and vacations in Settings. Weekly days off allow makeup classes; vacations pause all classes. Routine → Manage classes & makeups lists hidden entries.",
    "Cancel a class or record attendance" to "Before a session ends, tap it and choose Mark canceled. Undo is available until it ends. Afterwards, mark Attended or Absent in Routine. If the class never happened, choose More or Change → Class was canceled. Use Review or History to correct marks.",
    "Understand your percentage" to "Open Courses and select a course. Attendance is attended divided by held. Unmarked classes count as held, not absent, so the percentage is provisional. A dash means none held. Set a semester end in Settings to see remaining classes.",
    "Check teacher attendance" to "Courses → select a course → By teacher. A joint class counts once overall and once for each selected teacher. Makeups use their own teachers. In history use More or Change → Who taught this class? to correct one date. Set your minimum in Settings → Semester & weekly days off. Red warnings are estimates, not exam decisions.",
    "Save a note or deadline" to "Courses → choose a course → + Add note. Turn on Remind me for a dated alert in the semester timezone. Tap a saved note to edit or complete it. Personal reminders still run during vacations.",
    "Choose reminders or a wake-up" to "Settings → Class reminders sends a notification before each class. First class alarm rings once before the first class. Check notification access and precise alarms. Full-screen and overlay access control the alarm screen. Test alarm previews the sound, not future delivery.",
    "Navigate and customize" to "Tap the bottom tabs or swipe between them. In Settings → Appearance choose a clock format and colors. For a widget, long-press your home screen and choose Widgets → Routined.",
    "Back up or share" to "Settings → Data management → Save private backup includes contacts, attendance and notes. Keep this unencrypted file safe. Export Markdown to share a timetable without private records. Import and restore replace the current routine; back up first."
)

@Composable internal fun GettingStarted(close:()->Unit) {
    var expanded by rememberSaveable { mutableIntStateOf(-1) }
    Form("Getting started",close) {
        Sub("Start with one class. Everything else can wait.")
        topics.forEachIndexed { i,(title,answer) ->
            val open=expanded==i
            NavRow(title,cue=if(open) Cue.COLLAPSE else Cue.EXPAND){expanded=if(open) -1 else i}
            if(open) Text(answer,style=MaterialTheme.typography.bodyLarge)
            if(i!=topics.lastIndex) HorizontalDivider()
        }
    }
}
