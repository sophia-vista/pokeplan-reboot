package app.pokeplan.world.grid

import app.pokeplan.world.DiveAilment
import app.pokeplan.world.DiveAttack
import app.pokeplan.world.DiveMoves
import app.pokeplan.world.DiveRange
import app.pokeplan.world.floor.FloorRect
import app.pokeplan.world.floor.FloorTile
import app.pokeplan.world.floor.GeneratedFloor
import kotlin.math.abs
import kotlin.math.sign
import kotlin.random.Random
import kotlin.math.max
import kotlin.math.roundToInt

data class Cell(val x: Int, val y: Int) {
    operator fun plus(other: Cell) = Cell(x + other.x, y + other.y)
    fun distance(other: Cell) = max(abs(x - other.x), abs(y - other.y))
}

private val CIRCLE = listOf(Cell(0, 1), Cell(1, 1), Cell(1, 0), Cell(1, -1), Cell(0, -1), Cell(-1, -1), Cell(-1, 0), Cell(-1, 1))

val DIRECTIONS = listOf(Cell(0, 1), Cell(1, 0), Cell(0, -1), Cell(-1, 0), Cell(1, 1), Cell(1, -1), Cell(-1, -1), Cell(-1, 1))

private const val HALLWAY_SIGHT = 2
const val REGULAR = 0

class GridMap(val floor: GeneratedFloor) {
    fun walkable(cell: Cell) = floor.at(cell.x, cell.y) == FloorTile.FLOOR

    fun canStep(from: Cell, dir: Cell): Boolean =
        walkable(from + dir) && !cornered(from, dir)

    fun cornered(from: Cell, dir: Cell): Boolean =
        dir.x != 0 && dir.y != 0 && !(passes(Cell(from.x + dir.x, from.y)) && passes(Cell(from.x, from.y + dir.y)))

    fun passes(cell: Cell) = floor.at(cell.x, cell.y) != FloorTile.WALL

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
    var pierces = false
    var lingers = 0
    var spreads = 0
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
    data class Ailed(val id: Int, val ailment: DiveAilment, val turns: Int = ailment.turns) : GridEvent
    data class Woke(val id: Int) : GridEvent
    data class Fainted(val id: Int) : GridEvent
}

sealed interface GridAction {
    data class Step(val dir: Cell) : GridAction
    data class Use(val slot: Int, val dir: Cell) : GridAction
    data object Wait : GridAction
}

class GridBattle(
    val map: GridMap,
    val fighters: List<Fighter>,
    private val random: Random = Random(0),
    private val base: (Fighter, Fighter, DiveAttack) -> Double = { by, to, move -> move.power * by.attack / max(1, to.defense) / 5.0 },
    private val multiplier: (Fighter, Fighter, DiveAttack) -> Double = { _, _, _ -> 1.0 },
) {
    var turn = 0
        private set

    private fun at(cell: Cell) = fighters.firstOrNull { it.alive && it.cell == cell }

    private fun foesOf(who: Fighter) = fighters.filter { it.alive && it.friend != who.friend }

    fun targets(who: Fighter, move: DiveAttack, dir: Cell): List<Fighter> = when (move.range) {
        DiveRange.FRONT, DiveRange.CORNER, DiveRange.NEAR -> along(who, dir, move.range.reach + if (move.id == REGULAR) 0 else who.reach, move.range.cutsCorners).take(1)
        DiveRange.LINE -> along(who, dir, move.range.reach, true).take(if (who.pierces) fighters.size else 1)
        DiveRange.AROUND -> foesOf(who).filter { it.cell.distance(who.cell) == 1 }
        DiveRange.ROOM -> foesOf(who).filter { map.sees(who.cell, it.cell) }
    }

    fun inView(who: Fighter, move: DiveAttack, dir: Cell): List<Fighter> = targets(who, move, dir).filter { map.sees(who.cell, it.cell) }

    private fun along(who: Fighter, dir: Cell, reach: Int, cutsCorners: Boolean): List<Fighter> {
        if (!cutsCorners && map.cornered(who.cell, dir)) return emptyList()
        val met = mutableListOf<Fighter>()
        var cell = who.cell
        repeat(reach) {
            cell += dir
            if (!map.passes(cell)) return met
            at(cell)?.let { if (it.friend == who.friend) return met else met += it }
        }
        return met
    }

    fun damage(by: Fighter, to: Fighter, move: DiveAttack): Int =
        max(1, (base(by, to, move) * (if (move.id == REGULAR) 1.0 else DiveMoves.against(move.type, to.species)) * multiplier(by, to, move)).roundToInt())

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
        who.facing = action.dir
        who.spend(action.slot)
        events += GridEvent.Used(who.id, move.id, action.dir)
        hits.forEach { hit ->
            wake(hit, events)
            hurt(hit, damage(who, hit, move), events)
            val ailment = move.ailment
            if (ailment != null) {
                (listOf(hit) + if (who.spreads > 0) foesOf(who).filter { it !in hits && it.cell.distance(hit.cell) <= who.spreads } else emptyList())
                    .forEach { ail(it, ailment, ailment.turns + who.lingers, events) }
            }
        }
    }

    private fun ail(who: Fighter, ailment: DiveAilment, turns: Int, events: MutableList<GridEvent>) {
        if (!who.alive || who.ailment != null) return
        who.ailment = ailment
        who.ailmentTurns = turns
        events += GridEvent.Ailed(who.id, ailment, turns)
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
        (if (who.friend) best(who) else roll(who))?.let { return it }
        val seen = foesOf(who).filter { map.sees(who.cell, it.cell) }.minByOrNull { it.cell.distance(who.cell) }
        if (seen != null) {
            who.lastSeen = seen.cell
            if (who.cell.distance(seen.cell) > 1) toward(who, seen.cell)?.let { return GridAction.Step(it) }
        }
        if (who.lastSeen == who.cell) who.lastSeen = null
        if (who.lastSeen == null) who.lastSeen = exit(who)
        val taken = fighters.filter { it.alive && it !== who }.map { it.cell }.toSet()
        val goal = who.lastSeen
        val dir = if (goal != null) map.firstStep(who.cell, goal, taken) else wander(who)
        if (dir == null || at(who.cell + dir) != null) {
            if (seen == null) who.lastSeen = null
            return GridAction.Wait
        }
        return GridAction.Step(dir)
    }

    private fun toward(who: Fighter, goal: Cell): Cell? {
        val ahead = Cell((goal.x - who.cell.x).sign, (goal.y - who.cell.y).sign)
        val at = CIRCLE.indexOf(ahead)
        return intArrayOf(0, 1, -1, 2, -2).map { CIRCLE[(at + it + CIRCLE.size) % CIRCLE.size] }
            .filter { (who.cell + it).distance(goal) <= who.cell.distance(goal) }
            .firstOrNull { map.canStep(who.cell, it) && at(who.cell + it) == null }
    }

    private fun aim(who: Fighter, move: DiveAttack): GridAction.Use? {
        val slot = who.moves.indexOf(move)
        return DIRECTIONS.map { it to inView(who, move, it).sumOf { hit -> damage(who, hit, move) } }
            .filter { it.second > 0 }.maxByOrNull { it.second }?.let { GridAction.Use(slot, it.first) }
    }

    private fun roll(who: Fighter): GridAction.Use? {
        val options = who.moves.indices.filter { who.usesLeft(it) > 0 }.map { who.moves[it] }
            .map { it to aim(who, it) }.filter { it.first.id == REGULAR || it.second != null }
        return options.randomOrNull(random)?.second
    }

    private fun best(who: Fighter): GridAction.Use? {
        var chosen: GridAction.Use? = null
        var most = 0
        who.moves.forEachIndexed { slot, move ->
            if (who.usesLeft(slot) <= 0) return@forEachIndexed
            for (dir in DIRECTIONS) {
                val total = inView(who, move, dir).sumOf { damage(who, it, move) }
                if (total > most) { most = total; chosen = GridAction.Use(slot, dir) }
            }
        }
        return chosen
    }

    private fun exit(who: Fighter): Cell? {
        val room = map.roomAt(who.cell) ?: return null
        val exits = (room.x - 1..room.right).flatMap { listOf(Cell(it, room.y - 1), Cell(it, room.bottom)) } +
            (room.y until room.bottom).flatMap { listOf(Cell(room.x - 1, it), Cell(room.right, it)) }
        return exits.filter { map.walkable(it) && it != who.cell }.randomOrNull(random)
    }

    private fun wander(who: Fighter): Cell? {
        val back = Cell(-who.facing.x, -who.facing.y)
        val straight = DIRECTIONS.filter { it.x == 0 || it.y == 0 }
        val open = straight.filter { map.canStep(who.cell, it) }
        if (open.size > 2) return open.filter { it != back }.randomOrNull(random)
        return (listOf(who.facing) + straight.filter { it != who.facing && it != back } + back).firstOrNull { map.canStep(who.cell, it) }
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
