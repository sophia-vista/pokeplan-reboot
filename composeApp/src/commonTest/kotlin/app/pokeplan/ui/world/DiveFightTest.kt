package app.pokeplan.ui.world

import app.pokeplan.world.DiveAct
import app.pokeplan.world.DiveHit
import app.pokeplan.world.DiveSpot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiveFightTest {
    private val here = DiveSpot(3, 3)
    private fun act(by: Int, on: Int, left: Int, move: Int = 53) = DiveAct(by, move, here, DiveSpot(1, 0), listOf(DiveHit(on, 98, DiveSpot(4, 3), 10, left, 30)))

    @Test
    fun aStepTakesOneGlideAndAnEmptyTurnShowsNoHit() {
        val play = divePlay(emptyList()) { 0 }
        assertEquals(STEP_MILLIS, play.total)
        assertEquals(0f, play.glide(0))
        assertEquals(1f, play.glide(play.total))
        assertEquals(12, play.health(1, 0, 20, 12))
    }

    @Test
    fun aHitShowsAfterItsEffectAndHealthFallsWithIt() {
        val play = divePlay(listOf(act(0, 1, 20))) { 300 }
        val beat = play.beats.single()
        assertNull(beat.effect(beat.start))
        assertNotNull(beat.effect(beat.hitAt))
        assertNull(play.struck(1, beat.hitAt))
        assertEquals(10, play.struck(1, beat.hurtAt)?.second?.damage)
        assertEquals(30, play.health(1, beat.hitAt, 30, 20))
        assertEquals(20, play.health(1, beat.hurtAt, 30, 20))
        assertTrue(!play.gone(1, beat.hurtAt) && play.gone(1, beat.end))
    }

    @Test
    fun theLeaderActsThenAllMoveThenTheOthersAct() {
        val play = divePlay(listOf(act(0, 1, 20), act(1, 0, 5), act(2, 0, 1))) { 200 }
        assertEquals(0f, play.glide(play.beats[0].end))
        assertEquals(1f, play.glide(play.beats[1].start))
        assertTrue(play.beats.zipWithNext().all { (a, b) -> a.end <= b.start })
        assertEquals(0, play.acting(0, play.beats[0].start)?.act?.by)
        assertEquals(5, play.health(0, play.beats[1].hurtAt, 15, 1))
    }

    @Test
    fun aCrowdedTurnStaysShort() {
        val play = divePlay(List(9) { act(it, 20 + it, 3) }) { 2_000 }
        assertTrue(play.total <= 1_900 + STEP_MILLIS, "${play.total}")
    }

    @Test
    fun aTeamWalksItsFloorOnceAFloorTime() {
        assertEquals(0f, walked(1_000, 1_000, 500))
        assertEquals(0.5f, walked(1_250, 1_000, 500))
        assertEquals(0.2f, walked(2_100, 1_000, 500))
        assertEquals(0f, walked(900, 1_000, 500))
        assertEquals(0f, walked(900, 100, 0))
    }
}
