package app.pokeplan.app.world

import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.world.AceState
import app.pokeplan.world.AceTournament
import app.pokeplan.world.Honours

fun GameStore.aceAct(edit: (AceState) -> AceState): AceState = commit { d ->
    val next = edit(d.world.ace)
    val after = if (next == d.world.ace) d else d.copy(world = d.world.copy(ace = next)).let { if (next.champion && !next.prized) crown(it) else it }
    after to after.world.ace
}

private fun crown(d: AppData): AppData {
    val state = d.world.ace
    val owned = d.player.pokemon.mapTo(HashSet()) { it.id }
    val winners = state.battle?.team.orEmpty().map { it.owned }.filter { it in owned }
    val honours = winners.fold(d.world.honours) { all, id -> all + (id to (all[id] ?: Honours()).copy(ace = true)) }
    return d.copy(
        world = d.world.copy(ace = state.copy(prized = true), honours = honours),
        player = d.player.copy(inventory = d.player.inventory.addCapped(AceTournament.PRIZE, 1).first),
    )
}
