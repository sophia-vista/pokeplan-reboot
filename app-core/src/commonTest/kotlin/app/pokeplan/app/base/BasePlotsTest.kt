package app.pokeplan.app.base

import app.pokeplan.app.GameStore
import app.pokeplan.app.World
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.base.BaseKinds
import app.pokeplan.base.Plots
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.Reward
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BasePlotsTest {
    private val utc = TimeZone.UTC
    private val saturday = LocalDateTime(2026, 11, 7, 10, 0).toInstant(utc).toEpochMilliseconds()

    private class Bridge(val inner: GameStore) : World {
        override fun care(event: app.pokeplan.core.reward.CareEvent) = inner.care(event)
        override fun base(event: BaseEvent): List<Reward>? = inner.base(event)
        override fun ownedDecorations(): Set<String> = inner.ownedDecorations()
        override fun grantBerries(flavor: String, count: Int): Boolean = inner.grantBerries(flavor, count)
    }

    private class Setup(val game: GameStore, val home: BaseStore, val clock: FakeClock, val storage: MemoryStorage)

    private fun setup(): Setup {
        val clock = FakeClock(saturday)
        val game = GameStore(MemoryStorage(), clock, utc, Random(7))
        game.start("Sophia", 25)
        val storage = MemoryStorage()
        return Setup(game, BaseStore(storage, clock, Bridge(game), utc, rng = Random(3)), clock, storage)
    }

    private fun Setup.doChore(title: String) {
        val c = assertNotNull(home.addChore(title, Recurrence(RepeatKind.DAILY)).record)
        home.complete(c.id)
    }

    private fun Setup.berries(): Int = Plots.FLAVORS.sumOf { game.data.player.inventory[Items.berry(it)] }

    @Test
    fun theFlavoursAreTheBagsFiveBerries() {
        assertEquals(Items.flavors.values.toSet(), Plots.FLAVORS.toSet())
    }

    @Test
    fun theFirstLookStartsFourPlotsAndNothingIsRipeBeforeEightHours() {
        val s = setup()
        assertTrue(s.home.data.plots.isEmpty(), "nothing is stored before the plots are looked at")
        val plots = s.home.plots()
        assertEquals(4, plots.size)
        assertEquals(plots, s.home.data.plots)
        s.clock.advance(Plots.GROW_MILLIS - 1)
        assertTrue(s.home.plots().none { Plots.ripe(it, s.clock.nowMillis()) })
        assertIs<Plots.Gathered.Refused>(s.home.gatherPlot("plot-1"))
        assertEquals(0, s.berries())
    }

    @Test
    fun aRipePlotGivesOneBerryOfItsFlavourToTheBagAndStartsAgain() {
        val s = setup()
        val flavor = s.home.plots()[0].flavor
        s.clock.advance(Plots.GROW_MILLIS)
        val done = assertIs<Plots.Gathered.Done>(s.home.gatherPlot("plot-1"))
        assertEquals(flavor to 1, done.flavor to done.count)
        assertEquals(1, s.game.data.player.inventory[Items.berry(flavor)])
        val next = s.home.data.plots.first { it.id == "plot-1" }
        assertEquals(s.clock.nowMillis(), next.startedMillis)
        assertFalse(Plots.ripe(next, s.clock.nowMillis()))
        assertIs<Plots.Gathered.Refused>(s.home.gatherPlot("plot-1"), "gathered twice in a row")
        assertEquals(1, s.berries())
    }

    @Test
    fun aRipeTreeWaitsWithoutWiltingAndTheTimeDoesNotAddBerries() {
        val s = setup()
        s.home.plots()
        s.clock.advance(400 * 24 * 3_600_000L)
        val ripe = s.home.plots()
        assertTrue(ripe.all { Plots.ripe(it, s.clock.nowMillis()) && !it.watered })
        assertEquals(1, assertIs<Plots.Gathered.Done>(s.home.gatherPlot("plot-2")).count)
    }

    @Test
    fun aChoreDoneWatersOnePlotAndAWateredBerryYieldsTwo() {
        val s = setup()
        s.home.plots()
        s.doChore("Vacuum")
        assertEquals(listOf(true, false, false, false), s.home.data.plots.map { it.watered })
        s.clock.advance(Plots.GROW_MILLIS)
        assertEquals(2, assertIs<Plots.Gathered.Done>(s.home.gatherPlot("plot-1")).count)
        assertEquals(1, assertIs<Plots.Gathered.Done>(s.home.gatherPlot("plot-2")).count)
        assertEquals(3, s.berries())
        assertFalse(s.home.data.plots.first { it.id == "plot-1" }.watered, "the next cycle starts dry")
    }

    @Test
    fun maintenanceWatersToo() {
        val s = setup()
        s.home.plots()
        val sch = assertNotNull(s.home.addSchedule("Service the boiler", s.home.today).record)
        s.home.completeMaintenance(sch.id)
        assertEquals(1, s.home.data.plots.count { it.watered })
    }

    @Test
    fun theFirstPaymentSeedsThePlotsAndWatersTheFirst() {
        val s = setup()
        s.doChore("Vacuum")
        assertEquals(4, s.home.data.plots.size)
        assertTrue(s.home.data.plots[0].watered)
    }

    @Test
    fun undoAndDoneAgainWatersNothingMore() {
        val s = setup()
        s.home.plots()
        val c = assertNotNull(s.home.addChore("Vacuum", Recurrence(RepeatKind.DAILY)).record)
        val entry = assertNotNull(s.home.complete(c.id).record)
        assertEquals(1, s.home.data.plots.count { it.watered })
        s.home.undo(entry.id)
        assertEquals(1, s.home.data.plots.count { it.watered }, "an undo takes no water back")
        s.home.complete(c.id)
        assertEquals(1, s.home.data.plots.count { it.watered }, "the same occurrence pays, and waters, once")
    }

    @Test
    fun aPaymentThatDidNotHappenWatersNothing() {
        val capped = setup()
        capped.home.plots()
        repeat(app.pokeplan.base.BaseRules.CHORES_PAID_PER_DAY) { capped.doChore("chore $it") }
        assertTrue(capped.home.data.plots.all { it.watered })
        capped.clock.advance(Plots.GROW_MILLIS)
        assertIs<Plots.Gathered.Done>(capped.home.gatherPlot("plot-1"))
        capped.doChore("one more than the day pays")
        assertFalse(capped.home.data.plots.first { it.id == "plot-1" }.watered, "the daily cap paid nothing, so nothing was watered")

        val off = setup()
        off.home.plots()
        off.home.setProgression(false)
        off.doChore("Vacuum")
        assertTrue(off.home.data.plots.none { it.watered }, "Habitat Discovery off: no water")
        off.clock.advance(Plots.GROW_MILLIS)
        assertEquals(1, assertIs<Plots.Gathered.Done>(off.home.gatherPlot("plot-1")).count, "gathering still works")
    }

    @Test
    fun aFullStackPaysAPokePerBerryThatDoesNotFit() {
        val s = setup()
        val flavor = Plots.FLAVORS.first()
        assertTrue(s.game.grantBerries(flavor, app.pokeplan.core.pokemon.Inventory.MAX_STACK))
        val coins = s.game.data.player.coins
        assertTrue(s.game.grantBerries(flavor, 2))
        assertEquals(app.pokeplan.core.pokemon.Inventory.MAX_STACK, s.game.data.player.inventory[Items.berry(flavor)])
        assertEquals(coins + 2, s.game.data.player.coins)
    }

    @Test
    fun noBagNoGathering() {
        val clock = FakeClock(saturday)
        val home = BaseStore(MemoryStorage(), clock, object : app.pokeplan.app.BaseWorld {}, utc, rng = Random(3))
        home.plots()
        clock.advance(Plots.GROW_MILLIS)
        assertIs<Plots.Gathered.Refused>(home.gatherPlot("plot-1"))
        assertTrue(Plots.ripe(home.data.plots[0], clock.nowMillis()), "and the plot stays ripe")
    }

    @Test
    fun plotsSurviveAReopenAndAreExportedAndErased() {
        val s = setup()
        val before = s.home.plots()
        val again = BaseStore(s.storage, s.clock, Bridge(s.game), utc, rng = Random(5))
        assertEquals(before, again.data.plots)
        assertTrue(again.export(setOf(BaseKinds.PLOTS)).contains("plot-1"))
        assertFalse(again.export(setOf(BaseKinds.ROOM)).contains("plot-1"))
        again.erase(BaseKinds.PLOTS)
        assertTrue(again.data.plots.isEmpty())
        assertEquals(4, again.plots().size, "after an erase they start again")
        again.eraseAll()
        assertTrue(again.data.plots.isEmpty())
    }
}
