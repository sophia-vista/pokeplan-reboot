package app.pokeplan.app.world

import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.Origin
import app.pokeplan.app.grantIn
import app.pokeplan.world.Village
import app.pokeplan.world.VillagePlace
import app.pokeplan.world.VillageRun
import app.pokeplan.world.VillageState
import app.pokeplan.world.VillageSurvey
import app.pokeplan.world.VillageTrial

fun GameStore.villageStart(place: VillagePlace = VillagePlace.JUBILIFE): VillageState = villageBegin { state, seed, form, shiny ->
    if (state.open(place)) Village.start(seed, form, shiny, place, VillageSurvey.done(state)) else null
}

fun GameStore.villageNight(trials: Set<VillageTrial>): VillageState = villageBegin { state, seed, form, shiny ->
    if (state.nightOpen) Village.startNight(seed, form, shiny, trials, VillageSurvey.done(state)) else null
}

private fun GameStore.villageBegin(run: (VillageState, Long, Int, Boolean) -> VillageRun?): VillageState {
    val now = nowMillis
    return commit { d ->
        val buddy = d.player.buddy
        val kept = d.world.village
        val fresh = run(kept, now, buddy?.shownForm?.id ?: 0, buddy?.isShiny == true) ?: return@commit d to kept
        val next = Village.record(kept, fresh)
        d.copy(world = d.world.copy(village = next)) to next
    }
}

fun GameStore.villageSave(run: VillageRun): VillageState = commit { d ->
    val kept = d.world.village
    if (kept.run == run || kept.run?.seed != run.seed) return@commit d to kept
    val next = Village.record(kept, run)
    if (kept.enamorus || !VillageSurvey.complete(next)) d.copy(world = d.world.copy(village = next)) to next
    else enamorusJoins(d, next)
}

private fun GameStore.enamorusJoins(d: AppData, village: VillageState): Pair<AppData, VillageState> {
    val next = village.copy(enamorus = true)
    return grantIn(d.copy(world = d.world.copy(village = next)), VillageSurvey.ENAMORUS, VILLAGE_SOURCE, Origin.How.WORLD).first to next
}

private const val VILLAGE_SOURCE = "Village Defence"
