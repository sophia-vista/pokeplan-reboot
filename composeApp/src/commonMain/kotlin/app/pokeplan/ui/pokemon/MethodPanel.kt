package app.pokeplan.ui.pokemon

import app.pokeplan.ui.screens.stillMotion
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.pokeplan.core.pokemon.ApricornBall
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
import app.pokeplan.ui.NpcStrip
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
import app.pokeplan.app.encounters
import app.pokeplan.app.meet
import app.pokeplan.app.methodProgress

internal val PokemonMethod.scene: String get() = when (this) {
    PokemonMethod.MYSTERY_GIFT -> "city"
    PokemonMethod.HONEY_TREE -> "forest"
    PokemonMethod.POKE_RADAR -> "route"
    PokemonMethod.GIMMIGHOUL_COINS -> "dampcave"
    PokemonMethod.BILL_TRADE -> "city"
    PokemonMethod.SECRET_BASE -> "mountain"
    PokemonMethod.SNAP -> "beach"
    PokemonMethod.UNOWN -> "dampcave"
    PokemonMethod.HOT_SPRING -> "spring"
    PokemonMethod.DREAM_WORLD -> "forest"
    PokemonMethod.ROTOM -> "city"
    PokemonMethod.POKEBLOCK -> "forest"
    PokemonMethod.SAFARI_ZONE -> "meadow"
    PokemonMethod.POKEMON_SLEEP -> "forest"
    PokemonMethod.FISHING_ROD -> "beach"
    PokemonMethod.POKEMON_CENTER -> "spring"
}

internal val LifeModule.accent get() = when (this) {
    LifeModule.PLAN -> ModuleAccent.PLAN.accent
    LifeModule.CARE -> ModuleAccent.CARE.accent
    LifeModule.HEAL -> ModuleAccent.HEAL.accent
    LifeModule.MINT -> ModuleAccent.MINT.accent
    LifeModule.BASE -> ModuleAccent.BASE.accent
    LifeModule.LINK -> ModuleAccent.LINK.accent
}

internal fun rewardsOn(model: AppModel, module: LifeModule): Boolean = when (module) {
    LifeModule.HEAL -> model.healData.settings.fieldResearch
    LifeModule.MINT -> model.mintData.settings.progression
    LifeModule.BASE -> model.baseData.settings.progression
    LifeModule.LINK -> model.linkData.settings.postcardTrail
    else -> model.store.earns(module)
}

@Composable
internal fun MethodPanel(model: AppModel, module: LifeModule, line: Boolean = false, found: Boolean? = null) {
    if (found == true) app.pokeplan.ui.mint.OutbreakPanel(model, module)
    if (found != true) LuresAtWork(model, module)
    PokemonMethod.entries.filter { it.module == module && it !in ON_THEIR_OWN_PAGE }.forEach { MethodPanel(model, it, line, found) }
}

private val ON_THEIR_OWN_PAGE = setOf(PokemonMethod.HOT_SPRING, PokemonMethod.DREAM_WORLD)

@Composable
private fun MethodPanel(model: AppModel, method: PokemonMethod, line: Boolean, found: Boolean? = null) {
    model.data
    val store = model.store
    val module = method.module
    val waiting = store.encounters(module).filter { it.method == method }
    val ready = waiting.filter { it.isReady(store.nowMillis) }
    val started = method != PokemonMethod.UNOWN || store.methodProgress(method) > 0
    val counting = method.needed > 1 && started && rewardsOn(model, module)
    if (waiting.isEmpty() && !counting) return
    if (found != null && waiting.isNotEmpty() != found) return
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
    val next = ready.firstOrNull()
    if (next != null) {
        FoundRow(model, next.id, if (ready.size > 1) "${method.ready}. ${ready.size} waiting" else method.ready)
        if (!counting) return
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle(method.label)
            if (next == null) waiting.firstOrNull()?.let { e ->
                val minutes = ((e.readyAtMillis - store.nowMillis + 59_999) / 60_000).coerceAtLeast(1)
                Text(if (method == PokemonMethod.POKEBLOCK) "Someone comes to the block in $minutes min" else "Someone comes to the tree in $minutes min", style = MaterialTheme.typography.bodyMedium)
            }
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
internal fun EncounterScene(model: AppModel, e: Encounter) {
    val pick = e.options.size > 1
    val trade = e.method == PokemonMethod.BILL_TRADE
    Text(if (pick) "${e.method.ready}. Choose one." else "${e.method.ready}.", style = MaterialTheme.typography.bodyMedium)
    Box(Modifier.fillMaxWidth().height(SCENE_HEIGHT).clip(PixelShape)) {
        SceneImage(e.method.scene, Modifier.fillMaxSize(), scale = 1, drop = SCENE_DROP)
        Row(Modifier.fillMaxSize().padding(bottom = Spacing.S), verticalAlignment = Alignment.Bottom) {
            e.options.forEach { option ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                    val form = Dex.form(option.formIdentifier) ?: Dex.defaultForm(option.speciesId)
                    AnimatedSprite(form.id, false, Dex.species(option.speciesId).name, size = Sizes.SpriteM, animate = !model.stillMotion(), ground = 4.dp)
                }
            }
            if (trade) Box(Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                NpcStrip("kecleon-purple", "Trader", TRADER_TICKS, TRADER_PIXEL, !model.stillMotion(), Modifier.padding(bottom = Spacing.XS))
            }
        }
    }
    var ball by remember(e.id) { mutableStateOf<ApricornBall?>(null) }
    if (pick && !trade) BallPick(model, ball) { ball = it }
    fun accept(speciesId: Int) {
        if (model.store.meet(e.id, speciesId, ball) != null) { model.effect(Sfx.ITEM_GET); model.haptic(); model.cry(speciesId) }
    }
    if (trade) {
        val option = e.options.first()
        Text(Dex.species(option.speciesId).name, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Accept", { accept(option.speciesId) }, Modifier.weight(1f), e.method.module.accent, compact = true)
            PixelButton("Decline", { model.store.decline(e.id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        e.options.forEach { option ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(Dex.species(option.speciesId).name, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, maxLines = 1)
                PixelButton("Catch", { accept(option.speciesId) }, Modifier.fillMaxWidth(), e.method.module.accent, compact = true)
            }
        }
    }
}

private val SCENE_HEIGHT = Sizes.PageScene

private const val SCENE_DROP = 150
private const val TRADER_PIXEL = 3
private val TRADER_TICKS = listOf(40, 2, 6, 2)
