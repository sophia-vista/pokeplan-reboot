package app.pokeplan.app.plan

import app.pokeplan.core.dex.Egg
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.Perks
import app.pokeplan.core.reward.EffortEvent
import app.pokeplan.core.reward.Outcome
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.LifeWeight
import app.pokeplan.app.special.SpecialFinds
import app.pokeplan.app.life.LifeEvent
import app.pokeplan.app.life.LifeLedger
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.plan.FailReason
import app.pokeplan.plan.FocusEvent
import app.pokeplan.plan.FocusRecord
import app.pokeplan.plan.FocusRules
import app.pokeplan.plan.FocusSession
import app.pokeplan.plan.Phase
import app.pokeplan.plan.Streaks
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.toLocalDateTime
import app.pokeplan.kit.newId
import app.pokeplan.app.GameStore
import app.pokeplan.app.Counters
import app.pokeplan.app.FocusEnd
import app.pokeplan.app.FocusResult
import app.pokeplan.app.Origin
import app.pokeplan.core.reward.effort
import app.pokeplan.core.reward.cutShort
import app.pokeplan.app.log
import app.pokeplan.app.noted

fun GameStore.startFocus(minutes: Int, deepFocus: Boolean, taskId: String? = null, lure: PokemonType? = null, countUp: Boolean = false): FocusSession {
    data.focus?.let { return it }
    val session = FocusRules.start(
        id = newId(), durationMinutes = minutes, nowMillis = nowMillis, deepFocus = deepFocus, region = data.settings.region.open,
        leadIdAtStart = data.player.planLead?.id, taskId = taskId, lure = lure, emergencyPausesUsedToday = emergencyPausesToday(), countUp = countUp,
    )
    update { d -> d.copy(focus = session, focusBreakEndsAt = null) }
    return session
}

private fun GameStore.emergencyPausesToday(): Int = if (data.emergencyPausesDay == streakDay) data.emergencyPausesUsed else 0

fun GameStore.focusEvent(event: FocusEvent): FocusResult? {
    val session = data.focus ?: return null
    val next = session.apply(event, nowMillis)
    if (next != session) update { it.copy(focus = next) }
    return settleFocus()
}

fun GameStore.tickFocus(): FocusResult? {
    val session = data.focus ?: return null
    val next = session.tick(nowMillis)
    if (next != session) update { it.copy(focus = next) }
    return settleFocus()
}

private fun GameStore.settleFocus(): FocusResult? {
    val session = data.focus ?: return null
    val used = session.emergencyPausesUsed
    val startedToday = Streaks.streakDay(session.startedAtMillis.toLocalDateTime(zone)) == streakDay
    if (startedToday && used > emergencyPausesToday()) update { it.copy(emergencyPausesDay = streakDay, emergencyPausesUsed = used) }
    return when (val phase = session.phase) {
        is Phase.Completed -> {
            val minutes = (session.durationMillis / 60_000L).toInt()
            val doneAt = phase.at
            val doneDay = Streaks.streakDay(doneAt.toLocalDateTime(zone)).toEpochDays()
            val event: EffortEvent = session.toEffortEvent(newId(), nowMillis, doneDay.toLong()).let { it.copy(region = it.region.open) }
            val player = data.player
            val earns = earns(LifeModule.PLAN)
            val outcome = if (earns) RewardEngine.effort(player.atStartOf(session), event, rng) else Outcome(player.atStartOf(session), emptyList())
            update { d ->
                val lived = if (!earns) d else LifeLedger.lived(d, LifeEvent("plan:focus:${event.newPokemonId}", LifeModule.PLAN, "focus", if (session.deepFocus) LifeWeight.RARE else LifeWeight.DONE, doneAt), zone)
                SpecialFinds.found(noted(d, log("Focus: $minutes min", outcome.rewards, lived.copy(
                    player = outcome.state.copy(planLeadId = d.player.planLeadId), focus = null, lastFocusEnd = FocusEnd(doneAt, true, minutes = minutes, plannedMinutes = minutes, taskId = session.taskId, deepFocus = session.deepFocus),
                    focusHistory = d.focusHistory + session.record(minutes, completed = true),
                    tasks = d.tasks.map { if (it.id == session.taskId) it.copy(focusedMinutes = it.focusedMinutes + minutes) else it },
                ), origin = Origin(Origin.How.FOCUS_EGG, event.region)), "plan:focus:${event.newPokemonId}", "PLAN", event.newPokemonId, "focus", doneAt), LifeModule.PLAN, outcome.rewards.count { it is Reward.Hatched }, rng)
            }
            FocusResult.Hatched(outcome.rewards)
        }
        is Phase.Failed -> {
            val minutes = (session.focusedMillis(phase.at) / 60_000L).toInt()
            magicGuard(session, phase.reason, minutes)?.let { return it }
            val outcome = if (earns(LifeModule.PLAN)) RewardEngine.cutShort(data.player.atStartOf(session), minutes) else null
            val candies = outcome?.rewards?.filterIsInstance<Reward.Candies>()?.sumOf { it.amount } ?: 0
            update { d ->
                val ended = d.copy(
                    focus = null, lastFocusEnd = FocusEnd(nowMillis, false, phase.reason, minutes = minutes, plannedMinutes = if (session.countUp) minutes else (session.durationMillis / 60_000L).toInt(), taskId = session.taskId, deepFocus = session.deepFocus, candies = candies),
                    focusHistory = d.focusHistory + session.record(minutes, completed = false),
                )
                if (candies == 0 || outcome == null) ended
                else log("Focus cut short: $minutes min", outcome.rewards, ended.copy(player = outcome.state.copy(planLeadId = d.player.planLeadId)), seen = true)
            }
            FocusResult.Failed(phase.reason)
        }
        else -> null
    }
}

private fun GameStore.magicGuard(session: FocusSession, reason: FailReason, minutes: Int): FocusResult? {
    val player = data.player.atStartOf(session)
    if (!earns(LifeModule.PLAN) || minutes < Egg.MIN_MINUTES || Counters.MAGIC_GUARD.isSet(data.counters, weekStart)) return null
    if (!Perks.total(player.planLead, player.party, guardians = listOfNotNull(player.guardianOf(PartyIds.PLAN)), companion = player.buddy).keepsFailedEgg) return null
    val event = EffortEvent(minutes, false, session.region.open, session.lure, epochDay, newId(), nowMillis)
    val outcome = RewardEngine.effort(player, event, rng)
    update { d ->
        SpecialFinds.found(noted(d, log("Magic Guard: $minutes min", outcome.rewards, d.copy(
            player = outcome.state.copy(planLeadId = d.player.planLeadId), focus = null,
            lastFocusEnd = FocusEnd(nowMillis, true, reason, guarded = true, minutes = minutes, plannedMinutes = (session.durationMillis / 60_000L).toInt(), taskId = session.taskId, deepFocus = session.deepFocus),
            focusHistory = d.focusHistory + session.record(minutes, completed = false),
            counters = Counters.MAGIC_GUARD.set(d.counters, weekStart, 1),
        ), origin = Origin(Origin.How.FOCUS_EGG, event.region)), "plan:focus:${event.newPokemonId}", "PLAN", event.newPokemonId, "magic-guard", nowMillis), LifeModule.PLAN, outcome.rewards.count { it is Reward.Hatched }, rng)
    }
    return FocusResult.Hatched(outcome.rewards)
}

private fun app.pokeplan.core.reward.PlayerState.atStartOf(session: FocusSession) =
    if (session.leadIdAtStart != null && party.any { it.id == session.leadIdAtStart }) copy(planLeadId = session.leadIdAtStart) else this

private fun FocusSession.record(minutes: Int, completed: Boolean) = FocusRecord(startedAtMillis, minutes, completed, taskId, deepFocus)

fun GameStore.dismissFocusEnd() = update { it.copy(lastFocusEnd = null) }

fun GameStore.startFocusBreak() = update { it.copy(lastFocusEnd = null, focusBreakEndsAt = nowMillis + FocusRules.BREAK_MILLIS) }

fun GameStore.endFocusBreak() = update { d -> if (d.focusBreakEndsAt == null) d else d.copy(focusBreakEndsAt = null) }
