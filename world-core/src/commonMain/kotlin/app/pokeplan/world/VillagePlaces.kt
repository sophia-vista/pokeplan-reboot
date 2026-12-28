package app.pokeplan.world

import kotlin.math.hypot
import kotlinx.serialization.Serializable

data class VillagePoint(val x: Double, val y: Double)

data class VillageCell(val column: Int, val row: Int) {
    val centre: VillagePoint get() = VillagePoint((column + 0.5) * SIDE, (row + 0.5) * SIDE)

    companion object {
        const val SIDE = 24.0
        fun of(point: VillagePoint) = VillageCell((point.x / SIDE).toInt(), (point.y / SIDE).toInt())
    }
}

class VillagePath(val points: List<VillagePoint>) {
    private val legs = points.zipWithNext { a, b -> hypot(a.x - b.x, a.y - b.y) }
    val length: Double = legs.sum()
    val bends: List<Double> = legs.dropLast(1).runningReduce { a, b -> a + b }

    fun spot(gone: Double): VillagePoint {
        var left = gone.coerceAtLeast(0.0)
        for ((i, leg) in legs.withIndex()) {
            if (left <= leg) {
                val a = points[i]
                val b = points[i + 1]
                val part = left / leg
                return VillagePoint(a.x + (b.x - a.x) * part, a.y + (b.y - a.y) * part)
            }
            left -= leg
        }
        return points.last()
    }
}

class VillageMap(
    val roads: List<VillagePath>, val posts: List<VillagePoint>, val air: VillagePath? = null,
    val mud: Set<VillageCell> = emptySet(), val ice: Boolean = false,
) {
    fun path(road: Int): VillagePath = if (road < 0) air ?: roads.first() else roads[road % roads.size]
    fun muddy(point: VillagePoint): Boolean = mud.isNotEmpty() && VillageCell.of(point) in mud
}

@Serializable
enum class VillagePlace(val label: String, val rule: String, val noble: VillageFoe, val tougher: Double = 1.0, val supplies: Int = 120) {
    JUBILIFE("Jubilife Village", "One road from the shore", VillageFoe.KLEAVOR),
    FIELDLANDS("Obsidian Fieldlands", "Two roads meet", VillageFoe.SNORLAX, tougher = 1.3, supplies = 140),
    MIRELANDS("Crimson Mirelands", "Mud slows everyone", VillageFoe.LILLIGANT, tougher = 1.2, supplies = 140),
    COASTLANDS("Cobalt Coastlands", "Fliers skip the road", VillageFoe.ARCANINE, tougher = 1.05, supplies = 160),
    HIGHLANDS("Coronet Highlands", "A short road, few posts", VillageFoe.ELECTRODE, tougher = 1.0, supplies = 200),
    ICELANDS("Alabaster Icelands", "Foes slide after a bend", VillageFoe.AVALUGG, tougher = 1.15, supplies = 160),
    ;

    val map: VillageMap get() = VillageMaps.of(this)
    val before: VillagePlace? get() = entries.getOrNull(ordinal - 1)
    val waves: List<List<Pair<VillageFoe, Int>>> get() = VillageMaps.waves(this)
}

internal object VillageMaps {
    fun of(place: VillagePlace): VillageMap = maps.getValue(place)
    fun waves(place: VillagePlace): List<List<Pair<VillageFoe, Int>>> = waves.getValue(place)

    private fun cells(vararg at: Pair<Int, Int>): List<VillagePoint> = at.map { (c, r) -> VillageCell(c, r).centre }
    private fun path(vararg at: Pair<Int, Int>) = VillagePath(cells(*at))
    private fun patch(columns: IntRange, rows: IntRange): Set<VillageCell> = columns.flatMap { c -> rows.map { VillageCell(c, it) } }.toSet()
    private fun points(vararg at: Pair<Int, Int>) = at.map { (x, y) -> VillagePoint(x.toDouble(), y.toDouble()) }

    private val maps: Map<VillagePlace, VillageMap> = mapOf(
        VillagePlace.JUBILIFE to VillageMap(
            roads = listOf(
                VillagePath(
                    points(
                        22 to 426, 105 to 388, 160 to 366, 192 to 375, 222 to 403, 260 to 405, 305 to 378, 350 to 350,
                        382 to 322, 382 to 292, 355 to 268, 318 to 242, 292 to 210, 277 to 165, 276 to 130, 282 to 95,
                    ),
                ),
            ),
            posts = points(105 to 432, 145 to 325, 240 to 365, 280 to 438, 425 to 305, 330 to 300, 350 to 200, 230 to 180),
        ),
        VillagePlace.FIELDLANDS to VillageMap(
            roads = listOf(
                path(0 to 17, 4 to 17, 4 to 11, 10 to 11, 10 to 6, 14 to 6, 14 to 1),
                path(19 to 17, 16 to 17, 16 to 11, 10 to 11, 10 to 6, 14 to 6, 14 to 1),
            ),
            posts = cells(6 to 14, 14 to 14, 8 to 9, 12 to 9, 8 to 5, 12 to 4, 16 to 4, 10 to 13),
        ),
        VillagePlace.MIRELANDS to VillageMap(
            roads = listOf(path(0 to 16, 5 to 16, 5 to 8, 10 to 8, 10 to 14, 15 to 14, 15 to 5, 9 to 5, 9 to 1)),
            posts = cells(3 to 13, 7 to 12, 7 to 6, 12 to 11, 13 to 7, 17 to 10, 12 to 3, 7 to 3),
            mud = patch(4..8, 10..15) + patch(12..17, 9..12) + patch(6..11, 2..3),
        ),
        VillagePlace.COASTLANDS to VillageMap(
            roads = listOf(path(0 to 4, 4 to 4, 4 to 15, 15 to 15, 15 to 8, 18 to 8, 18 to 1)),
            posts = cells(6 to 6, 2 to 12, 6 to 13, 9 to 13, 13 to 13, 13 to 9, 17 to 10, 16 to 6),
            air = path(0 to 4, 9 to 8, 18 to 1),
        ),
        VillagePlace.HIGHLANDS to VillageMap(
            roads = listOf(path(0 to 12, 7 to 12, 7 to 7, 13 to 7, 13 to 1)),
            posts = cells(4 to 14, 5 to 9, 9 to 10, 10 to 5, 15 to 9, 15 to 4),
        ),
        VillagePlace.ICELANDS to VillageMap(
            roads = listOf(path(0 to 17, 16 to 17, 16 to 12, 4 to 12, 4 to 7, 14 to 7, 14 to 1)),
            posts = cells(6 to 15, 13 to 15, 18 to 14, 10 to 10, 2 to 9, 7 to 9, 12 to 5, 16 to 5),
            ice = true,
        ),
    )

    private val waves: Map<VillagePlace, List<List<Pair<VillageFoe, Int>>>> = mapOf(
        VillagePlace.JUBILIFE to listOf(
            listOf(VillageFoe.BIDOOF to 6),
            listOf(VillageFoe.BIDOOF to 8),
            listOf(VillageFoe.BIDOOF to 6, VillageFoe.ZUBAT to 4),
            listOf(VillageFoe.ZUBAT to 10),
            listOf(VillageFoe.GEODUDE to 4, VillageFoe.BIDOOF to 6),
            listOf(VillageFoe.PONYTA to 8),
            listOf(VillageFoe.GEODUDE to 6, VillageFoe.ZUBAT to 6),
            listOf(VillageFoe.PONYTA to 8, VillageFoe.BIDOOF to 8),
            listOf(VillageFoe.GEODUDE to 8, VillageFoe.PONYTA to 8),
            listOf(VillageFoe.KLEAVOR to 1),
        ),
        VillagePlace.FIELDLANDS to listOf(
            listOf(VillageFoe.BIDOOF to 8),
            listOf(VillageFoe.BUIZEL to 6),
            listOf(VillageFoe.BIDOOF to 8, VillageFoe.PONYTA to 2),
            listOf(VillageFoe.BUIZEL to 6, VillageFoe.GEODUDE to 4),
            listOf(VillageFoe.PONYTA to 8),
            listOf(VillageFoe.BIDOOF to 12, VillageFoe.BUIZEL to 4),
            listOf(VillageFoe.GEODUDE to 8, VillageFoe.PONYTA to 4),
            listOf(VillageFoe.BUIZEL to 14),
            listOf(VillageFoe.GEODUDE to 6, VillageFoe.PONYTA to 6, VillageFoe.BUIZEL to 6),
            listOf(VillageFoe.SNORLAX to 1, VillageFoe.BIDOOF to 6),
        ),
        VillagePlace.MIRELANDS to listOf(
            listOf(VillageFoe.CROAGUNK to 5),
            listOf(VillageFoe.ZUBAT to 8),
            listOf(VillageFoe.CROAGUNK to 6, VillageFoe.BIDOOF to 4),
            listOf(VillageFoe.HIPPOPOTAS to 4),
            listOf(VillageFoe.CROAGUNK to 6, VillageFoe.ZUBAT to 6),
            listOf(VillageFoe.BUIZEL to 12),
            listOf(VillageFoe.HIPPOPOTAS to 5, VillageFoe.CROAGUNK to 5),
            listOf(VillageFoe.ZUBAT to 10, VillageFoe.BUIZEL to 6),
            listOf(VillageFoe.HIPPOPOTAS to 7, VillageFoe.CROAGUNK to 7),
            listOf(VillageFoe.CROAGUNK to 6, VillageFoe.LILLIGANT to 1),
        ),
        VillagePlace.COASTLANDS to listOf(
            listOf(VillageFoe.BUIZEL to 6),
            listOf(VillageFoe.DRIFLOON to 4),
            listOf(VillageFoe.SPHEAL to 6),
            listOf(VillageFoe.DRIFLOON to 6, VillageFoe.BUIZEL to 4),
            listOf(VillageFoe.PONYTA to 9),
            listOf(VillageFoe.SPHEAL to 8, VillageFoe.DRIFLOON to 4),
            listOf(VillageFoe.BUIZEL to 10, VillageFoe.PONYTA to 5),
            listOf(VillageFoe.DRIFLOON to 10),
            listOf(VillageFoe.SPHEAL to 8, VillageFoe.PONYTA to 6, VillageFoe.DRIFLOON to 5),
            listOf(VillageFoe.PONYTA to 6, VillageFoe.ARCANINE to 1),
        ),
        VillagePlace.HIGHLANDS to listOf(
            listOf(VillageFoe.GEODUDE to 3),
            listOf(VillageFoe.BRONZOR to 4),
            listOf(VillageFoe.GEODUDE to 5),
            listOf(VillageFoe.CRANIDOS to 5),
            listOf(VillageFoe.BRONZOR to 6, VillageFoe.ZUBAT to 4),
            listOf(VillageFoe.CRANIDOS to 5, VillageFoe.GEODUDE to 3),
            listOf(VillageFoe.PONYTA to 9),
            listOf(VillageFoe.BRONZOR to 7, VillageFoe.CRANIDOS to 4),
            listOf(VillageFoe.GEODUDE to 6, VillageFoe.CRANIDOS to 6),
            listOf(VillageFoe.ELECTRODE to 1),
        ),
        VillagePlace.ICELANDS to listOf(
            listOf(VillageFoe.SWINUB to 7),
            listOf(VillageFoe.BERGMITE to 4),
            listOf(VillageFoe.SWINUB to 8, VillageFoe.ZUBAT to 4),
            listOf(VillageFoe.SPHEAL to 8),
            listOf(VillageFoe.BERGMITE to 5, VillageFoe.SWINUB to 5),
            listOf(VillageFoe.DRIFLOON to 9),
            listOf(VillageFoe.SPHEAL to 7, VillageFoe.BERGMITE to 5),
            listOf(VillageFoe.SWINUB to 16),
            listOf(VillageFoe.BERGMITE to 8, VillageFoe.SPHEAL to 8),
            listOf(VillageFoe.AVALUGG to 1, VillageFoe.BERGMITE to 6),
        ),
    )
}
