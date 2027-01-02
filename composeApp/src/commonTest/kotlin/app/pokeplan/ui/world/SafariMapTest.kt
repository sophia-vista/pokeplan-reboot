package app.pokeplan.ui.world

import app.pokeplan.ui.Ground
import app.pokeplan.ui.SpriteShadow
import app.pokeplan.ui.footing
import app.pokeplan.world.SafariFamilies
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariResident
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SafariMapTest {
    @Test
    fun aRideCrossesTheEnclosureBothWays() {
        val rides = (0..200).map { rideAt(2, it * 0.1f) }
        assertEquals(1, rides.map { it.first.y }.distinct().size)
        assertTrue(rides.any { it.second } && rides.any { !it.second })
        assertTrue(rides.maxOf { it.first.x } - rides.minOf { it.first.x } > 75f)
        rides.zipWithNext().forEach { (a, b) -> assertTrue(kotlin.math.abs(a.first.x - b.first.x) <= 3.1f) }
    }

    @Test
    fun theFamilyStaysClearOfTheRide() {
        val lane = rideAt(0, 0f).first.y
        for (who in 1 until SafariFamilies.MOST) for (slot in -1..30) {
            val y = behindRide(0, strollPoint(0, who, SafariFamilies.MOST, slot).y)
            assertTrue(lane - y >= 28f && y >= 76f, "$who at $y, ride at $lane")
        }
    }

    @Test
    fun aRisingShadowNeverThrowsAPokemonOffTheMap() {
        val nidorino = Ground(SpriteShadow.LARGE, 4, intArrayOf(12, 13, 12, 13), intArrayOf(4, 7, 7, 7))
        val frames = (0..3).map { footing(nidorino, 26, it, 100, 200, 1) }
        assertEquals(listOf(174, 174, 174, 174), frames.map { it.top })
        assertEquals(listOf(196, 193, 193, 193), frames.map { it.shadowY })
    }

    @Test
    fun everyPayingGuestWalksInOnce() {
        val crowd = SafariCrowd()
        assertEquals(listOf(38L, 39L, 40L), crowd.see(true, 40, 100f).map { it.id })
        assertEquals(listOf(38L, 39L, 40L, 41L), crowd.see(true, 41, 110f).map { it.id })
        assertEquals(110f, crowd.see(true, 41, 120f).last().since)
        assertEquals(listOf(498L, 499L, 500L), crowd.see(true, 500, 130f).map { it.id })
        assertTrue(SafariCrowd().see(true, 0, 0f).isEmpty())
        assertTrue(SafariCrowd().see(false, 40, 0f).isEmpty())
    }

    @Test
    fun changingPagesNeverSendsFoundersBackToTheGate() {
        val arrivals = SafariArrivals()
        val park = SafariPark()
        val empty = park.copy(plots = emptyMap())
        assertTrue(arrivals.see(0, park, 0f).isEmpty())
        assertTrue(arrivals.see(1, empty, 1f).isEmpty())
        assertTrue(arrivals.see(2, park, 2f).isEmpty())
        assertTrue(arrivals.see(1, empty, 3f).isEmpty())
        assertTrue(arrivals.see(0, park, 4f).isEmpty())
        arrivals.see(0, empty, 5f)
        assertTrue(SafariResident.NIDORAN_M in arrivals.see(0, park, 6f))
    }

    @Test
    fun everyFamilySizeHasRoomToWalkInsideTheFirstHabitat() {
        for (size in 1..SafariFamilies.most(2)) {
            for (who in 0 until size) {
                for (slot in -1..30) {
                    val point = strollPoint(0, who, size, slot)
                    assertTrue(point.x in 32f..144f && point.y in 80f..132f)
                }
            }
        }
    }
}
