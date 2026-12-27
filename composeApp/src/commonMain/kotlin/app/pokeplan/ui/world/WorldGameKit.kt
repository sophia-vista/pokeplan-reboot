package app.pokeplan.ui.world

import androidx.compose.foundation.background
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.quietClickable

@Composable
internal fun GameSession(model: AppModel, foreground: Boolean, save: () -> Unit, leave: () -> Unit, awake: suspend () -> Unit = {}) {
    val saveNow by rememberUpdatedState(save)
    val leaveNow by rememberUpdatedState(leave)
    val awakeNow by rememberUpdatedState(awake)
    LaunchedEffect(foreground) { if (foreground) awakeNow() else saveNow() }
    DisposableEffect(Unit) {
        model.playing = true
        onDispose { model.playing = false; leaveNow() }
    }
}

@Composable
internal fun BookLine(label: String, amount: String, total: Boolean = false) {
    val style = if (total) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge
    Row(Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, Modifier.weight(1f), style = style)
        Text(amount, style = style)
    }
}

internal const val ATLAS_TILE = 24

internal fun DrawScope.drawTile(atlas: ImageBitmap, column: Int, row: Int, at: IntOffset, size: Int) =
    drawImage(atlas, IntOffset(column * ATLAS_TILE, row * ATLAS_TILE), IntSize(ATLAS_TILE, ATLAS_TILE), at, IntSize(size, size), filterQuality = FilterQuality.None)

@Composable
internal fun Purse(amount: String, spoken: String) =
    Text(amount, Modifier.semantics { contentDescription = "$amount $spoken" }, style = MaterialTheme.typography.titleMedium, color = Pixel.Yellow)

@Composable
internal fun DayBar(part: Float) =
    PixelBar(part, Modifier.padding(Spacing.S), label = "Open, ${(part * 100).toInt()} percent of the day")

@Composable
internal fun Modifier.pickFrame(on: Boolean): Modifier {
    val accent = Module.WORLD.look.accent
    return background(Pixel.Panel).background(if (on) accent.copy(alpha = PICK_WASH) else Color.Transparent).border(Sizes.Line, if (on) accent else Pixel.Border)
}

private const val PICK_WASH = 0.22f

@Composable
internal fun KeyFrame(on: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    Row(
        modifier.pickFrame(on).padding(Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

private val gameArt = mutableMapOf<String, ImageBitmap>()

@Composable
internal fun gamePicture(path: String): ImageBitmap? {
    val loaded by produceState(gameArt[path], path) { value = gameArt[path] ?: decodeAsset("files/$path.png")?.also { gameArt[path] = it } }
    return loaded
}

@Composable
internal fun pixelsDp(count: Int): Dp = with(LocalDensity.current) { count.toDp() }

internal class SceneSpot(val formId: Int, val shiny: Boolean, val name: String, val x: Int, val y: Int, val times: Int = 1)

private const val SCENE_MON_BOX = 48

@Composable
internal fun GameScene(plate: ImageBitmap?, label: String?, wideUnits: Int, highUnits: Int, spots: List<SceneSpot>, still: Boolean, scaleFor: (Int) -> Int) {
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(wideUnits / highUnits.toFloat()).clipToBounds().background(Pixel.Shade)) {
        val wide = constraints.maxWidth
        val scale = scaleFor(wide)
        plate?.let { Image(it, label, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.High) }
        spots.sortedBy { it.y }.forEach { spot ->
            val size = scale * spot.times
            val box = SCENE_MON_BOX * size
            Box(Modifier.offset(pixelsDp(spot.x * wide / wideUnits - box / 2), pixelsDp(spot.y * wide / wideUnits - box))) {
                AnimatedSprite(spot.formId, spot.shiny, spot.name, size = pixelsDp(box), animate = !still, ground = pixelsDp(0), fixedScale = size)
            }
        }
    }
}

@Composable
internal fun GamePanel(modifier: Modifier = Modifier, edge: Color = Pixel.Border, fill: Color = Pixel.Panel, content: @Composable () -> Unit) {
    Column(modifier.background(fill).border(Sizes.Line, edge).padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) { content() }
}

@Composable
internal fun GamePokemonRow(formId: Int, shiny: Boolean, name: String, note: String, picked: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().pickFrame(picked).quietClickable(onClick = onClick).semantics(mergeDescendants = true) { selected = picked }.padding(Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
    ) {
        Portrait(formId, shiny, "", size = Sizes.SpriteS)
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, color = Pixel.Ink)
            Text(note, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        }
    }
}
