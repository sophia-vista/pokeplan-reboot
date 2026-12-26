package app.pokeplan.core.pokemon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ItemGuideTest {
    private val everyItem: List<String> by lazy {
        buildList {
            add(Items.RARE_CANDY); add(Items.SUPER_CANDY); add(Items.LINK_CORD); add(Items.NATURE_MINT); add(Items.ABILITY_CAPSULE)
            add(Items.ABILITY_PATCH); add(Items.BOTTLE_CAP); add(Items.DYNAMAX_BAND); add(Items.EVERSTONE); add(Items.GIMMIGHOUL_COIN)
            addAll(Items.vitamins.keys); addAll(Items.evolutionItems); addAll(Items.tradeItems); addAll(Items.heldEvolutionItems)
            addAll(Items.megaStones); addAll(HeldItems.perks.keys); addAll(FormRoutes.formItems.map { it.id })
            Items.flavors.values.forEach { add(Items.berry(it)) }
            app.pokeplan.core.dex.PokemonType.entries.forEach { add(Items.teraShard(it)) }
            addAll(Lures.all)
        }.distinct()
    }

    @Test
    fun everyItemSaysHowToUseIt() {
        everyItem.forEach { id ->
            val guide = ItemGuides.of(id)
            assertTrue(guide.how.isNotBlank() && guide.how.split(' ').size <= 10, "$id needs a short line, got '${guide.how}'")
        }
    }

    @Test
    fun theKindMatchesWhatTheBagCanDo() {
        assertEquals(ItemUseKind.FEED, ItemGuides.of(Items.RARE_CANDY).kind)
        assertEquals(ItemUseKind.USE, ItemGuides.of("protein").kind)
        assertEquals(ItemUseKind.USE, ItemGuides.of(Items.berry("sweet")).kind)
        assertEquals(ItemUseKind.USE, ItemGuides.of(Items.BOTTLE_CAP).kind)
        assertEquals(ItemUseKind.LURE, ItemGuides.of(Items.lure(app.pokeplan.core.dex.PokemonType.FIRE)).kind)
        assertEquals(ItemUseKind.EVOLVE, ItemGuides.of("thunder-stone").kind)
        assertEquals(ItemUseKind.EVOLVE, ItemGuides.of(Items.LINK_CORD).kind)
        assertEquals(ItemUseKind.HOLD, ItemGuides.of(Items.EVERSTONE).kind)
        assertEquals(ItemUseKind.HOLD, ItemGuides.of(Items.megaStones.first()).kind)
    }

    @Test
    fun noItemIsBothHoldableAndUsedUp() {
        everyItem.filter { ItemGuides.of(it).kind == ItemUseKind.HOLD }.forEach { assertTrue(Items.holdable(it), "$it is held") }
        everyItem.filter { Items.holdable(it) }.forEach { assertEquals(ItemUseKind.HOLD, ItemGuides.of(it).kind, "$it is held") }
    }

    @Test
    fun anEvolutionItemFindsThePokemonThatSpendItAndNoOthers() {
        assertTrue(EvolutionRules.spends(pokemon(Ids.PIKACHU), "thunder-stone"))
        assertFalse(EvolutionRules.spends(pokemon(Ids.PIKACHU), "water-stone"))
        assertTrue(EvolutionRules.spends(pokemon(Ids.EEVEE), "water-stone"))
    }
}
