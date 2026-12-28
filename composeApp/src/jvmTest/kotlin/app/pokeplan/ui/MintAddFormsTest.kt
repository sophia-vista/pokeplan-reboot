package app.pokeplan.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.ModulesScreen
import app.pokeplan.ui.theme.PixelTheme
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class MintAddFormsTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }

    private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
    private fun SemanticsNode.words(): String = tree().flatMap { n ->
        n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    }.joinToString(" ")

    @Test
    fun aBillIsAddedFromThePlansPageAndTheAddKeyComesBack() {
        val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() }
        val model = AppModel(store)
        runBlocking { model.openAllModules() }
        model.mint.addAccount("Daily", app.pokeplan.mint.AccountType.BANK, "PHP", 1_000_000)
        model.module = Module.MINT
        model.mintSection = MintSection.PLANS
        val scene = ImageComposeScene(width = 540, height = 2400, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize()) { ModulesScreen(model, focusTab = true) {} } }
        }
        try {
            var nanos = 0L
            fun settle() = repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
            fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
            fun shows(text: String) = nodes().any { text in it.words() }
            fun tap(text: String) {
                nodes().first { SemanticsActions.OnClick in it.config && text in it.words() }.config[SemanticsActions.OnClick].action?.invoke()
                settle()
            }
            settle()
            tap("Add")
            tap("Bill or income")
            assertTrue(shows("First due"))
            assertFalse(shows("Reports"), "the form has the page to itself")
            nodes().first { SemanticsActions.SetText in it.config && "Name" in it.words() }.config[SemanticsActions.SetText].action?.invoke(AnnotatedString("Internet"))
            settle()
            tap("Save")
            assertEquals(listOf("Internet"), model.mintData.bills.map { it.name })
            assertTrue(shows("Reports"))
            tap("Add")
            assertTrue(shows("Savings"), "the Add key still works after a form closes")
        } finally {
            scene.close()
        }
    }
}
