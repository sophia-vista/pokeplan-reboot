package app.pokeplan.app

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlinx.serialization.Serializable

@Serializable
enum class PcHighlight(val label: String) {
    OFF("Off"),
    SPARES("Spares"),
    FULL_LINES("Spares, whole line owned"),
}

object PcSpares {
    fun of(d: AppData, fullLinesOnly: Boolean, canTransfer: (String) -> Boolean): Set<String> {
        val all = d.player.pokemon
        val owned = if (fullLinesOnly) all.mapTo(mutableSetOf()) { it.speciesId } else emptySet()
        val best = compareBy<OwnedPokemon> { it.level }.thenBy { it.ivs.total }.thenByDescending { it.caughtAtMillis }
        val byGender = mutableMapOf<Int, Boolean>()
        fun key(p: OwnedPokemon) = Triple(p.speciesId, p.formIdentifier, if (byGender.getOrPut(p.speciesId) { Dex.lineEvolutions(p.speciesId).any { it.gender != null } }) p.gender else null)
        return all.asSequence().filter { !it.isShiny }.groupBy(::key).values
            .filter { it.size > 1 && (!fullLinesOnly || owned.containsAll(line(it.first().speciesId))) }
            .flatMap { copies ->
                val keep = copies.maxWith(best).id
                copies.filter { it.id != keep && it.heldItem == null && it.id !in d.favorites && Places.of(d, it.id) == Place.Pc && canTransfer(it.id) }.map { it.id }
            }.toSet()
    }

    fun line(speciesId: Int): Set<Int> = setOf(Dex.lineRoot(speciesId)) + Dex.lineEvolutions(speciesId).map { it.to }
}
