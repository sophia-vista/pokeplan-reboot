package app.pokeplan.core.reward

import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.Rarity
import app.pokeplan.core.dex.Region
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.pokemon.ActiveLure
import app.pokeplan.core.pokemon.CollectionNeeds
import app.pokeplan.core.pokemon.LureKind
import app.pokeplan.core.pokemon.LureSite
import app.pokeplan.core.pokemon.Lures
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
    val shinyBoost: Double = 1.0,
) {
    val module: LifeModule? get() = LifeModule.entries.firstOrNull { it.region == region }
}

enum class OutbreakTier(val rarity: List<Pair<Rarity, Int>>, val shinyRolls: Int) {
    GOOD(listOf(Rarity.UNCOMMON to 60, Rarity.RARE to 30, Rarity.SUPER_RARE to 10), 2),
    GREAT(listOf(Rarity.RARE to 70, Rarity.SUPER_RARE to 30), 3),
}

@Serializable
data class OutbreakOption(val speciesId: Int, val formIdentifier: String)

data class OutbreakFound(val outbreak: Outbreak?, val state: PlayerState)

fun RewardEngine.outbreak(state: PlayerState, module: LifeModule, tier: OutbreakTier, id: String, nowMillis: Long, rng: Random): Outbreak? =
    outbreakFound(state, module, tier, id, nowMillis, rng).outbreak

fun RewardEngine.outbreakFound(state: PlayerState, module: LifeModule, tier: OutbreakTier, id: String, nowMillis: Long, rng: Random): OutbreakFound {
    val picked = Lures.at(state.lures, LureSite(Lures.OUTBREAK, module))
    val used = mutableSetOf<ActiveLure>()
    val options = outbreakOptions(state.needs(), module.region, tier, rng, picked, used)
    if (options.isEmpty()) return OutbreakFound(null, state)
    return OutbreakFound(Outbreak(id, module.region, options, tier.shinyRolls, nowMillis, Lures.shinyBoost(picked)), state.copy(lures = Lures.spend(state.lures, used)))
}

fun RewardEngine.outbreakOptions(
    needs: CollectionNeeds,
    region: Region,
    tier: OutbreakTier,
    rng: Random,
    picked: Map<LureKind, ActiveLure> = emptyMap(),
    used: MutableSet<ActiveLure> = mutableSetOf(),
): List<OutbreakOption> {
    val chosen = LinkedHashMap<Int, OutbreakOption>()
    var tries = 0
    while (chosen.size < OUTBREAK_OPTIONS && tries++ < 60) {
        val roll = Lures.roll(picked, region, tier.rarity, rng, needs)
        val option = roll.option
        if (option.speciesId in chosen) continue
        used += roll.used
        chosen[option.speciesId] = OutbreakOption(option.speciesId, option.formIdentifier)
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
    val shiny = outbreak.shinyRolls * outbreakShinyMultiplier(state, partyId) * outbreak.shinyBoost
    val p = Hatching.create(newPokemonId, HatchOption(option.speciesId, option.formIdentifier), size, nowMillis, 0, rng, shiny, state.needs()).copy(partyId = partyId)
    val lead = state.lead(partyId)?.id ?: p.id.takeIf { p.inParty }
    val (bag, overflow, newRewards) = newSpecies(known, p.speciesId, state.inventory)
    val candies = if (outbreak.shinyRolls >= OutbreakTier.GREAT.shinyRolls) OUTBREAK_LEVEL_CANDIES else 0
    val (stocked, spare) = bag.addCapped(Items.LEVEL_CANDY, candies)
    val lure = if (outbreak.shinyRolls >= OutbreakTier.GREAT.shinyRolls) Lures.rareDrop(rng, 80, 20, 10) else null
    val (kept, lost) = if (lure == null) stocked to 0 else stocked.addCapped(lure, 1)
    return Outcome(
        state.copy(pokemon = state.pokemon + p, inventory = kept, coins = state.coins + overflow + spare + lost, caught = known + p.speciesId).counted(p).withLead(partyId, lead),
        listOf(Reward.Hatched(p, fromTask = true)) + newRewards + listOfNotNull(Reward.ItemDrop(Items.LEVEL_CANDY, candies).takeIf { candies > 0 }) + listOfNotNull(lure?.let { Reward.ItemDrop(it, 1) }),
    )
}
