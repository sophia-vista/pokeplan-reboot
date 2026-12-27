package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PelagoTest {
    private val hour = Pelago.HOUR
    private val start = Pelago.start(7, 1_000 * hour)
    private fun settle(state: PelagoState, hours: Long) = Pelago.settle(state, 1_000 * hour + hours * hour, { "berry-sweet" })

    @Test
    fun isleStoreFillsForEightHoursAndNoMore() {
        var state = Pelago.place(start, Isle.TRAINING, "a")
        state = settle(state, 20)
        assertEquals(8, state.waiting.hours)
        assertEquals(8 * Pelago.XP_AN_HOUR, state.waiting.xp["a"])
        assertEquals(8 * Pelago.BEANS_AN_HOUR, state.waiting.beans)
        assertEquals(state.waiting, settle(state, 40).waiting)
    }

    @Test
    fun smallStepsPayTheSameAsOneLongWait() {
        val placed = listOf(Isle.BEANS, Isle.BERRIES, Isle.CAVE, Isle.SPRING).foldIndexed(start) { i, state, isle -> Pelago.place(state, isle, "p$i") }
        var stepped = placed
        for (half in 1..16) stepped = Pelago.settle(stepped, 1_000 * hour + half * hour / 2, { "berry-sweet" })
        assertEquals(settle(placed, 8).waiting, stepped.waiting)
        assertEquals(2, stepped.waiting.items["berry-sweet"])
        assertEquals(2, stepped.waiting.friendship["p3"])
        assertEquals(3, stepped.waiting.items.values.sum())
    }

    @Test
    fun aClockSetBackPaysNothingTwice() {
        val state = settle(start, 4)
        assertEquals(state, settle(state, 1))
        assertEquals(state.waiting, settle(state, 4).waiting)
    }

    @Test
    fun aPokemonLivesOnOneIsleAndSeatsAreLimited() {
        var state = Pelago.place(start, Isle.BEANS, "a")
        state = Pelago.place(state, Isle.CAVE, "a")
        assertEquals(emptyList(), state.on(Isle.BEANS))
        listOf("b", "c", "d", "e").forEach { state = Pelago.place(state, Isle.CAVE, it) }
        assertEquals(Pelago.SEATS, state.on(Isle.CAVE).size)
        state = Pelago.grow(state.copy(beans = Pelago.GROW_BEANS), Isle.CAVE)
        assertEquals(0, state.beans)
        assertEquals(listOf("a", "b", "c", "d", "e"), Pelago.place(state, Isle.CAVE, "e").on(Isle.CAVE))
    }

    @Test
    fun threeTurnsAnIsleRefillAfterEightHours() {
        var state = start
        repeat(5) { state = Pelago.play(state, Isle.BEANS, { "berry-sweet" }).first }
        assertEquals(0, Pelago.turns(state, Isle.BEANS))
        assertEquals(Pelago.TURNS, Pelago.turns(state, Isle.BERRIES))
        assertEquals(Pelago.TURNS, Pelago.turns(settle(state, 8), Isle.BEANS))
        assertTrue(!Pelago.canPlay(start, Isle.TRAINING))
    }
}
