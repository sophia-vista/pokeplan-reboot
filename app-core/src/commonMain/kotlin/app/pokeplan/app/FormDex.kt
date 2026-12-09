package app.pokeplan.app

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.dex.FormKind
import app.pokeplan.core.dex.Gender
import app.pokeplan.core.pokemon.FormRoutes
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon

object FormDex {
    fun counts(form: FormInfo): Boolean = form.kind in COUNTED || FormRoutes.counts(form)

    fun formsOf(p: OwnedPokemon): List<FormInfo> {
        val all = Dex.formsOf(p.speciesId)
        return listOf(p.form) +
            all.filter { it.kind == FormKind.GENDER && p.gender == Gender.FEMALE } +
            all.filter { it.kind == FormKind.MEGA && p.heldItem == Items.megaStone(it.identifier) } +
            listOfNotNull(FormRoutes.heldForm(p))
    }

    /** The form ids the owned Pokémon hold, the shiny ones among them, and the species with a shiny owned. */
    class Owned(val owned: List<OwnedPokemon>, val caught: Set<Int>, val shiny: Set<Int>, val shinySpecies: Set<Int>)

    private var last: Owned? = null // a benign race: the worst case is one extra scan

    /** Computed once per owned list (the last one is kept, matched by reference), so many lookups over one unchanged list scan it only once. */
    fun ownedSets(owned: List<OwnedPokemon>): Owned {
        last?.let { if (it.owned === owned) return it }
        val caught = owned.flatMap { p -> formsOf(p).map { it.id } }.toSet()
        val shiny = owned.filter { it.isShiny }.flatMap { p -> formsOf(p).map { it.id } }.toSet()
        val shinySpecies = owned.filter { it.isShiny }.map { it.speciesId }.toSet()
        return Owned(owned, caught, shiny, shinySpecies).also { last = it }
    }

    fun record(data: AppData): AppData {
        val sets = ownedSets(data.player.pokemon)
        val forms = sets.caught
        val shiny = sets.shiny
        if (data.caughtForms.containsAll(forms) && data.shinyForms.containsAll(shiny)) return data
        return data.copy(caughtForms = data.caughtForms + forms, shinyForms = data.shinyForms + shiny)
    }

    fun caught(data: AppData, form: FormInfo): Boolean = caught(data, form, ownedSets(data.player.pokemon))

    fun shiny(data: AppData, form: FormInfo): Boolean = shiny(data, form, ownedSets(data.player.pokemon))

    fun caught(data: AppData, form: FormInfo, sets: Owned): Boolean =
        form.id in data.caughtForms || form.id in sets.caught ||
            (form.kind == FormKind.DEFAULT && form.speciesId in data.player.caught && unrecorded(data, form.speciesId, data.caughtForms, shiny = false))

    fun shiny(data: AppData, form: FormInfo, sets: Owned): Boolean =
        form.id in data.shinyForms || form.id in sets.shiny ||
            (form.kind == FormKind.DEFAULT && form.speciesId in data.shinySpecies && unrecorded(data, form.speciesId, data.shinyForms, shiny = true))

    private fun unrecorded(data: AppData, speciesId: Int, record: Set<Int>, shiny: Boolean): Boolean =
        Dex.formsOf(speciesId).none { it.id in record } && data.player.pokemon.none { it.speciesId == speciesId && (!shiny || it.isShiny) }

    private val COUNTED = setOf(FormKind.DEFAULT, FormKind.REGIONAL, FormKind.GENDER, FormKind.MEGA)
}
