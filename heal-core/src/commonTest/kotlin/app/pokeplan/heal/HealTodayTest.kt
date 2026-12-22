package app.pokeplan.heal

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** HEAL.md 2.2A: which metrics show on Today, the state of each, and what repeat-last offers. */
class HealTodayTest {
    private val today = LocalDate(2026, 11, 29)

    private fun drink(day: LocalDate, ml: Int, at: Long) = HydrationEntry("d$at", at, day, ml)
    private fun weight(day: LocalDate, value: Double, at: Long) = Measurement("w$at", MeasureType.WEIGHT, value, "kg", at, day)

    private fun lines(data: HealData) = HealRules.todayLines(data, today).associateBy { it.metric }

    @Test
    fun aFreshSaveShowsActivityWaterAndSleepAsNotLoggedAndNeverAsZero() {
        val shown = lines(HealData())
        assertEquals(setOf(TodayMetric.ACTIVITY, TodayMetric.WATER, TodayMetric.SLEEP), shown.keys)
        assertEquals("Not logged today", shown.getValue(TodayMetric.ACTIVITY).text)
        assertEquals("Not logged today", shown.getValue(TodayMetric.WATER).text)
        assertEquals("Not logged", shown.getValue(TodayMetric.SLEEP).text)
        assertTrue(shown.values.all { it.state == TodayState.NOT_LOGGED && "0" !in it.text })
    }

    @Test
    fun aWeightIsHiddenUntilTheOldSwitchIsOnAndStaleWhenNotFromToday() {
        val old = LocalDate(2026, 11, 26)
        val data = HealData(measurements = listOf(weight(old, 68.4, 1)))
        assertFalse(TodayMetric.WEIGHT in lines(data))
        val on = data.copy(settings = data.settings.copy(showMeasurementsOnToday = true))
        val line = lines(on).getValue(TodayMetric.WEIGHT)
        assertEquals("68.4 kg, 3 days ago", line.text)
        assertEquals(TodayState.STALE, line.state)
        val fresh = on.copy(measurements = listOf(weight(today, 68.0, 2)))
        assertEquals(TodayState.VALUE, lines(fresh).getValue(TodayMetric.WEIGHT).state)
        val none = HealData(settings = HealSettings(showMeasurementsOnToday = true))
        assertEquals("Not logged", lines(none).getValue(TodayMetric.WEIGHT).text)
    }

    @Test
    fun aTurnedOffLineIsLeftOutAndTheOthersStay() {
        val data = HealData(settings = HealSettings(todayHidden = setOf(TodayMetric.WATER, TodayMetric.SLEEP)))
        assertEquals(setOf(TodayMetric.ACTIVITY), lines(data).keys)
        assertFalse(HealRules.onToday(data.settings, TodayMetric.WATER))
        assertTrue(HealRules.todayLines(HealData(settings = HealSettings(todayHidden = TodayMetric.entries.toSet())), today).isEmpty())
    }

    @Test
    fun medicationsAppearOnlyOnceOneExistsAndAGenuineZeroIsShownAsOne() {
        assertNull(lines(HealData())[TodayMetric.MEDICATIONS])
        val med = Medication("m", "Vitamin D", times = listOf(kotlinx.datetime.LocalTime(8, 0)), startDay = LocalDate(2026, 11, 1))
        val line = lines(HealData(medications = listOf(med))).getValue(TodayMetric.MEDICATIONS)
        assertEquals("0 of 1 taken", line.text)
        val stopped = med.copy(status = MedicationStatus.STOPPED)
        assertEquals("None due today", lines(HealData(medications = listOf(stopped))).getValue(TodayMetric.MEDICATIONS).text)
    }

    @Test
    fun aValueShowsAsTheValueAndAnOldNightSaysHowOldItIs() {
        val night = SleepRecord("s", 0, 7 * 3_600_000L + 2 * 60_000L, LocalDate(2026, 11, 25))
        val line = lines(HealData(sleep = listOf(night))).getValue(TodayMetric.SLEEP)
        assertEquals("7 h 02 min, 4 days ago", line.text)
        assertEquals(TodayState.STALE, line.state)
        val last = night.copy(day = LocalDate(2026, 11, 28))
        assertEquals("7 h 02 min", lines(HealData(sleep = listOf(last))).getValue(TodayMetric.SLEEP).text)
    }

    @Test
    fun repeatOffersTheNewestRecordAndNeverASecondWeightOnTheSameDay() {
        val data = HealData(
            hydration = listOf(drink(today, 250, 5), drink(today, 500, 9), drink(today, 330, 7)),
            measurements = listOf(weight(LocalDate(2026, 11, 20), 70.0, 1), weight(LocalDate(2026, 11, 27), 69.0, 2)),
        )
        assertEquals(500, HealRules.lastDrink(data)?.ml)
        assertEquals(69.0, HealRules.lastWeightToRepeat(data, today)?.value)
        assertNull(HealRules.lastWeightToRepeat(data.copy(measurements = data.measurements + weight(today, 68.0, 3)), today))
        assertNull(HealRules.lastActivity(HealData()))
    }

    @Test
    fun theWaterKeyAddsTheNewestDrinkAndAGlassBeforeThat() {
        assertEquals(250, HealRules.nextDrinkMl(HealData()))
        val data = HealData(hydration = listOf(drink(today, 500, 10), drink(today, 330, 20)))
        assertEquals(330, HealRules.nextDrinkMl(data))
    }

    @Test
    fun theMedicationKeyTakesTheEarliestDoseStillOpen() {
        val eight = kotlinx.datetime.LocalTime(8, 0)
        val twenty = kotlinx.datetime.LocalTime(20, 0)
        val m = Medication("m", "Test", times = listOf(eight, twenty), startDay = today)
        val data = HealData(medications = listOf(m))
        assertEquals(eight, HealRules.nextDueDose(data, today)?.second)
        val taken = data.copy(doses = listOf(MedicationDose("d", "m", today, eight, DoseStatus.TAKEN, 1)))
        assertEquals(twenty, HealRules.nextDueDose(taken, today)?.second)
        assertNull(HealRules.nextDueDose(HealData(), today))
    }

    @Test
    fun aCycleGetsItsLengthOnceTheNextStartsAndOnlyWithinTheAcceptedRange() {
        fun start(ago: Int, id: String = "p$ago", length: Int? = null) = PeriodRecord(id, LocalDate.fromEpochDays(today.toEpochDays() - ago), length)
        val starts = HealRules.cycleStarts(listOf(start(0), start(29), start(200), start(29, "again"), start(60, length = 30)))
        // 200 days ago to 60 days ago is no cycle; the provider's own 30 stays; 29 is worked out; the running one has none.
        assertEquals(listOf(null, 30, 29, null), starts.map { it.cycleDays })
        assertEquals(1, HealRules.cycleDay(listOf(start(0)), today))
        assertEquals(30, HealRules.cycleDay(listOf(start(29), start(60)), today))
        assertNull(HealRules.cycleDay(emptyList(), today))
    }
}
