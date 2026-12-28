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
    private const val FOE_BASE = 0.12
    private const val FOE_PER_FLOOR = 0.018
    private const val ENDLESS_LEVELS = 3
    private const val GUARD_SHARE = 1.4
    private const val FOE_USES = 99
    private const val POWER_SCALE = 3
    private const val REGULAR_POWER = 8
    private const val STAB = 1.5
    private const val SWING_LOW = 0.875
    private const val SWING = 0.25
    private const val STRONG_LEVELS = 1
    private const val THIRD = 3
    private const val AILING_WORTH = 6

    val regular = DiveAttack(REGULAR, "Attack", PokemonType.NORMAL, REGULAR_POWER * POWER_SCALE, DiveRange.FRONT, FOE_USES, null)

    fun foeLevel(floor: Int, strong: Boolean) = floor + ENDLESS_LEVELS * (floor - DiveRun.WIN_FLOOR).coerceAtLeast(0) + if (strong) STRONG_LEVELS else 0

    fun foeLevel(state: DiveState, foe: DiveUnit) = foeLevel(state.floor, foe.strong)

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
        hero.pierces = DivePerks.rank(state, DivePerk.PIERCE) > 0
        hero.lingers = DivePerks.KINDLE_TURNS * DivePerks.rank(state, DivePerk.KINDLE)
        hero.spreads = DivePerks.rank(state, DivePerk.SPREAD)
        val friends = state.allies.mapIndexedNotNull { i, ally ->
            ally.takeIf { it.unit.hp > 0 }?.let { fighter(it.unit, FRIENDS.first - i, true, mine, known(it.moves, it.pp)) }
        }
        val foes = state.foes.map { foe ->
            val move = DiveMoves.attack(DiveMoves.signature(foe.species))
            val own = fighter(foe, foe.id, false, foeLevel(state, foe), listOfNotNull(move?.let { DiveAttack(it.id, it.name, it.type, it.power, it.range, FOE_USES, it.ailment) }, regular))
            own.ailment = foe.ailment
            own.ailmentTurns = foe.ailing
            own
        }
        val levels = state.foes.associate { it.id to foeLevel(state, it) }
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
            return (FOE_BASE + FOE_PER_FLOOR * state.floor) * (if (to.id == HERO) state.stance.takes else 1.0) * (if (guard) GUARD_SHARE else 1.0)
        }
        if (by.id != HERO) return 1 + DivePerks.LEADER_SHARE * DivePerks.rank(state, DivePerk.LEADER)
        val own = if (move.type in Dex.defaultForm(state.hero.species).types) 1 + DivePerks.FOCUS_SHARE * DivePerks.rank(state, DivePerk.FOCUS) else 1.0
        val master = DiveSkill.TYPE_MASTER in state.skills && DiveMoves.against(move.type, to.species) > 1.0
        return own * state.stance.deals * boosts(state, by, to) * if (master) DeepDive.MASTER_SHARP / DeepDive.SHARP else 1.0
    }

    private fun boosts(state: DiveState, by: Fighter, to: Fighter): Double {
        fun worth(perk: DivePerk, share: Double, holds: Boolean) = if (holds) 1 + share * DivePerks.rank(state, perk) else 1.0
        val wet = DIRECTIONS.any { state.map.getOrNull(by.cell.y + it.y)?.getOrNull(by.cell.x + it.x) == DiveFloors.WATER }
        return worth(DivePerk.PRESS_ON, DivePerks.PRESS_SHARE, to.ailment != null) *
            worth(DivePerk.FIRST_STRIKE, DivePerks.FIRST_SHARE, to.hp == to.maxHp) *
            worth(DivePerk.LAST_STAND, DivePerks.LAST_SHARE, by.hp * THIRD <= by.maxHp) *
            worth(DivePerk.SPLASH, DivePerks.SPLASH_SHARE, wet)
    }

    fun aim(battle: GridBattle, who: Fighter, move: DiveAttack): Pair<Cell, List<Fighter>>? =
        DIRECTIONS.map { it to battle.inView(who, move, it) }.filter { it.second.isNotEmpty() }
            .maxByOrNull { (_, hit) -> hit.sumOf { battle.damage(who, it, move) } }

    fun best(state: DiveState, allowed: (DiveUnit) -> Boolean): List<Pair<Int, Int>> {
        val battle = battle(state)
        val me = battle.fighters.first()
        val foes = state.foes.associateBy { it.id }
        return me.moves.mapIndexedNotNull { slot, move ->
            if (me.usesLeft(slot) <= 0) return@mapIndexedNotNull null
            val hit = aim(battle, me, move)?.second?.takeIf { all -> all.all { allowed(foes.getValue(it.id)) } } ?: return@mapIndexedNotNull null
            slot to hit.sumOf { minOf(it.hp, battle.damage(me, it, move)) + if (move.ailment != null && it.ailment == null) it.maxHp / AILING_WORTH else 0 }
        }
    }
}
