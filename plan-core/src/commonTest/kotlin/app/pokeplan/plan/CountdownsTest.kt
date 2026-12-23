package app.pokeplan.plan

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CountdownsTest {
    private val today = LocalDate(2026, 12, 23)

    @Test
    fun aRepeatingDateMovesToTheNextOneAndKeepsItsDayOfTheMonth() {
        assertEquals(LocalDate(2027, 12, 1), Countdown("a", "A", LocalDate(2025, 12, 1), everyMonths = 12).next(today))
        assertEquals(LocalDate(2026, 12, 31), Countdown("b", "B", LocalDate(2026, 8, 31), everyMonths = 1).next(today))
        assertEquals(today, Countdown("c", "C", today, everyMonths = 6).next(today))
    }

    @Test
    fun comingSinceAndPastAreKeptApart() {
        val all = listOf(
            Countdown("trip", "Trip", LocalDate(2027, 3, 22)),
            Countdown("xmas", "Christmas", LocalDate(2026, 12, 25), everyMonths = 12),
            Countdown("job", "New job", LocalDate(2026, 5, 24), since = true),
            Countdown("old", "Old exam", LocalDate(2026, 12, 1)),
        )
        assertEquals(listOf("xmas" to 2, "trip" to 89), Countdowns.coming(all, today).map { it.countdown.id to it.days })
        assertEquals(listOf("job" to 213), Countdowns.since(all, today).map { it.countdown.id to it.days })
        assertEquals(listOf("old" to 22), Countdowns.past(all, today).map { it.countdown.id to it.days })
    }

    @Test
    fun theWidgetShowsTheChosenOneElseTheNext() {
        val all = listOf(Countdown("trip", "Trip", LocalDate(2027, 3, 22)), Countdown("xmas", "Christmas", LocalDate(2026, 12, 25)))
        assertEquals("trip", Countdowns.widget(all, "trip", today)?.countdown?.id)
        assertEquals("xmas", Countdowns.widget(all, "gone", today)?.countdown?.id)
        assertEquals(null, Countdowns.widget(emptyList(), null, today))
    }

    @Test
    fun aReminderComesTheChosenDaysAheadAndOnlyOnce() {
        val zone = TimeZone.UTC
        val now = LocalDate(2026, 12, 17).toEpochDays() * 86_400_000L
        val c = Countdown("xmas", "Christmas", LocalDate(2026, 12, 25), everyMonths = 12, remindDays = 7)
        val due = Countdowns.reminders(listOf(c), now, zone).single()
        assertEquals(LocalDate(2026, 12, 25), due.day)
        assertEquals(LocalDate(2026, 12, 18).toEpochDays() * 86_400_000L + 9 * 3_600_000L, due.atMillis)
        assertTrue(Countdowns.reminders(listOf(c), due.atMillis, zone).isEmpty())
        assertTrue(Countdowns.stillWanted(listOf(c), "xmas", due.day))
        assertTrue(Countdowns.reminders(listOf(c.copy(remindDays = null)), now, zone).isEmpty())
    }
}
