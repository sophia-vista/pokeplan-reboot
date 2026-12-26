package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.FormRoutes
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.dex.FormKind
import kotlin.random.Random

object RegionalForms {
    fun layer(form: FormInfo): WorldLayer? = when {
        form.kind == FormKind.REGIONAL -> when {
            form.identifier.endsWith("-alola") -> WorldLayer.ALOLA
            form.identifier.endsWith("-galar") -> WorldLayer.GALAR
            form.identifier.endsWith("-hisui") -> WorldLayer.HISUI
            form.identifier.contains("-paldea") -> WorldLayer.PALDEA
            else -> null
        }
        form.identifier == "basculin-white-striped" -> WorldLayer.HISUI
        else -> null
    }

    fun inLayer(speciesId: Int, layer: WorldLayer): List<FormInfo> =
        Dex.formsOf(speciesId).filter { layer(it) == layer }

    fun missing(speciesId: Int, layer: WorldLayer, have: Set<String>): List<FormInfo> = inLayer(speciesId, layer).filter { it.identifier !in have }

    fun formFor(speciesId: Int, layer: WorldLayer, random: Random, have: Set<String> = emptySet()): String? {
        val forms = missing(speciesId, layer, have).ifEmpty { inLayer(speciesId, layer) }
        if (forms.isNotEmpty()) return forms[random.nextInt(forms.size)].identifier
        val base = Dex.defaultForm(speciesId)
        return FormRoutes.rollVariant(speciesId, base, random).takeIf { it.identifier != base.identifier }?.identifier
    }

    fun displayName(speciesId: Int, formIdentifier: String?): String =
        formIdentifier?.let { Dex.form(it)?.name } ?: Dex.species(speciesId).name
}
