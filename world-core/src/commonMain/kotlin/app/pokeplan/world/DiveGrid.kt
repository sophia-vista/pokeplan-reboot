package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.world.floor.FloorRect
import app.pokeplan.world.floor.FloorTile
import app.pokeplan.world.floor.GeneratedFloor
import app.pokeplan.world.grid.Cell
import app.pokeplan.world.grid.DIRECTIONS
import app.pokeplan.world.grid.Fighter
import app.pokeplan.world.grid.GridBattle
import app.pokeplan.world.grid.GridMap
import app.pokeplan.world.grid.REGULAR
import kotlin.random.Random

internal object DiveGrid {
    const val HERO = 0
    val FRIENDS = -1 downTo -DiveEvents.MOST_ALLIES

    fun seat(id: Int) = FRIENDS.first - id
    private const val FOE_BASE = 0.14
    private const val FOE_PER_FLOOR = 0.01
    private const val GUARD_SHARE = 1.4
    private const val FOE_USES = 99
    private const val POWER_SCALE = 3
    private const val REGULAR_POWER = 8
    private const val STAB = 1.5
    private const val SWING_LOW = 0.875
    private const val SWING = 0.25
    private const val BOSS_LEVELS = 1

    val regular = DiveAttack(REGULAR, "Attack", PokemonType.NORMAL, REGULAR_POWER * POWER_SCALE, DiveRange.FRONT, FOE_USES, null)

    fun foeLevel(floor: Int, boss: Boolean) = floor + if (boss) BOSS_LEVELS else 0

    fun cell(spot: DiveSpot) = Cell(spot.x, spot.y)

    fun spot(cell: Cell) = DiveSpot(cell.x, cell.y)

    fun map(state: DiveState): GridMap {
        val cols = state.map.first().length
        val rows = state.map.size
        val tiles = Array(cols * rows) {
            val x = it % cols
            val y = it / cols
            when {
                state.keeper == DiveSpot(x, y) || state.map[y][x] == DiveFloors.WALL -> FloorTile.WALL
                state.map[y][x] == DiveFloors.WATER -> FloorTile.WATER
                else -> FloorTile.FLOOR
            }
        }
        return GridMap(GeneratedFloor(cols, rows, tiles, state.rooms.map { FloorRect(it.x, it.y, it.w, it.h) }, null))
    }

    private fun fighter(unit: DiveUnit, id: Int, friend: Boolean, level: Int, moves: List<DiveAttack>): Fighter {
        val fighter = Fighter(id, unit.species, friend, cell(unit.spot), unit.maxHp, DiveStats.attack(unit.species, level), DiveStats.defense(unit.species, level), moves, unit.asleep)
        fighter.hp = unit.hp
        unit.facing?.let { fighter.facing = cell(it) }
        fighter.lastSeen = unit.lastSeen?.let(::cell)
        return fighter
    }

    private fun known(moves: List<Int>, pp: List<Int>): List<DiveAttack> = moves.mapIndexedNotNull { i, id ->
        DiveMoves.attack(id)?.let { DiveAttack(it.id, it.name, it.type, it.power, it.range, pp.getOrElse(i) { 0 }, it.ailment) }
    }

    fun battle(state: DiveState, map: GridMap = map(state)): GridBattle {
        val mine = DeepDive.level(state)
        val hero = fighter(state.hero, HERO, true, mine, known(state.moves, state.pp))
        hero.reach = DivePerks.rank(state, DivePerk.REACH)
        val friends = state.allies.mapIndexedNotNull { i, ally ->
            ally.takeIf { it.unit.hp > 0 }?.let { fighter(it.unit, FRIENDS.first - i, true, mine, known(it.moves, it.pp)) }
        }
        val foes = state.foes.map { foe ->
            val move = DiveMoves.attack(DiveMoves.signature(foe.species))
            val own = fighter(foe, foe.id, false, foeLevel(state.floor, foe.boss), listOfNotNull(move?.let { DiveAttack(it.id, it.name, it.type, it.power, it.range, FOE_USES, it.ailment) }, regular))
            own.ailment = foe.ailment
            own.ailmentTurns = foe.ailing
            own
        }
        val levels = state.foes.associate { it.id to foeLevel(state.floor, it.boss) }
        return GridBattle(
            map, listOf(hero) + friends + foes, Random(state.seed * 53 + state.floor * 100_000L + state.turn),
            base = { by, to, move ->
                val level = if (by.friend) mine * 2 / 3.0 else by.attack / 3.0
                val swing = SWING_LOW + SWING * Random(state.seed * 17 + state.turn * 31L + to.id).nextDouble()
                val stab = if (move.id != REGULAR && move.type in Dex.defaultForm(by.species).types) STAB else 1.0
                DiveStats.damage(by.attack, move.power / POWER_SCALE, to.defense, if (by.friend) level else minOf(level, levels.getValue(by.id) * 1.5)) * swing * stab
            },
        ) { by, to, move -> multiplier(state, by, to, move) }
    }

    private fun multiplier(state: DiveState, by: Fighter, to: Fighter, move: DiveAttack): Double {
        if (!by.friend) {
            val guard = state.thief && by.species == DeepDive.KECLEON
            return (FOE_BASE + FOE_PER_FLOOR * state.floor) * (if (guard) GUARD_SHARE else 1.0)
        }
        if (by.id != HERO) return 1.0
        val own = if (move.type in Dex.defaultForm(state.hero.species).types) 1 + DivePerks.FOCUS_SHARE * DivePerks.rank(state, DivePerk.FOCUS) else 1.0
        val master = DiveSkill.TYPE_MASTER in state.skills && DiveMoves.against(move.type, to.species) > 1.0
        return own * if (master) DeepDive.MASTER_SHARP / DeepDive.SHARP else 1.0
    }

    fun aim(battle: GridBattle, who: Fighter, move: DiveAttack): Pair<Cell, List<Fighter>>? =
        DIRECTIONS.map { it to battle.inView(who, move, it) }.filter { it.second.isNotEmpty() }
            .maxByOrNull { (_, hit) -> hit.sumOf { battle.damage(who, it, move) } }
}
