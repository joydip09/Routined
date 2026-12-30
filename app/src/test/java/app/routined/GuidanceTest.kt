package app.routined

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class GuidanceTest {
    private val today=LocalDate.parse("2027-01-04")
    @Test fun scopesSeparateMovingFromAdding() {
        assertEquals("Every Monday and Wednesday",scopeText(null,listOf(3,1),false,false))
        assertTrue(scopeText(null,emptyList(),false,false).contains("weekday"))
        assertTrue(scopeText(null,listOf(1),true,false).contains("series"))
        assertTrue(scopeText(today,listOf(1),false,false).contains("extra"))
        assertTrue(scopeText(today,listOf(1),true,true).contains("replaces"))
        assertFalse(scopeText(today,listOf(1),true,false).contains("extra"))
    }
    @Test fun distinguishNoDataFromFreeDays() {
        val p=Plan(Term(name="Winter",zone="UTC",start=today.toString()))
        val s=p.schedule()
        assertEquals("No classes added yet",dayMessage(s,today,true).first)
        assertEquals("Semester starts later",dayMessage(s,today.minusDays(1),false).first)
        assertEquals("Semester ended",dayMessage(s.copy(end=today),today.plusDays(1),false).first)
        assertEquals("No classes on this date",dayMessage(s,today,false).first)
    }
    @Test fun hintsNeverReplayOrStack() {
        assertNull(routineTip(emptySet(),true,true))
        assertEquals(Tip.ATTENDANCE,routineTip(Tip.entries.toSet(),true,true))
        assertNull(routineTip(setOf(Tip.ROUTINE),true,false))
        assertEquals(Tip.ROUTINE,routineTip(setOf(Tip.ROUTINE),false,true))
        assertNull(routineTip(setOf(Tip.COURSE),false,true))
    }
    @Test fun accessDependsOnFeature() {
        assertEquals("Off",accessSummary(false,false,false,false))
        assertEquals("Needs notification access",accessSummary(true,false,true,false))
        assertEquals("May be delayed",accessSummary(true,true,false,false))
        assertEquals("Needs precise alarm access",accessSummary(true,true,false,true))
        assertNull(accessSummary(true,true,true,true))
    }
}
