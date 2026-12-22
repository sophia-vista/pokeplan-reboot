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
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The side menu (REP-161): its order, the marked place and closing on a choice. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class MenuTest {
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
    private fun model() = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() })

    private class Menus(val scene: ImageComposeScene) {
        private var nanos = 0L
        fun settle() = repeat(40) { scene.render(nanos); nanos += 50_000_000; Thread.sleep(8) }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        private fun buttons(label: String) = nodes().filter { SemanticsActions.OnClick in it.config && label in it.words() }

        /** The menu's rows, top to bottom, as a screen reader hears them: they are the only ones in the dialog's own tree. */
        fun rows(): List<SemanticsNode> = scene.semanticsOwners.drop(1).flatMap { it.rootSemanticsNode.tree() }.filter { SemanticsActions.OnClick in it.config && it.words().isNotEmpty() && "Close menu" !in it.words() }.sortedBy { it.positionInRoot.y }
        fun names() = rows().map { it.words().first().substringBefore(",") }
        /** The marked rows by name; each must also say so in words. */
        fun selected() = rows().filter { it.config.getOrNull(SemanticsProperties.Selected) == true }.map { row -> row.words().first().also { assertTrue(it.endsWith(", current section"), it) }.substringBefore(",") }
        fun open() { buttons("Menu").single().config[SemanticsActions.OnClick].action!!.invoke(); settle() }
        fun choose(name: String) { rows().first { it.words().first().substringBefore(",") == name }.config[SemanticsActions.OnClick].action!!.invoke(); settle() }
    }

    private fun menus(model: AppModel, block: (Menus) -> Unit) {
        val scene = ImageComposeScene(width = 540, height = 1080, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } }
        }
        try { block(Menus(scene).also { it.settle() }) } finally { scene.close() }
    }

    @Test
    fun todayComesFirstThenTheDomainsThenSettings() {
        val expected = mapOf(
            Module.PLAN to listOf("Today", "Tasks", "Events", "Notes", "Settings"),
            Module.CARE to listOf("Today", "Routines", "Calm", "Dream"),
            Module.MINT to listOf("Today", "Accounts", "Activity", "Plans", "Settings"),
            Module.BASE to listOf("Today", "Chores", "Stock", "Things", "Recipes", "Settings"),
            Module.LINK to listOf("Today", "People", "Memories", "Reminders", "Settings"),
        )
        expected.forEach { (module, names) ->
            val m = model().also { it.module = module }
            menus(m) { s ->
                assertTrue(s.rows().isEmpty(), "$module: the menu is closed until its key is tapped")
                s.open()
                assertEquals(names, s.names(), "$module's menu")
                assertEquals(listOf("Today"), s.selected())
            }
        }
    }

    @Test
    fun aSectionPageHasTheKeyMarksItsPlaceAndAChoiceOpensItAndCloses() {
        val m = model().also { it.module = Module.MINT; it.mintSection = MintSection.IMPORT }
        menus(m) { s ->
            s.open()
            assertEquals(listOf("Activity"), s.selected(), "a view is marked as its domain")
            s.choose("Plans")
            assertEquals(MintSection.PLANS, m.mintSection)
            assertTrue(s.rows().isEmpty(), "choosing closes the menu")
            s.open()
            s.choose("Today")
            assertNull(m.mintSection)
            assertEquals(Module.MINT, m.module)
        }
    }

    @Test
    fun focusIsMarkedAsTasks() {
        val m = model().also { it.module = Module.PLAN; it.planSection = PlanSection.FOCUS }
        menus(m) { s ->
            s.open()
            assertEquals(listOf("Tasks"), s.selected())
        }
    }
}
