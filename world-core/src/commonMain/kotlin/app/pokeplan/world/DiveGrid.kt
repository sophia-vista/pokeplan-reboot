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
import kotlin.math.max

internal object DiveGrid {
    const val HERO = 0
    const val FRIEND = -1
    private const val FOE_BASE = 0.2
    private const val FOE_PER_FLOOR = 0.02
    private const val GUARD_SHARE = 1.4
    private const val FOE_USES = 99
    private const val BUMP_POWER = 40
    private const val STAT_LOW = 50
    private const val STAT_HIGH = 80

    val bump = DiveAttack(0, "Bump", PokemonType.NORMAL, BUMP_POWER, DiveRange.FRONT, 1, null)

    fun cell(spot: DiveSpot) = Cell(spot.x, spot.y)

    fun spot(cell: Cell) = DiveSpot(cell.x, cell.y)

    fun map(state: DiveState): GridMap {
        val cols = state.map.first().length
        val rows = state.map.size
        val tiles = Array(cols * rows) {
            val x = it % cols
            val y = it / cols
            if (state.map[y][x] == '.' && state.keeper != DiveSpot(x, y)) FloorTile.FLOOR else FloorTile.WALL
        }
        return GridMap(GeneratedFloor(cols, rows, tiles, state.rooms.map { FloorRect(it.x, it.y, it.w, it.h) }, null))
    }

    private fun fighter(unit: DiveUnit, id: Int, friend: Boolean, moves: List<DiveAttack>): Fighter {
        val stats = Dex.defaultForm(unit.species).stats
        val fighter = Fighter(id, unit.species, friend, cell(unit.spot), unit.maxHp, max(stats.attack, stats.spAttack).coerceIn(STAT_LOW, STAT_HIGH), ((stats.defense + stats.spDefense) / 2).coerceIn(STAT_LOW, STAT_HIGH), moves, unit.asleep)
        fighter.hp = unit.hp
        unit.facing?.let { fighter.facing = cell(it) }
        fighter.lastSeen = unit.lastSeen?.let(::cell)
        return fighter
    }

    private fun known(moves: List<Int>, pp: List<Int>): List<DiveAttack> = moves.mapIndexedNotNull { i, id ->
        DiveMoves.attack(id)?.let { DiveAttack(it.id, it.name, it.type, it.power, it.range, pp.getOrElse(i) { 0 }, it.ailment) }
    }

    fun battle(state: DiveState, map: GridMap = map(state)): GridBattle {
        val hero = fighter(state.hero, HERO, true, known(state.moves, state.pp))
        hero.reach = DivePerks.rank(state, DivePerk.REACH)
        val friend = state.partner?.takeIf { it.hp > 0 }?.let { fighter(it, FRIEND, true, known(state.partnerMoves, state.partnerPp)) }
        val foes = state.foes.map { foe ->
            val move = DiveMoves.attack(DiveMoves.signature(foe.species))
            val own = fighter(foe, foe.id, false, listOfNotNull(move?.let { DiveAttack(it.id, it.name, it.type, it.power, it.range, FOE_USES, it.ailment) }))
            own.ailment = foe.ailment
            own.ailmentTurns = foe.ailing
            own
        }
        return GridBattle(map, listOfNotNull(hero, friend) + foes) { by, to, move -> multiplier(state, by, to, move) }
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
        DIRECTIONS.map { it to battle.targets(who, move, it) }.filter { it.second.isNotEmpty() }
            .maxByOrNull { (_, hit) -> hit.sumOf { battle.damage(who, it, move) } }
}
