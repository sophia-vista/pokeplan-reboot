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
        var state = Pelago.place(start, Isle.TRAINING, 722)
        state = settle(state, 20)
        assertEquals(8, state.waiting.hours)
        assertEquals(1, state.waiting.items[app.pokeplan.core.pokemon.Items.RARE_CANDY])
        assertEquals(8 * Pelago.BEANS_AN_HOUR, state.waiting.beans)
        assertEquals(state.waiting, settle(state, 40).waiting)
    }

    @Test
    fun smallStepsPayTheSameAsOneLongWait() {
        val placed = listOf(Isle.BEANS to 722, Isle.BERRIES to 725, Isle.CAVE to 728, Isle.SPRING to 731).fold(start) { state, (isle, p) -> Pelago.place(state, isle, p) }
        var stepped = placed
        for (half in 1..16) stepped = Pelago.settle(stepped, 1_000 * hour + half * hour / 2, { "berry-sweet" })
        assertEquals(settle(placed, 8).waiting, stepped.waiting)
        assertEquals(2, stepped.waiting.items["berry-sweet"])
        assertEquals(1, stepped.waiting.newcomers.size)
        assertEquals(Pelago.FIRST.size + 1, stepped.met.size)
    }

    @Test
    fun onlyAlolanPokemonLiveThere() {
        assertTrue(Pelago.natives.all { it in 722..809 })
        assertTrue(Pelago.FIRST.all { it in Pelago.natives })
        assertEquals(start, Pelago.place(start, Isle.BEANS, 25))
    }

    @Test
    fun aClockSetBackPaysNothingTwice() {
        val state = settle(start, 4)
        assertEquals(state, settle(state, 1))
        assertEquals(state.waiting, settle(state, 4).waiting)
    }

    @Test
    fun aPokemonLivesOnOneIsleAndSeatsAreLimited() {
        var state = Pelago.place(start, Isle.BEANS, 722)
        state = Pelago.place(state, Isle.CAVE, 722)
        assertEquals(emptyList(), state.on(Isle.BEANS))
        listOf(725, 728, 731, 734).forEach { state = Pelago.place(state, Isle.CAVE, it) }
        assertEquals(Pelago.SEATS, state.on(Isle.CAVE).size)
        state = Pelago.grow(state.copy(beans = Pelago.GROW_BEANS), Isle.CAVE)
        assertEquals(0, state.beans)
        assertTrue(734 in Pelago.place(state, Isle.CAVE, 734).on(Isle.CAVE))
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
