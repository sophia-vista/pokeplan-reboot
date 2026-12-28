package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiveWallsTest {
    @Test
    fun everyNeighbourhoodHasOneOfTheFortySevenPieces() {
        assertEquals(47, DiveWalls.count)
        val around = listOf(-1 to -1, 0 to -1, 1 to -1, -1 to 0, 1 to 0, -1 to 1, 0 to 1, 1 to 1)
        for (mask in 0..255) {
            val piece = DiveWalls.piece { dx, dy -> mask shr around.indexOf(dx to dy) and 1 == 1 }
            assertTrue(piece in 0 until DiveWalls.count)
        }
    }

    @Test
    fun aCornerCountsOnlyBetweenTwoSides() {
        listOf(WallPieces.BY_ROW, WallPieces.CLOCKWISE).forEach { walls ->
            assertEquals(47, walls.masks.size)
            assertEquals(walls.piece { _, _ -> false }, walls.piece { dx, dy -> dx == 1 && dy == -1 })
            assertTrue(walls.piece { dx, dy -> dx >= 0 && dy <= 0 } != walls.piece { dx, dy -> dx == 1 && dy == 0 || dx == 0 && dy == -1 })
        }
    }

    @Test
    fun aThinWallIsNotTheSolidMiddle() {
        val solid = DiveWalls.piece { _, _ -> true }
        assertTrue(DiveWalls.piece { dx, _ -> dx == 0 } != solid)
        assertTrue(DiveWalls.piece { _, dy -> dy == 0 } != solid)
    }
}
