package app.pokeplan.plan

import kotlinx.datetime.LocalDate

object TaskBulk {
    fun shownInList(tasks: List<Task>, listId: String?): List<Task> =
        TaskViews.manualSorted(TaskFilter().apply(tasks.filter { it.listId == listId }).filter { it.isOpen })

    fun canMove(tasks: List<Task>, id: String, delta: Int): Boolean {
        val task = tasks.firstOrNull { it.id == id }?.takeIf { it.isOpen } ?: return false
        val shown = shownInList(tasks, task.listId)
        val at = shown.indexOfFirst { it.id == id }
        return at + delta in shown.indices
    }

    fun move(tasks: List<Task>, id: String, delta: Int): List<Task> {
        if (!canMove(tasks, id, delta)) return tasks
        val task = tasks.first { it.id == id }
        val shown = shownInList(tasks, task.listId).toMutableList()
        val at = shown.indexOfFirst { it.id == id }
        shown.add(at + delta, shown.removeAt(at))
        val order = shown.withIndex().associate { (i, t) -> t.id to i }
        return tasks.map { t -> order[t.id]?.let { t.copy(manualOrder = it) } ?: t }
    }

    fun moveToList(tasks: List<Task>, ids: Set<String>, listId: String?): List<Task> =
        tasks.map { t -> if (t.id in ids && t.isOpen && t.listId != listId) t.copy(listId = listId, manualOrder = null) else t }

    fun planFor(tasks: List<Task>, ids: Set<String>, day: LocalDate?): List<Task> =
        tasks.map { t -> if (t.id in ids && t.isOpen) t.copy(planned = day, plannedTime = if (day == null) null else t.plannedTime) else t }

    fun archive(tasks: List<Task>, ids: Set<String>): Pair<List<Task>, Set<String>> {
        val done = tasks.filter { it.id in ids && TaskRules.canArchive(it) }.map { it.id }.toSet()
        return tasks.map { if (it.id in done) TaskRules.archive(it) else it } to done
    }

    fun unarchive(tasks: List<Task>, ids: Set<String>): List<Task> =
        tasks.map { if (it.id in ids && it.state == TaskState.ARCHIVED) TaskRules.unarchive(it) else it }

    fun delete(tasks: List<Task>, ids: Set<String>, nowMillis: Long): Pair<List<Task>, Set<String>> {
        val done = tasks.filter { it.id in ids && it.isOpen && !it.ownedElsewhere }.map { it.id }.toSet()
        return tasks.map { if (it.id in done) TaskRules.delete(it, nowMillis) else it } to done
    }

    fun restore(tasks: List<Task>, ids: Set<String>, nowMillis: Long): List<Task> =
        tasks.map { if (it.id in ids && TaskRules.canRestore(it, nowMillis)) TaskRules.restore(it, nowMillis) else it }
}
