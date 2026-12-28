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
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.platform.DeviceGate
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.screens.MeScreen
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.namingModules
import app.pokeplan.ui.screens.setNotificationNames
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class SettingsHomeTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock {
        override fun nowMillis() = 1_750_000_000_000L
    }

    private fun model(gate: DeviceGate? = null) =
        AppModel(GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() }, gate = gate)

    private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
    private fun SemanticsNode.words(): String = tree().flatMap { n ->
        n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    }.joinToString(" ")

    private class Screen(val scene: ImageComposeScene) {
        var nanos = 0L
        fun settle() = repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
    }

    private fun me(model: AppModel, section: Int, block: (shows: (String) -> Boolean, tap: (String) -> Unit) -> Unit) {
        val screen = Screen(ImageComposeScene(width = 540, height = 4000, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize()) { MeScreen(model, section) } }
        })
        try {
            fun nodes() = screen.scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
            screen.settle()
            block({ text -> nodes().any { text in it.words() } }) { text ->
                nodes().first { SemanticsActions.OnClick in it.config && text in it.words() }.config[SemanticsActions.OnClick].action?.invoke()
                screen.settle()
            }
        } finally {
            screen.scene.close()
        }
    }

    @Test
    fun oneNamesSwitchShowsAnyAndWritesAll() {
        val model = model()
        assertEquals(emptyList(), namingModules(model))
        model.base.setReminderNames(true)
        assertEquals(listOf(Module.BASE), namingModules(model))
        assertFalse(model.mintData.settings.billReminderNames)
        assertFalse(model.linkData.settings.reminderNames)
        setNotificationNames(model, false)
        assertEquals(emptyList(), namingModules(model))
        setNotificationNames(model, true)
        assertEquals(listOf(Module.MINT, Module.BASE, Module.LINK), namingModules(model))
    }

    @Test
    fun meHasOneLineForEachGroup() = me(model(), -1) { shows, _ ->
        for (line in listOf("Look and sound", "Date, time and units", "Modules", "Notifications", "Backups", "Help and about"))
            assertTrue(shows(line), line)
    }

    @Test
    fun showingAmountsAgainAsksForTheLockWhenMintIsLocked() {
        var allow = false
        var asked = 0
        val model = model(object : DeviceGate {
            override fun available() = true
            override fun authenticate(onResult: (Boolean) -> Unit) { asked++; onResult(allow) }
            override fun leftAt() = 0L
        })
        model.mint.setGate(true)
        model.mint.setHideValues(true)
        me(model, 6) { _, tap ->
            tap("Hide amounts")
            assertTrue(model.mintData.settings.hideValues)
            assertEquals(1, asked)
            allow = true
            tap("Hide amounts")
            assertFalse(model.mintData.settings.hideValues)
        }
    }
}
