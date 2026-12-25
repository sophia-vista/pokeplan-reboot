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

    @Test fun recordsOlderThanTheChartCanReadDoNotChangeIt() {
        val recent = listOf(drink(0, 500), drink(2, 700), drink(9, 300), drink(20, 400))
        val old = (60..200).map { drink(it, 250) }
        for (span in listOf(7, 28, 90)) {
            assertEquals(
                HealTrends.of(TrendView.HYDRATION, HealData(hydration = recent), today, span),
                HealTrends.of(TrendView.HYDRATION, HealData(hydration = recent + old.filter { it.day < ago(span * 2 + 1) }), today, span),
                "span $span",
            )
        }
    }

    @Test fun aWeekWindowKeepsTheChartEvenWhenItsOwnDaysAreEmpty() {
        val data = HealData(hydration = listOf(drink(10, 500), drink(12, 500), drink(14, 500)))
        val week = assertNotNull(HealTrends.of(TrendView.HYDRATION, data, today, 7))
        assertEquals(7, week.days.size)
        assertNull(week.lastIndex, "nothing logged in the last 7 days")
        assertEquals("Nothing logged in these 7 days", week.caption)
        assertEquals(28, assertNotNull(HealTrends.of(TrendView.HYDRATION, data, today)).days.size)
    }

    @Test fun theAxisIsRoundAndColumnsStartAtZero() {
        val drinks = HealData(hydration = listOf(drink(0, 2400), drink(1, 1000), drink(2, 700)))
        val t = assertNotNull(HealTrends.of(TrendView.HYDRATION, drinks, today))
        assertEquals(0.0, t.axisLow)
        assertEquals(2.5, t.axisHigh, "2.4 L rounds up to 2.5")
        assertEquals("Averaged 1.4 L over the 3 days logged", t.caption)
        fun w(d: Int, kg: Double) = Measurement("w$d", MeasureType.WEIGHT, kg, "kg", 1_000L - d, ago(d))
        val line = assertNotNull(HealTrends.of(TrendView.WEIGHT, HealData(measurements = listOf(w(0, 68.0), w(3, 69.0), w(6, 68.5)), settings = HealSettings(showMeasurementsOnToday = true)), today))
        assertTrue(line.axisLow < 68.0 && line.axisHigh > 69.0, "a line spans its own readings with a little room")
    }

    @Test fun aRangeReadsAsLowToHigh() {
        fun v(d: Int, type: VitalType, x: Double) = VitalReading("v$d-$type", type, x, d.toLong(), ago(d))
        val data = HealData(vitals = (0..2).flatMap { listOf(v(it, VitalType.HEART_RATE_LOW, 52.0 + it), v(it, VitalType.HEART_RATE_HIGH, 120.0 + it)) })
        val t = assertNotNull(HealTrends.of(TrendView.HEART, data, today))
        assertEquals("52 to 120 bpm", t.valueLabel(t.values.last()!!))
        assertEquals("Lowest 52 bpm, highest 122 bpm", t.caption)
    }

    @Test fun aHiddenMetricTakesTheChartAway() {
        val drinks = listOf(drink(0, 500), drink(1, 500), drink(2, 500))
        assertNotNull(HealTrends.of(TrendView.HYDRATION, HealData(hydration = drinks), today))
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
        assertEquals(listOf(SleepSpan(0, 6 * 60 + 10)), days[0].spans)
        assertEquals(listOf(SleepSpan(0, 7 * 60), SleepSpan(23 * 60 + 30, 24 * 60)), days[1].spans)
        assertEquals(listOf(SleepSpan(23 * 60, 24 * 60)), days[2].spans)
        assertTrue(days[2 + 0].summary(app.pokeplan.kit.DisplayFormat()).startsWith("asleep 23:00 to 24:00"), days[2].summary(app.pokeplan.kit.DisplayFormat()))
        assertEquals("nothing logged", days.first { it.day == ago(5) }.summary(app.pokeplan.kit.DisplayFormat()))
        assertTrue(days.first { it.day == ago(5) }.spans.isEmpty(), "a day with no sleep is empty, not zero hours")
    }

    @Test fun overlappingNightsAreCountedOnce() {
        val a = night(0, 23 to 0, 6 to 0)
        val b = SleepRecord("dup", at(ago(1), 23, 30), at(today, 7, 0), today)
        val data = HealData(sleep = listOf(a, b, night(1, 23 to 0, 6 to 0), night(2, 23 to 0, 6 to 0)))
        val days = assertNotNull(HealTrends.sleepDays(data, today, utc))
        assertEquals(listOf(SleepSpan(0, 7 * 60)), days[0].spans, "00:00 to 06:00 and 00:00 to 07:00 are one stretch")
        assertEquals(listOf(SleepSpan(23 * 60, 24 * 60)), days[1].spans.takeLast(1))
        val hours = assertNotNull(HealTrends.of(TrendView.SLEEP, data, today)).values.last()!!
        assertEquals(8.0, hours.high, "23:00 to 07:00 once, not 15 hours")
    }

    @Test fun weightOpensOnTwentyEightDaysAndTheRestOnAWeek() {
        assertEquals(28, TrendView.WEIGHT.defaultDays)
        assertEquals(7, TrendView.STEPS.defaultDays)
    }

    @Test fun sleepStripsStaySilentBelowThreeDays() {
        assertNull(HealTrends.sleepDays(HealData(sleep = listOf(night(0, 23 to 0, 6 to 0))), today, utc))
        val three = HealData(sleep = listOf(night(0, 23 to 0, 6 to 0), night(1, 23 to 0, 6 to 0), night(2, 23 to 0, 6 to 0)))
        assertNotNull(HealTrends.sleepDays(three, today, utc))
    }

    private fun weigh(d: Int, kg: Double, source: SourceKind = SourceKind.MANUAL, provenance: Provenance? = null) =
        Measurement("w$d-$kg", MeasureType.WEIGHT, kg, "kg", 1_000L - d, ago(d), source = source, provenance = provenance)

    @Test fun theLongRangeIsNinetyDaysAndKeepsTheChartThatTheMonthDecided() {
        val t = assertNotNull(HealTrends.of(TrendView.HYDRATION, HealData(hydration = listOf(drink(0, 500), drink(1, 500), drink(2, 500))), today, HealTrends.LONG))
        assertEquals(90, t.days.size)
        assertEquals(today, t.days.last())
    }

    @Test fun theComparisonSetsTheWindowAgainstTheDaysJustBeforeItAsFacts() {
        val now = (0..2).map { drink(it, 2000) }
        val then = (7..9).map { drink(it, 1000) }
        val t = assertNotNull(HealTrends.of(TrendView.HYDRATION, HealData(hydration = now + then), today, 7))
        assertEquals("The 7 days before averaged 1.0 L over 3 days logged; now 1.0 L more", t.comparison)
        val none = assertNotNull(HealTrends.of(TrendView.HYDRATION, HealData(hydration = now), today, 7))
        assertNull(none.comparison, "fewer than three logged days before: no comparison, no placeholder")
        val same = assertNotNull(HealTrends.of(TrendView.HYDRATION, HealData(hydration = now + (7..9).map { drink(it, 2000) }), today, 7))
        assertTrue(same.comparison!!.endsWith("now the same"), same.comparison)
        assertTrue(listOf("good", "bad", "better", "worse", "should").none { it in (t.comparison + same.comparison) })
    }

    @Test fun aRangeComparesItsExtremes() {
        fun v(d: Int, type: VitalType, x: Double) = VitalReading("v$d-$type", type, x, d.toLong(), ago(d))
        val data = HealData(vitals = (0..2).flatMap { listOf(v(it, VitalType.HEART_RATE_LOW, 50.0), v(it, VitalType.HEART_RATE_HIGH, 130.0)) } +
            (7..9).flatMap { listOf(v(it, VitalType.HEART_RATE_LOW, 55.0), v(it, VitalType.HEART_RATE_HIGH, 120.0)) })
        assertEquals("The 7 days before: lowest 55 bpm, highest 120 bpm", HealTrends.of(TrendView.HEART, data, today, 7)!!.comparison)
    }

    @Test fun drinksAndSessionsKeepTheirPartsSoAColumnCanShowThem() {
        val t = assertNotNull(HealTrends.of(TrendView.HYDRATION, HealData(hydration = listOf(drink(0, 250), drink(0, 500), drink(1, 300), drink(2, 300))), today))
        assertEquals(listOf(0.25, 0.5), t.values.last()!!.parts)
        assertEquals(0.75, t.values.last()!!.high)
    }

    @Test fun weightGetsASevenDayMovingAverageThatNeedsTwoWeighIns() {
        val data = HealData(measurements = listOf(weigh(0, 70.0), weigh(1, 72.0), weigh(2, 71.0), weigh(20, 80.0)), settings = HealSettings(showMeasurementsOnToday = true))
        val t = assertNotNull(HealTrends.of(TrendView.WEIGHT, data, today))
        val moving = assertNotNull(t.moving)
        assertEquals(t.days.size, moving.size)
        assertEquals(71.0, moving.last()!!, 1e-9, "the mean of the three weigh-ins in the last 7 days")
        assertNull(moving[moving.size - 21], "a lone weigh-in has no average (no made-up line)")
        assertNull(HealTrends.of(TrendView.HYDRATION, HealData(hydration = (0..2).map { drink(it, 500) }), today)!!.moving)
    }

    @Test fun skinTemperatureHasItsOwnAverageAndNeverCallsItABaselineOrCoreTemperature() {
        fun v(d: Int, x: Double) = VitalReading("t$d", VitalType.SKIN_TEMPERATURE, x, d.toLong(), ago(d))
        val t = assertNotNull(HealTrends.of(TrendView.SKIN_TEMPERATURE, HealData(vitals = listOf(v(0, 34.0), v(1, 33.0), v(2, 35.0))), today))
        assertEquals(34.0, t.baseline!!, 1e-9)
        assertEquals("1.0°C above your average for these 28 days", t.versusAverage(t.values[t.values.size - 3]!!.let { TrendDay(it.day, 35.0, 35.0) }))
        assertEquals("level with your average for these 28 days", t.versusAverage(TrendDay(today, 34.0, 34.0)))
        assertTrue("core" !in t.summary.lowercase() && "baseline" !in t.caption.lowercase())
        assertNull(HealTrends.of(TrendView.HEART, HealData(vitals = (0..2).map { VitalReading("h$it", VitalType.HEART_RATE, 60.0, it.toLong(), ago(it)) }), today)!!.baseline)
    }

    @Test fun theSourcesCountWhatWasTypedAndWhatWasImportedInTheWindow() {
        val huawei = Provenance(HealImport.PROVIDER_HUAWEI_SCREEN, "Huawei Health", "x", 1L)
        val mixed = HealData(measurements = listOf(weigh(0, 70.0), weigh(1, 70.5, SourceKind.IMPORTED, huawei), weigh(2, 71.0, SourceKind.IMPORTED, huawei), weigh(40, 75.0)), settings = HealSettings(showMeasurementsOnToday = true))
        val s = assertNotNull(HealTrends.of(TrendView.WEIGHT, mixed, today)).sources
        assertEquals(TrendSources(manual = 1, imported = 2, huawei = 2), s, "the weigh-in 40 days ago is outside the month")
        assertEquals("1 from your entries, 2 imported (2 from Huawei Health)", s.line)
        assertEquals("From your entries", TrendSources(manual = 3).line)
        assertEquals("From Huawei Health, read from its screens", TrendSources(imported = 3, huawei = 3).line)
    }

    @Test fun cyclesAreTheFinishedOnesAndNeedTwo() {
        fun p(d: Int, len: Int?) = PeriodRecord("p$d", ago(d), len)
        assertNull(HealTrends.cycles(HealData(periods = listOf(p(30, 28), p(2, null)))), "one finished cycle is not a chart")
        val c = assertNotNull(HealTrends.cycles(HealData(periods = listOf(p(90, 30), p(60, 28), p(32, 29), p(3, null)))))
        assertEquals(listOf(30, 28, 29), c.map { it.days }, "oldest first, the running cycle left out")
        assertEquals("3 finished cycles: 28 to 30 days, averaging 29", HealTrends.cycleCaption(c))
    }

    private fun body(d: Int, type: MeasureType, x: Double, unit: String, label: String = "") =
        Measurement("b$d-$type-$x-$label", type, x, unit, 1_000L - d, ago(d), label = label)

    @Test fun everyMeasureTypeHasItsOwnSeriesInTheUnitOfItsLatestReading() {
        val data = HealData(measurements = listOf(
            body(0, MeasureType.WAIST, 30.0, "in"), body(2, MeasureType.WAIST, 76.2, "cm"), body(4, MeasureType.WAIST, 31.0, "in"),
            body(0, MeasureType.HIP, 90.0, "cm"), body(1, MeasureType.HIP, 91.0, "cm"),
            body(0, MeasureType.BODY_FAT, 22.0, "%"), body(1, MeasureType.BODY_FAT, 23.0, "%"), body(3, MeasureType.BODY_FAT, 24.0, "%"),
        ))
        val waist = HealTrends.measures(MeasureType.WAIST, data, today).single()
        assertEquals("in", waist.unit)
        assertEquals("Waist", waist.name)
        assertEquals(TrendKind.LINE, waist.view.kind)
        assertEquals(3, waist.logged.size)
        assertEquals(30.0, waist.values[waist.values.size - 3]!!.high, 1e-9)
        assertEquals(TrendSources(manual = 3), waist.sources)
        assertTrue(waist.summary.startsWith("Waist, last 28 days"), waist.summary)
        val fat = HealTrends.measures(MeasureType.BODY_FAT, data, today, 7).single()
        assertEquals(7, fat.days.size)
        assertEquals("22.0%", fat.valueLabel(fat.values.last()!!))
        assertEquals(emptyList(), HealTrends.measures(MeasureType.HIP, data, today), "two days are not a chart")
    }

    @Test fun differentLabelsAndUnitsThatDoNotConvertAreNeverOneLine() {
        val data = HealData(measurements = (0..2).flatMap {
            listOf(
                body(it, MeasureType.OTHER, 40.0 + it, "", "Neck"),
                body(it + 1, MeasureType.OTHER, 10.0 + it, "", "Wrist"),
                body(it + 4, MeasureType.OTHER, 100.0 + it, "mmHg", "neck "),
            )
        })
        val series = HealTrends.measures(MeasureType.OTHER, data, today)
        assertEquals(listOf("Neck" to "", "neck" to "mmHg", "Wrist" to ""), series.map { it.name to it.unit })
        assertEquals(listOf(42.0, 102.0, 12.0), series.map { it.highest })
    }

    @Test fun theWeightSeriesIsTheWeightChart() {
        val data = HealData(measurements = listOf(weigh(0, 70.0), weigh(1, 70.5), weigh(2, 71.0)), settings = HealSettings(showMeasurementsOnToday = true))
        assertEquals(listOf(HealTrends.of(TrendView.WEIGHT, data, today)), HealTrends.measures(MeasureType.WEIGHT, data, today))
    }
}
