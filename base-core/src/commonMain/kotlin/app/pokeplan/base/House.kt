package app.pokeplan.base

enum class HouseStage(val art: String, val label: String) {
    HUT("basic", "Small hut"),
    BUILDING("construction", "Building site"),
    FINISHED("final", "Finished"),
}

object House {
    val DESIGNS: List<String> = listOf(
        "pikachu", "eevee", "bulbasaur", "charmander", "squirtle", "chikorita", "cyndaquil", "totodile",
        "treecko", "torchic", "mudkip", "skitty", "meowth", "cubone", "machop", "psyduck",
    )

    const val CHORE_POINTS = 1
    const val UPKEEP_POINTS = 2
    const val BUILDING_AT = 10
    const val FINISHED_AT = 40
    const val NEXT_EVERY = 50

    fun stage(points: Int): HouseStage = when {
        points >= FINISHED_AT -> HouseStage.FINISHED
        points >= BUILDING_AT -> HouseStage.BUILDING
        else -> HouseStage.HUT
    }

    fun allowed(points: Int): Int = if (points < FINISHED_AT) 1 else (1 + (points - FINISHED_AT) / NEXT_EVERY).coerceAtMost(DESIGNS.size)

    fun nextAt(points: Int): Int? = when {
        points < BUILDING_AT -> BUILDING_AT
        points < FINISHED_AT -> FINISHED_AT
        allowed(points) >= DESIGNS.size -> null
        else -> FINISHED_AT + allowed(points) * NEXT_EVERY
    }

    fun choose(owned: List<String>, points: Int, design: String): List<String>? = when {
        design !in DESIGNS -> null
        design in owned -> owned
        owned.size < allowed(points) -> owned + design
        points < FINISHED_AT -> listOf(design)
        else -> null
    }

    fun pastPoints(data: BaseData): Int =
        data.entries.count { it.status == EntryStatus.DONE } * CHORE_POINTS + data.maintenance.size * UPKEEP_POINTS
}
