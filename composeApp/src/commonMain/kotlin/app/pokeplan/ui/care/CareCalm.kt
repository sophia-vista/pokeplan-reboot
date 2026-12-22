package app.pokeplan.ui.care

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.care.CareRules
import app.pokeplan.care.Visitors
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.StatusIcon
import app.pokeplan.ui.StatusKind
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

private const val BREATHE_IN_MILLIS = 4_000
private const val BREATH_MILLIS = 10_000
/** Art pixels below a running break's scene: the top of the spring shows. */
private const val BREATH_DROP = 150

/** Calm before a break: the hot spring with its visitors, how long, and Start. */
@Composable
internal fun CalmStage(model: AppModel, openPokemon: (String) -> Unit) {
    var seconds by model::calmBreakSeconds
    CareScene(model, openPokemon, CareStage.CALM)
    model.calmBreakResult?.let { line -> TextBox { Text(line, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }
    FormBox {
        FormStack {
            PixelChoice(listOf(60, 120), seconds, { if (it == 60) "1 minute" else "2 minutes" }, { s -> if (s != null) seconds = s }, label = "How long", key = ModuleAccent.CARE.accent)
            FormSave("Start", { model.calmBreakResult = null; model.haptic(); model.effect(Sfx.CALM_BREAK_START); model.calmBreakStartedAt = model.now }, ModuleAccent.CARE.accent)
        }
    }
}

/** A running break: only the scene, the breath in words, the count and what is left, with End at the foot (CARE.md). */
@Composable
internal fun BreathPage(model: AppModel) {
    val care = model.care
    val reduce = model.data.settings.reduceMotion
    val seconds = model.calmBreakSeconds
    val start = model.calmBreakStartedAt ?: return
    val buddy = model.store.careBuddy ?: model.data.player.buddy
    var wake by remember { mutableStateOf(0) }
    var breathing by remember { mutableStateOf(false) }

    fun finish(length: Int) {
        val short = length < CareRules.BREAK_MIN_SECONDS
        val paid = care.finishCalmBreak(length).isNotEmpty()
        model.calmBreakStartedAt = null
        buddy?.let { model.cry(it) }
        if (paid) model.effect(Sfx.CALM_BREAK_END)
        model.calmBreakResult = when {
            paid -> "A calm break, done. Well rested."
            short -> "That one was under a minute, so it doesn't earn anything. It still counts in Trends." // copy-ok: result
            else -> "This one earned nothing this time. It still counts in Trends." // copy-ok: result
        }
    }

    val elapsed = (model.now - start).coerceAtLeast(0)
    val timeUp = elapsed >= seconds * 1000L
    LaunchedEffect(timeUp) { if (timeUp) { if (elapsed > (seconds + 600) * 1000L) model.calmBreakStartedAt = null else finish(seconds) } }
    val breath = elapsed / BREATH_MILLIS
    LaunchedEffect(breath) { if (!reduce) { breathing = true; wake++ } }

    val into = (elapsed % BREATH_MILLIS).toInt()
    val inhale = into < BREATHE_IN_MILLIS
    // For eyes closed: one tick as the breath goes in, two as it goes out. The app's vibration switch still applies.
    val vibrate = model.careData.settings.breathVibrate
    LaunchedEffect(breath, inhale) {
        if (!vibrate) return@LaunchedEffect
        model.haptic()
        if (!inhale) { delay(180); model.haptic() }
    }
    DisposableEffect(vibrate) {
        if (vibrate) model.onBreathing?.invoke(true)
        onDispose { if (vibrate) model.onBreathing?.invoke(false) }
    }
    val count = 1 + (if (inhale) into else into - BREATHE_IN_MILLIS) / 1000
    val left = (seconds - (elapsed / 1000).toInt()).coerceAtLeast(0)
    val pixel = springPixel()
    Column(Modifier.fillMaxSize().background(Pixel.Hush)) {
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                // Higher up the spring than on Calm, so its rocks frame the water; two visitors keep the player company.
                SpringScene(Modifier.matchParentSize(), pixel, drop = BREATH_DROP)
                Visitors.meadow(model.careData.visitors).take(2).forEachIndexed { i, v ->
                    val name = Dex.species(v.speciesId).name
                    AnimatedSprite(
                        Dex.form(v.formIdentifier)?.id ?: Dex.defaultForm(v.speciesId).id, false, name,
                        Modifier.align(if (i == 0) Alignment.CenterStart else Alignment.CenterEnd).padding(horizontal = Spacing.XXL),
                        size = 72.dp, animate = !reduce, fixedScale = pixel,
                    )
                }
                if (buddy != null) {
                    AnimatedSprite(
                        buddy.form.id, buddy.isShiny, "${buddy.nickname}, resting", Modifier.align(Alignment.Center),
                        size = 120.dp, animate = !reduce, fixedScale = pixel,
                        action = if (breathing) SpriteAction.DEEP_BREATH else SpriteAction.SLEEP,
                        actionKey = wake, onActionDone = { breathing = false }, cosmetic = CosmeticForms.artKey(buddy),
                    )
                    StatusIcon(StatusKind.SLEEP, pixel, Modifier.align(Alignment.Center).offset(x = 36.dp, y = (-56).dp), loop = true, animate = !reduce)
                }
            }
            val words = if (inhale) "Breathe in" else "Breathe out"
            Text(words, style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Text("$count", style = MaterialTheme.typography.displaySmall, color = Color.White)
            Box(Modifier.padding(horizontal = Spacing.Page)) { BreathBar(into, still = reduce) }
            Text(if (left >= 60) "${left / 60} min ${left % 60} s left" else "$left s left", style = MaterialTheme.typography.bodyMedium, color = Pixel.HushInk)
        }
        PageFoot { PixelButton("End", { finish((elapsed / 1000).toInt()) }, Modifier.weight(1f), Pixel.InkSoft) }
    }
}

/** In for 4, out for 6: each part fills as it is breathed. */
@Composable
private fun BreathBar(into: Int, still: Boolean) {
    Row(Modifier.fillMaxWidth().semantics { contentDescription = "In for 4, out for 6" }, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        listOf(Triple("In 4", 0, BREATHE_IN_MILLIS), Triple("Out 6", BREATHE_IN_MILLIS, BREATH_MILLIS)).forEach { (label, from, to) ->
            val target = if (into < from) 0f else if (still) (if (into < to) 1f else 0f) else ((into - from + 1000f) / (to - from)).coerceAtMost(1f)
            val filled by animateFloatAsState(target, tween(if (still) 0 else 1000, easing = androidx.compose.animation.core.LinearEasing))
            Column(Modifier.weight((to - from).toFloat()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Box(Modifier.fillMaxWidth().height(8.dp).background(Pixel.HushInk.copy(alpha = 0.3f))) {
                    Box(Modifier.fillMaxWidth(filled).height(8.dp).background(Pixel.HushFill))
                }
                Text(label, style = MaterialTheme.typography.labelMedium, color = Pixel.HushInk)
            }
        }
    }
}
