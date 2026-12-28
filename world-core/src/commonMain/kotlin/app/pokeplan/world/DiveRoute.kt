package app.pokeplan.world

import kotlin.random.Random

data class DiveWay(val lane: Int, val door: DiveDoor)

object DiveRoute {
    private val WIDTHS = listOf(1, 2, 3, 2, 1)
    private val kinds = listOf(DiveDoor.PLAIN, DiveDoor.SHOP, DiveDoor.HOUSE, DiveDoor.VAULT, DiveDoor.EVENT)

    private fun width(floor: Int): Int = WIDTHS[(floor - 1) % DiveRun.SECTION]

    fun row(seed: Long, floor: Int): List<DiveDoor> = when {
        DiveRun.bossFloor(floor) -> listOf(DiveDoor.BOSS)
        width(floor) == 1 -> listOf(DiveDoor.PLAIN)
        else -> kinds.shuffled(Random(seed * 43 + floor)).take(width(floor))
    }

    fun lanes(floor: Int, lane: Int): List<Int> {
        val at = lane.coerceIn(0, width(floor) - 1)
        val next = width(floor + 1)
        return when {
            next > width(floor) -> listOf(at, at + 1)
            next < width(floor) -> listOf(at - 1, at)
            else -> listOf(at)
        }.filter { it in 0 until next }
    }

    fun ways(state: DiveState): List<DiveWay> =
        row(state.seed, state.floor + 1).let { row -> lanes(state.floor, state.lane).map { DiveWay(it, row[it]) } }

    fun ahead(state: DiveState): IntRange {
        val from = state.floor
        val boss = (from / DiveRun.SECTION + 1) * DiveRun.SECTION
        return from..boss
    }
}
