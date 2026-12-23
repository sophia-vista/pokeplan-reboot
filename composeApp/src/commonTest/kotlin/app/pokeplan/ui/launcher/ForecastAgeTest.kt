package app.pokeplan.ui.launcher

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

class ForecastAgeTest {
    private val today = LocalDate(2026, 12, 23)

    @Test
    fun aDayIsNamedByItsDateNotItsPlaceInTheList() {
        assertEquals("Yesterday", forecastDayLabel("2026-12-22", today))
        assertEquals("Today", forecastDayLabel("2026-12-23", today))
        assertEquals("Thu", forecastDayLabel("2026-12-24", today))
        assertEquals("soon", forecastDayLabel("soon", today))
    }

    @Test
    fun anOldForecastSaysWhichDayItWasFetched() {
        fun updated(day: Int) = forecastUpdated(LocalDateTime(2026, 12, day, 14, 5), today, { "14:05" }, { "${it.day} Dec" })
        assertEquals("Updated 14:05", updated(23))
        assertEquals("Updated yesterday 14:05", updated(22))
        assertEquals("Updated 20 Dec", updated(20))
    }
}
