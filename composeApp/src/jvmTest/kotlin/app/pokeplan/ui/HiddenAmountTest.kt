package app.pokeplan.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.BudgetPeriod
import app.pokeplan.mint.Frequency
import app.pokeplan.mint.TransactionSplit
import app.pokeplan.mint.TxType
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** MINT.md, Hide amounts: an edit form over a saved record shows no figure, and an untouched save keeps the stored ones. */
@OptIn(ExperimentalComposeUiApi::class)
class HiddenAmountTest {
    private val clock = object : Clock { override fun nowMillis() = 1_794_000_000_000L }

    private fun model(): AppModel {
        val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() }
        return AppModel(store).also { it.module = Module.MINT }
    }

    private class Screen(val model: AppModel) {
        private val scene = ImageComposeScene(width = 540, height = 4000, density = Density(1.5f, 1f)) {
            PixelTheme { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} }
        }
        private var nanos = 0L
        fun settle() = repeat(20) { scene.render(nanos); nanos += 50_000_000; Thread.sleep(4) }

        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }

        private fun SemanticsNode.words(): List<String> =
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
                listOfNotNull(config.getOrNull(SemanticsProperties.EditableText)?.text, config.getOrNull(SemanticsProperties.StateDescription))

        fun everything() = nodes().flatMap { it.words() }.joinToString("\n")

        fun tap(label: String) {
            val node = nodes().firstOrNull { n -> n.config.contains(SemanticsActions.OnClick) && n.tree().any { c -> c.words().any { it == label } } }
                ?: error("no control $label in:\n" + everything())
            node.config[SemanticsActions.OnClick].action!!.invoke()
            settle()
        }

        /** The text fields, in screen order. */
        fun fields() = nodes().filter { it.config.contains(SemanticsActions.SetText) }
        fun type(field: SemanticsNode, text: String) { field.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(text)); settle() }
        fun close() = scene.close()
    }

    private fun assertNoFigure(shown: String, vararg figures: String) = figures.forEach {
        assertTrue(it !in shown.replace(",", ""), "$it is on screen while hidden:\n$shown")
    }

    private fun openEdit(model: AppModel, payee: String, block: (Screen) -> Unit) {
        model.mintSection = MintSection.ACTIVITY
        val screen = Screen(model)
        try {
            screen.settle(); screen.tap(payee); screen.tap("Edit"); block(screen)
        } finally {
            screen.close()
        }
    }

    @Test
    fun anUntouchedEditShowsNothingAndKeepsEveryStoredFigure() {
        val model = model()
        val mint = model.mint
        val wallet = mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 10_000_000).record!!.id
        val spent = mint.record(TxType.EXPENSE, 1_234_567, wallet, payee = "Shop", splits = listOf(TransactionSplit(null, 1_111_111), TransactionSplit(null, 123_456))).record!!
        mint.setHideValues(true)
        openEdit(model, "Shop") { screen ->
            assertNoFigure(screen.everything(), "12345.67", "11111.11", "1234.56")
            screen.tap("Save")
        }
        val after = model.mintData.transactions.single { it.id == spent.id }
        assertEquals(1_234_567, after.amountMinor)
        assertEquals(spent.splits, after.splits)

        // The control: revealed, the same form does hold the figures, so the check above can fail.
        mint.setHideValues(false)
        openEdit(model, "Shop") { screen ->
            val shown = screen.everything().replace(",", "")
            listOf("12345.67", "11111.11", "1234.56").forEach { assertTrue(it in shown, "$it is missing while revealed") }
        }
    }

    @Test
    fun aHiddenTransferFeeIsNotShownAndIsKept() {
        val model = model()
        val mint = model.mint
        val wallet = mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 10_000_000).record!!.id
        val bank = mint.addAccount("Bank", AccountType.BANK, "PHP", 0).record!!.id
        val moved = mint.record(TxType.TRANSFER, 2_345_678, wallet, toAccountId = bank, payee = "Move", feeMinor = 7_654).record!!
        mint.setHideValues(true)
        openEdit(model, "Move") { screen ->
            assertNoFigure(screen.everything(), "23456.78", "76.54")
            screen.tap("Save")
        }
        val after = model.mintData.transactions.single { it.id == moved.id }
        assertEquals(2_345_678, after.amountMinor)
        assertEquals(7_654, after.feeMinor)
    }

    @Test
    fun typingWhileHiddenReplacesTheAmount() {
        val model = model()
        val mint = model.mint
        val wallet = mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 10_000_000).record!!.id
        val spent = mint.record(TxType.EXPENSE, 1_234_567, wallet, payee = "Shop").record!!
        mint.setHideValues(true)
        openEdit(model, "Shop") { screen ->
            screen.type(screen.fields().first(), "50.25")
            screen.tap("Save")
        }
        assertEquals(5_025, model.mintData.transactions.single { it.id == spent.id }.amountMinor)
    }

    @Test
    fun aBudgetEditShowsNothingAndKeepsThePlannedAmount() {
        val model = model()
        val mint = model.mint
        mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 10_000_000)
        val budget = mint.addBudget(3_456_789, "PHP", BudgetPeriod.MONTHLY).record!!
        mint.setHideValues(true)
        model.mintSection = MintSection.PLANS
        model.mintPlansTab = 0
        val screen = Screen(model)
        try {
            screen.settle(); screen.tap("Everything")
            assertNoFigure(screen.everything(), "34567.89")
            screen.tap("Save")
        } finally {
            screen.close()
        }
        assertEquals(3_456_789, model.mintData.budgets.single { it.id == budget.id }.plannedMinor)
    }

    @Test
    fun typingWhileHiddenReplacesSplitParts() {
        val model = model()
        val mint = model.mint
        val wallet = mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 10_000_000).record!!.id
        val spent = mint.record(TxType.EXPENSE, 1_234_567, wallet, payee = "Shop", splits = listOf(TransactionSplit(null, 1_111_111), TransactionSplit(null, 123_456))).record!!
        mint.setHideValues(true)
        openEdit(model, "Shop") { screen ->
            screen.type(screen.fields()[0], "300")
            screen.type(screen.fields()[1], "100")
            screen.type(screen.fields()[2], "200")
            screen.tap("Save")
        }
        val after = model.mintData.transactions.single { it.id == spent.id }
        assertEquals(30_000, after.amountMinor)
        assertEquals(listOf(10_000L, 20_000L), after.splits.map { it.amountMinor })
    }

    @Test
    fun typingWhileHiddenReplacesTheFee() {
        val model = model()
        val mint = model.mint
        val wallet = mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 10_000_000).record!!.id
        val bank = mint.addAccount("Bank", AccountType.BANK, "PHP", 0).record!!.id
        val moved = mint.record(TxType.TRANSFER, 2_345_678, wallet, toAccountId = bank, payee = "Move", feeMinor = 7_654).record!!
        mint.setHideValues(true)
        openEdit(model, "Move") { screen ->
            screen.type(screen.fields()[1], "3.50")
            screen.tap("Save")
        }
        val after = model.mintData.transactions.single { it.id == moved.id }
        assertEquals(2_345_678, after.amountMinor)
        assertEquals(350, after.feeMinor)
    }

    @Test
    fun typingWhileHiddenReplacesTheBudget() {
        val model = model()
        val mint = model.mint
        mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 10_000_000)
        val budget = mint.addBudget(3_456_789, "PHP", BudgetPeriod.MONTHLY).record!!
        mint.setHideValues(true)
        onPlans(model, 0) { screen ->
            screen.tap("Everything")
            screen.type(screen.fields().first(), "75")
            screen.tap("Save")
        }
        assertEquals(7_500, model.mintData.budgets.single { it.id == budget.id }.plannedMinor)
    }

    @Test
    fun aSavingsTargetEditShowsNothingAndKeepsTheTarget() {
        val model = model()
        val mint = model.mint
        val wallet = mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 10_000_000).record!!.id
        val target = mint.addSavingsTarget("Trip", 4_567_891, "PHP", listOf(wallet)).record!!
        mint.setHideValues(true)
        onPlans(model, 0) { screen ->
            screen.tap("Trip")
            assertNoFigure(screen.everything(), "45678.91")
            screen.tap("Save target")
        }
        assertEquals(4_567_891, model.mintData.savingsTargets.single { it.id == target.id }.targetMinor)
    }

    @Test
    fun theHistoryShowsDotsForAChangedAmount() {
        val model = model()
        val mint = model.mint
        val wallet = mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 10_000_000).record!!.id
        val spent = mint.record(TxType.EXPENSE, 1_234_567, wallet, payee = "Shop").record!!
        mint.updateTransaction(spent.copy(amountMinor = 7_654_321))
        mint.setHideValues(true)
        model.mintSection = MintSection.ACTIVITY
        val screen = Screen(model)
        try {
            screen.settle(); screen.tap("Shop"); screen.tap("History (1)")
            assertTrue("amount ••••" in screen.everything(), screen.everything())
            assertNoFigure(screen.everything(), "12345.67", "76543.21")
        } finally {
            screen.close()
        }
    }

    @Test
    fun anUntouchedRefundShowsNothingAndRefundsTheRest() {
        val model = model()
        val mint = model.mint
        val wallet = mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 10_000_000).record!!.id
        val spent = mint.record(TxType.EXPENSE, 1_234_567, wallet, payee = "Shop").record!!
        mint.setHideValues(true)
        model.mintSection = MintSection.ACTIVITY
        val screen = Screen(model)
        try {
            screen.settle(); screen.tap("Shop"); screen.tap("Refund this")
            assertNoFigure(screen.everything(), "12345.67")
            screen.tap("Save refund")
        } finally {
            screen.close()
        }
        assertEquals(1_234_567, model.mintData.transactions.single { it.refundOf == spent.id }.amountMinor)
    }

    @Test
    fun anUntouchedAccountEditShowsNothingAndKeepsTheBalanceAndLimit() {
        val model = model()
        val mint = model.mint
        val card = mint.addAccount("Visa", AccountType.CREDIT_CARD, "PHP", 1_234_567).record!!
        mint.updateAccount(card.copy(limitMinor = 7_654_321))
        mint.setHideValues(true)
        model.mintSection = MintSection.ACCOUNTS
        val screen = Screen(model)
        try {
            screen.settle(); screen.tap("Visa"); screen.tap("Edit")
            assertNoFigure(screen.everything(), "12345.67", "76543.21")
            screen.tap("Save")
        } finally {
            screen.close()
        }
        val after = model.mintData.accounts.single { it.id == card.id }
        assertEquals(1_234_567, after.openingMinor)
        assertEquals(7_654_321, after.limitMinor)
    }

    @Test
    fun repeatingARecordWhileHiddenShowsNothingAndSavesTheSameAmount() {
        val model = model()
        val mint = model.mint
        val wallet = mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 10_000_000).record!!.id
        mint.record(TxType.EXPENSE, 1_234_567, wallet, payee = "Shop")
        mint.setHideValues(true)
        model.mintSection = null
        val screen = Screen(model)
        try {
            screen.settle(); screen.tap("Again: Shop " + mint.show(1_234_567, "PHP"))
            assertNoFigure(screen.everything(), "12345.67")
            screen.tap("Save")
        } finally {
            screen.close()
        }
        assertEquals(listOf(1_234_567L, 1_234_567L), model.mintData.transactions.map { it.amountMinor })
    }

    @Test
    fun aBillPaidUntouchedWhileHiddenKeepsItsAmount() {
        val model = model()
        val mint = model.mint
        mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 10_000_000)
        val bill = mint.addBill("Internet", "PHP", Frequency.MONTHLY, model.store.today, expectedMinor = 1_234_567).record!!
        mint.setHideValues(true)
        onPlans(model, 1) { screen ->
            screen.tap("Internet")
            assertNoFigure(screen.everything(), "12345.67")
            screen.tap("Paid")
        }
        assertEquals(1_234_567, model.mintData.billPayments.single { it.billId == bill.id }.paidMinor)
    }

    private fun onPlans(model: AppModel, tab: Int, block: (Screen) -> Unit) {
        model.mintSection = MintSection.PLANS
        model.mintPlansTab = tab
        val screen = Screen(model)
        try {
            screen.settle(); block(screen)
        } finally {
            screen.close()
        }
    }
}
