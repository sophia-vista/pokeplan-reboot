package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TeamReadyTest {
    private val weak: OwnedPokemon =
        Hatching.create("a", HatchOption(143, Dex.defaultForm(143).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(1)).copy(level = 1)
    private val strong = weak.copy(level = 100)
    private val dungeon = Dungeons.all.first { d ->
        Outcomes.clearsUpTo(WorldSim.power(listOf(weak), d), d) < d.floors && Outcomes.clearsUpTo(WorldSim.power(listOf(strong), d), d) >= d.floors
    }
    private val world = WorldData(teams = listOf(WorldTeam(1, listOf("a"))), deepest = mapOf(dungeon.id to 1))

    @Test
    fun aTeamThatCanNowClearEveryFloorIsNamed() {
        assertEquals(listOf(dungeon.id), world.nowReady(listOf(strong), weak, strong).map { it.second.id })
    }

    @Test
    fun nothingIsSaidTwiceOrAboutAPlaceNeverVisited() {
        assertTrue(world.nowReady(listOf(strong), strong, strong).isEmpty())
        assertTrue(world.copy(deepest = emptyMap()).nowReady(listOf(strong), weak, strong).isEmpty())
    }
}
