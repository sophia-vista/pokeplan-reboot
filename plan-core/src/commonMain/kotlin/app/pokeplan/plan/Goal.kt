package app.pokeplan.plan

import kotlinx.serialization.Serializable

@Serializable
data class Milestone(
    val id: String,
    val title: String,
    val createdAtMillis: Long,
    val doneAtMillis: Long? = null,
    val rewarded: Boolean = false,
) {
    val isDone: Boolean get() = doneAtMillis != null
}

@Serializable
data class GoalPartyMember(val formId: Int, val level: Int, val shiny: Boolean = false)

@Serializable
enum class PlanGoalStatus { ACTIVE, ON_HOLD, ARCHIVED }

@Serializable
data class Goal(
    val id: String,
    val title: String,
    val targetDate: kotlinx.datetime.LocalDate? = null,
    val milestones: List<Milestone> = emptyList(),
    val linkedTaskIds: Set<String> = emptySet(),
    val linkedHabitIds: Set<String> = emptySet(),
    val listId: String? = null,
    val createdAtMillis: Long,
    val completedAtMillis: Long? = null,
    val bonusGiven: Boolean = false,
    val hallOfFameParty: List<GoalPartyMember> = emptyList(),
    val status: PlanGoalStatus = PlanGoalStatus.ACTIVE,
) {
    init {
        require(title.isNotBlank()) { "a goal needs a title" }
    }
}

object GoalExport {
    const val TITLE = "My old goals"

    fun noteBody(goals: List<Goal>): String = goals.joinToString("\n\n") { g ->
        buildList {
            add("## " + g.title)
            g.targetDate?.let { add("Target: $it") }
            g.milestones.forEach { add((if (it.isDone) "- [x] " else "- [ ] ") + it.title) }
        }.joinToString("\n")
    }
}
