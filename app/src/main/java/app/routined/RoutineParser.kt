package app.routined

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableBody
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableHead
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.Heading
import org.commonmark.node.Node
import org.commonmark.node.Text
import org.commonmark.parser.Parser

data class Lesson(val day: DayOfWeek, val start: LocalTime, val end: LocalTime, val course: String,
                  val courseName: String, val lecturers: String, val location: String,
                  val lecturerIds: List<String> = emptyList())
data class Schedule(val timezone: ZoneId, val start: LocalDate, val end: LocalDate?, val classes: List<Lesson>,
                    val courses: Map<String, String> = emptyMap(), val faculty: Map<String, String> = emptyMap())

object RoutineParser {
    private fun children(node: Node): List<Node> = buildList { var n = node.firstChild; while (n != null) { add(n); n = n.next } }
    private fun text(node: Node): String = if (node is Text) node.literal else children(node).joinToString("") { text(it) }
    private fun cells(row: Node): List<String> = children(row).filterIsInstance<TableCell>().map { text(it).trim() }
    private fun parseTable(table: TableBlock, expected: List<String>): List<List<String>> {
        val head = children(table).filterIsInstance<TableHead>().singleOrNull() ?: error("Table is missing its header")
        val header = children(head).filterIsInstance<TableRow>().singleOrNull()?.let(::cells) ?: error("Invalid table header")
        require(header.map { it.lowercase() } == expected) { "Expected table columns: ${expected.joinToString(", ")}" }
        return children(table).filterIsInstance<TableBody>().flatMap { children(it).filterIsInstance<TableRow>() }.map(::cells)
    }
    fun parse(markdown: String): Schedule {
        val root = Parser.builder().extensions(listOf(TablesExtension.create())).build().parse(markdown)
        val tables = mutableMapOf<String, TableBlock>()
        var section = ""
        children(root).forEach { node ->
            if (node is Heading && node.level == 2) section = text(node).trim().lowercase()
            if (node is TableBlock && section in setOf("settings", "courses", "faculty", "classes")) {
                require(tables.put(section, node) == null) { "Duplicate table in $section" }
            }
        }
        fun rows(name: String, vararg columns: String) = parseTable(tables[name] ?: error("Missing $name table"), columns.toList())
        val settingsRows = rows("settings", "key", "value")
        require(settingsRows.map { it[0].lowercase() }.distinct().size == settingsRows.size) { "Duplicate setting" }
        val settings = settingsRows.associate { it[0].lowercase() to it[1] }
        require(settings["version"] == "1") { "Unsupported or missing format version" }
        val timezone = ZoneId.of(settings["timezone"] ?: error("Missing timezone"))
        val start = LocalDate.parse(settings["start"] ?: error("Missing start date"))
        val end = settings["end"]?.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
        require(end == null || !end.isBefore(start)) { "Term end precedes start" }
        fun named(name: String, vararg columns: String): Map<String, String> {
            val rows = rows(name, *columns)
            require(rows.all { it[0].isNotBlank() && it[1].isNotBlank() }) { "Empty $name entry" }
            require(rows.map { it[0] }.distinct().size == rows.size) { "Duplicate $name identifier" }
            return rows.associate { it[0] to it[1] }
        }
        val courses = named("courses", "code", "name")
        val faculty = named("faculty", "initial", "name")
        val classes = rows("classes", "day", "start", "end", "course", "lecturers", "location").map { row ->
            val day = DayOfWeek.valueOf(row[0].uppercase())
            require(row[1].matches(Regex("\\d{2}:\\d{2}")) && row[2].matches(Regex("\\d{2}:\\d{2}"))) { "Class times must use HH:mm" }
            val classStart = LocalTime.parse(row[1]); val classEnd = LocalTime.parse(row[2])
            require(classEnd.isAfter(classStart)) { "Class end must be later than start" }
            val course = row[3]; val courseName = courses[course] ?: error("Unknown course: $course")
            require(row[5].isNotBlank()) { "Class location is required" }
            val raw = row[4]
            val tokens = raw.split(Regex("(?=[+/])|(?<=[+/])")).map { it.trim() }.filter { it.isNotEmpty() }
            require(tokens.isNotEmpty() && tokens.size % 2 == 1 && tokens.withIndex().all { (i, token) -> if (i % 2 == 1) token == "+" || token == "/" else token !in listOf("+", "/") }) { "Invalid lecturer expression: $raw" }
            val lecturers = tokens.mapIndexed { i, token -> if (i % 2 == 1) token else faculty[token] ?: error("Unknown faculty: $token") }.joinToString(" ")
            Lesson(day, classStart, classEnd, course, courseName, lecturers, row[5], tokens.filterIndexed { i, _ -> i % 2 == 0 })
        }
        classes.groupBy { it.day }.values.forEach { day ->
            day.sortedBy { it.start }.zipWithNext().forEach { (a, b) -> require(!b.start.isBefore(a.end)) { "Overlapping classes on ${a.day}" } }
        }
        return Schedule(timezone, start, end, classes.sortedWith(compareBy({ it.day.value }, { it.start })), courses, faculty)
    }
}
