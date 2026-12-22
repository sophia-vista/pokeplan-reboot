package app.pokeplan.ui.pokemon

import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.life.Encounter
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.SceneImage
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

/** The real scene (assets/scenes) each method plays in. */
internal val PokemonMethod.scene: String get() = when (this) {
    PokemonMethod.MYSTERY_GIFT -> "city"
    PokemonMethod.HONEY_TREE -> "forest"
    PokemonMethod.POKE_RADAR -> "route"
    PokemonMethod.GIMMIGHOUL_COINS -> "dampcave"
    PokemonMethod.SECRET_BASE -> "mountain"
    PokemonMethod.SNAP -> "beach"
}

private val LifeModule.accent get() = when (this) {
    LifeModule.PLAN -> ModuleAccent.PLAN.accent
    LifeModule.CARE -> ModuleAccent.CARE.accent
    LifeModule.HEAL -> ModuleAccent.HEAL.accent
    LifeModule.MINT -> ModuleAccent.MINT.accent
    LifeModule.BASE -> ModuleAccent.BASE.accent
    LifeModule.LINK -> ModuleAccent.LINK.accent
}

/** Whether finished work in [module] brings Pokémon. PLAN and CARE keep the choice in the save's settings, the others in their own store. */
internal fun rewardsOn(model: AppModel, module: LifeModule): Boolean = when (module) {
    LifeModule.HEAL -> model.healData.settings.fieldResearch
    LifeModule.MINT -> model.mintData.settings.progression
    LifeModule.BASE -> model.baseData.settings.progression
    LifeModule.LINK -> model.linkData.settings.postcardTrail
    else -> model.store.earns(module)
}

/** The box above a module's party: the Pokémon its method brought, or how close the next one is. The same in all six (ecosystem 10.1A). */
@Composable
internal fun MethodPanel(model: AppModel, module: LifeModule, line: Boolean = false) {
    model.data
    val store = model.store
    val method = PokemonMethod.of(module)
    val waiting = store.encounters(module)
    val ready = waiting.filter { it.isReady(store.nowMillis) }
    val counting = method.needed > 1 && rewardsOn(model, module)
    if (waiting.isEmpty() && !counting) return
    // While there is only a count to show, a page may ask for it as one line (CARE's Today). A Pokémon on the way still gets its box.
    if (line && waiting.isEmpty()) {
        Column {
            HorizontalDivider(color = Pixel.Border)
            Row(Modifier.fillMaxWidth().padding(vertical = Spacing.M).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                Text(method.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text("${store.methodProgress(method).coerceAtMost(method.needed)} of ${method.needed} ${method.action}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
        return
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle(method.label)
            val next = ready.firstOrNull()
            if (next != null) EncounterScene(model, next)
            else waiting.firstOrNull()?.let { e ->
                val minutes = ((e.readyAtMillis - store.nowMillis + 59_999) / 60_000).coerceAtLeast(1)
                Text("Someone comes to the tree in $minutes min", style = MaterialTheme.typography.bodyMedium)
            }
            if (ready.size > 1) Text("${ready.size - 1} more waiting", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (counting) {
                val progress = store.methodProgress(method).coerceAtMost(method.needed)
                val line = "$progress of ${method.needed} ${method.action}"
                Text(if (waiting.isEmpty()) line else "Next: $line", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                PixelBar(progress.toFloat() / method.needed, color = module.accent, label = line)
            }
        }
    }
}

@Composable
private fun EncounterScene(model: AppModel, e: Encounter) {
    val pick = e.options.size > 1
    Text(if (pick) "${e.method.ready}. Choose one." else "${e.method.ready}.", style = MaterialTheme.typography.bodyMedium)
    Box(Modifier.fillMaxWidth().height(SCENE_HEIGHT).clip(PixelShape)) {
        SceneImage(e.method.scene, Modifier.fillMaxSize(), scale = 1, drop = SCENE_DROP)
        Row(Modifier.fillMaxSize().padding(bottom = Spacing.S), verticalAlignment = Alignment.Bottom) {
            e.options.forEach { option ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                    val form = Dex.form(option.formIdentifier) ?: Dex.defaultForm(option.speciesId)
                    AnimatedSprite(form.id, false, Dex.species(option.speciesId).name, size = Sizes.SpriteM, animate = !model.data.settings.reduceMotion, ground = 4.dp)
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        e.options.forEach { option ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(Dex.species(option.speciesId).name, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, maxLines = 1)
                PixelButton(if (pick) "Choose" else "Meet", {
                    if (model.store.meet(e.id, option.speciesId) != null) { model.effect(Sfx.ITEM_GET); model.haptic(); model.cry(option.speciesId) }
                }, Modifier.fillMaxWidth(), e.method.module.accent, compact = true)
            }
        }
    }
}

private val SCENE_HEIGHT = 144.dp

/** Art pixels cut off the bottom of a scene, so its trees, cliffs or sea show behind the Pokémon and not only the ground. */
private const val SCENE_DROP = 150
