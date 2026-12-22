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
import app.pokeplan.plan.TaskState
import app.pokeplan.ui.plan.TasksView
import app.pokeplan.ui.plan.rowMeta
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The Tasks page and a task's page (REP-181). */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class TasksPageTest {
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
    private fun model() = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Trainer", 25); it.markRewardsSeen() })
        .also { it.module = Module.PLAN; it.planSection = PlanSection.TASKS }

    private class Page(val scene: ImageComposeScene) {
        private var nanos = 0L
        fun settle() = repeat(40) { scene.render(nanos); nanos += 50_000_000; Thread.sleep(8) }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun words() = nodes().flatMap { it.words() }
        fun has(label: String) = label in words()
        fun type(old: String, new: String) {
            nodes().first { it.config.getOrNull(SemanticsProperties.EditableText)?.text == old }.config[SemanticsActions.SetText].action!!.invoke(androidx.compose.ui.text.AnnotatedString(new))
            scene.render(nanos); nanos += 50_000_000
        }
        fun click(label: String) {
            val found = nodes().first { n -> SemanticsActions.OnClick in n.config && n.words().any { it == label } }
            found.config[SemanticsActions.OnClick].action!!.invoke(); settle()
        }
    }

    private fun page(model: AppModel, block: (Page) -> Unit) {
        val scene = ImageComposeScene(width = 540, height = 1500, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } }
        }
        try { block(Page(scene).also { it.settle() }) } finally { scene.close() }
    }

    @Test
    fun fourTabsAndOneKeyThatOpensTheQuickAdd() {
        val m = model()
        page(m) { p ->
            listOf("Today", "Upcoming", "All", "Done", "Add a task").forEach { assertTrue(p.has(it), it) }
            assertTrue(!p.has("Add a task (date, #list)"))
            p.click("Add a task")
            assertTrue(p.has("Add a task (date, #list)"), p.words().toString())
        }
    }

    @Test
    fun aRowOpensTheTaskPageAndBackReturnsToTheSameTab() {
        val m = model()
        val task = m.store.addTask("Write the report", planned = m.store.today)
        m.tasksView = TasksView.ALL
        page(m) { p ->
            p.click("Write the report")
            assertEquals(task.id, m.openTaskId)
            listOf("Planned, Today", "Deadline, None", "Reminder, None", "Repeat, Never", "Time needed, Not set", "Difficulty, C, Medium")
                .forEach { assertTrue(p.has(it), "$it in ${p.words()}") }
            p.click("Back")
            assertNull(m.openTaskId)
            assertEquals(PlanSection.TASKS, m.planSection)
            assertEquals(TasksView.ALL, m.tasksView)
        }
    }

    @Test
    fun tickingRightAfterTypingKeepsTheLastWords() {
        val m = model()
        val task = m.store.addTask("Water", planned = m.store.today)
        page(m) { p ->
            p.click("Water")
            p.type("Water", "Water the plants")
            p.click("Mark Water done")
        }
        assertEquals("Water the plants" to TaskState.DONE, m.data.tasks.first { it.id == task.id }.let { it.title to it.state })
    }

    @Test
    fun moreHoldsTheRareActionsAndDeleteClosesThePageWithUndo() {
        val m = model()
        val task = m.store.addTask("Water the plants", planned = m.store.today)
        page(m) { p ->
            p.click("Water the plants")
            p.click("More")
            listOf("Duplicate", "Save as template", "Won't do", "Delete").forEach { assertTrue(p.has(it), "$it in ${p.words()}") }
            p.click("Delete")
            assertNull(m.openTaskId)
            assertEquals(TaskState.DELETED, m.data.tasks.first { it.id == task.id }.state)
            assertEquals(task.id, m.deletedTask?.id)
        }
    }

    @Test
    fun tappingAnEmptyHourOpensANewEventAtThatHourAndSavesNothingYet() {
        val m = model().also { it.planSection = PlanSection.CALENDAR; it.eventsView = app.pokeplan.ui.plan.EventsView.DAY }
        page(m) { p ->
            p.click("14:00")
            assertTrue(p.has("Time, 14:00 to 15:00"), p.words().toString())
            assertTrue(m.data.events.isEmpty())
        }
    }

    @Test
    fun suggestTimesIsInTheCalendarsMenuAndSchedulesOnlyWhatIsAccepted() {
        val m = model().also { it.planSection = PlanSection.CALENDAR; it.eventsView = app.pokeplan.ui.plan.EventsView.DAY }
        val task = m.store.addTask("Water the plants", planned = m.store.today)
        page(m) { p ->
            assertTrue(!p.has("Suggest times"))
            p.click("Menu"); p.click("Suggest times")
            assertTrue(p.has("Dismiss") && p.has("Plan all"), p.words().toString())
            assertNull(m.data.tasks.first { it.id == task.id }.plannedTime)
            p.click("Plan all")
            assertTrue(m.data.tasks.first { it.id == task.id }.plannedTime != null)
        }
    }

    @Test
    fun theMenuHoldsSearchFilterSelectAndTheLists() {
        val m = model()
        val list = m.store.addList("Work", app.pokeplan.plan.TaskList.COLORS[0], app.pokeplan.plan.TaskList.ICONS[0])!!
        m.store.addTask("Write the report", listId = list.id)
        page(m) { p ->
            p.click("Menu")
            listOf("Search", "Filter", "Select", "Focus", "All lists", "Work, 1").forEach { assertTrue(p.has(it), "$it in ${p.words()}") }
            p.click("Select")
            assertEquals(TasksView.ALL, m.tasksView)
            assertTrue(p.has("Tick tasks"))
        }
    }

    @Test
    fun upcomingListsWhatWasLeftBehindToo() {
        val m = model()
        m.store.addTask("Water the plants", planned = m.store.today.plus(DatePeriod(days = -2)))
        m.store.addTask("Book the dentist", planned = m.store.today.plus(DatePeriod(days = 1)))
        m.tasksView = TasksView.UPCOMING
        page(m) { p ->
            assertTrue(p.has("From before") && p.has("Water the plants") && p.has("Book the dentist"), p.words().toString())
        }
    }

    @Test
    fun aTaskOnPlansTodayScreenOpensItsPage() {
        val m = model()
        val task = m.store.addTask("Read a chapter", planned = m.store.today)
        m.planSection = null
        page(m) { p ->
            p.click("Read a chapter")
            assertEquals(task.id, m.openTaskId)
            p.click("Back")
            assertNull(m.openTaskId)
            assertNull(m.planSection)
        }
    }

    @Test
    fun aRowSaysItsFactsInPlainWords() {
        val m = model()
        val today = m.store.today
        val list = m.store.addTask("Reply to mail", planned = today, estimateMinutes = 15)
        m.store.addSubtask(list.id, "Find the address")
        val task = m.data.tasks.first { it.id == list.id }
        assertEquals("Work, 15 min, 0 of 1 steps", rowMeta(task, today, today, list = "Work"))
        assertEquals("Planned today, 15 min, 0 of 1 steps", rowMeta(task, null, today))
    }
}
