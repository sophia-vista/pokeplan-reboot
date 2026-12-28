package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.markRewardsSeen
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.TrendSpan
import app.pokeplan.mint.TxType
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class MintReportsTest {
    private class Page(val scene: ImageComposeScene) {
        private var nanos = 0L
        fun settle() = repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(4) }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun everything() = nodes().flatMap { it.words() }.joinToString("\n")
        fun tap(word: String) {
            nodes().first { n -> SemanticsActions.OnClick in n.config && n.words().any { it.startsWith(word) } }.config[SemanticsActions.OnClick].action!!.invoke()
            settle()
        }
    }

    private fun millis(day: LocalDate) = day.atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds() + 43_200_000L

    private fun model(months: Boolean = true): AppModel {
        val clock = object : Clock {
            var now = millis(LocalDate(2026, 9, 1))
            override fun nowMillis() = now
        }
        val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() }
        val model = AppModel(store)
        if (!months) clock.now = millis(LocalDate(2026, 12, 20))
        val wallet = model.mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 5_000_000).record!!.id
        if (months) for ((month, spent) in listOf(9 to 412_300L, 10 to 623_400L, 11 to 481_200L)) {
            model.mint.record(TxType.INCOME, 3_800_000, wallet, categoryId = "cat-salary", atMillis = millis(LocalDate(2026, month, 2)))
            model.mint.record(TxType.EXPENSE, spent, wallet, categoryId = "cat-dining", atMillis = millis(LocalDate(2026, month, 12)))
        }
        clock.now = millis(LocalDate(2026, 12, 28))
        model.mint.record(TxType.EXPENSE, 391_700, wallet, categoryId = "cat-dining", atMillis = millis(LocalDate(2026, 12, 27)))
        model.module = Module.MINT
        model.mintSection = MintSection.PLANS
        model.mintPlansTab = 2
        return model
    }

    private fun page(model: AppModel, block: (Page) -> Unit) {
        val scene = ImageComposeScene(width = 540, height = 3000, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } }
        }
        try { block(Page(scene).also { it.settle() }) } finally { scene.close() }
    }

    private fun assertShows(page: Page, vararg words: String) = words.forEach { assertTrue(it in page.everything(), "$it is not in:\n${page.everything()}") }

    @Test
    fun reportsOpensOnTheNetPositionWithWhatChangedInWords() = page(model()) { p ->
        assertShows(p, "Reports", "6 months", "Net position", "\u20B1144,914", "Today, up \u20B161,037 since the end of September")
        assertShows(p, "September, \u20B183,877", "Money in and spent", "Spending by category", "This month", "Insights")
    }

    @Test
    fun theSecondChartFoldsAndSaysWhatIsUsual() = page(model()) { p ->
        assertShows(p, "+\u20B132,944 a month")
        assertFalse("Not over yet" in p.everything())
        p.tap("Money in and spent")
        assertShows(p, "-\u20B13,917", "December so far: \u20B10 in, \u20B13,917 spent", "In a usual month, +\u20B132,944", "Not over yet")
    }

    @Test
    fun aCategoryOpensItsOwnPageAndItsRecords() {
        val model = model()
        page(model) { p ->
            p.tap("Eating out")
            assertShows(p, "\u20B13,917", "December so far", "it was \u20B14,812", "Dotted line: your usual month, \u20B15,056", "Highest: October, \u20B16,234")
            p.tap("Show records")
        }
        assertEquals(MintSection.ACTIVITY, model.mintSection)
    }

    @Test
    fun hiddenAmountsLeaveNoFigureAndNoShape() {
        val model = model()
        model.mint.setHideValues(true)
        page(model) { p ->
            p.tap("Money in and spent")
            assertShows(p, "Amounts are hidden")
            for (figure in listOf("144", "61,037", "83,877", "3,917", "32,944", "150K", "usually", " up ")) assertFalse(figure in p.everything(), "$figure shows:\n${p.everything()}")
        }
    }

    @Test
    fun aNewPlayerSeesWeeksAndCanChooseMonths() {
        val model = model(months = false)
        page(model) { p ->
            assertShows(p, "Today, down \u20B13,917")
            p.tap("12 months")
            assertShows(p, "The line starts with your second month.")
        }
        assertEquals(TrendSpan.YEAR, model.mintChartSpan)
    }

    @Test
    fun backFromReportsReturnsToWhereItWasOpened() {
        val model = model()
        model.openReports(MintSection.ACTIVITY)
        model.leaveReports()
        assertEquals(MintSection.ACTIVITY, model.mintSection)
        model.openReports()
        model.leaveReports()
        assertEquals(MintSection.PLANS, model.mintSection)
        assertEquals(0, model.mintPlansTab)
    }

    @Test
    fun theMonthOnActivityOpensReports() {
        val model = model()
        model.mintPlansTab = 0
        model.mintSection = MintSection.ACTIVITY
        page(model) { p -> p.tap("December") }
        assertEquals(MintSection.PLANS, model.mintSection)
        assertEquals(2, model.mintPlansTab)
    }
}
