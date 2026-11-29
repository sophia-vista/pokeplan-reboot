package app.pokeplan.plan

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TaskBulkTest {
    private fun t(
        id: String, listId: String? = null, created: Long = 0, order: Int? = null, state: TaskState = TaskState.OPEN,
        series: String? = null, link: TaskLink? = null, paid: Boolean = false, planned: LocalDate? = null,
    ) = Task(id = id, title = id, listId = listId, createdAtMillis = created, manualOrder = order, state = state, seriesId = series, link = link, paid = paid, planned = planned)

    private fun shown(tasks: List<Task>, listId: String? = null) = TaskBulk.shownInList(tasks, listId).map { it.id }

    @Test
    fun withoutManualOrderTheUsualOrderStands() {
        val tasks = listOf(t("b", created = 2), t("a", created = 1), t("c", created = 3))
        assertEquals(listOf("a", "b", "c"), shown(tasks))
    }

    @Test
    fun movingNumbersTheListAndSwapsWithTheNeighbour() {
        val tasks = listOf(t("a", created = 1), t("b", created = 2), t("c", created = 3), t("x", listId = "other", created = 1))
        val down = TaskBulk.move(tasks, "a", +1)
        assertEquals(listOf("b", "a", "c"), shown(down))
        assertNull(down.first { it.id == "x" }.manualOrder, "another list is untouched")
        val up = TaskBulk.move(down, "c", -1)
        assertEquals(listOf("b", "c", "a"), shown(up))
        assertEquals(listOf(0, 1, 2), TaskBulk.shownInList(up, null).map { it.manualOrder })
    }

    @Test
    fun theEndsDoNotMoveAndNothingChanges() {
        val tasks = listOf(t("a", created = 1), t("b", created = 2))
        assertFalse(TaskBulk.canMove(tasks, "a", -1))
        assertFalse(TaskBulk.canMove(tasks, "b", +1))
        assertEquals(tasks, TaskBulk.move(tasks, "a", -1))
        assertTrue(TaskBulk.canMove(tasks, "a", +1))
    }

    @Test
    fun aNewTaskJoinsTheEndAndAMovedOneLeavesTheOrder() {
        val ordered = TaskBulk.move(listOf(t("a", created = 1), t("b", created = 2)), "a", +1)
        val withNew = ordered + t("n", created = 0)
        assertEquals(listOf("b", "a", "n"), shown(withNew))
        val moved = TaskBulk.moveToList(withNew, setOf("b"), "other")
        assertNull(moved.first { it.id == "b" }.manualOrder)
        assertEquals(listOf("a", "n"), shown(moved))
        assertEquals(listOf("b"), shown(moved, "other"))
    }

    @Test
    fun finishedAndDeletedTasksNeitherShowNorBlockAMove() {
        val tasks = listOf(t("a", created = 1), t("d", created = 2, state = TaskState.DONE), t("b", created = 3), t("z", created = 4, state = TaskState.ARCHIVED))
        assertEquals(listOf("a", "b"), shown(tasks))
        assertEquals(listOf("b", "a"), shown(TaskBulk.move(tasks, "a", +1)))
        assertFalse(TaskBulk.canMove(tasks, "d", -1))
    }

    @Test
    fun onlyPlainOpenTasksCanBeArchived() {
        val link = TaskLink(LinkKind.HOME_CHORE, "c1")
        val tasks = listOf(t("a"), t("done", state = TaskState.DONE), t("rep", series = "s"), t("chore", link = link))
        assertEquals(listOf(true, false, false, false), tasks.map(TaskRules::canArchive))
        val (after, did) = TaskBulk.archive(tasks, tasks.map { it.id }.toSet())
        assertEquals(setOf("a"), did)
        assertEquals(TaskState.ARCHIVED, after.first { it.id == "a" }.state)
        assertEquals(TaskState.OPEN, after.first { it.id == "chore" }.state)
    }

    @Test
    fun archiveAndRestorePayNothingAndKeepWhatWasKept() {
        val task = Task(
            id = "a", title = "a", notes = "n", listId = "l", planned = LocalDate(2026, 12, 1), plannedTime = LocalTime(9, 0),
            createdAtMillis = 1, paid = true, focusedMinutes = 25, manualOrder = 3,
        )
        val archived = TaskRules.archive(task)
        assertEquals(TaskState.ARCHIVED, archived.state)
        assertTrue(archived.paid)
        assertFalse(archived.isOpen)
        val back = TaskRules.unarchive(archived)
        assertEquals(task.copy(manualOrder = null), back)
        assertFalse(TaskRules.paysOnCompletion(back, 10L * 24 * 3600 * 1000), "a task that paid cannot pay again")
    }

    @Test
    fun anArchivedTaskIsLeftOutOfGoalProgressAndTheViews() {
        val tasks = listOf(t("a", state = TaskState.DONE), t("b"), t("c", state = TaskState.ARCHIVED))
        val goal = Goal(id = "g", title = "g", linkedTaskIds = setOf("a", "b", "c"), createdAtMillis = 0)
        assertEquals(0.5, GoalRules.progress(goal, tasks))
        val now = kotlinx.datetime.LocalDateTime(2026, 12, 1, 9, 0)
        assertTrue(TaskViews.today(tasks.map { it.copy(planned = now.date) }, now).none { it.id == "c" })
    }

    @Test
    fun theFilterKeepsArchivedApartFromOpenAndAny() {
        val tasks = listOf(t("a"), t("z", state = TaskState.ARCHIVED), t("d", state = TaskState.DONE, order = null))
        assertEquals(listOf("z"), TaskFilter(status = TaskFilter.Status.ARCHIVED).apply(tasks).map { it.id })
        assertEquals(listOf("a"), TaskFilter().apply(tasks).map { it.id })
        assertEquals(listOf("a", "d"), TaskFilter(status = TaskFilter.Status.ANY).apply(tasks).map { it.id })
    }

    @Test
    fun bulkMovePlanAndDeleteTouchOnlyOpenOnes() {
        val link = TaskLink(LinkKind.HOME_CHORE, "c1")
        val day = LocalDate(2026, 12, 2)
        val tasks = listOf(t("a"), t("b", state = TaskState.DONE), t("chore", link = link), t("c"))
        val ids = setOf("a", "b", "chore")
        assertEquals(setOf("a", "chore"), TaskBulk.moveToList(tasks, ids, "l").filter { it.listId == "l" }.map { it.id }.toSet())
        assertEquals(setOf("a", "chore"), TaskBulk.planFor(tasks, ids, day).filter { it.planned == day }.map { it.id }.toSet())
        val timed = listOf(t("a", planned = day).copy(plannedTime = LocalTime(8, 0)))
        assertNull(TaskBulk.planFor(timed, setOf("a"), null).first().plannedTime)
        val (gone, did) = TaskBulk.delete(tasks, ids, 1000L)
        assertEquals(setOf("a"), did, "a finished task and another module's task are not deleted in bulk")
        assertEquals(TaskState.DELETED, gone.first { it.id == "a" }.state)
        val back = TaskBulk.restore(gone, did, 2000L)
        assertEquals(TaskState.OPEN, back.first { it.id == "a" }.state)
    }

    @Test
    fun aSaveFromBeforeReadsWithNoOrderAndTheNewFieldsRoundTrip() {
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val old = """{"id":"a","title":"a","createdAtMillis":1}"""
        assertNull(json.decodeFromString(serializer<Task>(), old).manualOrder)
        val task = t("a", order = 4, state = TaskState.ARCHIVED)
        assertEquals(task, json.decodeFromString(serializer<Task>(), json.encodeToString(serializer<Task>(), task)))
    }
}
