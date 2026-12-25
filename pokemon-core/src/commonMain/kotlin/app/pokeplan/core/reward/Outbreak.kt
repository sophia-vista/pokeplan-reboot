package app.pokeplan.core.reward

import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.Rarity
import app.pokeplan.core.dex.Region
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.pokemon.CollectionNeeds
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.PerkBucket
import app.pokeplan.core.pokemon.PerkContext
import app.pokeplan.core.pokemon.Perks
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
data class Outbreak(
    val id: String,
    val region: Region,
    val options: List<OutbreakOption>,
    val shinyRolls: Int,
    val atMillis: Long,
) {
    val module: LifeModule? get() = LifeModule.entries.firstOrNull { it.region == region }
}

enum class OutbreakTier(val rarity: List<Pair<Rarity, Int>>, val shinyRolls: Int) {
    GOOD(listOf(Rarity.UNCOMMON to 60, Rarity.RARE to 30, Rarity.SUPER_RARE to 10), 2),
    GREAT(listOf(Rarity.RARE to 70, Rarity.SUPER_RARE to 30), 3),
}

@Serializable
data class OutbreakOption(val speciesId: Int, val formIdentifier: String)

fun RewardEngine.outbreak(state: PlayerState, module: LifeModule, tier: OutbreakTier, id: String, nowMillis: Long, rng: Random): Outbreak? {
    val options = outbreakOptions(state.needs(), module.region, tier, rng)
    if (options.isEmpty()) return null
    return Outbreak(id, module.region, options, tier.shinyRolls, nowMillis)
}

fun RewardEngine.outbreakOptions(needs: CollectionNeeds, region: Region, tier: OutbreakTier, rng: Random): List<OutbreakOption> {
    val chosen = LinkedHashMap<Int, OutbreakOption>()
    var tries = 0
    while (chosen.size < OUTBREAK_OPTIONS && tries++ < 60) {
        var pick = rng.nextInt(100)
        var rarity = tier.rarity.last().first
        for ((r, percent) in tier.rarity) { if (pick < percent) { rarity = r; break }; pick -= percent }
        while (rarity.ordinal > 0 && HatchRules.pool(region, rarity).isEmpty()) rarity = Rarity.entries[rarity.ordinal - 1]
        val option = HatchRules.roll(region, rarity, rng, needs)
        if (option.speciesId !in chosen) chosen[option.speciesId] = OutbreakOption(option.speciesId, option.formIdentifier)
    }
    return chosen.values.toList()
}

fun RewardEngine.outbreakShinyMultiplier(state: PlayerState, partyId: String): Double {
    val lead = state.lead(partyId)
    return Perks.total(lead, state.partyOf(partyId), PerkContext(megaActive = lead != null && Perks.megaReady(lead)), listOfNotNull(state.guardianOf(partyId)), state.buddy)
        .multiplier(PerkBucket.SHINY_HUNTER)
}

fun RewardEngine.claimOutbreak(state: PlayerState, outbreak: Outbreak, speciesId: Int, newPokemonId: String, nowMillis: Long, rng: Random): Outcome? {
    val option = outbreak.options.firstOrNull { it.speciesId == speciesId } ?: return null
    val module = outbreak.module ?: return null
    val partyId = module.partyId
    val known = state.caught + state.pokemon.map { it.speciesId }
    val size = state.partyOf(partyId).size
    val shiny = outbreak.shinyRolls * outbreakShinyMultiplier(state, partyId)
    val p = Hatching.create(newPokemonId, HatchOption(option.speciesId, option.formIdentifier), size, nowMillis, 0, rng, shiny, state.needs()).copy(partyId = partyId)
    val lead = state.lead(partyId)?.id ?: p.id.takeIf { p.inParty }
    val (bag, overflow, newRewards) = newSpecies(known, p.speciesId, state.inventory)
    val candies = if (outbreak.shinyRolls >= OutbreakTier.GREAT.shinyRolls) OUTBREAK_LEVEL_CANDIES else 0
    val (stocked, spare) = bag.addCapped(Items.LEVEL_CANDY, candies)
    return Outcome(
        state.copy(pokemon = state.pokemon + p, inventory = stocked, coins = state.coins + overflow + spare, caught = known + p.speciesId).counted(p).withLead(partyId, lead),
        listOf(Reward.Hatched(p, fromTask = true)) + newRewards + listOfNotNull(Reward.ItemDrop(Items.LEVEL_CANDY, candies).takeIf { candies > 0 }),
    )
}
