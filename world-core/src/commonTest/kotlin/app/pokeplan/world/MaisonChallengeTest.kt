package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MaisonChallengeTest {
    private val fresh = Maison.start(11, 1_000_000_000L)

    private fun play(state: MaisonState, choose: (MaisonDuel) -> DuelAction): MaisonState {
        var out = state
        repeat(80) {
            val duel = out.duel ?: return out
            if (duel.over) return out
            out = MaisonChallenge.act(out, choose(duel))
        }
        return out
    }

    private fun wins(choose: (MaisonDuel) -> DuelAction): List<Int> = MaisonChallenger.entries.map { challenger ->
        (0 until 100).count { n ->
            val state = MaisonChallenge.start(fresh.copy(seed = 100L + n, duelWins = challenger.ordinal), true)
            play(state, choose).duel!!.won
        }
    }

    private val reading: (MaisonDuel) -> DuelAction = { if (it.shown == DuelIntent.BIG) DuelAction.GUARD else DuelAction.ATTACK }

    @Test
    fun readingTheTellsWinsFarMoreThanOnlyAttacking() {
        val read = wins(reading)
        val blind = wins { DuelAction.ATTACK }
        println("reading $read blind $blind")
        assertTrue(read.sum() >= blind.sum() + 100, "reading $read blind $blind")
        assertTrue(read.all { it >= 35 }, "reading $read")
    }

    @Test
    fun aWinSpendsAPassAndALossOrPracticeKeepsIt() {
        val start = MaisonChallenge.start(fresh, false)
        val done = (0 until 200).asSequence().map { play(MaisonChallenge.start(fresh.copy(seed = 100L + it), false), reading) }
        val won = done.first { it.duel!!.won }
        assertEquals(0, won.passes)
        assertEquals(1, won.duelWins)
        val lost = (0 until 200).asSequence().map { play(MaisonChallenge.start(fresh.copy(seed = 100L + it), false)) { DuelAction.GUARD } }.first { it.duel!!.lost }
        assertEquals(1, lost.passes)
        assertEquals(1, start.passes)
        assertEquals(null, MaisonChallenge.start(fresh.copy(passes = 0), false).duel)
        assertTrue(MaisonChallenge.start(fresh.copy(passes = 0), true).duel!!.practice)
    }

    @Test
    fun passesRefillEveryEightHoursUpToThreeAndNeverFromAClockSetBack() {
        val spent = fresh.copy(passes = 0)
        assertEquals(1, Maison.settle(spent, spent.at + MaisonChallenge.PASS_MILLIS).passes)
        assertEquals(3, Maison.settle(spent, spent.at + 10 * MaisonChallenge.PASS_MILLIS).passes)
        assertEquals(0, Maison.settle(spent, spent.at - 100 * MaisonChallenge.PASS_MILLIS).passes)
    }

    @Test
    fun aSwitchAndOneMegaAreTheOnlyFreeChoices() {
        val state = MaisonChallenge.start(fresh, true)
        val mega = MaisonChallenge.act(state, DuelAction.MEGA)
        assertEquals(0, mega.duel!!.turn)
        assertEquals(mega, MaisonChallenge.act(mega, DuelAction.MEGA))
        assertEquals(state, MaisonChallenge.act(state, DuelAction.SWITCH, 0))
        assertEquals(1, MaisonChallenge.act(state, DuelAction.SWITCH, 1).duel!!.turn)
    }
}
