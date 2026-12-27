package app.pokeplan.ui

import app.pokeplan.ui.world.ShowdownEngine
import app.pokeplan.world.AceFoes
import app.pokeplan.world.AceRequest
import app.pokeplan.world.AceState
import app.pokeplan.world.AceTournament
import app.pokeplan.world.AceView
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class AceEngineTest {
    private val drawn = AceTournament.draw(AceState(seed = 7), 1L)
    private val fighting = AceTournament.start(drawn, emptyList())

    private suspend fun ask(choices: List<String>, state: AceState = fighting): AceView =
        AceTournament.run(ShowdownEngine, AceTournament.request(state, choices)!!)

    private fun next(view: AceView, tera: Boolean): String =
        if (view.mustSwitch) "switch ${view.mine.first { !it.active && !it.fainted }.order}" else "move 1" + if (tera && view.canTera) " terastallize" else ""

    @Test
    fun aBattleRunsToTheEndAndReplaysTheSame() = runBlocking {
        val choices = mutableListOf<String>()
        var view = ask(choices)
        assertNull(view.error)
        assertEquals(3, view.mine.size)
        assertEquals(3, view.foe.size)
        assertTrue(view.canTera)
        while (!view.over && choices.size < 200) {
            choices += next(view, choices.isEmpty())
            view = ask(choices)
            assertNull(view.error)
            assertTrue(view.accepted, "refused ${choices.last()}")
        }
        assertTrue(view.over)
        ShowdownEngine.release()
        val again = ask(choices)
        assertEquals(view.copy(told = emptyList()), again.copy(told = emptyList()))
    }

    @Test
    fun aChoiceTheRulesRefuseIsNotAccepted() = runBlocking {
        assertEquals(false, ask(listOf("switch 1")).accepted)
        assertTrue(ask(emptyList()).accepted)
    }

    @Test
    fun everyTeamInThePoolStartsABattle() = runBlocking {
        val mine = fighting.battle!!.team.map { it.set }
        AceFoes.all.forEach { foe ->
            val sets = foe.forms.map { AceTournament.stock(it).set }
            val view = AceTournament.run(ShowdownEngine, AceRequest(foe.id, 1, 0, mine, sets, emptyList()))
            assertNull(view.error, foe.id)
            assertEquals(3, view.foe.size, foe.id)
        }
    }
}
