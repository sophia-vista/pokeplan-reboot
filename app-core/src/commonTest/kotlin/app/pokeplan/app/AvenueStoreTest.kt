package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.avenueAway
import app.pokeplan.app.world.avenueCamp
import app.pokeplan.app.world.avenueNextDay
import app.pokeplan.app.world.avenueSave
import app.pokeplan.world.Avenue
import app.pokeplan.world.AvenueAway
import app.pokeplan.world.stockUp
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.TimeZone

class AvenueStoreTest {
    private var now = 1_700_000_000_000L
    private val storage = MemoryStorage()
    private fun store() = GameStore(storage, { now }, TimeZone.UTC, Random(5))
    private fun trading() = store().also { it.start("Red", 25); it.avenueCamp { a -> Avenue.fill(a, 0) } }

    @Test
    fun aDayPaysOnceHoweverOftenItIsSaved() {
        val s = trading()
        val over = Avenue.tick(Avenue.openDay(s.data.world.avenue, now), Avenue.RUSH_MILLIS)
        val paid = s.avenueSave(over)
        val avenue = s.data.world.avenue
        assertNotNull(paid.books)
        assertEquals(paid, s.avenueSave(over))
        assertEquals(paid, s.avenueSave(paid))
        s.avenueNextDay()
        s.avenueSave(over)
        assertEquals(avenue, s.data.world.avenue)
        assertNull(s.data.world.avenueDay)
    }

    @Test
    fun anOpenDayIsNotRolledAgain() {
        val s = trading()
        val first = s.avenueSave(Avenue.openDay(s.data.world.avenue, now))
        now += 5
        assertEquals(first, s.avenueSave(Avenue.openDay(s.data.world.avenue, now)))
        val later = s.avenueSave(Avenue.tick(first, 20_000))
        now -= 86_400_000L
        val again = store()
        assertEquals(later, again.data.world.avenueDay)
        again.avenueNextDay()
        assertEquals(later, again.data.world.avenueDay)
        assertEquals(1, again.data.world.avenue.day)
    }

    @Test
    fun awaySalesAreBankedOnceAndWaitForAnOpenDay() {
        val s = trading()
        s.avenueAway()
        now += 86_400_000L
        val open = s.avenueSave(Avenue.openDay(s.data.world.avenue, now))
        assertEquals(AvenueAway(), s.avenueAway())
        s.avenueSave(Avenue.tick(open, Avenue.RUSH_MILLIS))
        s.avenueCamp { a -> Avenue.stockUp(a, 0) }
        now += 86_400_000L
        val away = s.avenueAway()
        assertTrue(away.sold > 0)
        val banked = s.data.world.avenue
        assertEquals(AvenueAway(), store().avenueAway())
        assertEquals(banked, store().data.world.avenue)
    }
}
