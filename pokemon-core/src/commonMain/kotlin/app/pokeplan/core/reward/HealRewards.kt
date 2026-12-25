package app.pokeplan.core.reward

import app.pokeplan.core.life.LifeWeight
import app.pokeplan.core.pokemon.FriendshipRules
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.HealBucket
import app.pokeplan.core.pokemon.HealPerks
import app.pokeplan.core.pokemon.PartyIds
import kotlin.random.Random

fun RewardEngine.heal(state: PlayerState, e: HealEvent, rng: Random): Outcome {
    val rewards = mutableListOf<Reward>()
    var pokemon = state.pokemon
    val lead = state.healLead
    val perks = HealPerks.total(lead, state.partyOf(PartyIds.HEAL), state.guardianOf(PartyIds.HEAL), state.buddy)
    if (lead != null && (e.kind == HealKind.ACTIVITY || e.kind == HealKind.STEPS)) {
        var grown = lead.gainFriendship(FriendshipRules.Source.ACTIVITY)
        val extra = perks[HealBucket.FRIENDSHIP_GAIN] ?: 0.0
        if (extra > 0 && rng.nextDouble() * 100 < extra) grown = grown.gainFriendship(FriendshipRules.Source.ACTIVITY)
        pokemon = pokemon.map { if (it.id == lead.id) grown else it }
        if (grown.friendship > lead.friendship) rewards += Reward.Friendship(grown.friendship - lead.friendship)
    }
    var inventory = state.inventory
    var coins = state.coins
    if (e.kind == HealKind.ACTIVITY) {
        val second = perks[HealBucket.BERRY_FINDER] ?: 0.0
        repeat(1 + if (second > 0 && rng.nextDouble() * 100 < second) 1 else 0) {
            val berry = Items.randomBerry(rng)
            val (bag, extra) = inventory.addCapped(berry, 1)
            inventory = bag
            coins += extra
            rewards += Reward.ItemDrop(berry, 1)
        }
    }
    val candies = HEAL_CANDIES.getValue(e.kind)
    val (bag, overflow) = inventory.addCapped(Items.RARE_CANDY, candies)
    inventory = bag
    coins += overflow
    rewards += Reward.Candies(CandyType.RARE, candies)
    val poke = if (e.kind == HealKind.STEPS || e.kind == HealKind.IMPORT) 0 else MODULE_POKE
    coins += poke
    if (poke > 0) rewards += Reward.Coins(poke)
    val paid = Outcome(state.copy(pokemon = pokemon, inventory = inventory, coins = coins, trainerPoints = state.trainerPoints + LifeWeight.of(e.kind).points), rewards)
    return if (e.kind == HealKind.STEPS || e.kind == HealKind.IMPORT) paid else ModuleDrops.add(paid, ModuleDrops.Module.HEAL, rng)
}
