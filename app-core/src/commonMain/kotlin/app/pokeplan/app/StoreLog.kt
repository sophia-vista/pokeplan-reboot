package app.pokeplan.app

import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.reward.AchievementEvent
import app.pokeplan.core.reward.Outcome
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.LifeWeight
import app.pokeplan.app.life.LifeEvent
import app.pokeplan.app.life.LifeLedger
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.RewardFocus
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.kit.newId
import app.pokeplan.core.reward.achievement
import app.pokeplan.core.reward.care
import app.pokeplan.core.reward.lureMilestones
import app.pokeplan.app.GameStore.Companion.BASE_PLOTS_SOURCE
import app.pokeplan.app.GameStore.Companion.CARE_LOG_PREFIX
import app.pokeplan.app.GameStore.Companion.EVENT_MILLIS
import app.pokeplan.app.GameStore.Companion.MINI_QUEST_SOURCE
import app.pokeplan.app.GameStore.Companion.MODULE_LOG_PREFIXES
import app.pokeplan.app.GameStore.Companion.WORLD_SOURCE

internal fun GameStore.log(source: String, rewards: List<Reward>, d: AppData, seen: Boolean = false, origin: Origin? = null, help: String? = null): AppData {
    val marks = RewardEngine.lureMilestones(d.player)
    return RewardLog.add(d.copy(player = marks.state), nowMillis, source, rewards + marks.rewards, seen, origin, help)
}

internal fun GameStore.noted(before: AppData, after: AppData, id: String, module: String, ref: String, kind: String, at: Long, extraPoke: Int = 0): AppData =
    RewardLog.noted(before, after, id, module, ref, kind, at, extraPoke)

fun GameStore.markRewardsSeen() = update { d -> d.copy(rewardLog = d.rewardLog.map { it.copy(seen = true) }) }

fun GameStore.quietRewards(): List<RewardEntry> = data.rewardLog.filter { e -> !e.seen && (e.scenePlayed || e.source == WORLD_SOURCE || e.rewards.none { it is Reward.Hatched }) }

fun GameStore.markSeen(entries: List<RewardEntry>) = update { d -> d.copy(rewardLog = d.rewardLog.map { if (it in entries) it.copy(seen = true) else it }) }

fun GameStore.markScenePlayed(pokemonId: String) = update { d ->
    d.copy(rewardLog = d.rewardLog.map { e -> if (e.rewards.any { it is Reward.Hatched && it.pokemon.id == pokemonId }) e.copy(scenePlayed = true) else e })
}

internal fun GameStore.achieve(d: AppData, tier: Int, source: String, eventId: String, ref: String, onTime: Boolean = false, focusedOnIt: Boolean = false, picked: Boolean = false, focus: RewardFocus = RewardFocus.EXP, doneAtMillis: Long = nowMillis): AppData {
    val event = AchievementEvent(
        tier = tier, region = d.settings.region.open, onTime = onTime,
        focusedOnIt = focusedOnIt, picked = picked, newPokemonId = newId(), nowMillis = nowMillis, focus = focus,
    )
    val outcome = RewardEngine.achievement(d.player, event, rng)
    val lived = LifeLedger.lived(d.copy(player = outcome.state), LifeEvent(eventId, LifeModule.PLAN, "task", LifeWeight.ofTask(tier), doneAtMillis, ref), zone)
    return noted(d, log(source, outcome.rewards, lived, help = outcome.helpFrom(d.player.planLead)), eventId, "PLAN", ref, "task", nowMillis)
}

internal fun Outcome.helpFrom(lead: OwnedPokemon?): String? = if (helped > 0 && lead != null) "${lead.nickname} added $helped Exp. Candy" else null

fun GameStore.buddyEvent(care: Boolean = false): BuddyEventNow? = eventWhere { !care || it.startsWith(CARE_LOG_PREFIX) }

fun GameStore.moduleEvent(prefix: String?): BuddyEventNow? = eventWhere { source ->
    if (prefix != null) source.startsWith(prefix)
    else MODULE_LOG_PREFIXES.none { source.startsWith(it) } && source != WORLD_SOURCE && source != MINI_QUEST_SOURCE && source != BASE_PLOTS_SOURCE
}

private fun GameStore.eventWhere(counts: (String) -> Boolean): BuddyEventNow? {
    val recent = data.rewardLog.filter { nowMillis - it.atMillis < EVENT_MILLIS && counts(it.source) }
    val latest = recent.lastOrNull() ?: return null
    val hatches = recent.filter { it.source != WORLD_SOURCE }.flatMap { e -> e.rewards.filterIsInstance<Reward.Hatched>() }
    val event = when {
        hatches.any { it.pokemon.isShiny } -> BuddyEvent.SHINY
        hatches.isNotEmpty() -> BuddyEvent.HATCHED
        else -> BuddyEvent.DONE
    }
    return BuddyEventNow(event, latest.atMillis)
}
