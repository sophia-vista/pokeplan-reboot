package app.pokeplan.core.special

import app.pokeplan.core.dex.FormKind
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random

object SpecialMeetings {
    fun shinyChance(metSinceShiny: Int): Double = (0.02 + 0.08 * metSinceShiny).coerceAtMost(1.0)

    fun worldShinyChance(metSinceShiny: Int): Double = if (metSinceShiny >= 49) 1.0 else (metSinceShiny + 1) / 100.0

    fun owns(owned: List<OwnedPokemon>, speciesId: Int, form: String, shiny: Boolean): Boolean {
        val regional = app.pokeplan.core.dex.Dex.form(form)?.kind == FormKind.REGIONAL
        return owned.any {
            it.speciesId == speciesId && it.isShiny == shiny &&
                if (regional) it.formIdentifier == form else it.form.kind != FormKind.REGIONAL
        }
    }

    fun joins(owned: List<OwnedPokemon>, speciesId: Int, form: String, shiny: Boolean): Boolean =
        shiny || !owns(owned, speciesId, form, false)

    private fun need(owned: List<OwnedPokemon>, speciesId: Int): Int {
        val form = app.pokeplan.core.dex.Dex.defaultForm(speciesId).identifier
        return when {
            !owns(owned, speciesId, form, false) -> 0
            !owns(owned, speciesId, form, true) -> 1
            else -> 2
        }
    }

    fun offer(owned: List<OwnedPokemon>, speciesIds: List<Int>, count: Int, rng: Random): List<Int> =
        speciesIds.shuffled(rng).sortedBy { need(owned, it) }.take(count)
}
