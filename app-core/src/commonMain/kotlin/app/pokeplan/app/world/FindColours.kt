package app.pokeplan.app.world

import app.pokeplan.app.AppData
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormKind
import app.pokeplan.core.pokemon.Shiny
import app.pokeplan.world.Find
import app.pokeplan.world.RegionalForms

internal object FindColours {
    fun stamp(before: AppData, after: AppData): AppData {
        if (after.world.finds === before.world.finds) return after
        val known = before.world.finds.toSet()
        if (after.world.finds.all { it.shinyChance != null || it in known }) return after
        return after.copy(world = after.world.copy(finds = after.world.finds.map { if (it.shinyChance != null || it in known) it else colour(after, it) }))
    }

    private fun colour(data: AppData, find: Find): Find {
        val needs = data.player.needs()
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
