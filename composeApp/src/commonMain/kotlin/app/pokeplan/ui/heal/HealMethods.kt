package app.pokeplan.ui.heal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import app.pokeplan.core.life.Encounter
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.heal.HealRules
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.pokemon.rewardsOn
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.app.encounters
import app.pokeplan.app.methodProgress

private val PokemonMethod.icon: String
    get() = when (this) {
        PokemonMethod.SAFARI_ZONE -> "safari-ball"
        PokemonMethod.POKE_RADAR -> "poke-radar"
        PokemonMethod.POKEMON_SLEEP -> "heal-ball"
        PokemonMethod.FISHING_ROD -> "old-rod"
        else -> "egg"
    }

private fun figureOf(method: PokemonMethod, progress: Int): String =
    if (method == PokemonMethod.SAFARI_ZONE) "${grouped(progress * HealRules.STEPS_PER_REWARD)} of ${grouped(method.needed * HealRules.STEPS_PER_REWARD)} steps"
    else "$progress of ${method.needed} ${method.action}"

@Composable
internal fun HealPokemon(model: AppModel, vararg methods: PokemonMethod) {
    model.data
    val waiting = model.store.encounters(LifeModule.HEAL)
    val counting = rewardsOn(model, LifeModule.HEAL)
    val shown = methods.filter { m -> counting || waiting.any { it.method == m } }
    if (shown.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        SectionLabel("Pok\u00e9mon")
        shown.forEach { HealMethodRow(model, it) }
    }
}

@Composable
private fun HealMethodRow(model: AppModel, method: PokemonMethod) {
    val store = model.store
    val waiting = store.encounters(LifeModule.HEAL).filter { it.method == method }
    val next = waiting.firstOrNull { it.isReady(store.nowMillis) }
    val coming = waiting.firstOrNull { !it.isReady(store.nowMillis) }
    Column {
        if (next != null) MethodLine(method.icon, method.ready, method.label) { model.encounterOpen = next.id }
        else if (coming != null) Coming(method, coming, store.nowMillis)
        else if (rewardsOn(model, LifeModule.HEAL)) {
            val progress = store.methodProgress(method).coerceAtMost(method.needed)
            Meter(method.icon, method.label, figureOf(method, progress), progress.toFloat() / method.needed)
        }
        if (method == PokemonMethod.FISHING_ROD && waiting.isEmpty()) Text("The first drink of a day casts the line.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
private fun Coming(method: PokemonMethod, encounter: Encounter, now: Long) {
    val minutes = ((encounter.readyAtMillis - now + 59_999) / 60_000).coerceAtLeast(1)
    if (method == PokemonMethod.POKEMON_CENTER) MethodLine(method.icon, method.label, "Hatches in $minutes min")
    else MethodLine(method.icon, "Something is nibbling", "${method.label}, $minutes min")
}

@Composable
private fun MethodLine(icon: String, title: String, detail: String, onClick: (() -> Unit)? = null) {
    Column {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target)
                .let { if (onClick != null) it.clickable(onClickLabel = "See who it is", role = Role.Button, onClick = onClick) else it }
                .padding(vertical = Spacing.S),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            ItemIcon(icon, description = null)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            if (onClick != null) app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L)
        }
        HorizontalDivider(color = Pixel.Border)
    }
}

@Composable
internal fun WaitingLine(model: AppModel) {
    model.data
    val ready = model.store.encounters(LifeModule.HEAL).filter { it.isReady(model.store.nowMillis) }
    val first = ready.firstOrNull() ?: return
    val names = ready.map { it.method.label }.distinct().mapIndexed { i, n -> if (i == 0 || n.startsWith("Pok")) n else n.lowercase() }.joinToString(", ")
    Column {
        HorizontalDivider(color = Pixel.Border)
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clickable(role = Role.Button) { model.openMethod(first.method) }.padding(vertical = Spacing.S),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            ItemIcon(first.method.icon, description = null)
            Column(Modifier.weight(1f)) {
                Text(if (ready.size == 1) "1 Pok\u00e9mon is waiting" else "${ready.size} Pok\u00e9mon are waiting", style = MaterialTheme.typography.bodyLarge)
                Text(names, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L)
        }
    }
}

private fun AppModel.openMethod(method: PokemonMethod) {
    healGoalsOpen = false
    healAdd = false
    healWellnessTab = when (method) {
        PokemonMethod.POKEMON_SLEEP -> 4
        PokemonMethod.FISHING_ROD -> 1
        else -> 0
    }
    healSection = when (method) {
        PokemonMethod.SAFARI_ZONE, PokemonMethod.POKE_RADAR -> HealSection.ACTIVITY
        PokemonMethod.POKEMON_CENTER -> HealSection.RECORDS
        else -> HealSection.WELLNESS
    }
}
