package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AthlonGamesTest {
    private val stars = listOf(3, 3, 3)
    private val rested = listOf(1.0, 1.0, 1.0)

    private fun AthlonGame.play(act: () -> Unit = {}): AthlonGame {
        while (!done) {
            act()
            step(0.05)
        }
        return this
    }

    @Test
    fun jumpingAtEachHurdleBeatsNotJumping() {
        val idle = HurdleGame(stars, rested, 1L).play()
        val game = HurdleGame(stars, rested, 1L)
        game.play { if (game.gap <= game.window) game.jump() }
        assertEquals(0.0, idle.performance)
        assertTrue(game.performance > 0.8, "${game.performance}")
    }

    @Test
    fun passingInTheZoneGoesFurtherThanNeverPassing() {
        val tiring = RelayGame(stars, rested, 1L).play()
        val game = RelayGame(stars, rested, 1L)
        game.play { if (game.inZone && game.energy[game.active] < 0.7) game.pass() }
        assertTrue(game.performance > tiring.performance)
    }

    @Test
    fun aSteadyBeatBreaksMoreBlocksThanAnUnevenOne() {
        fun tapped(vararg beats: Int): Double {
            val game = SmashGame(stars, rested, 1L)
            var tick = 0
            var i = 0
            var due = 0
            game.play { if (tick++ == due) { game.smash(); due += beats[i++ % beats.size] } }
            return game.blocks
        }
        assertTrue(tapped(8) > tapped(5, 14))
    }

    @Test
    fun aimedSnowballsHitAndDodgingKeepsTheHits() {
        val game = SnowGame(stars, rested, 1L)
        game.play {
            if (game.incoming == game.lane) game.dodge(if (game.lane > -1) -1 else 1)
            val target = (0 until SnowGame.RIVALS).firstOrNull { game.stunned[it] == 0.0 }
            if (target != null) game.throwAt(game.rivalAt(target), game.rivalDepth(target))
        }
        assertTrue(game.hits > 0)
    }

    @Test
    fun jumpingToALampsHeightScores() {
        val game = LampGame(stars, rested, 1L)
        var since = 0
        game.play {
            val wanted = game.lamps.firstOrNull()?.level
            if (game.held == null && wanted != null && game.air == 0.0) { game.press(); since = 0 }
            if (game.held != null && (game.charge >= (wanted ?: 1) || since++ > 20)) game.release()
        }
        assertTrue(game.points > 0)
    }

    @Test
    fun playersTireAndTheBenchRecovers() {
        val game = SmashGame(stars, listOf(1.0, 0.2, 0.2), 1L)
        repeat(10) { game.smash(); repeat(5) { game.step(0.1) } }
        assertTrue(game.energy[0] < 1.0)
        assertTrue(game.energy[1] > 0.2)
    }

    @Test
    fun aThrownBallLeavesASplashThatSaysWhetherItHit() {
        val game = SnowGame(listOf(3, 3, 3), listOf(1.0, 1.0, 1.0), 1L)
        game.throwAt(0.0, 1.0)
        repeat(5) { game.step(0.1) }
        assertEquals(false, game.splashHit)
        assertEquals(1.0, game.splash?.y)
    }
}
