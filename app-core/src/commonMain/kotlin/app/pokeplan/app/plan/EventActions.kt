package app.pokeplan.app.plan

import app.pokeplan.kit.Names
import app.pokeplan.core.pokemon.CandyRules
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.reward.DropTable
import app.pokeplan.core.reward.Reward
import app.pokeplan.plan.EventCompanions
import app.pokeplan.plan.EventRepeat
import app.pokeplan.plan.PlanCalendar
import app.pokeplan.plan.PlanEvent
import app.pokeplan.plan.toEpochMillis
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import app.pokeplan.kit.newId
import app.pokeplan.app.GameStore
import app.pokeplan.app.log
import app.pokeplan.app.noted

fun GameStore.restoreEvents(events: List<PlanEvent>) = update { d ->
    val paid = d.events.associate { it.id to it.paid }
    d.copy(events = events.map { e -> e.copy(paid = e.paid + paid[e.id].orEmpty()) })
}

fun GameStore.applyEventChanges(replace: List<Pair<PlanEvent, PlanEvent>>, remove: List<PlanEvent>, add: List<PlanEvent> = emptyList()): Int {
    val current = data.events.associateBy { it.id }
    val replaced = replace.filter { (old, _) -> current[old.id] == old }
    val removed = remove.filter { current[it.id] == it }.map { it.id }.toSet()
    val added = add.filter { it.id !in current }
    if (replaced.isEmpty() && removed.isEmpty() && added.isEmpty()) return 0
    val next = replaced.associate { (old, new) -> old.id to new }
    val after = data.events.filterNot { it.id in removed }.map { next[it.id] ?: it } + added
    update { it.copy(events = restartCompanions(data.events, after)) }
    return replaced.size + removed.size + added.size
}

fun GameStore.newEventId(): String = newId()

fun GameStore.addEvent(
    title: String, day: LocalDate, start: LocalTime, minutes: Int = PlanEvent.DEFAULT_MINUTES, color: Long? = null,
    repeat: EventRepeat? = null,
): PlanEvent = PlanCalendar.timed(newId(), title, day, start, minutes, color, repeat).also { e -> update { it.copy(events = it.events + e) } }

fun GameStore.addAllDayEvent(title: String, first: LocalDate, last: LocalDate = first, color: Long? = null, repeat: EventRepeat? = null): PlanEvent =
    PlanCalendar.allDay(newId(), title, first, last, color, repeat).also { e -> update { it.copy(events = it.events + e) } }

fun GameStore.updateEvent(
    id: String, title: String? = null, day: LocalDate? = null, start: LocalTime? = null, minutes: Int? = null,
    lastDay: LocalDate? = null, color: Long? = null, allDay: Boolean? = null,
): String = editEvents { PlanCalendar.update(it, id, title, day, start, minutes, lastDay, color, allDay) }

fun GameStore.setEventDetails(id: String, description: String, location: String, reminderMinutes: Int?) = update { d ->
    val series = PlanEvent.seriesOf(id)
    d.copy(events = d.events.map { e ->
        if (e.id != series) e
        else e.copy(
            description = Names.tidy(description, PlanEvent.MAX_TEXT), location = Names.tidy(location, PlanEvent.MAX_TEXT),
            reminderMinutes = reminderMinutes?.takeIf { it in 0..PlanEvent.MAX_REMINDER_MINUTES },
        )
    })
}

fun GameStore.moveEvent(id: String, day: LocalDate, start: LocalTime): String = editEvents { PlanCalendar.move(it, id, day, start, ::newId) }

fun GameStore.deleteEvent(id: String) = update { d -> d.copy(events = PlanCalendar.delete(d.events, id)) }

fun GameStore.deleteOccurrence(id: String) = update { d -> d.copy(events = PlanCalendar.deleteOccurrence(d.events, id)) }

fun GameStore.repeatEvent(id: String, repeat: EventRepeat?): String = editEvents { PlanCalendar.repeat(it, id, repeat, ::newId) }

fun GameStore.endEventOn(id: String, until: LocalDate?) = update { d -> d.copy(events = PlanCalendar.endOn(d.events, id, until)) }

private fun GameStore.editEvents(edit: (List<PlanEvent>) -> PlanCalendar.Edit): String {
    val result = edit(data.events)
    val events = restartCompanions(data.events, result.events)
    if (events != data.events) update { it.copy(events = events) }
    return result.shownId
}

private fun GameStore.restartCompanions(before: List<PlanEvent>, after: List<PlanEvent>): List<PlanEvent> {
    val was = before.associateBy { it.id }
    return after.map { e ->
        val old = was[e.id]
        val moved = old == null || (old.day != e.day || old.start != e.start || old.minutes != e.minutes || old.allDay != e.allDay || old.repeat != e.repeat)
        if (e.companionId != null && moved) e.copy(companionSince = nowMillis) else e
    }
}

internal fun GameStore.settleEvents() {
    val due = EventCompanions.due(data.events, now) { it.toEpochMillis(zone) }
    if (due.isEmpty()) return
    update { d ->
        var next = d
        for (x in due) {
            next = next.copy(events = next.events.map { e -> if (e.id == x.eventId) e.copy(paid = e.paid + x.date) else e })
            val pokemon = next.player.pokemon.firstOrNull { it.id == x.companionId }
            if (!earns(LifeModule.PLAN) || pokemon == null || !pokemon.inParty || pokemon.partyId != PartyIds.PLAN || !pokemon.canFeed) continue
            val candies = x.candies
            val partner = next.player.pokemon.filter { it.inParty && !PartyIds.isPerson(it.partyId) }.maxOfOrNull { it.level }
            val grown = pokemon.gainXp(candies * CandyRules.XP_PER_CANDY, partner ?: pokemon.level)
            val rewards = mutableListOf<Reward>(Reward.Exp(candies * CandyRules.XP_PER_CANDY, pokemon.nickname))
            var inventory = next.player.inventory
            var coins = next.player.coins
            if (rng.nextDouble() * 100 < EventCompanions.ITEM_PERCENT) {
                val drop = DropTable.roll(rng)
                val (bag, extra) = inventory.addCapped(drop, 1)
                inventory = bag
                coins += extra
                rewards += Reward.ItemDrop(drop, 1)
            }
            val paid = next.copy(
                player = next.player.copy(pokemon = next.player.pokemon.map { if (it.id == pokemon.id) grown else it }, inventory = inventory, coins = coins),
            )
            next = noted(next, log("Event: ${x.title}", rewards, paid), "plan:event:${x.eventId}:${x.date}", "PLAN", x.eventId, "event", nowMillis)
        }
        next
    }
}

fun GameStore.setEventCompanion(id: String, pokemonId: String?) = update { d ->
    val series = PlanEvent.seriesOf(id)
    val valid = pokemonId == null || d.player.pokemon.any { it.id == pokemonId && it.inParty && it.partyId == PartyIds.PLAN }
    if (!valid) d else d.copy(events = d.events.map { e ->
        when {
            e.id != series || e.companionId == pokemonId -> e
            pokemonId == null -> e.copy(companionId = null, companionSince = 0L)
            else -> e.copy(companionId = pokemonId, companionSince = nowMillis)
        }
    })
}
