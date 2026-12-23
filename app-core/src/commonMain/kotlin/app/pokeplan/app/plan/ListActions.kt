package app.pokeplan.app.plan

import app.pokeplan.kit.Names
import app.pokeplan.plan.ChecklistReset
import app.pokeplan.plan.ListKind
import app.pokeplan.plan.TaskList
import app.pokeplan.plan.TaskState
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.minus
import app.pokeplan.kit.newId
import app.pokeplan.app.GameStore
import app.pokeplan.app.GameStore.Companion.MAX_TEMPLATE_ITEMS

fun GameStore.listNamed(name: String): TaskList? = activeLists.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

fun GameStore.addList(
    name: String, color: Long = TaskList.COLORS.first(), icon: String = TaskList.ICONS.first(),
    kind: ListKind = ListKind.TASKS, startFrom: String? = null,
): TaskList? {
    val clean = Names.tidy(name, TaskList.MAX_NAME).ifEmpty { return null }
    val items = startFrom?.let { id -> data.lists.firstOrNull { it.id == id }?.template }.orEmpty()
    val list = TaskList(
        newId(), clean, color, icon, kind = if (items.isEmpty()) kind else ListKind.CHECKLIST,
        template = items, resetOn = today,
    )
    update { it.copy(lists = it.lists + list) }
    items.forEach { addTask(it, listId = list.id) }
    return list
}

fun GameStore.saveTemplate(listId: String) = update { d ->
    val items = d.tasks.filter { it.listId == listId && it.state != TaskState.DELETED && it.state != TaskState.ARCHIVED }.sortedBy { it.createdAtMillis }.map { it.title }.take(MAX_TEMPLATE_ITEMS)
    d.copy(lists = d.lists.map { if (it.id == listId) it.copy(template = items) else it })
}

internal fun GameStore.resetChecklists() {
    val weekStart = data.settings.weekStart
    val due = data.lists.filter { l ->
        val last = l.resetOn ?: return@filter false
        l.kind == ListKind.CHECKLIST && when (l.reset) {
            ChecklistReset.NEVER -> false
            ChecklistReset.DAILY -> last < today
            ChecklistReset.WEEKLY -> last < today && (0..6).any { back -> today.minus(DatePeriod(days = back)).let { it > last && it.dayOfWeek == weekStart } }
        }
    }.map { it.id }.toSet()
    if (due.isEmpty()) return
    update { d ->
        d.copy(
            lists = d.lists.map { if (it.id in due) it.copy(resetOn = today) else it },
            tasks = d.tasks.map { t -> if (t.listId in due && t.state == TaskState.DONE) t.copy(state = TaskState.OPEN, completedAtMillis = null, subtasks = t.subtasks.map { it.copy(done = false) }) else t },
        )
    }
}

fun GameStore.updateList(list: TaskList) = update { d ->
    d.copy(lists = d.lists.map { if (it.id == list.id) list.copy(name = Names.tidy(list.name, TaskList.MAX_NAME).ifEmpty { it.name }) else it })
}

fun GameStore.deleteList(id: String) = update { d ->
    d.copy(lists = d.lists.filter { it.id != id }, tasks = d.tasks.map { if (it.listId == id) it.copy(listId = null) else it })
}

fun GameStore.restoreList(list: TaskList, taskIds: Set<String>) = update { d ->
    d.copy(lists = if (d.lists.any { it.id == list.id }) d.lists else d.lists + list, tasks = d.tasks.map { if (it.id in taskIds) it.copy(listId = list.id) else it })
}
