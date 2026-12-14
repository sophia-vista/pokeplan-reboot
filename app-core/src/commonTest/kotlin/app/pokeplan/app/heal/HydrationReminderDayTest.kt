package app.pokeplan.app.heal

import app.pokeplan.heal.HealData
import app.pokeplan.heal.HealSettings
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HydrationReminderDayTest {
    private val at = LocalTime(21, 0)
    private val heal = HealData(settings = HealSettings(hydrationReminders = listOf(at)))
    private val today = LocalDate(2026, 12, 12)

    @Test
    fun lastNightsHydrationReminderHeldByQuietHoursIsNotWantedThisMorning() {
        assertFalse(HealReminders.stillWanted(heal, at, LocalDate(2026, 12, 11), today))
        assertTrue(HealReminders.stillWanted(heal, at, today, today))
    }
}
