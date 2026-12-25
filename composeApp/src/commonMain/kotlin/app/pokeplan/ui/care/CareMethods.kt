package app.pokeplan.ui.care

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.life.Encounter
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.pokemon.rewardsOn
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.app.encounters
import app.pokeplan.app.meet
import app.pokeplan.app.methodProgress

internal fun careFound(model: AppModel, method: PokemonMethod): Encounter? =
    model.store.encounters(LifeModule.CARE).firstOrNull { it.method == method && it.isReady(model.store.nowMillis) }

private val PokemonMethod.verb: String get() = if (this == PokemonMethod.DREAM_WORLD) "Befriend" else "Meet"

private fun foundLine(method: PokemonMethod, name: String): String =
    if (method == PokemonMethod.DREAM_WORLD) "$name is dreaming here." else "$name strolled in."

@Composable
internal fun CareMethodBox(model: AppModel, method: PokemonMethod) {
    model.data
    val store = model.store
    val found = careFound(model, method)
    val counting = rewardsOn(model, LifeModule.CARE)
    if (found == null && !counting) return
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle(method.label)
            if (found != null) {
                val speciesId = found.options.first().speciesId
                Text(foundLine(method, Dex.species(speciesId).name), style = MaterialTheme.typography.bodyLarge)
                PixelButton(method.verb, {
                    if (store.meet(found.id, speciesId) != null) { model.effect(Sfx.ITEM_GET); model.haptic(); model.cry(speciesId) }
                }, Modifier.fillMaxWidth(), ModuleAccent.CARE.accent, main = true)
            }
            if (counting) {
                val progress = store.methodProgress(method).coerceAtMost(method.needed)
                val line = "$progress of ${method.needed} ${method.action}"
                Text(if (found == null) line else "Next: $line", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                PixelBar(progress.toFloat() / method.needed, color = ModuleAccent.CARE.accent, label = line)
            }
        }
    }
}

@Composable
internal fun CareFoundRows(model: AppModel) {
    model.data
    listOf(PokemonMethod.HOT_SPRING to CareSection.CALM, PokemonMethod.DREAM_WORLD to CareSection.DREAM).forEach { (method, section) ->
        if (careFound(model, method) == null) return@forEach
        Column {
            HorizontalDivider(color = Pixel.Border)
            Row(
                Modifier.fillMaxWidth().clickable(onClickLabel = "Go to ${method.label}", role = Role.Button) { model.careSection = section }.heightIn(min = Spacing.Target),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                Text(method.ready, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L)
            }
        }
    }
}
