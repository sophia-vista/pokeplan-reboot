package app.pokeplan.core.pokemon

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Egg
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.dex.Rarity
import app.pokeplan.core.dex.Region
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.Methods
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.core.reward.PlayerState
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.core.reward.moduleEgg
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LuresTest {
    private val rates = Egg.rates(RewardEngine.TASK_EGG_MINUTES, false).weights

    private fun picked(vararg lures: ActiveLure) = Lures.at(lures.toList(), LureSite(Lures.EGG, LifeModule.CARE))

    @Test
    fun everyLureHasANameAndItsItemId() {
        Lures.all.forEach {
            val spec = Lures.specOf(it)!!
            assertEquals(it, Lures.itemId(spec.kind, spec.value, spec.sure))
            assertEquals(ItemCategory.LURE, Items.category(it))
        }
    }

    @Test
    fun aGuaranteedTypeLureWorksForEveryTypeInEveryRegion() {
        val rng = Random(1)
        for (type in PokemonType.entries) for (region in Lures.regions) {
            val lure = ActiveLure(LureKind.TYPE, type.name, sure = true)
            repeat(5) {
                val roll = Lures.roll(picked(lure), region, rates, rng)
                assertTrue(type in Dex.form(roll.option.formIdentifier)!!.types, "$type $region ${roll.option}")
                assertEquals(setOf(lure), roll.used)
            }
        }
    }

    @Test
    fun aGuaranteedRarityAndRegionLureHold() {
        val rng = Random(2)
        val lures = picked(ActiveLure(LureKind.RARITY, sure = true), ActiveLure(LureKind.REGION, Region.LINK.name, sure = true))
        repeat(200) {
            val option = Lures.roll(lures, Region.CARE, rates, rng).option
            assertTrue(HatchRules.rarity(option.speciesId) in setOf(Rarity.RARE, Rarity.SUPER_RARE))
            assertTrue(option.speciesId in Dex.regionDex(Region.LINK).map { it.id })
        }
    }

    @Test
    fun theNarrowestScopeWinsAndOnlyItIsSpent() {
        val wide = ActiveLure(LureKind.SHINY, sure = true, scope = Lures.ALL)
        val module = ActiveLure(LureKind.SHINY, sure = true, scope = "care", left = 1)
        val state = PlayerState(lures = listOf(wide, module))
        val after = RewardEngine.moduleEgg(state, LifeModule.CARE, "a", 0, Random(3)).state.lures
        assertEquals(listOf(wide), after)
    }

    @Test
    fun aPickOfThreeSpendsOneUseAndKeepsTheShinyBoost() {
        val state = PlayerState(lures = listOf(ActiveLure(LureKind.SHINY, sure = true, scope = Lures.method(PokemonMethod.SNAP))))
        val found = Methods.openFound(state, PokemonMethod.SNAP, Region.LINK, "e", 0, Random(4))
        assertEquals(9, found.state.lures.single().left)
        assertEquals(Lures.SHINY_BOOST, found.encounter!!.shinyBoost)
    }

    @Test
    fun aMethodThatIsNotBentSpendsNothing() {
        val state = PlayerState(lures = listOf(ActiveLure(LureKind.SHINY, sure = true)))
        assertEquals(state, Methods.openFound(state, PokemonMethod.UNOWN, Region.PLAN, "e", 0, Random(5)).state)
    }

    @Test
    fun theSpecialLureBringsALegendOfTheRegionNowAndThen() {
        val rng = Random(6)
        val lure = ActiveLure(LureKind.SPECIAL, sure = true)
        val specials = Lures.regions.filter { Lures.specialsIn(it).isNotEmpty() }
        assertTrue(specials.isNotEmpty())
        val region = specials.first()
        val found = (1..2000).count { Dex.species(Lures.roll(picked(lure), region, rates, rng).option.speciesId).isSpecial }
        assertTrue(found in 50..160, "$found")
        assertTrue(Lures.regions.flatMap { Lures.specialsIn(it) }.none { it.isMythical })
    }

    @Test
    fun aTypeMaxLureFallsBackToTheNearestRarityLowerFirst() {
        val rng = Random(7)
        var checked = 0
        for (type in PokemonType.entries) for (region in Lures.regions) for (wanted in Rarity.entries) {
            val has = Rarity.entries.filter { r -> HatchRules.pool(region, r).any { type in Dex.form(it.formIdentifier)!!.types } }
            if (wanted in has || has.isEmpty() || HatchRules.pool(region, wanted).isEmpty()) continue
            val nearest = has.minWith(compareBy({ abs(it.ordinal - wanted.ordinal) }, { it.ordinal }))
            val option = Lures.roll(picked(ActiveLure(LureKind.TYPE, type.name, sure = true)), region, listOf(wanted to 100), rng).option
            assertEquals(nearest, HatchRules.rarity(option.speciesId), "$type $region $wanted")
            checked++
        }
        assertTrue(checked > 0)
    }

    @Test
    fun theShinyLureTriplesTheWholeChance() {
        assertEquals(Shiny.chance(15, 1.2, 0.05) * 3, Shiny.chance(15, 1.2, 0.05, Lures.SHINY_BOOST), 1e-12)
        assertEquals(1.0, Shiny.chance(15, 1.0, 0.9, Lures.SHINY_BOOST))
    }

    @Test
    fun theSpecialChanceIsPerFindNotPerChoice() {
        val rng = Random(8)
        val lures = picked(ActiveLure(LureKind.SPECIAL, sure = true))
        val region = Lures.regions.first { Lures.specialsIn(it).isNotEmpty() }
        val finds = (1..4000).map { Lures.choices(lures, 3, region, rates, rng, null, mutableSetOf()) }
        val hit = finds.count { options -> options.any { Dex.species(it.speciesId).isSpecial } }
        assertTrue(hit in 140..270, "$hit")
        assertTrue(finds.all { options -> options.count { Dex.species(it.speciesId).isSpecial } <= 1 })
    }

    @Test
    fun aSpecialLureKeepsToTheTypeOfATypeMaxLure() {
        val rng = Random(9)
        val special = ActiveLure(LureKind.SPECIAL, sure = true)
        var none = 0
        var some = 0
        for (type in PokemonType.entries) for (region in Lures.regions) {
            val typed = ActiveLure(LureKind.TYPE, type.name, sure = true)
            val legends = Lures.specialsIn(region).any { type in Dex.defaultForm(it.id).types }
            repeat(100) {
                val roll = Lures.roll(picked(special, typed), region, rates, rng)
                assertTrue(type in Dex.form(roll.option.formIdentifier)!!.types)
                assertEquals(legends, special in roll.used, "$type $region")
            }
            if (legends) some++ else none++
        }
        assertTrue(some > 0 && none > 0)
    }

    @Test
    fun theSpecialLurePrefersALegendNotOwnedYet() {
        val region = Lures.regions.first { Lures.specialsIn(it).size > 1 }
        val pool = Lures.specialsIn(region)
        val needs = CollectionNeeds()
        pool.drop(1).forEach { needs.add(it.id, Dex.defaultForm(it.id).identifier, null, false, false) }
        val rng = Random(10)
        repeat(20) {
            assertEquals(pool.first().id, Lures.roll(picked(ActiveLure(LureKind.SPECIAL, sure = true)), region, rates, rng, needs, special = true).option.speciesId)
        }
    }

    @Test
    fun aTypeMaxLureSpillsIntoOtherRegionsToFillThreeChoices() {
        val rng = Random(11)
        var spilled = 0
        for (type in PokemonType.entries) for (region in Lures.regions) {
            val options = Lures.choices(picked(ActiveLure(LureKind.TYPE, type.name, sure = true)), 3, region, rates, rng, null, mutableSetOf())
            assertEquals(3, options.size, "$type $region")
            assertTrue(options.all { type in Dex.form(it.formIdentifier)!!.types })
            val home = Rarity.entries.flatMap { HatchRules.pool(region, it) }.filter { type in Dex.form(it.formIdentifier)!!.types }.map { it.speciesId }.toSet()
            if (home.size < 3) spilled++
        }
        assertTrue(spilled > 0)
    }
}
