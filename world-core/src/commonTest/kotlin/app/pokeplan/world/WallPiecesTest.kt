package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WallPiecesTest {
    @Test
    fun aCornerCountsOnlyBetweenTwoSides() {
        listOf(WallPieces.BY_ROW, WallPieces.CLOCKWISE).forEach { walls ->
            assertEquals(47, walls.masks.size)
            assertEquals(walls.piece { _, _ -> false }, walls.piece { dx, dy -> dx == 1 && dy == -1 })
            assertTrue(walls.piece { dx, dy -> dx >= 0 && dy <= 0 } != walls.piece { dx, dy -> dx == 1 && dy == 0 || dx == 0 && dy == -1 })
        }
    }
}
