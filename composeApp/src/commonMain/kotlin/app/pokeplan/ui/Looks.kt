package app.pokeplan.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pokeplan.composeapp.generated.resources.Res

internal data class Look(val formId: Int, val still: String?)

private var standins: Map<Int, Int>? = null
private var variants: Map<String, Int>? = null

private suspend fun idTable(path: String): List<Pair<String, Int>> = withContext(Dispatchers.Default) {
    orNull {
        Res.readBytes(path).decodeToString().lines().filter { '\t' in it }.map { it.substringBefore('\t') to it.substringAfter('\t').trim().toInt() }
    } ?: emptyList()
}

internal suspend fun standins(): Map<Int, Int> = standins
    ?: idTable("files/pmd/standins.tsv").associate { it.first.toInt() to it.second }.also { standins = it }

internal suspend fun variantIds(): Map<String, Int> = variants ?: idTable("files/pmd/variants.tsv").toMap().also { variants = it }

internal fun <T> Map<Int, T>.withStandins(standins: Map<Int, Int>): Map<Int, T> =
    this + standins.mapNotNull { (form, art) -> get(art)?.takeIf { form !in this }?.let { form to it } }

internal fun loadedVariantId(cosmetic: String): Int? = variants?.get(cosmetic)

internal fun loadedArtId(formId: Int, shiny: Boolean, cosmetic: String?): Int =
    cosmetic?.let { loadedVariantId(it) }?.takeIf { id -> loadedAnimations()?.get(id)?.shows(shiny) == true } ?: formId

private fun resolve(formId: Int, shiny: Boolean, cosmetic: String, sheets: Map<Int, Animation>, ids: Map<String, Int>, stills: Map<String, Boolean>): Look {
    val id = ids[cosmetic]?.takeIf { sheets[it]?.shows(shiny) == true }
    return when {
        id != null -> Look(id, null)
        cosmetic in stills -> Look(formId, cosmetic)
        else -> Look(formId, null)
    }
}

internal suspend fun look(formId: Int, shiny: Boolean, cosmetic: String?): Look =
    if (cosmetic == null) Look(formId, null) else resolve(formId, shiny, cosmetic, animations(), variantIds(), cosmeticArt())

private fun loadedLook(formId: Int, shiny: Boolean, cosmetic: String): Look? {
    val sheets = loadedAnimations() ?: return null
    val ids = variants ?: return null
    val stills = loadedCosmeticArt() ?: return null
    return resolve(formId, shiny, cosmetic, sheets, ids, stills)
}

@Composable
internal fun rememberLook(formId: Int, shiny: Boolean, cosmetic: String?): Look? {
    val asked = Triple(formId, shiny, cosmetic)
    val found by produceState<Pair<Any, Look>?>(null, formId, shiny, cosmetic) {
        if (cosmetic != null) value = asked to look(formId, shiny, cosmetic)
    }
    if (cosmetic == null) return Look(formId, null)
    return found?.takeIf { it.first == asked }?.second ?: loadedLook(formId, shiny, cosmetic)
}

internal suspend fun creditedId(formId: Int, cosmetic: String?): Int? =
    if (cosmetic == null || cosmetic !in cosmeticArt()) formId else variantIds()[cosmetic]
