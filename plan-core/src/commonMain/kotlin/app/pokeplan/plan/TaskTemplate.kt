package app.pokeplan.plan

import app.pokeplan.kit.Names
import app.pokeplan.core.reward.RewardFocus
import kotlinx.serialization.Serializable

@Serializable
data class TaskTemplate(
    val id: String,
    val name: String,
    val title: String,
    val notes: String = "",
    val rank: Rank = Rank.C,
    val listId: String? = null,
    val estimateMinutes: Int? = null,
    val steps: List<String> = emptyList(),
    val reward: RewardFocus = RewardFocus.EXP,
) {
    init {
        require(name.isNotBlank()) { "a template needs a name" }
        require(title.isNotBlank()) { "a template needs a task title" }
    }
}

object TaskTemplates {
    const val MAX = 30
    const val MAX_NAME = 40

    fun from(task: Task, id: String, name: String = task.title): TaskTemplate = TaskTemplate(
        id = id, name = Names.tidy(name, MAX_NAME).ifBlank { Names.tidy(task.title, MAX_NAME) }, title = task.title.trim(), notes = task.notes,
        rank = task.rank, listId = task.listId, estimateMinutes = task.estimateMinutes, steps = task.subtasks.map { it.title }, reward = task.reward,
    )

    fun saved(all: List<TaskTemplate>, template: TaskTemplate): List<TaskTemplate> {
        val same = all.indexOfFirst { it.name.equals(template.name, ignoreCase = true) }
        return when {
            same >= 0 -> all.toMutableList().also { it[same] = template.copy(id = all[same].id) }
            all.size >= MAX -> all
            else -> all + template
        }
    }
}
