package app.pokeplan.ui.launcher

import app.pokeplan.world.floor.FloorGenerator
import app.pokeplan.world.floor.FloorStyle
import app.pokeplan.world.floor.FloorTile
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class Cell(val x: Int, val y: Int)

enum class FloorTrap(val tile: Int) {
    WARP(6), SPIN(8), SLUMBER(9), GUST(7), SLOW(10), TRIP(22), POISON(12),

    WONDER(17),
}

internal const val STAIRS_TILE = 27

data class Mover(val water: Boolean = false, val walls: Boolean = false) {
    companion object {
        val WALKER = Mover()
        val WADER = Mover(water = true)
        val GHOST = Mover(walls = true)

        val ANYWHERE = Mover(water = true, walls = true)
    }
}

class DungeonFloor(
    val map: TownMap,
    val rooms: List<Room>,
    val stairs: Cell,
    val traps: Map<Cell, FloorTrap>,
    val finds: List<Cell>,
    val organic: Boolean,
    val shop: app.pokeplan.world.floor.FloorRect? = null,
    val house: app.pokeplan.world.floor.FloorRect? = null,
    private val soft: (Cell) -> Boolean,
) {
    data class Room(val x: Int, val y: Int, val w: Int, val h: Int) {
        operator fun contains(c: Cell) = c.x in x until x + w && c.y in y until y + h
        val cells: List<Cell> get() = (y until y + h).flatMap { r -> (x until x + w).map { Cell(it, r) } }
    }

    fun withTraps(traps: Map<Cell, FloorTrap>) = DungeonFloor(map, rooms, stairs, traps, finds, organic, shop, house, soft)

    val cols: Int get() = map.cols
    val rows: Int get() = map.rows

    fun inside(c: Cell) = c.x in 0 until cols && c.y in 0 until rows

    fun isFloor(c: Cell) = inside(c) && map.at(c.x, c.y) == TownCell.GROUND

    fun canStand(c: Cell, mover: Mover): Boolean {
        if (!inside(c)) return false
        return when (map.at(c.x, c.y)) {
            TownCell.GROUND -> true
            TownCell.WATER -> mover.water
            TownCell.WALL -> mover.walls && c.y > 0 && c.y < rows - 1 && c.x > 0 && c.x < cols - 1
        }
    }

    fun isSoft(c: Cell) = soft(c)

    fun roomOf(c: Cell): Room? = rooms.firstOrNull { c in it }

    private val roomIndex: BooleanArray by lazy {
        BooleanArray(cols * rows).also { a -> rooms.forEach { r -> for (y in r.y until r.y + r.h) for (x in r.x until r.x + r.w) if (x in 0 until cols && y in 0 until rows) a[y * cols + x] = true } }
    }

    fun inRoom(c: Cell): Boolean = inside(c) && roomIndex[c.y * cols + c.x]

    fun isCorridor(c: Cell): Boolean = isFloor(c) && !inRoom(c)

    fun canRest(c: Cell, mover: Mover): Boolean = canStand(c, mover) && inRoom(c) && !isSoft(c) && c != stairs && c !in traps && map.at(c.x, c.y) != TownCell.WALL

    fun sees(a: Cell, b: Cell): Boolean {
        if (a.x > b.x || (a.x == b.x && a.y > b.y)) return sees(b, a)
        var x = a.x; var y = a.y
        val dx = abs(b.x - a.x); val dy = abs(b.y - a.y)
        val sx = if (a.x < b.x) 1 else -1
        val sy = if (a.y < b.y) 1 else -1
        var err = dx - dy
        while (x != b.x || y != b.y) {
            val e2 = 2 * err
            if (e2 > -dy) { err -= dy; x += sx }
            if (e2 < dx) { err += dx; y += sy }
            if ((x != b.x || y != b.y) && inside(Cell(x, y)) && map.at(x, y) == TownCell.WALL) return false
        }
        return true
    }

    fun restingCells(mover: Mover): List<Cell> {
        val region = region(mover)
        return (0 until rows).flatMap { y -> (0 until cols).map { Cell(it, y) } }.filter { canRest(it, mover) && it in region }
    }

    fun canRoam(c: Cell, mover: Mover): Boolean = canRest(c, mover) && c in region(mover)

    private val regions = HashMap<Mover, Set<Cell>>()

    fun region(mover: Mover): Set<Cell> = regions.getOrPut(mover) {
        val seen = HashSet<Cell>()
        val queue = ArrayDeque<Cell>()
        seen += stairs; queue += stairs
        while (queue.isNotEmpty()) {
            val c = queue.removeFirst()
            for (dy in -1..1) for (dx in -1..1) {
                if (dx == 0 && dy == 0) continue
                val next = Cell(c.x + dx, c.y + dy)
                if (!canStand(next, mover) || next in seen) continue
                if (dx != 0 && dy != 0 && (!canStand(Cell(c.x + dx, c.y), mover) || !canStand(Cell(c.x, c.y + dy), mover))) continue
                seen += next; queue += next
            }
        }
        seen
    }

    fun path(from: Cell, to: Cell, mover: Mover, known: Set<Cell> = emptySet(), blocked: Set<Cell> = emptySet()): List<Cell>? {
        if (!canStand(to, mover) || !inside(from)) return null
        if (from == to) return listOf(from)
        val n = cols * rows
        val cost = FloatArray(n) { Float.MAX_VALUE }
        val came = IntArray(n) { -1 }
        val open = ArrayList<Pair<Float, Int>>()
        fun id(c: Cell) = c.y * cols + c.x
        fun h(c: Cell): Float { val dx = abs(c.x - to.x); val dy = abs(c.y - to.y); return max(dx, dy) + 0.414f * min(dx, dy) }
        cost[id(from)] = 0f
        open += h(from) to id(from)
        while (open.isNotEmpty()) {
            var best = 0
            for (i in open.indices) if (open[i].first < open[best].first) best = i
            val (_, cur) = open.removeAt(best)
            if (cur == id(to)) break
            val c = Cell(cur % cols, cur / cols)
            for (dy in -1..1) for (dx in -1..1) {
                if (dx == 0 && dy == 0) continue
                val next = Cell(c.x + dx, c.y + dy)
                if (!canStand(next, mover) || (next in blocked && next != to)) continue
                if (dx != 0 && dy != 0 && (!canStand(Cell(c.x + dx, c.y), mover) || !canStand(Cell(c.x, c.y + dy), mover))) continue
                val step = (if (dx != 0 && dy != 0) 1.414f else 1f) * (if (isSoft(next) || next in known) SOFT_COST else 1f) *
                    (if (map.at(next.x, next.y) == TownCell.WALL) 1.5f else 1f)
                val nc = cost[cur] + step
                if (nc < cost[id(next)]) {
                    cost[id(next)] = nc
                    came[id(next)] = cur
                    open += (nc + h(next)) to id(next)
                }
            }
        }
        if (came[id(to)] == -1) return null
        val way = ArrayList<Cell>()
        var at = id(to)
        while (at != -1) { way += Cell(at % cols, at / cols); at = came[at] }
        return way.asReversed()
    }

    fun blownTo(from: Cell, dx: Int, dy: Int, mover: Mover, blocked: Set<Cell> = emptySet(), max: Int = GUST_RANGE): Cell {
        var at = from
        var landing = from
        repeat(max) {
            val next = Cell(at.x + dx, at.y + dy)
            if (!canStand(next, mover) || next in blocked) return landing
            if (dx != 0 && dy != 0 && (!canStand(Cell(at.x + dx, at.y), mover) || !canStand(Cell(at.x, at.y + dy), mover))) return landing
            at = next
            if (canRest(at, mover) && at in region(mover)) landing = at
        }
        return landing
    }

    fun gust(from: Cell, mover: Mover, blocked: Set<Cell>, random: kotlin.random.Random): Triple<Int, Int, Cell> {
        for ((dx, dy) in EIGHT_WAYS.shuffled(random)) {
            val landing = blownTo(from, dx, dy, mover, blocked)
            if (landing != from) return Triple(dx, dy, landing)
        }
        return Triple(0, 0, from)
    }

    fun turns(way: List<Cell>): List<Cell> {
        if (way.size <= 2) return way
        val out = arrayListOf(way.first())
        for (i in 1 until way.size - 1) {
            val a = way[i - 1]; val b = way[i]; val c = way[i + 1]
            if (b.x - a.x != c.x - b.x || b.y - a.y != c.y - b.y) out += b
        }
        out += way.last()
        return out
    }

    fun reachable(from: Cell): Set<Cell> {
        val seen = HashSet<Cell>()
        val queue = ArrayDeque<Cell>()
        if (isFloor(from)) { seen += from; queue += from }
        while (queue.isNotEmpty()) {
            val c = queue.removeFirst()
            for ((dx, dy) in STEPS) {
                val n = Cell(c.x + dx, c.y + dy)
                if (isFloor(n) && seen.add(n)) queue += n
            }
        }
        return seen
    }

    companion object {
        const val SOFT_COST = 8f

        const val GUST_RANGE = 10
        val EIGHT_WAYS = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1, 1 to 1, 1 to -1, -1 to 1, -1 to -1)

        const val TRAPS = 4

        private const val LAYOUT_TRIES = 6

        private val STEPS = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)

        fun build(
            screens: Int, colsPerScreen: Int, rows: Int, seed: Long, home: Int = 0, organic: Boolean = true,
            finds: Int = 3, soft: (Cell) -> Boolean = { false }, shop: Boolean = false, house: Boolean = false, look: FloorStyle = FloorStyle(),
        ): DungeonFloor {
            val random = Random(seed)
            val cols = screens * colsPerScreen
            val style = look.copy(organic = organic, shopChance = if (shop) 100 else 0, houseChance = if (house) 100 else 0)
            val made = (0 until LAYOUT_TRIES).map { FloorGenerator.generate(cols, rows, seed + it * 7919L, style) }
                .let { tries -> tries.filter { (!shop || it.shop != null) && (!house || it.monsterHouse != null) }.ifEmpty { tries } }
                .maxBy { floor -> floor.rooms.sumOf { r -> Room(r.x, r.y, r.w, r.h).cells.sumOf { c -> if (floor.at(c.x, c.y) != FloorTile.FLOOR) 0 else if (soft(c)) -1 else 2 } } }
            val cells = Array(cols * rows) {
                when (made.at(it % cols, it / cols)) {
                    FloorTile.FLOOR -> TownCell.GROUND
                    FloorTile.WATER -> TownCell.WATER
                    FloorTile.WALL -> TownCell.WALL
                }
            }
            fun set(c: Cell, t: TownCell) { if (c.x in 1 until cols - 1 && c.y in 1 until rows - 1) cells[c.y * cols + c.x] = t }
            fun at(c: Cell) = if (c.x in 0 until cols && c.y in 0 until rows) cells[c.y * cols + c.x] else TownCell.WALL
            val rooms = made.rooms.map { Room(it.x, it.y, it.w, it.h) }

            if (!organic) {
                var changed = true
                while (changed) {
                    changed = false
                    for (y in 1 until rows - 1) for (x in 1 until cols - 1) {
                        val c = Cell(x, y)
                        if (at(c) != TownCell.WALL) continue
                        val thinX = at(Cell(x - 1, y)) == TownCell.GROUND && at(Cell(x + 1, y)) == TownCell.GROUND
                        val thinY = at(Cell(x, y - 1)) == TownCell.GROUND && at(Cell(x, y + 1)) == TownCell.GROUND
                        if (thinX || thinY) { set(c, TownCell.GROUND); changed = true }
                    }
                }
            }

            val map = TownMap(cols, rows, cells)
            fun inRoom(c: Cell) = rooms.any { c in it }
            fun pick(from: List<Cell>, taken: Set<Cell>, ok: (Cell) -> Boolean = { true }): Cell? =
                from.filter { at(it) == TownCell.GROUND && !soft(it) && it !in taken && ok(it) }.randomOrNull(random)
            fun openRoomSquare(c: Cell) = (-1..1).all { dy -> (-1..1).all { dx -> Cell(c.x + dx, c.y + dy).let { n -> at(n) != TownCell.GROUND || inRoom(n) } } }
            val inRooms = rooms.flatMap { it.cells }.distinct()
            val onHome = inRooms.filter { it.x / colsPerScreen == home }
            val taken = HashSet<Cell>()
            val stairs = pick(onHome, taken) ?: pick(inRooms, taken) ?: Cell(rooms.first().x, rooms.first().y)
            taken += stairs
            (-1..1).forEach { dy -> (-1..1).forEach { dx -> taken += Cell(stairs.x + dx, stairs.y + dy) } }
            val spots = ArrayList<Cell>()
            repeat(finds) { (pick(onHome, taken) ?: pick(inRooms, taken))?.let { spots += it; taken += it } }
            val traps = LinkedHashMap<Cell, FloorTrap>()
            val kinds = FloorTrap.entries.filter { it != FloorTrap.WONDER }
            repeat(TRAPS) { (pick(inRooms, taken, ::openRoomSquare) ?: pick(inRooms, taken))?.let { traps[it] = kinds[random.nextInt(kinds.size)]; taken += it } }
            if (random.nextBoolean()) (pick(inRooms, taken, ::openRoomSquare) ?: pick(inRooms, taken))?.let { traps[it] = FloorTrap.WONDER }
            return DungeonFloor(map, rooms, stairs, traps, spots, organic, made.shop, made.monsterHouse, soft)
        }
    }
}

internal object Autotile {
    val masks: IntArray = (0 until 256).map(::reduce).distinct().sorted().toIntArray()
    private val column = IntArray(256) { masks.indexOf(reduce(it)) }

    fun reduce(m: Int): Int {
        var r = m
        for ((d, a, b) in listOf(Triple(2, 1, 4), Triple(8, 4, 16), Triple(32, 16, 64), Triple(128, 64, 1))) if (r and a == 0 || r and b == 0) r = r and d.inv()
        return r
    }

    fun mask(map: TownMap, x: Int, y: Int): Int {
        val me = map.at(x, y)
        fun same(dx: Int, dy: Int): Boolean {
            val nx = x + dx; val ny = y + dy
            if (nx !in 0 until map.cols || ny !in 0 until map.rows) return true
            return map.at(nx, ny) == me
        }
        return (if (same(0, -1)) 1 else 0) or (if (same(1, -1)) 2 else 0) or (if (same(1, 0)) 4 else 0) or (if (same(1, 1)) 8 else 0) or
            (if (same(0, 1)) 16 else 0) or (if (same(-1, 1)) 32 else 0) or (if (same(-1, 0)) 64 else 0) or (if (same(-1, -1)) 128 else 0)
    }

    fun column(map: TownMap, x: Int, y: Int): Int = column[mask(map, x, y)]

    fun piece(map: TownMap, x: Int, y: Int, seed: Int): Pair<Int, Int> {
        val roll = ((x * 73856093) xor (y * 19349663) xor (seed * 83492791)).let { (it ushr 3) % 100 }
        val variant = if (roll < 80) 0 else if (roll < 90) 1 else 2
        return column(map, x, y) to (if (map.at(x, y) == TownCell.WATER) 3 else 0) + variant
    }
}
