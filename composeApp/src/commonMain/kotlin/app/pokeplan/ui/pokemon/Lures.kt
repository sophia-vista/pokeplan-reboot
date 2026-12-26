package app.pokeplan.ui.pokemon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.pokeplan.app.LureScope
import app.pokeplan.app.lureAt
import app.pokeplan.app.lureScopes
import app.pokeplan.app.useLure
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.pokemon.ActiveLure
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.LureKind
import app.pokeplan.core.pokemon.Lures
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.KeyLabel
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.PixelKey
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

private fun scopeLabel(model: AppModel, scope: String): String = model.store.lureScopes().firstOrNull { it.id == scope }?.label ?: "Not in use"

private fun findsLeft(left: Int) = if (left == 1) "1 find left" else "$left finds left"

@Composable
private fun LureRow(model: AppModel, lure: ActiveLure) {
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.S).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
        ItemIcon(lure.itemId, size = Sizes.IconL, description = null)
        Column(Modifier.weight(1f)) {
            Text(Items.name(lure.itemId), style = MaterialTheme.typography.bodyLarge)
            Text("${scopeLabel(model, lure.scope)}, ${findsLeft(lure.left)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
}

@Composable
internal fun ActiveLures(model: AppModel, lures: List<ActiveLure>) {
    if (lures.isEmpty()) return
    SectionLabel("Lures at work")
    TextBox { Column { lures.forEach { LureRow(model, it) } } }
}

@Composable
internal fun LuresAtWork(model: AppModel, module: LifeModule) {
    val scopes = model.store.lureScopes()
    val lures = model.data.player.lures.filter { l ->
        l.scope == Lures.ALL || l.scope == module.id || scopes.any { it.id == l.scope && (it.module == module || l.scope == Lures.OUTBREAK) }
    }
    ActiveLures(model, lures)
}

private fun noMatch(itemId: String, scope: LureScope): String? {
    val spec = Lures.specOf(itemId) ?: return null
    val module = scope.module ?: return null
    if (spec.kind != LureKind.TYPE || !spec.sure) return null
    val type = PokemonType.valueOf(spec.value)
    if (Lures.livesIn(type, module.region)) return null
    return "No ${type.name.lowercase()} type lives in the ${module.region.label}, so finds come from another region."
}

@Composable
internal fun LureSetup(model: AppModel, itemId: String, close: () -> Unit) {
    model.data
    val scopes = model.store.lureScopes()
    var chosen by remember(itemId) { mutableStateOf(Lures.ALL) }
    val scope = scopes.firstOrNull { it.id == chosen } ?: scopes.first()
    val busy = model.store.lureAt(itemId, scope.id)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Where should it work?", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        PillFlow {
            scopes.filter { it.id == Lures.ALL || it.id == it.module?.id || it.id == Lures.OUTBREAK }.forEach { s ->
                ScopeKey(s.label, s.id == scope.id || (s.module != null && s.module == scope.module)) { chosen = s.id }
            }
        }
        val module = scope.module
        val narrower = scopes.filter { it.module == module && module != null && it.id != module.id }
        if (module != null && narrower.isNotEmpty()) {
            Text("In ${module.label}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PillFlow {
                ScopeKey("All of it", scope.id == module.id) { chosen = module.id }
                narrower.forEach { s -> ScopeKey(s.label, s.id == scope.id) { chosen = s.id } }
            }
        }
        val note = if (busy != null) "${Items.name(busy.itemId)} is already at work there." else noMatch(itemId, scope) ?: "Lasts for the next ${Lures.LENGTH} finds there."
        Text(note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (busy == null) PixelButton("Use Lure", {
            if (model.store.useLure(itemId, scope.id)) { model.effect(Sfx.ITEM_GET); model.say("${Items.name(itemId)} is at work"); close() }
        }, Modifier.fillMaxWidth(), compact = true)
    }
}

@Composable
private fun ScopeKey(label: String, on: Boolean, select: () -> Unit) {
    PixelKey(select, Modifier.semantics { selected = on }, key = if (on) Pixel.Blue else Pixel.InkSoft, selected = on, compact = true) { look -> KeyLabel(label, look) }
}
