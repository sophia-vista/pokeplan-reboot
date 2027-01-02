package app.pokeplan.world.floor

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class FloorTile { WALL, FLOOR, WATER }

enum class FloorLayout { SMALL, MEDIUM, LARGE, OUTER_RING, CROSSROADS, LINE, CROSS, BEETLE, OUTER_ROOMS }

data class FloorRect(val x: Int, val y: Int, val w: Int, val h: Int) {
    val right: Int get() = x + w
    val bottom: Int get() = y + h
    fun has(cx: Int, cy: Int) = cx in x until right && cy in y until bottom
}

data class FloorStyle(
    val organic: Boolean = true,
    val layout: FloorLayout? = null,
    val connectivity: Int = 15,
    val deadEnds: Boolean = false,
    val extraHallways: Int = 5,
    val roomDensity: Int = 6,
    val structures: Int = 1,
    val shopChance: Int = 0,
    val houseChance: Int = 0,
    val water: Boolean = true,
    val lakes: Int = 0,
) {
    fun acrossPages(): FloorStyle = if (layout == FloorLayout.SMALL || layout == FloorLayout.MEDIUM) copy(layout = FloorLayout.LARGE) else this
}

class GeneratedFloor(
    val cols: Int,
    val rows: Int,
    private val tiles: Array<FloorTile>,
    val rooms: List<FloorRect>,
    val layout: FloorLayout?,
    val shop: FloorRect? = null,
    val monsterHouse: FloorRect? = null,
) {
    fun at(x: Int, y: Int): FloorTile = if (x in 0 until cols && y in 0 until rows) tiles[y * cols + x] else FloorTile.WALL
}

object FloorGenerator {
    private const val CELL_W = 9
    private const val CELL_H = 8
    private const val TRIES = 10
    private const val MIN_ROOM_TILES = 30
    private const val MERGE_PERCENT = 5
    private const val PLAIN_PERCENT = 60
    private const val STRUCTURE_PERCENT = 80
    private const val GAME_SQUARES = 56 * 32
    private const val LAKE = 10
    private const val LAKE_BITES = 80

    fun generate(cols: Int, rows: Int, seed: Long, style: FloorStyle = FloorStyle()): GeneratedFloor {
        val random = Random(seed)
        repeat(TRIES) { attempt ->
            val build = Build(cols, rows, random, if (attempt < TRIES / 2) style else style.copy(structures = 0))
            val made = build.run(pick(cols, rows, random, style.layout))
            if (made != null) return made
        }
        return Build(cols, rows, random, style).single()
    }

    private fun fits(layout: FloorLayout, cols: Int, rows: Int): Boolean = when (layout) {
        FloorLayout.SMALL, FloorLayout.MEDIUM, FloorLayout.LARGE -> true
        FloorLayout.OUTER_RING -> cols >= 48 && rows >= 28
        FloorLayout.CROSSROADS -> cols >= 45 && rows >= 28
        FloorLayout.LINE -> cols >= 45 && rows in 14..40
        FloorLayout.CROSS -> cols >= 45 && rows >= 26
        FloorLayout.BEETLE -> cols >= 45 && rows >= 26
        FloorLayout.OUTER_ROOMS -> cols >= 3 * CELL_W && rows >= 3 * CELL_H
    }

    private fun pick(cols: Int, rows: Int, random: Random, asked: FloorLayout?): FloorLayout {
        if (asked != null) return if (fits(asked, cols, rows)) asked else FloorLayout.LARGE
        if (random.nextInt(100) < 70) return FloorLayout.LARGE
        return FloorLayout.entries.filter { fits(it, cols, rows) }.random(random)
    }

    fun band(cols: Int, rows: Int, seed: Long, firstFloor: Int, floorRows: Int): GeneratedFloor {
        val random = Random(seed)
        val tiles = Array(cols * rows) { FloorTile.WALL }
        val below = firstFloor + floorRows
        fun open(x: Int, y: Int) {
            if (x in 0 until cols && y in 0 until rows) tiles[y * cols + x] = FloorTile.FLOOR
        }
        for (x in 0 until cols) for (y in firstFloor until min(below, rows)) open(x, y)
        var x = 2 + random.nextInt(3)
        while (x < cols - 5) {
            val width = 2 + random.nextInt(3)
            if (below < rows - 1 && random.nextInt(100) < 55) for (c in x until min(x + width, cols - 2)) open(c, below)
            x += width + 2 + random.nextInt(4)
        }
        var mouth = 4 + random.nextInt(5)
        while (mouth < cols - 4) {
            val down = firstFloor < 3 || random.nextBoolean()
            val step = if (down) 1 else -1
            var y = if (down) below else firstFloor - 1
            var at = mouth
            var run = 2 + random.nextInt(3)
            while (y in 1 until rows - 1) {
                open(at, y)
                if (--run == 0) {
                    val turn = if (random.nextBoolean()) 1 else -1
                    repeat(2 + random.nextInt(2)) { at = (at + turn).coerceIn(2, cols - 3); open(at, y) }
                    run = 3 + random.nextInt(3)
                }
                y += step
            }
            mouth += 9 + random.nextInt(6)
        }
        repeat(cols / 10) {
            val w = 2 + random.nextInt(3)
            val h = 2 + random.nextInt(2)
            val px = random.nextInt(2, max(3, cols - w - 2))
            val py = random.nextInt(0, max(1, rows - h))
            val clear = (py - 1..py + h).all { cy -> (px - 1..px + w).all { cx -> cy !in 0 until rows || cx !in 0 until cols || tiles[cy * cols + cx] == FloorTile.WALL } }
            if (clear) for (cy in py until py + h) for (cx in px until px + w) tiles[cy * cols + cx] = FloorTile.WATER
        }
        return GeneratedFloor(cols, rows, tiles, listOf(FloorRect(0, firstFloor, cols, floorRows)), null)
    }

    fun hall(cols: Int, rows: Int, seed: Long): GeneratedFloor {
        val random = Random(seed)
        val tiles = Array(cols * rows) { FloorTile.FLOOR }
        for (left in listOf(true, false)) {
            fun wall(y: Int, across: Int) = repeat(across) { tiles[y * cols + if (left) it else cols - 1 - it] = FloorTile.WALL }
            val top = random.nextInt(2, 4)
            wall(0, top)
            wall(1, random.nextInt(top - 1, top + 1))
            wall(rows - 1, random.nextInt(1, 3))
        }
        return GeneratedFloor(cols, rows, tiles, listOf(FloorRect(0, 0, cols, rows)), null)
    }

    fun arena(cols: Int, rows: Int, seed: Long): GeneratedFloor {
        val random = Random(seed)
        val tiles = Array(cols * rows) { FloorTile.FLOOR }
        for (x in 0 until cols) { tiles[x] = FloorTile.WALL; tiles[(rows - 1) * cols + x] = FloorTile.WALL }
        for (y in 0 until rows) { tiles[y * cols] = FloorTile.WALL; tiles[y * cols + cols - 1] = FloorTile.WALL }
        val doorstep = HashSet<Pair<Int, Int>>()
        if (cols > 4) {
            val x = random.nextInt(2, cols - 2)
            tiles[x] = FloorTile.FLOOR
            doorstep += x to 1
        }
        if (rows > 4) {
            val y = random.nextInt(2, rows - 2)
            val onLeft = random.nextBoolean()
            tiles[y * cols + if (onLeft) 0 else cols - 1] = FloorTile.FLOOR
            doorstep += (if (onLeft) 1 else cols - 2) to y
        }
        fun wall(x: Int, y: Int): Boolean {
            if (x !in 1 until cols - 1 || y !in 1 until rows - 1 || x to y in doorstep) return false
            tiles[y * cols + x] = FloorTile.WALL
            return true
        }
        for ((cx, sx) in listOf(1 to 1, cols - 2 to -1)) for ((cy, sy) in listOf(1 to 1, rows - 2 to -1)) {
            val across = random.nextInt(0, max(1, min(3, cols / 4)))
            val made = (0 until across).takeWhile { wall(cx + it * sx, cy) }.size
            if (made > 0 && rows > 4 && random.nextBoolean()) wall(cx, cy + sy)
        }
        return GeneratedFloor(cols, rows, tiles, listOf(FloorRect(1, 1, cols - 2, rows - 2)), null)
    }

    private class Cell {
        var valid = true
        var isRoom = true
        var x0 = 0
        var y0 = 0
        var x1 = 0
        var y1 = 0
        var connected = false
        var merged = false
        var absorbed = false
        var imperfect = false
        var structure = false
        var built = false
        var shop = false
        var right = false
        var left = false
        var up = false
        var down = false
    }

    private class Build(val cols: Int, val rows: Int, val random: Random, val style: FloorStyle) {
        private val tiles = Array(cols * rows) { FloorTile.WALL }
        private val room = IntArray(cols * rows) { -1 }
        private var gx = 1
        private var gy = 1
        private var grid = emptyArray<Array<Cell>>()
        private var listX = IntArray(0)
        private var listY = IntArray(0)
        private var budget = style.structures
        private var shop: FloorRect? = null
        private var house: FloorRect? = null

        private fun inside(x: Int, y: Int) = x in 1 until cols - 1 && y in 1 until rows - 1
        private fun open(x: Int, y: Int) = x in 0 until cols && y in 0 until rows && tiles[y * cols + x] == FloorTile.FLOOR
        private fun set(x: Int, y: Int, tile: FloorTile) {
            if (inside(x, y)) tiles[y * cols + x] = tile
        }
        private fun between(from: Int, to: Int) = if (to > from) random.nextInt(from, to) else from
        private fun below(n: Int) = if (n > 0) random.nextInt(n) else 0
        private fun share(n: Int) = if (n <= 0) 0 else (n * min(cols * rows, GAME_SQUARES) + GAME_SQUARES / 2).div(GAME_SQUARES).coerceAtLeast(1)

        fun single(): GeneratedFloor {
            val rect = FloorRect(1, 1, max(1, cols - 2), max(1, rows - 2))
            for (y in rect.y until rect.bottom) for (x in rect.x until rect.right) set(x, y, FloorTile.FLOOR)
            return GeneratedFloor(cols, rows, tiles, listOf(rect), null)
        }

        fun run(layout: FloorLayout): GeneratedFloor? {
            var water = false
            when (layout) {
                FloorLayout.SMALL, FloorLayout.MEDIUM, FloorLayout.LARGE -> {
                    val most = min(6, max(1, cols / CELL_W))
                    val tall = min(4, max(1, rows / CELL_H))
                    val wide = when (layout) {
                        FloorLayout.SMALL -> min(4, most)
                        FloorLayout.MEDIUM -> min(4, most)
                        else -> between(min(2, most), most + 1)
                    }
                    even(wide, between(min(2, tall), tall + 1))
                    if (layout != FloorLayout.LARGE) {
                        val used = if (layout == FloorLayout.SMALL) (gx + 1) / 2 else max(1, gx * 3 / 4)
                        for (x in used until gx) for (y in 0 until gy) grid[x][y].valid = false
                    }
                    assignRooms()
                    createRooms()
                    walk()
                    connect(merge = true)
                    finish()
                    water = true
                }
                FloorLayout.OUTER_RING -> {
                    fixed(intArrayOf(0, 5, 16, 28, 39, 51, 56), intArrayOf(2, 7, 16, 25, 30))
                    for (x in 0 until gx) for (y in 0 until gy) grid[x][y].isRoom = x in 1 until gx - 1 && y in 1 until gy - 1
                    createRooms()
                    for (x in 0 until gx - 1) { link(x, 0, 1, 0); link(x, gy - 1, 1, 0) }
                    for (y in 0 until gy - 1) { link(0, y, 0, 1); link(gx - 1, y, 0, 1) }
                    walk()
                    connect(merge = true)
                    finish()
                    water = true
                }
                FloorLayout.CROSSROADS -> {
                    fixed(intArrayOf(0, 11, 22, 33, 44, 56), intArrayOf(1, 9, 16, 23, 31))
                    for (x in 0 until gx) for (y in 0 until gy) grid[x][y].isRoom = x == 0 || y == 0 || x == gx - 1 || y == gy - 1
                    for ((x, y) in listOf(0 to 0, gx - 1 to 0, 0 to gy - 1, gx - 1 to gy - 1)) grid[x][y].valid = false
                    createRooms()
                    for (x in 1 until gx - 1) for (y in 0 until gy - 1) link(x, y, 0, 1)
                    for (y in 1 until gy - 1) for (x in 0 until gx - 1) link(x, y, 1, 0)
                    connect(merge = false)
                    finish()
                    water = true
                }
                FloorLayout.LINE -> {
                    fixed(intArrayOf(0, 11, 22, 33, 44, 56), intArrayOf(4, 15))
                    assignRooms()
                    createRooms()
                    walk()
                    connect(merge = false)
                    finish()
                    water = true
                }
                FloorLayout.CROSS -> {
                    fixed(intArrayOf(11, 22, 33, 44), intArrayOf(2, 11, 20, 30))
                    for ((x, y) in listOf(0 to 0, 2 to 0, 0 to 2, 2 to 2)) grid[x][y].valid = false
                    createRooms()
                    link(0, 1, 1, 0); link(1, 1, 1, 0); link(1, 0, 0, 1); link(1, 1, 0, 1)
                    connect(merge = false)
                    finish()
                }
                FloorLayout.BEETLE -> {
                    fixed(intArrayOf(5, 15, 35, 50), intArrayOf(2, 11, 20, 30))
                    createRooms()
                    for (y in 0 until 3) { link(0, y, 1, 0); link(1, y, 1, 0) }
                    connect(merge = false)
                    mergeColumn(1)
                    finish()
                }
                FloorLayout.OUTER_ROOMS -> {
                    val most = min(6, max(3, cols / CELL_W))
                    val tall = min(4, max(3, rows / CELL_H))
                    even(between(3, most + 1), between(3, tall + 1))
                    for (x in 1 until gx - 1) for (y in 1 until gy - 1) grid[x][y].valid = false
                    createRooms()
                    for (x in 0 until gx - 1) { link(x, 0, 1, 0); link(x, gy - 1, 1, 0) }
                    for (y in 0 until gy - 1) { link(0, y, 0, 1); link(gx - 1, y, 0, 1) }
                    connect(merge = true)
                    finish()
                    water = true
                }
            }
            if (water && style.organic && style.water) {
                terrain()
                repeat(share(style.lakes)) { lake() }
            }
            val rects = grid.flatten().filter { it.valid && it.isRoom && !it.absorbed && it.connected }.map { FloorRect(it.x0, it.y0, it.x1 - it.x0, it.y1 - it.y0) }
            if (rects.size < 2 || rects.sumOf { r -> (r.y until r.bottom).sumOf { y -> (r.x until r.right).count { x -> open(x, y) } } } < MIN_ROOM_TILES) return null
            if (!whole()) return null
            return GeneratedFloor(cols, rows, tiles, rects, layout, shop, house)
        }

        private fun whole(): Boolean {
            val total = tiles.count { it == FloorTile.FLOOR }
            val first = tiles.indexOfFirst { it == FloorTile.FLOOR }
            if (first < 0) return false
            val seen = hashSetOf(first)
            val queue = ArrayDeque(listOf(first))
            while (queue.isNotEmpty()) {
                val at = queue.removeFirst()
                for (next in intArrayOf(at - 1, at + 1, at - cols, at + cols)) {
                    if (next in tiles.indices && tiles[next] == FloorTile.FLOOR && seen.add(next)) queue.add(next)
                }
            }
            return seen.size == total
        }

        private fun even(wide: Int, tall: Int) {
            gx = wide
            gy = tall
            listX = IntArray(gx + 1) { it * (cols / gx) }
            listY = IntArray(gy + 1) { it * (rows / gy) }
            grid = Array(gx) { Array(gy) { Cell() } }
        }

        private fun fixed(x: IntArray, y: IntArray) {
            listX = IntArray(x.size) { x[it] * cols / 56 }
            listY = IntArray(y.size) { y[it] * rows / 32 }
            gx = x.size - 1
            gy = y.size - 1
            grid = Array(gx) { Array(gy) { Cell() } }
        }

        private fun link(x: Int, y: Int, dx: Int, dy: Int) {
            val a = grid[x][y]
            val b = grid[x + dx][y + dy]
            if (!a.valid || !b.valid) return
            if (dx == 1) { a.right = true; b.left = true } else { a.down = true; b.up = true }
        }

        private fun assignRooms() {
            val cells = grid.flatten()
            val wanted = (style.roomDensity + below(3)).coerceAtLeast(2)
            val chosen = BooleanArray(cells.size) { it < wanted }
            chosen.shuffle(random)
            cells.forEachIndexed { i, cell -> cell.isRoom = cell.valid && chosen[i] }
            val open = cells.filter { it.valid }
            if (open.count { it.isRoom } < 2) open.shuffled(random).take(2).forEach { it.isRoom = true }
        }

        private fun createRooms() {
            var number = 0
            for (y in 0 until gy) for (x in 0 until gx) {
                val cell = grid[x][y]
                if (!cell.valid) continue
                val minX = listX[x] + 2
                val minY = listY[y] + 2
                val rangeX = max(1, listX[x + 1] - listX[x] - 4)
                val rangeY = max(1, listY[y + 1] - listY[y] - 3)
                if (cell.isRoom) {
                    var w = min(rangeX, between(5, rangeX))
                    var h = min(rangeY, between(4, rangeY))
                    if ((w or 1) < rangeX) w = w or 1
                    if ((h or 1) < rangeY) h = h or 1
                    w = max(1, min(w, h * 3 / 2))
                    h = max(1, min(h, w * 3 / 2))
                    cell.x0 = minX + below(rangeX - w)
                    cell.y0 = minY + below(rangeY - h)
                    cell.x1 = min(cols - 1, cell.x0 + w)
                    cell.y1 = min(rows - 1, cell.y0 + h)
                    for (cx in cell.x0 until cell.x1) for (cy in cell.y0 until cell.y1) if (inside(cx, cy)) {
                        set(cx, cy, FloorTile.FLOOR)
                        room[cy * cols + cx] = number
                    }
                    var imperfect = style.organic
                    var structure = budget > 0 && random.nextInt(100) < STRUCTURE_PERCENT
                    if (imperfect && structure) {
                        if (random.nextBoolean()) imperfect = false else structure = false
                    }
                    cell.imperfect = imperfect
                    cell.structure = structure
                    number++
                } else {
                    val px = between(minX + if (x == 0) 1 else 2, minX + rangeX - if (x == gx - 1) 2 else 4).coerceIn(1, cols - 2)
                    val py = between(minY + if (y == 0) 1 else 2, minY + rangeY - if (y == gy - 1) 2 else 4).coerceIn(1, rows - 2)
                    cell.x0 = px
                    cell.y0 = py
                    cell.x1 = px + 1
                    cell.y1 = py + 1
                    set(px, py, FloorTile.FLOOR)
                }
            }
        }

        private fun walk() {
            var x = below(gx)
            var y = below(gy)
            while (!grid[x][y].valid) { x = below(gx); y = below(gy) }
            var way = below(4)
            val steps = listOf(1 to 0, 0 to -1, -1 to 0, 0 to 1)
            fun inGrid(cx: Int, cy: Int) = cx in 0 until gx && cy in 0 until gy
            repeat(style.connectivity) {
                if (random.nextInt(8) < 4) way = below(4)
                var turned = 0
                while (turned < 4 && !inGrid(x + steps[way % 4].first, y + steps[way % 4].second)) { way++; turned++ }
                val (dx, dy) = steps[way % 4]
                if (inGrid(x + dx, y + dy) && grid[x][y].valid && grid[x + dx][y + dy].valid) {
                    link(min(x, x + dx), min(y, y + dy), abs(dx), abs(dy))
                    x += dx
                    y += dy
                }
            }
            if (style.deadEnds) return
            var more = true
            while (more) {
                more = false
                for (cx in 0 until gx) for (cy in 0 until gy) {
                    val cell = grid[cx][cy]
                    if (!cell.valid || cell.isRoom) continue
                    if (listOf(cell.right, cell.left, cell.up, cell.down).count { it } != 1) continue
                    val free = steps.filter { (dx, dy) ->
                        inGrid(cx + dx, cy + dy) && grid[cx + dx][cy + dy].valid &&
                            !(dx == 1 && cell.right || dx == -1 && cell.left || dy == -1 && cell.up || dy == 1 && cell.down)
                    }
                    val (dx, dy) = free.randomOrNull(random) ?: continue
                    link(min(cx, cx + dx), min(cy, cy + dy), abs(dx), abs(dy))
                    more = true
                }
            }
        }

        private fun pointIn(cell: Cell): Pair<Int, Int> =
            if (cell.isRoom) between(cell.x0 + 1, cell.x1 - 1) to between(cell.y0 + 1, cell.y1 - 1) else cell.x0 to cell.y0

        private fun dig(x: Int, y: Int, endX: Int, endY: Int, vertical: Boolean, turnX: Int, turnY: Int) {
            var cx = x
            var cy = y
            var stopped = false
            fun carve() {
                if (stopped) return
                if (!open(cx, cy)) set(cx, cy, FloorTile.FLOOR) else if (cx != x || cy != y) stopped = true
            }
            fun toX(goal: Int) {
                var guard = 0
                while (!stopped && cx != goal && guard++ < cols) { carve(); if (!stopped) cx += if (cx < goal) 1 else -1 }
            }
            fun toY(goal: Int) {
                var guard = 0
                while (!stopped && cy != goal && guard++ < cols) { carve(); if (!stopped) cy += if (cy < goal) 1 else -1 }
            }
            if (vertical) { toY(turnY); toX(endX); toY(endY) } else { toX(turnX); toY(endY); toX(endX) }
            carve()
        }

        private fun join(x: Int, y: Int, dx: Int, dy: Int) {
            val a = grid[x][y]
            val b = grid[x + dx][y + dy]
            val (ax, ay) = pointIn(a)
            val (bx, by) = pointIn(b)
            when {
                dy < 0 -> dig(ax, a.y0, bx, b.y1 - 1, true, listX[x], listY[y])
                dy > 0 -> dig(ax, a.y1 - 1, bx, b.y0, true, listX[x], listY[y + 1] - 1)
                dx < 0 -> dig(a.x0, ay, b.x1 - 1, by, false, listX[x], listY[y])
                else -> dig(a.x1 - 1, ay, b.x0, by, false, listX[x + 1] - 1, listY[y])
            }
            a.connected = true
            b.connected = true
        }

        private fun connect(merge: Boolean) {
            for (x in 0 until gx) for (y in 0 until gy) {
                val cell = grid[x][y]
                if (!cell.valid) continue
                if (cell.right && x < gx - 1) join(x, y, 1, 0)
                if (cell.down && y < gy - 1) join(x, y, 0, 1)
            }
            if (!merge) return
            for (x in 0 until gx) for (y in 0 until gy) {
                if (random.nextInt(100) >= MERGE_PERCENT && random.nextInt(100) >= MERGE_PERCENT) continue
                if (!mergeable(grid[x][y])) continue
                val (dx, dy) = listOf(-1 to 0, 0 to -1, 1 to 0, 0 to 1).random(random)
                if (x + dx !in 0 until gx || y + dy !in 0 until gy || !mergeable(grid[x + dx][y + dy])) continue
                absorb(grid[x][y], grid[x + dx][y + dy])
            }
        }

        private fun mergeable(c: Cell) = c.valid && c.connected && !c.merged && !c.structure && c.isRoom

        private fun absorb(keep: Cell, gone: Cell) {
            val x0 = min(keep.x0, gone.x0)
            val y0 = min(keep.y0, gone.y0)
            val x1 = max(keep.x1, gone.x1)
            val y1 = max(keep.y1, gone.y1)
            for (x in x0 until x1) for (y in y0 until y1) set(x, y, FloorTile.FLOOR)
            keep.x0 = x0; keep.y0 = y0; keep.x1 = x1; keep.y1 = y1
            keep.merged = true
            gone.merged = true
            gone.absorbed = true
        }

        private fun mergeColumn(x: Int) {
            absorb(grid[x][0], grid[x][1])
            absorb(grid[x][0], grid[x][2])
        }

        private fun finish() {
            ensureConnected()
            placeShop()
            placeHouse()
            extraHallways()
            imperfections()
            structures()
        }

        private fun ensureConnected() {
            for (x in 0 until gx) for (y in 0 until gy) {
                val cell = grid[x][y]
                if (!cell.valid || cell.absorbed || cell.connected) continue
                val near = listOf(0 to -1, 0 to 1, -1 to 0, 1 to 0).firstOrNull { (dx, dy) ->
                    x + dx in 0 until gx && y + dy in 0 until gy && grid[x + dx][y + dy].let { it.valid && !it.merged && it.connected }
                }
                if (cell.isRoom && near != null) join(x, y, near.first, near.second)
            }
            for (cell in grid.flatten()) {
                if (!cell.valid || cell.absorbed || cell.connected) continue
                for (x in cell.x0 until cell.x1) for (y in cell.y0 until cell.y1) set(x, y, FloorTile.WALL)
            }
        }

        private fun plain(c: Cell) = c.valid && c.connected && c.isRoom && !c.merged && !c.shop && !c.built

        private fun placeShop() {
            if (style.shopChance <= random.nextInt(100)) return
            val cell = grid.flatten().filter { plain(it) && !it.structure && it.x1 - it.x0 >= 5 && it.y1 - it.y0 >= 4 }.randomOrNull(random) ?: return
            cell.shop = true
            cell.imperfect = false
            val tall = max(2, cell.y1 - cell.y0 - 2)
            shop = FloorRect(cell.x0 + 1, cell.y0 + 1, cell.x1 - cell.x0 - 2, min(tall, cell.y1 - cell.y0 - 1))
        }

        private fun placeHouse() {
            if (shop != null || style.houseChance <= random.nextInt(100)) return
            val cell = grid.flatten().filter { plain(it) && !it.structure }.randomOrNull(random) ?: return
            cell.imperfect = false
            cell.structure = false
            house = FloorRect(cell.x0, cell.y0, cell.x1 - cell.x0, cell.y1 - cell.y0)
        }

        private fun extraHallways() {
            val steps = listOf(0 to 1, 1 to 0, 0 to -1, -1 to 0)
            repeat(share(style.extraHallways)) {
                val x = below(gx)
                val y = below(gy)
                val cell = grid[x][y]
                if (!cell.valid || !cell.isRoom || !cell.connected) return@repeat
                var cx = between(cell.x0, cell.x1)
                var cy = between(cell.y0, cell.y1)
                var way = below(4)
                repeat(3) {
                    if (way == 0 && y >= gy - 1) way = 1
                    if (way == 1 && x >= gx - 1) way = 2
                    if (way == 2 && y <= 0) way = 3
                    if (way == 3 && x <= 0) way = 0
                }
                val own = if (inside(cx, cy)) room[cy * cols + cx] else -1
                while (inside(cx, cy) && room[cy * cols + cx] == own) { cx += steps[way].first; cy += steps[way].second }
                while (open(cx, cy)) { cx += steps[way].first; cy += steps[way].second }
                if (cx !in 2 until cols - 2 || cy !in 2 until rows - 2) return@repeat
                fun beside(turn: Int) = steps[(way + turn) % 4].let { open(cx + it.first, cy + it.second) }
                if (beside(1) || beside(3)) return@repeat
                var stride = below(3) + 3
                var guard = 0
                while (guard++ < cols && cx in 2 until cols - 2 && cy in 2 until rows - 2 && !open(cx, cy)) {
                    val square = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1).any { (dx, dy) -> open(cx + dx, cy) && open(cx + dx, cy + dy) && open(cx, cy + dy) }
                    if (!square) set(cx, cy, FloorTile.FLOOR)
                    if (beside(1) || beside(3)) break
                    if (--stride == 0) {
                        stride = below(3) + 3
                        way = (way + if (random.nextBoolean()) 1 else 3) % 4
                    }
                    cx += steps[way].first
                    cy += steps[way].second
                }
            }
        }

        private fun imperfections() {
            for (cell in grid.flatten()) {
                if (!cell.valid || cell.absorbed || cell.merged || !cell.connected || !cell.isRoom || !cell.imperfect) continue
                if (random.nextInt(100) < PLAIN_PERCENT) continue
                val length = max(1, (cell.x1 - cell.x0 + cell.y1 - cell.y0) / 4)
                repeat(length * 2) { i ->
                    val corner = below(4)
                    val sx = if (corner == 0 || corner == 3) 1 else -1
                    val sy = if (corner < 2) 1 else -1
                    var x = if (sx == 1) cell.x0 else cell.x1 - 1
                    var y = if (sy == 1) cell.y0 else cell.y1 - 1
                    var tries = 0
                    while (tries++ < 10 && x in cell.x0 until cell.x1 && y in cell.y0 until cell.y1 && !open(x, y)) {
                        if (i % 2 == 0) x += sx else y += sy
                    }
                    if (open(x, y) && !open(x - sx, y) && !open(x, y - sy) && !hallwayNear(x, y)) set(x, y, FloorTile.WALL)
                }
            }
        }

        private fun hallwayNear(x: Int, y: Int): Boolean =
            (y - 2..y + 2).any { cy -> (x - 2..x + 2).any { cx -> open(cx, cy) && room[cy * cols + cx] < 0 } }

        private fun structures() {
            for (cell in grid.flatten()) {
                if (budget <= 0) return
                if (!plain(cell) || !cell.structure) continue
                val w = cell.x1 - cell.x0
                val h = cell.y1 - cell.y0
                val midX = (cell.x0 + cell.x1) / 2
                val midY = (cell.y0 + cell.y1) / 2
                val wet = ArrayList<Pair<Int, Int>>()
                when (below(5)) {
                    0 -> if (random.nextBoolean()) {
                        if ((cell.y0 until cell.y1).none { besideHallway(midX, it) }) (cell.y0 until cell.y1 - 1).forEach { wet += midX to it }
                    } else {
                        if ((cell.x0 until cell.x1).none { besideHallway(it, midY) }) (cell.x0 until cell.x1 - 1).forEach { wet += it to midY }
                    }
                    1 -> if (w >= 6 && h >= 6) {
                        for (x in midX - 2..midX + 1) { wet += x to midY - 2; wet += x to midY + 1 }
                        wet += midX - 2 to midY - 1
                        wet += midX - 2 to midY
                        wet += midX + 1 to midY - 1
                    }
                    2 -> if (w >= 5 && h >= 5) {
                        val xs = listOf(between(cell.x0 + 2, cell.x1 - 2), between(cell.x0 + 2, cell.x1 - 2)).sorted()
                        val ys = listOf(between(cell.y0 + 2, cell.y1 - 2), between(cell.y0 + 2, cell.y1 - 2)).sorted()
                        for (x in xs[0]..xs[1]) for (y in ys[0]..ys[1]) wet += x to y
                    }
                    3 -> if (w % 2 != 0 && h % 2 != 0) repeat(64) {
                        val dx = below(w)
                        val dy = below(h)
                        if ((dx + dy) % 2 != 0) wet += cell.x0 + dx to cell.y0 + dy
                    }
                    else -> {
                        if (w >= 5 && h >= 5) wet += listOf(midX + 1 to midY, midX to midY + 1, midX - 1 to midY, midX to midY - 1)
                        wet += midX to midY
                    }
                }
                val under = wet.filter { (x, y) -> open(x, y) && !besideHallway(x, y) }
                if (under.isEmpty()) continue
                under.forEach { (x, y) -> set(x, y, FloorTile.WATER) }
                if (!whole()) under.forEach { (x, y) -> set(x, y, FloorTile.FLOOR) } else { cell.built = true; budget-- }
            }
        }

        private fun besideHallway(x: Int, y: Int): Boolean =
            listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1).any { (dx, dy) -> open(x + dx, y + dy) && room[(y + dy) * cols + x + dx] < 0 }

        private fun soak(x: Int, y: Int) {
            if (x in 2 until cols - 2 && y in 2 until rows - 2 && tiles[y * cols + x] == FloorTile.WALL) set(x, y, FloorTile.WATER)
        }

        private fun lake() {
            val left = between(1, cols - 1) - LAKE / 2
            val top = between(1, rows - 1) - LAKE / 2
            val dry = Array(LAKE) { x -> BooleanArray(LAKE) { y -> x == 0 || y == 0 || x == LAKE - 1 || y == LAKE - 1 } }
            repeat(LAKE_BITES) {
                val x = below(LAKE - 2) + 1
                val y = below(LAKE - 2) + 1
                if (dry[x - 1][y] || dry[x + 1][y] || dry[x][y - 1] || dry[x][y + 1]) dry[x][y] = true
            }
            for (x in 0 until LAKE) for (y in 0 until LAKE) if (!dry[x][y]) soak(left + x, top + y)
        }

        private fun terrain() {
            repeat(listOf(1, 1, 1, 2, 2, 2, 3, 3)[below(8)]) {
                val fromBottom = random.nextBoolean()
                var x = between(2, cols - 2)
                var y = if (fromBottom) rows - 1 else 0
                val forward = if (fromBottom) -1 else 1
                var dx = 0
                var dy = forward
                var untilLake = below(50) + 10
                var guard = 0
                while (guard++ < 40 && x in 0 until cols && y in 0 until rows) {
                    repeat(below(6) + 2) {
                        if (x in 0 until cols && y in 0 until rows) {
                            if (tiles[y * cols + x] == FloorTile.WATER) return@repeat
                            soak(x, y)
                            if (--untilLake == 0) repeat(64) {
                                val lx = x + below(7) - 3
                                val ly = y + below(7) - 3
                                if (listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1).any { (ox, oy) -> lx + ox in 0 until cols && ly + oy in 0 until rows && tiles[(ly + oy) * cols + lx + ox] == FloorTile.WATER }) soak(lx, ly)
                            }
                            x += dx
                            y += dy
                        }
                    }
                    if (dx == 0) {
                        dx = if (random.nextBoolean()) 1 else -1
                        dy = 0
                    } else {
                        dx = 0
                        dy = forward
                    }
                }
            }
        }
    }
}
