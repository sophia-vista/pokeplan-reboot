package app.pokeplan.world.grid

import app.pokeplan.world.DiveAilment
import app.pokeplan.world.DiveAttack
import app.pokeplan.world.DiveMoves
import app.pokeplan.world.DiveRange
import app.pokeplan.world.floor.FloorRect
import app.pokeplan.world.floor.FloorTile
import app.pokeplan.world.floor.GeneratedFloor
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class Cell(val x: Int, val y: Int) {
    operator fun plus(other: Cell) = Cell(x + other.x, y + other.y)
    fun distance(other: Cell) = max(abs(x - other.x), abs(y - other.y))
}

val DIRECTIONS = listOf(Cell(0, 1), Cell(1, 0), Cell(0, -1), Cell(-1, 0), Cell(1, 1), Cell(1, -1), Cell(-1, -1), Cell(-1, 1))

private const val HALLWAY_SIGHT = 2

class GridMap(val floor: GeneratedFloor) {
    fun walkable(cell: Cell) = floor.at(cell.x, cell.y) == FloorTile.FLOOR

    fun canStep(from: Cell, dir: Cell): Boolean =
        walkable(from + dir) && (dir.x == 0 || dir.y == 0 || (open(Cell(from.x + dir.x, from.y)) && open(Cell(from.x, from.y + dir.y))))

    private fun open(cell: Cell) = floor.at(cell.x, cell.y) != FloorTile.WALL

    fun roomAt(cell: Cell): FloorRect? = floor.rooms.firstOrNull { it.has(cell.x, cell.y) }

    fun sees(from: Cell, to: Cell): Boolean {
        val room = roomAt(from)
        val inRoom = room != null && to.x in room.x - 1..room.right && to.y in room.y - 1..room.bottom
        return inRoom || from.distance(to) <= HALLWAY_SIGHT
    }

    fun firstStep(from: Cell, to: Cell, blocked: Set<Cell> = emptySet()): Cell? {
        if (from == to) return null
        val came = HashMap<Cell, Cell>()
        val queue = ArrayDeque(listOf(from))
        while (queue.isNotEmpty()) {
            val at = queue.removeFirst()
            for (dir in DIRECTIONS) {
                val next = at + dir
                if (next == from || next in came || !canStep(at, dir) || (next in blocked && next != to)) continue
                came[next] = at
                if (next == to) {
                    var back = next
                    while (came[back] != from) back = came.getValue(back)
                    return Cell(back.x - from.x, back.y - from.y)
                }
                queue.add(next)
            }
        }
        return null
    }
}

class Fighter(
    val id: Int,
    val species: Int,
    val friend: Boolean,
    var cell: Cell,
    val maxHp: Int,
    val attack: Int,
    val defense: Int,
    val moves: List<DiveAttack>,
    var asleep: Boolean = false,
) {
    var hp = maxHp
    var reach = 0
    var facing = Cell(0, 1)
    var ailment: DiveAilment? = null
    var ailmentTurns = 0
    var lastSeen: Cell? = null
    private val spent = IntArray(moves.size)

    val alive get() = hp > 0
    fun usesLeft(slot: Int) = moves[slot].uses - spent[slot]
    fun spend(slot: Int) { spent[slot]++ }
}

sealed interface GridEvent {
    data class Moved(val id: Int, val from: Cell, val to: Cell) : GridEvent
    data class Used(val id: Int, val move: Int, val facing: Cell) : GridEvent
    data class Hurt(val id: Int, val damage: Int, val hpLeft: Int) : GridEvent
    data class Ailed(val id: Int, val ailment: DiveAilment) : GridEvent
    data class Woke(val id: Int) : GridEvent
    data class Fainted(val id: Int) : GridEvent
}

sealed interface GridAction {
    data class Step(val dir: Cell) : GridAction
    data class Use(val slot: Int, val dir: Cell) : GridAction
    data object Wait : GridAction
}

class GridBattle(val map: GridMap, val fighters: List<Fighter>, private val multiplier: (Fighter, Fighter, DiveAttack) -> Double = { _, _, _ -> 1.0 }) {
    var turn = 0
        private set

    private fun at(cell: Cell) = fighters.firstOrNull { it.alive && it.cell == cell }

    private fun foesOf(who: Fighter) = fighters.filter { it.alive && it.friend != who.friend }

    fun targets(who: Fighter, move: DiveAttack, dir: Cell): List<Fighter> = when (move.range) {
        DiveRange.FRONT -> listOfNotNull(near(who, who.cell, dir))
        DiveRange.LUNGE -> listOfNotNull(near(who, who.cell, dir) ?: if (map.canStep(who.cell, dir) && at(who.cell + dir) == null) near(who, who.cell + dir, dir) else null)
        DiveRange.LINE -> listOfNotNull(along(who, dir, move.range.reach + who.reach))
        DiveRange.AROUND -> foesOf(who).filter { it.cell.distance(who.cell) == 1 }
        DiveRange.ROOM -> foesOf(who).filter { map.sees(who.cell, it.cell) }
    }

    private fun near(who: Fighter, from: Cell, dir: Cell): Fighter? =
        if (map.canStep(from, dir)) at(from + dir)?.takeIf { it.friend != who.friend } else null

    private fun along(who: Fighter, dir: Cell, reach: Int): Fighter? {
        var cell = who.cell
        repeat(reach) {
            cell += dir
            if (!map.walkable(cell)) return null
            at(cell)?.let { return it.takeIf { hit -> hit.friend != who.friend } }
        }
        return null
    }

    fun damage(by: Fighter, to: Fighter, move: DiveAttack): Int =
        max(1, (move.power * by.attack / max(1, to.defense) / 5.0 * DiveMoves.against(move.type, to.species) * multiplier(by, to, move)).roundToInt())

    fun act(who: Fighter, action: GridAction): List<GridEvent> {
        val events = mutableListOf<GridEvent>()
        if (!who.alive) return events
        if (who.ailment == DiveAilment.PARALYSE && who.ailmentTurns % 2 == 0) {
            wear(who, events)
            return events
        }
        when (action) {
            is GridAction.Step -> if (map.canStep(who.cell, action.dir) && at(who.cell + action.dir) == null) step(who, action.dir, events)
            is GridAction.Use -> use(who, action, events)
            GridAction.Wait -> Unit
        }
        wear(who, events)
        return events
    }

    private fun step(who: Fighter, dir: Cell, events: MutableList<GridEvent>) {
        val from = who.cell
        who.facing = dir
        who.cell = from + dir
        events += GridEvent.Moved(who.id, from, who.cell)
    }

    private fun use(who: Fighter, action: GridAction.Use, events: MutableList<GridEvent>) {
        val move = who.moves.getOrNull(action.slot) ?: return
        if (who.usesLeft(action.slot) <= 0) return
        val hits = targets(who, move, action.dir)
        if (move.range == DiveRange.LUNGE && near(who, who.cell, action.dir) == null && map.canStep(who.cell, action.dir) && at(who.cell + action.dir) == null) step(who, action.dir, events)
        who.facing = action.dir
        who.spend(action.slot)
        events += GridEvent.Used(who.id, move.id, action.dir)
        hits.forEach { hit ->
            wake(hit, events)
            hurt(hit, damage(who, hit, move), events)
            val ailment = move.ailment
            if (hit.alive && ailment != null && hit.ailment == null) {
                hit.ailment = ailment
                hit.ailmentTurns = ailment.turns
                events += GridEvent.Ailed(hit.id, ailment)
            }
        }
    }

    private fun hurt(who: Fighter, damage: Int, events: MutableList<GridEvent>) {
        who.hp = max(0, who.hp - damage)
        events += GridEvent.Hurt(who.id, damage, who.hp)
        if (!who.alive) events += GridEvent.Fainted(who.id)
    }

    private fun wake(who: Fighter, events: MutableList<GridEvent>) {
        if (!who.asleep) return
        who.asleep = false
        events += GridEvent.Woke(who.id)
    }

    private fun wear(who: Fighter, events: MutableList<GridEvent>) {
        val ailment = who.ailment ?: return
        if (!who.alive) return
        if (ailment != DiveAilment.PARALYSE) hurt(who, max(1, who.maxHp / 12), events)
        who.ailmentTurns--
        if (who.ailmentTurns <= 0) who.ailment = null
    }

    fun choose(who: Fighter): GridAction {
        best(who)?.let { return it }
        val seen = foesOf(who).filter { map.sees(who.cell, it.cell) }.minByOrNull { it.cell.distance(who.cell) }
        if (seen != null) who.lastSeen = seen.cell
        if (who.lastSeen == who.cell) who.lastSeen = null
        val taken = fighters.filter { it.alive && it !== who }.map { it.cell }.toSet()
        val goal = who.lastSeen ?: wander(who)
        val dir = goal?.let { map.firstStep(who.cell, it, taken) }
        return if (dir != null && at(who.cell + dir) == null) GridAction.Step(dir) else GridAction.Wait
    }

    private fun best(who: Fighter): GridAction.Use? {
        var chosen: GridAction.Use? = null
        var most = 0
        who.moves.forEachIndexed { slot, move ->
            if (who.usesLeft(slot) <= 0) return@forEachIndexed
            for (dir in DIRECTIONS) {
                val total = targets(who, move, dir).sumOf { damage(who, it, move) }
                if (total > most) { most = total; chosen = GridAction.Use(slot, dir) }
            }
        }
        return chosen
    }

    private fun wander(who: Fighter): Cell? {
        val room = map.roomAt(who.cell)
        if (room != null) {
            val exits = (room.x - 1..room.right).flatMap { listOf(Cell(it, room.y - 1), Cell(it, room.bottom)) } +
                (room.y until room.bottom).flatMap { listOf(Cell(room.x - 1, it), Cell(room.right, it)) }
            val open = exits.filter { map.walkable(it) && it != who.cell }
            val behind = Cell(who.cell.x - who.facing.x, who.cell.y - who.facing.y)
            return open.filter { it.distance(behind) > 1 }.ifEmpty { open }.minByOrNull { it.distance(who.cell) }
        }
        val back = Cell(-who.facing.x, -who.facing.y)
        val ahead = listOf(who.facing) + DIRECTIONS.filter { it != who.facing && it != back && (it.x == 0 || it.y == 0) } + back
        return ahead.firstOrNull { map.canStep(who.cell, it) }?.let { who.cell + it }
    }

    fun foeTurn(): List<GridEvent> {
        val events = mutableListOf<GridEvent>()
        turn++
        for (foe in fighters.filter { !it.friend }) {
            if (!foe.alive) continue
            if (foe.asleep) {
                if (foesOf(foe).none { it.cell.distance(foe.cell) == 1 }) continue
                wake(foe, events)
            }
            events += act(foe, choose(foe))
        }
        return events
    }
}
