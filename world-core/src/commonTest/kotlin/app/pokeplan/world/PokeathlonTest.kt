package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class PokeathlonTest {
    private fun mon(id: String, species: Int, level: Int): OwnedPokemon =
        Hatching.create(id, HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(1)).copy(level = level)

    private val roster = listOf(mon("a", 101, 100), mon("b", 291, 100), mon("c", 101, 100), mon("d", 10, 5))
    private val trio = listOf("a", "b", "c")

    private fun started(data: WorldData = WorldData(), seed: Long = 1L) = Pokeathlon.start(data, roster, Course.SPEED, trio, seed)!!

    private fun played(data: WorldData, performance: Double): Pair<WorldData, AthlonFinish> {
        var at = data
        repeat(2) { at = Pokeathlon.heat(at, roster, performance).also { assertNull(it.second) }.first }
        val (after, finish) = Pokeathlon.heat(at, roster, performance)
        return after to assertNotNull(finish)
    }

    @Test
    fun aFestivalIsThreeEventsAndPaysEachTeamMarkOnce() {
        val (after, finish) = played(started(), 1.0)
        assertNull(after.athlon)
        assertEquals(2_800, finish.prize)
        assertEquals(2_800, after.pokeEarned)
        assertEquals(3, after.courseMedals[Course.SPEED.name])
        assertTrue(finish.record)
        val again = played(started(after, 2L), 1.0)
        assertEquals(0, again.second.prize)
        assertEquals(2_800, again.first.pokeEarned)
    }

    @Test
    fun aRunSurvivesASaveBetweenEvents() {
        val half = Pokeathlon.heat(started(), roster, 0.8, listOf(0.2, 1.0, 0.9)).first
        val json = Json { encodeDefaults = true }
        val back = json.decodeFromString(WorldData.serializer(), json.encodeToString(WorldData.serializer(), half))
        assertEquals(half.athlon, back.athlon)
        assertEquals(half.athlonProgress, back.athlonProgress)
        assertEquals(listOf(0.45, 1.0, 1.0), back.athlon!!.energy)
    }

    @Test
    fun onlyOneFestivalRunsAndItNeedsThreeOwnedPokemon() {
        assertNull(Pokeathlon.start(started(), roster, Course.JUMP, trio, 2L))
        assertNull(Pokeathlon.start(WorldData(), roster, Course.JUMP, listOf("a", "a", "b"), 2L))
        assertNull(Pokeathlon.start(WorldData(), roster, Course.JUMP, listOf("a", "b", "gone"), 2L))
    }

    @Test
    fun aRunEndsUnpaidWhenAnAthleteHasLeft() {
        val (after, finish) = Pokeathlon.heat(started(), roster.drop(1), 1.0)
        assertNull(after.athlon)
        assertNull(finish)
        assertEquals(0, after.pokeEarned)
    }

    @Test
    fun everyLineupHasThreeEventsAndTheNewOnesWaitUntilOpened() {
        val opened = setOf(AthlonEvent.PENNANT_CAPTURE, AthlonEvent.CIRCLE_PUSH, AthlonEvent.GOAL_ROLL, AthlonEvent.RING_DROP, AthlonEvent.DISC_CATCH)
        Course.entries.forEach { course ->
            assertEquals(3, Pokeathlon.lineup(course).size)
            assertTrue(Pokeathlon.lineup(course).none { it in opened })
            assertEquals(Pokeathlon.fullLineups.getValue(course), Pokeathlon.lineup(course, opened))
        }
    }

    @Test
    fun theSuggestedTeamIsTheStrongestThree() {
        assertTrue(Pokeathlon.suggest(Course.SPEED, roster).none { it.id == "d" })
    }

    @Test
    fun rivalsAreThreeDifferentNamedTeams() {
        assertEquals(3, started().athlon!!.rivals.distinct().size)
        assertTrue(started().athlon!!.rivals.all { name -> Pokeathlon.rivals.any { it.name == name } })
    }
}
