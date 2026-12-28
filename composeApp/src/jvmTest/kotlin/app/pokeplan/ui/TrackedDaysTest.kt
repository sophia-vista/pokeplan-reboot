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
import app.pokeplan.plan.TrackedState
import app.pokeplan.plan.Tracker
import app.pokeplan.ui.plan.EventsScreen
import app.pokeplan.ui.plan.EventsView
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import app.pokeplan.app.markRewardsSeen
import app.pokeplan.app.plan.saveTracker
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class TrackedDaysTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_797_000_000_000L }

    @Test
    fun todayIsSetFromTheMonthAndCounted() {
        val model = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Tester", 25); it.markRewardsSeen() })
        model.module = Module.PLAN
        model.store.saveTracker(Tracker("w", "Work", listOf(TrackedState("o", "Office", 0xFFF59E0BL), TrackedState("h", "WFH", 0xFF0D9488L)), LocalDate(2026, 1, 1)))
        val scene = ImageComposeScene(540, 1500, Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { EventsScreen(model, emptySet(), {}, startView = EventsView.MONTH) } }
        }
        var nanos = 0L
        fun settle() = repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
        fun tree(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::tree)
        fun nodes() = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }
        fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun tap(word: String) { nodes().first { SemanticsActions.OnClick in it.config && word in it.words() }.config[SemanticsActions.OnClick].action!!.invoke(); settle() }
        try {
            settle()
            tap("Set today")
            tap("Office")
            val work = model.data.trackers.single()
            assertEquals("o", work.on(model.store.today).state?.id)
            assertTrue(nodes().any { "1 day" in it.words() })
        } finally { scene.close() }
    }
}
