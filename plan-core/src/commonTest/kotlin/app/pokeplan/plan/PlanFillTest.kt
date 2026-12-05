package app.pokeplan.plan

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class PlanFillTest {
    private val today = LocalDate(2026, 12, 5)
    private fun task(id: String, planned: LocalDate? = today, estimate: Int? = null, state: TaskState = TaskState.OPEN) =
        Task(id, "Task $id", planned = planned, estimateMinutes = estimate, state = state, createdAtMillis = 0)

    @Test fun openTasksSoonWithoutAnEstimateGetACard() {
        val cards = PlanFill.cards(listOf(task("a"), task("b", estimate = 15), task("c", state = TaskState.DONE), task("d", planned = null), task("e", planned = LocalDate(2026, 12, 30))), today)
        assertEquals(listOf("PLAN:a:estimate"), cards.map { it.id })
        assertEquals(listOf("5", "15", "30", "60", "120"), cards.single().choices.map { it.key })
    }

    @Test fun earliestFirstAndOverdueCounts() {
        val cards = PlanFill.cards(listOf(task("late", LocalDate(2026, 12, 9)), task("past", LocalDate(2026, 12, 1))), today)
        assertEquals(listOf("past", "late"), cards.map { it.id.split(":")[1] })
    }

    @Test fun labels() {
        assertEquals("30 min", PlanFill.minutesLabel(30)); assertEquals("2 h", PlanFill.minutesLabel(120)); assertEquals("1 h 30 min", PlanFill.minutesLabel(90))
    }
}
