package app.pokeplan.ui

import app.pokeplan.ui.world.onRoute
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class RescueRouteTest {
    @Test
    fun walkersStayOnTheRoadAndTheYardPath() {
        for (step in 0..4000) {
            val spot = onRoute(step.toFloat()).first
            val road = abs(spot.y - 366f) < 1f && spot.x in 40f..512f
            val path = abs(spot.x - 276f) < 1f && spot.y in 232f..432f
            val cut = spot.x in 212f..276f && abs((spot.y - 366f) - (spot.x - 212f) * 66f / 64f) < 1.5f
            assertTrue(road || path || cut, "off the path at $spot")
        }
    }
}
