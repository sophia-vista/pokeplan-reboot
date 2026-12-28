package app.pokeplan.ui.gear

import app.pokeplan.app.gear.WakeAlarm
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.DayOfWeek.FRIDAY
import kotlinx.datetime.DayOfWeek.MONDAY
import kotlinx.datetime.DayOfWeek.SATURDAY
import kotlinx.datetime.DayOfWeek.SUNDAY
import kotlinx.datetime.DayOfWeek.WEDNESDAY
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AlarmWordsTest {
    private val week = DayOfWeek.entries.toList()
    private val sundayFirst = listOf(SUNDAY) + week.dropLast(1)
    private val today = LocalDate(2027, 1, 5)

    @Test
    fun aRunOfDaysIsSaidAsARun() {
        assertEquals("Mon to Fri", AlarmWords.days(week.take(5).toSet(), week))
        assertEquals("Sat, Sun", AlarmWords.days(setOf(SATURDAY, SUNDAY), week))
        assertEquals("Mon, Wed, Fri", AlarmWords.days(setOf(FRIDAY, MONDAY, WEDNESDAY), week))
        assertEquals("Every day", AlarmWords.days(week.toSet(), week))
        assertEquals("Sun, Sat", AlarmWords.days(setOf(SATURDAY, SUNDAY), sundayFirst), "a week that starts on Sunday")
        assertEquals("Fri to Sun", AlarmWords.days(setOf(FRIDAY, SATURDAY, SUNDAY), week))
    }

    @Test
    fun aRowSaysWhenAndWhy() {
        val once = WakeAlarm("a", LocalTime(15, 45), name = "Pick up laundry", onceOn = LocalDate(2027, 1, 6))
        assertEquals("Pick up laundry, tomorrow only", AlarmWords.whenIt(once, today))
        assertEquals("Today only", AlarmWords.whenIt(once.copy(name = "", onceOn = today), today))
        assertEquals("Once", AlarmWords.whenIt(once.copy(name = "", onceOn = null, on = false), today))
        val daily = WakeAlarm("b", LocalTime(6, 30), days = week.toSet(), skip = LocalDate(2027, 1, 6))
        assertEquals("Every day, skips tomorrow", AlarmWords.whenIt(daily, today, skips = true))
        assertEquals("Every day", AlarmWords.whenIt(daily, today))
        assertEquals("Every day, snoozed until 06:40", AlarmWords.whenIt(daily, today, snoozedUntil = LocalTime(6, 40), skips = true))
    }

    @Test
    fun theWaitIsRoundedUpSoItNeverSaysZeroMinutes() {
        assertEquals("Rings in 1 min", AlarmWords.ringsIn(1_000))
        assertEquals("Rings in 9 h 12 min", AlarmWords.ringsIn((9 * 60 + 12) * 60_000L))
        assertEquals("Rings in 1 day 6 h", AlarmWords.ringsIn(30 * 3_600_000L))
        assertEquals("Rings in 3 days", AlarmWords.ringsIn(3 * 86_400_000L))
        assertEquals("Rings now", AlarmWords.ringsIn(0))
    }

    @Test
    fun theTwoBoxesReadATimeOrNothing() {
        fun read(h: String, m: String, pm: Boolean = false, twelve: Boolean = false) = TypedTime.read(h, m, pm, twelve)
        assertEquals(LocalTime(6, 30), read("6", "30"))
        assertEquals(LocalTime(0, 0), read("0", ""))
        assertEquals(LocalTime(23, 59), read("23", "59"))
        assertNull(read("24", "00")); assertNull(read("6", "60")); assertNull(read("", "30"))
        assertEquals(LocalTime(0, 5), read("12", "05", twelve = true), "midnight")
        assertEquals(LocalTime(12, 5), read("12", "05", pm = true, twelve = true), "noon")
        assertEquals(LocalTime(18, 30), read("6", "30", pm = true, twelve = true))
        assertNull(read("13", "00", twelve = true)); assertNull(read("0", "00", twelve = true))
        for (hour in 0..23) for (twelve in listOf(false, true)) {
            val shown = TypedTime(LocalTime(hour, 7), twelve)
            assertEquals(LocalTime(hour, 7), read(shown.hours, shown.minutes, shown.pm, twelve), "$hour back again")
        }
    }

    @Test
    fun everyClockTabIsATool() {
        assertEquals(listOf("Alarm", "Timer", "Stopwatch", "World"), ClockTab.entries.map { it.label })
        ClockTab.entries.forEach { assertEquals(it, ClockTab.of(it.tool)) }
        assertNull(ClockTab.of(app.pokeplan.core.pokemon.GearTool.UNITS))
    }
}
