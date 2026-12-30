package app.routined

import java.time.*
import org.commonmark.ext.gfm.tables.*
import org.commonmark.node.Heading
import org.commonmark.node.Node
import org.commonmark.node.Text
import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser

data class Lesson(val day: DayOfWeek, val start: LocalTime, val end: LocalTime, val course: String,
                  val courseName: String, val lecturers: String, val location: String,
                  val lecturerIds: List<String> = emptyList(), val slotId:String="", val joins:String="") {
    val key get() = if(slotId.isEmpty()) course else "slot:$slotId"
}

data class Schedule(val timezone: ZoneId, val start: LocalDate, val end: LocalDate?, val classes: List<Lesson>,
                    val courses: Map<String, String> = emptyMap(), val faculty: Map<String, String> = emptyMap(),
                    val overrides: Map<LocalDate, List<Lesson>> = emptyMap(),
                    val canceled: List<ClassOccurrence> = emptyList(),
                    val vacation: ClosedRange<LocalDate>? = null,
                    val vacations:List<ClosedRange<LocalDate>> = emptyList()) {
    fun breakAt(date:LocalDate) = vacation?.takeIf { date in it } ?: vacations.firstOrNull { date in it }
    fun onVacation(date: LocalDate) = breakAt(date)!=null
    fun quiet(at: Instant) = onVacation(at.atZone(timezone).toLocalDate())
    fun lessonsOn(date: LocalDate): List<Lesson> = when {
        onVacation(date) -> emptyList()
        date < start || (end != null && date > end) -> emptyList()
        else -> overrides[date] ?: classes.filter { it.day == date.dayOfWeek }
    }
}

object RoutineParser {
    private data class Row(val line: Int, val cells: List<String>) {
        operator fun get(i: Int) = cells[i]
        fun <T> checked(block: () -> T): T = try { block() }
        catch (e: IllegalStateException) { throw IllegalStateException("Line $line: ${e.message}",e) }
        catch (e: RuntimeException) { throw IllegalArgumentException("Line $line: ${e.message}",e) }
    }
    private fun line(node: Node) = (node.sourceSpans.firstOrNull()?.lineIndex ?: 0) + 1
    private fun children(node: Node): List<Node> = buildList { var n = node.firstChild; while (n != null) { add(n); n = n.next } }
    private fun text(node: Node): String = if (node is Text) node.literal else children(node).joinToString("") { text(it) }
    private fun cells(row: Node) = children(row).filterIsInstance<TableCell>().map { text(it).trim() }
    private fun time(value: String): LocalTime {
        require(value.matches(Regex("\\d{2}:\\d{2}"))) { "Class times must use HH:mm" }
        return LocalTime.parse(value)
    }

    fun parse(markdown: String): Schedule = parseLegacy(markdown,null)
    internal fun parseLegacy(markdown:String, raw:((List<Lesson>,Set<DayOfWeek>)->Unit)?):Schedule {
        val root = Parser.builder().includeSourceSpans(IncludeSourceSpans.BLOCKS)
            .extensions(listOf(TablesExtension.create())).build().parse(markdown)
        val tables = mutableMapOf<String, TableBlock>()
        val headings = mutableMapOf<String, Int>()
        val sections = setOf("settings", "courses", "faculty", "classes", "changes")
        var section = ""
        children(root).forEach { node ->
            if (node is Heading && node.level == 2) {
                section = text(node).trim().lowercase()
                if (section in sections) require(headings.put(section,line(node)) == null) { "Line ${line(node)}: duplicate $section heading" }
            }
            if (node is TableBlock && section in sections) {
                require(tables.put(section, node) == null) { "Line ${line(node)}: duplicate table in $section" }
            }
        }
        fun rows(name: String, vararg columns: String): List<Row> {
            val table = tables[name] ?: error(headings[name]?.let { "Line $it: missing or malformed $name table" } ?: "Missing $name section")
            val first = line(table)
            val header = children(table).filterIsInstance<TableHead>().singleOrNull()?.firstChild
            require(header != null && cells(header).map { it.lowercase() } == columns.toList()) {
                "Line $first: expected columns ${columns.joinToString()}"
            }
            return children(table).filterIsInstance<TableBody>().flatMap { children(it).filterIsInstance<TableRow>() }
                .mapIndexed { index, row -> Row(row.sourceSpans.firstOrNull()?.lineIndex?.plus(1) ?: (first + 2 + index),cells(row)) }
        }
        val settings = mutableMapOf<String,Row>()
        for (r in rows("settings","key","value")) r.checked {
            require(settings.put(r[0].lowercase(),r) == null) { "Duplicate setting: ${r[0]}" }
        }
        fun setting(key: String) = settings[key] ?: error("Line ${headings["settings"]}: missing $key")
        setting("version").let { it.checked { require(it[1] == "1") { "Unsupported format version" } } }
        val zone = setting("timezone").let { it.checked { ZoneId.of(it[1]) } }
        val start = setting("start").let { it.checked { LocalDate.parse(it[1]) } }
        val end = settings["end"]?.takeIf { it[1].isNotBlank() }?.let { r -> r.checked {
            LocalDate.parse(r[1]).also { require(it >= start) { "Term end precedes start" } }
        } }
        fun named(name: String, vararg columns: String): Map<String,String> = buildMap {
            for (r in rows(name,*columns)) r.checked {
                require(r[0].isNotBlank() && r[1].isNotBlank()) { "Empty $name entry" }
                require(put(r[0],r[1]) == null) { "Duplicate $name identifier: ${r[0]}" }
            }
        }
        val courses = named("courses","code","name")
        val faculty = named("faculty","initial","name")
        fun lesson(day: DayOfWeek, from: LocalTime, to: LocalTime, course: String, raw: String, room: String): Lesson {
            require(to > from) { "Class end must be later than start" }
            val title = courses[course] ?: error("Unknown course: $course")
            require(room.isNotBlank()) { "Class location is required" }
            val tokens = raw.split(Regex("(?=[+/])|(?<=[+/])")).map { it.trim() }.filter { it.isNotEmpty() }
            require(tokens.size % 2 == 1 && tokens.withIndex().all { (i,t) -> (t == "+" || t == "/") == (i % 2 == 1) }) { "Invalid lecturer expression: $raw" }
            val names = tokens.mapIndexed { i,t -> if (i % 2 == 1) t else faculty[t] ?: error("Unknown faculty: $t") }.joinToString(" ")
            return Lesson(day,from,to,course,title,names,room,tokens.filterIndexed { i,_ -> i%2==0 },joins=tokens.filterIndexed { i,_ -> i%2==1 }.joinToString(""))
        }
        val weekly = rows("classes","day","start","end","course","lecturers","location").map { r ->
            r.checked { lesson(DayOfWeek.valueOf(r[0].uppercase()),time(r[1]),time(r[2]),r[3],r[4],r[5]) } to r.line
        }.sortedWith(compareBy({ it.first.day.value },{ it.first.start }))
        weekly.zipWithNext().forEach { (a,b) ->
            require(a.first.day != b.first.day || b.first.start >= a.first.end) { "Line ${b.second}: overlaps line ${a.second}" }
        }
        val holidays = settings["holidays"]?.let { row -> row.checked {
            row[1].split(',').filter { it.isNotBlank() }.map { DayOfWeek.valueOf(it.trim().uppercase()) }.toSet()
        } }.orEmpty()
        raw?.invoke(weekly.map { it.first },holidays)
        val first = settings["vacation_start"]
        val last = settings["vacation_end"]
        val vacation = if (first == null && last == null) null else {
            val from = requireNotNull(first) { "Line ${last?.line}: missing vacation_start" }
            val until = requireNotNull(last) { "Line ${from.line}: missing vacation_end" }
            val a = from.checked { LocalDate.parse(from[1]) }
            val b = until.checked { LocalDate.parse(until[1]).also { require(it >= a) { "Vacation ends before it starts" } } }
            a..b
        }
        val schedule = Schedule(zone,start,end,weekly.map { it.first }.filterNot { it.day in holidays },courses,faculty,vacation=vacation)
        if ("changes" !in headings) return schedule
        val changes = rows("changes","date","action","start","end","course","lecturers","location")
        val byDate = changes.groupBy { r -> r.checked {
            LocalDate.parse(r[0]).also { require(it >= start && (end == null || it <= end)) { "Change outside term" } }
        } }
        return schedule.copy(overrides=byDate.mapValues { (date,entries) ->
            // Validate changes against the underlying week even when vacation masks them.
            val result = schedule.classes.filter { it.day == date.dayOfWeek }.toMutableList()
            val touched = mutableSetOf<LocalTime>()
            // Apply removals first so a makeup can reuse a cancelled period in either row order.
            for (r in entries.sortedBy { it[1].equals("makeup",true) }) r.checked {
                val from = time(r[2])
                when (val action = r[1].lowercase()) {
                    "cancel", "room" -> {
                        require(touched.add(from)) { "Multiple changes for $date $from" }
                        require(r[3].isEmpty() && r[5].isEmpty()) { "Leave End and Lecturers empty for $action" }
                        val i = result.indexOfFirst { it.start == from && it.course == r[4] }
                        require(i >= 0) { "No weekly ${r[4]} class at $from on $date" }
                        if (action == "cancel") {
                            require(r[6].isEmpty()) { "Leave Location empty for cancel" }
                            result.removeAt(i)
                        } else {
                            require(r[6].isNotBlank()) { "New location required" }
                            result[i] = result[i].copy(location=r[6])
                        }
                    }
                    "makeup" -> {
                        val extra = lesson(date.dayOfWeek,from,time(r[3]),r[4],r[5],r[6])
                        require(result.none { it.start < extra.end && extra.start < it.end }) { "Makeup overlaps another class on $date" }
                        result.add(extra)
                    }
                    else -> throw IllegalArgumentException("Expected cancel, room or makeup, got '$action'")
                }
            }
            result.sortedBy { it.start }
        })
    }
}
