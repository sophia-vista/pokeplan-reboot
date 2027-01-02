package app.pokeplan.ui.world

import app.pokeplan.ui.launcher.TownScenes
import app.pokeplan.ui.launcher.TownTiles
import app.pokeplan.world.Dungeons
import app.pokeplan.world.DiveRun
import app.pokeplan.world.WorldLayer
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class RescueRoomTest {
    private val sizes = listOf(1022f to 562f, 1018f to 600f, 681f to 400f, 1363f to 700f, 1003f to 525f, 1576f to 400f, 340f to 200f)

    @Test
    fun theRoomIsCentredWithASquareInTheMiddle() {
        for ((w, h) in sizes) {
            val room = RescueRoom(w, h, 162, 16)
            assertEquals(1, room.cols % 2, "$w x $h")
            assertTrue(abs(room.middle(room.foe) - w / 2) <= 1f, "$w x $h foe at ${room.middle(room.foe)}")
            assertTrue(room.left <= 0 && room.top <= 0 && room.left + room.cols * room.tile >= w - 1 && room.top + room.rows * room.tile >= h - 1, "$w x $h is filled")
        }
    }

    @Test
    fun everyPokemonStandsOnItsOwnFloorSquare() {
        for ((w, h) in sizes) for (floor in 1..240) for (count in 1..6) {
            val room = RescueRoom(w, h, floor, (floor - 1) / 10)
            val spots = room.fighters(count) + room.foe
            assertEquals(count + 1, spots.toSet().size)
            for (spot in spots) {
                assertTrue(!room.isWall(spot.x, spot.y), "$w x $h floor $floor, $count fighters, $spot")
                assertTrue(room.middle(spot) in 0f..w && room.feet(spot) in 0f..h, "$spot is in view")
            }
            assertEquals(room.fighters(count).map { room.cols - 1 - it.x }.toSet(), room.fighters(count).map { it.x }.toSet(), "evenly either side")
        }
    }

    @Test
    fun aRoomIsMadeOnceUntilItChanges() {
        val rooms = RescueRooms()
        val room = rooms.at(1022f, 562f, 5, 0)
        assertSame(room, rooms.at(1022f, 562f, 5, 0))
        assertTrue(room !== rooms.at(1022f, 562f, 6, 0))
    }

    @Test
    fun everyPlaceThatDrawsAFloorHasItsOwnSettings() {
        val scenes = (TownScenes.dungeons + TownScenes.rescueTeam + TownScenes.explorers).map { it.first }
        val places = scenes + Dungeons.all.map { dungeonTiles(it.id) } + DiveRun.places.map { it.tiles } + WorldLayer.entries.map { regionFace(it).tiles }
        assertEquals(emptyList(), places.filter { TownTiles.place(it) == null })
    }

    @Test
    fun everyRegionShowsALegendInOneOfItsOwnPlaces() {
        for (layer in WorldLayer.entries) assertTrue(regionFace(layer).place in Dungeons.of(layer).map { it.id }, layer.id)
    }
}
