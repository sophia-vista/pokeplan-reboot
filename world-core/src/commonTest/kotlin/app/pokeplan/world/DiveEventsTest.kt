package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiveEventsTest {
    private val hall = List(14) { y -> (0 until 20).joinToString("") { x -> if (x == 0 || y == 0 || x == 19 || y == 13) "#" else "." } }
    private val stairs = DiveSpot(18, 12)
    private fun run(species: Int = 393) = DeepDive.start(hall, stairs, 7, species).copy(foes = emptyList(), traps = emptyList())
    private fun asking(kind: DiveAskKind, state: DiveState = run(), species: Int = 0) = state.copy(asks = listOf(DiveAsk(kind, species)))

    @Test
    fun nothingMovesWhileAChoiceWaits() {
        val s = asking(DiveAskKind.SPRING)
        assertEquals(s, DeepDive.wait(s))
        assertEquals(s, DeepDive.descend(s.copy(atStairs = true), hall, stairs).copy(atStairs = false))
    }

    @Test
    fun evolvingChangesSpeciesHealthAndMoves() {
        val s = asking(DiveAskKind.EVOLVE)
        val out = DiveEvents.choose(s, 0)
        assertEquals(394, out.hero.species)
        assertTrue(out.hero.maxHp > s.hero.maxHp && out.asks.isEmpty() && out.moves.size == out.pp.size)
    }

    @Test
    fun aPokemonThatCannotEvolveGrowsStronger() {
        val s = asking(DiveAskKind.EVOLVE, run(395))
        val out = DiveEvents.choose(s, 0)
        assertEquals(s.hero.maxHp + DiveEvents.GROW_HP, out.hero.maxHp)
        assertEquals(s.picks + 1, out.picks)
    }

    @Test
    fun atMostTwoAlliesJoinAndTheyFollow() {
        var s = run()
        repeat(3) { s = DiveEvents.choose(asking(DiveAskKind.JOIN, s, 98), 0) }
        assertEquals(DiveEvents.MOST_ALLIES, s.allies.size)
        assertEquals(2, s.allies.map { it.unit.spot }.toSet().size)
        repeat(4) { s = DeepDive.wait(s) }
        assertEquals(2, s.allies.count { it.unit.hp > 0 })
        val next = DeepDive.descend(s.copy(atStairs = true), hall, stairs, door = DiveDoor.VAULT)
        assertEquals(2, next.allies.size)
        assertTrue(next.note == DiveNote.VAULT)
    }

    @Test
    fun anEventDoorAsksOnArrival() {
        val s = DeepDive.descend(run().copy(atStairs = true), hall, stairs, door = DiveDoor.EVENT)
        assertEquals(1, s.asks.size)
        assertTrue(DiveEvents.options(s).isNotEmpty())
        assertTrue(DiveEvents.choose(s, 0).asks.isEmpty())
    }
}
