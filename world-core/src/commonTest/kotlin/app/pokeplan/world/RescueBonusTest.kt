package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RescueBonusTest {
    private val roster = listOf(1, 25).mapIndexed { i, species ->
        Hatching.create("m$i", HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(1)).copy(level = 30)
    }

    private fun finds(data: WorldData): Int {
        var d = data.assign(1, roster.map { it.id })!!
        var found = 0
        for (hour in 1..24 * 14) {
            if (d.team(1)?.expedition == null) d = d.start(1, "tiny-woods", hour * 3_600_000L) ?: d
            val report = WorldSim.settle(d, roster, hour * 3_600_000L + 1)
            d = report.data
            found += report.events.count { it is WorldEvent.Found }
        }
        return found
    }

    @Test
    fun finishingRescueTeamAddsFivePointsOfFindChanceInEveryRegion() {
        assertEquals(50, WorldSim.RESCUE_FIND_PERMILLE, "5 points in a hundred, as WORLD says")
        val before = finds(WorldData())
        val after = finds(WorldData(layersDone = setOf(WorldLayer.RESCUE.id)))
        // 3 in 100 floors becomes 8 in 100, so well over twice as many.
        assertTrue(after > before * 2, "finds went from $before to $after")
    }
}
