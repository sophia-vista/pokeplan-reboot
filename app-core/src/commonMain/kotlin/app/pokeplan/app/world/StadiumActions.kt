package app.pokeplan.app.world

import app.pokeplan.app.GameStore
import app.pokeplan.world.Stadium
import app.pokeplan.world.BattleShop
import app.pokeplan.world.ShopPrize
import app.pokeplan.world.award
import app.pokeplan.world.StadiumState
import app.pokeplan.world.StadiumSupporter
import app.pokeplan.world.StadiumTrainee

fun GameStore.stadiumAct(edit: (StadiumState) -> StadiumState): StadiumState = commit { d ->
    val next = edit(d.world.stadium)
    if (next == d.world.stadium) return@commit d to next
    val bp = BattleShop.stadium(d.world.stadium, next)
    val world = d.world.copy(stadium = next, battlePoints = d.world.battlePoints + bp)
    d.copy(world = if (next.champions > d.world.stadium.champions) world.award(ShopPrize.BAND) else world) to next
}

fun GameStore.stadiumStart(trainee: StadiumTrainee, supporters: List<StadiumSupporter>, mentors: List<Int>): StadiumState {
    val seed = nowMillis
    return stadiumAct { Stadium.start(it, seed, trainee, supporters, mentors) }
}
