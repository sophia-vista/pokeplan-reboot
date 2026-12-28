package app.pokeplan.app.gear

import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.GearData
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.plan.toEpochMillis
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WakeAlarmsTest {
    private val manila = TimeZone.of("Asia/Manila")
    private val seoul = TimeZone.of("Asia/Seoul")
    private val berlin = TimeZone.of("Europe/Berlin")
    private val monday = LocalDate(2027, 3, 1)
    private val workdays = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)

    private fun at(day: LocalDate, hour: Int, minute: Int = 0, zone: TimeZone = manila, second: Int = 0) = LocalDateTime(day, LocalTime(hour, minute, second)).toEpochMillis(zone)
    private fun day(d: Int) = LocalDate(2027, 3, d)
    private fun alarm(id: String = "a", hour: Int = 7, days: Set<DayOfWeek> = workdays) = WakeAlarm(id, LocalTime(hour, 0), days)
    private fun on(alarm: WakeAlarm, now: Long, zone: TimeZone = manila) = WakeAlarms.turned(alarm, true, now, zone)
    private fun shelf(vararg alarms: WakeAlarm, handledAt: Long = 0) = WakeShelf(alarms.map { ShelvedAlarm(it) }, handledAt = handledAt)

    @Test
    fun aRepeatingAlarmRingsOnItsDaysOnly() {
        val a = on(alarm(), at(monday, 6))
        assertEquals(at(monday, 7), WakeAlarms.next(a, at(monday, 6), manila))
        assertEquals(at(day(2), 7), WakeAlarms.next(a, at(monday, 7), manila))
        assertEquals(at(day(8), 7), WakeAlarms.next(a, at(day(5), 7), manila), "Friday to Monday")
        assertNull(WakeAlarms.next(a.copy(on = false), at(monday, 6), manila))
    }

    @Test
    fun anAlarmWithNoDaysRingsOnceAndThenTurnsOff() {
        val today = on(alarm(days = emptySet()), at(monday, 6))
        assertEquals(monday, today.onceOn)
        val tomorrow = on(alarm(days = emptySet()), at(monday, 7))
        assertEquals(day(2), tomorrow.onceOn)
        assertEquals(listOf(tomorrow), WakeAlarms.settle(listOf(tomorrow), at(day(2), 6, 59), manila))
        val after = WakeAlarms.settle(listOf(tomorrow), at(day(2), 7), manila).single()
        assertFalse(after.on)
        assertNull(after.onceOn)
    }

    @Test
    fun skippingTurnsOffOneMorningOnly() {
        val now = at(monday, 20)
        val a = WakeAlarms.skipNext(on(alarm(), now), now, manila)
        assertTrue(WakeAlarms.skipping(a, now, manila))
        assertEquals(at(day(3), 7), WakeAlarms.next(a, now, manila))
        val settled = WakeAlarms.settle(listOf(a), at(day(2), 7, 1), manila).single()
        assertNull(settled.skip)
        assertTrue(settled.on)
        val once = WakeAlarms.skipNext(on(alarm(days = emptySet()), now), now, manila)
        assertFalse(once.on, "there is no other morning")
    }

    @Test
    fun anAlarmKeepsItsClockTimeInAnotherZone() {
        val now = at(monday, 20)
        val a = on(alarm(), now)
        assertEquals(at(day(2), 7, zone = seoul), WakeAlarms.next(a, now, seoul))
        val once = on(alarm(days = emptySet()), now)
        assertEquals(at(day(2), 7, zone = seoul), WakeAlarms.next(once, now, seoul))
    }

    @Test
    fun theHourThatSummerTimeSkipsStillRingsOnce() {
        val gap = LocalDate(2027, 3, 28)
        val a = WakeAlarm("a", LocalTime(2, 30), DayOfWeek.entries.toSet())
        val now = at(gap, 1, zone = berlin)
        val ring = assertNotNull(WakeAlarms.next(on(a, now, berlin), now, berlin))
        assertEquals(gap, ring.toLocalDateTime(berlin).date)
        assertEquals(LocalTime(3, 30), ring.toLocalDateTime(berlin).time)
    }

    @Test
    fun aTickRingsEachMomentOnce() {
        val a = on(alarm(), at(monday, 6))
        val first = WakeAlarms.tick(shelf(a, handledAt = at(monday, 6)), at(monday, 7), manila)
        assertEquals(listOf("a"), first.ringing.map { it.alarm.id })
        assertTrue(WakeAlarms.tick(first.shelf, at(monday, 7, second = 1), manila).ringing.isEmpty())
        val back = WakeAlarms.tick(first.shelf, at(monday, 6, 59, second = 58), manila)
        assertTrue(back.ringing.isEmpty())
        assertEquals(at(day(2), 7), WakeAlarms.nextAt(back.shelf, at(monday, 6, 59, second = 58), manila), "the phone's clock was set back two seconds")
    }

    @Test
    fun aLateAlarmStillRingsAndAMissedOneSaysSo() {
        val a = on(alarm(), at(monday, 6))
        val off = shelf(a, handledAt = at(monday, 6))
        assertEquals(1, WakeAlarms.tick(off, at(monday, 7, 9), manila).ringing.size, "the phone restarted at 7")
        val late = WakeAlarms.tick(off, at(monday, 9), manila)
        assertTrue(late.ringing.isEmpty())
        assertEquals(at(monday, 7), late.missed.single().at)
        assertTrue(WakeAlarms.tick(late.shelf, at(monday, 9, 1), manila).missed.isEmpty())
    }

    @Test
    fun anAlarmSetAfterItsTimeWaitsForTheNextDay() {
        val a = on(alarm(), at(monday, 9))
        assertTrue(WakeAlarms.tick(shelf(a, handledAt = at(monday, 5)), at(monday, 9, 1), manila).run { ringing.isEmpty() && missed.isEmpty() })
    }

    @Test
    fun snoozeRingsAgainUntilItsTimesAreUsed() {
        val a = on(alarm().copy(snoozeMinutes = 10, snoozeTimes = 2), at(monday, 6))
        var tick = WakeAlarms.tick(shelf(a, handledAt = at(monday, 6)), at(monday, 7), manila)
        repeat(2) { round ->
            assertEquals(2 - round, tick.ringing.single().snoozesLeft)
            val now = at(monday, 7, round * 10)
            val snoozed = WakeAlarms.snooze(tick.shelf, tick.ringing, now)
            assertEquals(now + 600_000, WakeAlarms.nextAt(snoozed, now, manila))
            tick = WakeAlarms.tick(snoozed, now + 600_000, manila)
        }
        assertEquals(0, tick.ringing.single().snoozesLeft)
        assertTrue(WakeAlarms.snooze(tick.shelf, tick.ringing, at(monday, 7, 20)).snoozed.isEmpty())
        val stopped = WakeAlarms.stop(WakeAlarms.snooze(shelf(a), listOf(WakeRing(ShelvedAlarm(a), 0)), at(monday, 7)), listOf("a"))
        assertTrue(stopped.snoozed.isEmpty())
    }

    @Test
    fun noSnoozeMeansNoSnooze() {
        val a = on(alarm().copy(snoozeMinutes = 0), at(monday, 6))
        assertEquals(0, WakeRing(ShelvedAlarm(a), 0).snoozesLeft)
    }

    @Test
    fun aSnoozedAlarmOutlivesItsOwnTurningOffButNotYours() {
        val now = at(monday, 6)
        fun after(alarm: WakeAlarm, change: (WakeAlarm) -> WakeAlarm): WakeShelf {
            val set = on(alarm, now)
            val tick = WakeAlarms.tick(shelf(set, handledAt = now), at(monday, 7), manila)
            val snoozed = WakeAlarms.snooze(tick.shelf, tick.ringing, at(monday, 7))
            return WakeAlarms.shelve(AppData(gear = GearData(alarms = listOf(change(set)))), snoozed)
        }
        val settled = after(alarm(days = emptySet())) { WakeAlarms.settle(listOf(it), at(monday, 7), manila).single() }
        assertEquals(1, settled.snoozed.size)
        assertTrue(settled.alarms.isEmpty())
        assertTrue(after(alarm()) { WakeAlarms.turned(it, false, at(monday, 7, 1), manila) }.snoozed.isEmpty())
        assertTrue(after(alarm()) { on(it.copy(time = LocalTime(8, 0)), at(monday, 7, 1)) }.snoozed.isEmpty())
    }

    @Test
    fun theShelfSurvivesARestart() {
        val a = on(alarm(), at(monday, 6))
        val s = WakeAlarms.snooze(shelf(a, handledAt = 5), listOf(WakeRing(ShelvedAlarm(a, Waker("p", 25, 25)), 0)), 10)
        assertEquals(s, WakeShelf.decode(s.encode()))
        assertEquals(WakeShelf(), WakeShelf.decode("not a shelf"))
        assertEquals(WakeShelf(), WakeShelf.decode(null))
    }

    @Test
    fun itGetsLouder() {
        assertEquals(1f, WakeAlarms.loudness(0, 0))
        assertEquals(WakeAlarms.QUIETEST, WakeAlarms.loudness(0, 30))
        assertTrue(WakeAlarms.loudness(10_000, 30) < WakeAlarms.loudness(20_000, 30))
        assertEquals(1f, WakeAlarms.loudness(30_000, 30))
        assertEquals(1f, WakeAlarms.loudness(90_000, 30))
    }

    @Test
    fun alarmsThatRingTogetherShareATitle() {
        fun ring(id: String, name: String) = WakeRing(ShelvedAlarm(alarm(id).copy(name = name)), 0)
        assertEquals("Alarm", WakeAlarms.title(listOf(ring("a", ""))))
        assertEquals("Early shift, Water plants", WakeAlarms.title(listOf(ring("a", "Early shift"), ring("b", ""), ring("c", "Water plants"))))
    }

    @Test
    fun theStoreKeepsTwentyAlarmsInOrder() {
        val store = GameStore(MemoryStorage(), clock = Clock { at(monday, 6) }, zone = manila)
        repeat(WakeAlarms.MAX_ALARMS) { assertTrue(store.alarmSet(alarm("a$it", hour = 23 - it))) }
        assertFalse(store.alarmSet(alarm("more")))
        assertEquals("a19", store.data.gear.alarms.first().id)
        assertTrue(store.alarmSet(store.data.gear.alarms.first().copy(name = "  Early shift  ")))
        assertEquals("Early shift", store.data.gear.alarms.first { it.id == "a19" }.name)
        store.alarmTurn("a19", false)
        assertFalse(store.data.gear.alarms.first { it.id == "a19" }.on)
        store.alarmSkipNext("a3")
        assertEquals(monday, store.data.gear.alarms.first { it.id == "a3" }.skip)
        store.alarmKeepNext("a3")
        assertNull(store.data.gear.alarms.first { it.id == "a3" }.skip)
        store.alarmRemove("a3")
        assertEquals(WakeAlarms.MAX_ALARMS - 1, store.data.gear.alarms.size)
    }
}
