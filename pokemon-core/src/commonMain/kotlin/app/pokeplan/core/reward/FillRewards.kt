package app.pokeplan.core.reward

import app.pokeplan.core.life.LifeWeight
import app.pokeplan.core.pokemon.FriendshipRules
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon

fun RewardEngine.planFill(state: PlayerState): Outcome = filled(state, state.planLead, FriendshipRules.Source.TASK, PLAN_FILL_CANDIES, LifeWeight.DONE)

internal fun RewardEngine.filled(state: PlayerState, lead: OwnedPokemon?, source: FriendshipRules.Source, candies: Int, weight: LifeWeight): Outcome {
    val grown = lead?.gainFriendship(source)
    val (bag, overflow) = state.inventory.addCapped(Items.RARE_CANDY, candies)
    val rewards = listOfNotNull(
        grown?.let { g -> Reward.Friendship(g.friendship - lead.friendship).takeIf { g.friendship > lead.friendship } },
        Reward.Candies(CandyType.RARE, candies),
        Reward.Coins(MODULE_POKE),
    )
    return Outcome(
        state.copy(
            pokemon = state.pokemon.map { if (grown != null && it.id == grown.id) grown else it }, inventory = bag,
            coins = state.coins + overflow + MODULE_POKE, trainerPoints = state.trainerPoints + weight.points,
        ),
        rewards,
    )
}

fun RewardEngine.kept(state: PlayerState): Outcome {
    val (bag, overflow) = state.inventory.addCapped(Items.RARE_CANDY, KEPT_CANDIES)
    return Outcome(state.copy(inventory = bag, coins = state.coins + overflow + KEPT_POKE, trainerPoints = state.trainerPoints + KEPT_POINTS), listOf(Reward.Candies(CandyType.RARE, KEPT_CANDIES), Reward.Coins(KEPT_POKE)))
}
