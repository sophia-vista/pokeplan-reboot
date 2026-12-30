package app.pokeplan.ui

import kotlinx.datetime.minus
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
import app.pokeplan.app.plan.addList
import app.pokeplan.app.plan.addSubtask
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.seriesOf
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TasksPageTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
    private fun model() = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Trainer", 25); it.markRewardsSeen() })
        .also { it.module = Module.PLAN; it.planSection = PlanSection.TASKS }

    private class Page(val scene: ImageComposeScene, val queue: kotlinx.coroutines.test.TestDispatcher) {
        private var nanos = 0L
        private fun frame() {
            queue.scheduler.runCurrent()
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            scene.render(nanos).close()
            nanos += 50_000_000
            queue.scheduler.advanceTimeBy(50L)
        }
        fun settle() = repeat(40) { frame() }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun words() = nodes().flatMap { it.words() }
        fun has(label: String) = label in words()
        fun type(old: String, new: String) {
            val field = nodes().first { it.config.getOrNull(SemanticsProperties.EditableText)?.text == old }
            performUiAction("text entry") { field.config[SemanticsActions.SetText].action!!.invoke(androidx.compose.ui.text.AnnotatedString(new)) }
            frame()
        }
        fun click(label: String) {
            val found = nodes().first { n -> SemanticsActions.OnClick in n.config && n.words().any { it == label } }
            performUiAction(label) { found.config[SemanticsActions.OnClick].action!!.invoke() }
            settle()
        }
    }

    private fun page(model: AppModel, block: (Page) -> Unit) {
        val queue = kotlinx.coroutines.test.StandardTestDispatcher()
        val scene = ImageComposeScene(width = 540, height = 1500, density = Density(1.5f, 1f), coroutineContext = queue) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } }
        }
        try { block(Page(scene, queue).also { it.settle() }) } finally { scene.close() }
    }

    @Test
    fun completingATaskRemovesOnlyThatRowFromTheGroup() {
        val m = model()
        val task = m.store.addTask("Feed the cat", planned = m.store.today)
        m.store.addTask("Water the plants", planned = m.store.today)
        page(m) { p ->
            p.click("Mark Feed the cat done")
            assertTrue(!p.has("Mark Feed the cat done"), p.words().toString())
            assertTrue(p.has("Mark Water the plants done"), p.words().toString())
            assertEquals(TaskState.DONE, m.data.tasks.first { it.id == task.id }.state)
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
            listOf("Planned, Today", "Deadline, None", "List, No list").forEach { assertTrue(p.has(it), "$it in ${p.words()}") }
            p.click("Details")
            assertTrue(p.has("Add, Reminder, Repeat, Time needed, Difficulty"), p.words().toString())
            p.click("Back")
            assertNull(m.openTaskId)
            assertEquals(PlanSection.TASKS, m.planSection)
            assertEquals(TasksView.ALL, m.tasksView)
        }
    }

    @Test
    fun eachTaskTabShowsItsOwnContent() {
        val m = model()
        val task = m.store.addTask("Water", planned = m.store.today)
        m.store.addSubtask(task.id, "Fill the can")
        page(m) { p ->
            p.click("Water")
            assertTrue(p.has("Add a note") && p.has("Planned, Today"), p.words().toString())
            assertTrue(!p.has("Fill the can") && !p.has("Add a step"), p.words().toString())
            p.click("Steps 0/1")
            assertTrue(p.has("Fill the can") && p.has("Add a step"), p.words().toString())
            assertTrue(!p.has("Add a note") && !p.has("Planned, Today"), p.words().toString())
            p.click("Details")
            assertTrue(p.has("Add, Reminder, Repeat, Time needed, Difficulty"), p.words().toString())
            assertTrue(!p.has("Add a step") && !p.has("Planned, Today"), p.words().toString())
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
        assertEquals("Work, 0 of 1 steps", rowMeta(task, today, today, list = "Work"))
        assertEquals("Planned today, 0 of 1 steps", rowMeta(task, null, today))
    }

    @Test
    fun theQuickAddSaysWhatItUnderstoodAndSavesIt() {
        val m = model()
        val home = m.store.addList("Home", app.pokeplan.plan.TaskList.COLORS[0], app.pokeplan.plan.TaskList.ICONS[0])!!
        page(m) { p ->
            listOf("Today", "Upcoming", "All", "Done", "Add task").forEach { assertTrue(p.has(it), it) }
            assertTrue(!p.has("Add a task (date, #list)"))
            p.click("Add task")
            assertTrue(p.has("Add a task (date, #list)"), p.words().toString())
            p.type("", "Call the dentist tomorrow 15:00 #home")
            p.settle()
            assertTrue(p.words().any { it.startsWith("Tomorrow, ") && it.endsWith(", list Home") }, p.words().toString())
            p.click("Add")
        }
        val task = m.data.tasks.first { it.title == "Call the dentist" }
        assertEquals(home.id, task.listId)
        assertEquals(15, task.plannedTime?.hour)
    }

    @Test
    fun thisEveningIsADayKeyThatMeansTodayInTheEveningAtNoTime() {
        val m = model()
        page(m) { p ->
            p.click("Add task")
            p.type("", "Read 15:00")
            p.settle()
            p.click("Date")
            p.click("This evening")
            p.click("Add")
        }
        val task = m.data.tasks.first { it.title == "Read" }
        assertEquals(m.store.today, task.planned)
        assertTrue(task.evening)
        assertEquals(null, task.plannedTime)
    }

    @Test
    fun fromBeforeAsksOneAtATimeAndOneKeyMovesTheRest() {
        val m = model()
        val old = m.store.today.minus(kotlinx.datetime.DatePeriod(days = 3))
        listOf("One", "Two", "Three").forEach { m.store.addTask(it, planned = old) }
        page(m) { p ->
            p.click("Menu")
            p.click("Review from before")
            assertTrue(p.has("1 of 3"), p.words().toString())
            p.click("Leave it")
            assertTrue(p.has("2 of 3"), p.words().toString())
            p.click("Tomorrow")
            assertTrue(p.has("3 of 3"), p.words().toString())
            p.click("Move all 2 to today")
        }
        val days = m.data.tasks.associate { it.title to it.planned }
        assertEquals(m.store.today, days["One"])
        assertEquals(m.store.today, days["Three"])
        assertEquals(m.store.today.plus(kotlinx.datetime.DatePeriod(days = 1)), days["Two"])
    }

    @Test
    fun theRepeatPageSavesOnlyWithSave() {
        val m = model()
        val task = m.store.addTask("Water the plants", planned = m.store.today)
        m.tasksView = TasksView.ALL
        page(m) { p ->
            p.click("Water the plants")
            p.click("Details")
            p.click("Add, Reminder, Repeat, Time needed, Difficulty")
            p.click("Repeat")
            assertTrue(p.has("Does not repeat"))
            p.click("Week")
            assertTrue(p.has("Next days"), p.words().toString())
            assertEquals(null, m.store.seriesOf(task))
            p.click("One more")
            assertTrue(p.words().any { it.startsWith("Every 2 weeks") }, p.words().toString())
            p.click("Save")
        }
        val saved = m.store.seriesOf(m.data.tasks.first { it.id == task.id })?.recurrence?.repeat
        assertEquals(2, (saved as? app.pokeplan.plan.Repeat.Weekly)?.every)
    }

    @Test
    fun theFocusStartPageStartsTheSelectedFiveMinutes() {
        val m = model()
        m.planSection = PlanSection.FOCUS
        page(m) { p ->
            p.click("Other")
            p.click("5 minutes")
            assertTrue(p.has("05:00"), p.words().toString())
            p.click("Start")
        }
        assertEquals(5 * 60_000L, m.data.focus?.durationMillis)
    }
}
