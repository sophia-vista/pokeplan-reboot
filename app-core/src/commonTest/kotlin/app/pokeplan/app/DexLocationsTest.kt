package app.pokeplan.app

import app.pokeplan.core.dex.Dex
import app.pokeplan.world.Legends
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DexLocationsTest {
    @Test fun everySpeciesHasAPlaceToLook() {
        val empty = Dex.species.filter { DexLocations.of(it.id).isEmpty() }.map { it.name }
        assertTrue(empty.isEmpty(), "no location for $empty")
    }

    @Test fun everySpeciesIsInExactlyOneModuleRegion() {
        val none = Dex.species.filter { DexLocations.moduleRegion(it.id) == null }.map { it.name }
        assertTrue(none.isEmpty(), "in no module region: $none")
    }

    @Test fun anEntryPointHatchesFromAnEgg() {
        val spot = DexLocations.of(4).first()
        assertEquals(DexLocations.moduleRegion(4)!!.label, spot.place)
        assertTrue(spot.how.startsWith("Hatches from an egg"), spot.how)
    }

    @Test fun anEvolutionNamesTheLineItHatchesFrom() {
        val spot = DexLocations.of(6).first()
        assertTrue(spot.how.startsWith("Evolves from Charmander"), spot.how)
    }

    @Test fun aPatronIsEarnedByQuestAndNamesItsWorldQuest() {
        val quest = Legends.all.first()
        val spots = DexLocations.of(quest.speciesId)
        assertEquals("Earned by quest", spots.first().how)
        assertTrue(spots.any { it.place == quest.layer.label && it.how.startsWith("Legend quest") }, spots.toString())
    }

    @Test fun aWildSpeciesListsItsDungeonsWithFloorsGroupedByLayer() {
        val spots = DexLocations.of(41)
        val wild = spots.filter { it.how.contains("floor") }
        assertTrue(wild.isNotEmpty(), spots.toString())
        assertEquals(wild.map { it.place }.distinct(), wild.map { it.place }, "one line per layer")
    }
}
