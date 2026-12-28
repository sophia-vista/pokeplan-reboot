package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.pokeplan.app.GameStore
import app.pokeplan.app.markRewardsSeen
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.deleteTask
import app.pokeplan.app.plan.openTodayTasks
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.plan.Rank
import app.pokeplan.ui.pokemon.CollectionScreen
import app.pokeplan.ui.screens.HomeScreen
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.screens.MeScreen
import app.pokeplan.ui.screens.ModulesScreen
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.theme.mainTextScale
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class MainScreensTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
    private val owner = object : LifecycleOwner { override val lifecycle = LifecycleRegistry(this).also { it.currentState = Lifecycle.State.RESUMED } }

    private fun model(vararg tasks: String) = AppModel(GameStore(MemoryStorage(), clock).also { s ->
        s.start("Bartholomew the Third", 25)
        s.data.tasks.map { it.id }.forEach(s::deleteTask)
        tasks.forEach { s.addTask(it, Rank.E, planned = s.today) }
        s.markRewardsSeen()
    })

    private class Page(private val scene: ImageComposeScene) {
        private var nanos = 0L
        fun wait(millis: Int) = repeat(millis / FRAME) { scene.render(nanos).close(); nanos += FRAME * 1_000_000L; Thread.sleep(4) }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun shows(text: String) = nodes().any { text in it.words() }
        fun box(text: String): Rect = nodes().first { text in it.words() }.boundsInRoot
        fun title(): Rect = nodes().first { SemanticsProperties.Heading in it.config }.boundsInRoot
        fun tap(label: String) { nodes().first { label in it.words() && SemanticsActions.OnClick in it.config }.config[SemanticsActions.OnClick].action!!.invoke() }
        fun canTap(label: String) = nodes().any { label in it.words() && SemanticsActions.OnClick in it.config && SemanticsProperties.Disabled !in it.config }
    }

    private fun page(width: Int = 400, text: Float = 1f, calm: Boolean = true, content: @Composable () -> Unit, look: (Page) -> Unit) {
        val scene = ImageComposeScene(width, 800, Density(1f, text)) {
            PixelTheme {
                CompositionLocalProvider(LocalReduceMotion provides calm, LocalLifecycleOwner provides owner) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) { content() }
                }
            }
        }
        try { look(Page(scene).also { it.wait(1000) }) } finally { scene.close() }
    }

    @Test
    fun theMainTitlesStandInTheMiddleAndNeverTouchTheGear() {
        val model = model()
        val screens: Map<String, @Composable () -> Unit> = mapOf(
            "Modules" to { ModulesScreen(model.also { it.module = null }, focusTab = true) {} },
            "Pokémon" to { CollectionScreen(model) },
            "Me" to { MeScreen(model) },
        )
        for ((name, screen) in screens) for (width in listOf(320, 400)) for (text in listOf(1f, 1.5f, 2f)) page(width, text, content = screen) { p ->
            val title = p.title()
            assertTrue(title.left >= 0f && title.right <= width, "$name at $width and $text: $title")
            if (text < 2f) assertTrue(abs(title.center.x - width / 2f) <= 1f, "$name at $width and $text is not in the middle: $title")
            if (name == "Modules") assertTrue(title.right <= p.box("Gear").left, "the title runs under the gear at $width and $text")
        }
    }

    @Test
    fun mainTextIsAFifthLargerAndLeavesAlreadyLargeTextAlone() {
        assertEquals(1.2f, mainTextScale(1f))
        assertEquals(1.5f, mainTextScale(1.3f))
        listOf(1.5f, 1.8f, 2f).forEach { assertEquals(it, mainTextScale(it)) }
        val steps = (17..40).map { mainTextScale(it / 20f) }
        assertEquals(steps.sorted(), steps)
    }

    @Test
    fun aFinishedTaskIsCrossedOutThenLeavesHome() {
        val model = model("Water the plants", "Buy oat milk")
        page(calm = false, content = { HomeScreen(model) {} }) { p ->
            p.tap("Mark Water the plants done")
            p.wait(64)
            assertEquals(1, model.store.openTodayTasks().size)
            assertTrue(p.shows("Water the plants"), "the row stays while it is crossed out")
            assertFalse(p.canTap("Mark Water the plants done"), "it can't be finished twice")
            p.wait(1000)
            assertFalse(p.shows("Water the plants"))
            assertTrue(p.shows("Buy oat milk"))
        }
    }

    @Test
    fun theLastTaskLeavesBeforeHomeSaysNothingIsPlanned() {
        val model = model("Water the plants")
        page(calm = false, content = { HomeScreen(model) {} }) { p ->
            p.tap("Mark Water the plants done")
            p.wait(64)
            assertFalse(p.shows("Nothing planned for today"))
            p.wait(1000)
            assertTrue(p.shows("Nothing planned for today"))
        }
    }

    @Test
    fun withReduceMotionAFinishedTaskIsGoneAtOnce() {
        val model = model("Water the plants")
        page(content = { HomeScreen(model) {} }) { p ->
            p.tap("Mark Water the plants done")
            p.wait(64)
            assertFalse(p.shows("Water the plants"))
            assertTrue(p.shows("Nothing planned for today"))
        }
    }

    @Test
    fun homeShowsSixThenTheRest() {
        val model = model(*Array(8) { "Task ${it + 1}" })
        page(content = { HomeScreen(model) {} }) { p ->
            assertFalse(p.shows("Task 7"))
            p.tap("Show 2 more")
            p.wait(200)
            assertTrue(p.shows("Task 8"))
        }
    }

    private companion object { const val FRAME = 16 }
}
