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
}
