package app.pokeplan.plan

import app.pokeplan.kit.FillCard
import app.pokeplan.kit.FillChoice
import app.pokeplan.kit.FillEntry
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Quick fill cards for PLAN (REP-119): an open task planned or due in the next week with no time estimate. */
object PlanFill {
    const val MAX_CARDS = 20
    const val DAYS = 7
    val MINUTES = listOf(5, 15, 30, 60, 120)

    fun cards(tasks: List<Task>, today: LocalDate): List<FillCard> {
        val last = today.plus(DAYS, DateTimeUnit.DAY)
        return tasks
            .filter { it.isOpen && it.estimateMinutes == null && !it.tutorial }
            .filter { t -> (t.planned ?: t.due?.date)?.let { it <= last } == true }
            .sortedBy { it.planned ?: it.due?.date }
            .take(MAX_CARDS)
            .map { t ->
                FillCard(
                    id = "PLAN:${t.id}:estimate", module = "PLAN", title = t.title,
                    detail = (t.planned ?: t.due?.date)?.toString().orEmpty(),
                    question = "About how long will it take?",
                    entry = FillEntry.PICK, choices = MINUTES.map { FillChoice(it.toString(), minutesLabel(it)) },
                )
            }
    }

    fun minutesLabel(minutes: Int): String = if (minutes < 60) "$minutes min" else if (minutes % 60 == 0) "${minutes / 60} h" else "${minutes / 60} h ${minutes % 60} min"
}
