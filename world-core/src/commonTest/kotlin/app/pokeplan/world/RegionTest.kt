package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.Items
import app.pokeplan.world.story.StoryCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RegionTest {
    private class RegionCase(
        val layer: WorldLayer,
        val region: Region?,
        val guardian: String,
        val first: String,
        val firstStep: String?,
        val chapters: () -> Int,
        val guardianText: (() -> String)? = null,
        val uniqueWild: Boolean = true,
        val wildFromFloor: Boolean = false,
        val layerChecked: Boolean = false,
        val uniqueIds: Boolean = false,
        val guardianLast: Boolean = false,
        val minimumFloors: Int? = null,
        val allRegionsDex: Boolean = false,
        val extra: (() -> Unit)? = null,
    )

    private val cases = listOf(
        RegionCase(WorldLayer.JOHTO, Region.JOHTO, "tin-tower", "sprout-tower", "Explore Sprout Tower", { JohtoStory.chapters.size }),
        RegionCase(WorldLayer.HOENN, Region.HOENN, "sky-pillar", "petalburg-woods", "Explore Petalburg Woods", { HoennStory.chapters.size }),
        RegionCase(WorldLayer.SINNOH, Region.SINNOH, "distortion-world", "eterna-forest", "Explore Eterna Forest", { SinnohStory.chapters.size }),
        RegionCase(
            WorldLayer.UNOVA, Region.UNOVA, "giant-chasm", "pinwheel-forest", "Explore Pinwheel Forest", { UnovaStory.chapters.size },
            guardianText = { UnovaStory.GUARDIAN },
            wildFromFloor = true, layerChecked = true, uniqueIds = true,
        ),
        RegionCase(
            WorldLayer.KALOS, Region.KALOS, "terminus-cave", "santalune-forest", "Explore Santalune Forest", { KalosStory.chapters.size },
            guardianText = { KalosStory.GUARDIAN },
            wildFromFloor = true, layerChecked = true, uniqueIds = true,
        ),
        RegionCase(
            WorldLayer.ALOLA, Region.ALOLA, "ultra-megalopolis", "verdant-cavern", "Explore Verdant Cavern", { AlolaStory.chapters.size },
            guardianText = { AlolaStory.GUARDIAN },
            wildFromFloor = true, layerChecked = true, uniqueIds = true,
        ),
        RegionCase(
            WorldLayer.GALAR, Region.GALAR, "energy-plant", "wild-area", null, { GalarStory.chapters.size },
            guardianText = { GalarStory.GUARDIAN + GalarStory.GUARDIAN_BONUS }, guardianLast = true, minimumFloors = 8, extra = {
                assertEquals(5, GalarStory.chapters.size)
            },
        ),
        RegionCase(
            WorldLayer.HISUI, null, "temple-of-sinnoh", "obsidian-fieldlands", null, { HisuiStory.chapters.size },
            guardianText = { HisuiStory.GUARDIAN + HisuiStory.GUARDIAN_BONUS }, guardianLast = true, minimumFloors = 8, allRegionsDex = true, extra = {
                assertEquals(5, HisuiStory.chapters.size)
            },
        ),
        RegionCase(
            WorldLayer.PALDEA, Region.PALDEA, "area-zero", "tagtree-thicket", null, { PaldeaStory.chapters.size },
            guardianText = { PaldeaStory.GUARDIAN + PaldeaStory.GUARDIAN_BONUS }, guardianLast = true, minimumFloors = 8, extra = {
                assertEquals(5, PaldeaStory.chapters.size)
            },
        ),
    )

    private fun checkChapters(layer: WorldLayer, count: Int) {
        val chapters = when (layer) {
            WorldLayer.UNOVA -> UnovaStory.chapters.size
            WorldLayer.KALOS -> KalosStory.chapters.size
            else -> AlolaStory.chapters.size
        }
        assertEquals(count, chapters)
        (1..count).forEach { assertNotNull(StoryCatalog.episodeFor(layer, it), "chapter $it has no episode") }
        assertEquals(emptyList(), StoryCatalog.problems())
    }

    @Test
    fun everyRegionHasNineDungeonsAndTheWildTablesFollowItsDex() {
        for (case in cases) {
            val region = Dungeons.of(case.layer)
            assertEquals(9, region.size, case.layer.name)
            assertEquals(case.guardian, region.single { it.guardian }.id, case.layer.name)
            if (case.guardianLast) assertEquals(case.guardian, region.last().id, case.layer.name)
            case.guardianText?.let { assertTrue(it().isNotBlank(), case.layer.name) }
            val dex = (if (case.allRegionsDex) Region.entries.flatMap { Dex.regionDex(it) } else Dex.regionDex(case.region!!)).map { it.id }.toSet()
            region.forEach { d ->
                if (case.uniqueWild) assertEquals(d.wild.size, d.wild.map { it.speciesId }.toSet().size, "${d.id} lists a species twice")
                case.minimumFloors?.let { assertTrue(d.floors >= it, d.id) }
                d.wild.forEach {
                    assertTrue(it.speciesId in dex, "${d.id} ${it.speciesId}")
                    assertFalse(Dex.species(it.speciesId).isSpecial, "${d.id} ${it.speciesId}: legendaries are quests")
                    if (case.wildFromFloor) assertTrue(it.fromFloor <= d.floors, "${d.id} ${it.speciesId} appears below the last floor")
                }
                assertTrue(d.wild.count { HatchRules.rarity(it.speciesId) != null } >= 4, d.id)
                d.milestones.keys.forEach { assertTrue(it in 1..d.floors, d.id) }
                assertTrue(d.chapter in 1..case.chapters(), d.id)
                if (case.layerChecked) assertEquals(case.layer, d.layer, d.id)
            }
            if (case.uniqueIds) assertEquals(region.size, region.map { it.id }.toSet().size, case.layer.name)
            assertTrue(region.flatMap { it.wild }.map { it.speciesId }.toSet().size >= 40, case.layer.name)
            case.extra?.invoke()
        }
    }

    @Test
    fun theStoryHasFiveAuthoredChaptersThatPassTheChecks() {
        listOf(WorldLayer.UNOVA, WorldLayer.KALOS, WorldLayer.ALOLA).forEach { layer ->
            checkChapters(layer, 5)
        }
    }

    @Test
    fun theStoryIsItsOwnAndOpenFromTheFirstDay() {
        for (case in cases) {
            assertEquals(1, Story.opened(WorldData(), case.layer), case.layer.name)
            val others = WorldData(xp = 1_000_000, clears = Dungeons.all.filter { it.layer != case.layer }.associate { it.id to 1 })
            assertEquals(1, Story.opened(others, case.layer), "${case.layer.name} opens from other layers")
            val region = Dungeons.of(case.layer)
            val own = WorldData(xp = 1_000_000, clears = region.associate { it.id to 1 })
            assertEquals(case.chapters(), Story.opened(own, case.layer), case.layer.name)
            if (case.layer == WorldLayer.JOHTO) assertEquals(1, Story.opened(own, WorldLayer.KANTO), "Johto clears do not open Kanto's chapters")
            val viridian = WorldData().assign(1, listOf("a"))!!
            assertNotNull(viridian.start(1, case.first, 0L), case.layer.name)
            assertNull(viridian.start(1, case.guardian, 0L), case.layer.name)
            case.firstStep?.let { assertEquals(it, WorldGuide.nextStep(WorldData(), case.layer).title, case.layer.name) }
        }
    }

    @Test
    fun lugiaAndHoOhAreBothGuardiansOfJohto() {
        val none = WorldData()
        val whirl = none.copy(clears = mapOf("whirl-islands" to 3, "tin-tower" to 1))
        assertEquals(setOf("johto-lugia"), Legends.ready(whirl).map { it.id }.toSet(), "Ho-Oh waits for the Guardian to be faced")
        val faced = whirl.copy(layersDone = setOf("johto"))
        assertEquals(setOf("johto-lugia", "johto-ho-oh"), Legends.ready(faced).map { it.id }.toSet())
        Legends.of(WorldLayer.JOHTO).forEach { assertTrue(Dex.species(it.speciesId).isSpecial, it.id) }
        val has = none.copy(legends = setOf("johto-lugia", "johto-ho-oh"))
        assertEquals(Legends.FASTER_PERCENT, has.legendFaster(Dungeons.byId("whirl-islands")!!))
        assertEquals(0, has.legendFaster(Dungeons.byId("sprout-tower")!!))
        assertEquals(0, has.legendFaster(Dungeons.byId("power-plant")!!))
        assertEquals(3, has.legendTreasurePercent(Dungeons.byId("ilex-forest")!!))
        assertEquals(0, has.legendTreasurePercent(Dungeons.byId("viridian-forest")!!))
        assertEquals(5, has.legendFindPercent(Dungeons.byId("tin-tower")!!))
    }

    @Test
    fun groudonKyogreAndRayquazaAreGuardiansOfHoenn() {
        val cleared = WorldData(clears = mapOf("mt-chimney" to 3, "seafloor-cavern" to 2, "sky-pillar" to 1))
        assertEquals(setOf("hoenn-groudon"), Legends.ready(cleared).map { it.id }.toSet(), "Kyogre needs a third clear, Rayquaza the Guardian")
        val faced = cleared.copy(clears = cleared.clears + ("seafloor-cavern" to 3), layersDone = setOf("hoenn"))
        assertEquals(setOf("hoenn-groudon", "hoenn-kyogre", "hoenn-rayquaza"), Legends.ready(faced).map { it.id }.toSet())
        Legends.of(WorldLayer.HOENN).forEach { assertTrue(Dex.species(it.speciesId).isSpecial, it.id) }
        val has = WorldData(legends = setOf("hoenn-groudon", "hoenn-kyogre", "hoenn-rayquaza"))
        assertEquals(Legends.FASTER_PERCENT, has.legendFaster(Dungeons.byId("mt-chimney")!!), "Groudon: Fire")
        assertEquals(Legends.FASTER_PERCENT, has.legendFaster(Dungeons.byId("seafloor-cavern")!!), "Kyogre: Water")
        assertEquals(0, has.legendFaster(Dungeons.byId("viridian-forest")!!))
        assertEquals(5, has.legendFindPercent(Dungeons.byId("sky-pillar")!!))
    }

    @Test
    fun dialgaPalkiaAndGiratinaAreGuardiansOfSinnoh() {
        val cleared = WorldData(clears = mapOf("mt-coronet" to 3, "spear-pillar" to 2, "distortion-world" to 1))
        assertEquals(setOf("sinnoh-dialga"), Legends.ready(cleared).map { it.id }.toSet(), "Palkia needs a third clear, Giratina the Guardian")
        val faced = cleared.copy(clears = cleared.clears + ("spear-pillar" to 3), layersDone = setOf("sinnoh"))
        assertEquals(setOf("sinnoh-dialga", "sinnoh-palkia", "sinnoh-giratina"), Legends.ready(faced).map { it.id }.toSet())
        Legends.of(WorldLayer.SINNOH).forEach { assertTrue(Dex.species(it.speciesId).isSpecial, it.id) }
        val has = WorldData(legends = setOf("sinnoh-dialga", "sinnoh-palkia", "sinnoh-giratina"))
        assertEquals(Legends.FASTER_PERCENT, has.legendFaster(Dungeons.byId("mt-coronet")!!), "Dialga: Steel")
        assertEquals(Legends.FASTER_PERCENT, has.legendFaster(Dungeons.byId("spear-pillar")!!), "Palkia: Water")
        assertEquals(30, has.legendTreasurePercent(Dungeons.byId("distortion-world")!!) * 10, "Giratina adds 3% treasure")
        assertTrue(Legends.coveredSpecies.containsAll(listOf(483, 484, 487)), "Plan has no quest for them any more")
    }

    @Test
    fun everyPaldeaDungeonPaysGimmighoulCoins() {
        Dungeons.of(WorldLayer.PALDEA).forEach { d -> assertTrue(d.milestones.values.any { it.itemId == Items.GIMMIGHOUL_COIN }, d.id) }
    }
}
