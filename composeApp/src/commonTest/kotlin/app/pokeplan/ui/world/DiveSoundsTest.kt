package app.pokeplan.ui.world

import app.pokeplan.ui.Sfx
import app.pokeplan.world.DeepDive
import app.pokeplan.world.DiveAct
import app.pokeplan.world.DiveFloors
import app.pokeplan.world.DiveHit
import app.pokeplan.world.DiveNote
import app.pokeplan.world.DiveRun
import app.pokeplan.world.DiveSpot
import app.pokeplan.world.DiveStatus
import app.pokeplan.world.grid.REGULAR
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiveSoundsTest {
    private val start = DiveFloors.make(7L, 1).let { DeepDive.start(it.map, it.stairs, 7L, 25) }

    private fun act(move: Int, vararg species: Int) =
        DiveAct(0, move, DiveSpot(3, 3), DiveSpot(1, 0), species.map { DiveHit(1, it, DiveSpot(4, 3), 10, 5, 30) })

    @Test
    fun aHitSoundsByItsStrengthWhenItLands() {
        val play = divePlay(listOf(act(EMBER, 43), act(EMBER, 98), act(REGULAR, 74), act(EMBER))) { 200 }
        assertEquals(listOf(Sfx.HIT_STRONG, Sfx.HIT_WEAK, Sfx.HIT), DiveSounds.hits(play).map { it.second })
        assertEquals(play.beats.take(3).map { it.hurtAt }, DiveSounds.hits(play).map { it.first })
        assertEquals(Sfx.HIT_STRONG, DiveSounds.hit(listOf(act(EMBER, 98, 43))))
        assertNull(DiveSounds.hit(listOf(act(EMBER))))
        assertTrue(play.restAt in play.beats.last().hurtAt..play.total)
    }

    @Test
    fun theNewsOfATurnHasItsOwnSound() {
        val next = start.copy(turn = start.turn + 1)
        assertNull(DiveSounds.result(start, next))
        assertEquals(Sfx.LEVEL_UP, DiveSounds.result(start, next.copy(note = DiveNote.LEVEL)))
        assertEquals(Sfx.TREASURE, DiveSounds.result(start, next.copy(note = DiveNote.VAULT)))
        assertEquals(Sfx.TREASURE, DiveSounds.result(start, next.copy(note = DiveNote.FOUND, treasure = start.treasure + 40)))
        assertEquals(Sfx.SURPRISE, DiveSounds.result(start, next.copy(note = DiveNote.HOUSE)))
        assertEquals(Sfx.BATTLE_LOST, DiveSounds.result(start, next.copy(status = DiveStatus.FAINTED, note = DiveNote.HURT)))
        assertEquals(Sfx.MISSION_SUCCESS, DiveSounds.result(start, next.copy(status = DiveStatus.CLEARED)))
        assertNull(DiveSounds.result(start, next.copy(status = DiveStatus.LEFT)))
        val last = start.copy(floor = DiveRun.WIN_FLOOR)
        assertEquals(Sfx.MISSION_SUCCESS, DiveSounds.result(last, last.copy(atStairs = true, turn = 1)))
    }

    @Test
    fun aChoiceDoesNotRepeatTheNews() {
        val grown = start.copy(note = DiveNote.LEVEL, picks = 1)
        assertNull(DiveSounds.result(grown, grown.copy(picks = 0)))
        val paid = start.copy(note = DiveNote.SHOP_PAID, poke = 300)
        assertNull(DiveSounds.result(paid, paid.copy(asks = emptyList(), belly = 9)))
        assertEquals(Sfx.BOUGHT, DiveSounds.result(paid, paid.copy(poke = 100)))
    }

    private companion object {
        const val EMBER = 52
    }
}
