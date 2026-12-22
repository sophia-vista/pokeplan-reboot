package app.pokeplan.plan

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class GoalExportTest {
    @Test
    fun everySavedGoalBecomesAHeadingWithItsStepsTicked() {
        val goals = listOf(
            Goal("a", "Learn guitar", LocalDate(2027, 1, 5), listOf(Milestone("m", "First chord", 0, doneAtMillis = 5), Milestone("n", "Second", 0)), createdAtMillis = 0),
            Goal("b", "Run", createdAtMillis = 0),
        )
        assertEquals("## Learn guitar\nTarget: 2027-01-05\n- [x] First chord\n- [ ] Second\n\n## Run", GoalExport.noteBody(goals))
    }
}
