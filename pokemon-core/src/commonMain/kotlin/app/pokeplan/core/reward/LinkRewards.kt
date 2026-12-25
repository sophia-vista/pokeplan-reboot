package app.pokeplan.core.reward

import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.life.LifeWeight
import app.pokeplan.core.pokemon.FriendshipRules
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.LinkBucket
import app.pokeplan.core.pokemon.LinkPerks
import app.pokeplan.core.pokemon.PartyIds
import kotlin.random.Random

fun RewardEngine.linkFill(state: PlayerState): Outcome = filled(state, state.linkLead, FriendshipRules.Source.TASK, PLAN_FILL_CANDIES, LifeWeight.DONE)

fun RewardEngine.safariVisit(state: PlayerState, e: SafariEvent, newPokemonId: String, rng: Random): Outcome? {
    val pool = SafariRules.pool(e.ref, e.spread)
    if (pool.isEmpty()) return null
    val known = state.caught + state.pokemon.map { it.speciesId }
    val weights = pool.map { if (it.speciesId !in known) UNCAUGHT_WEIGHT else 1.0 }
    var roll = rng.nextDouble() * weights.sum()
    var met = pool.last()
    for ((i, o) in pool.withIndex()) { roll -= weights[i]; if (roll < 0) { met = o; break } }
    val size = state.partyOf(PartyIds.LINK).size
    val p = Hatching.create(newPokemonId, HatchOption(met.speciesId, met.formIdentifier), size, e.nowMillis, 0, rng, SafariRules.SHINY_ROLLS).copy(partyId = PartyIds.LINK)
    val lead = state.linkLead?.id ?: p.id.takeIf { p.inParty }
    val (bag, overflow, newRewards) = newSpecies(known, p.speciesId, state.inventory)
    return Outcome(
        state.copy(pokemon = state.pokemon + p, linkLeadId = lead, inventory = bag, coins = state.coins + overflow, caught = known + p.speciesId),
        listOf(Reward.Hatched(p, fromTask = true)) + newRewards,
    )
}

fun RewardEngine.link(state: PlayerState, e: LinkEvent, rng: Random): Outcome {
    val rewards = mutableListOf<Reward>()
    var pokemon = state.pokemon
    val lead = state.linkLead
    val perks = LinkPerks.total(lead, state.partyOf(PartyIds.LINK), state.guardianOf(PartyIds.LINK), state.buddy)
    if (lead != null) {
        var grown = lead.gainFriendship(FriendshipRules.Source.FOLLOW_UP)
        val extra = perks[LinkBucket.FRIENDSHIP_GAIN] ?: 0.0
        if (extra > 0 && rng.nextDouble() * 100 < extra) grown = grown.gainFriendship(FriendshipRules.Source.FOLLOW_UP)
        pokemon = pokemon.map { if (it.id == lead.id) grown else it }
        if (grown.friendship > lead.friendship) rewards += Reward.Friendship(grown.friendship - lead.friendship)
    }
    val second = perks[LinkBucket.CANDY_FINDER] ?: 0.0
    val helped = if (second > 0 && rng.nextDouble() * 100 < second) 1 else 0
    val candies = LINK_CANDIES.getValue(e.kind) + helped
    val (bag, overflow) = state.inventory.addCapped(Items.RARE_CANDY, candies)
    rewards += Reward.Candies(CandyType.RARE, candies)
    return ModuleDrops.add(Outcome(state.copy(pokemon = pokemon, inventory = bag, coins = state.coins + overflow + MODULE_POKE, trainerPoints = state.trainerPoints + LifeWeight.of(e.kind).points), rewards + Reward.Coins(MODULE_POKE), helped), ModuleDrops.Module.LINK, rng)
}
