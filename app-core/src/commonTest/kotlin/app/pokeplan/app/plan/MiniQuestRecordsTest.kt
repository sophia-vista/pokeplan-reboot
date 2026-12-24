package app.pokeplan.app.plan

import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.base.BaseStore
import app.pokeplan.app.care.CareStore
import app.pokeplan.app.heal.HealStore
import app.pokeplan.app.link.LinkStore
import app.pokeplan.app.mint.MintStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.Frequency
import app.pokeplan.mint.TxType
import app.pokeplan.plan.MiniQuest
import app.pokeplan.plan.Rank
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MiniQuestRecordsTest {

    private val utc = TimeZone.UTC
    private val clock = FakeClock(LocalDateTime(2026, 11, 7, 9, 0).toInstant(utc).toEpochMilliseconds())
    private val storage = MemoryStorage()
    private val game = GameStore(storage, clock, utc, Random(7)).also { it.start("Sophia", 25) }
    private val care = CareStore(MemoryStorage(), clock, game, utc, rng = Random(3))
    private val heal = HealStore(MemoryStorage(), clock, game, utc, rng = Random(3))
    private val mint = MintStore(MemoryStorage(), clock, game, utc, rng = Random(3))
    private val base = BaseStore(MemoryStorage(), clock, game, utc, rng = Random(3))
    private val link = LinkStore(MemoryStorage(), clock, game, utc, rng = Random(3))
    private val all = MiniQuestStores(care, heal, mint, base, link)

    init {
        save { it.copy(tasks = emptyList()) }
    }

    private fun save(change: (AppData) -> AppData) {
        storage.save(GameStore.json.encodeToString(AppData.serializer(), change(game.data)))
        game.reload()
    }

    private fun records() = game.miniQuests().filter { it.from != null }

    private fun quest(module: String): MiniQuest = game.miniQuests().single { it.from == module }

    private fun settle(stores: MiniQuestStores = all) {
        game.pickMiniQuests(stores)
        game.tickMiniQuests(stores)
    }

    private fun chore(title: String = "Water the ferns") = base.addChore(title, Recurrence(RepeatKind.DAILY), base.today).record!!

    private fun followUp(title: String = "Ring Aunt May") = link.addFollowUp(title, due = link.today).record!!

    private fun everything() {
        game.addTask("Renew passport", Rank.B, planned = game.today)
        care.addRoutine("Morning pages")
        chore()
        followUp()
        val account = mint.addAccount("Rainy day fund", AccountType.BANK, "PHP", 100_000).record!!
        mint.addBill("Electric company", "PHP", Frequency.MONTHLY, mint.today, expectedMinor = 500, accountId = account.id)
    }

    @Test
    fun aQuietDayIsThreeGeneralTips() {
        settle(MiniQuestStores(care = care, base = base, link = link, mint = mint))
        assertEquals(3, game.miniQuests().size)
        assertTrue(records().isEmpty())
    }

    @Test
    fun aBusyDayIsThreeRecordsFromThreeModules() {
        everything()
        settle()
        assertEquals(3, records().size)
        assertEquals(3, records().map { it.from }.toSet().size)
        assertFalse(game.canRerollMiniQuests(), "nothing general to swap")
    }

    @Test
    fun theModulesArePickedEvenlyByTheDay() {
        everything()
        val seen = mutableMapOf<String, Int>()
        repeat(120) {
            settle()
            records().forEach { q -> seen[q.from!!] = (seen[q.from!!] ?: 0) + 1 }
            clock.millis += 24 * 60 * 60_000L
        }
        assertEquals(setOf("PLAN", "CARE", "HEAL", "MINT", "BASE", "LINK"), seen.keys)
        assertTrue(seen.values.all { it in 40..80 }, "$seen")
    }

    @Test
    fun fewerThanThreeRecordsAreToppedUpWithTips() {
        chore()
        settle(MiniQuestStores(base = base))
        val quests = game.miniQuests()
        assertEquals(3, quests.size)
        assertEquals(listOf("BASE"), records().map { it.from })
        assertTrue(quests.none { it.record?.module == "BASE" }, "one chore must not tick two quests")
    }

    @Test
    fun aDrinkQuestLeavesTheWaterTipOut() {
        repeat(60) {
            settle(MiniQuestStores(heal = heal))
            assertEquals(3, game.miniQuests().size)
            assertTrue(game.miniQuests().none { it.id == "water" })
            clock.millis += 24 * 60 * 60_000L
        }
    }

    @Test
    fun aHiddenModuleGivesNone() {
        everything()
        game.changeSettings { it.copy(hiddenModules = setOf("PLAN", "CARE", "HEAL", "MINT", "BASE")) }
        settle()
        assertEquals(listOf("LINK"), records().map { it.from })
        assertEquals(3, game.miniQuests().size)
    }

    @Test
    fun aModuleHiddenAfterThePickDropsItsQuest() {
        chore()
        settle(MiniQuestStores(base = base))
        game.changeSettings { it.copy(hiddenModules = setOf("BASE")) }
        assertTrue(records().isEmpty())
        assertEquals(3, game.miniQuests().size)
    }

    @Test
    fun aRecordIsNamedOnlyWhenItsModuleIsOpen() {
        chore()
        followUp()
        game.addTask("Renew passport", Rank.B, planned = game.today)
        settle(MiniQuestStores(base = base, link = link))
        fun text(module: String, locked: Set<String> = emptySet()) = game.miniQuestText(quest(module), all, locked)
        assertTrue("Water the ferns" in text("BASE"))
        assertTrue("Ring Aunt May" in text("LINK"))
        assertTrue("Renew passport" in text("PLAN"))
        assertFalse("Water the ferns" in text("BASE", setOf("BASE")))
        assertFalse("Ring Aunt May" in text("LINK", setOf("LINK")))
        assertFalse("Renew passport" in text("PLAN", setOf("PLAN")))
    }

    @Test
    fun healAndMintAreNamedInGeneralWordsAndNothingOfTheirsIsKept() {
        val account = mint.addAccount("Rainy day fund", AccountType.BANK, "PHP", 100_000).record!!
        val bill = mint.addBill("Electric company", "PHP", Frequency.MONTHLY, mint.today, expectedMinor = 500, accountId = account.id).record!!
        settle(MiniQuestStores(heal = heal, mint = mint))
        val words = listOf("HEAL", "MINT").joinToString { game.miniQuestText(quest(it), all, emptySet()) }
        val kept = game.data.counters.keys.joinToString()
        listOf("Rainy day fund", "Electric company", account.id, bill.id).forEach {
            assertFalse(it in words)
            assertFalse(it in kept)
        }
    }

    @Test
    fun noRecordIdIsKeptInTheSharedSave() {
        val chore = chore()
        val followUp = followUp()
        val routine = care.addRoutine("Morning pages")
        settle(MiniQuestStores(care = care, base = base, link = link))
        val kept = game.data.counters.keys.joinToString()
        listOf(chore.id, followUp.id, routine.id, "Water the ferns").forEach { assertFalse(it in kept) }
    }

    @Test
    fun aRecordQuestTicksOnlyForItsOwnAction() {
        val picked = chore()
        followUp()
        settle(MiniQuestStores(base = base, link = link))
        val other = chore("Sweep the step")
        base.complete(other.id)
        game.addTask("Unrelated", Rank.B, planned = game.today).let { game.completeTask(it.id) }
        heal.logDrink(250)
        game.tickMiniQuests(all)
        assertFalse(game.miniQuestDone(quest("BASE").id))
        assertFalse(game.miniQuestDone(quest("LINK").id))
        base.complete(picked.id)
        game.tickMiniQuests(all)
        assertTrue(game.miniQuestDone(quest("BASE").id))
        assertFalse(game.miniQuestDone(quest("LINK").id))
    }

    @Test
    fun eachModuleTicksFromItsOwnAction() {
        val account = mint.addAccount("Bank", AccountType.BANK, "PHP", 100_000).record!!
        val bill = mint.addBill("Water", "PHP", Frequency.MONTHLY, mint.today, expectedMinor = 500, accountId = account.id).record!!
        val routine = care.addRoutine("Morning pages")
        val item = followUp()
        val cases = listOf<Pair<String, () -> Unit>>(
            "CARE" to { care.completeRoutine(routine.id) },
            "HEAL" to { heal.logDrink(250) },
            "MINT" to { mint.settleAndRecord(bill.id, mint.today, 500) },
            "LINK" to { link.complete(item.id) },
        )
        settle(MiniQuestStores(care, heal, mint, null, null))
        cases.take(3).forEach { (module, action) ->
            assertFalse(game.miniQuestDone(quest(module).id), module)
            clock.millis += 60_000L
            action()
            game.tickMiniQuests(all)
            assertTrue(game.miniQuestDone(quest(module).id), module)
        }
    }

    @Test
    fun aPlanTaskTicksOnceItsUndoWindowHasPassed() {
        val task = game.addTask("Renew passport", Rank.B, planned = game.today)
        settle(MiniQuestStores())
        game.completeTask(task.id)
        game.tickMiniQuests(all)
        assertFalse(game.miniQuestDone(quest("PLAN").id), "it can still be undone")
        clock.millis += 60_000L
        game.tick()
        game.tickMiniQuests(all)
        assertTrue(game.miniQuestDone(quest("PLAN").id))
    }

    @Test
    fun aLinkToDoAndAnAccountCheckTick() {
        val account = mint.addAccount("Bank", AccountType.BANK, "PHP", 100_000).record!!
        val item = followUp()
        mint.record(TxType.EXPENSE, 2_500, account.id, categoryId = "cat-food", payee = "Market", atMillis = clock.millis - 86_400_000L)
        settle(MiniQuestStores(mint = mint, link = link))
        clock.millis += 60_000L
        link.complete(item.id)
        mint.reconcile(account.id, 97_500)
        game.tickMiniQuests(all)
        assertTrue(game.miniQuestDone(quest("LINK").id))
        assertTrue(game.miniQuestDone(quest("MINT").id))
    }

    @Test
    fun aQuestKeepsItsPlaceAfterItIsDone() {
        val picked = chore()
        settle(MiniQuestStores(base = base))
        val before = game.miniQuests()
        base.complete(picked.id)
        followUp()
        settle()
        assertEquals(before, game.miniQuests())
        assertTrue(game.miniQuestDone(quest("BASE").id))
    }

    @Test
    fun aRerollKeepsTheRecordAndSwapsTheTips() {
        chore()
        settle(MiniQuestStores(base = base))
        val before = game.miniQuests()
        game.rerollMiniQuests()
        val after = game.miniQuests()
        assertEquals(3, after.size)
        assertEquals(before.filter { it.from != null }, after.filter { it.from != null })
        assertTrue(after.filter { it.from == null }.none { it in before })
        assertFalse(game.canRerollMiniQuests())
    }
}
