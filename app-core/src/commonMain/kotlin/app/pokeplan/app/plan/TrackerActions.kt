package app.pokeplan.app.plan

import app.pokeplan.plan.Countdown
import app.pokeplan.plan.Tracker
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.app.life.LifeLedger
import kotlinx.datetime.LocalDate
import app.pokeplan.kit.newId
import app.pokeplan.app.GameStore.Companion.GIFTS_KEPT
import app.pokeplan.app.GameStore
import app.pokeplan.app.special.SpecialFinds
import app.pokeplan.app.AppData

fun GameStore.saveTracker(next: Tracker, titles: Map<LocalDate, List<String>> = emptyMap()) = update { d ->
    val old = d.trackers.firstOrNull { it.id == next.id }
    if (old == null) d.copy(trackers = d.trackers + next.copy(since = today), settings = d.settings.copy(monthTracker = next.id))
    else d.copy(trackers = d.trackers.map { if (it.id == next.id) old.changedTo(next, today, titles) else it })
}

fun GameStore.deleteTracker(id: String) = update { d ->
    d.copy(trackers = d.trackers.filterNot { it.id == id }, settings = d.settings.copy(monthTracker = d.settings.monthTracker?.takeIf { it != id }))
}

fun GameStore.restoreTracker(tracker: Tracker, shownOnMonth: Boolean) = update { d ->
    if (d.trackers.any { it.id == tracker.id }) d
    else d.copy(trackers = d.trackers + tracker, settings = if (shownOnMonth) d.settings.copy(monthTracker = tracker.id) else d.settings)
}

fun GameStore.setTracked(trackerId: String, from: LocalDate, to: LocalDate, stateId: String?) = update { d ->
    d.copy(trackers = d.trackers.map { if (it.id == trackerId) it.setDays(from, maxOf(from, to), stateId) else it })
}

fun GameStore.markPlaced(trackerId: String, day: LocalDate, stateId: String) = update { d ->
    d.copy(trackers = d.trackers.map { if (it.id == trackerId && day >= it.since) it.copy(placed = it.placed + (day to stateId)) else it })
}

fun GameStore.saveCountdown(id: String?, title: String, date: LocalDate, everyMonths: Int, remindDays: Int?, since: Boolean, onWidget: Boolean? = null) {
    if (title.isBlank()) return
    val saved = Countdown(id ?: newId(), title.trim(), date, everyMonths.takeUnless { since } ?: 0, remindDays.takeUnless { since }, since)
    update { d ->
        val widget = when (onWidget) {
            true -> saved.id
            false -> d.settings.widgetCountdown.takeIf { it != saved.id }
            null -> d.settings.widgetCountdown
        }
        d.copy(dayCounts = if (id == null) d.dayCounts + saved else d.dayCounts.map { if (it.id == id) saved else it }, settings = d.settings.copy(widgetCountdown = widget))
    }
}

fun GameStore.followNotes(notes: List<app.pokeplan.plan.notes.Note>) {
    val old = data.dayCounts.associateBy { it.id }
    val wanted = app.pokeplan.plan.notes.NoteCountdowns.of(notes).map { it.copy(remindDays = old[it.id]?.remindDays) }
    val next = data.dayCounts.filterNot { it.id.startsWith(app.pokeplan.plan.notes.NoteCountdowns.PREFIX) } + wanted
    if (next.toSet() != data.dayCounts.toSet()) update { it.copy(dayCounts = next) }
}

fun GameStore.deleteCountdown(id: String) = update { d -> d.copy(dayCounts = d.dayCounts.filterNot { it.id == id }) }

fun GameStore.restoreCountdown(countdown: Countdown) = update { d -> if (d.dayCounts.any { it.id == countdown.id }) d else d.copy(dayCounts = d.dayCounts + countdown) }

internal fun GameStore.settleGifts() {
    val day = streakDay
    val checked = giftCheck
    if (checked != null && checked.first === data.events && checked.second == day && countsChecked === data.dayCounts) return
    fun sorted(d: AppData): Pair<Set<String>, List<String>> {
        val oneOff = d.events.filter { it.repeat == null }.map { it.id to it.day } +
            d.dayCounts.filter { it.everyMonths == 0 && !it.since }.map { it.id to it.date }
        val open = oneOff.filter { it.first !in d.giftsGiven }
        val ahead = open.filter { it.second > day }.map { it.first }
        val reached = open.filter { it.second <= day && it.first in d.countdowns }.map { it.first }
        return ahead.toSet() to reached
    }
    if (sorted(data).first != data.countdowns) update { d ->
        val (countdowns, reached) = sorted(d)
        val next = d.copy(countdowns = countdowns, giftsGiven = (d.giftsGiven + reached).takeLast(GIFTS_KEPT))
        if (reached.isEmpty() || !earns(LifeModule.PLAN)) return@update next
        val gifted = SpecialFinds.points(SpecialFinds.points(next, SpecialFinds.FUTURE, reached.size, rng), SpecialFinds.GIFT, reached.size, rng)
        LifeLedger.advance(gifted, PokemonMethod.MYSTERY_GIFT, reached.size, nowMillis, rng) { newId() }
    }
    giftCheck = data.events to day
    countsChecked = data.dayCounts
}
