package app.pokeplan.heal

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** HEAL.md 2.4D: a trend chart needs three logged days, leaves a missing day empty (never zero), and follows the Insights switch; sleep is a strip per calendar day. */
class HealTrendsTest {
    private val utc = TimeZone.UTC
    private val today = LocalDate(2026, 12, 8)
    private fun ago(n: Int) = today.minus(DatePeriod(days = n))
    private fun drink(daysAgo: Int, ml: Int) = HydrationEntry("d$daysAgo-$ml", daysAgo.toLong(), ago(daysAgo), ml)
    private fun at(day: LocalDate, h: Int, m: Int = 0) = LocalDateTime(day.year, day.monthNumber, day.dayOfMonth, h, m).toInstant(utc).toEpochMilliseconds()
    private fun night(wakeDaysAgo: Int, from: Pair<Int, Int>, to: Pair<Int, Int>, crosses: Boolean = true) =
        SleepRecord("s$wakeDaysAgo-${from.first}", at(if (crosses) ago(wakeDaysAgo + 1) else ago(wakeDaysAgo), from.first, from.second), at(ago(wakeDaysAgo), to.first, to.second), ago(wakeDaysAgo))

    @Test fun aChartNeedsThreeLoggedDaysAndLeavesTheOthersEmptyNotZero() {
        assertNull(HealTrends.of(TrendView.HYDRATION, HealData(hydration = listOf(drink(0, 500), drink(1, 500))), today))
        val trend = assertNotNull(HealTrends.of(TrendView.HYDRATION, HealData(hydration = listOf(drink(0, 1500), drink(0, 500), drink(2, 1000), drink(5, 250))), today))
        assertEquals(HealTrends.WINDOW, trend.days.size)
        assertEquals(today, trend.days.last())
        assertEquals(2.0, trend.values.last()!!.high, "a day's drinks add up, in litres")
        assertNull(trend.values[trend.values.size - 2], "yesterday has nothing logged: empty, not zero")
        assertEquals(3, trend.logged.size)
        assertEquals(0.25, trend.lowest)
        assertTrue("3 logged" in trend.summary && "good" !in trend.summary, trend.summary)
    }

    @Test fun theInsightsSwitchAndAHiddenMetricTakeTheChartAway() {
        val drinks = listOf(drink(0, 500), drink(1, 500), drink(2, 500))
        assertNotNull(HealTrends.of(TrendView.HYDRATION, HealData(hydration = drinks), today))
        assertNull(HealTrends.of(TrendView.HYDRATION, HealData(hydration = drinks, settings = HealSettings(showInsights = false)), today))
        assertNull(HealTrends.of(TrendView.HYDRATION, HealData(hydration = drinks, settings = HealSettings(todayHidden = setOf(TodayMetric.WATER))), today))
    }

    @Test fun aReadingRangeKeepsTheDaysLowestAndHighest() {
        fun hr(daysAgo: Int, type: VitalType, v: Double) = VitalReading("v$daysAgo-$type", type, v, daysAgo.toLong(), ago(daysAgo))
        val data = HealData(vitals = listOf(
            hr(0, VitalType.HEART_RATE_LOW, 52.0), hr(0, VitalType.HEART_RATE_HIGH, 131.0),
            hr(1, VitalType.HEART_RATE, 70.0), hr(2, VitalType.HEART_RATE_LOW, 55.0), hr(2, VitalType.HEART_RATE_HIGH, 120.0),
            hr(3, VitalType.RESTING_HEART_RATE, 48.0),
        ))
        val trend = assertNotNull(HealTrends.of(TrendView.HEART, data, today))
        assertEquals(3, trend.logged.size, "a resting-only day is not a range")
        assertEquals(52.0, trend.values.last()!!.low)
        assertEquals(131.0, trend.values.last()!!.high)
    }

    @Test fun sleepIsAStripPerCalendarDayAndANightThatCrossesMidnightShowsOnBothDays() {
        val data = HealData(sleep = listOf(night(0, 23 to 30, 6 to 10), night(1, 23 to 0, 7 to 0), night(3, 22 to 45, 5 to 30)))
        val days = assertNotNull(HealTrends.sleepDays(data, today, utc))
        assertEquals(7, days.size)
        assertEquals(today, days.first().day, "newest first")
        // Last night (11:30 pm to 6:10 am): its morning is today, its evening is yesterday; yesterday's own morning is the night before.
        assertEquals(listOf(SleepSpan(0, 6 * 60 + 10)), days[0].spans)
        assertEquals(listOf(SleepSpan(0, 7 * 60), SleepSpan(23 * 60 + 30, 24 * 60)), days[1].spans)
        assertEquals(listOf(SleepSpan(23 * 60, 24 * 60)), days[2].spans)
        assertTrue(days[2 + 0].summary.startsWith("asleep 23:00 to 24:00"), days[2].summary)
        assertEquals("nothing logged", days.first { it.day == ago(5) }.summary)
        assertTrue(days.first { it.day == ago(5) }.spans.isEmpty(), "a day with no sleep is empty, not zero hours")
    }

    @Test fun sleepStripsStaySilentBelowThreeDaysAndWhenHidden() {
        assertNull(HealTrends.sleepDays(HealData(sleep = listOf(night(0, 23 to 0, 6 to 0))), today, utc))
        val three = HealData(sleep = listOf(night(0, 23 to 0, 6 to 0), night(1, 23 to 0, 6 to 0), night(2, 23 to 0, 6 to 0)))
        assertNotNull(HealTrends.sleepDays(three, today, utc))
        assertNull(HealTrends.sleepDays(three.copy(settings = HealSettings(showInsights = false)), today, utc))
    }
}
