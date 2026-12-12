package app.pokeplan.app

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.OwnedPokemon

/** How the PC marks duplicates (`POKEMON_ECOSYSTEM.md` 6.5.1; owner, 12 December 2026). */
enum class PcHighlight(val label: String) {
    OFF("Off"),
    /** Every spare copy: never the best one, a starred one, a shiny one or one that cannot be transferred. */
    SPARES("Spares"),
    /** Spares only of a species whose whole evolution line the player owns right now. */
    FULL_LINES("Spares, whole line owned"),
}

object PcSpares {
    /**
     * The ids of the spare copies: within one species and form (shiny copies are never spares and do not count), every
     * copy but the best one (highest level, then IVs, then the first caught), leaving out starred ones and any [canTransfer]
     * refuses, so everything returned can be transferred. With [fullLinesOnly], only species whose every line member is
     * owned now, anywhere (PC, party, World, Gear).
     */
    fun of(d: AppData, fullLinesOnly: Boolean, canTransfer: (String) -> Boolean): Set<String> {
        val all = d.player.pokemon
        val owned = if (fullLinesOnly) all.mapTo(mutableSetOf()) { it.speciesId } else emptySet()
        val best = compareBy<OwnedPokemon> { it.level }.thenBy { it.ivs.total }.thenByDescending { it.caughtAtMillis }
        return all.asSequence().filter { !it.isShiny }.groupBy { it.speciesId to it.formIdentifier }.values
            .filter { it.size > 1 && (!fullLinesOnly || owned.containsAll(line(it.first().speciesId))) }
            .flatMap { copies ->
                val keep = copies.maxWith(best).id
                copies.filter { it.id != keep && it.id !in d.favorites && canTransfer(it.id) }.map { it.id }
            }.toSet()
    }

    /** Every species of the line [speciesId] is in, first form to last, branches included. */
    fun line(speciesId: Int): Set<Int> = setOf(Dex.lineRoot(speciesId)) + Dex.lineEvolutions(speciesId).map { it.to }
}
