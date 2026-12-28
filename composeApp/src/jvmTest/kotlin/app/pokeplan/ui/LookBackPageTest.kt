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
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.completeTask
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.care.CareData
import app.pokeplan.care.DiaryCard
import app.pokeplan.plan.Rank
import app.pokeplan.ui.screens.MeScreen
import app.pokeplan.ui.screens.focusWords
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class LookBackPageTest {
    @get:Rule val uiThread = UiThread()

    private var now = 1_760_000_000_000L
    private val clock = object : Clock { override fun nowMillis() = now }

    private fun model(change: (AppModel) -> Unit = {}): AppModel =
        AppModel(GameStore(MemoryStorage(), clock).also { it.start("Red", 25) }).also(change)

    private class Screen(val scene: ImageComposeScene) {
        private var nanos = 0L
        fun settle(frames: Int = 30) = repeat(frames) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(5) }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.says(): List<String> =
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

        fun has(label: String) = nodes().any { node -> node.says().any { label in it } }

        fun click(label: String) {
            val node = nodes().firstOrNull { node -> node.config.contains(SemanticsActions.OnClick) && node.tree().any { label in it.says() } } ?: error("nothing to click called $label")
            node.config[SemanticsActions.OnClick].action!!.invoke()
            settle()
        }
    }

    private fun stats(model: AppModel, block: Screen.() -> Unit) {
        val scene = ImageComposeScene(width = 540, height = 2400, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { MeScreen(model, 4) } }
        }
        try { Screen(scene).also { it.settle() }.block() } finally { scene.close() }
    }

    @Test
    fun theWeekOpensFromStatsAndStepsBack() {
        val model = model { m ->
            val task = m.store.addTask("Sweep the floor", Rank.E, planned = m.store.today)
            now += 11 * 60_000L
            m.store.completeTask(task.id)
            now += 8 * 86_400_000L
        }
        stats(model) {
            click("Look back")
            assertTrue(has("This week"))
            assertTrue(has("No tasks finished"))
            click("Earlier week")
            assertFalse(has("This week"))
            assertTrue(has("1 task finished"))
            click("Finished tasks")
            assertTrue(has("Sweep the floor"))
            click("Plan progress")
            assertTrue(has("Where your effort went"))
        }
    }

    @Test
    fun theYearShowsMoodsOrSaysThereAreNone() {
        stats(model()) {
            click("Look back")
            click("Year")
            assertTrue(has("No moods saved in 2025"))
        }
        val model = model { m -> m.care.restore(CareData(diary = (0..2).map { DiaryCard("c$it", m.store.today.minus(DatePeriod(days = it)), 0L, mood = 1 + it) })) }
        stats(model) {
            click("Look back")
            click("Year")
            assertTrue(has("3 days with a mood"))
            assertTrue(has("Days with a mood in 2025. October, 3 days"))
            click("Care trends")
            assertTrue(has("Routines"))
        }
    }

    @Test
    fun focusReadsAsHoursAndMinutes() {
        assertEquals(listOf("0 min", "45 min", "2 h", "2 h 35 min"), listOf(0, 45, 120, 155).map(::focusWords))
    }
}
