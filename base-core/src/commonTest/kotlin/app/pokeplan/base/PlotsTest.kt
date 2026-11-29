package app.pokeplan.base

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlotsTest {
    private val hour = 3_600_000L
    private val t0 = 1_000_000_000L
    private fun fresh() = Plots.ensure(emptyList(), t0, Random(1))

    @Test
    fun fourPlotsStartGrowingTheFirstTimeAndNoneIsRipe() {
        val plots = fresh()
        assertEquals(Plots.IDS, plots.map { it.id })
        assertEquals(4, plots.size)
        assertTrue(plots.all { it.startedMillis == t0 && !it.watered && it.flavor in Plots.FLAVORS })
        assertTrue(plots.none { Plots.ripe(it, t0) })
        assertTrue(plots.all { Plots.stage(it, t0) == PlotStage.DIRT })
    }

    @Test
    fun ensureKeepsWhatExistsAndOnlyFillsWhatIsMissing() {
        val one = Plot("plot-2", "bitter", 5, watered = true)
        val plots = Plots.ensure(listOf(one, Plot("junk", "sweet", 1), Plot("plot-3", "mint", 1), one), t0, Random(2))
        assertEquals(Plots.IDS, plots.map { it.id })
        assertEquals(one, plots[1])
        assertEquals(t0, plots[0].startedMillis)
        assertEquals(plots, Plots.ensure(plots, t0 + hour, Random(9)), "a complete set is left as it is")
    }

    @Test
    fun aPlotIsRipeAtExactlyEightHoursAndNotAMillisecondBefore() {
        val p = fresh()[0]
        assertFalse(Plots.ripe(p, t0 + 8 * hour - 1))
        assertTrue(Plots.ripe(p, t0 + 8 * hour))
        assertEquals(1, Plots.millisLeft(p, t0 + 8 * hour - 1))
        assertEquals(0, Plots.millisLeft(p, t0 + 8 * hour))
    }

    @Test
    fun theTreeGrowsThroughFourStagesOfTwoHoursThenBerries() {
        val p = fresh()[0]
        val stages = listOf(0L, 2 * hour - 1, 2 * hour, 4 * hour, 6 * hour, 8 * hour).map { Plots.stage(p, t0 + it) }
        assertEquals(listOf(PlotStage.DIRT, PlotStage.DIRT, PlotStage.SPROUT, PlotStage.TALL, PlotStage.FLOWERING, PlotStage.BERRIES), stages)
    }

    @Test
    fun aRipePlotWaitsForeverWithoutChange() {
        val p = fresh()[0]
        val year = 365 * 24 * hour
        assertTrue(Plots.ripe(p, t0 + year))
        assertEquals(PlotStage.BERRIES, Plots.stage(p, t0 + year))
        assertEquals(1, Plots.yieldOf(p))
        val done = assertIs<Plots.Gathered.Done>(Plots.gather(listOf(p), p.id, t0 + year, Random(3)))
        assertEquals(1, done.count, "a year is no more berries than eight hours")
    }

    @Test
    fun aClockSetBackNeverDelaysABerryByMoreThanEightHours() {
        val p = Plot("plot-1", "sweet", t0 + 400 * hour)
        assertEquals(0, Plots.grown(p, t0))
        assertFalse(Plots.ripe(p, t0))
        val seen = Plots.ensure(listOf(p), t0, Random(1))[0]
        assertEquals(t0, seen.startedMillis, "a start in the future counts from now")
        assertTrue(Plots.ripe(seen, t0 + 8 * hour))
        assertEquals(Plots.GROW_MILLIS, Plots.millisLeft(seen, t0))
    }

    @Test
    fun waterReachesTheLowestGrowingUnwateredPlot() {
        var plots = fresh()
        val order = mutableListOf<String>()
        repeat(4) {
            val before = plots.filter { it.watered }.map { it.id }.toSet()
            plots = Plots.water(plots, t0 + hour)!!
            order += plots.single { it.watered && it.id !in before }.id
        }
        assertEquals(Plots.IDS, order)
        assertNull(Plots.water(plots, t0 + hour), "all four are watered: nothing left, nothing carried over")
    }

    @Test
    fun waterSkipsARipePlotAndAnAlreadyWateredOne() {
        val plots = listOf(
            Plot("plot-1", "sweet", t0 - 9 * hour),
            Plot("plot-2", "sweet", t0, watered = true),
            Plot("plot-3", "sour", t0),
            Plot("plot-4", "dry", t0),
        )
        val next = Plots.water(plots, t0)!!
        assertEquals(listOf(false, true, true, false), next.map { it.watered })
        assertNull(Plots.water(listOf(plots[0]), t0), "only a ripe plot is left")
    }

    @Test
    fun gatheringGivesOneOrTwoWateredAndStartsTheNextCycleUnwatered() {
        val plain = Plot("plot-1", "spicy", t0)
        val wet = Plot("plot-2", "dry", t0, watered = true)
        val now = t0 + 8 * hour
        val one = assertIs<Plots.Gathered.Done>(Plots.gather(listOf(plain, wet), "plot-1", now, Random(4)))
        assertEquals("spicy" to 1, one.flavor to one.count)
        val two = assertIs<Plots.Gathered.Done>(Plots.gather(listOf(plain, wet), "plot-2", now, Random(4)))
        assertEquals("dry" to 2, two.flavor to two.count)
        val next = two.plots[1]
        assertEquals(now, next.startedMillis)
        assertFalse(next.watered)
        assertFalse(Plots.ripe(next, now))
        assertEquals(plain, two.plots[0], "the other plot is untouched")
    }

    @Test
    fun anUnripeOrMissingPlotCannotBeGathered() {
        val p = fresh()
        assertIs<Plots.Gathered.Refused>(Plots.gather(p, "plot-1", t0 + 8 * hour - 1, Random(1)))
        assertIs<Plots.Gathered.Refused>(Plots.gather(p, "plot-9", t0 + 9 * hour, Random(1)))
    }

    @Test
    fun everyFlavourHasATreeSheet() {
        assertEquals(Plots.FLAVORS.toSet(), Plots.TREES.keys)
        assertEquals(5, Plots.TREES.values.toSet().size)
    }
}
