package app.pokeplan.app

import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.core.pokemon.ActiveLure
import app.pokeplan.core.pokemon.Lures

data class LureScope(val id: String, val label: String, val module: LifeModule? = null)

fun GameStore.lureScopes(): List<LureScope> {
    val modules = LifeModule.entries.filter { earns(it) && data.uses(it.id) }
    return listOf(LureScope(Lures.ALL, "Whole app")) +
        modules.map { LureScope(it.id, it.label, it) } +
        listOfNotNull(
            LureScope(Lures.FOCUS, "Focus", LifeModule.PLAN).takeIf { LifeModule.PLAN in modules },
            LureScope(Lures.TASK_EGG, "Task eggs", LifeModule.PLAN).takeIf { LifeModule.PLAN in modules },
            LureScope(Lures.OUTBREAK, "Outbreaks"),
        ) +
        PokemonMethod.entries.filter { it.module in modules && Lures.bends(it) }.map { LureScope(Lures.method(it), it.label, it.module) }
}

fun GameStore.lureAt(itemId: String, scope: String): ActiveLure? {
    val spec = Lures.specOf(itemId) ?: return null
    return data.player.lures.firstOrNull { it.kind == spec.kind && it.scope == scope }
}

fun GameStore.useLure(itemId: String, scope: String): Boolean {
    val spec = Lures.specOf(itemId) ?: return false
    if (!data.player.inventory.has(itemId) || lureAt(itemId, scope) != null) return false
    update { d ->
        d.copy(player = d.player.copy(inventory = d.player.inventory.remove(itemId), lures = d.player.lures + ActiveLure(spec.kind, spec.value, spec.sure, scope)))
    }
    return true
}
