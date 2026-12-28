package app.pokeplan.core.reward

import app.pokeplan.core.life.LifeWeight
import app.pokeplan.core.pokemon.FriendshipRules
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.MintBucket
import app.pokeplan.core.pokemon.MintPerks
import app.pokeplan.core.pokemon.PartyIds
import kotlin.random.Random

fun RewardEngine.mint(state: PlayerState, e: MintEvent, rng: Random): Outcome {
    val rewards = mutableListOf<Reward>()
    var pokemon = state.pokemon
    val lead = state.mintLead
    val perks = MintPerks.total(lead, state.partyOf(PartyIds.MINT), state.guardianOf(PartyIds.MINT), state.buddy)
    if (lead != null) {
        var grown = lead.gainFriendship(FriendshipRules.Source.LEDGER)
        val extra = perks[MintBucket.FRIENDSHIP_GAIN] ?: 0.0
        if (extra > 0 && rng.nextDouble() * 100 < extra) grown = grown.gainFriendship(FriendshipRules.Source.LEDGER)
        pokemon = pokemon.map { if (it.id == lead.id) grown else it }
        if (grown.friendship > lead.friendship) rewards += Reward.Friendship(grown.friendship - lead.friendship)
    }
    val second = perks[MintBucket.CANDY_FINDER] ?: 0.0
    val helped = if (second > 0 && rng.nextDouble() * 100 < second) 1 else 0
    val candies = MINT_CANDIES.getValue(e.kind) + helped
    val (bag, overflow) = state.inventory.addCapped(Items.RARE_CANDY, candies)
    rewards += Reward.Candies(CandyType.RARE, candies)
    val poke = if (e.kind == MintKind.TARGET) RHYTHM_POKE else MODULE_POKE
    return ModuleDrops.add(Outcome(state.copy(pokemon = pokemon, inventory = bag, coins = state.coins + overflow + poke, trainerPoints = state.trainerPoints + LifeWeight.of(e.kind).points), rewards + Reward.Coins(poke), helped), ModuleDrops.Module.MINT, rng, if (e.kind == MintKind.REVIEW) Items.NATURE_MINT else null)
}
