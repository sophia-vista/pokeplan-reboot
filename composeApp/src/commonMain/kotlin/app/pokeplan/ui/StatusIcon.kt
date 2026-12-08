package app.pokeplan.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.decodeToImageBitmap
import pokeplan.composeapp.generated.resources.Res

/**
 * How long each frame of a Red Rescue Team status graphic stays up: the dungeon steps them every fourth engine frame
 * (`FrameUpdateDungeonStatusSprites` and `LoadStatusGraphics` in pret/pmd-red's `src/dungeon_pokemon_sprites.c`, frame / 4 over the graphic's frame count at 59.7275 fps), 67 ms.
 * The count of each strip below (burned 7, frozen 6, shield 13, taunted 8, confused 4, poisoned 16) is the one the game's `sStatusGfxInfo` gives.
 */
internal const val RESCUE_FRAME = 67L

/**
 * A bubble's strip. [ticks] are the game's own frame lengths in 1/60 s where Explorers of Sky's effect table has this animation (`rip/sky/effects/effects.tsv`:
 * the "!" is 1-0, the "?" 1-1); the others play at a steady [millis] a frame. [gap] is how many sprite pixels the strip's bottom edge floats above the
 * Pokémon's head point: 11 for the bubbles (the game anchors them 11 above it, `origin_y` 27 on a 16-pixel strip in `effects.tsv`), negative for the ducks, whose
 * ring is centred on the head.
 */
enum class StatusKind(val file: String, val frames: Int, val start: Int = 0, val millis: Long = 110, val cell: Int = 16, private val ticks: List<Int>? = null, val gap: Int = 11, val height: Int = cell, val repeats: Boolean = false, val flipsRight: Boolean = false) {
    ALERT("alert", 9, ticks = listOf(1, 1, 1, 2, 2, 4, 4, 4, 4)), QUESTION("question", 10, ticks = List(10) { 4 }), CROSS("cross", 9), SLEEP("sleep", 9, start = 3, millis = 220),
    ZAP("zap", 2, millis = 140, cell = 24), SWEAT("sweat", 2, millis = 300), TWINKLE("twinkle", 3, millis = 160, cell = 24),
    SKULL("rr-poison", 16, millis = RESCUE_FRAME), DUCKS("duck", 4, millis = RESCUE_FRAME, cell = 32, gap = -12),
    // The game's own ground emotes (`assets/status/emotes.tsv`, from Explorers of Sky's effect file 1 and `EFFECT_ANIMATION_INFO`): frame lengths in 1/60 s, and
    // [gap] = anchor y - strip height, the distance the strip's bottom floats above the head. [cell] is the strip's width here, [height] its own.
    JOYOUS("sky-joyous", 2, cell = 40, height = 24, ticks = listOf(10, 10), gap = 10, repeats = true),
    // [flipsRight]: the game plays a mirrored copy of these (EFFECT_SHOCKED_MIRRORED, EFFECT_ANGRY_MIRRORED) when the actor faces right: 58 + 38 + 22 of its 149 dated
    // uses follow a right-facing turn, against 12 of 307 for the plain one.
    SHOCKED("sky-shocked", 8, cell = 48, height = 24, ticks = listOf(4, 4, 1, 3, 1, 2, 2, 2), gap = 8, flipsRight = true),
    SWEAT_DROP("sky-sweat-drop", 5, cell = 24, height = 16, ticks = listOf(7, 7, 7, 7, 20), gap = 8),
    LAUGHING("sky-laughing", 4, cell = 48, height = 24, ticks = listOf(6, 6, 6, 2), gap = 9, repeats = true),
    ANGRY("sky-angry", 6, cell = 32, height = 16, ticks = listOf(6, 4, 2, 2, 2, 2), gap = 8, flipsRight = true),
    SWEAT_SIDES("sky-sweat-sides", 13, cell = 64, height = 24, ticks = List(13) { 2 }, gap = 7),
    EATING("sky-eating", 6, cell = 32, height = 16, ticks = List(6) { 3 }, gap = 4, repeats = true),
    HEARTS("sky-hearts", 26, cell = 48, height = 32, ticks = List(26) { 2 }, gap = -1),
    FLAME("flame", 7, millis = RESCUE_FRAME), SHIELD("shield", 13, millis = RESCUE_FRAME), FIST("fist", 8, millis = RESCUE_FRAME), ICE("ice", 6, millis = RESCUE_FRAME, cell = 32);

    /** How long frame [index] stays up. */
    fun millisAt(index: Int): Long = ticks?.let { it[index.coerceIn(0, it.lastIndex)] * 1000L / 60 } ?: millis
}

private val strips = mutableMapOf<StatusKind, ImageBitmap?>()

@Composable
fun StatusIcon(kind: StatusKind, pixel: Int, modifier: Modifier = Modifier, loop: Boolean = false, animate: Boolean = true, mirror: Boolean = false) {
    val strip = rememberCachedImage(strips, kind) { orNull { Res.readBytes("files/status/${kind.file}.png").decodeToImageBitmap() } }
    var frame by remember(kind) { mutableIntStateOf(if (loop) kind.start else 0) }
    // A one-shot icon holds its last frame and stops; a looping one also stops while the app is out of sight.
    val foreground = rememberInForeground()
    if (animate) LaunchedEffect(kind, loop, foreground) {
        if (!foreground) return@LaunchedEffect
        frame = if (loop) kind.start else 0
        while (true) {
            if (!loop && frame >= kind.frames - 1) break
            delay(kind.millisAt(frame))
            frame = if (loop) (if (frame + 1 >= kind.frames) kind.start else frame + 1) else (frame + 1).coerceAtMost(kind.frames - 1)
        }
    }
    val cell = kind.cell
    val high = kind.height
    val density = LocalDensity.current.density
    Canvas(modifier.size((pixel * cell / density).dp, (pixel * high / density).dp)) {
        val image = strip ?: return@Canvas
        val shown = if (animate) frame else if (loop) kind.frames - 1 else 0
        scale(scaleX = if (mirror) -1f else 1f, scaleY = 1f, pivot = center) {
            drawImage(image, srcOffset = IntOffset(shown * cell, 0), srcSize = IntSize(cell, high), dstSize = IntSize(cell * pixel, high * pixel), filterQuality = FilterQuality.None)
        }
    }
}
