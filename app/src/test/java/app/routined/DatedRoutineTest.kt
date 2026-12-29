package app.routined

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class DatedRoutineTest {
    private val base = """
## Settings
| Key | Value |
| --- | --- |
| version | 1 |
| timezone | UTC |
| start | 2027-01-03 |

## Courses
| Code | Name |
| --- | --- |
| A | Analysis |
| B | Biology |

## Faculty
| Initial | Name |
| --- | --- |
| AA | Alex |

## Classes
| Day | Start | End | Course | Lecturers | Location |
| --- | --- | --- | --- | --- | --- |
| Sunday | 08:00 | 09:00 | A | AA | One |
| Sunday | 10:00 | 11:00 | B | AA | Two |
""".trimIndent()
    private val header = "\n\n## Changes\n| Date | Action | Start | End | Course | Lecturers | Location |\n| --- | --- | --- | --- | --- | --- | --- |\n"
    private val cancel = "| 2027-01-03 | cancel | 08:00 | | A | | |"
    private val move = "| 2027-01-03 | room | 10:00 | | B | | West |"
    private val add = "| 2027-01-03 | makeup | 09:00 | 10:00 | A | AA | Lab |"
    private fun parse(vararg rows:String) = RoutineParser.parse(base+header+rows.joinToString("\n"))
    private val now = Instant.parse("2027-01-03T06:00:00Z")
    private fun vacation(settings:String) = RoutineParser.parse(base.replace("## Courses", "$settings\n\n## Courses").replace("\n\n| vacation_start", "\n| vacation_start") + header + move + "\n" + add)
    @Test fun `vacation overrides room and makeup and jumps over long closures`() {
        val s=vacation("| vacation_start | 2027-01-03 |\n| vacation_end | 2027-02-07 |")
        assertTrue(ScheduleTimeline.at(s,now).today.isEmpty())
        assertEquals(LocalDate.parse("2027-02-14"),ScheduleTimeline.at(s,now).next!!.start.toLocalDate())
        assertEquals(Instant.parse("2027-02-14T07:50:00Z"),ReminderPlanner.plan(s,now,10).first().fireAt)
        assertEquals("A",WidgetPresenter.build(s,now).courseCode)
    }
    @Test fun `single day vacation suppresses previous evening trigger`() {
        val s=vacation("| vacation_start | 2027-01-02 |\n| vacation_end | 2027-01-02 |")
        assertEquals(Instant.parse("2027-01-03T00:00:00Z"),ReminderPlanner.plan(s,now.minusSeconds(86400),540).first().fireAt)
    }
    @Test fun `vacation dates must form an ordered pair`() {
        for (tail in listOf("", "\n| vacation_end | oops |", "\n| vacation_end | 2027-01-01 |")) {
            val error=assertThrows(IllegalArgumentException::class.java){ vacation("| vacation_start | 2027-01-03 |$tail") }
            assertTrue(error.message.orEmpty().contains("Line"))
        }
    }
    @Test fun `local cancellation moves the timer widget and alert but not next week`() {
        val original = parse(move,add)
        val active = now.plusSeconds(7500)
        val rows = ScheduleTimeline.at(original,active).today
        val changed = original.withCanceled(setOf(rows[0].target(),rows[1].target()))
        val timeline = ScheduleTimeline.at(changed,active)
        assertNull(timeline.current)
        assertEquals(rows[2],timeline.next)
        assertEquals("West",WidgetPresenter.build(changed,active).location)
        assertEquals(rows[2].start.toInstant(),ReminderPlanner.plan(changed,now,10).first().startsAt)
        assertEquals(2,changed.lessonsOn(LocalDate.parse("2027-01-10")).size)
        assertEquals(rows[0],ScheduleTimeline.at(original.withCanceled(emptySet()),active).current)
        assertEquals(listOf(rows[0],rows[1]),changed.canceled)
    }
    @Test fun `details widget shows the next room only while a class is running`() {
        val s=parse(move)
        val current=WidgetPresenter.build(s,now.plusSeconds(7500))
        assertEquals("Next · 10:00 · B · West",current.nextLine)
        assertEquals("One",current.target!!.resolve(s)!!.lesson.location)
        assertEquals("West",current.nextTarget!!.resolve(s)!!.lesson.location)
        assertNull(current.target.resolve(parse(cancel)))
        assertTrue(WidgetPresenter.build(s,now).nextLine.isEmpty())
        assertTrue(WidgetPresenter.build(s,now.plusSeconds(11000)).nextLine.isEmpty())
    }
    @Test fun `holiday removes weekly classes but not an explicit makeup`() {
        val s=RoutineParser.parse(base.replace("| version | 1 |","| version | 1 |\n| holidays | Sunday, Saturday |")+header+add)
        assertEquals(listOf("Lab"),ScheduleTimeline.at(s,now).today.map { it.lesson.location })
    }
    @Test fun `one schedule drives reminders dashboard and widgets without changing next week`() {
        val s=parse(cancel,move,add)
        assertEquals(listOf("Lab","West"), ScheduleTimeline.at(s,now).today.map { it.lesson.location })
        assertEquals("Lab", WidgetPresenter.build(s,now).location)
        val alerts=ReminderPlanner.plan(s,now,10)
        assertEquals(Instant.parse("2027-01-03T08:50:00Z"), alerts.first().fireAt)
        assertEquals(listOf("Lab","West","One","Two"), alerts.take(4).map { it.lesson.location })
        assertEquals("West",WidgetPresenter.build(s,Instant.parse("2027-01-03T10:00:00Z")).location)
    }
    @Test fun `line refers to source including blanks`() {
        val bad=base.replace("08:00","8:00")
        val e=assertThrows(IllegalArgumentException::class.java){ RoutineParser.parse(bad) }
        assertTrue(e.message.orEmpty(),e.message!!.contains("Line ${bad.lines().indexOfFirst { "8:00" in it }+1}:"))
    }
    @Test fun `bad changes rejected with a line`() {
        for (bad in listOf(move.replace("B |","A |"),add.replace("09:00","08:30"),cancel.replace("cancel","mistake"),cancel.replace("2027","2026"),move.replace("West",""),cancel+"\n"+cancel)) {
            val ex=assertThrows(IllegalArgumentException::class.java){parse(bad)}
            assertTrue(ex.message.orEmpty(),ex.message!!.startsWith("Line "))
        }
    }
    @Test fun `cancelling whole weeks does not hide later classes`() {
        val rows=listOf("03","10","17").flatMap { d -> listOf(cancel,cancel.replace("08:00","10:00").replace(" A "," B ")).map { it.replace("01-03","01-$d") } }
        val s=parse(*rows.toTypedArray())
        assertEquals(LocalDate.parse("2027-01-24"),ScheduleTimeline.at(s,now).next!!.start.toLocalDate())
        assertEquals(Instant.parse("2027-01-24T07:50:00Z"),ReminderPlanner.plan(s,now,10).first().fireAt)
    }
}
