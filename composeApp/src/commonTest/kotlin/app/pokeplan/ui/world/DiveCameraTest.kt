package app.pokeplan.ui.world

import app.pokeplan.world.DeepDive
import app.pokeplan.world.DiveRoom
import app.pokeplan.world.DiveSpot
import kotlin.test.Test
import kotlin.test.assertEquals

class DiveCameraTest {
    private val hall = List(14) { y -> if (y == 0 || y == 13) "#".repeat(30) else "#" + ".".repeat(28) + "#" }

    private fun at(spot: DiveSpot, room: DiveRoom) =
        DeepDive.start(hall, DiveSpot(27, 11), 1, 393, rooms = listOf(room)).let { it.copy(hero = it.hero.copy(spot = spot)) }

    @Test
    fun aRoomThatFitsStaysCentred() {
        val camera = diveCamera(at(DiveSpot(2, 2), DiveRoom(2, 2, 6, 5)), 11f, 13f)
        assertEquals(4.5f, camera.x)
        assertEquals(4f, camera.y)
    }

    @Test
    fun aRoomWiderThanTheViewScrollsButShowsNothingPastItsWalls() {
        val room = DiveRoom(2, 2, 20, 5)
        assertEquals(6f, diveCamera(at(DiveSpot(2, 2), room), 11f, 13f).x)
        assertEquals(17f, diveCamera(at(DiveSpot(21, 2), room), 11f, 13f).x)
    }

    @Test
    fun aHallwayFollowsTheHero() {
        val camera = diveCamera(at(DiveSpot(20, 9), DiveRoom(2, 2, 4, 4)), 11f, 13f)
        assertEquals(20f, camera.x)
        assertEquals(9f, camera.y)
    }
}
