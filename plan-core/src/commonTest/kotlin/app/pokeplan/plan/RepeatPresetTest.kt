package app.pokeplan.plan

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class RepeatPresetTest {
    private val tue = LocalDate(2026, 11, 24)

    @Test fun aWeeklyRepeatWithNoDayKeepsTheStartsWeekdayAndSavingAgainChangesNothing() {
        val once = RepeatPresets.saved(emptyList(), Repeat.Weekly(), tue, "a")
        assertEquals(Repeat.Weekly(days = setOf(DayOfWeek.TUESDAY)), once.single().repeat)
        assertEquals(once, RepeatPresets.saved(once, Repeat.Weekly(days = setOf(DayOfWeek.TUESDAY)), LocalDate(2026, 11, 25), "b"))
        assertNotNull(RepeatPresets.matching(once, Repeat.Weekly(), tue))
        assertNull(RepeatPresets.matching(once, Repeat.Weekly(), LocalDate(2026, 11, 25)))
    }

    @Test fun thereAreAtMostTwelve() {
        var all = emptyList<RepeatPreset>()
        (1..20).forEach { all = RepeatPresets.saved(all, Repeat.Daily(it), tue, "id$it") }
        assertEquals(RepeatPresets.MAX, all.size)
    }

    @Test fun keysReadTheRepeatInWords() {
        assertEquals("weekly on Mon, Thu", RepeatPresets.label(Repeat.Weekly(days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY))))
        assertEquals("weekly on Fri", RepeatPresets.label(Repeat.Weekly(days = setOf(DayOfWeek.FRIDAY))))
        assertEquals("every 2 weeks on Fri", RepeatPresets.label(Repeat.Weekly(2, setOf(DayOfWeek.FRIDAY))))
        assertEquals("monthly on the 30th", RepeatPresets.label(Repeat.Monthly(rule = MonthlyRule.DayOfMonth(30))))
        assertEquals("every 3 months on the last day", RepeatPresets.label(Repeat.Monthly(3, MonthlyRule.LastDay)))
        assertEquals("monthly on the 2nd Tue", RepeatPresets.label(Repeat.Monthly(rule = MonthlyRule.NthWeekday(2, DayOfWeek.TUESDAY))))
        assertEquals("monthly on the 11th", RepeatPresets.label(Repeat.Monthly(rule = MonthlyRule.DayOfMonth(11))))
    }

    @Test fun aPresetSurvivesTheSave() {
        val p = RepeatPreset("x", Repeat.Monthly(2, MonthlyRule.DayOfMonth(31)))
        assertEquals(p, Json.decodeFromString(RepeatPreset.serializer(), Json.encodeToString(RepeatPreset.serializer(), p)))
    }
}
