package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Pokémon found here (docs/pokelife/MODULES/WORLD.md 5.1). */
class PlaceFindsTest {
    @Test
    fun everyWildSpeciesListedOnceMostCommonFirst() {
        val d = Dungeons.all.first().copy(
            wild = listOf(WildEntry(1, 2), WildEntry(4, 5, toFloor = 3), WildEntry(1, 4, fromFloor = 4), WildEntry(7, 1)),
        )
        // Species 1 adds up to 6 across its floor bands, so it comes before species 4 (5).
        assertEquals(listOf(1, 4, 7), Dungeons.finds(d))
    }

    @Test
    fun everyPlaceHasFindsAndMatchesItsWildTable() {
        Dungeons.all.forEach { d ->
            val finds = Dungeons.finds(d)
            assertEquals(d.wild.map { it.speciesId }.toSet(), finds.toSet(), d.id)
            assertEquals(finds.size, finds.distinct().size, d.id)
            assertTrue(finds.isNotEmpty(), "${d.id} has no wild table")
        }
    }
}
