package app.pokeplan.app.ai

import app.pokeplan.app.GameStore
import app.pokeplan.app.mint.MintStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.mint.AccountType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MintTargetsTest {

    private val utc = TimeZone.UTC
    private val saturday = LocalDateTime(2026, 11, 7, 18, 0).toInstant(utc).toEpochMilliseconds()

    private class Setup(val mint: MintStore, val account: String) {
        private val targets = mintTargets { mint }
        fun target(id: String) = targets.first { it.id == id }
    }

    private fun setup(): Setup {
        val clock = FakeClock(saturday)
        val game = GameStore(MemoryStorage(), clock, utc, Random(7))
        game.start("Sophia", 25)
        val mint = MintStore(MemoryStorage(), clock, game, utc, rng = Random(3))
        return Setup(mint, assertNotNull(mint.addAccount("Wallet", AccountType.CASH, "PHP", 100_000).record).id)
    }

    @Test fun aSplitAndATimeAreKept() {
        val s = setup()
        val t = s.target("mint.expense")
        val names = s.mint.data.categories.filter { it.kind == app.pokeplan.mint.CategoryKind.EXPENSE }.take(2).map { it.name }
        val values = mapOf("amount" to "1,250", "account" to s.account, "split" to "${names[0]} 1,000, ${names[1]} 250", "time" to "21:15")
        t.add(values)
        val tx = s.mint.data.transactions.single()
        assertEquals(listOf(100_000L, 25_000L), tx.splits.map { it.amountMinor })
        assertEquals(s.mint.momentOf(s.mint.today, kotlinx.datetime.LocalTime(21, 15)), tx.atMillis)
        assertFailsWith<AiRefused> { t.check(values + ("split" to "${names[0]} 1,000, ${names[1]} 100")) }
        assertFailsWith<AiRefused> { t.check(values + ("split" to "${names[0]} 1,250")) }
    }

    @Test
    fun anExpenseIsAddedUndoneAndABadAmountRefused() {
        val s = setup()
        val t = s.target("mint.expense")
        val values = mapOf("amount" to "1,234.50", "account" to s.account, "category" to "cat-food", "payee" to "Market")
        val added = t.add(values)
        assertEquals(123_450L, s.mint.data.transactions.single().amountMinor)
        assertFailsWith<AiRefused> { t.check(values) }
        assertTrue(assertNotNull(added.undo).invoke())
        assertTrue(s.mint.data.transactions.isEmpty())
        for (bad in listOf("-5", "1.234", "12a", "0")) assertFailsWith<AiRefused> { t.add(values + ("amount" to bad)) }
        assertTrue(s.mint.data.transactions.isEmpty())
    }

    @Test
    fun incomeIsAddedUndoneAndAMissingAccountRefused() {
        val s = setup()
        val t = s.target("mint.income")
        val added = t.add(mapOf("amount" to "500", "account" to s.account, "date" to "2026-11-02"))
        assertEquals(50_000L, s.mint.data.transactions.single().amountMinor)
        assertEquals("2026-11-02", s.mint.data.transactions.single().day.toString())
        assertTrue(assertNotNull(added.undo).invoke())
        assertTrue(s.mint.data.transactions.isEmpty())
        assertFailsWith<AiRefused> { t.add(mapOf("amount" to "500")) }
        assertTrue(s.mint.data.transactions.isEmpty())
    }

    @Test
    fun aBillIsAddedUndoneAndABadDateRefused() {
        val s = setup()
        val t = s.target("mint.bill")
        val added = t.add(mapOf("payee" to "Internet", "amount" to "1499", "date" to "2026-11-20", "repeats" to "MONTHLY"))
        assertEquals(149_900L, s.mint.data.bills.single().expectedMinor)
        assertTrue(assertNotNull(added.undo).invoke())
        assertTrue(s.mint.data.bills.isEmpty())
        assertFailsWith<AiRefused> { t.add(mapOf("payee" to "Internet", "date" to "soon")) }
        assertTrue(s.mint.data.bills.isEmpty())
    }
}
