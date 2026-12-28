package app.pokeplan.app.plan

import app.pokeplan.app.GameStore
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.kit.Periods
import app.pokeplan.plan.PlanInsights
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

data class LookBackWeek(val plan: PlanInsights.WeekLook, val events: Int, val joined: List<OwnedPokemon>)

private fun GameStore.dayOf(millis: Long): LocalDate = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date

fun GameStore.lookBackWeek(back: Int): LookBackWeek {
    val plan = PlanInsights.week(data.tasks, data.focusHistory, Periods.weekStartOf(today, firstDayOfWeek).minus(DatePeriod(days = 7 * back)), zone)
    return LookBackWeek(
        plan,
        data.events.flatMap { it.occurrences(plan.days.first(), minOf(plan.days.last(), today)) }.size,
        data.player.pokemon.filter { dayOf(it.caughtAtMillis) in plan.days }.sortedByDescending { it.caughtAtMillis },
    )
}

fun GameStore.weeksToLookBack(): Int {
    val first = listOfNotNull(
        data.tasks.mapNotNull { it.completedAtMillis }.minOrNull(),
        data.focusHistory.minOfOrNull { it.startedAtMillis },
        data.player.pokemon.minOfOrNull { it.caughtAtMillis },
    ).filter { it > 0 }.minOrNull() ?: return 0
    val weeks = Periods.weekStartOf(dayOf(first), firstDayOfWeek).daysUntil(Periods.weekStartOf(today, firstDayOfWeek)) / 7
    return weeks.coerceAtLeast(0)
}
