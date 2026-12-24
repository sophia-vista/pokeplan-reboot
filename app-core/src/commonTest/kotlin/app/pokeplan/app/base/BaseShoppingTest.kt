package app.pokeplan.app.base

import app.pokeplan.app.testing.FakeClock
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.base.BaseRules
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BaseShoppingTest {
    private fun store(): BaseStore {
        val clock = FakeClock(0)
        val game = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(7))
        return BaseStore(MemoryStorage(), clock, game, TimeZone.UTC, rng = Random(3))
    }

    @Test
    fun aTypedNameThatIsInStockIsTiedToThatSupply() {
        val s = store()
        val soap = s.addSupply("Dish soap", "bottle", 1_000, 1_000).record!!
        val line = s.addRestock("dish soap")!!
        assertEquals(soap.id, line.supplyId)
        assertNull(s.addRestock("Dish Soap"))
    }

    private fun key(s: BaseStore, name: String) = BaseRules.basketKey(BaseRules.restockList(s.data).first { it.name == name })

    @Test
    fun aTickIsSavedAndALineThatLeavesTheListLeavesTheBasket() {
        val s = store()
        val soap = assertNotNull(s.addSupply("Dish soap", "bottles", 1000, 1000).record)
        s.setInBasket(key(s, "Dish soap"), true)
        assertEquals(listOf("s:${soap.id}"), s.data.basket)
        s.adjust(soap.id, 3000)
        assertTrue(s.data.basket.isEmpty(), "no longer low, so no longer listed or ticked")
    }

    @Test
    fun puttingAwayAddsTheAskedAmountsAndClearsWhatWasTicked() {
        val s = store()
        val soap = assertNotNull(s.addSupply("Dish soap", "bottles", 1000, 1000).record)
        val rice = assertNotNull(s.addSupply("Rice", "kg").record)
        s.addRestock("Rice", rice.id)
        s.addRestock("Light bulbs")
        s.addRestock("Batteries")
        listOf("Dish soap", "Rice", "Light bulbs").forEach { s.setInBasket(key(s, it), true) }
        assertNull(s.putAway(mapOf("s:${soap.id}" to 2000L)))
        assertEquals(3000L, s.data.supplies.first { it.id == soap.id }.quantityMilli)
        assertEquals(1000L, s.data.supplies.first { it.id == rice.id }.quantityMilli, "an unknown quantity becomes the amount, 1 when not said")
        assertEquals(listOf("Batteries"), BaseRules.restockList(s.data).map { it.name })
        assertTrue(s.data.basket.isEmpty())
    }

    @Test
    fun aLineRemembersTheRecipeThatWroteIt() {
        val s = store()
        s.addToShopping(listOf("2 cups soy sauce"), recipeId = "r1")
        assertEquals("r1", s.data.restock.single().recipeId)
    }

    @Test
    fun anEmptyBasketPutsNothingAway() {
        val s = store()
        s.addRestock("Batteries")
        assertNotNull(s.putAway())
        assertEquals(1, s.data.restock.size)
    }
}
