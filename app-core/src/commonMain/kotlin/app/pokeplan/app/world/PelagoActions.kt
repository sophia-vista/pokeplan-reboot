package app.pokeplan.app.world

import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.core.pokemon.Items
import app.pokeplan.world.Isle
import app.pokeplan.world.ShopPrize
import app.pokeplan.world.award
import app.pokeplan.world.Pelago
import app.pokeplan.world.PelagoHaul
import app.pokeplan.world.PelagoState
import kotlin.random.Random

private val berry: (Random) -> String = { Items.randomBerry(it) }

fun GameStore.pelagoSettle(): PelagoState = pelagoAct { it }

fun GameStore.pelagoAct(edit: (PelagoState) -> PelagoState): PelagoState {
    val now = nowMillis
    return commit { d ->
        val at = settled(d, now)
        val next = edit(at.world.pelago)
        val grown = next.grown - at.world.pelago.grown
        val world = at.world.copy(pelago = next)
        at.copy(world = if (grown.isEmpty()) world else world.award(ShopPrize.CRYSTAL, grown.size)) to next
    }
}

fun GameStore.pelagoCollect(): PelagoHaul {
    val now = nowMillis
    return commit { d ->
        val at = settled(d, now)
        val state = at.world.pelago
        val haul = state.waiting
        take(at, state.copy(waiting = PelagoHaul()), haul) to haul
    }
}

fun GameStore.pelagoPlay(isle: Isle): PelagoHaul {
    val now = nowMillis
    return commit { d ->
        val at = settled(d, now)
        val (state, gift) = Pelago.play(at.world.pelago, isle, berry)
        take(at, state, gift) to gift
    }
}

private fun settled(d: AppData, now: Long): AppData {
    val started = d.world.pelago.let { if (it.seed == 0L) Pelago.start(now, now) else it }
    val next = Pelago.settle(started, now, berry)
    val world = d.world.copy(pelago = next)
    val crystal = next.clock / 72 > started.clock / 72 && started.on(Isle.CAVE).isNotEmpty()
    return d.copy(world = if (crystal) world.award(ShopPrize.CRYSTAL) else world)
}

private fun take(d: AppData, state: PelagoState, haul: PelagoHaul): AppData {
    val inventory = haul.items.entries.fold(d.player.inventory) { bag, (item, count) -> bag.addCapped(item, count).first }
    return d.copy(world = d.world.copy(pelago = state.copy(beans = state.beans + haul.beans)), player = d.player.copy(inventory = inventory))
}
