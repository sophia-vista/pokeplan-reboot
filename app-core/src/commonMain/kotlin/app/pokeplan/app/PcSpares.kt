package app.pokeplan.app

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlinx.serialization.Serializable

@Serializable
/** How the PC marks duplicates (`POKEMON_ECOSYSTEM.md` 6.5.1; owner, 12 December 2026). */
enum class PcHighlight(val label: String) {
    OFF("Off"),
    /** Every spare copy in the PC: never the best one, a starred, shiny or item-holding one, or one that cannot be transferred. */
    SPARES("Spares"),
    /** Spares only of a species whose whole evolution line the player owns right now. */
    FULL_LINES("Spares, whole line owned"),
}

object PcSpares {
    /**
     * The ids of the spare copies in the PC. Copies are grouped by species and form, and by gender too where the line
     * evolves by gender (Combee, Kirlia, Snorunt), so the only female is never a spare. Within a group every copy but the
     * best one (highest level, then IVs, then the first caught) is a spare, leaving out shiny, starred and item-holding
     * ones and any [canTransfer] refuses, so everything returned can be transferred. Shiny copies do not count. Pokémon
     * in a party, a team or a helper's place count as copies but are never spares. With [fullLinesOnly], only species
     * whose every line member is owned now, anywhere.
     */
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

    /** Every species of the line [speciesId] is in, first form to last, branches included. */
    fun line(speciesId: Int): Set<Int> = setOf(Dex.lineRoot(speciesId)) + Dex.lineEvolutions(speciesId).map { it.to }
}
