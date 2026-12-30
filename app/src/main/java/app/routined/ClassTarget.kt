package app.routined

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.time.Instant

// Resolve taps against the latest valid data, never the old room stored in a notification.
data class ClassTarget(val epochSecond: Long, val course: String) {
    fun resolve(schedule: Schedule): ClassOccurrence? {
        val instant = Instant.ofEpochSecond(epochSecond)
        val date = instant.atZone(schedule.timezone).toLocalDate()
        return ScheduleTimeline.onDate(schedule,date).firstOrNull {
            (it.lesson.key == course || (!course.startsWith("slot:") && it.lesson.course == course)) && it.start.toInstant() == instant
        }
    }
}

fun ClassOccurrence.target() = ClassTarget(start.toEpochSecond(),lesson.key)

fun classIntent(context: Context, target: ClassTarget?): Intent = Intent(context,MainActivity::class.java).apply {
    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    if (target != null) {
        data = Uri.Builder().scheme("routined").authority("open").appendPath(target.epochSecond.toString()).appendPath(target.course).build()
        putExtra("occurrence",target.epochSecond)
        putExtra("course",target.course)
    }
}

fun Intent.classTarget(): ClassTarget? {
    val course = getStringExtra("course") ?: return null
    val start = getLongExtra("occurrence",Long.MIN_VALUE)
    if (start !in -62135596800L..253402300799L) return null
    return ClassTarget(start,course)
}
