package app.pokeplan.app.world

import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.world.AceState
import app.pokeplan.world.AceTournament
import app.pokeplan.world.BattleShop
import app.pokeplan.world.ShopPrize
import app.pokeplan.world.award
import app.pokeplan.world.Honours

fun GameStore.aceAct(edit: (AceState) -> AceState): AceState = commit { d ->
    val next = edit(d.world.ace)
    if (next == d.world.ace) return@commit d to next
    val bp = BattleShop.ace(d.world.ace, next)
    val saved = d.copy(world = d.world.copy(ace = next, battlePoints = d.world.battlePoints + bp))
    val after = if (next.champion && !next.prized && !d.world.ace.prized) crown(saved) else saved
    after to after.world.ace
}

private fun crown(d: AppData): AppData {
    val state = d.world.ace
    val owned = d.player.pokemon.mapTo(HashSet()) { it.id }
    val winners = state.battle?.team.orEmpty().map { it.owned }.filter { it in owned }
    val honours = winners.fold(d.world.honours) { all, id -> all + (id to (all[id] ?: Honours()).copy(ace = true)) }
    val (bag, overflow) = d.player.inventory.addCapped(AceTournament.PRIZE, 1)
    val world = d.world.copy(ace = state.copy(prized = true), honours = honours).award(ShopPrize.SHARD)
    return d.copy(
        world = if (overflow == 0) world else world.award(ShopPrize.PATCH),
        player = d.player.copy(inventory = bag),
    )
}
