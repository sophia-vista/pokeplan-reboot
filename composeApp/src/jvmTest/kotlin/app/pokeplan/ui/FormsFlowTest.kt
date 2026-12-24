package app.pokeplan.ui

import app.pokeplan.app.world.worldSettle
import app.pokeplan.app.world.worldStart
import app.pokeplan.app.world.worldAssign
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
import app.pokeplan.ui.heal.HealSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class FormsFlowTest {
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
    private fun model(module: Module) = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Trainer", 25); it.markRewardsSeen() }).also { it.module = module }

    @Test
    fun backClosesOnlyTheChoreFormAndKeepsWhatWasTyped() {
        val m = model(Module.BASE)
        page(m) { p ->
            println(p.words())
            p.click("Chore")
            p.type("Mop the floor")
            p.click("Back")
            assertEquals(app.pokeplan.ui.base.BaseSection.CHORES, m.baseSection)
            assertFalse(p.typed("Mop the floor"))
            p.click("Back")
            assertEquals(null, m.baseSection)
            p.click("Chore")
            assertTrue(p.typed("Mop the floor"), "the draft is kept and the key opens the form on a second visit")
        }
    }

    @Test
    fun backFromAHealFormStaysOnItsSection() {
        val m = model(Module.HEAL).also { it.healSection = HealSection.ACTIVITY }
        page(m) { p ->
            p.click("Add activity")
            p.click("Back")
            assertEquals(HealSection.ACTIVITY, m.healSection)
            assertTrue(p.has("Add activity"))
        }
    }

    @Test
    fun theMemoryKeyOpensItsFormEveryTime() {
        val m = model(Module.LINK)
        page(m) { p ->
            app.pokeplan.ui.link.addMemoryNow(m); p.settle()
            assertTrue(p.has("Cancel"), "first visit")
            p.click("Back"); p.click("Back")
            app.pokeplan.ui.link.addMemoryNow(m); p.settle()
            assertTrue(p.has("Cancel"), "second visit")
        }
    }

    @Test
    fun anIncomeStartsOnAnIncomeCategoryAndSaves() {
        val m = model(Module.MINT)
        val wallet = m.mint.addAccount("Wallet", app.pokeplan.mint.AccountType.EWALLET, "PHP", 10_000_000).record!!.id
        val food = m.mintData.categories.first { it.kind == app.pokeplan.mint.CategoryKind.EXPENSE }.id
        m.mint.record(app.pokeplan.mint.TxType.EXPENSE, 100_00, wallet, categoryId = food)
        page(m) { p ->
            p.click("Income")
            p.type("500")
            p.click("Save")
            assertEquals(1, m.mintData.transactions.count { it.type == app.pokeplan.mint.TxType.INCOME })
        }
    }

    @Test
    fun aHomeRowOpensItsOwnRecord() {
        val m = model(Module.PLAN)
        app.pokeplan.ui.integrations.openAgendaEntry(m, app.pokeplan.integrations.AgendaEntry("PLAN", "Call the bank", null, null, "task", "t1"))
        assertEquals("t1", m.openTaskId)
        app.pokeplan.ui.integrations.openAgendaEntry(m, app.pokeplan.integrations.AgendaEntry("CARE", "Stretch", null, null, "routine", "r1"))
        assertEquals(Module.CARE, m.module)
    }

    @Test
    fun anImportShowsEveryRowInPages() {
        val m = model(Module.MINT).also { it.mintSection = app.pokeplan.ui.mint.MintSection.IMPORT }
        m.mint.addAccount("Wallet", app.pokeplan.mint.AccountType.EWALLET, "PHP", 0)
        m.mintImportDraft.text = "Date,Amount,Description\n" + (1..70).joinToString("\n") { "2025-09-${(it % 28 + 1).toString().padStart(2, '0')},-$it.00,Shop $it" }
        m.mintImportDraft.fileName = "s.csv"
        page(m) { p -> assertTrue(p.has("Page 1 of 3"), p.words().toString()) }
    }

    @Test
    fun okPutsTheWorldReportAway() {
        var now = 1_760_000_000_000L
        val moving = object : Clock { override fun nowMillis() = now }
        val m = AppModel(GameStore(MemoryStorage(), moving).also { it.start("Trainer", 25); it.markRewardsSeen() }).also { it.module = Module.WORLD }
        m.store.worldAssign(1, listOf(m.store.data.player.pokemon.first().id))
        m.store.worldStart(1, "tiny-woods")
        now += 3L * 60 * 60 * 1000
        m.store.worldSettle()
        page(m) { p ->
            assertTrue(p.has("Waiting for you"))
            p.click("OK")
            assertFalse(p.has("OK"), p.words().toString())
        }
    }

    private fun page(model: AppModel, block: (Page) -> Unit) {
        val scene = ImageComposeScene(width = 540, height = 2400, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } }
        }
        try { block(Page(scene).also { it.settle() }) } finally { scene.close() }
    }

    private class Page(val scene: ImageComposeScene) {
        private var nanos = 0L
        fun settle() = repeat(40) { scene.render(nanos); nanos += 50_000_000; Thread.sleep(8) }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun words() = nodes().flatMap { it.words() }
        fun has(label: String) = label in words()
        fun typed(text: String) = nodes().any { it.config.getOrNull(SemanticsProperties.EditableText)?.text == text }
        fun type(new: String) {
            nodes().first { SemanticsActions.SetText in it.config }.config[SemanticsActions.SetText].action!!.invoke(androidx.compose.ui.text.AnnotatedString(new))
            settle()
        }
        fun click(label: String) {
            val found = nodes().first { n -> SemanticsActions.OnClick in n.config && n.words().any { it == label } }
            found.config[SemanticsActions.OnClick].action!!.invoke(); settle()
        }
    }
}
