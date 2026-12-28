package app.routined

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.Instant
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

data class ReminderSettings(val enabled: Boolean, val minutes: Int, val notificationsAllowed: Boolean, val exactAllowed: Boolean)

private enum class Destination(val label: String, val symbol: String) {
    TODAY("Today", "◷"), ROUTINE("Routine", "▦"), DIRECTORY("Courses", "◈"), SETTINGS("Settings", "⚙")
}

@Composable
fun RoutinedApp(
    schedule: Schedule?, status: String, sourceName: String?, lastSync: String?,
    appearance: AppearanceSettings, onAppearance: (AppearanceSettings) -> Unit,
    reminderSettings: ReminderSettings, onRemindersChanged: (Boolean, Int) -> Unit,
    onAllowNotifications: () -> Unit, onNotificationSettings: () -> Unit, onExactAlarmSettings: () -> Unit,
    onChoose: () -> Unit, onRefresh: () -> Unit
) {
    var destination by rememberSaveable { mutableStateOf(Destination.TODAY) }
    var selectedLesson by remember { mutableStateOf<Lesson?>(null) }
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) { while (true) { now = Instant.now(); delay(10_000) } }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { item ->
                    NavigationBarItem(selected = destination == item, onClick = { destination = item },
                        icon = { Text(item.symbol, style = MaterialTheme.typography.titleLarge) },
                        label = { Text(item.label, maxLines = 1) }, alwaysShowLabel = true)
                }
            }
        }
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ROUTINED", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(destination.label, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                Text(if (schedule == null) "NO ROUTINE" else "YOUR ROUTINE", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall)
            }
            when (destination) {
                Destination.TODAY -> TodayScreen(schedule, now, status, onChoose) { selectedLesson = it }
                Destination.ROUTINE -> RoutineScreen(schedule, now, onChoose) { selectedLesson = it }
                Destination.DIRECTORY -> DirectoryScreen(schedule, onChoose) { selectedLesson = it }
                Destination.SETTINGS -> SettingsScreen(schedule, status, sourceName, lastSync, appearance, onAppearance,
                    reminderSettings, onRemindersChanged, onAllowNotifications, onNotificationSettings, onExactAlarmSettings, onChoose, onRefresh)
            }
        }
    }
    selectedLesson?.let { lesson -> LessonDetails(lesson) { selectedLesson = null } }
}

@Composable
private fun TodayScreen(schedule: Schedule?, now: Instant, status: String, onChoose: () -> Unit, onLesson: (Lesson) -> Unit) {
    if (schedule == null) {
        EmptyScreen("Your day starts here", "Choose a Markdown routine to see your next class and daily schedule.", "Choose routine", onChoose)
        return
    }
    val timeline = remember(schedule, now) { ScheduleTimeline.at(schedule, now) }
    val date = now.atZone(schedule.timezone).format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text(date, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge) }
        if (status.startsWith("Sync failed")) item {
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(16.dp)) {
                Text("Source unavailable or invalid. Showing the last valid routine; open Settings for details.",
                    Modifier.fillMaxWidth().padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
        if (timeline.current != null) item { FeaturedClass("IN PROGRESS", timeline.current, onLesson) }
        if (timeline.next != null) item { FeaturedClass("UP NEXT", timeline.next, onLesson) }
        else item { MessageCard("All clear", "No upcoming classes in this term.") }
        item { SectionHeading("Today's schedule", "${timeline.today.size} ${if (timeline.today.size == 1) "class" else "classes"}") }
        if (timeline.today.isEmpty()) item { MessageCard("A little breathing room", "No classes scheduled today.") }
        items(timeline.today) { occurrence -> LessonCard(occurrence.lesson, onLesson) }
        item { Text("Times shown in ${schedule.timezone.id}. Holidays and one-off changes are not included.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun RoutineScreen(schedule: Schedule?, now: Instant, onChoose: () -> Unit, onLesson: (Lesson) -> Unit) {
    if (schedule == null) { EmptyScreen("Your week at a glance", "Choose a routine to browse your classes by day.", "Choose routine", onChoose); return }
    val localDay = now.atZone(schedule.timezone).dayOfWeek.value
    var selected by rememberSaveable(schedule.timezone.id) { mutableIntStateOf(localDay) }
    val day = DayOfWeek.of(selected)
    val classes = schedule.classes.filter { it.day == day }
    Column(Modifier.fillMaxSize()) {
        Text("Pick a day to see your classes.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayOfWeek.entries.forEach { value ->
                FilterChip(selected = value.value == selected, onClick = { selected = value.value },
                    label = { Text(value.name.take(3).lowercase().replaceFirstChar { it.uppercase() }) })
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeading(day.name.lowercase().replaceFirstChar { it.uppercase() }, "${classes.size} ${if (classes.size == 1) "class" else "classes"}") }
            if (classes.isEmpty()) item { MessageCard("Nothing scheduled", "There are no classes on this day.") }
            items(classes) { LessonCard(it, onLesson) }
            item { Text("Weekly pattern · ${schedule.timezone.id}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun DirectoryScreen(schedule: Schedule?, onChoose: () -> Unit, onLesson: (Lesson) -> Unit) {
    if (schedule == null) { EmptyScreen("Meet your courses", "Courses and lecturers appear here once you choose a routine.", "Choose routine", onChoose); return }
    var facultyTab by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var detail by remember { mutableStateOf<String?>(null) }
    val entries = if (facultyTab) schedule.faculty else schedule.courses
    val filtered = entries.entries.filter { it.key.contains(query, true) || it.value.contains(query, true) }.sortedBy { it.key }
    Column(Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !facultyTab, onClick = { facultyTab = false; detail = null; query = "" }, label = { Text("Courses") })
            FilterChip(selected = facultyTab, onClick = { facultyTab = true; detail = null; query = "" }, label = { Text("Faculty") })
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(if (facultyTab) "Search faculty" else "Search courses") })
        Spacer(Modifier.height(12.dp))
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { SectionHeading(if (facultyTab) "Faculty" else "Courses", "${filtered.size} shown") }
            if (filtered.isEmpty()) item { MessageCard("No matches", "Try another search or check your routine file.") }
            items(filtered, key = { it.key }) { entry ->
                Card(onClick = { detail = entry.key }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.key, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                            Text(entry.value, style = MaterialTheme.typography.titleMedium)
                        }
                        Text("›", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
    detail?.let { key ->
        val name = entries[key]
        if (name != null) {
            val related = schedule.classes.filter { if (facultyTab) key in it.lecturerIds else it.course == key }
            AlertDialog(onDismissRequest = { detail = null }, title = { Text(name) }, text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(key, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    Text(if (related.isEmpty()) "No classes scheduled." else "Scheduled classes", style = MaterialTheme.typography.titleSmall)
                    related.forEach { lesson ->
                        Card(onClick = { detail = null; onLesson(lesson) }, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${lesson.day.name.lowercase().replaceFirstChar { it.uppercase() }} · ${lesson.start}–${lesson.end}",
                                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text("${lesson.course} · ${lesson.courseName}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }, confirmButton = { TextButton(onClick = { detail = null }) { Text("Close") } })
        }
    }
}

@Composable
private fun SettingsScreen(schedule: Schedule?, status: String, sourceName: String?, lastSync: String?, appearance: AppearanceSettings,
                           onAppearance: (AppearanceSettings) -> Unit, reminders: ReminderSettings, onRemindersChanged: (Boolean, Int) -> Unit,
                           onAllowNotifications: () -> Unit, onNotificationSettings: () -> Unit, onExactAlarmSettings: () -> Unit,
                           onChoose: () -> Unit, onRefresh: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Make Routined yours.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item {
            SettingsCard("ROUTINE SOURCE", "Markdown file") {
                Text(sourceName ?: "No file selected", style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(lastSync?.let { "Last successful sync $it" } ?: "Not synced yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(status, style = MaterialTheme.typography.bodySmall, color = if (status.startsWith("Sync failed")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onChoose) { Text("Choose file") }
                    TextButton(onClick = onRefresh) { Text("Refresh") }
                }
                if (schedule != null) Text("Time zone: ${schedule.timezone.id}", style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            SettingsCard("APPEARANCE", "Theme") {
                Text("Choose how the app looks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ChoiceRow(listOf("System", "Light", "Dark"), appearance.mode) { onAppearance(appearance.copy(mode = it)) }
                Spacer(Modifier.height(4.dp))
                Text("Accent colour", style = MaterialTheme.typography.titleSmall)
                ChoiceRow(listOf("Ocean", "Violet", "Forest", "Coral"), appearance.accent) { onAppearance(appearance.copy(accent = it)) }
            }
        }
        item {
            SettingsCard("REMINDERS", "Before each class") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (reminders.enabled) "Reminders on" else "Reminders off", Modifier.weight(1f))
                    Switch(checked = reminders.enabled, onCheckedChange = { onRemindersChanged(it, reminders.minutes) })
                }
                Text("Remind me before class", style = MaterialTheme.typography.titleSmall)
                ChoiceRow(listOf("5 min", "10 min", "15 min", "30 min"), "${reminders.minutes} min") {
                    onRemindersChanged(reminders.enabled, it.substringBefore(' ').toInt())
                }
                Text(if (reminders.notificationsAllowed) "Notifications allowed" else "Notifications are blocked; reminders cannot appear.",
                    style = MaterialTheme.typography.bodySmall, color = if (reminders.notificationsAllowed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
                if (!reminders.notificationsAllowed) {
                    TextButton(onClick = onAllowNotifications) { Text("Allow notifications") }
                    TextButton(onClick = onNotificationSettings) { Text("Open notification settings") }
                }
                Text(if (reminders.exactAllowed) "Precise alarms allowed" else "Precise alarms are off; reminders and widget updates may be late.",
                    style = MaterialTheme.typography.bodySmall, color = if (reminders.exactAllowed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
                if (!reminders.exactAllowed) TextButton(onClick = onExactAlarmSettings) { Text("Allow precise alarms") }
            }
        }
        item {
            SettingsCard("HOME SCREEN", "Routined widget") {
                Text("Add Routined from your launcher's widget picker. The widget follows this theme and shows your current or next class.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { Text("Version 0.1 · Your routine stays on this device. External file changes are checked when the app resumes or you refresh.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun ChoiceRow(options: List<String>, selected: String, choose: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option -> FilterChip(selected = selected == option, onClick = { choose(option) }, label = { Text(option) }) }
    }
}

@Composable
private fun SettingsCard(eyebrow: String, title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(eyebrow, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun EmptyScreen(title: String, body: String, action: String, onAction: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(vertical = 30.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onAction) { Text(action) }
    }
}

@Composable
private fun SectionHeading(title: String, trailing: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(trailing, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun MessageCard(title: String, description: String) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FeaturedClass(label: String, occurrence: ClassOccurrence, onLesson: (Lesson) -> Unit) {
    val date = occurrence.start.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
    Card(onClick = { onLesson(occurrence.lesson) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(occurrence.lesson.courseName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(occurrence.lesson.course, style = MaterialTheme.typography.labelLarge)
            HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .2f))
            Text("$date · ${occurrence.start.toLocalTime()}–${occurrence.end.toLocalTime()}")
            Text("${occurrence.lesson.location} · ${occurrence.lesson.lecturers}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun LessonCard(lesson: Lesson, onLesson: (Lesson) -> Unit) {
    Card(onClick = { onLesson(lesson) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column { Text(lesson.start.toString(), fontWeight = FontWeight.Bold); Text(lesson.end.toString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(lesson.courseName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${lesson.course} · ${lesson.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(lesson.lecturers, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun LessonDetails(lesson: Lesson, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(lesson.courseName) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(lesson.course, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            Text("${lesson.day.name.lowercase().replaceFirstChar { it.uppercase() }} · ${lesson.start}–${lesson.end}")
            Text("Lecturer: ${lesson.lecturers}")
            Text("Location: ${lesson.location}")
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } })
}
