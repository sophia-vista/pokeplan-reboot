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
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.mint.AccountType
import app.pokeplan.mint.TxType
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertTrue
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class MintPagesTest {
    @get:Rule val uiThread = UiThread()
    private class Page(val scene: ImageComposeScene) {
        private var nanos = 0L
        fun settle() = repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(4) }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun shows(word: String) = nodes().any { n -> n.words().any { word in it } }
        fun tap(word: String) {
            nodes().first { n -> SemanticsActions.OnClick in n.config && n.words().any { it.startsWith(word) } }.config[SemanticsActions.OnClick].action!!.invoke()
            settle()
        }
    }

    private fun page(section: MintSection, block: (Page) -> Unit) {
        val clock = object : Clock { override fun nowMillis() = 1_794_000_000_000L }
        val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() }
        val model = AppModel(store)
        val wallet = model.mint.addAccount("Wallet", AccountType.EWALLET, "PHP", 1_000_000).record!!.id
        model.mint.record(TxType.EXPENSE, 10_000, wallet, payee = "Shop")
        model.module = Module.MINT
        model.mintSection = section
        val scene = ImageComposeScene(width = 540, height = 1500, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } }
        }
        try { block(Page(scene).also { it.settle() }) } finally { scene.close() }
    }

    @Test
    fun addOnActivityOpensTheFormUnderItsKindAndItsRowsOpenTheirFields() = page(MintSection.ACTIVITY) { p ->
        p.tap("Add")
        assertTrue(p.shows("Category"))
        assertTrue(!p.shows("Payee or source"))
        p.tap("Paid to")
        assertTrue(p.shows("Payee or source"))
    }

    @Test
    fun aSecondCategoryKeySplitsTheRecordAndTappingItAgainJoinsIt() = page(MintSection.ACTIVITY) { p ->
        p.tap("Add")
        p.tap("Groceries")
        assertTrue(!p.shows("Amount for"))
        p.tap("Transport")
        assertTrue(p.shows("Amount for Groceries"))
        assertTrue(p.shows("Amount for Transport"))
        p.tap("Transport")
        assertTrue(!p.shows("Amount for"))
    }

    @Test
    fun eachPageHasItsOwnPlaceAndTheAddFormHasNone() {
        for ((section, resident) in listOf(MintSection.ACTIVITY to "Kecleon", MintSection.ACCOUNTS to "Shellder", MintSection.PLANS to "Xatu")) page(section) { p ->
            assertTrue(p.shows(resident), "$section has $resident")
        }
        page(MintSection.ACTIVITY) { p ->
            p.tap("Add")
            assertTrue(!p.shows("Kecleon"))
        }
    }

    @Test
    fun addOnPlansAsksWhatToAddAndOpensThatForm() {
        for ((key, form) in listOf("Budget" to "Planned amount", "Savings" to "Target amount", "Bill or income" to "First due")) page(MintSection.PLANS) { p ->
            assertTrue(!p.shows(form))
            p.tap("Add")
            p.tap(key)
            assertTrue(p.shows(form), "$key opens its form")
        }
    }
}
