package app.pokeplan.plan

import kotlinx.serialization.Serializable

@Serializable
data class TaskList(
    val id: String,
    val name: String,
    val color: Long = COLORS.first(),
    val icon: String = ICONS.first(),
    val archived: Boolean = false,
    val kind: ListKind = ListKind.TASKS,
    val template: List<String> = emptyList(),
    val reset: ChecklistReset = ChecklistReset.NEVER,
    val resetOn: kotlinx.datetime.LocalDate? = null,
    /** Null for a plain list; a project is a Tasks list with a status, a start and an optional target day (PLAN 3.5). */
    val project: ProjectStatus? = null,
    val projectStart: kotlinx.datetime.LocalDate? = null,
    val projectTarget: kotlinx.datetime.LocalDate? = null,
) {
    val isProject: Boolean get() = project != null && kind == ListKind.TASKS

    companion object {
        val COLORS: List<Long> = listOf(0xFFE5484DL, 0xFF3B82F6L, 0xFF22A06BL, 0xFFF59E0BL, 0xFF0D9488L, 0xFF8B5CF6L, 0xFFEC4899L, 0xFF64748BL)

        val ICONS: List<String> = listOf(
            "poke-ball", "great-ball", "premier-ball", "master-ball", "timer-ball", "friend-ball", "journal", "oaks-letter",
            "seal-bag", "town-map", "storage-key", "star-piece", "sweet-apple", "leftovers", "masterpiece-teacup", "gb-sounds",
        )

        const val MAX_NAME = 40
    }
}

@Serializable
enum class ListKind(val label: String, val hint: String) {
    TASKS("Tasks", "dated work"),
    CHECKLIST("Checklist", "tick off, then reset"),
    TRACKER("Tracker", "a long-running count"),
}

@Serializable
enum class ChecklistReset(val label: String) { NEVER("Never"), DAILY("Every day"), WEEKLY("Every week") }

@Serializable
enum class ProjectStatus(val label: String) { ACTIVE("Active"), ON_HOLD("On hold"), COMPLETED("Completed") }

/** A project's progress comes only from its own tasks; archived, deleted and won't-do tasks are not unfinished work (PLAN 9). */
object ProjectProgress {
    fun of(listId: String, tasks: List<Task>): Pair<Int, Int> {
        val own = tasks.filter { it.listId == listId && (it.state == TaskState.OPEN || it.state == TaskState.DONE) }
        return own.count { it.state == TaskState.DONE } to own.size
    }

    fun line(list: TaskList, tasks: List<Task>, day: (kotlinx.datetime.LocalDate) -> String): String {
        val (done, total) = of(list.id, tasks)
        val parts = mutableListOf("$done of $total done")
        list.project?.takeIf { it != ProjectStatus.ACTIVE }?.let { parts += it.label.lowercase() }
        list.projectTarget?.let { parts += "target ${day(it)}" }
        return list.name + ", " + parts.joinToString(", ")
    }
}
