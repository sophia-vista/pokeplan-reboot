package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HitStrengthTest {
    @Test
    fun aDuelKnowsHowStrongTheBestMoveIs() {
        val gyarados = Dex.defaultForm(130)
        assertTrue(MaisonBattle.strength(Dex.defaultForm(25), gyarados) > 1.0)
        val duel = MaisonDuel(MaisonChallenger.GENTLEMAN, 1, listOf(MaisonMon(gyarados.identifier)))
        assertEquals(MaisonBattle.strength(gyarados, MaisonChallenge.foeForm(duel)), MaisonChallenge.strength(duel))
    }

    @Test
    fun everyStadiumRoundSaysHowStrongTheHitWas() {
        val rounds = (0 until 40L).mapNotNull { seed -> Stadium.fight(StadiumCareer(seed = seed, badges = (seed % 8).toInt(), battle = StadiumBattle())) }.flatMap { it.rounds }
        assertTrue(rounds.size > 40)
        assertTrue(rounds.all { it.strength > 0.0 })
        assertTrue(rounds.map { it.strength }.toSet().size > 1)
    }
}
