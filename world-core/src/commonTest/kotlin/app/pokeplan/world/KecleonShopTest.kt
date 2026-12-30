package app.pokeplan.world

import app.pokeplan.core.pokemon.ItemCategory
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormKind
import app.pokeplan.core.pokemon.ApricornBall
import app.pokeplan.core.pokemon.Lures
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.FormRoutes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KecleonShopTest {
    @Test
    fun evolutionEssentialsAreAlwaysSold() {
        (0L..30L).forEach { day ->
            Items.evolutionItems.forEach { assertNotNull(KecleonShop.offer(day, it), "$it on day $day") }
            assertNotNull(KecleonShop.offer(day, Items.LINK_CORD))
            assertNotNull(KecleonShop.offer(day, Items.EVERSTONE))
        }
    }

    @Test
    fun everyMegaStoneIsAlwaysSoldOnItsOwnShelf() {
        val stones = Items.megaStones
        assertTrue(stones.size >= 90, "${stones.size} stones")
        assertEquals(stones.toSet(), KecleonShop.megaStones.map { it.itemId }.toSet())
        assertEquals(stones.size, KecleonShop.megaStones.size, "one offer per stone")
        stones.forEach { id ->
            assertEquals(KecleonShop.MEGA_STONE_PRICE, KecleonShop.offer(12, id)?.price, id)
            assertEquals(ItemCategory.FORM, Items.category(id), id)
            assertTrue(Items.megaStoneForm(id) != null, id)
        }
        assertTrue(KecleonShop.catalogue.none { c -> c.itemId in stones }, "the shelf would take months to cycle")
    }

    @Test
    fun theShelfIsTheSameAllDayAndChangesTheNext() {
        assertEquals(KecleonShop.shelf(20_000), KecleonShop.shelf(20_000))
        assertEquals(KecleonShop.SHELF_SIZE, KecleonShop.shelf(20_000).size)
        assertNotEquals(KecleonShop.shelf(20_000), KecleonShop.shelf(20_001))
        val everything = (0L..400L).flatMap { KecleonShop.shelf(it) }.map { it.itemId }.toSet()
        assertEquals(KecleonShop.catalogue.map { it.itemId }.toSet(), everything, "every catalogue item comes round")
        val notToday = KecleonShop.catalogue.first { c -> c.itemId in Items.vitamins && KecleonShop.shelf(5).none { it.itemId == c.itemId } }
        assertNull(KecleonShop.offer(5, notToday.itemId))
        assertTrue(KecleonShop.onSale(5).all { it.price > 0 && Items.get(it.itemId) != null })
    }

    @Test
    fun permanentStockCoversGeneratedRequirementsAndOnlySupportedMegas() {
        val expected = Dex.evolutions.flatMap { listOfNotNull(it.item, it.heldItem) } +
            Lures.all + ApricornBall.apricorns + Items.fossils.keys + Items.fossilHalves +
            FormRoutes.formItems.map { it.id } + CosmeticForms.items +
            Dex.forms.filter { it.kind == FormKind.MEGA && it.identifier != "zygarde-mega" }.map { Items.megaStone(it.identifier) }
        val permanent = KecleonShop.fixed + KecleonShop.supplies + KecleonShop.formItems + KecleonShop.megaStones
        assertEquals(emptySet(), expected.toSet() - permanent.map { it.itemId }.toSet())
        assertNull(KecleonShop.offer(1, "mega-stone-zygarde-mega"))
        assertEquals(14, Items.tradeItems.size)
        assertEquals(4, Items.heldEvolutionItems.size)
        for (day in 1L..50L) {
            val offers = KecleonShop.onSale(day)
            assertEquals(offers.size, offers.distinctBy { it.itemId }.size)
            val lookup = offers.associateBy { it.itemId }
            permanent.forEach { assertEquals(it, lookup[it.itemId]) }
            (Items.tradeItems + Items.heldEvolutionItems).forEach { assertEquals(500, lookup[it]?.price) }
        }
        assertEquals(400, KecleonShop.formItems.single { it.itemId == "scroll-of-waters" }.price)
    }
}
