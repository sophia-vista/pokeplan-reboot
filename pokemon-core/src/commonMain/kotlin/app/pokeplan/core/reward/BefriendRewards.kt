package app.pokeplan.core.reward

import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.Region
import app.pokeplan.core.dex.Egg
import app.pokeplan.core.dex.Rarity
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.pokemon.LureSite
import app.pokeplan.core.pokemon.Lures
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.CareBucket
import app.pokeplan.core.pokemon.CarePerks
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.Perks
import app.pokeplan.core.pokemon.Stat
import kotlin.random.Random

fun RewardEngine.befriend(state: PlayerState, e: BefriendEvent, rng: Random): Outcome {
    val luck = CarePerks.total(state.careLead, state.partyOf(PartyIds.CARE), state.guardianOf(PartyIds.CARE), state.buddy)[CareBucket.VISITOR_LUCK] ?: 0.0
    val joins = rng.nextDouble() * 100 < BEFRIEND_DIRECT_JOIN_PERCENT + luck * BEFRIEND_LUCK_JOIN_SHARE
    if (!joins) return Outcome(state.copy(trainerPoints = state.trainerPoints + BEFRIEND_POINTS), emptyList())
    var p = Hatching.create(e.newPokemonId, HatchOption(e.speciesId, e.formIdentifier), state.partyOf(PartyIds.CARE).size, e.nowMillis, TASK_EGG_MINUTES, rng, needs = state.needs())
    val floor = BEFRIEND_IV_FLOOR + (luck / Perks.BUCKET_CAP * BEFRIEND_LUCK_IV_BONUS).toInt()
    p = p.copy(
        partyId = PartyIds.CARE, ivs = Stat.entries.fold(p.ivs) { ivs, stat -> ivs.with(stat, maxOf(ivs[stat], floor)) },
        friendship = BEFRIEND_JOIN_FRIENDSHIP, cosmeticForm = CosmeticForms.visitorLook(e.speciesId, e.visitorId),
    )
    val lead = state.careLead?.id ?: p.id.takeIf { p.inParty }
    val (bag, overflow, newRewards) = newSpecies(state.caught + state.pokemon.map { it.speciesId }, p.speciesId, state.inventory)
    return Outcome(
        state.copy(
            pokemon = state.pokemon + p, careLeadId = lead, inventory = bag, coins = state.coins + overflow,
            trainerPoints = state.trainerPoints + BEFRIEND_POINTS, caught = state.caught + p.speciesId,
        ).counted(p),
        listOf(Reward.Hatched(p, fromTask = false)) + newRewards,
    )
}

fun RewardEngine.tutorialEgg(state: PlayerState, region: Region, partyId: String, newPokemonId: String, nowMillis: Long, rng: Random): Outcome {
    val known = state.caught + state.pokemon.map { it.speciesId }
    var rarity = app.pokeplan.core.dex.Rarity.COMMON
    while (rarity.ordinal > 0 && HatchRules.pool(region, rarity).isEmpty()) rarity = app.pokeplan.core.dex.Rarity.entries[rarity.ordinal - 1]
    val needs = state.needs()
    val option = HatchRules.roll(region, rarity, rng, needs)
    val size = state.partyOf(partyId).size
    val p = Hatching.create(newPokemonId, option, size, nowMillis, TASK_EGG_MINUTES, rng, needs = needs).copy(partyId = partyId)
    val (bag, overflow, newRewards) = newSpecies(known, p.speciesId, state.inventory)
    var next = state.copy(pokemon = state.pokemon + p, inventory = bag, coins = state.coins + overflow, caught = known + p.speciesId).counted(p)
    if (p.inParty) {
        next = when (partyId) {
            PartyIds.CARE -> if (state.careLead == null) next.copy(careLeadId = p.id) else next
            PartyIds.PLAN -> if (state.planLead == null) next.copy(planLeadId = p.id) else next
            PartyIds.HEAL -> if (state.healLead == null) next.copy(healLeadId = p.id) else next
            PartyIds.MINT -> if (state.mintLead == null) next.copy(mintLeadId = p.id) else next
            PartyIds.BASE -> if (state.baseLead == null) next.copy(baseLeadId = p.id) else next
            PartyIds.LINK -> if (state.linkLead == null) next.copy(linkLeadId = p.id) else next
            else -> next
        }
    }
    return Outcome(next, listOf(Reward.Hatched(p, fromTask = true)) + newRewards)
}

fun RewardEngine.join(state: PlayerState, p: OwnedPokemon, fromTask: Boolean): Outcome {
    val known = state.caught + state.pokemon.map { it.speciesId }
    val lead = state.lead(p.partyId)?.id ?: p.id.takeIf { p.inParty }
    val (bag, overflow, newRewards) = newSpecies(known, p.speciesId, state.inventory)
    return Outcome(
        state.copy(pokemon = state.pokemon + p, inventory = bag, coins = state.coins + overflow, caught = known + p.speciesId).counted(p).withLead(p.partyId, lead),
        listOf(Reward.Hatched(p, fromTask)) + newRewards,
    )
}

fun RewardEngine.moduleEgg(state: PlayerState, module: LifeModule, newPokemonId: String, nowMillis: Long, rng: Random): Outcome {
    val needs = state.needs()
    val picked = Lures.at(state.lures, LureSite(Lures.EGG, module))
    val roll = Lures.roll(picked, module.region, Egg.rates(TASK_EGG_MINUTES, false).weights, rng, needs)
    val size = state.partyOf(module.partyId).size
    val egg = Hatching.create(newPokemonId, roll.option, size, nowMillis, TASK_EGG_MINUTES, rng, needs = needs, shinyBoost = Lures.shinyBoost(picked)).copy(partyId = module.partyId)
    return join(state.copy(lures = Lures.spend(state.lures, roll.used)), egg, fromTask = true)
}
