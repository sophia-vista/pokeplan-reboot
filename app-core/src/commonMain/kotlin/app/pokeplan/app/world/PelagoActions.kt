package app.pokeplan.app.world

import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.core.pokemon.Items
import app.pokeplan.world.Isle
import app.pokeplan.world.Pelago
import app.pokeplan.world.PelagoHaul
import app.pokeplan.world.PelagoState
import kotlin.random.Random

private val berry: (Random) -> String = { Items.randomBerry(it) }

fun GameStore.pelagoSettle(): PelagoState = pelagoAct { it }

fun GameStore.pelagoAct(edit: (PelagoState) -> PelagoState): PelagoState {
    val now = nowMillis
    return commit { d ->
        val next = edit(settled(d, now))
        (if (next == d.world.pelago) d else d.copy(world = d.world.copy(pelago = next))) to next
    }
}

fun GameStore.pelagoCollect(): PelagoHaul {
    val now = nowMillis
    return commit { d ->
        val state = settled(d, now)
        val haul = state.waiting
        take(d, state.copy(waiting = PelagoHaul()), haul) to haul
    }
}

fun GameStore.pelagoPlay(isle: Isle): PelagoHaul {
    val now = nowMillis
    return commit { d ->
        val (state, gift) = Pelago.play(settled(d, now), isle, berry)
        take(d, state, gift) to gift
    }
}

private fun settled(d: AppData, now: Long): PelagoState {
    val started = d.world.pelago.let { if (it.seed == 0L) Pelago.start(now, now) else it }
    return Pelago.settle(started, now, berry)
}

private fun take(d: AppData, state: PelagoState, haul: PelagoHaul): AppData {
    val inventory = haul.items.entries.fold(d.player.inventory) { bag, (item, count) -> bag.addCapped(item, count).first }
    return d.copy(world = d.world.copy(pelago = state.copy(beans = state.beans + haul.beans)), player = d.player.copy(inventory = inventory))
}
