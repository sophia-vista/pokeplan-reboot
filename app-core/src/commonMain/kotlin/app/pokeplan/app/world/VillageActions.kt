package app.pokeplan.app.world

import app.pokeplan.app.GameStore
import app.pokeplan.core.pokemon.Items
import app.pokeplan.world.Village
import app.pokeplan.world.VillageRun
import app.pokeplan.world.VillageState

fun GameStore.villageStart(): VillageState {
    val now = nowMillis
    return commit { d ->
        val buddy = d.player.buddy
        val next = Village.record(d.world.village, Village.start(now, buddy?.shownForm?.id ?: 0, buddy?.isShiny == true))
        d.copy(world = d.world.copy(village = next)) to next
    }
}

fun GameStore.villageSave(run: VillageRun): VillageState = commit { d ->
    val kept = d.world.village
    if (kept.run == run || kept.run?.seed != run.seed) d to kept
    else Village.record(kept, run).let {
        val milestones = it.best / 5 - kept.best / 5
        val bag = d.player.inventory.addCapped(Items.berry("sour"), milestones * 3).first
        d.copy(world = d.world.copy(village = it), player = d.player.copy(inventory = bag)) to it
    }
}
