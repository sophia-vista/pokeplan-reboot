package app.pokeplan.ui

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.base.ChoreState
import app.pokeplan.base.DueState
import app.pokeplan.ui.screens.baseStep
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.plan.TaskState
import app.pokeplan.ui.screens.completeRoutineFromHome
import app.pokeplan.ui.screens.homeToday
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import app.pokeplan.app.plan.addTask

class HomeTodayTest {
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }

    @Test
    fun aTaskAndARoutineTickOffTheTodayList() {
        val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25) }
        val task = store.addTask("Reply to mail", planned = store.today)
        val model = AppModel(store)
        val routine = model.care.addRoutine("Stretch")
        fun ids() = homeToday(model, emptyList()).mapNotNull { it.id }
        assertTrue(task.id in ids() && routine.id in ids())

        model.completeTask(task.id)
        completeRoutineFromHome(model, routine.id, routine.title)

        assertEquals(TaskState.DONE, store.data.tasks.first { it.id == task.id }.state)
        assertTrue(task.id !in ids() && routine.id !in ids())
    }

    @Test
    fun theBlocksHiddenFromHomeStayHiddenAfterARestart() {
        val storage = MemoryStorage()
        GameStore(storage, clock).also { it.start("Sophia", 25); it.changeSettings { s -> s.copy(hiddenHomeBlocks = setOf("RECENT")) } }
        assertEquals(setOf("RECENT"), GameStore(storage, clock).data.settings.hiddenHomeBlocks)
    }

    @Test
    fun upkeepDueSoonIsNotCountedAsDue() {
        assertEquals(2 to "1 chore due", baseStep(listOf(ChoreState.DUE), listOf(DueState.SOON, DueState.SOON)))
        assertEquals(2 to "2 upkeep due soon", baseStep(emptyList(), listOf(DueState.SOON, DueState.SOON)))
        assertEquals(3 to "1 upkeep overdue", baseStep(emptyList(), listOf(DueState.OVERDUE, DueState.SOON)))
    }
}
