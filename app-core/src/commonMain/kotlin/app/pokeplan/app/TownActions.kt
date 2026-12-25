package app.pokeplan.app

import app.pokeplan.core.pokemon.ApricornBall
import app.pokeplan.core.reward.PlayerState
import app.pokeplan.core.dex.Region
import app.pokeplan.core.reward.TownFinds
import app.pokeplan.core.reward.MintKind
import app.pokeplan.core.life.Encounter
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.Methods
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.app.life.LifeLedger
import app.pokeplan.app.life.ModuleLoops
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.kit.newId
import app.pokeplan.core.reward.tutorialEgg
import app.pokeplan.core.reward.claimOutbreak
import app.pokeplan.app.GameStore.Companion.MINT_SOURCES

fun GameStore.completeTutorial(id: String): List<Reward>? {
    fun due(d: AppData) = if (!d.onboarded || id in d.tutorials) null else TutorialEggs.eggFor(d, id)
    if (due(data) == null) return null
    return commit { d ->
        val egg = due(d) ?: return@commit d to null
        val outcome = RewardEngine.tutorialEgg(d.player, egg.region, egg.party, newId(), nowMillis, rng)
        log(egg.logPrefix + "first egg", outcome.rewards, d.copy(player = outcome.state, tutorials = d.tutorials + id), origin = Origin(egg.how, egg.region)) to outcome.rewards
    }
}

fun GameStore.firstRecordEgg(id: String, records: Int): List<Reward>? = if (records > 0) completeTutorial(id) else null

fun GameStore.encounters(module: LifeModule): List<Encounter> = LifeLedger.waiting(data, module).sortedBy { it.readyAtMillis }

fun GameStore.readyEncounters(): List<Encounter> = data.encounters.filter { it.isReady(nowMillis) }

fun GameStore.methodProgress(method: PokemonMethod): Int = LifeLedger.progress(data, method)

fun GameStore.meet(encounterId: String, speciesId: Int, ball: ApricornBall? = null): List<Reward>? {
    if (data.encounters.none { it.id == encounterId }) return null
    return commit { d ->
        val encounter = d.encounters.firstOrNull { it.id == encounterId }
        val id = newId()
        val outcome = encounter?.let { e -> Methods.claim(d.player, e, speciesId, id, nowMillis, rng)?.let { o -> o.copy(state = o.state.thrown(ball.takeIf { e.options.size > 1 }, id), rewards = o.rewards.thrown(ball.takeIf { e.options.size > 1 }, id)) } }
        if (encounter == null || outcome == null) return@commit d to null
        val method = encounter.method
        val loop = ModuleLoops.of(method.module)
        val met = d.copy(player = outcome.state, encounters = d.encounters.filterNot { it.id == encounterId })
        val next = LifeLedger.advance(met, method, 0, nowMillis, rng) { newId() }
        noted(d, log(loop.logPrefix + method.label, outcome.rewards, next, origin = Origin(ModuleLoops.originOf(method), method.module.region)), "${method.module.id}:encounter:$encounterId", method.module.id, encounterId, "encounter", nowMillis) to outcome.rewards
    }
}

fun GameStore.claimOutbreak(outbreakId: String, speciesId: Int, ball: ApricornBall? = null): List<Reward>? {
    if (data.outbreaks.none { it.id == outbreakId }) return null
    return commit { d ->
        val outbreak = d.outbreaks.firstOrNull { it.id == outbreakId }
        val id = newId()
        val outcome = outbreak?.let { o -> RewardEngine.claimOutbreak(d.player, o, speciesId, id, nowMillis, rng)?.let { r -> r.copy(state = r.state.thrown(ball, id), rewards = r.rewards.thrown(ball, id)) } }
        if (outcome == null) d to null
        else log(outbreakSource(outbreak.module), outcome.rewards, d.copy(player = outcome.state, outbreaks = d.outbreaks.filterNot { it.id == outbreakId }), origin = outbreak.module?.let { Origin(ModuleLoops.of(it).eggOrigin, it.region) }) to outcome.rewards
    }
}

fun GameStore.townFinds(): List<TownFinds.Find?> {
    val taken = Counters.TOWN_FINDS.get(data.counters, streakDay)
    return TownFinds.forDay(epochDay).mapIndexed { i, f -> f?.takeIf { taken and (1 shl i) == 0 } }
}

fun GameStore.collectTownFind(index: Int): Reward? {
    if (townFinds().getOrNull(index) == null) return null
    return commit { d ->
        val find = townFinds().getOrNull(index) ?: return@commit d to null
        val reward = if (find.isPoke) Reward.Poke(find.amount) else Reward.ItemDrop(find.itemId, find.amount)
        val taken = Counters.TOWN_FINDS.get(d.counters, streakDay)
        val counters = Counters.TOWN_FINDS.set(d.counters, streakDay, taken or (1 shl index))
        val player = if (find.isPoke) d.player.copy(coins = d.player.coins + find.amount) else {
            val (bag, over) = d.player.inventory.addCapped(find.itemId, find.amount)
            d.player.copy(inventory = bag, coins = d.player.coins + over)
        }
        noted(d, log("Town floor", listOf(reward), d.copy(counters = counters, player = player)), "town:find:$epochDay:$index", "WORLD", "town:$epochDay", "town-find", nowMillis) to reward
    }
}

private fun PlayerState.thrown(ball: ApricornBall?, id: String): PlayerState =
    if (ball == null || !inventory.has(ball.item)) this
    else copy(inventory = inventory.remove(ball.item), pokemon = pokemon.map { if (it.id == id) ball.caught(it) else it })

private fun List<Reward>.thrown(ball: ApricornBall?, id: String): List<Reward> =
    if (ball == null) this else map { if (it is Reward.Hatched && it.pokemon.id == id && it.pokemon.ball == null) it.copy(pokemon = ball.caught(it.pokemon)) else it }
