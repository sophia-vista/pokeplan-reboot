package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AthlonGamesMoreTest {
    private val stars = listOf(3, 3, 3)
    private val full = listOf(1.0, 1.0, 1.0)

    private fun play(game: AthlonGame, each: () -> Unit) {
        while (!game.done) {
            each()
            game.step(0.05)
        }
    }

    @Test
    fun everyEventHasAGame() {
        AthlonEvent.entries.forEach { assertEquals(false, AthlonGame.of(it, stars, full, 1L).done) }
    }

    @Test
    fun carryingFlagsHomeBanksThem() {
        val game = PennantGame(stars, full, 1L)
        play(game) {
            val goal = if (game.carried == PennantGame.MOST) PennantGame.BASE else game.flags.first()
            game.tap(goal.x, goal.y)
        }
        assertTrue(game.banked >= PennantGame.MOST)
    }

    @Test
    fun pushingHardWinsACircleAndSkippingPaysNothing() {
        val game = CircleGame(stars, full, 1L)
        game.skip()
        assertEquals(0, game.points)
        repeat(10) { game.step(0.1) }
        repeat(8) { game.push() }
        assertTrue(game.points > 0)
    }

    @Test
    fun anOpenGoalScores() {
        val game = GoalGame(stars, full, 1L)
        play(game) {
            val open = GoalGame.GOALS.indices.firstOrNull { !game.blocked(it) }
            if (open != null) game.tap(GoalGame.GOALS[open].x, GoalGame.GOALS[open].y)
        }
        assertTrue(game.points > 0)
    }

    @Test
    fun standingUnderADiscCatchesIt() {
        val game = DiscGame(stars, full, 1L)
        play(game) { game.discs.firstOrNull { it.y < 0.6 }?.let { game.tap(it.x, 0.7) } }
        assertTrue(game.points > 0)
    }

    @Test
    fun aRivalAtTheEdgeGoesInAndAMissSticks() {
        val game = RingGame(stars, full, 1L)
        play(game) { (0 until RingGame.RIVALS).firstOrNull { game.open(it) }?.let { game.tackle(it) } }
        assertTrue(game.drops > 0)
        val early = RingGame(stars, full, 1L)
        early.tackle(0)
        assertTrue(early.stuck > 0.0)
    }
}
