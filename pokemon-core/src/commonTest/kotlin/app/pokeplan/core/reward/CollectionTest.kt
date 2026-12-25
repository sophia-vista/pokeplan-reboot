package app.pokeplan.core.reward

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.Rarity
import app.pokeplan.core.dex.Region
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.pokemon.CollectionNeeds
import app.pokeplan.core.pokemon.CollectionRules
import app.pokeplan.core.pokemon.CollectionSlots
import app.pokeplan.core.pokemon.Shiny
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CollectionTest {
    private fun id(name: String) = Dex.species.first { it.name == name }.id

    private fun CollectionNeeds.own(name: String, shiny: Boolean, form: String = Dex.defaultForm(id(name)).identifier) =
        add(id(name), form, null, false, shiny)

    @Test
    fun aSpeciesWithACopyMissingWeighsMore() {
        val needs = CollectionNeeds()
        assertEquals(CollectionRules.MISSING_WEIGHT, needs.weight(id("Caterpie")))
        needs.own("Caterpie", false)
        assertEquals(CollectionRules.MISSING_WEIGHT, needs.weight(id("Caterpie")))
        needs.own("Caterpie", true)
        assertEquals(1.0, needs.weight(id("Caterpie")))
    }

    @Test
    fun aMegaNeedsACopyOfItsOwn() {
        val needs = CollectionNeeds()
        val copies = CollectionSlots.of(id("Charizard")).ordinaryTotal
        assertEquals(4, copies)
        repeat(copies - 1) { needs.own("Charizard", false) }
        assertTrue(needs.missing(id("Charizard"), false))
        needs.own("Charizard", false)
        assertTrue(!needs.missing(id("Charizard"), false))
    }

    @Test
    fun theRotomMethodsFormsCompleteRotom() {
        val rotom = id("Rotom")
        val needs = CollectionNeeds()
        for (form in Dex.formsOf(rotom)) {
            needs.own("Rotom", false, form.identifier)
            needs.own("Rotom", true, form.identifier)
        }
        assertEquals(1.0, needs.weight(rotom))
    }

    @Test
    fun aFemaleLookNeedsACopyOfItsOwn() {
        for (name in listOf("Frillish", "Jellicent", "Pyroar")) {
            val species = id(name)
            val needs = CollectionNeeds()
            val male = CollectionSlots.of(species).ordinaryTotal - 1
            repeat(male + 1) { needs.own(name, false) }
            assertTrue(needs.missing(species, false), name)
            needs.add(species, Dex.defaultForm(species).identifier, null, true, false)
            assertTrue(!needs.missing(species, false), name)
        }
    }

    @Test
    fun alcremieShiniesCountOncePerSweet() {
        val slots = CollectionSlots.of(id("Alcremie"))
        assertEquals(7, slots.shiny.size)
        assertTrue(slots.ordinary.size > 60)
    }

    @Test
    fun theShinyChanceGrowsOnlyWhileAShinyIsMissing() {
        val caterpie = id("Caterpie")
        val divisor = CollectionRules.divisor(Rarity.COMMON)
        val needs = CollectionNeeds(mapOf(caterpie to 15))
        assertEquals(15.0 / divisor, needs.growth(caterpie))
        needs.own("Caterpie", true)
        assertEquals(0.0, needs.growth(caterpie))
        assertEquals(1.0, Shiny.chance(0, growth = 2.0))
        assertEquals(0.0, CollectionNeeds(mapOf(id("Mew") to 50)).growth(id("Mew")))
    }

    @Test
    fun everyPokemonThatJoinsIsCounted() {
        var state = PlayerState()
        val rng = Random(3)
        repeat(200) { state = RewardEngine.moduleEgg(state, LifeModule.CARE, "p$it", 0, rng).state }
        assertEquals(200, state.met.values.sum())
        val shinies = state.pokemon.filter { it.isShiny }.map { it.speciesId }.toSet()
        for ((species, since) in state.metSinceShiny) assertTrue(since <= state.met.getValue(species))
        for (species in shinies) assertTrue((state.metSinceShiny[species] ?: 0) < state.met.getValue(species))
    }

    @Test
    fun anOlderSaveIsSeededOnce() {
        val rng = Random(4)
        val owned = RewardEngine.moduleEgg(PlayerState(), LifeModule.CARE, "a", 0, rng).state.pokemon
        val seeded = PlayerState(pokemon = owned, caught = setOf(owned.single().speciesId, 25)).seedMet()
        assertEquals(1, seeded.met.getValue(owned.single().speciesId))
        assertEquals(1, seeded.met.getValue(25))
        assertEquals(seeded, seeded.seedMet())
    }

    @Test
    fun laterStagesHatchLessOftenThanFirstStages() {
        val pool = HatchRules.pool(Region.KANTO, Rarity.COMMON)
        assertTrue(pool.any { Dex.species(it.speciesId).evolvesFrom != null })
        assertEquals(1.0, HatchRules.stageWeight(id("Caterpie")))
        assertEquals(0.5, HatchRules.stageWeight(id("Metapod")))
        assertEquals(0.35, HatchRules.stageWeight(id("Butterfree")))
    }
}
