package app.pokeplan.ui.world

import app.pokeplan.world.SafariFamilies
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariResident
import kotlin.test.Test
import kotlin.test.assertTrue

class SafariMapTest {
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
        for (size in 1..SafariFamilies.capacity(2)) {
            for (who in 0 until size) {
                for (slot in -1..30) {
                    val point = strollPoint(0, who, size, slot)
                    assertTrue(point.x in 32f..144f && point.y in 80f..132f)
                }
            }
        }
    }
}
