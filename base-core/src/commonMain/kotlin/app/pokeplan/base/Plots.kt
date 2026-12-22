package app.pokeplan.base

import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
data class Plot(val id: String, val flavor: String, val startedMillis: Long, val watered: Boolean = false)

enum class PlotStage { DIRT, SPROUT, TALL, FLOWERING, BERRIES }

object Plots {
    const val COUNT = 4
    const val GROW_HOURS = 8
    const val GROW_MILLIS = GROW_HOURS * 3_600_000L
    const val YIELD = 1
    const val WATERED_YIELD = 2

    val FLAVORS: List<String> = listOf("spicy", "sour", "sweet", "dry", "bitter")

    val TREES: Map<String, String> = mapOf("spicy" to "cheri", "sour" to "aspear", "sweet" to "pecha", "dry" to "chesto", "bitter" to "rawst")

    val IDS: List<String> = (1..COUNT).map { "plot-$it" }

    sealed interface Gathered {
        data class Done(val plots: List<Plot>, val flavor: String, val count: Int) : Gathered
        data class Refused(val reason: String) : Gathered
    }

    fun ensure(plots: List<Plot>, now: Long, rng: Random): List<Plot> {
        val have = tidy(plots).map { if (it.startedMillis > now) it.copy(startedMillis = now) else it }.associateBy { it.id }
        return IDS.map { id -> have[id] ?: Plot(id, FLAVORS[rng.nextInt(FLAVORS.size)], now) }
    }

    fun tidy(plots: List<Plot>): List<Plot> = plots.filter { it.id in IDS && it.flavor in FLAVORS }.distinctBy { it.id }.sortedBy { IDS.indexOf(it.id) }

    fun grown(plot: Plot, now: Long): Long = now - minOf(plot.startedMillis, now)

    fun ripe(plot: Plot, now: Long): Boolean = grown(plot, now) >= GROW_MILLIS

    fun millisLeft(plot: Plot, now: Long): Long = (GROW_MILLIS - grown(plot, now)).coerceAtLeast(0)

    fun stage(plot: Plot, now: Long): PlotStage {
        val quarter = (grown(plot, now) * 4 / GROW_MILLIS).toInt().coerceAtMost(4)
        return PlotStage.entries[quarter]
    }

    fun yieldOf(plot: Plot): Int = if (plot.watered) WATERED_YIELD else YIELD

    fun water(plots: List<Plot>, now: Long): List<Plot>? {
        val target = plots.firstOrNull { !it.watered && !ripe(it, now) } ?: return null
        return plots.map { if (it.id == target.id) it.copy(watered = true) else it }
    }

    fun gather(plots: List<Plot>, id: String, now: Long, rng: Random): Gathered {
        val plot = plots.firstOrNull { it.id == id } ?: return Gathered.Refused("That plot is gone.")
        if (!ripe(plot, now)) return Gathered.Refused("Not ripe yet.")
        val next = Plot(id, FLAVORS[rng.nextInt(FLAVORS.size)], now)
        return Gathered.Done(plots.map { if (it.id == id) next else it }, plot.flavor, yieldOf(plot))
    }
}
