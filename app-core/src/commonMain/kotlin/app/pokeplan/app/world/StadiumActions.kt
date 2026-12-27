package app.pokeplan.app.world

import app.pokeplan.app.GameStore
import app.pokeplan.world.Stadium
import app.pokeplan.world.StadiumState
import app.pokeplan.world.StadiumSupporter
import app.pokeplan.world.StadiumTrainee

fun GameStore.stadiumAct(edit: (StadiumState) -> StadiumState): StadiumState = commit { d ->
    val next = edit(d.world.stadium)
    (if (next == d.world.stadium) d else d.copy(world = d.world.copy(stadium = next))) to next
}

fun GameStore.stadiumStart(trainee: StadiumTrainee, supporters: List<StadiumSupporter>, mentors: List<Int>): StadiumState {
    val seed = nowMillis
    return stadiumAct { Stadium.start(it, seed, trainee, supporters, mentors) }
}
