package app.routined

import java.time.*
import org.junit.Assert.*
import org.junit.Test

class WakePlannerTest {
    private val date=LocalDate.parse("2027-01-03")
    private val now=Instant.parse("2027-01-03T06:00:00Z")
    private val first=Lesson(date.dayOfWeek,LocalTime.of(8,0),LocalTime.of(9,0),"A","Analysis","Taylor","Studio")
    private val second=first.copy(start=LocalTime.of(10,0),end=LocalTime.of(11,0))
    private val s=Schedule(ZoneOffset.UTC,date,null,listOf(first,second))
    private val enabled=WakeOptions(enabled=true)
    @Test fun `off by default and no classes means no alarm`() {
        assertNull(nextWake(s,now,WakeOptions()))
        assertNull(nextWake(s.copy(classes=emptyList()),now,enabled))
        assertNull(nextWake(s.copy(end=date),now.plusSeconds(5100),enabled))
    }
    @Test fun `first only no late catchup or promotion after start`() {
        assertEquals(now.plusSeconds(4800),nextWake(s,now,enabled)!!.at)
        for (secs in listOf(4800L,7300L,11000L)) assertEquals(date.plusWeeks(1),nextWake(s,now.plusSeconds(secs),enabled)!!.day)
    }
    @Test fun `canceled replaced skipped and fired dates`() {
        val rows=ScheduleTimeline.onDate(s,date)
        val moved=s.withCanceled(setOf(rows.first().target()))
        assertEquals(second,nextWake(moved,now,enabled)!!.event.lesson)
        assertEquals(date.plusWeeks(1),nextWake(moved,now,enabled.copy(consumed=setOf(date.toString())))!!.day)
        val early=first.copy(start=LocalTime.of(7,0),end=LocalTime.of(7,30))
        assertEquals(early,nextWake(s.copy(overrides=mapOf(date to listOf(early,first))),now,enabled)!!.event.lesson)
        assertEquals(date.plusWeeks(1),nextWake(s.withCanceled(rows.map { it.target() }.toSet()),now,enabled)!!.day)
    }
    @Test fun `cross midnight and skip vacation triggers`() {
        val early=s.copy(classes=listOf(first.copy(start=LocalTime.of(0,15))))
        val before=now.minusSeconds(86400)
        assertEquals(Instant.parse("2027-01-02T23:35:00Z"),nextWake(early,before,enabled)!!.at)
        val yesterday=date.minusDays(1)
        assertEquals(date.plusWeeks(1),nextWake(early.copy(vacation=yesterday..yesterday),before,enabled)!!.day)
        assertEquals(date.plusWeeks(1),nextWake(early.copy(vacation=date..date),before,enabled)!!.day)
    }
    @Test fun `snooze must be for same first session before start`() {
        val event=ScheduleTimeline.onDate(s,date).first()
        val options=enabled.copy(consumed=setOf(date.toString()),snooze=SleepUntil(event.target(),now.plusSeconds(5500)))
        assertTrue(nextWake(s,now,options)!!.snoozed)
        assertFalse(nextWake(s.withCanceled(setOf(event.target())),now,options)!!.snoozed)
        assertFalse(nextWake(s,now,options.copy(snooze=SleepUntil(event.target(),event.start.toInstant())))!!.snoozed)
    }
    @Test fun `spring gap uses elapsed minutes and fall overlap rings only once`() {
        val zone=ZoneId.of("America/New_York")
        val spring=LocalDate.parse("2027-03-14")
        val fall=LocalDate.parse("2027-11-07")
        fun oneDay(day:LocalDate,hour:Int)=s.copy(timezone=zone,start=day,end=day,
            classes=listOf(first.copy(start=LocalTime.of(hour,10))))
        assertEquals(Instant.parse("2027-03-14T06:30:00Z"),nextWake(oneDay(spring,3),now,enabled)!!.at)
        val overlap=oneDay(fall,1)
        assertEquals(Instant.parse("2027-11-07T04:30:00Z"),nextWake(overlap,now,enabled)!!.at)
        assertNull(nextWake(overlap,Instant.parse("2027-11-07T05:00:00Z"),enabled))
    }
    @Test fun `makeup only schedule survives months off and respects term end`() {
        val later=date.plusWeeks(20)
        val makeup=s.copy(classes=emptyList(),overrides=mapOf(date to listOf(first),later to listOf(second)),vacation=date..later.minusDays(1))
        assertEquals(later,nextWake(makeup,now,enabled)!!.day)
        assertNull(nextWake(makeup.copy(end=later.minusDays(1)),now,enabled))
        assertEquals(date,nextWake(makeup.copy(vacation=null),now,enabled)!!.day)
    }
    @Test fun `zone and lead use elapsed minutes`() {
        val schedule=s.copy(timezone=ZoneId.of("Asia/Dhaka"))
        assertEquals(Instant.parse("2027-01-03T01:10:00Z"),nextWake(schedule,now.minusSeconds(21600),enabled.copy(minutes=50))!!.at)
    }
}
