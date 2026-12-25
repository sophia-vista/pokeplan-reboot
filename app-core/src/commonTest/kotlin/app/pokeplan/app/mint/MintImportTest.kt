package app.pokeplan.app.mint

import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.reward.MintEvent
import app.pokeplan.core.reward.Reward
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.Transaction
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import app.pokeplan.mint.StatementImport
import kotlinx.datetime.atStartOfDayIn
import app.pokeplan.mint.TxSource
import app.pokeplan.mint.TxType
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.pokeplan.app.GameStore
import app.pokeplan.app.World
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage

class MintImportTest {
    private class Spy(val inner: GameStore) : World {
        val events = mutableListOf<MintEvent>()
        override fun care(event: app.pokeplan.core.reward.CareEvent) = inner.care(event)
        override fun mint(event: MintEvent): List<Reward>? { events += event; return inner.mint(event) }
    }

    private val csv = "Date,Description,Amount\n2026-11-01,Coffee,-120.00\n2026-11-01,Coffee,-120.00\n2026-11-02,Salary,\"25,000.00\"\nnot a date,Rent,-5.00\n"

    private fun setup(): Triple<MintStore, Spy, String> {
        val clock = FakeClock(1_794_000_000_000L)
        val game = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(7)).also { it.start("Sophia", 25) }
        val spy = Spy(game)
        val mint = MintStore(MemoryStorage(), clock, spy, TimeZone.UTC, rng = Random(3))
        val account = assertNotNull(mint.addAccount("Wallet", AccountType.EWALLET, "PHP").record).id
        return Triple(mint, spy, account)
    }

    @Test fun importsThePreviewedRowsOnceWithProvenanceAndPaysEachSavedRowOnce() {
        val (mint, spy, account) = setup()
        val p = mint.previewStatement(csv, account, order = StatementImport.DateOrder.YEAR_FIRST)
        val preview = assertNotNull(p.preview)
        assertEquals(3, preview.new); assertEquals(1, preview.problems)
        val result = mint.importStatement(preview, preview.rows.filter { it.keptByDefault }.map { it.line }.toSet(), "wallet-nov.csv")
        assertEquals(3, result.added)
        val saved = mint.data.transactions
        assertEquals(3, saved.size)
        assertTrue(saved.all { it.source == TxSource.IMPORTED && it.importBatch == result.batch && it.importLabel == "wallet-nov.csv" && it.fingerprint != null && it.unreviewed })
        assertEquals(-12_000 * 2 + 2_500_000L, MintRules.balance(mint.data, mint.data.accounts.single()).postedMinor)
        assertEquals(3, spy.events.size, "each saved row pays once")
        assertTrue(spy.events.all { it.kind == app.pokeplan.core.reward.MintKind.LOGGED } && spy.events.map { it.ref }.toSet() == saved.map { it.id }.toSet())
        assertTrue(result.rewards.isNotEmpty() && saved.all { mint.data.transactions.first { t -> t.id == it.id }.paid })
        val again = assertNotNull(mint.previewStatement(csv, account, order = StatementImport.DateOrder.YEAR_FIRST).preview)
        assertEquals(3, again.duplicates); assertEquals(0, again.new)
        assertEquals(0, mint.importStatement(again, again.rows.filter { it.keptByDefault }.map { it.line }.toSet(), "wallet-nov.csv").added)
        assertEquals(3, mint.data.transactions.size)
        assertEquals(3, spy.events.size, "importing the same file again pays nothing")
        assertEquals(1, mint.importStatement(again, setOf(again.rows.first().line), "wallet-nov.csv").added, "a row already added can be added again when ticked")
    }

    @Test fun anInterruptedRetryOfTheSamePreviewDoesNotDuplicate() {
        val (mint, _, account) = setup()
        val preview = assertNotNull(mint.previewStatement(csv, account, order = StatementImport.DateOrder.YEAR_FIRST).preview)
        val keep = preview.rows.filter { it.keptByDefault }.map { it.line }.toSet()
        mint.importStatement(preview, keep, "a.csv")
        val retry = mint.importStatement(preview, keep, "a.csv")
        assertEquals(0, retry.added)
        assertEquals("Nothing new to add.", retry.note, "a retry says why nothing was added")
        assertEquals(3, mint.data.transactions.size)
    }

    @Test fun removingABatchLeavesWhatThePlayerWrote() {
        val (mint, _, account) = setup()
        val mine = assertNotNull(mint.record(TxType.EXPENSE, 9_900, account, payee = "Lunch").record)
        val preview = assertNotNull(mint.previewStatement(csv, account, order = StatementImport.DateOrder.YEAR_FIRST).preview)
        val batch = mint.importStatement(preview, preview.rows.filter { it.keptByDefault }.map { it.line }.toSet(), "a.csv").batch!!
        assertEquals(1, mint.importBatches().size); assertEquals(3, mint.importBatches().single().unreviewed)
        mint.markBatchReviewed(batch)
        assertEquals(0, mint.importBatches().single().unreviewed)
        assertEquals(3, mint.removeImportBatch(batch))
        assertEquals(listOf(mine.id), mint.data.transactions.map { it.id })
        assertTrue(mint.importBatches().isEmpty())
    }

    @Test fun editingAnImportedRecordKeepsItsProvenance() {
        val (mint, _, account) = setup()
        val preview = assertNotNull(mint.previewStatement(csv, account, order = StatementImport.DateOrder.YEAR_FIRST).preview)
        mint.importStatement(preview, preview.rows.filter { it.keptByDefault }.map { it.line }.toSet(), "a.csv")
        val t = mint.data.transactions.first()
        val edited = assertNotNull(mint.updateTransaction(t.copy(payee = "Tea", importBatch = null, fingerprint = null, source = TxSource.MANUAL)).record)
        assertEquals(t.importBatch, edited.importBatch); assertEquals(t.fingerprint, edited.fingerprint); assertEquals(TxSource.IMPORTED, edited.source)
    }

    @Test fun anUnreadableFileIsRefusedInWordsAndSavesNothing() {
        val (mint, _, account) = setup()
        assertEquals("That file is empty.", mint.previewStatement("  ", account).refused)
        assertNull(mint.previewStatement("Date,Amount\n2026-11-01,5", "gone").preview)
        assertFalse(mint.previewStatement("Foo,Bar\nx,y", account).columns.usable)
        assertTrue(mint.data.transactions.isEmpty())
    }

    @Test fun cardAndPayLaterStatementsRaiseAndLowerWhatIsOwedAndKeepTheCategory() {
        val (mint, spy, _) = setup()
        val food = assertNotNull(mint.addCategory("Food", app.pokeplan.mint.CategoryKind.EXPENSE)).id
        for (type in listOf(AccountType.CREDIT_CARD, AccountType.PAY_LATER)) {
            val id = assertNotNull(mint.addAccount("Owed ${type.name}", type, "PHP").record).id
            val text = "date,description,amount,category\n2026-11-01,Lunch,-300.00,Food\n2026-11-02,Shoes,-1200.00,\n2026-11-03,Payment,500.00,Unknown\n"
            val preview = assertNotNull(mint.previewStatement(text, id, order = StatementImport.DateOrder.YEAR_FIRST).preview)
            assertEquals(3, preview.new); assertEquals(1, preview.unmatchedCategories)
            assertEquals(3, mint.importStatement(preview, preview.rows.map { it.line }.toSet(), "Pasted CSV").added)
            val account = mint.data.accounts.first { it.id == id }
            assertEquals(300_00 + 1200_00 - 500_00L, MintRules.balance(mint.data, account).postedMinor, "owed rises with a purchase and falls with a payment")
            assertEquals(food, mint.data.transactions.first { it.accountId == id && it.payee == "Lunch" }.categoryId)
            assertNull(mint.data.transactions.first { it.accountId == id && it.payee == "Payment" }.categoryId)
        }
        assertEquals(6, spy.events.size, "three rows on each of two accounts")
    }

    @Test fun anImportPaysNothingWhenProgressionIsOffAndRowsNotSavedNeverPay() {
        val (mint, spy, account) = setup()
        mint.setProgression(false)
        val preview = assertNotNull(mint.previewStatement(csv, account, order = StatementImport.DateOrder.YEAR_FIRST).preview)
        val result = mint.importStatement(preview, preview.rows.filter { it.keptByDefault }.map { it.line }.toSet(), "wallet-nov.csv")
        assertEquals(3, result.added); assertTrue(result.rewards.isEmpty() && spy.events.isEmpty())
        mint.setProgression(true)
        val second = assertNotNull(mint.previewStatement("Date,Description,Amount\n2026-11-09,Tea,-33.00\n2026-11-10,Bus,-44.00\nnot a date,Rent,-5.00\n", account, order = StatementImport.DateOrder.YEAR_FIRST).preview)
        val keep = second.rows.filter { it.keptByDefault }.take(1).map { it.line }.toSet()
        assertEquals(1, mint.importStatement(second, keep, "tea.csv").added)
        assertEquals(1, spy.events.size, "only the saved row pays, not the rows left out or unreadable")
    }

    @Test fun anExpenseCanBecomeATransferAndBack() {
        val (mint, _, account) = setup()
        val other = assertNotNull(mint.addAccount("Bank", AccountType.BANK, "PHP").record).id
        val spent = assertNotNull(mint.record(TxType.EXPENSE, 50_000, account, categoryId = "cat-food", payee = "To my bank").record)
        assertTrue(mint.kindCanChange(spent.id))
        val moved = mint.updateTransaction(spent.copy(type = TxType.TRANSFER, toAccountId = other))
        val tx = assertNotNull(moved.record, moved.refused)
        assertEquals(TxType.TRANSFER, tx.type)
        assertNull(tx.categoryId, "a transfer has no category")
        assertEquals(other, tx.toAccountId)
        assertEquals(50_000L, MintRules.balance(mint.data, mint.data.accounts.first { it.id == other }).postedMinor)
        assertTrue(mint.historyOf(spent.id).any { it.detail.contains("kind expense to transfer") })
        val back = assertNotNull(mint.updateTransaction(tx.copy(type = TxType.EXPENSE)).record)
        assertNull(back.toAccountId, "the second account goes with the transfer")
        assertEquals(0L, MintRules.balance(mint.data, mint.data.accounts.first { it.id == other }).postedMinor)
    }

    @Test fun aTransferNeedsItsSecondAccountAndARecordSomethingCountsOnKeepsItsKind() {
        val (mint, _, account) = setup()
        val spent = assertNotNull(mint.record(TxType.EXPENSE, 1_000, account, payee = "Lunch").record)
        assertNotNull(mint.updateTransaction(spent.copy(type = TxType.TRANSFER)).refused, "no second account chosen")
        assertEquals(TxType.EXPENSE, mint.data.transactions.single().type)
        val refund = assertNotNull(mint.record(TxType.REFUND, 500, account, refundOf = spent.id).record)
        assertFalse(mint.kindCanChange(spent.id), "a refund points at it")
        assertFalse(mint.kindCanChange(refund.id), "a refund is not one of the three kinds")
        assertNotNull(mint.updateTransaction(spent.copy(type = TxType.INCOME)).refused)
    }

    @Test fun aLaterSameAmountIsNewAndARecordCanBeDuplicated() {
        val (mint, _, account) = setup()
        val header = "Date,Description,Amount\n"
        val first = assertNotNull(mint.previewStatement(header + "2026-11-01 10:24,Send Money,512.00\n", account).preview)
        assertEquals(1, mint.importStatement(first, first.rows.map { it.line }.toSet(), "a.csv").added)
        val later = assertNotNull(mint.previewStatement(header + "2026-11-01 10:44,Send Money,512.00\n", account).preview)
        assertEquals(1, later.new)
        assertEquals(1, mint.importStatement(later, later.rows.map { it.line }.toSet(), "b.csv").added)
        val original = mint.data.transactions.first()
        val copy = assertNotNull(mint.duplicateTransaction(original.id).record)
        assertEquals(original.atMillis, copy.atMillis)
        assertEquals(original.amountMinor, copy.amountMinor)
        assertNull(copy.fingerprint)
        assertNull(copy.importBatch)
        assertEquals(3, mint.data.transactions.size)
    }

    @Test fun aTimeInTheFileIsKeptAndARowWithoutOneSitsAtNoon() {
        val (mint, _, account) = setup()
        val timed = "Date,Time,Description,Amount\n2026-11-01,09:15,Coffee,-120.00\n2026-11-01,,Salary,\"25,000.00\"\n2026-11-02 18:40:05,,Dinner,-300.00\n"
        val preview = assertNotNull(mint.previewStatement(timed, account, order = StatementImport.DateOrder.YEAR_FIRST).preview)
        assertEquals(listOf(9 * 3600 + 15 * 60, null, 18 * 3600 + 40 * 60 + 5), preview.rows.map { it.secondOfDay })
        mint.importStatement(preview, preview.rows.map { it.line }.toSet(), "timed.csv")
        val saved = mint.data.transactions.associateBy { it.payee }
        val coffee = saved.getValue("Coffee")
        assertEquals(9 * 3600L + 15 * 60, (coffee.atMillis - coffee.day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()) / 1000)
        assertTrue(MintRules.hasClockTime(coffee) && MintRules.hasClockTime(saved.getValue("Dinner")))
        val salary = saved.getValue("Salary")
        assertTrue((salary.atMillis - salary.day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()) / 1000 in 12 * 3600L..12 * 3600L + 60, "noon")
        assertFalse(MintRules.hasClockTime(salary), "no time in the file, so none is shown")
        assertTrue(MintRules.hasClockTime(assertNotNull(mint.record(TxType.EXPENSE, 100, account, payee = "Typed").record)), "a typed record always has its time")
    }

    @Test fun aChosenTimeOnAnImportedRecordIsShownAndAnotherEditDoesNotInventOne() {
        val (mint, _, account) = setup()
        val preview = assertNotNull(mint.previewStatement("Date,Description,Amount\n2026-11-01,Salary,100.00\n2026-11-01,Rent,-50.00\n", account, order = StatementImport.DateOrder.YEAR_FIRST).preview)
        mint.importStatement(preview, preview.rows.map { it.line }.toSet(), "untimed.csv")
        val saved = mint.data.transactions.associateBy { it.payee }
        assertEquals(false, saved.getValue("Salary").clockKnown)
        val renamed = assertNotNull(mint.updateTransaction(saved.getValue("Salary").copy(payee = "Pay")).record)
        assertFalse(MintRules.hasClockTime(renamed))
        val nine = saved.getValue("Rent").day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds() + 9 * 3_600_000L
        val timed = assertNotNull(mint.updateTransaction(saved.getValue("Rent").copy(atMillis = nine)).record)
        assertTrue(MintRules.hasClockTime(timed), "a time on a whole second is still a time")
    }

    @Test fun aRecordSavedBeforeTheClockFlagKeepsItsOldReading() {
        val (mint, _, account) = setup()
        val typed = assertNotNull(mint.record(TxType.EXPENSE, 100, account, payee = "Typed").record)
        val noon = typed.copy(atMillis = 43_200_000L, importBatch = "csv:1", clockKnown = null)
        assertFalse(MintRules.hasClockTime(noon))
        assertTrue(MintRules.hasClockTime(noon.copy(atMillis = 43_200_001L)))
        val json = Json { encodeDefaults = true }
        val old = JsonObject(json.encodeToJsonElement(Transaction.serializer(), noon).jsonObject - "clockKnown")
        assertEquals(noon, json.decodeFromJsonElement(Transaction.serializer(), old))
    }
}
