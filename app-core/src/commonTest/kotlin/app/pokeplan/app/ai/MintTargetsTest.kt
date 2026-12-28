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
import kotlin.test.assertFalse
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
    fun aScannedReceiptStaysWithItsExpenseAndLeavesWithUndo() {
        val s = setup()
        val picture = app.pokeplan.mint.MintRules.PNG_BASE64_PREFIX + "AAAA"
        val values = mapOf("amount" to "89.50", "account" to s.account, "payee" to "Corner Store")
        val added = receiptTarget({ s.mint }, picture).add(values)
        assertEquals(picture, s.mint.data.transactions.single().receiptImage)
        assertTrue(assertNotNull(added.undo).invoke())
        assertTrue(s.mint.data.transactions.isEmpty())
        receiptTarget({ s.mint }, "not a picture").add(values)
        assertEquals("", s.mint.data.transactions.single().receiptImage)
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

    private class Money(val game: GameStore, val mint: MintStore, val bank: String, val later: String, val card: String) {
        val targets = mintTargets { mint }
        fun target(id: String) = targets.first { it.id == id }
        fun preview(vararg items: String) = AiAnswers.preview(game, targets, """{"pokelife":1,"items":[${items.joinToString(",")}]}""")
    }

    private fun money(): Money {
        val clock = FakeClock(LocalDateTime(2026, 12, 24, 18, 0).toInstant(utc).toEpochMilliseconds())
        val game = GameStore(MemoryStorage(), clock, utc, Random(7))
        game.start("Red", 25)
        val mint = MintStore(MemoryStorage(), clock, game, utc, rng = Random(3))
        fun account(name: String, type: AccountType, minor: Long) = assertNotNull(mint.addAccount(name, type, "PHP", minor).record)
        val bank = account("Bank", AccountType.BANK, 5_000_000)
        val later = account("Pay later", AccountType.PAY_LATER, 0)
        assertNotNull(mint.updateAccount(later.copy(statementDay = 5, dueDay = 15)).record)
        return Money(game, mint, bank.id, later.id, account("Card", AccountType.CREDIT_CARD, 0).id)
    }

    private fun item(to: String, fields: String) = """{"op":"add","to":"$to","fields":{$fields}}"""

    private fun Money.balance(id: String) = app.pokeplan.mint.MintRules.balance(mint.data, mint.data.accounts.first { it.id == id }).postedMinor

    @Test
    fun aPurchaseInInstallmentsBecomesAPlanAndIsUndone() {
        val m = money()
        val t = m.target("mint.expense")
        val values = mapOf(
            "amount" to "1000", "account" to m.later, "payee" to "Headphones", "note" to "Gift", "date" to "2026-12-07", "time" to "21:15",
            "installments" to "3", "installmentFee" to "0.24",
        )
        val added = t.add(values)
        val plan = m.mint.data.plans.single()
        assertEquals(listOf("2027-01-15", "2027-02-15", "2027-03-15"), plan.installments.map { it.dueDay.toString() })
        assertEquals(listOf(33_334L, 33_333L, 33_333L), plan.installments.map { it.principalMinor })
        assertEquals(listOf(24L, 24L, 24L), plan.installments.map { it.feeMinor })
        val tx = m.mint.data.transactions.single()
        assertEquals("Gift", tx.note)
        assertEquals(m.mint.momentOf(tx.day, kotlinx.datetime.LocalTime(21, 15)), tx.atMillis)
        assertEquals(100_000L, m.balance(m.later))
        assertFailsWith<AiRefused> { t.check(values) }
        assertTrue(assertNotNull(added.undo).invoke())
        assertTrue(m.mint.data.plans.isEmpty() && m.mint.data.transactions.isEmpty())
    }

    @Test
    fun installmentsAreRefusedWhereTheyDoNotFit() {
        val m = money()
        val t = m.target("mint.expense")
        val values = mapOf("amount" to "900", "account" to m.later, "payee" to "Lamp", "installments" to "3")
        t.check(values)
        t.check(values + ("installmentFee" to "0"))
        for (bad in listOf(
            "account" to m.bank, "installments" to "0", "installments" to "37", "installments" to "three", "date" to "2026-12-25",
            "firstDue" to "2026-12-01", "installmentFee" to "-1",
        )) assertFailsWith<AiRefused>("$bad") { t.check(values + bad) }
        assertFailsWith<AiRefused> { t.check(values - "installments" + ("installmentFee" to "1")) }
        assertEquals("2027-01-01", assertNotNull(t.add(values + ("firstDue" to "2027-01-01"))).let { m.mint.data.plans.single().installments.first().dueDay.toString() })
    }

    @Test
    fun aTransferMovesMoneyBetweenOwnAccountsAndIsUndone() {
        val m = money()
        val wallet = assertNotNull(m.mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 0).record).id
        val t = m.target("mint.transfer")
        val values = mapOf("amount" to "500", "from" to m.bank, "to" to wallet, "fee" to "15", "date" to "2026-12-15")
        val added = t.add(values)
        assertEquals("Bank to Wallet", added.title)
        assertEquals(50_000L, m.balance(wallet))
        assertEquals(5_000_000L - 51_500L, m.balance(m.bank))
        assertFailsWith<AiRefused> { t.check(values) }
        assertFailsWith<AiRefused> { t.check(values + ("to" to m.bank)) }
        assertTrue(assertNotNull(added.undo).invoke())
        assertEquals(5_000_000L, m.balance(m.bank))
        assertTrue(m.mint.data.transactions.isEmpty())
    }

    @Test
    fun aRepaymentPaysThePlansBoughtInTheSameFile() {
        val m = money()
        val all = m.preview(
            item("mint.transfer", """"amount":"200.24","from":"Bank","to":"Pay later","date":"2026-12-14""""),
            item("mint.expense", """"amount":"600","account":"Pay later","payee":"Grinder","date":"2026-11-26","installments":3,"installmentFee":0.24"""),
        )
        assertEquals(listOf(null, null), all.map { it.problem })
        val done = AiAnswers.apply(m.game, m.targets, all)
        assertEquals(listOf("Grinder", "Bank to Pay later"), done.map { it.title })
        assertTrue(done.all { it.outcome == AiOutcome.ADDED })
        val rows = m.mint.planViews().single().installments
        assertEquals("2026-12-15", rows.first().dueDay.toString())
        assertEquals(listOf(0L, 20_024L, 20_024L), rows.map { it.remainingMinor })
        assertFalse(assertNotNull(done.first().undo).invoke())
        assertTrue(assertNotNull(done.last().undo).invoke())
        assertEquals(listOf("Grinder"), m.mint.data.transactions.map { it.payee })
        assertTrue(assertNotNull(done.first().undo).invoke())
    }

    @Test
    fun aCardRepaymentIsATransferAndNeverComesFromCredit() {
        val m = money()
        val t = m.target("mint.transfer")
        t.add(mapOf("amount" to "300", "from" to m.bank, "to" to m.card))
        assertEquals(app.pokeplan.mint.TxType.TRANSFER, m.mint.data.transactions.single().type)
        assertFailsWith<AiRefused> { t.check(mapOf("amount" to "300", "from" to m.later, "to" to m.card)) }
        assertFailsWith<AiRefused> { t.check(mapOf("amount" to "300", "from" to m.bank, "to" to m.card, "date" to "2026-12-25")) }
    }

    @Test
    fun likelyDoublesAreFlaggedButCanStillBeAdded() {
        val m = money()
        m.target("mint.expense").add(mapOf("amount" to "239", "account" to m.bank, "payee" to "Shopee", "date" to "2026-12-07"))
        fun spent(amount: String, payee: String, day: String) = item("mint.expense", """"amount":"$amount","account":"Bank","payee":"$payee","date":"$day"""")
        val all = m.preview(
            spent("239", "Backpack", "2026-12-07"), spent("239", "Backpack", "2026-12-08"), spent("80", "Coffee", "2026-12-09"), spent("80", "Cafe", "2026-12-09"),
            item("mint.transfer", """"amount":"80","from":"Bank","to":"Card","date":"2026-12-09""""),
            item("mint.income", """"amount":"239","account":"Bank","payee":"Refund","date":"2026-12-07""""),
            spent("239", "Shopee", "2026-12-07"),
        )
        assertEquals(listOf(true, false, false, true, true, false, false), all.map { it.warning != null })
        assertTrue("Shopee" in all[0].warning.orEmpty())
        assertEquals("Backpack", all[0].title)
        assertNotNull(all.last().problem)
        assertEquals(AiOutcome.ADDED, AiAnswers.apply(m.game, m.targets, listOf(all[0])).single().outcome)
    }

    @Test
    fun thePromptTeachesInstallmentsAndTransfers() {
        val prompt = AiAnswers.prompt(money().targets)
        assertTrue("- mint.transfer: amount* (number only), from*" in prompt, prompt)
        assertTrue("installments (number of months" in prompt, prompt)
        assertTrue("- mint.statement: account*" in prompt, prompt)
    }

    @Test
    fun aLendersStatementIsSavedOnceAndUndone() {
        val m = money()
        val bill = item("mint.statement", """"account":"Pay later","amount":9291.19,"date":"2026-12-05"""")
        val done = AiAnswers.apply(m.game, m.targets, m.preview(bill)).single()
        assertEquals(AiOutcome.ADDED, done.outcome, done.detail)
        val saved = m.mint.data.creditStatements.single()
        assertEquals(listOf(929_119L, 0L), listOf(saved.statementBalanceMinor, saved.minimumPaymentMinor))
        assertEquals(listOf("2026-12-05", "2026-12-15"), listOf(saved.statementDay.toString(), saved.dueDay.toString()))
        assertTrue(m.mint.data.transactions.isEmpty(), "a statement is never spending")
        assertNotNull(m.preview(bill).single().problem)
        assertTrue(assertNotNull(done.undo).invoke())
        assertTrue(m.mint.data.creditStatements.isEmpty())
    }

    @Test
    fun aStatementIsRefusedWhereItDoesNotFit() {
        val m = money()
        val t = m.target("mint.statement")
        val good = mapOf("account" to m.later, "amount" to "500", "date" to "2026-12-05")
        t.check(good)
        val bad = listOf(
            good + ("account" to m.bank), good + ("account" to m.card), good + ("date" to "2026-12-25"),
            good + ("due" to "2026-12-05"), good + ("minimum" to "501"), good - "date",
        )
        for (values in bad) assertFailsWith<AiRefused>(values.toString()) { t.check(values) }
        t.check(good + mapOf("account" to m.card, "due" to "2026-12-20", "minimum" to "50"))
    }

    @Test
    fun aStatementWithAPaymentOnItIsNotUndone() {
        val m = money()
        m.target("mint.expense").add(mapOf("amount" to "500", "account" to m.later, "date" to "2026-12-02"))
        val added = m.target("mint.statement").add(mapOf("account" to m.later, "amount" to "500", "date" to "2026-12-05"))
        val statement = m.mint.data.creditStatements.single()
        assertNotNull(m.mint.payStatement(m.later, 50_000, m.bank, statementId = statement.id).record)
        assertFalse(assertNotNull(added.undo).invoke())
        assertEquals(statement, m.mint.data.creditStatements.single())
    }
}
