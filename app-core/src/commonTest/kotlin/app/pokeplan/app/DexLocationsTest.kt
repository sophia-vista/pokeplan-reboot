package app.pokeplan.app

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Region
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

    @Test fun anEntryPointUsesItsModulesOwnMethod() {
        val spot = DexLocations.of(4).first()
        val region = DexLocations.moduleRegion(4)!!
        assertEquals(region.label, spot.place)
        assertTrue(spot.how.startsWith(DexLocations.method(region).replaceFirstChar { it.uppercase() }), spot.how)
    }

    @Test fun onlyPlanHatchesEggs() {
        val moduleRegions = Region.entries.filter { it.isModule }
        assertEquals(listOf(Region.PLAN), moduleRegions.filter { DexLocations.method(it).contains("egg", ignoreCase = true) })
        val methods = moduleRegions.map { DexLocations.method(it) }
        assertEquals(methods.size, methods.toSet().size, "each module has its own method")
    }

    @Test fun everyModuleWithSpeciesNamesItsMethodNotAnEgg() {
        for (region in Region.entries.filter { it.isModule && it != Region.PLAN }) {
            val entry = Dex.regionDex(region).first { !it.isSpecial && it.evolvesFrom == null }
            val how = DexLocations.of(entry.id).first().how
            assertTrue(!how.contains("egg", ignoreCase = true), "${region.label}: $how")
        }
    }

    @Test fun anEvolutionNamesTheLineItComesFrom() {
        val region = DexLocations.moduleRegion(6)!!
        val spot = DexLocations.of(6).first()
        assertTrue(spot.how.startsWith(DexLocations.method(region).replaceFirstChar { it.uppercase() }), spot.how)
        assertTrue(spot.how.endsWith("or evolves from Charmander"), spot.how)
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
