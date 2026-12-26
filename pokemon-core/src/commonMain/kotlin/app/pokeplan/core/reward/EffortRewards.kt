package app.pokeplan.core.reward

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Egg
import app.pokeplan.core.life.FindPace
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.pokemon.FriendshipRules
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.LureSite
import app.pokeplan.core.pokemon.Lures
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.PerkBucket
import app.pokeplan.core.pokemon.PerkContext
import app.pokeplan.core.pokemon.Perks
import kotlin.math.roundToInt
import kotlin.random.Random

fun RewardEngine.effort(state: PlayerState, e: EffortEvent, rng: Random): Outcome {
    val buddy = state.planLead
    val perks = Perks.total(buddy, state.party, PerkContext(sessionMinutes = e.minutes, megaActive = buddy != null && Perks.megaReady(buddy)), listOfNotNull(state.guardianOf(PartyIds.PLAN)), state.buddy)
    val rewards = mutableListOf<Reward>()
    var inventory = state.inventory

    if (e.lure != null) inventory = inventory.remove(Items.lure(e.lure))

    val spotlight = Spotlight.typeFor(e.epochDay)
    val caught = state.caught + state.pokemon.map { it.speciesId }
    val needs = state.needs()
    val picked = Lures.at(state.lures, LureSite(Lures.FOCUS, LifeModule.PLAN))
    val roll = Lures.roll(picked, e.region, Egg.rates(e.minutes, e.deepFocus).weights, rng, needs, { luckyBump(it, perks[PerkBucket.EGG_LUCK], rng) }) { o ->
        val types = Dex.form(o.formIdentifier)!!.types
        (if (e.lure != null && e.lure in types) LURE_WEIGHT else 1.0) *
            (if (spotlight in types) SPOTLIGHT_WEIGHT else 1.0)
    }
    val hatched = Hatching.create(e.newPokemonId, roll.option, state.party.size, e.nowMillis, e.minutes, rng, perks.multiplier(PerkBucket.SHINY_HUNTER) * Lures.shinyBoost(picked), needs)
    rewards += Reward.Hatched(hatched, fromTask = false)

    var coins = scaled(e.minutes / 5 * COINS_PER_FIVE_MINUTES, perks.multiplier(PerkBucket.COINS))
    rewards += Reward.Coins(coins)
    val candies = scaled(e.minutes / 5 * CANDIES_PER_FIVE_MINUTES, perks.multiplier(PerkBucket.CANDY_YIELD))
    if (candies > 0) {
        val (bag, overflow) = inventory.addCapped(Items.RARE_CANDY, candies)
        inventory = bag
        coins += overflow
        rewards += Reward.Candies(CandyType.RARE, candies)
    }
    val (afterNew, newOverflow, newRewards) = newSpecies(caught, hatched.speciesId, inventory)
    inventory = afterNew
    coins += newOverflow
    rewards += newRewards
    val berry = Items.randomBerry(rng)
    val (withBerry, berryOverflow) = inventory.addCapped(berry, 1)
    inventory = withBerry
    coins += berryOverflow
    rewards += Reward.ItemDrop(berry, 1)

    val pokemon = (state.pokemon + hatched).map {
        if (it.id == buddy?.id) it.gainFriendship(FriendshipRules.Source.FOCUS_SESSION) else it
    }
    return Outcome(
        state.copy(
            pokemon = pokemon, inventory = inventory, coins = state.coins + coins, lures = Lures.spend(state.lures, roll.used),
            trainerPoints = state.trainerPoints + TrainerRank.pointsForEffort(e.minutes), caught = caught + hatched.speciesId,
        ).counted(hatched),
        rewards,
    )
}

fun RewardEngine.cutShort(state: PlayerState, minutes: Int): Outcome {
    val buddy = state.planLead
    val perks = Perks.total(buddy, state.party, PerkContext(sessionMinutes = minutes, megaActive = buddy != null && Perks.megaReady(buddy)), listOfNotNull(state.guardianOf(PartyIds.PLAN)), state.buddy)
    val candies = scaled(minutes / 5 * CANDIES_PER_FIVE_MINUTES, perks.multiplier(PerkBucket.CANDY_YIELD))
    if (candies <= 0) return Outcome(state, emptyList())
    val (inventory, overflow) = state.inventory.addCapped(Items.RARE_CANDY, candies)
    return Outcome(state.copy(inventory = inventory, coins = state.coins + overflow), listOf(Reward.Candies(CandyType.RARE, candies)))
}

fun RewardEngine.weeklyBonus(state: PlayerState, candy: Int): Outcome {
    val (inventory, overflow) = state.inventory.addCapped(Items.RARE_CANDY, candy)
    return Outcome(state.copy(inventory = inventory, coins = state.coins + overflow), listOf(Reward.Candies(CandyType.RARE, candy)))
}

fun RewardEngine.achievement(state: PlayerState, e: AchievementEvent, rng: Random): Outcome {
    val tier = e.tier
    val buddy = state.planLead
    val perks = Perks.total(buddy, state.party, PerkContext(taskRank = tier), listOfNotNull(state.guardianOf(PartyIds.PLAN)), state.buddy)
    val rewards = mutableListOf<Reward>()
    var inventory = state.inventory
    var coins = state.coins

    var multiplier = perks.multiplier(PerkBucket.CANDY_YIELD)
    if (e.onTime) multiplier *= ON_TIME_BONUS
    if (e.focusedOnIt) multiplier *= FOCUSED_BONUS
    if (e.picked) multiplier *= PICKED_BONUS
    val alone = multiplier / perks.multiplier(PerkBucket.CANDY_YIELD)
    var helped = 0
    var overflow = 0
    for (roll in CandyRewards.rates(tier).roll(rng, perks[PerkBucket.SUPER_CANDY_CHANCE].roundToInt())) {
        val full = scaled(roll.amount, multiplier)
        fun kept(n: Int) = if (e.focus == RewardFocus.EXP) n else maxOf(1, n * FOCUS_CANDY_PERCENT / 100)
        val amount = kept(full)
        if (roll.type == CandyType.RARE) helped += amount - kept(scaled(roll.amount, alone))
        val candyId = if (roll.type == CandyType.SUPER) Items.SUPER_CANDY else Items.RARE_CANDY
        val (afterCandy, extra) = inventory.addCapped(candyId, amount)
        inventory = afterCandy
        overflow += extra
        rewards += Reward.Candies(roll.type, amount)
    }
    coins += overflow

    val earned = scaled(tier * COINS_PER_TIER, perks.multiplier(PerkBucket.COINS))
    coins += earned
    rewards += Reward.Coins(earned + overflow)

    val ordinaryDrop = (DROP_BASE_PERCENT + DROP_PER_TIER_PERCENT * tier + perks[PerkBucket.ITEM_FINDER]).toDouble()
    val dropPercent = if (e.focus == RewardFocus.ITEMS) minOf(ordinaryDrop * ITEMS_FOCUS_DROP_FACTOR, 100.0) else ordinaryDrop
    if (rng.nextDouble() * 100 < dropPercent) {
        val drop = DropTable.roll(rng)
        val (afterDrop, extra) = inventory.addCapped(drop, 1)
        inventory = afterDrop
        coins += extra
        rewards += Reward.ItemDrop(drop, 1)
    }

    var pokemon = state.pokemon.map { p -> if (p.id == buddy?.id) p.gainFriendship(FriendshipRules.Source.TASK) else p }

    val warmth = perks[PerkBucket.EGG_WARMTH]
    val warmed = if (warmth > 0 && rng.nextDouble() * 100 < warmth) 1 else 0
    val worked = if (e.focus == RewardFocus.EGG) kotlin.math.ceil(tier * EGG_FOCUS_POINT_FACTOR).toInt() else tier
    val pace = FindPace.of(LifeModule.PLAN)
    var meter = state.eggMeter + warmed + (worked * pace.times + pace.per - 1) / pace.per
    var caught = state.caught + state.pokemon.map { it.speciesId }
    var tally = state
    var lures = state.lures
    for (n in 0 until MAX_TASK_EGGS) {
        if (meter < EGG_METER_SIZE) break
        meter -= EGG_METER_SIZE
        val partySize = pokemon.count { it.inParty && it.partyId == PartyIds.PLAN }
        val known = caught
        val needs = tally.needs(pokemon)
        val picked = Lures.at(lures, LureSite(Lures.TASK_EGG, LifeModule.PLAN))
        val roll = Lures.roll(picked, e.region, Egg.rates(TASK_EGG_MINUTES, false).weights, rng, needs, { luckyBump(it, perks[PerkBucket.EGG_LUCK], rng) })
        lures = Lures.spend(lures, roll.used)
        val eggId = if (n == 0) e.newPokemonId else "${e.newPokemonId}-${n + 1}"
        val egg = Hatching.create(eggId, roll.option, partySize, e.nowMillis, TASK_EGG_MINUTES, rng, perks.multiplier(PerkBucket.SHINY_HUNTER) * Lures.shinyBoost(picked), needs)
        pokemon = pokemon + egg
        tally = tally.counted(egg)
        caught = known + egg.speciesId
        rewards += Reward.Hatched(egg, fromTask = true)
        val (afterNew, newOverflow, newRewards) = newSpecies(known, egg.speciesId, inventory)
        inventory = afterNew
        coins += newOverflow
        rewards += newRewards
    }
    return BuddyFind.add(Outcome(
        state.copy(
            pokemon = pokemon, inventory = inventory, coins = coins, eggMeter = meter,
            trainerPoints = state.trainerPoints + TrainerRank.pointsForAchievement(tier), caught = caught,
            met = tally.met, metSinceShiny = tally.metSinceShiny, lures = lures,
        ),
        rewards, helped,
    ), rng)
}
