package app.routined

import java.time.Instant
import java.time.format.DateTimeFormatter

data class WidgetSummary(val label: String, val title: String, val subtitle: String, val detail: String,
                         val courseCode: String = "", val lecturerInitials: String = "", val lecturerNames: String = "", val location: String = "", val time: String = "",
                         val target: ClassTarget? = null, val nextLine: String = "", val nextTarget: ClassTarget? = null)
object WidgetPresenter {
    fun build(schedule: Schedule?, now: Instant,twelve:Boolean=false): WidgetSummary {
        if (schedule == null) return WidgetSummary("ROUTINED", "Choose a routine", "Open the app to get started", "")
        val timeline = ScheduleTimeline.at(schedule, now)
        val item = timeline.current ?: timeline.next
            ?: return WidgetSummary("ROUTINED", "No upcoming classes", "Nothing else in this term", "")
        val label = if (timeline.current != null) "IN PROGRESS" else "NEXT CLASS"
        val date = item.start.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
        val time = "$date · ${clockText(item.start.toLocalTime().toString(),twelve)}–${clockText(item.end.toLocalTime().toString(),twelve)}"
        val following = timeline.next?.takeIf { timeline.current != null }
        val nextLine = following?.let {
            val sameDay = it.start.toLocalDate() == item.start.toLocalDate()
            val whenText = it.start.format(clockFormat(if(sameDay) "" else "d MMM ",twelve))
            val room = it.lesson.location.substringAfterLast(',').trim()
            "Next · $whenText · ${it.lesson.course} · $room"
        }.orEmpty()
        return WidgetSummary(label, item.lesson.courseName, "${item.lesson.course} · $time",
            "${item.lesson.lecturers} · ${item.lesson.location}", item.lesson.course,
            item.lesson.lecturerIds.mapIndexed { i, id ->
                if (i == 0) id else (if (item.lesson.lecturers.split(" ").filter { it == "/" || it == "+" }.getOrNull(i-1) == "/") " / " else " · ") + id
            }.joinToString("").ifEmpty { item.lesson.lecturers },
            item.lesson.lecturers, item.lesson.location, time, item.target(), nextLine, following?.target())
    }
}
