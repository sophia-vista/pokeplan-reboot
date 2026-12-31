package app.pokeplan.app.world

import app.pokeplan.app.GameStore
import app.pokeplan.world.SafariAdmission
import app.pokeplan.world.SafariCare
import app.pokeplan.world.SafariContinuous
import app.pokeplan.world.SafariFamilies
import app.pokeplan.world.SafariProgress

fun GameStore.safariAdvance(millis: Long, active: Boolean) {
    val week = weekStart.toEpochDays().toLong()
    val date = today.toEpochDays().toLong()
    update { data ->
        val world = data.world
        val families = world.safariFamilies ?: return@update data
        val live = world.safariLive ?: return@update data
        val after = SafariContinuous.advance(SafariProgress(world.safari, families, live), millis, active, week, date)
        safariAward(data.copy(world = world.copy(safari = after.park, safariFamilies = after.families, safariLive = after.live)), after.prize, after.mew)
    }
}

fun GameStore.safariGates(open: Boolean, admission: SafariAdmission) = update { data ->
    val world = data.world
    val live = world.safariLive ?: return@update data
    if (open && world.safariFamilies.isNullOrEmpty()) return@update data
    data.copy(world = world.copy(safariLive = live.copy(open = open, admission = admission)))
}

fun GameStore.safariTend(plot: Int, care: SafariCare) = update { data ->
    val world = data.world
    val families = world.safariFamilies ?: return@update data
    val live = world.safariLive ?: return@update data
    val after = SafariContinuous.tend(SafariProgress(world.safari, families, live), plot, care)
    data.copy(world = world.copy(safari = after.park, safariFamilies = after.families))
}

fun GameStore.safariDesignate(plot: Int, index: Int, available: Boolean) = update { data ->
    val world = data.world
    val families = world.safariFamilies ?: return@update data
    val family = families[plot] ?: return@update data
    data.copy(world = world.copy(safariFamilies = families + (plot to SafariFamilies.designate(family, index, available))))
}

fun GameStore.safariEvolve(plot: Int, index: Int, species: Int) = update { data ->
    val world = data.world
    val families = world.safariFamilies ?: return@update data
    val family = families[plot] ?: return@update data
    data.copy(world = world.copy(safariFamilies = families + (plot to SafariFamilies.evolve(family, index, species))))
}
