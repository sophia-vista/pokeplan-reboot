package app.pokeplan.app

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.reward.Reward
import app.pokeplan.kit.newId

fun GameStore.grantPokemon(speciesId: Int, source: String, how: Origin.How = Origin.How.QUEST, form: String? = null): OwnedPokemon =
    commit { d -> grantIn(d, speciesId, source, how, form) }

internal fun GameStore.grantIn(d: AppData, speciesId: Int, source: String, how: Origin.How = Origin.How.QUEST, form: String? = null, shiny: Boolean? = null): Pair<AppData, OwnedPokemon> {
    val option = HatchOption(speciesId, form ?: Dex.defaultForm(speciesId).identifier)
    val p = Hatching.create(newId(), option, OwnedPokemon.PARTY_SIZE, nowMillis, 60, rng, needs = d.player.needs()).let { it.copy(inParty = false, isShiny = shiny ?: it.isShiny) }
    val after = log(source, listOf(Reward.Hatched(p, fromTask = false)),
        d.copy(player = d.player.copy(pokemon = d.player.pokemon + p, caught = d.player.caught + p.speciesId).counted(p)), origin = Origin(how))
    return after to p
}

fun GameStore.grant(itemId: String, amount: Int) = update { d ->
    val (bag, overflow) = d.player.inventory.addCapped(itemId, amount)
    d.copy(player = d.player.copy(inventory = bag, coins = d.player.coins + overflow))
}
