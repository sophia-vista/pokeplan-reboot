package app.pokeplan.ui

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.plan.TaskState
import app.pokeplan.ui.screens.completeRoutineFromHome
import app.pokeplan.ui.screens.homeToday
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Home's Today list (DESIGN_SYSTEM 12F): open tasks and undone routines, each finished where it is listed. */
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
}
