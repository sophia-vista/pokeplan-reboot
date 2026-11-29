package app.pokeplan.plan

import kotlinx.datetime.LocalDate

/** Manual order and bulk actions on open tasks (PLAN.md 4.8). Pure: each returns the whole task list with the changes made; nothing pays. */
object TaskBulk {
    /** The open tasks of one list (null = no list) as All shows them unnarrowed: the usual order, hand-ordered ones first. */
    fun shownInList(tasks: List<Task>, listId: String?): List<Task> =
        TaskViews.manualSorted(TaskFilter().apply(tasks.filter { it.listId == listId }).filter { it.isOpen })

    /** Whether [id] can move by [delta] (-1 up, +1 down) within the list it is in. */
    fun canMove(tasks: List<Task>, id: String, delta: Int): Boolean {
        val task = tasks.firstOrNull { it.id == id }?.takeIf { it.isOpen } ?: return false
        val shown = shownInList(tasks, task.listId)
        val at = shown.indexOfFirst { it.id == id }
        return at + delta in shown.indices
    }

    /** Numbers the list's open tasks 0 to n-1 as shown, then swaps [id] with its neighbour; unchanged at either end. */
    fun move(tasks: List<Task>, id: String, delta: Int): List<Task> {
        if (!canMove(tasks, id, delta)) return tasks
        val task = tasks.first { it.id == id }
        val shown = shownInList(tasks, task.listId).toMutableList()
        val at = shown.indexOfFirst { it.id == id }
        shown.add(at + delta, shown.removeAt(at))
        val order = shown.withIndex().associate { (i, t) -> t.id to i }
        return tasks.map { t -> order[t.id]?.let { t.copy(manualOrder = it) } ?: t }
    }

    /** A task filed under another list goes to the end of it. */
    fun moveToList(tasks: List<Task>, ids: Set<String>, listId: String?): List<Task> =
        tasks.map { t -> if (t.id in ids && t.isOpen && t.listId != listId) t.copy(listId = listId, manualOrder = null) else t }

    /** Plans the open tasks for [day], or for no day (their time goes with it). */
    fun planFor(tasks: List<Task>, ids: Set<String>, day: LocalDate?): List<Task> =
        tasks.map { t -> if (t.id in ids && t.isOpen) t.copy(planned = day, plannedTime = if (day == null) null else t.plannedTime) else t }

    /** Archives those of [ids] that can be; the ids it archived come back so Undo restores exactly them. */
    fun archive(tasks: List<Task>, ids: Set<String>): Pair<List<Task>, Set<String>> {
        val done = tasks.filter { it.id in ids && TaskRules.canArchive(it) }.map { it.id }.toSet()
        return tasks.map { if (it.id in done) TaskRules.archive(it) else it } to done
    }

    fun unarchive(tasks: List<Task>, ids: Set<String>): List<Task> =
        tasks.map { if (it.id in ids && it.state == TaskState.ARCHIVED) TaskRules.unarchive(it) else it }

    /** Deletes the open tasks of [ids] that are not owned elsewhere (an owner's task is removed from its own module); the ids come back for Undo. */
    fun delete(tasks: List<Task>, ids: Set<String>, nowMillis: Long): Pair<List<Task>, Set<String>> {
        val done = tasks.filter { it.id in ids && it.isOpen && !it.ownedElsewhere }.map { it.id }.toSet()
        return tasks.map { if (it.id in done) TaskRules.delete(it, nowMillis) else it } to done
    }

    fun restore(tasks: List<Task>, ids: Set<String>, nowMillis: Long): List<Task> =
        tasks.map { if (it.id in ids && TaskRules.canRestore(it, nowMillis)) TaskRules.restore(it, nowMillis) else it }
}
