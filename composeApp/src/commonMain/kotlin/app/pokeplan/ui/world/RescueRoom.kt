package app.pokeplan.ui.world

import app.pokeplan.ui.launcher.Autotile
import app.pokeplan.ui.launcher.Cell
import app.pokeplan.ui.launcher.TownCell
import app.pokeplan.ui.launcher.townMap
import app.pokeplan.world.floor.FloorGenerator
import kotlin.math.ceil
import kotlin.math.roundToInt

internal class RescueRoom(val width: Float, val height: Float, val floor: Int, val band: Int) {
    val pixel = minOf((width / (ATLAS_TILE * ACROSS)).roundToInt(), (height / (ATLAS_TILE * DOWN)).roundToInt()).coerceAtLeast(1)
    val tile = ATLAS_TILE * pixel
    val cols = ceil(width / tile).toInt() or 1
    val rows = ceil(height / tile).toInt().coerceAtLeast(LEAST_DOWN)
    val left = ((width - cols * tile) / 2).roundToInt()
    val top = ((height - rows * tile) / 2).roundToInt()
    val map = FloorGenerator.arena(cols, rows, floor.toLong()).townMap()

    private val pieces = IntArray(cols * rows * 2).also { out ->
        for (y in 0 until rows) for (x in 0 until cols) {
            val (across, down) = if (map.at(x, y) == TownCell.WALL) Autotile.piece(map, x, y, band) else map.atlas(x, y, band)
            out[(y * cols + x) * 2] = across
            out[(y * cols + x) * 2 + 1] = down
        }
    }

    fun isWall(x: Int, y: Int): Boolean = map.at(x, y) == TownCell.WALL
    fun across(x: Int, y: Int): Int = pieces[(y * cols + x) * 2]
    fun down(x: Int, y: Int): Int = pieces[(y * cols + x) * 2 + 1]

    val foe: Cell get() = Cell(cols / 2, rows - 4)

    fun fighters(count: Int): List<Cell> = (0 until count).map { at ->
        val back = count <= PER_ROW || at >= PER_ROW
        val inRow = if (count <= PER_ROW) count else if (back) count - PER_ROW else PER_ROW
        Cell(cols / 2 + 2 * (at % PER_ROW) - (inRow - 1), if (back) rows - 2 else rows - 3)
    }

    fun middle(cell: Cell): Float = left + (cell.x + 0.5f) * tile
    fun feet(cell: Cell): Float = top + (cell.y + FEET) * tile

    companion object {
        const val ACROSS = 11
        const val DOWN = 6
        const val LEAST_DOWN = 5
        const val PER_ROW = 3
        const val FEET = 0.75f
    }
}

internal class RescueRooms {
    private var made: RescueRoom? = null

    fun at(width: Float, height: Float, floor: Int, band: Int): RescueRoom =
        made?.takeIf { it.width == width && it.height == height && it.floor == floor && it.band == band } ?: RescueRoom(width, height, floor, band).also { made = it }
}
