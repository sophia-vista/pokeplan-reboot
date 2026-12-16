package app.pokeplan.heal

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** HEAL.md 2.4A to 2.4C: plain facts, enough data or silence, "not logged" never zero, never advice. */
class HealInsightsTest {
    private val today = LocalDate(2026, 12, 3)
    private fun ago(n: Int) = today.minus(DatePeriod(days = n))
    private fun drink(daysAgo: Int, ml: Int) = HydrationEntry("d$daysAgo-$ml", daysAgo.toLong(), ago(daysAgo), ml)
    private fun walk(daysAgo: Int, minutes: Int) = ActivityRecord("a$daysAgo-$minutes", ActivityType.WALK, 0, minutes, ago(daysAgo), createdMillis = 0)
    private fun night(daysAgo: Int, hours: Int) = SleepRecord("s$daysAgo", 0, hours * 3_600_000L, ago(daysAgo))
    private fun weigh(daysAgo: Int, kg: Double, unit: String = "kg") = Measurement("w$daysAgo", MeasureType.WEIGHT, kg, unit, 1_000L - daysAgo, ago(daysAgo))

    private val banned = listOf("good", "bad", "better", "worse", "improved", "on track", "behind", "only", "just", "should", "try", "aim", "healthy", "streak", "score", "missed", "failed", "because", "due to")
    private fun assertPlain(text: String?) {
        assertNotNull(text)
        val lower = text.lowercase()
        banned.forEach { assertFalse(Regex("\\b${Regex.escape(it)}\\b").containsMatchIn(lower), "\"$text\" says \"$it\"") }
    }

    @Test
    fun hydrationNeedsFourLoggedDaysThenNamesTheOnesNotLoggedAndNeverCountsThemAsZero() {
        val three = HealData(hydration = listOf(drink(0, 500), drink(1, 500), drink(2, 500)))
        assertNull(HealInsights.hydration(three, today))
        val withTarget = HealData(
            hydration = listOf(drink(0, 2000), drink(1, 2500), drink(2, 800), drink(3, 2100)),
            settings = HealSettings(hydrationTargetMl = 2000),
        )
        assertEquals("Hydration reached your target on 3 of the last 7 days (3 days not logged)", HealInsights.hydration(withTarget, today))
        val noTarget = HealData(hydration = listOf(drink(0, 1000), drink(1, 2000), drink(2, 1500), drink(3, 1500), drink(3, 100)))
        assertEquals("Drinks averaged 1.5 L over the 4 days you logged in the last 7", HealInsights.hydration(noTarget, today).also { assertPlain(it) })
    }

    @Test
    fun activityComparesTwoWeeksAndNeedsThreeLoggedDaysInEach() {
        val thin = HealData(activities = listOf(walk(0, 30), walk(1, 30), walk(2, 30), walk(8, 20)))
        assertNull(HealInsights.activity(thin, today))
        val both = HealData(activities = listOf(walk(0, 30), walk(1, 40), walk(2, 70), walk(8, 20), walk(9, 30), walk(10, 45)))
        assertEquals("Active time was 140 minutes in the last 7 days and 95 minutes in the 7 before (3 and 3 days logged)", HealInsights.activity(both, today).also { assertPlain(it) })
    }

    @Test
    fun sleepAndStepsStateTheMissingDays() {
        val sleep = HealData(sleep = (0..3).map { night(it, 7) })
        assertEquals("Sleep averaged 7 h 0 min over the last 7 days (3 nights not recorded)", HealInsights.sleep(sleep, today).also { assertPlain(it) })
        assertNull(HealInsights.sleep(HealData(sleep = (0..2).map { night(it, 7) }), today))
        val steps = HealData(steps = (0..4).map { StepsRecord("p$it", ago(it), 6_000 + it * 100, 0) })
        assertEquals("Steps averaged 6,200 a day over the last 7 days (2 days have no reading)", HealInsights.steps(steps, today).also { assertPlain(it) })
    }

    @Test
    fun weightIsAFactInThePlayersUnitWithoutDirectionWords() {
        val kg = HealData(measurements = listOf(weigh(25, 70.0), weigh(20, 69.9), weigh(3, 69.6)))
        assertEquals("Weight is 0.4 kg lower than your first reading in the last 28 days (3 readings)", HealInsights.weight(kg, today).also { assertPlain(it) })
        val same = HealData(measurements = listOf(weigh(25, 70.0), weigh(20, 70.0), weigh(3, 70.0)))
        assertTrue(HealInsights.weight(same, today)!!.startsWith("Weight is the same as"))
        val lbs = HealData(measurements = listOf(weigh(25, 154.0, "lb"), weigh(20, 155.0, "lb"), weigh(3, 156.0, "lb")), settings = HealSettings(weightUnit = "lb"))
        assertEquals("Weight is 2.0 lb higher than your first reading in the last 28 days (3 readings)", HealInsights.weight(lbs, today))
        assertNull(HealInsights.weight(HealData(measurements = listOf(weigh(3, 70.0), weigh(2, 70.0), weigh(1, 70.0))), today), "all in the recent half")
    }

    @Test
    fun anActiveGoalIsASoFarSentenceThatTakesTheLineWhenTheViewHasTooLittleData() {
        val goal = HealGoal("g1", GoalKind.WEEKLY_ACTIVE_MINUTES, 150, ago(30))
        val none = HealData(goals = listOf(goal))
        assertNull(HealInsights.goal(InsightView.ACTIVITY, none, today), "nothing logged this week: silence, not a zero")
        val some = HealData(goals = listOf(goal), activities = listOf(walk(0, 60), walk(1, 35)))
        val line = HealInsights.forView(InsightView.ACTIVITY, some, today)
        assertEquals("Active minutes a week: 95 of 150 so far this week", line.also { assertPlain(it) })
        assertNull(HealInsights.goal(InsightView.SLEEP, some, today), "a goal belongs to its own view")
        val paused = HealData(goals = listOf(goal.copy(status = GoalStatus.PAUSED)), activities = listOf(walk(0, 60)))
        assertNull(HealInsights.goal(InsightView.ACTIVITY, paused, today))
        val water = HealData(goals = listOf(HealGoal("g2", GoalKind.DAILY_HYDRATION, 2000, ago(30))), hydration = listOf(drink(0, 1200)))
        assertEquals("Drinks a day (ml): 1,200 of 2,000 so far today", HealInsights.forView(InsightView.HYDRATION, water, today))
    }

    @Test
    fun aQuietPlaceSaysOnlyThatNothingWasLoggedAndOnlyAfterSomethingWas() {
        val on = HealSettings(showMeasurementsOnToday = true)
        assertNull(HealInsights.forView(InsightView.HYDRATION, HealData(), today), "nothing ever logged: silence")
        val old = HealData(hydration = listOf(drink(10, 500)), settings = on)
        assertEquals("No drink logged for 10 days", HealInsights.forView(InsightView.HYDRATION, old, today))
        assertNull(HealInsights.forView(InsightView.HYDRATION, HealData(hydration = listOf(drink(3, 500))), today))
        val weights = HealData(measurements = listOf(weigh(15, 70.0)), settings = on)
        assertEquals("No weight logged for 15 days", HealInsights.forView(InsightView.WEIGHT, weights, today))
    }

    @Test
    fun theSwitchAndHiddenMetricsAndAnUnchosenWeightKeepInsightsOff() {
        val four = listOf(drink(0, 500), drink(1, 500), drink(2, 500), drink(3, 500))
        assertNotNull(HealInsights.forView(InsightView.HYDRATION, HealData(hydration = four), today))
        assertNull(HealInsights.forView(InsightView.HYDRATION, HealData(hydration = four, settings = HealSettings(showInsights = false)), today))
        assertNull(HealInsights.forView(InsightView.HYDRATION, HealData(hydration = four, settings = HealSettings(todayHidden = setOf(TodayMetric.WATER))), today))
        val weights = HealData(measurements = listOf(weigh(25, 70.0), weigh(20, 70.0), weigh(3, 70.0)))
        assertNull(HealInsights.forView(InsightView.WEIGHT, weights, today), "weight waits for the player to show it on Today")
        assertNotNull(HealInsights.forView(InsightView.WEIGHT, weights.copy(settings = HealSettings(showMeasurementsOnToday = true)), today))
    }

    @Test
    fun anOldSaveWithoutTheSwitchOpensWithInsightsOn() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        assertTrue(json.decodeFromString<HealSettings>("""{"fieldResearch":true}""").showInsights)
    }
}
