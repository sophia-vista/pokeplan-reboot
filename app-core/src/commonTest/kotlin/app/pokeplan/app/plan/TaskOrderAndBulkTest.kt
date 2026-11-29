package app.pokeplan.app.plan

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.plan.TaskBulk
import app.pokeplan.plan.TaskState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class TaskOrderAndBulkTest {
    private var now = 1_760_000_000_000L
    private val s = GameStore(MemoryStorage(), object : Clock { override fun nowMillis() = now }).also { it.start("A", 25) }

    private fun state(id: String) = s.data.tasks.first { it.id == id }.state

    private fun titles(listId: String?) = TaskBulk.shownInList(s.data.tasks, listId).map { it.title }

    @Test
    fun movingATaskReordersItsListOnly() {
        val list = assertNotNull(s.addList("Work"))
        val a = s.addTask("A", listId = list.id); now += 1000
        val b = s.addTask("B", listId = list.id); now += 1000
        val c = s.addTask("C", listId = list.id)
        s.addTask("Loose")
        s.moveTaskInList(c.id, -1)
        assertEquals(listOf("A", "C", "B"), titles(list.id))
        assertTrue(s.canMoveTask(a.id, +1))
        assertFalse(s.canMoveTask(a.id, -1))
        s.moveTaskInList(b.id, -1)
        assertEquals(listOf("A", "B", "C"), titles(list.id))
        assertTrue("Loose" in titles(null) && titles(null).none { it in setOf("A", "B", "C") })
    }

    @Test
    fun archiveRestoreAndBulkActionsPayNothing() {
        val list = assertNotNull(s.addList("Work"))
        val a = s.addTask("A"); val b = s.addTask("B"); val c = s.addTask("C")
        val pending = s.data.pending.size
        val did = s.archiveTasks(setOf(a.id, b.id))
        assertEquals(setOf(a.id, b.id), did)
        assertEquals(TaskState.ARCHIVED, state(a.id))
        assertTrue(s.todayTasks().none { it.id == a.id })
        s.unarchiveTasks(did)
        assertEquals(TaskState.OPEN, state(a.id))
        s.moveTasksToList(setOf(a.id, c.id), list.id)
        assertEquals(list.id, s.data.tasks.first { it.id == c.id }.listId)
        s.planTasksFor(setOf(a.id, b.id), s.today)
        assertEquals(s.today, s.data.tasks.first { it.id == b.id }.planned)
        val gone = s.deleteTasks(setOf(a.id, b.id))
        assertEquals(setOf(a.id, b.id), gone)
        s.restoreTasks(gone)
        assertEquals(TaskState.OPEN, state(a.id))
        assertEquals(pending, s.data.pending.size, "no bulk action pays")
    }

    @Test
    fun aCopyOfAHandOrderedTaskJoinsTheEnd() {
        val a = s.addTask("A"); now += 1000
        val b = s.addTask("B")
        s.moveTaskInList(b.id, -1)
        val copy = assertNotNull(s.duplicateTask(b.id))
        assertEquals(null, copy.manualOrder)
        assertEquals(listOf("B", "A", "B"), titles(null).takeLast(3))
        assertEquals(copy.id, TaskBulk.shownInList(s.data.tasks, null).last().id)
    }

    @Test
    fun completeTasksPaysPerTaskSkipsNonOpenAndUndoRestores() {
        val a = s.addTask("A"); val b = s.addTask("B"); val c = s.addTask("C")
        s.archiveTasks(setOf(c.id))
        val alone = GameStore(MemoryStorage(), object : Clock { override fun nowMillis() = now }).also { it.start("A", 25) }
        val x = alone.addTask("A"); alone.addTask("B")
        val single = alone.completeTask(x.id)
        val done = s.completeTasks(listOf(a.id, b.id, c.id, "missing", a.id))
        assertEquals(2, done.size)
        assertEquals(single.pays, done.first().pays)
        assertEquals(single.tier, done.first().tier)
        assertEquals(2, s.data.pending.size)
        assertEquals(TaskState.ARCHIVED, state(c.id))
        assertEquals(listOf(a.id, b.id), s.undoCompletions(listOf(a.id, b.id)))
        assertEquals(TaskState.OPEN, state(a.id))
        assertTrue(s.data.pending.isEmpty())
        assertTrue(s.undoCompletions(listOf(a.id)).isEmpty())
    }
}
