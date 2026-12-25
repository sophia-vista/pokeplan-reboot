package app.pokeplan.core.reward

import app.pokeplan.core.life.LifeWeight
import app.pokeplan.core.pokemon.FriendshipRules
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.BaseBucket
import app.pokeplan.core.pokemon.BasePerks
import app.pokeplan.core.pokemon.PartyIds
import kotlin.random.Random

fun RewardEngine.baseFill(state: PlayerState): Outcome = filled(state, state.baseLead, FriendshipRules.Source.HABITAT, BASE_FILL_CANDIES, LifeWeight.QUICK)

fun RewardEngine.base(state: PlayerState, e: BaseEvent, rng: Random): Outcome {
    val rewards = mutableListOf<Reward>()
    var pokemon = state.pokemon
    val lead = state.baseLead
    val perks = BasePerks.total(lead, state.partyOf(PartyIds.BASE), state.guardianOf(PartyIds.BASE), state.buddy)
    if (lead != null) {
        var grown = lead.gainFriendship(FriendshipRules.Source.HABITAT)
        val extra = perks[BaseBucket.FRIENDSHIP_GAIN] ?: 0.0
        if (extra > 0 && rng.nextDouble() * 100 < extra) grown = grown.gainFriendship(FriendshipRules.Source.HABITAT)
        pokemon = pokemon.map { if (it.id == lead.id) grown else it }
        if (grown.friendship > lead.friendship) rewards += Reward.Friendship(grown.friendship - lead.friendship)
    }
    val second = perks[BaseBucket.CANDY_FINDER] ?: 0.0
    val helped = if (second > 0 && rng.nextDouble() * 100 < second) 1 else 0
    val candies = HOME_CANDIES.getValue(e.kind) + helped
    val (bag, overflow) = state.inventory.addCapped(Items.RARE_CANDY, candies)
    rewards += Reward.Candies(CandyType.RARE, candies)
    return ModuleDrops.add(Outcome(state.copy(pokemon = pokemon, inventory = bag, coins = state.coins + overflow + MODULE_POKE, trainerPoints = state.trainerPoints + LifeWeight.of(e.kind).points), rewards + Reward.Coins(MODULE_POKE), helped), ModuleDrops.Module.BASE, rng)
}
