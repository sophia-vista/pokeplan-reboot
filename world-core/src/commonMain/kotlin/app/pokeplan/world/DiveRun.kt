package app.pokeplan.world

import kotlin.random.Random

class DivePlace(val title: String, val tiles: String, val foes: List<Int>, val boss: Int, val recruit: Int)

enum class DiveDoor(val title: String, val does: String) {
    PLAIN("Quiet floor", "Nothing special"),
    SHOP("Kecleon shop", "Spend your Poké"),
    HOUSE("Monster House", "A fight, then an upgrade"),
    BOSS("Boss floor", "Beat it for an upgrade"),
    VAULT("Treasure room", "Riches, and traps"),
    EVENT("Something stirs", "A choice waits there"),
}

object DiveRun {
    const val SECTION = 5
    const val WIN_FLOOR = 15

    val places = listOf(
        DivePlace("Beach Cave", "beach-cave", listOf(422, 98, 90, 140, 222), 99, 298),
        DivePlace("Drenched Bluff", "drenched-bluff", listOf(72, 116, 138, 194, 339), 139, 399),
        DivePlace("Apple Woods", "apple-woods", listOf(10, 13, 43, 69, 273), 275, 192),
        DivePlace("Crystal Cave", "crystal-cave", listOf(41, 74, 95, 302, 304), 208, 0),
    )

    private fun round(seed: Long, at: Int, before: Int): List<Int> {
        var last = before
        var order = emptyList<Int>()
        for (i in 0..at) {
            val drawn = places.indices.shuffled(Random(seed * 61 + i))
            order = if (drawn.first() == last) drawn.drop(1) + drawn.first() else drawn
            last = order.last()
        }
        return order
    }

    fun place(seed: Long, floor: Int, before: Int = -1): Int {
        val section = (floor - 1) / SECTION
        return round(seed, section / places.size, before)[section % places.size]
    }

    fun bossFloor(floor: Int): Boolean = floor % SECTION == 0

    fun doors(seed: Long, floor: Int): List<DiveDoor> =
        if (bossFloor(floor + 1)) listOf(DiveDoor.BOSS)
        else listOf(DiveDoor.PLAIN, DiveDoor.SHOP, DiveDoor.HOUSE, DiveDoor.VAULT, DiveDoor.EVENT).shuffled(Random(seed * 43 + floor)).take(2)

    fun won(state: DiveState): Boolean = state.floor > WIN_FLOOR || (state.floor == WIN_FLOOR && state.atStairs)
}
