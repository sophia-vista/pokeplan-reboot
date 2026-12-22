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
import app.pokeplan.care.Emotion
import app.pokeplan.care.RoutineStep
import app.pokeplan.ui.care.CarePage
import app.pokeplan.ui.care.CareSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** CARE's pages (CARE.md, "Today" and "Dream"): one tap saves, pages open and close, nothing needs a Save on Check in. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class CarePagesTest {
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
    private fun model() = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() })
        .also { it.module = Module.CARE }

    private class Screen(val scene: ImageComposeScene) {
        private var nanos = 0L
        fun settle(frames: Int = 30) = repeat(frames) { scene.render(nanos); nanos += 50_000_000; Thread.sleep(5) }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.says(): List<String> =
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

        fun has(label: String) = nodes().any { label in it.says() }

        fun click(label: String) {
            val node = nodes().firstOrNull { label in it.says() && it.config.contains(SemanticsActions.OnClick) }
                ?: error("nothing to click called $label")
            node.config[SemanticsActions.OnClick].action!!.invoke()
            settle()
        }
    }

    private fun screen(model: AppModel, block: Screen.() -> Unit) {
        val scene = ImageComposeScene(width = 540, height = 3000, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } }
        }
        try { Screen(scene).also { it.settle() }.block() } finally { scene.close() }
    }

    @Test
    fun aFeelingIsSavedByItsOwnTapAndTappedAgainIsGone() {
        val m = model().also { it.carePage = CarePage.CheckIn() }
        screen(m) {
            click("Joy 3 of 5")
            assertEquals(3, m.care.diaryToday()?.feelings?.get(Emotion.JOY))
            click("Joy 3 of 5")
            assertNull(m.care.diaryToday(), "a check-in with nothing in it is not kept")
            click("Done")
            assertNull(m.carePage)
        }
    }

    @Test
    fun aMoodIsOneTapAndAddMoreOpensTheSameDaysCheckIn() {
        val m = model()
        screen(m) {
            assertTrue(!has("Add more"))
            click("Good")
            assertEquals(4, m.care.diaryToday()?.mood)
            click("Add more")
            assertEquals(CarePage.CheckIn(), m.carePage)
            assertTrue(has("Leave out anything you like. It saves by itself."))
        }
    }

    @Test
    fun dreamOpensOnTheDaysAndADayOpensItsOwnPage() {
        val m = model().also { it.care.write("Tea with a friend."); it.careSection = CareSection.DREAM }
        screen(m) {
            assertTrue(has("Check in") && has("Write"))
            val day = m.care.today
            click(listOf(app.pokeplan.ui.AppFormats.date(day), "Tea with a friend.").joinToString(", "))
            assertEquals(CarePage.Day(day), m.carePage)
        }
    }

    @Test
    fun theOpenPageSurvivesTheAppBeingClosedButNotItsDay() {
        val m = model().also { it.careSection = CareSection.DREAM; it.carePage = CarePage.Write(it.care.today) }
        val restored = model().also { it.restoreNav(m.navCode()) }
        assertEquals(CarePage.Write(), restored.carePage)
    }

    @Test
    fun aRoutinesStepsAreGoneThroughOneByOneAndTheLastOneTicksIt() {
        val m = model()
        val routine = m.care.addRoutine("Wind down", steps = listOf(RoutineStep("Dim the lights"), RoutineStep("Stretch", 5)))
        m.carePage = CarePage.Steps(routine.id)
        screen(m) {
            assertTrue(has("Dim the lights") && !has("Start timer"), "a timer only on the steps that have one")
            click("Next")
            assertTrue(has("Stretch") && has("5:00") && has("Start timer"))
            assertTrue(!m.care.data.routines.single().doneOn(m.care.today))
            click("Done")
            assertTrue(m.care.data.routines.single().doneOn(m.care.today))
            assertNull(m.carePage)
        }
    }

    @Test
    fun theRoutineEditorSavesItsDaysAndKeepsTheTick() {
        val m = model()
        val routine = m.care.addRoutine("Stretch")
        m.care.completeRoutine(routine.id)
        m.careSection = CareSection.ROUTINES
        m.carePage = CarePage.Edit(routine.id)
        screen(m) {
            click("Monday")
            click("Add a step")
            click("Save")
            val saved = m.care.data.routines.single()
            assertEquals(setOf(kotlinx.datetime.DayOfWeek.MONDAY), saved.days)
            assertTrue(saved.steps.isEmpty(), "a step left blank is not kept")
            assertTrue(saved.doneOn(m.care.today))
            assertNull(m.carePage)
        }
    }

    @Test
    fun aRunningBreakHidesTheRestAndEndingItBringsCalmBack() {
        val m = model().also { it.careSection = CareSection.CALM }
        screen(m) {
            click("Start")
            assertTrue(has("Breathe in") && has("End") && !has("How long"))
            click("End")
            assertTrue(has("How long") && m.calmBreakStartedAt == null)
        }
    }
}
