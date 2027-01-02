package app.pokeplan.app.base

import app.pokeplan.app.testing.FakeClock
import kotlinx.datetime.plus
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.BaseKind
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.base.ChoreState
import app.pokeplan.base.EntryStatus
import app.pokeplan.base.HitKind
import app.pokeplan.base.BaseKinds
import app.pokeplan.base.BaseRules
import app.pokeplan.base.RecordStatus
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import app.pokeplan.base.SchedulePolicy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.Origin
import app.pokeplan.app.Place
import app.pokeplan.app.Tutorials
import app.pokeplan.app.World
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.completeTutorial
import app.pokeplan.app.encounters
import app.pokeplan.app.homeEggMeter
import app.pokeplan.app.meet
import app.pokeplan.app.methodProgress
import app.pokeplan.app.placeOf
import app.pokeplan.app.pokemon
import app.pokeplan.app.rockDays
import app.pokeplan.app.tutorialOffered

private fun app.pokeplan.app.base.BaseStore.choreViews() = app.pokeplan.base.BaseRules.views(data, today, kotlinx.datetime.DayOfWeek.MONDAY)

class BaseStoreTest {

    private val utc = TimeZone.UTC
    private val saturday = LocalDateTime(2026, 11, 7, 18, 0).toInstant(utc).toEpochMilliseconds()
    private val today = LocalDate(2026, 11, 7)

    private class Spy(val inner: GameStore) : World {
        val events = mutableListOf<BaseEvent>()
        override fun care(event: app.pokeplan.core.reward.CareEvent) = inner.care(event)
        override fun base(event: BaseEvent): List<Reward>? { events += event; return inner.base(event) }
        override fun baseFilled(recordId: String) = inner.baseFilled(recordId)
        override fun baseCooked(recipeId: String) = inner.baseCooked(recipeId)
        override fun baseRestocked() = inner.baseRestocked()
        val kept = mutableListOf<app.pokeplan.core.reward.KeptEvent>()
        override fun kept(event: app.pokeplan.core.reward.KeptEvent): List<Reward>? { kept += event; return inner.kept(event) }
    }

    private class Setup(val game: GameStore, val storage: MemoryStorage, var home: BaseStore, val spy: Spy, val clock: FakeClock)

    private fun setup(started: Boolean = true): Setup {
        val clock = FakeClock(saturday)
        val game = GameStore(MemoryStorage(), clock, utc, Random(7))
        if (started) game.start("Sophia", 25)
        val spy = Spy(game)
        val storage = MemoryStorage()
        return Setup(game, storage, BaseStore(storage, clock, spy, utc, rng = Random(3)), spy, clock)
    }

    private fun Setup.reopen() { home = BaseStore(storage, clock, spy, utc, rng = Random(11)) }

    private val Setup.candies get() = game.data.player.inventory[Items.RARE_CANDY] ?: 0

    private fun Setup.chore(title: String, recurrence: Recurrence = Recurrence(), firstDue: LocalDate? = null) = assertNotNull(home.addChore(title, recurrence, firstDue).record)

    private val daily = Recurrence(RepeatKind.DAILY)
    private val weekly = Recurrence(RepeatKind.WEEKLY)

    private val secrets = listOf("Zorblax-9000 sweep", "Quuxville-Annex", "Zorblax-instr-77", "Zorblax-note-55", "Zorblax-supply", "Zorblax-asset", "SN-ZORBLAX-0042", "Zorblax-cost-4500")

    @Test
    fun aFilledCardPaysOnceForItsSupply() {
        val s = setup()
        val soap = assertNotNull(s.home.addSupply("Dish soap").record)
        val candies = s.candies
        val kitchen = s.home.data.areas.first { it.name == "Kitchen" }.id
        assertTrue(s.home.fillQuantity(soap.id, 2000).rewards.isNotEmpty())
        assertTrue(s.home.fillArea(soap.id, kitchen).rewards.isEmpty())
        assertEquals(candies + 1, s.candies)
        assertEquals(kitchen, s.home.data.supplies.single().areaId)
        assertEquals(2000L, s.home.data.supplies.single().quantityMilli)
    }

    @Test
    fun aFilledCardPaysNothingWithRewardsOff() {
        val s = setup()
        val soap = assertNotNull(s.home.addSupply("Dish soap").record)
        s.home.setProgression(false)
        val candies = s.candies
        assertTrue(s.home.fillQuantity(soap.id, 1000).rewards.isEmpty())
        assertEquals(candies, s.candies)
    }

    @Test
    fun theStartingAreasAreSeededOnceAndDeletingThemAllDoesNotBringThemBack() {
        val s = setup()
        assertEquals(BaseRules.STARTING_AREAS, s.home.data.areas.map { it.name })
        assertTrue(s.home.data.settings.areasSeeded)
        s.home.data.areas.map { it.id }.forEach { s.home.deleteArea(it) }
        assertTrue(s.home.data.areas.isEmpty())
        s.reopen()
        assertTrue(s.home.data.areas.isEmpty(), "deleted starting areas stay deleted after reopening")
        val t = setup()
        t.reopen(); t.reopen()
        assertEquals(BaseRules.STARTING_AREAS.size, t.home.data.areas.size)
    }

    @Test
    fun aTitleOnlyChoreIsAWheneverChoreAndARecurringOneStartsToday() {
        val s = setup()
        val whenever = s.chore("Water the plants")
        assertNull(whenever.firstDue)
        assertEquals(ChoreState.ANYTIME, s.home.choreView(whenever.id)!!.state)
        val repeating = assertNotNull(s.home.addChore("Sweep", weekly).record)
        assertEquals(today, repeating.firstDue)
        assertEquals(ChoreState.DUE, s.home.choreView(repeating.id)!!.state)
        assertTrue(s.spy.events.isEmpty(), "making chores never pays")
    }

    @Test
    fun aWheneverChoreUndoneAndDoneAnotherDayPaysOnce() {
        val s = setup()
        val c = s.chore("Water the plants")
        val first = s.home.complete(c.id)
        assertTrue(first.rewards.isNotEmpty())
        s.home.undo(assertNotNull(first.record).id)
        s.clock.advanceDays(1)
        val candies = s.candies
        val again = s.home.complete(c.id)
        assertEquals(ChoreState.DONE, s.home.choreView(c.id)!!.state, "it is still done")
        assertTrue(again.rewards.isEmpty())
        assertEquals(candies, s.candies)
    }

    @Test
    fun aWheneverChoreStaysPaidAfterAThousandOtherHomePayments() {
        val s = setup()
        val c = s.chore("Sort the cables")
        val first = s.home.complete(c.id)
        assertTrue(first.rewards.isNotEmpty())
        s.home.undo(assertNotNull(first.record).id)
        repeat(GameStore.HOME_PAID_KEPT + 1) { assertNotNull(s.game.base(BaseEvent("home:chore:other:$it", BaseKind.CHORE, s.clock.nowMillis(), "other"))) }

        assertEquals(emptyList(), s.home.complete(c.id).rewards)
        assertEquals(GameStore.HOME_PAID_KEPT + 1, s.game.data.basePaid.size)
    }

    @Test
    fun eachWheneverChorePaysForItselfAndARepeatingOneForEachDay() {
        val s = setup()
        val a = s.chore("Water the plants")
        val b = s.chore("Fix the shelf")
        assertTrue(s.home.complete(a.id).rewards.isNotEmpty())
        assertTrue(s.home.complete(b.id).rewards.isNotEmpty(), "each whenever chore pays for itself")
        val dated = s.chore("Bins", daily, today)
        assertTrue(s.home.complete(dated.id).rewards.isNotEmpty())
        s.clock.advanceDays(1)
        assertTrue(s.home.complete(dated.id).rewards.isNotEmpty(), "a repeating chore pays for each day")
    }

    @Test
    fun aWheneverChoreCanBeSkippedAndPutOffAndPaysOnceWhenDone() {
        val s = setup()
        val c = s.chore("Water the plants")
        assertTrue(s.home.skip(c.id))
        assertEquals(ChoreState.SKIPPED, s.home.choreView(c.id)!!.state)
        assertNull(s.home.complete(c.id).record, "a skipped chore waits for tomorrow")
        s.clock.advanceDays(1)
        assertEquals(ChoreState.ANYTIME, s.home.choreView(c.id)!!.state)
        assertTrue(s.home.defer(c.id, today.plus(4, kotlinx.datetime.DateTimeUnit.DAY)))
        val put = s.home.choreView(c.id)!!
        assertEquals(ChoreState.UPCOMING to today.plus(4, kotlinx.datetime.DateTimeUnit.DAY), put.state to put.dueDay)
        assertTrue(s.home.defer(c.id, today.plus(8, kotlinx.datetime.DateTimeUnit.DAY)), "it can be put off again")
        assertEquals(1, s.home.data.entries.count { it.status == app.pokeplan.base.EntryStatus.DEFERRED })
        assertTrue(s.home.complete(c.id).rewards.isNotEmpty(), "done early still pays")
        assertEquals(ChoreState.DONE, s.home.choreView(c.id)!!.state)
    }

    @Test
    fun anEmptyTitleAndABadRepeatAreRefusedWithAReason() {
        val s = setup()
        for (bad in listOf(
            s.home.addChore("   "),
            s.home.addChore("x", Recurrence(RepeatKind.DAILY, every = 0)),
            s.home.addChore("x", Recurrence(RepeatKind.DAILY, every = BaseRules.EVERY_MAX + 1)),
            s.home.addChore("x", Recurrence(RepeatKind.WEEKLY, weekdays = listOf(8))),
            s.home.addChore("x".repeat(BaseRules.TITLE_MAX + 1)),
        )) { assertNull(bad.record); assertNotNull(bad.refused) }
        assertTrue(s.home.data.chores.isEmpty())
    }

    @Test
    fun completingAChorePaysOnceAndTheEventAndTheSharedSaveCarryNothingPrivate() {
        val s = setup()
        val area = assertNotNull(s.home.addArea("Quuxville-Annex"))
        val c = assertNotNull(s.home.addChore("Zorblax-9000 sweep", weekly, null, "Zorblax-instr-77", area.id).record)
        val sup = assertNotNull(s.home.addSupply("Zorblax-supply", "bottles", 3000, 1000, notes = "Zorblax-note-55").record)
        val asset = assertNotNull(s.home.addAsset("Zorblax-asset", serial = "SN-ZORBLAX-0042").record)
        s.home.setQuantity(sup.id, 500)
        assertTrue(s.spy.events.isEmpty())
        val before = s.candies
        val out = s.home.complete(c.id)
        val entry = assertNotNull(out.record)
        assertTrue(entry.paid && out.rewards.isNotEmpty() && out.rewards.any { it is Reward.Candies })
        assertTrue(s.candies > before)
        val e = s.spy.events.single()
        assertEquals(BaseKind.CHORE, e.kind)
        val text = GameStore.json.encodeToString(BaseEvent.serializer(), e)
        assertEquals(setOf("id", "kind", "nowMillis", "ref", "module"), GameStore.json.parseToJsonElement(text).jsonObject.keys)
        assertEquals("home", GameStore.json.parseToJsonElement(text).jsonObject.getValue("module").jsonPrimitive.content)
        val shared = GameStore.json.encodeToString(AppData.serializer(), s.game.data)
        val log = s.game.data.rewardLog.joinToString("\n") { it.source }
        for (secret in secrets + listOf(area.id, sup.id, asset.id)) {
            assertTrue(secret !in text, "the event leaked $secret: $text")
            assertTrue(secret !in shared, "the shared save holds $secret")
            assertTrue(secret !in log, "the reward log holds $secret")
        }
        assertTrue("Habitat Discovery" in log)
    }

    @Test
    fun undoingAndCompletingTheSameOccurrenceAgainPaysNothingTheSecondTime() {
        val s = setup()
        val c = s.chore("Dishes", daily)
        val first = s.home.complete(c.id)
        assertTrue(assertNotNull(first.record).paid)
        val afterFirst = s.candies
        s.home.undo(first.record!!.id)
        assertEquals(ChoreState.DUE, s.home.choreView(c.id)!!.state, "undo makes it wait again")
        val second = s.home.complete(c.id)
        assertFalse(assertNotNull(second.record).paid)
        assertTrue(second.rewards.isEmpty())
        assertEquals(afterFirst, s.candies, "no second candy")
        assertEquals(1, s.game.data.basePaid.size)
        assertEquals(2, s.spy.events.size)
        assertEquals(s.spy.events[0].id, s.spy.events[1].id, "the event names the occurrence")
    }

    @Test
    fun everyChoreOfADayIsPaidAndRecorded() {
        val s = setup()
        val ids = (1..6).map { s.chore("Chore $it").id }
        val results = ids.map { s.home.complete(it) }
        assertEquals(List(6) { true }, results.map { assertNotNull(it.record).paid })
        assertTrue(results.last().rewards.isNotEmpty())
        assertEquals(6, s.home.data.entries.count { it.status == EntryStatus.DONE })
        assertEquals(6, s.spy.events.size, "every chore is paid, no daily cap")
        assertTrue(ids.all { s.home.choreView(it)!!.state == ChoreState.DONE })
    }

    @Test
    fun withProgressionOffNothingIsPaidAndNoEventIsSent() {
        val s = setup()
        s.home.setProgression(false)
        val c = s.chore("Dishes")
        val before = s.candies
        val m = assertNotNull(s.home.addSchedule("Filter", today).record)
        val out = s.home.complete(c.id)
        assertFalse(assertNotNull(out.record).paid)
        assertTrue(out.rewards.isEmpty())
        assertFalse(assertNotNull(s.home.completeMaintenance(m.id).record).paid)
        assertFalse(assertNotNull(s.home.logMaintenance("Fixed the door").record).paid)
        assertTrue(s.spy.events.isEmpty())
        assertEquals(before, s.candies)
    }

    @Test
    fun skippingAndDeferringNeverPayAndDeferToTodayOrBeforeIsRefused() {
        val s = setup()
        val a = s.chore("Skip me", daily)
        val b = s.chore("Defer me", daily)
        assertTrue(s.home.skip(a.id))
        assertEquals(ChoreState.SKIPPED, s.home.choreView(a.id)!!.state)
        assertFalse(s.home.skip(a.id), "nothing is waiting any more")
        assertFalse(s.home.defer(b.id, today))
        assertFalse(s.home.defer(b.id, LocalDate(2026, 11, 1)))
        assertTrue(s.home.defer(b.id, LocalDate(2026, 11, 9)))
        val v = s.home.choreView(b.id)!!
        assertEquals(ChoreState.UPCOMING, v.state)
        assertEquals(LocalDate(2026, 11, 9), v.dueDay)
        assertTrue(s.spy.events.isEmpty())
        assertTrue(s.home.data.entries.none { it.paid })
    }

    @Test
    fun aRecurringChoreAMonthLaterShowsOneOverdueOccurrenceAndCompletingItWorks() {
        val s = setup()
        val c = s.chore("Bins", weekly, today)
        s.clock.advanceDays(17)
        val views = s.home.choreViews()
        assertEquals(1, views.size)
        val v = views.single()
        assertEquals(ChoreState.OVERDUE, v.state)
        assertEquals(LocalDate(2026, 11, 21), v.occurrence)
        val out = s.home.complete(c.id)
        val entry = assertNotNull(out.record)
        assertEquals(LocalDate(2026, 11, 21), entry.dueDay)
        assertEquals(LocalDate(2026, 11, 24), entry.day)
        assertTrue(entry.paid)
        val after = s.home.choreView(c.id)!!
        assertEquals(ChoreState.UPCOMING, after.state, "the overdue occurrence is settled; the next one is simply upcoming")
        assertEquals(LocalDate(2026, 11, 28), after.dueDay)
    }

    @Test
    fun aChoreDoneEarlyCountsAndPays() {
        val s = setup()
        val tomorrow = LocalDate(2026, 11, 8)
        val c = s.chore("Tax papers", firstDue = tomorrow)
        assertEquals(ChoreState.UPCOMING, s.home.choreView(c.id)!!.state)
        val entry = assertNotNull(s.home.complete(c.id).record)
        assertEquals(tomorrow, entry.dueDay)
        assertTrue(entry.paid)
        assertEquals(ChoreState.DONE, s.home.choreView(c.id)!!.state)
    }

    @Test
    fun pausingAndArchivingKeepHistoryAndDeletingRemovesIt() {
        val s = setup()
        val c = s.chore("Mop", daily)
        assertNotNull(s.home.complete(c.id).record)
        s.home.setChoreStatus(c.id, RecordStatus.PAUSED)
        assertEquals(ChoreState.PAUSED, s.home.choreView(c.id)!!.state)
        assertNull(s.home.complete(c.id).record, "a paused chore is not waiting")
        s.home.setChoreStatus(c.id, RecordStatus.ARCHIVED)
        assertTrue(s.home.choreViews().isEmpty(), "archived is out of the active views")
        assertEquals(1, s.home.data.entries.size)
        assertEquals(1, BaseRules.history(s.home.data, c.id).size)
        s.home.setChoreStatus(c.id, RecordStatus.ACTIVE)
        assertEquals(ChoreState.DONE, s.home.choreView(c.id)!!.state)
        val other = s.chore("Other")
        s.home.complete(other.id)
        s.home.deleteChore(c.id)
        assertTrue(s.home.data.chores.none { it.id == c.id } && s.home.data.entries.none { it.choreId == c.id })
        assertEquals(1, s.home.data.entries.size, "another chore's history stays")
    }

    @Test
    fun editingAChoreNeverRewritesWhatWasDone() {
        val s = setup()
        val c = s.chore("Vacuum", weekly, today)
        assertNotNull(s.home.complete(c.id).record)
        val entries = s.home.data.entries
        val edited = assertNotNull(s.home.updateChore(c.copy(title = "Vacuum the floor", recurrence = daily)).record)
        assertEquals("Vacuum the floor", edited.title)
        assertEquals(daily, edited.recurrence)
        assertEquals(entries, s.home.data.entries)
        assertNotNull(s.home.updateChore(edited.copy(title = "")).refused)
        assertEquals("Vacuum the floor", s.home.data.chores.single().title)
    }

    @Test
    fun quantityChangesLeaveATraceAndGoingBelowZeroIsRefused() {
        val s = setup()
        val sup = assertNotNull(s.home.addSupply("Soap", "bottles", 3000, 2000).record)
        assertEquals("bottles", sup.unit); assertEquals(2000L, sup.lowMilli)
        assertNull(s.home.adjust(sup.id, -1000, "used one"))
        assertEquals(2000L, s.home.data.supplies.single().quantityMilli)
        val adj = s.home.data.adjustments.single()
        assertEquals(3000L, adj.beforeMilli); assertEquals(2000L, adj.afterMilli); assertEquals("used one", adj.reason)
        assertNotNull(s.home.adjust(sup.id, -5000))
        assertEquals(2000L, s.home.data.supplies.single().quantityMilli, "unchanged after a refusal")
        assertEquals(1, s.home.data.adjustments.size)
        assertNull(s.home.setQuantity(sup.id, 7000))
        assertEquals(2, s.home.data.adjustments.size)
        assertNotNull(s.home.setQuantity(sup.id, -1))
        assertNull(s.home.setQuantity(sup.id, null), "unknown is allowed")
        assertNull(s.home.data.supplies.single().quantityMilli)
        assertNotNull(s.home.adjust(sup.id, 1000), "an unknown quantity cannot change by a difference")
        assertNotNull(s.home.adjust("nope", 1000))
        assertTrue(s.spy.events.isEmpty())
    }

    @Test
    fun lowStockIsDerivedDismissalIsClearedByAChangeAndUnknownIsNeverLow() {
        val s = setup()
        val sup = assertNotNull(s.home.addSupply("Soap", "bottles", 2000, 2000).record)
        val unknown = assertNotNull(s.home.addSupply("Mystery", "pieces", null, 2000).record)
        assertEquals(listOf(sup.id), BaseRules.lowSupplies(s.home.data).map { it.id })
        assertFalse(BaseRules.isLow(unknown))
        s.home.dismissLow(sup.id)
        assertTrue(BaseRules.lowSupplies(s.home.data).isEmpty())
        assertEquals(1, BaseRules.lowSupplies(s.home.data, includeQuieted = true).size)
        assertTrue(BaseRules.restockList(s.home.data).single().low, "still on the restocking list")
        s.home.setQuantity(sup.id, 1000)
        assertFalse(s.home.data.supplies.first { it.id == sup.id }.lowDismissed)
        assertEquals(1, BaseRules.lowSupplies(s.home.data).size, "low again after a change")
    }

    @Test
    fun theRestockListIsLowSuppliesPlusManualEntriesMergedOneLinePerThingToBuy() {
        val s = setup()
        val soap = assertNotNull(s.home.addSupply("Soap", "bottles", 1000, 2000).record)
        val rice = assertNotNull(s.home.addSupply("Rice", "kg", 5000, 1000).record)
        val manual = assertNotNull(s.home.addRestock("Batteries"))
        val byHand = assertNotNull(s.home.addRestock("", rice.id))
        assertEquals("Rice", byHand.name)
        assertNull(s.home.addRestock("again", rice.id), "one entry per supply")
        val list = BaseRules.restockList(s.home.data)
        assertEquals(3, list.size)
        assertEquals(soap.id, list[0].supply?.id)
        assertEquals(setOf("Batteries", "Rice"), list.drop(1).map { it.name }.toSet())
        assertEquals("Enter how much there is now.", s.home.bought(supplyId = soap.id), "a low supply leaves the list only with a quantity")
        assertNull(s.home.bought(supplyId = soap.id, newQuantityMilli = 6000))
        assertEquals(6000L, s.home.data.supplies.first { it.id == soap.id }.quantityMilli)
        assertEquals("That supply is not low.", s.home.bought(supplyId = soap.id, newQuantityMilli = 7000), "bought once, not twice")
        assertEquals(1, s.home.data.adjustments.size)
        assertNull(s.home.bought(entryId = byHand.id, addMilli = 3000))
        assertEquals(8000L, s.home.data.supplies.first { it.id == rice.id }.quantityMilli)
        s.home.removeRestock(manual.id)
        assertTrue(BaseRules.restockList(s.home.data).isEmpty())
        assertTrue(s.home.data.adjustments.all { it.reason == BaseRules.REASON_BOUGHT })
        assertTrue(s.spy.events.isEmpty(), "supply, quantity and restock edits never send an event")
    }

    @Test
    fun buyingARestockingLineChangesStockOnceAndUndoBringsBackTheLine() {
        val s = setup()
        val rice = assertNotNull(s.home.addSupply("Rice", "kg", 5000, 1000).record)
        val line = assertNotNull(s.home.addRestock("", rice.id))
        val before = s.home.data
        assertNull(s.home.bought(entryId = line.id, addMilli = 2000))
        assertEquals(7000L, s.home.data.supplies.single().quantityMilli)
        assertTrue(s.home.data.restock.isEmpty(), "the line leaves the list")
        val adj = s.home.data.adjustments.single()
        assertEquals(5000L, adj.beforeMilli); assertEquals(7000L, adj.afterMilli); assertEquals(BaseRules.REASON_BOUGHT, adj.reason)
        assertNotNull(s.home.bought(entryId = line.id, addMilli = 2000), "one adjustment per bought line")
        assertEquals(7000L, s.home.data.supplies.single().quantityMilli)
        assertEquals(1, s.home.data.adjustments.size)
        s.home.restore(before)
        assertEquals(5000L, s.home.data.supplies.single().quantityMilli, "undo brings back the stock")
        assertEquals(line, s.home.data.restock.single(), "and the line")
        assertTrue(s.spy.events.isEmpty())
    }

    @Test
    fun aHandWrittenRestockLineCanBeLinkedToASupplyAndTickedOffWithoutStock() {
        val s = setup()
        val soap = assertNotNull(s.home.addSupply("Soap", "bottles", 6000, 2000).record)
        val line = assertNotNull(s.home.addRestock("Soap refill", soap.id))
        val shown = BaseRules.restockList(s.home.data).single()
        assertEquals("Soap", shown.name, "a linked line is shown as the stock item")
        assertEquals(line.id, shown.entry?.id)
        assertNull(s.home.bought(entryId = line.id), "no quantity just ticks the line off")
        assertEquals(6000L, s.home.data.supplies.single().quantityMilli, "the stock is untouched")
        assertTrue(s.home.data.adjustments.isEmpty())
        assertTrue(s.home.data.restock.isEmpty())
        assertTrue(s.spy.events.isEmpty())
    }

    @Test
    fun aStockChangeKeepsItsReasonAndTheSupplyShowsTheLastFew() {
        val s = setup()
        val soap = assertNotNull(s.home.addSupply("Soap", "bottles", 3000, 2000).record)
        assertNull(s.home.setQuantity(soap.id, 4000, BaseRules.REASON_COUNTED))
        s.clock.advanceDays(1)
        assertNull(s.home.adjust(soap.id, -1500, BaseRules.REASON_USED))
        s.clock.advanceDays(1)
        assertNull(s.home.adjust(soap.id, 2000, BaseRules.REASON_BOUGHT))
        s.clock.advanceDays(1)
        assertNull(s.home.adjust(soap.id, 500, BaseRules.REASON_CORRECTION))
        val recent = s.home.recentAdjustments(soap.id)
        assertEquals(4, recent.size)
        assertEquals(listOf(BaseRules.REASON_CORRECTION, BaseRules.REASON_BOUGHT, BaseRules.REASON_USED, BaseRules.REASON_COUNTED), recent.map { it.reason })
        assertEquals(4500L, recent.first().beforeMilli); assertEquals(5000L, recent.first().afterMilli)
        assertEquals(recent.take(2), s.home.recentAdjustments(soap.id, limit = 2))
        assertEquals(today.plus(kotlinx.datetime.DatePeriod(days = 3)), s.home.dayOf(recent.first().atMillis), "newest first, dated")
        assertEquals(today, s.home.dayOf(recent.last().atMillis))
        assertEquals(0, s.home.recentAdjustments("nope").size)
        assertTrue(s.spy.events.isEmpty(), "adjusting stock is administrative and pays nothing")
    }

    @Test
    fun aWarrantyThatEndsBeforeItStartsIsRefused() {
        val s = setup()
        val asset = assertNotNull(s.home.addAsset("Fridge").record)
        assertNotNull(s.home.addWarranty(asset.id, "Shop", startDay = LocalDate(2026, 1, 1), expiryDay = LocalDate(2025, 12, 31)).refused)
        assertNotNull(s.home.addWarranty("nope", "Shop").refused)
        assertNotNull(s.home.addWarranty(asset.id, "Shop", startDay = LocalDate(2026, 1, 1), expiryDay = LocalDate(2028, 1, 1)).record)
        assertEquals(1, s.home.data.warranties.size)
        assertNotNull(s.home.addAsset(" ").refused)
        assertTrue(s.spy.events.isEmpty(), "creating schedules, warranties and notes never pays")
    }

    @Test
    fun editingAScheduleKeepsTheDateItCountsFromUnlessTheDateOrTheKindOfRepeatChanged() {
        val s = setup()
        val made = assertNotNull(s.home.addSchedule("Filter", LocalDate(2026, 1, 31), Recurrence(RepeatKind.MONTHLY)).record)
        val moved = made.copy(nextDue = LocalDate(2026, 2, 28))
        s.home.restore(s.home.data.copy(schedules = listOf(moved)))
        val renamed = assertNotNull(s.home.updateSchedule(moved.copy(title = "Water filter", firstDue = LocalDate(2026, 2, 28))).record)
        assertEquals(LocalDate(2026, 1, 31), renamed.firstDue, "a rename does not make the 31st drift to the 28th")
        assertEquals(LocalDate(2026, 3, 31), BaseRules.advance(renamed, LocalDate(2026, 2, 28), kotlinx.datetime.DayOfWeek.MONDAY).nextDue)
        val redated = assertNotNull(s.home.updateSchedule(renamed.copy(nextDue = LocalDate(2026, 3, 10))).record)
        assertEquals(LocalDate(2026, 3, 10), redated.firstDue, "a new date is a new start")
        val weekly = assertNotNull(s.home.updateSchedule(redated.copy(recurrence = Recurrence(RepeatKind.WEEKLY))).record)
        assertEquals(weekly.nextDue, weekly.firstDue)
    }

    @Test
    fun completingMaintenanceRecordsItMovesTheNextDatePaysOnceAndNeverMakesCostAnythingElse() {
        val s = setup()
        val asset = assertNotNull(s.home.addAsset("Zorblax-asset", serial = "SN-ZORBLAX-0042").record)
        val sched = assertNotNull(s.home.addSchedule("Descale", today, Recurrence(RepeatKind.MONTHLY), SchedulePolicy.FIXED, asset.id, "Zorblax-instr-77").record)
        assertTrue(s.spy.events.isEmpty())
        val out = s.home.completeMaintenance(sched.id, "Zorblax-note-55", "Zorblax-cost-4500")
        val rec = assertNotNull(out.record)
        assertTrue(rec.paid && out.rewards.isNotEmpty())
        assertEquals("Zorblax-cost-4500", rec.cost)
        assertEquals(sched.id, rec.scheduleId); assertEquals(asset.id, rec.assetId)
        assertEquals(LocalDate(2026, 12, 7), s.home.data.schedules.single().nextDue)
        val e = s.spy.events.single()
        assertEquals(BaseKind.MAINTENANCE, e.kind)
        val text = GameStore.json.encodeToString(BaseEvent.serializer(), e)
        val shared = GameStore.json.encodeToString(AppData.serializer(), s.game.data)
        for (secret in secrets) { assertTrue(secret !in text, "event leaked $secret"); assertTrue(secret !in shared, "save holds $secret") }
        val back = s.home.data.schedules.single().copy(nextDue = today)
        assertNotNull(s.home.updateSchedule(back).record)
        val again = s.home.completeMaintenance(sched.id)
        assertFalse(assertNotNull(again.record).paid)
        assertTrue(again.rewards.isEmpty())
        assertEquals(2, s.home.data.maintenance.size)
        assertEquals(s.spy.events[0].id, s.spy.events[1].id, "the event names schedule and due date")
        assertEquals(1, s.game.data.basePaid.size)
    }

    @Test
    fun aOneTimeScheduleIsArchivedAfterItsWorkAndAFutureDayIsRefused() {
        val s = setup()
        val sched = assertNotNull(s.home.addSchedule("Replace the filter", today).record)
        assertNotNull(s.home.completeMaintenance(sched.id, day = LocalDate(2026, 11, 9)).refused)
        assertTrue(assertNotNull(s.home.completeMaintenance(sched.id).record).paid)
        assertEquals(RecordStatus.ARCHIVED, s.home.data.schedules.single().status)
        assertNotNull(s.home.completeMaintenance(sched.id).refused)
        assertEquals(1, s.home.data.maintenance.size)
    }

    @Test
    fun anAfterDoneScheduleCountsFromTheDayItWasDone() {
        val s = setup()
        val sched = assertNotNull(s.home.addSchedule("Oil the hinges", LocalDate(2026, 11, 1), Recurrence(RepeatKind.WEEKLY), SchedulePolicy.AFTER_DONE).record)
        assertNotNull(s.home.completeMaintenance(sched.id).record)
        assertEquals(LocalDate(2026, 11, 14), s.home.data.schedules.single().nextDue)
    }

    @Test
    fun loggingOneOffMaintenancePaysEveryTimeWithNoDailyShare() {
        val s = setup()
        val a = assertNotNull(s.home.logMaintenance("Fixed the door", notes = "Zorblax-note-55", cost = "Zorblax-cost-4500").record)
        assertTrue(a.paid); assertNull(a.scheduleId); assertEquals("Zorblax-cost-4500", a.cost)
        assertTrue(assertNotNull(s.home.logMaintenance("Fixed the tap").record).paid)
        assertTrue(assertNotNull(s.home.logMaintenance("Fixed the lamp").record).paid, "no daily share: the third pays too")
        assertEquals(3, s.spy.events.size)
        assertEquals(3, s.home.data.maintenance.count { it.paid })
        assertNotNull(s.home.logMaintenance(" ").refused)
        s.clock.advanceDays(1)
        assertTrue(assertNotNull(s.home.logMaintenance("Fixed the fan").record).paid, "the next day pays again")
    }

    @Test
    fun deletingAnAssetRemovesItsWarrantiesButKeepsSchedulesRecordsUnlinked() {
        val s = setup()
        val asset = assertNotNull(s.home.addAsset("Fridge").record)
        s.home.addWarranty(asset.id, "Shop")
        val sched = assertNotNull(s.home.addSchedule("Defrost", today, Recurrence(RepeatKind.MONTHLY), assetId = asset.id).record)
        s.home.completeMaintenance(sched.id)
        s.home.deleteAsset(asset.id)
        val d = s.home.data
        assertTrue(d.assets.isEmpty() && d.warranties.isEmpty())
        assertEquals(1, d.schedules.size); assertNull(d.schedules.single().assetId)
        assertEquals(1, d.maintenance.size); assertNull(d.maintenance.single().assetId)
    }

    @Test
    fun searchFindsAcrossKinds() {
        val s = setup()
        s.chore("Zorblax dusting")
        s.home.addSupply("Zorblax soap", "bottles")
        val asset = assertNotNull(s.home.addAsset("Zorblax lamp").record)
        s.home.addSchedule("Zorblax service", today)
        s.home.addWarranty(asset.id, provider = "Zorblax Co")
        val kinds = s.home.search("ZORBLAX").map { it.kind }.toSet()
        assertEquals(setOf(HitKind.CHORE, HitKind.SUPPLY, HitKind.ASSET, HitKind.MAINTENANCE, HitKind.WARRANTY), kinds)
        assertTrue(s.home.search("   ").isEmpty())
        assertTrue(s.spy.events.isEmpty())
    }

    private fun Setup.fill(): String {
        val area = assertNotNull(home.addArea("Quuxville-Annex")).id
        val c = assertNotNull(home.addChore("Zorblax-9000 sweep", daily, null, areaId = area).record)
        home.complete(c.id)
        val sup = assertNotNull(home.addSupply("Zorblax-supply", "bottles", 3000, 1000, areaId = area).record)
        home.setQuantity(sup.id, 4000)
        home.addRestock("Batteries")
        val asset = assertNotNull(home.addAsset("Zorblax-asset", serial = "SN-ZORBLAX-0042", areaId = area).record)
        home.addWarranty(asset.id, "Shop")
        val sc = assertNotNull(home.addSchedule("Service", today, Recurrence(RepeatKind.MONTHLY), assetId = asset.id).record)
        home.completeMaintenance(sc.id)
        return area
    }

    @Test
    fun exportHoldsOnlyTheChosenKindsAndTheFormatMarker() {
        val s = setup()
        s.fill()
        val json = GameStore.json
        fun keys(text: String) = json.parseToJsonElement(text).jsonObject.keys
        val chores = s.home.export(setOf(BaseKinds.CHORES))
        assertEquals(setOf("format", "unit", "chores", "entries"), keys(chores))
        assertEquals("pokelife-home-export", json.parseToJsonElement(chores).jsonObject.getValue("format").jsonPrimitive.content)
        assertTrue("Zorblax-9000 sweep" in chores && "Zorblax-supply" !in chores && "Quuxville-Annex" !in chores && "SN-ZORBLAX-0042" !in chores)
        val assets = s.home.export(setOf(BaseKinds.ASSETS, BaseKinds.AREAS))
        assertEquals(setOf("format", "unit", "areas", "assets", "schedules", "maintenance", "warranties"), keys(assets))
        assertTrue("SN-ZORBLAX-0042" in assets && "Zorblax-9000 sweep" !in assets)
        val all = s.home.export()
        assertEquals(setOf("format", "unit", "areas", "chores", "entries", "supplies", "adjustments", "restock", "assets", "schedules", "maintenance", "warranties", "plots", "recipes", "cookingComponents", "cookingSubstitutions", "cookingNotes", "cookingFavorites", "cookingFrameworks", "basket"), keys(all))
        assertTrue("settings" !in all && "pokemon" !in all.lowercase() && "Sophia" !in all)
        assertEquals(setOf("format", "unit"), keys(s.home.export(emptySet())))
    }

    @Test
    fun erasingAKindErasesOnlyThatKindAndUnlinksPointersAndLeavesTheGameAlone() {
        val s = setup()
        val area = s.fill()
        val player = s.game.data.player
        val settings = s.home.data.settings
        s.home.erase(BaseKinds.AREAS)
        var d = s.home.data
        assertTrue(d.areas.isEmpty())
        assertEquals("Zorblax-9000 sweep", d.chores.single().title); assertNull(d.chores.single().areaId)
        assertNull(d.supplies.single().areaId); assertNull(d.assets.single().areaId)
        assertEquals(1, d.entries.size)
        assertTrue(area !in s.home.export())
        s.home.erase(BaseKinds.ASSETS)
        d = s.home.data
        assertTrue(d.assets.isEmpty() && d.schedules.isEmpty() && d.maintenance.isEmpty() && d.warranties.isEmpty())
        assertEquals(1, d.chores.size, "other kinds stay")
        s.home.erase(BaseKinds.CHORES)
        assertTrue(s.home.data.chores.isEmpty() && s.home.data.entries.isEmpty())
        assertEquals(1, s.home.data.supplies.size)
        s.home.erase(BaseKinds.SUPPLIES)
        assertTrue(s.home.data.supplies.isEmpty() && s.home.data.adjustments.isEmpty() && s.home.data.restock.isEmpty())
        s.home.eraseAll()
        assertEquals(s.home.data.copy(settings = settings), s.home.data)
        assertTrue(s.home.data.run { areas.isEmpty() && chores.isEmpty() && supplies.isEmpty() && assets.isEmpty() })
        assertEquals(settings, s.home.data.settings)
        assertEquals(player, s.game.data.player, "Pokémon, Bag and Poké are untouched")
    }

    @Test
    fun eraseAllKeepsTheSettingsAndTheStartingAreasDoNotComeBack() {
        val s = setup()
        s.home.setProgression(false)
        s.home.addUnit("crates")
        s.home.eraseAll()
        assertTrue(s.home.data.areas.isEmpty())
        s.reopen()
        assertTrue(s.home.data.areas.isEmpty())
        assertFalse(s.home.data.settings.progression)
        assertTrue("crates" in s.home.data.settings.units)
    }

    @Test
    fun aReopenedStoreReadsBackIdenticalData() {
        val s = setup()
        s.fill()
        s.home.setWarrantyLeadDays(14)
        val before = s.home.data
        assertTrue(before.chores.isNotEmpty() && before.entries.isNotEmpty() && before.maintenance.isNotEmpty())
        s.reopen()
        assertEquals(before, s.home.data)
        assertEquals(before, BaseStore(MemoryStorage(BaseStore.json.encodeToString(app.pokeplan.base.BaseData.serializer(), before)), s.clock, s.spy, utc).data)
    }

    @Test
    fun theTidyTutorialIsOfferedAfterOnboardingOnlyWhileHomeHasNoRecords() {
        assertFalse(setup(started = false).game.tutorialOffered(Tutorials.BASE_TIDY, homeRecords = 0))
        val s = setup()
        assertTrue(s.game.tutorialOffered(Tutorials.BASE_TIDY, homeRecords = 0))
        assertFalse(s.game.tutorialOffered(Tutorials.BASE_TIDY, homeRecords = 1))
    }

    @Test
    fun theTidyTutorialGivesOneHouseholdPokemonIntoBasesPartyAsLeadOnceWithNoRecordMeterOrCap() {
        val s = setup()
        val rewards = assertNotNull(s.game.completeTutorial(Tutorials.BASE_TIDY))
        val egg = rewards.filterIsInstance<Reward.Hatched>().single().pokemon
        assertEquals(egg.id, s.game.data.player.partyOf(PartyIds.BASE).single().id)
        assertEquals(Place.Party(PartyIds.BASE), s.game.placeOf(egg.id))
        assertEquals(Region.BASE, s.game.data.origins[egg.id]?.region)
        assertEquals(Origin.How.HABITAT_EGG, s.game.data.origins[egg.id]?.how)
        assertEquals(egg.id, s.game.data.player.baseLead?.id)
        assertEquals(0, s.game.homeEggMeter())
        assertTrue(s.game.data.basePaid.isEmpty() && s.game.data.activeDays.isEmpty())
        assertTrue(s.home.data.chores.isEmpty() && s.home.data.entries.isEmpty())
        assertFalse(s.game.tutorialOffered(Tutorials.BASE_TIDY))
        assertNull(s.game.completeTutorial(Tutorials.BASE_TIDY))
        assertEquals(1, s.game.data.player.partyOf(PartyIds.BASE).size)
        assertEquals(2, s.game.data.player.pokemon.size)
    }

    @Test
    fun cooksDrawPokemonToThePokeblockWithAtMostFiveWaiting() {
        val s = setup()
        val block = app.pokeplan.core.life.PokemonMethod.POKEBLOCK
        val base = app.pokeplan.core.life.LifeModule.BASE
        s.home.cooked("soup")
        s.home.cooked("soup")
        assertEquals(3, s.game.encounters(base).size, "a recipe counts once a day")
        assertEquals(0, s.game.methodProgress(block))
        val found = s.game.encounters(base).first()
        assertNull(s.game.meet(found.id, found.options.single().speciesId), "it takes a while to come")
        s.home.cooked("adobo")
        assertEquals(5, s.game.encounters(base).size)
        assertEquals(3, s.game.methodProgress(block))
        s.clock.advanceDays(1)
        s.home.cooked("soup")
        assertEquals(5, s.game.encounters(base).size)
        assertEquals(12, s.game.methodProgress(block), "progress beyond five waiting is kept")
        assertTrue(s.game.encounters(base).all { it.method == block })
    }

    @Test
    fun fourDaysOfPuttingAwayDigUpOneFossil() {
        val s = setup()
        fun fossils() = Items.fossils.keys.sumOf { s.game.data.player.inventory[it] }
        for (day in 1..4) {
            s.game.baseRestocked()
            s.game.baseRestocked()
            assertEquals(day % 4, s.game.rockDays(), "day $day counts once")
            s.clock.advanceDays(1)
        }
        assertEquals(1, fossils())
        assertNotNull(s.game.data.rockFind)
    }

    @Test
    fun upkeepsBringRotomInFormsNotYetHeld() {
        val s = setup()
        val base = app.pokeplan.core.life.LifeModule.BASE
        fun upkeep(n: Int) = s.game.base(BaseEvent("u$n", app.pokeplan.core.reward.BaseKind.MAINTENANCE, s.clock.nowMillis(), "r$n"))
        fun forms() = s.game.encounters(base).map { it.options.single() }.also { options -> assertTrue(options.all { it.speciesId == 479 }) }.map { it.formIdentifier }
        upkeep(0)
        assertEquals(3, forms().toSet().size)
        val first = s.game.encounters(base).first()
        assertNotNull(s.game.meet(first.id, 479))
        upkeep(1)
        val waiting = forms()
        assertEquals(5, waiting.size)
        assertEquals(5, waiting.toSet().size)
        assertFalse(first.options.single().formIdentifier in waiting)
        assertEquals(6, app.pokeplan.core.dex.Dex.formsOf(479).size)
        assertEquals(0, s.game.homeEggMeter(), "upkeep no longer fills the Habitat Egg meter")
    }

    @Test
    fun fivePaidChoresFindASecretBaseAndMeetingItsPokemonStartsBasesParty() {
        val s = setup()
        val c = s.chore("Dishes", daily)
        val method = app.pokeplan.core.life.PokemonMethod.SECRET_BASE
        val base = app.pokeplan.core.life.LifeModule.BASE
        val progress = listOf(4, 3, 2, 11, 20)
        val waiting = listOf(1, 3, 5, 5, 5)
        for (day in 1..5) {
            assertTrue(assertNotNull(s.home.complete(c.id).record).paid, "day $day pays")
            assertEquals(progress[day - 1], s.game.methodProgress(method), "day $day")
            assertEquals(waiting[day - 1], s.game.encounters(base).size, "day $day")
            s.clock.advanceDays(1)
        }
        assertEquals(0, s.game.homeEggMeter(), "a chore no longer fills the Habitat Egg meter")
        val found = s.game.encounters(base).first()
        assertNotNull(s.game.meet(found.id, found.options.single().speciesId))
        assertEquals(5, s.game.encounters(base).size, "kept progress brings the next one")
        assertEquals(15, s.game.methodProgress(method))
        val met = s.game.data.player.partyOf(PartyIds.BASE).single()
        assertEquals(Origin.How.SECRET_BASE, s.game.data.origins[met.id]?.how)
        assertEquals(Region.BASE, s.game.data.origins[met.id]?.region)
        assertEquals(met.id, s.game.data.player.baseLead?.id)
    }

    @Test
    fun aRecordOfWorkAndAWarrantyCanBeCorrected() {
        val s = setup()
        val asset = assertNotNull(s.home.addAsset("Kettle").record)
        val w = assertNotNull(s.home.addWarranty(asset.id, "Shop", startDay = LocalDate(2026, 1, 1), expiryDay = LocalDate(2027, 1, 1)).record)
        val fixed = assertNotNull(s.home.updateWarranty(w.copy(expiryDay = LocalDate(2028, 3, 4), provider = " Other shop ")).record)
        assertEquals(LocalDate(2028, 3, 4), fixed.expiryDay)
        assertEquals("Other shop", fixed.provider)
        assertNotNull(s.home.updateWarranty(w.copy(expiryDay = LocalDate(2025, 1, 1))).refused)

        val r = assertNotNull(s.home.logMaintenance("Descaled").record)
        val moved = assertNotNull(s.home.updateMaintenanceRecord(r.copy(day = LocalDate(2026, 11, 1), title = " Descaled the kettle ", cost = "PHP 50")).record)
        assertEquals(LocalDate(2026, 11, 1), moved.day)
        assertEquals("Descaled the kettle", moved.title)
        assertEquals(r.paid, moved.paid, "a correction never pays and never takes back")
        assertNotNull(s.home.updateMaintenanceRecord(r.copy(day = today.plus(kotlinx.datetime.DatePeriod(days = 1)))).refused)
        assertNotNull(s.home.updateMaintenanceRecord(r.copy(title = " ")).refused)
    }

    @Test
    fun choreHistoryOlderThanAYearIsDroppedWhenSomethingNewIsAdded() {
        val s = setup()
        val c = s.chore("Dishes", daily)
        s.home.complete(c.id)
        s.clock.advanceDays(1)
        s.home.complete(c.id)
        val newest = s.home.data.entries.maxBy { it.day }.id
        assertEquals(2, s.home.data.entries.size)
        s.clock.advanceDays(BaseRules.ENTRY_KEEP_DAYS + 1)
        val d = s.chore("Bins")
        s.home.complete(d.id)
        assertEquals(listOf(c.id, d.id), s.home.data.entries.map { it.choreId }, "each chore keeps only its newest")
        assertEquals(newest, s.home.data.entries.first().id, "the older entry of the same chore is gone")
    }

    @Test
    fun aDoneOneTimeChoreDoesNotComeBackAfterAYear() {
        val s = setup()
        val once = s.chore("Assemble shelf")
        assertNotNull(s.home.complete(once.id).record)
        s.clock.advanceDays(BaseRules.ENTRY_KEEP_DAYS + 1)
        s.home.complete(s.chore("Bins").id)
        assertNull(s.home.complete(once.id).record, "still done")
    }

    @Test
    fun maintenanceByNameOnlyStartsOneIntervalAheadAndIsNotOverdue() {
        val s = setup()
        val once = assertNotNull(s.home.addSchedule("Test smoke alarm", null).record)
        assertEquals(today.plus(7, kotlinx.datetime.DateTimeUnit.DAY), once.nextDue)
        val monthly = assertNotNull(s.home.addSchedule("Change the aircon filter", null, Recurrence(RepeatKind.MONTHLY, 2)).record)
        assertEquals(LocalDate(2027, 1, 7), monthly.nextDue)
        assertEquals(monthly.nextDue, monthly.firstDue)
        assertFalse(monthly.remind)
        val weekly = assertNotNull(s.home.addSchedule("Descale the kettle", null, Recurrence(RepeatKind.WEEKLY)).record)
        assertEquals(LocalDate(2026, 11, 14), weekly.nextDue)
        s.home.data.schedules.forEach { assertTrue(BaseRules.scheduleView(it, today).state != app.pokeplan.base.DueState.OVERDUE && BaseRules.scheduleView(it, today).state != app.pokeplan.base.DueState.DUE) }
        assertTrue(BaseRules.overview(s.home.data, today, kotlinx.datetime.DayOfWeek.MONDAY).maintenance.none { it.state == app.pokeplan.base.DueState.OVERDUE || it.state == app.pokeplan.base.DueState.DUE })
        s.home.setScheduleRemind(weekly.id, true)
        val ups = BaseReminders.upcoming(s.home.data, s.game.data, saturday, utc)
        assertTrue(ups.all { it.atMillis > saturday })
        assertFalse(s.home.data.schedules.any { it.nextDue <= today })
    }

    @Test
    fun explicitFirstDueIsKeptAndChoreByTitleStillWorks() {
        val s = setup()
        assertEquals(today, assertNotNull(s.home.addSchedule("Filter", today).record).nextDue)
        assertNotNull(s.home.addChore("Take out the trash").record)
        assertEquals(BaseRules.STARTING_AREAS, s.home.data.areas.map { it.name })
        assertFalse(s.home.data.areas.any { it.name == "Condo" })
    }

    @Test
    fun areaRenameAndDeleteKeepRecords() {
        val s = setup()
        val a = assertNotNull(s.home.addArea("Wine cellar"))
        val c = assertNotNull(s.home.addChore("Sweep", areaId = a.id).record)
        s.home.renameArea(a.id, "Terrace")
        assertEquals("Terrace", s.home.data.areas.first { it.id == a.id }.name)
        s.home.deleteArea(a.id)
        assertTrue(s.home.data.areas.none { it.id == a.id })
        assertNotNull(s.home.data.chores.firstOrNull { it.id == c.id })
    }

    @Test
    fun creatingASupplyCallsKeptOnceAndEditingItDoesNot() {
        val s = setup()
        val supply = assertNotNull(s.home.addSupply("Rice", "kg", 2_000).record)
        val mine = s.spy.kept.filter { it.id == "home:supply:${supply.id}" }
        assertEquals(1, mine.size)
        assertEquals(app.pokeplan.core.reward.KeptModule.BASE, mine.single().module)
        val before = s.spy.kept.size
        assertNotNull(s.home.updateSupply(supply.copy(notes = "brown")).record)
        s.home.adjust(supply.id, 500)
        assertEquals(before, s.spy.kept.size, "an edit or a quantity change is not kept")
    }
}
