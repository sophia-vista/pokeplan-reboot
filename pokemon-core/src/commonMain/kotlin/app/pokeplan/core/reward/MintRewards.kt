package app.pokeplan.core.reward

import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.Region
import app.pokeplan.core.dex.Rarity
import app.pokeplan.core.life.LifeWeight
import app.pokeplan.core.pokemon.FriendshipRules
import app.pokeplan.core.pokemon.Hatching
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
    return ModuleDrops.add(Outcome(state.copy(pokemon = pokemon, inventory = bag, coins = state.coins + overflow + MODULE_POKE, trainerPoints = state.trainerPoints + LifeWeight.of(e.kind).points), rewards + Reward.Coins(MODULE_POKE), helped), ModuleDrops.Module.MINT, rng, if (e.kind == MintKind.REVIEW) Items.NATURE_MINT else null)
}

fun RewardEngine.mintOutbreak(state: PlayerState, e: MintEvent, id: String, rng: Random): Outbreak? {
    val table = MINT_OUTBREAK_RARITY[e.kind] ?: return null
    val known = state.caught + state.pokemon.map { it.speciesId }
    val chosen = LinkedHashMap<Int, OutbreakOption>()
    var tries = 0
    while (chosen.size < OUTBREAK_OPTIONS && tries++ < 60) {
        var pick = rng.nextInt(100)
        var rarity = table.last().first
        for ((r, percent) in table) { if (pick < percent) { rarity = r; break }; pick -= percent }
        while (rarity.ordinal > 0 && HatchRules.pool(Region.MINT, rarity).isEmpty()) rarity = Rarity.entries[rarity.ordinal - 1]
        val option = HatchRules.rollWeighted(Region.MINT, rarity, rng) { o -> if (o.speciesId !in known) UNCAUGHT_WEIGHT else 1.0 }
        if (option.speciesId !in chosen) chosen[option.speciesId] = OutbreakOption(option.speciesId, option.formIdentifier)
    }
    if (chosen.isEmpty()) return null
    val rolls = MINT_OUTBREAK_ROLLS[e.kind] ?: 1
    return Outbreak(id, Region.MINT, chosen.values.toList(), rolls, e.nowMillis)
}

fun RewardEngine.claimMintOutbreak(state: PlayerState, outbreak: Outbreak, speciesId: Int, newPokemonId: String, nowMillis: Long, rng: Random): Outcome? {
    val option = outbreak.options.firstOrNull { it.speciesId == speciesId } ?: return null
    val known = state.caught + state.pokemon.map { it.speciesId }
    val size = state.partyOf(PartyIds.MINT).size
    val p = Hatching.create(newPokemonId, HatchOption(option.speciesId, option.formIdentifier), size, nowMillis, 0, rng, outbreak.shinyRolls.toDouble()).copy(partyId = PartyIds.MINT)
    val lead = state.mintLead?.id ?: p.id.takeIf { p.inParty }
    val (bag, overflow, newRewards) = newSpecies(known, p.speciesId, state.inventory)
    return Outcome(
        state.copy(pokemon = state.pokemon + p, mintLeadId = lead, inventory = bag, coins = state.coins + overflow, caught = known + p.speciesId),
        listOf(Reward.Hatched(p, fromTask = true)) + newRewards,
    )
}
