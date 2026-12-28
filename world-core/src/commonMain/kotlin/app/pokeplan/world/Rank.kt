package app.pokeplan.world

enum class ExplorerRank(val label: String, val points: Int, val teamSlots: Int) {
    NORMAL("Normal", 0, 4),
    BRONZE("Bronze", 300, 5),
    SILVER("Silver", 1_500, 6),
    GOLD("Gold", 6_000, 7),
    PLATINUM("Platinum", 20_000, 8),
    DIAMOND("Diamond", 60_000, 8),
    ;

    val badge: String get() = "pmd2-" + listOf(197, 198, 199, 200, 201, 211)[ordinal.coerceAtMost(5)]

    companion object {
        fun at(points: Int): ExplorerRank = entries.last { points >= it.points }
    }

    fun next(): ExplorerRank? = entries.getOrNull(ordinal + 1)

    fun nextRankOpens(open: Collection<WorldLayer> = WorldLayer.entries): List<String> {
        val next = next() ?: return emptyList()
        return buildList {
            if (next.teamSlots > teamSlots) add("${next.teamSlots} expedition teams (now $teamSlots)")
            val places = Dungeons.all.filter { it.needs == next && it.layer in open }
            if (places.isNotEmpty()) add("the dungeons ${places.joinToString(", ") { it.name }}")
        }
    }
}

object PmdArt {
    const val POKE_COIN = "pmd2-072"

    fun town(itemId: String): String = when (itemId) {
        "berry-spicy" -> "pmd2-023"
        "berry-sweet" -> "pmd2-026"
        "berry-dry" -> "pmd2-024"
        "berry-bitter" -> "pmd2-027"
        "berry-sour" -> "pmd2-028"
        "gimmighoul-coin" -> POKE_COIN
        else -> itemId
    }

    fun treasureBox(tier: Int): String = when (tier) { 1 -> "pmd2-065"; 2 -> "pmd2-067"; else -> "pmd2-066" }
}
