package app.pokeplan.core.reward

import app.pokeplan.core.life.LifeWeight
import app.pokeplan.core.pokemon.FriendshipRules
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.CareBucket
import app.pokeplan.core.pokemon.CarePerks
import app.pokeplan.core.pokemon.PartyIds
import kotlin.random.Random

fun RewardEngine.care(state: PlayerState, e: CareEvent, rng: Random): Outcome {
    val rewards = mutableListOf<Reward>()
    var pokemon = state.pokemon
    val buddy = if (e.kind == CareKind.PLAY) state.pokemon.firstOrNull { it.id == e.pokemonId } ?: state.careLead else state.careLead
    val perks = CarePerks.total(state.careLead, state.partyOf(PartyIds.CARE), state.guardianOf(PartyIds.CARE), state.buddy)
    val source = when (e.kind) {
        CareKind.ROUTINE -> FriendshipRules.Source.ROUTINE
        CareKind.CALM_BREAK -> FriendshipRules.Source.CALM_BREAK
        CareKind.SKILL -> FriendshipRules.Source.SKILL
        CareKind.PLAY -> FriendshipRules.Source.PET
        CareKind.WEEKLY_RHYTHM -> null
    }
    if (buddy != null && source != null) {
        var grown = buddy.gainFriendship(source)
        val extra = perks[CareBucket.FRIENDSHIP_GAIN] ?: 0.0
        if (extra > 0 && rng.nextDouble() * 100 < extra) grown = grown.gainFriendship(source)
        pokemon = pokemon.map { if (it.id == buddy.id) grown else it }
        if (grown.friendship > buddy.friendship) rewards += Reward.Friendship(grown.friendship - buddy.friendship)
    }
    val berries = when (e.kind) {
        CareKind.ROUTINE, CareKind.PLAY -> 0
        CareKind.CALM_BREAK, CareKind.SKILL -> 1
        CareKind.WEEKLY_RHYTHM -> RHYTHM_BERRIES
    }
    var inventory = state.inventory
    var coins = state.coins
    val second = perks[CareBucket.BERRY_FINDER] ?: 0.0
    repeat(berries + if (berries > 0 && second > 0 && rng.nextDouble() * 100 < second) 1 else 0) {
        val berry = Items.randomBerry(rng)
        val (bag, extra) = inventory.addCapped(berry, 1)
        inventory = bag
        coins += extra
        rewards += Reward.ItemDrop(berry, 1)
    }
    val candies = CARE_CANDIES.getValue(e.kind)
    val (bag, overflow) = inventory.addCapped(Items.RARE_CANDY, candies)
    inventory = bag
    coins += overflow
    rewards += Reward.Candies(CandyType.RARE, candies)
    val poke = when (e.kind) { CareKind.PLAY -> 0; CareKind.WEEKLY_RHYTHM -> RHYTHM_POKE; else -> MODULE_POKE }
    coins += poke
    if (poke > 0) rewards += Reward.Coins(poke)
    val points = if (e.kind == CareKind.PLAY) PLAY_POINTS else LifeWeight.of(e.kind).points
    return ModuleDrops.add(Outcome(state.copy(pokemon = pokemon, inventory = inventory, coins = coins, trainerPoints = state.trainerPoints + points), rewards), ModuleDrops.Module.CARE, rng)
}
