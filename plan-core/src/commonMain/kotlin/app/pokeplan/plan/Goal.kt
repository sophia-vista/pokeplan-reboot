package app.pokeplan.plan

import kotlinx.serialization.Serializable

/*
 * PLAN has no goals since 0.384.0 (owner, 22 December 2026; `MODULES/PLAN.md` 9). These classes only read what an older save holds,
 * so a backup keeps it, and [GoalExport] copies it into a note once.
 */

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

/** A finished goal is told apart by `completedAtMillis`, not here. */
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

    /** Every saved goal as plain note text: its title, date and steps, ticked when done. */
    fun noteBody(goals: List<Goal>): String = goals.joinToString("\n\n") { g ->
        buildList {
            add("## " + g.title)
            g.targetDate?.let { add("Target: $it") }
            g.milestones.forEach { add((if (it.isDone) "- [x] " else "- [ ] ") + it.title) }
        }.joinToString("\n")
    }
}
