package app.routined

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

@Composable
fun ScheduleContent(schedule: Schedule) {
    var showToday by remember { mutableStateOf(true) }
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Instant.now()
            delay(10_000)
        }
    }
    val timeline = remember(schedule, now) { ScheduleTimeline.at(schedule, now) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showToday) Button(onClick = { }) { Text("Today") }
        else OutlinedButton(onClick = { showToday = true }) { Text("Today") }
        if (!showToday) Button(onClick = { }) { Text("Routine") }
        else OutlinedButton(onClick = { showToday = false }) { Text("Routine") }
    }
    Spacer(Modifier.height(12.dp))
    if (showToday) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("Today · ${schedule.timezone.id}", style = MaterialTheme.typography.titleMedium) }
            if (timeline.current != null) {
                item { OccurrenceCard("In progress", timeline.current) }
            }
            if (timeline.next != null) {
                item { OccurrenceCard("Next class", timeline.next) }
            } else {
                item { Text("No upcoming classes in this term.") }
            }
            item { Spacer(Modifier.height(4.dp)); Text("Today's schedule", style = MaterialTheme.typography.titleMedium) }
            if (timeline.today.isEmpty()) item { Text("No classes scheduled today.") }
            items(timeline.today) { occurrence -> LessonCard(occurrence.lesson) }
        }
    } else {
        Text("Weekly routine · ${schedule.timezone.id}", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        if (schedule.classes.isEmpty()) Text("No classes in this routine.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(schedule.classes) { lesson -> LessonCard(lesson) }
        }
    }
}

@Composable
private fun OccurrenceCard(label: String, occurrence: ClassOccurrence) {
    val date = occurrence.start.format(DateTimeFormatter.ofPattern("EEE, dd MMM"))
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text("${occurrence.lesson.course} · ${occurrence.lesson.courseName}", style = MaterialTheme.typography.titleMedium)
            Text("$date · ${occurrence.start.toLocalTime()}–${occurrence.end.toLocalTime()}")
            Text(occurrence.lesson.lecturers)
            Text(occurrence.lesson.location)
        }
    }
}

@Composable
private fun LessonCard(lesson: Lesson) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text("${lesson.day.name.lowercase().replaceFirstChar { it.uppercase() }} · ${lesson.start}–${lesson.end}", style = MaterialTheme.typography.labelLarge)
            Text("${lesson.course} · ${lesson.courseName}", style = MaterialTheme.typography.titleMedium)
            Text(lesson.lecturers)
            Text(lesson.location)
        }
    }
}
