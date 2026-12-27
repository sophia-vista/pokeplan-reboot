package app.pokeplan.world

import kotlinx.serialization.Serializable

@Serializable
data class Honours(
    val ribbons: Map<String, Int> = emptyMap(), val medals: Map<String, Int> = emptyMap(),
    val tower: Int = 0, val clears: Int = 0, val title: String = "", val ace: Boolean = false,
) {
    val towerMark: Int get() = TOWER_MARKS.count { tower >= it }

    val explorer: Boolean get() = clears >= EXPLORER_CLEARS

    val sets: Int get() = ContestKind.entries.count { (ribbons[it.name] ?: 0) >= Contests.RANKS.size } +
        (if (Course.entries.all { (medals[it.name] ?: 0) >= Pokeathlon.MEDALS.size }) 1 else 0) +
        (if (towerMark >= TOWER_MARKS.size) 1 else 0) + (if (explorer) 1 else 0)

    val bonus: Double get() = minOf(sets * SET_BONUS, MAX_BONUS)

    fun titles(): List<String> = ContestKind.entries.mapNotNull { k -> (ribbons[k.name] ?: 0).takeIf { it > 0 }?.let { "${k.label} ${Contests.RANKS[it - 1]}" } } +
        Course.entries.mapNotNull { c -> (medals[c.name] ?: 0).takeIf { it > 0 }?.let { "${c.label} course ${Pokeathlon.MEDALS[it - 1]}" } } +
        listOfNotNull(TOWER_MARKS.getOrNull(towerMark - 1)?.let { "Tower $it" }, "Explorer".takeIf { explorer })

    companion object {
        val TOWER_MARKS = listOf(10, 25, 50)
        const val EXPLORER_CLEARS = 25
        const val SET_BONUS = 0.02
        const val MAX_BONUS = 0.10

        fun boost(all: Map<String, Honours>, ids: List<String>): Double =
            if (ids.isEmpty()) 1.0 else 1.0 + ids.sumOf { all[it]?.bonus ?: 0.0 } / ids.size
    }
}
