package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SafariIdleTest {
    private val hour = SafariIdle.HOUR
    private val start = 1_000 * hour
    private val park = SafariPark(seed = 9, day = 4, money = 100, lastNet = 200, takenFrom = start, giftsFrom = start)

    @Test
    fun takingsFillOverADayAndStop() {
        assertEquals(0, SafariIdle.takings(park, start))
        assertEquals(30, SafariIdle.takings(park, start + 12 * hour))
        assertEquals(60, SafariIdle.takings(park, start + 24 * hour))
        assertEquals(60, SafariIdle.takings(park, start + 90 * hour))
        val paid = SafariIdle.collect(park, start + 24 * hour)
        assertEquals(160, paid.money)
        assertEquals(paid, SafariIdle.collect(paid, start + 24 * hour))
    }

    @Test
    fun aParkNeverPlayedEarnsNothing() {
        val fresh = SafariIdle.wake(SafariPark(seed = 9), start)
        assertEquals(0, SafariIdle.takings(fresh, start + 90 * hour))
        assertEquals(0, SafariIdle.gifts(fresh, start + 90 * hour))
        assertTrue(!SafariIdle.canSend(fresh, SafariCourier.PIDGEY, 1))
    }

    @Test
    fun aClockSetBackPaysNothing() {
        val sent = SafariIdle.send(park, SafariCourier.PIDGEY, 1, start)
        val woken = SafariIdle.wake(sent, start - 50 * hour)
        assertEquals(0, SafariIdle.takings(woken, start - 50 * hour))
        assertEquals(hour, SafariIdle.left(woken, SafariCourier.PIDGEY, start - 50 * hour))
    }

    @Test
    fun allIdleMoneyStopsAtHalfADayUntilADayIsPlayed() {
        var now = start
        var at = park
        repeat(60) {
            now += 8 * hour
            at = SafariIdle.collect(SafariIdle.receive(at, SafariCourier.PIDGEY, now), now)
            while (SafariIdle.gifts(at, now) > 0) at = SafariIdle.take(at, now)
            at = SafariIdle.send(at, SafariCourier.PIDGEY, 8, now)
        }
        assertEquals(100, at.money - park.money)
        assertTrue(at.album.keys.any { it.post } && at.album.keys.any { !it.post })
    }

    @Test
    fun takingsKeptOverForTheNextDayAreNotLost() {
        val full = park.copy(idled = 90)
        val paid = SafariIdle.collect(full, start + 24 * hour)
        assertEquals(110, paid.money)
        assertEquals(50, paid.till)
        assertEquals(50, SafariIdle.takings(paid.copy(idled = 0), start + 24 * hour))
    }

    @Test
    fun aTripPaysOnceAndGrowsTheCourier() {
        var at = park
        var now = start
        repeat(5) {
            at = SafariIdle.send(at, SafariCourier.PIDGEY, 1, now)
            assertEquals(at, SafariIdle.receive(at, SafariCourier.PIDGEY, now + hour - 1))
            now += hour
            val back = SafariIdle.receive(at, SafariCourier.PIDGEY, now)
            assertNotEquals(at, back)
            assertEquals(back, SafariIdle.receive(back, SafariCourier.PIDGEY, now))
            at = back
        }
        assertEquals(17, SafariIdle.species(at, SafariCourier.PIDGEY))
        assertEquals(17, Safari.species(at, SafariWorker.PIDGEY))
    }

    @Test
    fun giftsWaitUpToThree() {
        assertEquals(1, SafariIdle.gifts(park, start + 6 * hour))
        assertEquals(3, SafariIdle.gifts(park, start + 100 * hour))
        val one = SafariIdle.take(park, start + 100 * hour)
        assertEquals(2, SafariIdle.gifts(one, start + 100 * hour))
    }

    @Test
    fun reconcilePaysLegacyWaitingAndRetiresOldTakings() {
        val (paid, amount) = SafariIdle.reconcile(park, start + 24 * hour)
        assertEquals(60, amount)
        assertEquals(160, paid.money)
        assertTrue(paid.idleRetired)
        assertEquals(paid, SafariIdle.collect(paid, start + 24 * hour))
        assertEquals(0, SafariIdle.takings(paid, start + 48 * hour))
    }

    @Test
    fun lunchOrdersNeedAStallAndACourierAtHome() {
        val stall = park.copy(plots = park.plots + (5 to SafariPlot(SafariPlace.STALL)))
        fun orders(p: SafariPark) = (1L..20L).sumOf { seed -> Safari.open(p, seed).troubles.count { it.job == SafariJob.ORDER } }
        assertEquals(0, orders(park))
        assertTrue(orders(stall) > 0)
        assertEquals(0, orders(SafariIdle.send(stall, SafariCourier.PIDGEY, 1, start)))
    }
}
