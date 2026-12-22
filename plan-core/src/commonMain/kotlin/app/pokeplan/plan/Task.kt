package app.pokeplan.plan

import kotlinx.serialization.Serializable
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

enum class Rank(val letter: Char, val tier: Int) {
    E('E', 1),
    D('D', 2),
    C('C', 3),
    B('B', 4),
    A('A', 5);

    companion object {
        fun fromLetter(c: Char): Rank? = entries.firstOrNull { it.letter == c.uppercaseChar() }
    }
}

enum class TaskState { OPEN, DONE, WONT_DO, DELETED, ARCHIVED }

@Serializable
enum class LinkKind(val ownsCompletion: Boolean) {
    HOME_CHORE(ownsCompletion = true),
    LINK_FOLLOW_UP(ownsCompletion = false),
}

@Serializable
data class TaskLink(val kind: LinkKind, val ref: String, val occurrence: String = "")

@Serializable
data class Subtask(
    val id: String,
    val title: String,
    val done: Boolean = false,
    val createdAtMillis: Long,
    val paid: Boolean = false,
)

@Serializable
data class Task(
    val id: String,
    val title: String,
    val notes: String = "",
    val rank: Rank = Rank.C,
    val listId: String? = null,
    val planned: LocalDate? = null,
    val plannedTime: LocalTime? = null,
    val due: LocalDateTime? = null,
    val estimateMinutes: Int? = null,
    val seriesId: String? = null,
    val tutorial: Boolean = false,
    val evening: Boolean = false,
    val icon: String? = null,
    val subtasks: List<Subtask> = emptyList(),
    val state: TaskState = TaskState.OPEN,
    val createdAtMillis: Long,
    val completedAtMillis: Long? = null,
    val deletedAtMillis: Long? = null,
    val focusedMinutes: Int = 0,
    val paid: Boolean = false,
    val reminders: List<ReminderOffset> = emptyList(),
    val link: TaskLink? = null,
    val nudge: LocalDateTime? = null,
    /** Place in its list when the player has ordered it by hand (smaller first); null until then (PLAN.md 4.8). */
    val manualOrder: Int? = null,
    /** Set when the task is ticked, from the one choice in Plan settings; on an open task it means nothing. */
    val reward: app.pokeplan.core.reward.RewardFocus = app.pokeplan.core.reward.RewardFocus.EXP,
) {
    init {
        require(title.isNotBlank()) { "a task needs a title" }
        require(estimateMinutes == null || estimateMinutes > 0) { "estimate must be positive" }
        require(reminders.size <= Reminders.MAX_PER_TASK) { "at most ${Reminders.MAX_PER_TASK} reminders per task" }
    }

    val isOpen: Boolean get() = state == TaskState.OPEN

    val ownedElsewhere: Boolean get() = link?.kind?.ownsCompletion == true
}
