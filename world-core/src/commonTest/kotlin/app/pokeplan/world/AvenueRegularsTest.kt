package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AvenueRegularsTest {
    private fun stocked() = Avenue.greet(Avenue.stockUpAll(Avenue.start(5).copy(money = 100_000)), 10)
    private val lady = AvenueRegular.LADY

    @Test
    fun eachRegularWaitsForAGoodAShopSellsAndKeepsTheWish() {
        val s = stocked()
        AvenueRegular.entries.forEach { assertNotNull(Avenue.holder(s, s.card(it).wish)) }
        assertEquals(s, Avenue.greet(s, 400))
    }

    @Test
    fun aFilledWishStampsPaysAndTakesOneGood() {
        val s = stocked()
        val (after, served) = Avenue.serve(s, lady, 10)
        assertNotNull(served)
        assertNull(served.item)
        assertEquals(1, after.card(lady).stamps)
        assertEquals(s.money + served.pay, after.money)
        val held = { a: AvenueState -> a.shops.values.sumOf { shop -> shop.goods.indices.sumOf { shop.stock(it) + shop.kept(it) } } }
        assertEquals(held(s) - 1, held(after))
        assertEquals("", after.card(lady).wish)
        assertEquals("", Avenue.greet(after, 10).card(lady).wish)
        assertTrue(Avenue.greet(after, 11).card(lady).wish.isNotEmpty())
    }

    @Test
    fun anEmptyStockFillsNothing() {
        val s = Avenue.greet(Avenue.start(5), 10)
        assertEquals(s to null, Avenue.serve(s, lady, 10))
    }

    @Test
    fun theFifthStampFillsTheCardWithOneItem() {
        var s = stocked()
        var item: String? = null
        for (date in 10..14) {
            s = Avenue.greet(Avenue.stockUpAll(s), date)
            item = Avenue.serve(s, lady, date).also { s = it.first }.second?.item
        }
        assertTrue(item in lady.exclusives)
        assertEquals(AvenueCard(stamps = 0, full = 1, stamped = 14), s.card(lady))
    }
}
