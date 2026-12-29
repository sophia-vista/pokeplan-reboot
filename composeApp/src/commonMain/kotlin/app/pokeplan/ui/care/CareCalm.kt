package app.pokeplan.ui.care

import app.pokeplan.ui.gear.formatHms
import app.pokeplan.ui.screens.stillMotion
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.platform.LocalDensity
import app.pokeplan.ui.theme.drawPixelRing
import app.pokeplan.ui.theme.drawPixelDisc
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Canvas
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
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.app.careBuddy

private const val BREATHE_IN_MILLIS = 4_000
private const val BREATH_MILLIS = 10_000
private const val BREATH_TOP = 79
private const val BREATH_BOTTOM = 338
private const val BREATH_DROP = 408 - BREATH_BOTTOM
private const val BREATH_ICON_X = 18
private const val BREATH_ICON_RISE = 22
private const val BREATH_SIDE = 44
private const val BREATH_SIDE_RISE = 132
private const val BREATH_LEAD_RISE = 94

@Composable
internal fun CalmStage(model: AppModel, openPokemon: (String) -> Unit) {
    var seconds by model::calmBreakSeconds
    CareScene(model, openPokemon, CareStage.CALM)
    CareMethodBox(model, app.pokeplan.core.life.PokemonMethod.HOT_SPRING)
    model.calmBreakResult?.let { line -> GroupBox { Text(line, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }
    FormBox {
        FormStack {
            PixelChoice(listOf(60, 120), seconds, { if (it == 60) "1 minute" else "2 minutes" }, { s -> if (s != null) seconds = s }, label = "How long", key = ModuleAccent.CARE.accent)
            FormSave("Start", { model.calmBreakResult = null; model.haptic(); model.effect(Sfx.CALM_BREAK_START); model.calmBreakStartedAt = model.now }, ModuleAccent.CARE.accent)
        }
    }
}

@Composable
internal fun BreathPage(model: AppModel) {
    val care = model.care
    val reduce = model.stillMotion()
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
    val left = (seconds - (elapsed / 1000).toInt()).coerceAtLeast(0)
    val pixel = springPixel()
    val art = with(LocalDensity.current) { pixel.toDp() }
    Column(Modifier.fillMaxSize().background(Pixel.Hush)) {
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Box(Modifier.fillMaxWidth().height(art * (BREATH_BOTTOM - BREATH_TOP))) {
                SpringScene(Modifier.matchParentSize(), pixel, drop = BREATH_DROP)
                Visitors.meadow(model.careData.visitors).take(2).forEachIndexed { i, v ->
                    val name = Dex.species(v.speciesId).name
                    AnimatedSprite(
                        Dex.form(v.formIdentifier)?.id ?: Dex.defaultForm(v.speciesId).id, false, name,
                        Modifier.align(Alignment.BottomCenter).offset(x = art * (if (i == 0) -BREATH_SIDE else BREATH_SIDE), y = -art * BREATH_SIDE_RISE),
                        size = 72.dp, animate = !reduce, fixedScale = pixel, soak = true, ground = 0.dp, cosmetic = CosmeticForms.visitorArtKey(v.speciesId, v.id),
                    )
                }
                if (buddy != null) {
                    AnimatedSprite(
                        buddy.shownForm.id, buddy.isShiny, "${buddy.nickname}, resting", Modifier.align(Alignment.BottomCenter).offset(y = -art * BREATH_LEAD_RISE),
                        size = 120.dp, animate = !reduce, fixedScale = pixel,
                        action = if (breathing) SpriteAction.DEEP_BREATH else SpriteAction.SLEEP,
                        actionKey = wake, onActionDone = { breathing = false }, soak = true, ground = 0.dp, cosmetic = CosmeticForms.artKey(buddy),
                    )
                    StatusIcon(StatusKind.SLEEP, pixel, Modifier.align(Alignment.BottomCenter).offset(x = art * BREATH_ICON_X, y = -art * (BREATH_LEAD_RISE + BREATH_ICON_RISE)), loop = true, animate = !reduce)
                }
            }
            Spacer(Modifier.weight(1f))
            BreathCircle(inhale, still = reduce)
            Text(if (inhale) "Breathe in" else "Breathe out", style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Text("${formatHms(left.toLong())} left", style = MaterialTheme.typography.bodyMedium, color = Pixel.HushInk)
            Spacer(Modifier.weight(1f))
        }
        PageFoot { PixelButton("End", { finish((elapsed / 1000).toInt()) }, Modifier.weight(1f), Pixel.InkSoft) }
    }
}

@Composable
private fun BreathCircle(inhale: Boolean, still: Boolean) {
    val target = if (still || inhale) 1f else 0.55f
    val scale by animateFloatAsState(target, tween(if (still) 0 else if (inhale) BREATHE_IN_MILLIS else BREATH_MILLIS - BREATHE_IN_MILLIS))
    Canvas(Modifier.size(160.dp)) {
        val radius = size.minDimension / 2 * (if (still) 0.8f else scale)
        val center = Offset(size.width / 2, size.height / 2)
        drawPixelDisc(Color.White.copy(alpha = 0.18f), center, radius)
        drawPixelRing(Color.White, center, radius, 4.dp.toPx())
    }
}
