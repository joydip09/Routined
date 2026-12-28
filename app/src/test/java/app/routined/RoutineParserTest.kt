package app.routined

import org.junit.Assert.*
import org.junit.Test

class RoutineParserTest {
    private val valid = """
# Routine

## Settings
| Key | Value |
| --- | --- |
| version | 1 |
| timezone | Asia/Dhaka |
| start | 2026-12-20 |
| end | 2027-04-30 |

## Courses
| Code | Name |
| --- | --- |
| MTE 2202 | Control Systems Lab |

## Faculty
| Initial | Name |
| --- | --- |
| AJ | Lecturer A |
| PNR | Lecturer B |

## Classes
| Day | Start | End | Course | Lecturers | Location |
| --- | --- | --- | --- | --- | --- |
| Sunday | 10:40 | 13:10 | MTE 2202 | AJ + PNR | LE-411 |
""".trimIndent()

    @Test fun `class retains lecturer identifiers for directory navigation`() {
        assertEquals(listOf("AJ", "PNR"), RoutineParser.parse(valid).classes.single().lecturerIds)
    }

    @Test fun `directory retains courses and faculty even without classes`() {
        val source = valid.replace("| Sunday | 10:40 | 13:10 | MTE 2202 | AJ + PNR | LE-411 |", "")
        val schedule = RoutineParser.parse(source)
        assertEquals("Control Systems Lab", schedule.courses["MTE 2202"])
        assertEquals("Lecturer B", schedule.faculty["PNR"])
    }

    @Test fun `valid routine resolves course and faculty`() {
        val schedule = RoutineParser.parse(valid)
        assertEquals("Control Systems Lab", schedule.classes.single().courseName)
        assertEquals("Lecturer A + Lecturer B", schedule.classes.single().lecturers)
    }

    @Test fun `empty class location is rejected`() {
        val invalid = valid.replace("AJ + PNR | LE-411", "AJ + PNR |  ")
        assertThrows(IllegalArgumentException::class.java) { RoutineParser.parse(invalid) }
    }

    @Test fun `unknown course is rejected`() {
        assertThrows(IllegalStateException::class.java) { RoutineParser.parse(valid.replace("13:10 | MTE 2202", "13:10 | UNKNOWN")) }
    }

    @Test fun `overlapping sessions are rejected`() {
        val duplicate = valid + "\n| Sunday | 12:00 | 14:00 | MTE 2202 | AJ | LE-411 |"
        assertThrows(IllegalArgumentException::class.java) { RoutineParser.parse(duplicate) }
    }

    @Test fun `slash between faculty is preserved`() {
        assertEquals("Lecturer A / Lecturer B", RoutineParser.parse(valid.replace("AJ + PNR", "AJ / PNR")).classes.single().lecturers)
    }

    @Test fun `seconds in class time are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { RoutineParser.parse(valid.replace("10:40 |", "10:40:30 |")) }
    }

    @Test fun `term end cannot precede start`() {
        assertThrows(IllegalArgumentException::class.java) { RoutineParser.parse(valid.replace("2027-04-30", "2026-01-01")) }
    }
}
