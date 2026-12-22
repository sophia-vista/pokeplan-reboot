package app.pokeplan.plan

import kotlin.test.Test
import kotlin.test.assertEquals

class OutstandingTest {
    private fun t(id: String, list: String? = null, state: TaskState = TaskState.OPEN) =
        Task(id = id, title = id, createdAtMillis = 1, listId = list, state = state)

    private val tasks = listOf(t("a", "L2"), t("b"), t("c", "L1"), t("d", "L2", state = TaskState.DONE), t("e", "gone"), t("f", "L1"))

    @Test
    fun groupsOpenTasksByListWithInboxFirstThenSavedOrder() {
        val g = TaskViews.outstanding(tasks, listOf("L1", "L2"))
        assertEquals(listOf(null, "L1", "L2"), g.map { it.listId })
        assertEquals(listOf(listOf("b", "e"), listOf("c", "f"), listOf("a")), g.map { grp -> grp.tasks.map { it.id }.sorted() })
    }

    @Test
    fun filtersByListAndDropsEmptyGroups() {
        assertEquals(listOf("L1"), TaskViews.outstanding(tasks, listOf("L1", "L2"), TaskFilter(listId = "L1")).map { it.listId })
        assertEquals(listOf(null), TaskViews.outstanding(tasks, listOf("L1", "L2"), TaskFilter(listId = TaskFilter.INBOX, status = TaskFilter.Status.FINISHED)).map { it.listId })
    }

    @Test
    fun aPickedDayMovesATaskAndItsDeadlineTogether() {
        val now = kotlinx.datetime.LocalDateTime(2026, 12, 21, 10, 0)
        val task = Task(id = "a", title = "A", planned = kotlinx.datetime.LocalDate(2026, 12, 18), due = kotlinx.datetime.LocalDateTime(2026, 12, 18, 17, 0), createdAtMillis = 0)
        val moved = OutstandingReview.moveTo(task, kotlinx.datetime.LocalDate(2027, 1, 4), now)
        assertEquals(kotlinx.datetime.LocalDate(2027, 1, 4), moved.planned)
        assertEquals(kotlinx.datetime.LocalDateTime(2027, 1, 4, 17, 0), moved.due)
    }
}
