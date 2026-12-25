package app.pokeplan.world

import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlinx.serialization.Serializable

@Serializable
data class Growing(val moveFloors: Map<String, Int> = emptyMap(), val powerFloors: Int = 0)

object Growth {
    const val FEATHER_PERCENT = 4
    const val POWER_FLOORS = 5
    const val MASTERY_FLOORS = 100
    const val MASTERY_PERCENT = 1
    const val MASTERY_CAP_PERCENT = 3

    fun mastered(own: Growing?, p: OwnedPokemon): Set<String> =
        if (own == null) emptySet() else p.activeMoves.map { it.identifier }.filter { (own.moveFloors[it] ?: 0) >= MASTERY_FLOORS }.toSet()

    fun percent(own: Growing?, p: OwnedPokemon): Int = minOf(MASTERY_CAP_PERCENT, mastered(own, p).size * MASTERY_PERCENT)

    fun climbed(data: WorldData, p: OwnedPokemon, floors: Int): Pair<WorldData, OwnedPokemon> {
        if (floors <= 0) return data to p
        val own = data.growth[p.id] ?: Growing()
        val known = p.activeMoves.associate { it.identifier to minOf(MASTERY_FLOORS, (own.moveFloors[it.identifier] ?: 0) + floors) }
        val stat = p.heldItem?.let { Items.powerItems[it] }
        val total = if (stat == null) own.powerFloors else own.powerFloors + floors
        val trained = if (stat == null) p else p.gainEv(stat, total / POWER_FLOORS)
        val next = Growing(own.moveFloors + known, if (stat == null) total else total % POWER_FLOORS)
        return data.copy(growth = data.growth + (p.id to next)) to trained
    }
}

object SpeciesResearch {
    data class Task(val label: String, val done: Boolean)

    const val LEVEL = 50

    fun of(speciesId: Int, data: WorldData, roster: List<OwnedPokemon>): List<Task> {
        val own = roster.filter { it.speciesId == speciesId }
        return listOf(
            Task("Meet one in World", speciesId in data.discovered),
            Task("Raise one to level $LEVEL", own.any { it.level >= LEVEL }),
            Task("Master a move with one", own.any { Growth.mastered(data.growth[it.id], it).isNotEmpty() }),
            Task("Have a shiny one", own.any { it.isShiny }),
        )
    }
}
