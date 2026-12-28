package app.pokeplan.world

import kotlin.math.roundToInt

object FloorPay {
    const val VERSION = 1

    val POKE_PER_HOUR = listOf(11.0, 13.0, 15.0, 19.0, 22.5, 26.0)

    const val XP_SHARE = 1.25

    const val TRAINING_PER_HOUR = 2.0

    const val HAUL_ITEMS_PER_HOUR = 0.5

    const val BOXES_PER_HOUR = 0.5

    const val RANK_BONUS = 0.06

    fun hours(dungeon: DungeonDef): Double = dungeon.baseFloorSeconds / 3600.0

    fun pokePerHour(dungeon: DungeonDef): Double = POKE_PER_HOUR[dungeon.needs.ordinal]

    fun share(dungeon: DungeonDef): Double = hours(dungeon) * pokePerHour(dungeon) / averageFloor(dungeon)

    fun poke(dungeon: DungeonDef, base: Int): Int = (base * share(dungeon)).roundToInt().coerceAtLeast(1)

    fun xp(dungeon: DungeonDef, base: Int): Int = (base * share(dungeon) * XP_SHARE).roundToInt().coerceAtLeast(1)

    fun boxes(dungeon: DungeonDef): Double = BOXES_PER_HOUR * timeAndRank(dungeon)

    fun berries(dungeon: DungeonDef): Int = 1 + hours(dungeon).toInt()

    fun training(baseSeconds: Int, from: Int, floors: Int): Int {
        val each = baseSeconds / 3600.0 * TRAINING_PER_HOUR
        return ((from + floors) * each + ROUNDING).toInt() - (from * each + ROUNDING).toInt()
    }

    fun haul(dungeon: DungeonDef): Double = TRAINING_PER_HOUR * timeAndRank(dungeon)

    fun hauled(dungeon: DungeonDef, size: Int): Int = (size * HAUL_ITEMS_PER_HOUR * timeAndRank(dungeon)).roundToInt().coerceAtLeast(size)

    private fun timeAndRank(dungeon: DungeonDef): Double = hours(dungeon) * (1 + RANK_BONUS * dungeon.needs.ordinal)

    private fun averageFloor(dungeon: DungeonDef): Double = 8.0 + dungeon.floors

    private const val ROUNDING = 1e-9
}

object FindPace {
    const val PER_DAY = 1.3

    const val SCOUTING_PERCENT = 3
    const val SKY_GUARDIAN_PERCENT = 40
    const val BREW_PERCENT = 10
    const val CURIOUS_PERCENT = 20

    const val MISSING_WEIGHT = 8

    fun chance(floorMillis: Long, bonusPercent: Int): Double = PER_DAY * floorMillis / DAY_MILLIS * (100 + bonusPercent) / 100

    private const val DAY_MILLIS = 86_400_000.0
}

object Lookouts {
    val COSTS = listOf(25_000, 60_000, 120_000)
    private val WEIGHTS = listOf(FindPace.MISSING_WEIGHT, 14, 22, 32)

    val MAX_LEVEL: Int get() = COSTS.size

    fun level(data: WorldData, layer: WorldLayer): Int = (data.lookouts[layer.id] ?: 0).coerceIn(0, MAX_LEVEL)

    fun weight(level: Int): Int = WEIGHTS[level.coerceIn(0, MAX_LEVEL)]

    fun cost(data: WorldData, layer: WorldLayer): Int? = COSTS.getOrNull(level(data, layer))

    fun build(data: WorldData, layer: WorldLayer, balance: Int): WorldData? {
        val cost = cost(data, layer) ?: return null
        return if (balance < cost) null else data.copy(lookouts = data.lookouts + (layer.id to level(data, layer) + 1))
    }
}
