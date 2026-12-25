package app.pokeplan.app.world

import app.pokeplan.app.AppData
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormKind
import app.pokeplan.core.pokemon.CollectionNeeds
import app.pokeplan.core.pokemon.Shiny
import app.pokeplan.world.Find
import app.pokeplan.world.RegionalForms

internal object FindColours {
    fun stamp(before: AppData, after: AppData): AppData {
        if (after.world.finds === before.world.finds) return after
        val known = before.world.finds.toSet()
        if (after.world.finds.all { it.shinyChance != null || it in known }) return after
        val since = HashMap(after.player.metSinceShiny)
        val needs = CollectionNeeds(since)
        after.player.pokemon.forEach { needs.add(it) }
        val finds = after.world.finds.map { find ->
            val stamped = if (find.shinyChance != null || find in known) find else colour(needs, find)
            val form = stamped.formIdentifier ?: Dex.defaultForm(stamped.speciesId).identifier
            val shiny = stamped.shiny
            needs.add(stamped.speciesId, form, null, false, shiny)
            if (shiny) since.remove(stamped.speciesId) else since[stamped.speciesId] = (since[stamped.speciesId] ?: 0) + 1
            stamped
        }
        return after.copy(world = after.world.copy(finds = finds))
    }

    private fun colour(needs: CollectionNeeds, find: Find): Find {
        val form = find.formIdentifier?.let { Dex.form(it) }
        if (form == null || form.kind != FormKind.REGIONAL) {
            return find.copy(shinyChance = Shiny.chance(Find.SHINY_MINUTES, growth = needs.growth(find.speciesId)))
        }
        val forms = RegionalForms.layer(form)?.let { RegionalForms.inLayer(find.speciesId, it) }.orEmpty()
        val wanted = needs.missingFirst(find.speciesId, forms) { listOf(it.identifier) }
        val chosen = if (form in wanted || wanted.isEmpty()) form else wanted.first()
        return find.copy(formIdentifier = chosen.identifier, shinyChance = Shiny.chance(Find.SHINY_MINUTES, growth = needs.formGrowth(find.speciesId, chosen.identifier)))
    }
}
