package app.pokeplan.widgets

import app.pokeplan.app.plan.addTask
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import app.pokeplan.AndroidTestBase
import app.pokeplan.app.GameStore
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import app.pokeplan.baseStore
import app.pokeplan.careStore
import app.pokeplan.widgetStore
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class TodayListTest : AndroidTestBase() {
    private fun seed(): GameStore {
        val game = widgetStore(context)
        game.addTask("Pay rent", planned = game.today)
        careStore(context, game).addRoutine("Stretch")
        baseStore(context, game).addChore("Wash the dishes", Recurrence(RepeatKind.DAILY))
        return game
    }

    private fun list() = todayList(context, widgetStore(context))

    private fun titles() = list().rows.map { it.title }.toSet()

    @Test fun listsTasksRoutinesAndChoresDueToday() {
        seed()
        val list = list()
        assertEquals(setOf("Pay rent", "Stretch", "Wash the dishes"), list.rows.map { it.title }.toSet())
        assertEquals(0, list.done)
        assertEquals(3, list.total)
        assertTrue(list.plan)
    }

    @Test fun hiddenAndLockedModulesAreLeftOut() {
        val game = seed()
        game.changeSettings { it.copy(hiddenModules = setOf("PLAN")) }
        assertEquals(setOf("Stretch", "Wash the dishes"), titles())
        assertFalse(list().plan)
        assertEquals(2, list().total)

        widgetStore(context).changeSettings { it.copy(hiddenModules = setOf("CARE"), lockedModules = setOf("BASE")) }
        assertEquals(setOf("Pay rent"), titles())
        assertEquals(1, list().total)
    }

    @Test fun aRoutineAndAChoreTickedOnTheWidgetAreDoneOnceAndCounted() {
        seed()
        val rows = list().rows
        val routine = rows.single { it.kind == TODAY_ROUTINE }
        val chore = rows.single { it.kind == TODAY_CHORE }
        repeat(2) {
            runBlocking {
                CompleteRoutineAction().onAction(context, object : GlanceId {}, actionParametersOf(ActionParameters.Key<String>("routineId") to routine.id))
                FinishChoreAction().onAction(context, object : GlanceId {}, actionParametersOf(DueWorkKey to chore.id))
            }
        }

        processDeath()
        val after = list()
        assertEquals(listOf("Pay rent"), after.rows.map { it.title })
        assertEquals(2, after.done)
        assertEquals(3, after.total)
        assertEquals(1, baseStore(context).data.entries.size)
        assertEquals(1, careStore(context).data.routines.single().completions.size)
    }
}
