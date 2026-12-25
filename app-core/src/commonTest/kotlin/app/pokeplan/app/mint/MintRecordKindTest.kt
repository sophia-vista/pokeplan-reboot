package app.pokeplan.app.mint

import app.pokeplan.app.testing.FakeClock
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.Transaction
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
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
import app.pokeplan.app.storage.MemoryStorage

class MintRecordKindTest {
    private fun setup(): Pair<MintStore, String> {
        val clock = FakeClock(1_794_000_000_000L)
        val game = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(7)).also { it.start("Sophia", 25) }
        val mint = MintStore(MemoryStorage(), clock, game, TimeZone.UTC, rng = Random(3))
        val account = assertNotNull(mint.addAccount("Wallet", AccountType.EWALLET, "PHP").record).id
        return mint to account
    }

    @Test fun anExpenseCanBecomeATransferAndBack() {
        val (mint, account) = setup()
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
        val (mint, account) = setup()
        val spent = assertNotNull(mint.record(TxType.EXPENSE, 1_000, account, payee = "Lunch").record)
        assertNotNull(mint.updateTransaction(spent.copy(type = TxType.TRANSFER)).refused, "no second account chosen")
        assertEquals(TxType.EXPENSE, mint.data.transactions.single().type)
        val refund = assertNotNull(mint.record(TxType.REFUND, 500, account, refundOf = spent.id).record)
        assertFalse(mint.kindCanChange(spent.id), "a refund points at it")
        assertFalse(mint.kindCanChange(refund.id), "a refund is not one of the three kinds")
        assertNotNull(mint.updateTransaction(spent.copy(type = TxType.INCOME)).refused)
    }

    @Test fun aRecordCanBeDuplicated() {
        val (mint, account) = setup()
        val original = assertNotNull(mint.record(TxType.EXPENSE, 51_200, account, payee = "Send Money").record)
        val copy = assertNotNull(mint.duplicateTransaction(original.id).record)
        assertEquals(original.atMillis, copy.atMillis)
        assertEquals(original.amountMinor, copy.amountMinor)
        assertEquals(2, mint.data.transactions.size)
    }

    @Test fun aRecordSavedBeforeTheClockFlagKeepsItsOldReading() {
        val (mint, account) = setup()
        val typed = assertNotNull(mint.record(TxType.EXPENSE, 100, account, payee = "Typed").record)
        val noon = typed.copy(atMillis = 43_200_000L, importBatch = "csv:1", clockKnown = null)
        assertFalse(MintRules.hasClockTime(noon))
        assertTrue(MintRules.hasClockTime(noon.copy(atMillis = 43_200_001L)))
        val json = Json { encodeDefaults = true }
        val old = JsonObject(json.encodeToJsonElement(Transaction.serializer(), noon).jsonObject - "clockKnown")
        assertEquals(noon, json.decodeFromJsonElement(Transaction.serializer(), old))
    }
}
