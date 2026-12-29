package app.routined

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.time.Instant

// Apply local decisions after Markdown changes, retaining the original schedule for Undo.
fun Schedule.withCanceled(targets: Set<ClassTarget>): Schedule {
    if (targets.isEmpty()) return this
    val events = targets.mapNotNull { it.resolve(this) }
    val edits = events.groupBy { it.start.toLocalDate() }.mapValues { (date, removed) ->
        lessonsOn(date) - removed.map { it.lesson }.toSet()
    }
    return copy(overrides = overrides + edits, canceled = events.sortedBy { it.start })
}

internal data class RoutineSnapshot(val source: String, val markdown: String, val base: Schedule) {
    private val key get() = "canceled:$source"
    private fun prefs(context: Context) = context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE)
    private fun targets(context: Context) = prefs(context).getStringSet(key, emptySet()).orEmpty().mapNotNull { value ->
        value.substringBefore(':').toLongOrNull()?.let { ClassTarget(it, value.substringAfter(':')) }
    }.toSet()
    fun display(context: Context) = base.withCanceled(targets(context))
    fun change(context: Context, target: ClassTarget, cancel: Boolean): Schedule {
        val now = Instant.now()
        val today = now.atZone(base.timezone).toLocalDate()
        val entries = targets(context).filterTo(mutableSetOf()) {
            it.resolve(base)?.start?.toLocalDate()?.let { date -> date >= today } == true
        }
        if (!cancel) entries.remove(target)
        else if (target.resolve(base)?.end?.toInstant()?.isAfter(now) == true) entries.add(target)
        prefs(context).edit().putStringSet(key, entries.map { "${it.epochSecond}:${it.course}" }.toSet()).apply()
        return base.withCanceled(entries)
    }
}

/** One parsed copy per process. Only the small internal file is read under this lock. */
internal object RoutineCache {
    @Volatile var latest: RoutineSnapshot? = null
        private set
    private fun file(context: Context) = AtomicFile(File(context.filesDir, "last-valid.md"))
    @Synchronized fun read(context: Context): RoutineSnapshot? {
        val prefs = context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE)
        val source = prefs.getString("valid_source", null) ?: prefs.getString("source", "").orEmpty()
        return try {
            val text = file(context).openRead().bufferedReader().use { it.readText() }
            parse(source, text).also { latest = it }
        } catch (_: Exception) { latest = null; null }
    }
    fun parse(source: String, text: String): RoutineSnapshot {
        val cached = latest
        return if (cached != null && cached.markdown == text) cached.copy(source = source)
        else RoutineSnapshot(source, text, RoutineParser.parse(text))
    }
    @Synchronized fun save(context: Context, snapshot: RoutineSnapshot, bytes: ByteArray) {
        if (latest?.markdown != snapshot.markdown) {
            val file = file(context)
            val out = file.startWrite()
            try { out.write(bytes); file.finishWrite(out) }
            catch (e: Exception) { file.failWrite(out); throw e }
        }
        context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE).edit()
            .putString("valid_source", snapshot.source).apply()
        latest = snapshot
    }
}
