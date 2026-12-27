package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AceTournamentTest {
    private val drawn = AceTournament.draw(AceState(seed = 5), 1L)

    private fun win(state: AceState): AceState =
        AceTournament.leave(AceTournament.settle(AceTournament.start(state, emptyList()), true))

    @Test
    fun everyTeamInThePoolHasThreeKnownPokemon() {
        AceFoes.all.forEach { foe -> assertEquals(3, foe.forms.size, foe.id) }
        assertEquals(AceFoes.all.size, AceFoes.all.map { it.id }.toSet().size)
    }

    @Test
    fun aDrawHasSevenDifferentTeams() {
        assertEquals(7, drawn.foes.toSet().size)
        assertEquals(4, AceTournament.matches(drawn).size)
        assertTrue(drawn.running)
    }

    @Test
    fun threeWinsMakeAChampion() {
        val champion = (0 until 3).fold(drawn) { state, _ -> win(state) }
        assertTrue(champion.champion)
        assertEquals(1, champion.titles)
        assertEquals(champion, AceTournament.start(champion, emptyList()))
    }

    @Test
    fun aLossEndsTheTournament() {
        val lost = AceTournament.settle(AceTournament.start(drawn, emptyList()), false)
        assertTrue(lost.out)
        assertEquals(0, lost.titles)
        assertEquals(lost, AceTournament.settle(lost, true))
    }

    @Test
    fun rentalsFillTheTeamToThree() {
        val own = listOf(AceTournament.stock(Dex.defaultForm(162)))
        val team = AceTournament.filled(own, 3)
        assertEquals(3, team.size)
        assertEquals(3, team.map { it.set.num }.toSet().size)
        assertTrue(team.all { it.set.level == AceTournament.LEVEL && it.set.moves.isNotEmpty() })
    }
}
