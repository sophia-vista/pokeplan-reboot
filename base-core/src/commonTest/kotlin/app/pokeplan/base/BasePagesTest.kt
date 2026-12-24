package app.pokeplan.base

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class BasePagesTest {
    private val today = LocalDate(2026, 12, 22)

    @Test
    fun theBarFillsFromTheStartToTheDueDayAndStaysFull() {
        val from = LocalDate(2026, 12, 18)
        val due = LocalDate(2026, 12, 28)
        assertEquals(0f, BaseRules.dueFraction(from, due, from))
        assertEquals(0.4f, BaseRules.dueFraction(from, due, today))
        assertEquals(1f, BaseRules.dueFraction(from, due, due))
        assertEquals(1f, BaseRules.dueFraction(from, due, LocalDate(2027, 1, 5)))
        assertEquals(1f, BaseRules.dueFraction(today, today, today))
    }

    @Test
    fun choresAndUpkeepShareOneListByAreaWithEverywhereLast() {
        val data = BaseData(
            areas = listOf(BaseArea("k", "Kitchen")),
            chores = listOf(
                Chore("c1", "Take out the bins", firstDue = today),
                Chore("c2", "Wash the dishes", areaId = "k", firstDue = today),
                Chore("c3", "Paused", areaId = "k", status = RecordStatus.PAUSED),
            ),
            assets = listOf(Asset("a1", "Fridge", areaId = "k")),
            schedules = listOf(MaintenanceSchedule("m1", "Clean the filter", assetId = "a1", firstDue = LocalDate(2026, 12, 20), nextDue = LocalDate(2026, 12, 20))),
        )
        assertEquals(
            listOf("Kitchen" to listOf("Clean the filter", "Wash the dishes"), "Everywhere" to listOf("Take out the bins")),
            BaseRules.choresPage(data, today, kotlinx.datetime.DayOfWeek.MONDAY).map { (area, rows) -> area to rows.map { it.title } },
        )
    }

    @Test
    fun anIngredientLineSplitsIntoItsAmountAndTheThing() {
        assertEquals("1 1/2 cups" to "rice", RecipeRules.splitAmount("1 1/2 cups rice"))
        assertEquals("1 kg" to "chicken", RecipeRules.splitAmount("1 kg chicken"))
        assertEquals("3" to "bay leaves", RecipeRules.splitAmount("3 bay leaves"))
        assertEquals("" to "salt to taste", RecipeRules.splitAmount("salt to taste"))
    }

    @Test
    fun aCookingTimerTakesTheMinutesAStepNames() {
        assertEquals(20, RecipeRules.stepMinutes("Simmer for 20 minutes."))
        assertEquals(45, RecipeRules.stepMinutes("Bake 45 min at 180"))
        assertEquals(5, RecipeRules.stepMinutes("Chop 2 onions"))
        assertEquals(5, RecipeRules.stepMinutes("Add 200 ml of milk"))
    }
}
