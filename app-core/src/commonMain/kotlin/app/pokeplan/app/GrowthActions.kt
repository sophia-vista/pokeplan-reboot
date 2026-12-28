package app.pokeplan.app

import app.pokeplan.core.pokemon.CandyRules
import app.pokeplan.core.pokemon.EvolutionContext
import app.pokeplan.core.pokemon.EvolutionOption
import app.pokeplan.core.pokemon.EvolutionRules
import app.pokeplan.core.pokemon.FriendshipRules
import app.pokeplan.core.pokemon.ItemEffects
import app.pokeplan.core.pokemon.ItemUse
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Moveset
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.LevelPlan
import app.pokeplan.core.pokemon.LevelRaise
import app.pokeplan.core.pokemon.PartyBest
import app.pokeplan.core.pokemon.PastEvolution
import app.pokeplan.plan.MiniQuests
import app.pokeplan.app.world.worldSettle
import app.pokeplan.app.plan.completeMiniQuest

internal class Feed(val raises: List<LevelRaise>, val candies: Int)

fun GameStore.undoFeed(id: String): Boolean = undoLastFeed { feed -> feed.raises.singleOrNull()?.before?.id == id }

fun GameStore.undoLevelUps(plan: LevelPlan): Boolean = undoLastFeed { feed -> feed.raises === plan.raises }

private fun GameStore.undoLastFeed(isIt: (Feed) -> Boolean): Boolean {
    val feed = lastFeed?.takeIf(isIt) ?: return false
    val fed = feed.raises.associateBy { it.after.id }
    val undone = commit { d ->
        val untouched = d.player.pokemon.count { p -> fed[p.id]?.after == p } == fed.size
        if (!untouched || d.player.inventory.addCapped(Items.RARE_CANDY, feed.candies).second > 0) d to false
        else d.copy(player = d.player.copy(
            inventory = d.player.inventory.add(Items.RARE_CANDY, feed.candies), pokemon = d.player.pokemon.map { fed[it.id]?.before ?: it },
        )) to true
    }
    if (undone) lastFeed = null
    return undone
}

fun GameStore.feedRareCandy(id: String, count: Int = 1): Int {
    pokemon(id)
    val fed = commit { d ->
        val first = pokemon(id)
        var p = first
        val partnerLevel = partnerLevel(p)
        var used = 0
        while (used < count && p.canFeed && d.player.inventory.has(Items.RARE_CANDY, used + 1)) {
            p = p.feedRareCandy(partnerLevel)
            used++
        }
        if (used == 0) return@commit d to null
        val bag = d.player.inventory.remove(Items.RARE_CANDY, used)
        d.copy(player = d.player.copy(inventory = bag, pokemon = d.player.pokemon.map { if (it.id == id) p else it })) to Feed(listOf(LevelRaise(first, p)), used)
    }
    if (fed != null) lastFeed = fed
    return fed?.candies ?: 0
}

fun GameStore.levelUpMany(shown: LevelPlan): LevelPlan? {
    val done = commit { d ->
        val plan = LevelPlan.of(d.player.pokemon, shown.raises.map { it.before.id }.toSet(), shown.level)
        if (plan.raises.isEmpty() || !plan.sameAs(shown) || !d.player.inventory.has(Items.RARE_CANDY, plan.candies)) return@commit d to null
        val after = plan.raises.associate { it.after.id to it.after }
        d.copy(player = d.player.copy(
            inventory = d.player.inventory.remove(Items.RARE_CANDY, plan.candies), pokemon = d.player.pokemon.map { after[it.id] ?: it },
        )) to plan
    }
    if (done != null) lastFeed = Feed(done.raises, done.candies)
    return done
}

fun GameStore.evolutionOptions(id: String): List<EvolutionOption> {
    val p = pokemon(id)
    val mates = p.partyId?.let { party -> data.player.pokemon.filter { it.partyId == party && it.id != id } }.orEmpty()
    val ctx = EvolutionContext(now.hour, data.player.inventory.counts, data.completedTrials + data.world.evolutionTrials, mates)
    return EvolutionRules.options(p, ctx)
}

fun GameStore.deviceTrialDone(id: String, option: EvolutionOption) {
    if (app.pokeplan.core.pokemon.EvolutionTrials.device(option.evolution) == null) return
    update { d -> d.copy(completedTrials = d.completedTrials + app.pokeplan.core.pokemon.EvolutionTrials.doneKey(option.evolution, id)) }
}

fun GameStore.stepReading(id: String, option: EvolutionOption, counter: Long): Int {
    val key = app.pokeplan.core.pokemon.EvolutionTrials.doneKey(option.evolution, id)
    fun read(d: AppData) = d.stepWalks[id]?.reading(counter) ?: StepWalk(counter)
    val seen = read(data)
    if (seen.walked < app.pokeplan.core.pokemon.EvolutionTrials.STEPS && seen == data.stepWalks[id]) return seen.walked
    return commit { d ->
        val walk = read(d)
        val next = if (walk.walked >= app.pokeplan.core.pokemon.EvolutionTrials.STEPS) d.copy(stepWalks = d.stepWalks - id, completedTrials = d.completedTrials + key)
        else d.copy(stepWalks = d.stepWalks + (id to walk))
        next to walk.walked
    }
}

fun GameStore.evolve(id: String, option: EvolutionOption) {
    update { d ->
        val result = EvolutionRules.evolve(pokemon(id), option)
        var bag = d.player.inventory
        result.consumed.forEach { (item, n) -> bag = bag.remove(item, n) }
        d.copy(player = d.player.copy(
            inventory = bag, pokemon = d.player.pokemon.map { if (it.id == id) result.pokemon.copy(evolutions = it.evolutions + PastEvolution(it.speciesId, result.pokemon.speciesId, nowMillis)) else it },
            caught = d.player.caught + result.pokemon.speciesId,
        ))
    }
}

fun GameStore.levelProgress(p: OwnedPokemon): Float {
    if (!p.canFeed) return 1f
    return ((p.candyProgress + p.xp.toFloat() / CandyRules.XP_PER_CANDY) / candiesNeeded(p)).coerceIn(0f, 1f)
}

fun GameStore.candiesNeeded(p: OwnedPokemon): Int = p.candiesNeeded(partnerLevel(p))

internal fun GameStore.partnerLevel(p: OwnedPokemon, d: AppData = data): Int =
    PartyBest.level(d.player.pokemon) ?: p.level

fun GameStore.pet(pokemonId: String? = null): Int {
    fun target(d: AppData) = if (pokemonId == null) d.player.buddy else d.player.pokemon.firstOrNull { it.id == pokemonId }
    if (target(data) == null) return 0
    completeMiniQuest(MiniQuests.PET_QUEST)
    if (target(data)?.let { it.friendship >= FriendshipRules.MAX } != false) return 0
    return commit { d ->
        val buddy = target(d)
        if (buddy == null || buddy.friendship >= FriendshipRules.MAX) return@commit d to 0
        val petted = buddy.gainFriendship(FriendshipRules.Source.PET)
        d.copy(player = d.player.copy(pokemon = d.player.pokemon.map { if (it.id == buddy.id) petted else it })) to petted.friendship - buddy.friendship
    }
}

fun GameStore.canHold(pokemonId: String, itemId: String): Boolean {
    val p = data.player.pokemon.firstOrNull { it.id == pokemonId } ?: return false
    return Items.holdable(itemId) && p.heldItem != itemId && p.heldItem?.let { roomFor(it) } != false
}

fun GameStore.holdItem(pokemonId: String, itemId: String): Boolean {
    pokemon(pokemonId)
    fun allowed(d: AppData) = d.player.inventory.has(itemId) && canHold(pokemonId, itemId) && pokemon(pokemonId).heldItem?.let { roomFor(it) } != false
    if (!allowed(data)) return false
    worldSettle()
    return commit { d ->
        if (!allowed(d)) return@commit d to false
        val p = pokemon(pokemonId)
        var bag = d.player.inventory.remove(itemId)
        p.heldItem?.let { bag = bag.add(it) }
        d.copy(player = d.player.copy(inventory = bag, pokemon = d.player.pokemon.map { if (it.id == pokemonId) p.withHeldItem(itemId) else it })) to true
    }
}

fun GameStore.setMoves(pokemonId: String, identifiers: List<String>): Boolean {
    val p = data.player.pokemon.firstOrNull { it.id == pokemonId } ?: return false
    if (!Moveset.canSet(p, identifiers)) return false
    worldSettle()
    update { d -> d.copy(player = d.player.copy(pokemon = d.player.pokemon.map { if (it.id == pokemonId) it.withMoves(identifiers) else it })) }
    return true
}

fun GameStore.takeItem(pokemonId: String): Boolean {
    fun held(d: AppData) = pokemon(pokemonId).heldItem?.takeIf { roomFor(it) }
    if (held(data) == null) return false
    worldSettle()
    return commit { d ->
        val item = held(d) ?: return@commit d to false
        val p = pokemon(pokemonId)
        d.copy(player = d.player.copy(
            inventory = d.player.inventory.add(item), pokemon = d.player.pokemon.map { if (it.id == pokemonId) p.withHeldItem(null) else it },
        )) to true
    }
}

internal fun GameStore.roomFor(itemId: String): Boolean = data.player.inventory.addCapped(itemId, 1).second == 0

fun GameStore.canUse(itemId: String, p: OwnedPokemon): Boolean = ItemEffects.canUse(itemId, p)

fun GameStore.useItem(use: ItemUse, pokemonId: String): Boolean {
    fun applied(d: AppData): Pair<OwnedPokemon, OwnedPokemon>? {
        if (!d.player.inventory.has(use.itemId)) return null
        val before = d.player.pokemon.firstOrNull { it.id == pokemonId } ?: return null
        return ItemEffects.apply(before, use)?.let { before to it }
    }
    if (applied(data) == null) return false
    val used = commit { d ->
        val pair = applied(d) ?: return@commit d to null
        d.copy(player = d.player.copy(
            inventory = d.player.inventory.remove(use.itemId), pokemon = d.player.pokemon.map { if (it.id == pokemonId) pair.second else it },
        )) to pair
    } ?: return false
    lastItemUse = Triple(use.itemId, used.first, used.second)
    return true
}

fun GameStore.useItem(itemId: String, pokemonId: String): Boolean = useItem(ItemUse.Plain(itemId), pokemonId)

fun GameStore.undoItemUse(itemId: String, before: OwnedPokemon): Boolean {
    val (item, was, after) = lastItemUse ?: return false
    if (item != itemId || was != before) return false
    var undone = false
    update { d ->
        if (d.player.pokemon.firstOrNull { it.id == before.id } != after || d.player.inventory.addCapped(itemId, 1).second > 0) d
        else {
            undone = true
            d.copy(player = d.player.copy(
                inventory = d.player.inventory.add(itemId), pokemon = d.player.pokemon.map { if (it.id == before.id) before else it },
            ))
        }
    }
    if (undone) lastItemUse = null
    return undone
}
