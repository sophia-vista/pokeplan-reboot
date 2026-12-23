package app.pokeplan.ui.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.ui.rememberFadeIn
import app.pokeplan.ui.rememberScene
import app.pokeplan.ui.theme.Pixel
import kotlin.random.Random

object TownMaps {
    val all = listOf(
        "map:pokemon-square" to "Pokémon Square (Rescue Team)",
        "map:sky-t00p01" to "Treasure Town (Explorers)",
        "map:sky-t01p01a" to "Treasure Town, south (Explorers)",
        "map:sky-t01p02a" to "Treasure Town, north (Explorers)",
    )

    fun isMap(name: String) = all.any { it.first == name }

    internal fun maskPath(name: String) = "files/maps-collision/${name.removePrefix("map:")}.txt"
}

class MapMask(val tilesWide: Int, val tilesHigh: Int, private val blocked: BooleanArray) {
    val pixelsWide: Int get() = tilesWide * TILE_PX
    val pixelsHigh: Int get() = tilesHigh * TILE_PX

    val chunksWide: Int get() = tilesWide / CHUNK
    val chunksHigh: Int get() = tilesHigh / CHUNK

    fun isBlocked(tx: Int, ty: Int) = tx !in 0 until tilesWide || ty !in 0 until tilesHigh || blocked[ty * tilesWide + tx]

    fun chunkFree(cx: Int, cy: Int): Boolean {
        for (dy in 0 until CHUNK) for (dx in 0 until CHUNK) if (isBlocked(cx * CHUNK + dx, cy * CHUNK + dy)) return false
        return true
    }

    companion object {
        const val TILE_PX = 8
        const val CHUNK = 3

        fun parse(text: String): MapMask? {
            val lines = text.lines().filter { it.isNotBlank() }
            val head = lines.firstOrNull()?.removePrefix("#")?.trim()?.split(' ')?.mapNotNull { it.toIntOrNull() } ?: return null
            if (head.size != 2 || head[0] <= 0 || head[1] <= 0 || lines.size != head[1] + 1) return null
            val rows = lines.drop(1)
            if (rows.any { it.length != head[0] }) return null
            return MapMask(head[0], head[1], BooleanArray(head[0] * head[1]) { rows[it / head[0]][it % head[0]] == '#' })
        }
    }
}

class MapView(val scale: Int, val offsetX: Int, val offsetY: Int, val cols: Int, val rows: Int) {
    companion object {
        fun of(mask: MapMask, widthPx: Float, heightPx: Float, minimum: Int): MapView {
            var scale = minimum.coerceAtLeast(1)
            while (scale * mask.pixelsWide < widthPx || scale * mask.pixelsHigh < heightPx) scale++
            val tile = (24 * scale).toFloat()
            val cols = kotlin.math.ceil(widthPx / tile).toInt().coerceIn(1, mask.chunksWide)
            val rows = kotlin.math.ceil(heightPx / tile).toInt().coerceIn(1, mask.chunksHigh)
            return MapView(scale, (mask.chunksWide - cols) / 2, mask.chunksHigh - rows, cols, rows)
        }
    }
}

internal object TownMapFloor {
    fun build(mask: MapMask, view: MapView, soft: (Cell) -> Boolean = { false }, finds: Int = 0, seed: Long = 0, home: IntRange = 0 until view.cols): DungeonFloor {
        val cells = Array(view.cols * view.rows) { i ->
            if (mask.chunkFree(view.offsetX + i % view.cols, view.offsetY + i / view.cols)) TownCell.GROUND else TownCell.WALL
        }
        val map = TownMap(view.cols, view.rows, cells)
        val door = entrance(map)
        val spots = if (finds == 0) emptyList() else {
            val random = Random(seed)
            val free = stretch(map, door).filter { it != door && !soft(it) }.sortedWith(compareBy({ it.y }, { it.x })).shuffled(random)
            (free.filter { it.x in home } + free.filterNot { it.x in home }).take(finds)
        }
        return DungeonFloor(map, listOf(DungeonFloor.Room(0, 0, view.cols, view.rows)), door, emptyMap(), spots, organic = false, soft = soft)
    }

    private fun stretch(map: TownMap, from: Cell): List<Cell> {
        if (map.at(from.x, from.y) != TownCell.GROUND) return emptyList()
        val seen = hashSetOf(from)
        val queue = ArrayDeque(listOf(from))
        val out = ArrayList<Cell>()
        while (queue.isNotEmpty()) {
            val c = queue.removeFirst()
            out += c
            for (dy in -1..1) for (dx in -1..1) {
                val n = Cell(c.x + dx, c.y + dy)
                if (n.x in 0 until map.cols && n.y in 0 until map.rows && map.at(n.x, n.y) == TownCell.GROUND && seen.add(n)) queue += n
            }
        }
        return out
    }

    fun entrance(map: TownMap): Cell {
        val seen = BooleanArray(map.cols * map.rows)
        var best = emptyList<Cell>()
        for (y in 0 until map.rows) for (x in 0 until map.cols) {
            if (seen[y * map.cols + x] || map.at(x, y) != TownCell.GROUND) continue
            val part = ArrayList<Cell>()
            val queue = ArrayDeque<Cell>().also { it += Cell(x, y); seen[y * map.cols + x] = true }
            while (queue.isNotEmpty()) {
                val c = queue.removeFirst()
                part += c
                for (dy in -1..1) for (dx in -1..1) {
                    val nx = c.x + dx
                    val ny = c.y + dy
                    if (nx !in 0 until map.cols || ny !in 0 until map.rows || seen[ny * map.cols + nx] || map.at(nx, ny) != TownCell.GROUND) continue
                    seen[ny * map.cols + nx] = true
                    queue += Cell(nx, ny)
                }
            }
            if (part.size > best.size) best = part
        }
        if (best.isEmpty()) return Cell(map.cols / 2, 0)
        val middle = map.cols / 2
        return best.minWith(compareBy<Cell> { it.y }.thenBy { kotlin.math.abs(it.x - middle) })
    }
}

@Composable
internal fun TownMapBackdrop(scene: String, view: MapView, darkness: Float, modifier: Modifier = Modifier) {
    val image = rememberScene(scene)
    val fade by rememberFadeIn(image != null)
    Canvas(modifier) {
        val picture = image ?: return@Canvas drawRect(PmdPalette.Loading)
        val tile = 24 * view.scale
        drawImage(
            picture, IntOffset.Zero, IntSize(picture.width, picture.height),
            IntOffset(-view.offsetX * tile, -view.offsetY * tile), IntSize(picture.width * view.scale, picture.height * view.scale),
            alpha = fade, filterQuality = FilterQuality.None,
        )
        if (darkness > 0f) drawRect(Pixel.Night.copy(alpha = darkness.coerceIn(0f, 1f)), Offset.Zero, Size(size.width, size.height))
    }
}
