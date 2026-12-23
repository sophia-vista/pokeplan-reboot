package app.pokeplan.ui.plan

import app.pokeplan.plan.TaskList
import kotlin.test.Test
import kotlin.test.assertEquals

class TaskColorsTest {
    @Test
    fun thereIsOneNameForEachListColour() {
        assertEquals(TaskList.COLORS.size, taskColorNames.size)
        assertEquals(taskColorNames.size, taskColorNames.distinct().size, "each name is unique")
    }
}
