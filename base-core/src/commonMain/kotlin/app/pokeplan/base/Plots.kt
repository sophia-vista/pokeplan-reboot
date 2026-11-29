package app.pokeplan.base

import kotlinx.serialization.Serializable
import kotlin.random.Random

/** One berry plot (`MODULES/BASE.md` 9.6): a tree of [flavor] that has grown since [startedMillis], and whether upkeep has [watered] it. */
@Serializable
data class Plot(val id: String, val flavor: String, val startedMillis: Long, val watered: Boolean = false)

enum class PlotStage { DIRT, SPROUT, TALL, FLOWERING, BERRIES }

/** The rules of the Berry plots, every number a *(tune)* starting value. Pure: the clock and the random source come in. */
object Plots {
    const val COUNT = 4
    const val GROW_HOURS = 8
    const val GROW_MILLIS = GROW_HOURS * 3_600_000L
    const val YIELD = 1
    const val WATERED_YIELD = 2

    /** The five flavours of the Bag's berries, which are also the tree drawn. */
    val FLAVORS: List<String> = listOf("spicy", "sour", "sweet", "dry", "bitter")

    /** The Emerald tree sheet (`assets/hoenn/berry-trees/<name>.png`) that shows each flavour. */
    val TREES: Map<String, String> = mapOf("spicy" to "cheri", "sour" to "aspear", "sweet" to "pecha", "dry" to "chesto", "bitter" to "rawst")

    val IDS: List<String> = (1..COUNT).map { "plot-$it" }

    sealed interface Gathered {
        data class Done(val plots: List<Plot>, val flavor: String, val count: Int) : Gathered
        data class Refused(val reason: String) : Gathered
    }

    /** The plots as the player sees them: always the four, in order. A plot missing from [plots] starts its first cycle at [now]; one that starts in the future (the clock was set back) starts at [now]. */
    fun ensure(plots: List<Plot>, now: Long, rng: Random): List<Plot> {
        val have = tidy(plots).map { if (it.startedMillis > now) it.copy(startedMillis = now) else it }.associateBy { it.id }
        return IDS.map { id -> have[id] ?: Plot(id, FLAVORS[rng.nextInt(FLAVORS.size)], now) }
    }

    /** Drops what is not a plot of this section (an unknown id or flavour, a repeat). */
    fun tidy(plots: List<Plot>): List<Plot> = plots.filter { it.id in IDS && it.flavor in FLAVORS }.distinctBy { it.id }.sortedBy { IDS.indexOf(it.id) }

    /** Time grown, never more than the clock allows: a start time in the future counts as [now]. */
    fun grown(plot: Plot, now: Long): Long = now - minOf(plot.startedMillis, now)

    fun ripe(plot: Plot, now: Long): Boolean = grown(plot, now) >= GROW_MILLIS

    fun millisLeft(plot: Plot, now: Long): Long = (GROW_MILLIS - grown(plot, now)).coerceAtLeast(0)

    fun stage(plot: Plot, now: Long): PlotStage {
        val quarter = (grown(plot, now) * 4 / GROW_MILLIS).toInt().coerceAtMost(4)
        return PlotStage.entries[quarter]
    }

    fun yieldOf(plot: Plot): Int = if (plot.watered) WATERED_YIELD else YIELD

    /** Waters the lowest-numbered plot that is still growing and not yet watered; null when there is none. */
    fun water(plots: List<Plot>, now: Long): List<Plot>? {
        val target = plots.firstOrNull { !it.watered && !ripe(it, now) } ?: return null
        return plots.map { if (it.id == target.id) it.copy(watered = true) else it }
    }

    /** Gathers a ripe plot: its berries, and the plot starts its next cycle now. */
    fun gather(plots: List<Plot>, id: String, now: Long, rng: Random): Gathered {
        val plot = plots.firstOrNull { it.id == id } ?: return Gathered.Refused("That plot is gone.")
        if (!ripe(plot, now)) return Gathered.Refused("Not ripe yet.")
        val next = Plot(id, FLAVORS[rng.nextInt(FLAVORS.size)], now)
        return Gathered.Done(plots.map { if (it.id == id) next else it }, plot.flavor, yieldOf(plot))
    }
}
