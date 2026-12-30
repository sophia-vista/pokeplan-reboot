package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.avenueCamp
import app.pokeplan.app.world.avenueServe
import app.pokeplan.app.world.Payment
import app.pokeplan.app.world.worldBuy
import app.pokeplan.world.AvenueCard
import app.pokeplan.world.AvenueRegular
import app.pokeplan.world.Avenue
import app.pokeplan.world.stockUpAll
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.datetime.TimeZone

class AvenueRegularStoreTest {
    @Test
    fun aFullCardPutsOneItemInTheBagOnce() {
        val store = GameStore(MemoryStorage(), { 1_700_000_000_000L }, TimeZone.UTC, Random(5))
        store.start("Red", 25)
        store.avenueCamp { a ->
            Avenue.stockUpAll(a.copy(money = 100_000)).copy(cards = mapOf(AvenueRegular.LASS to AvenueCard("potion", stamps = 4, full = 1)))
        }
        val before = store.data.player.inventory["nature-mint"]
        val served = assertNotNull(store.avenueServe(AvenueRegular.LASS))
        assertEquals("nature-mint", served.item)
        assertEquals(before + 1, store.data.player.inventory["nature-mint"])
        assertNull(store.avenueServe(AvenueRegular.LASS))
        assertEquals(true, store.worldBuy("metal-coat", Payment.PRIZE))
        assertEquals(false, store.worldBuy("metal-coat", Payment.PRIZE))
        assertEquals(1, store.data.player.inventory["metal-coat"])
        assertEquals(before + 1, store.data.player.inventory["nature-mint"])
    }
}
