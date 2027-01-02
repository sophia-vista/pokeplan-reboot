package app.pokeplan.ui.world

import app.pokeplan.ui.SpriteAction
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clip
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.screens.PageTabs
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.LocalInBox
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.PlainItemIcon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.TypePlate
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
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
internal fun Modifier.pickFrame(on: Boolean, live: Boolean = on): Modifier {
    val accent = Module.WORLD.look.accent
    return background(Pixel.Panel).background(if (on) accent.copy(alpha = PICK_WASH) else Color.Transparent).border(Sizes.Line, if (on || live) accent else Pixel.Border)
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

internal class SceneSpot(val formId: Int, val shiny: Boolean, val name: String, val x: Int, val y: Int, val times: Int = 1, val action: SpriteAction = SpriteAction.IDLE)

private const val SCENE_MON_BOX = 48

@Composable
internal fun GameScene(plate: ImageBitmap?, label: String?, wideUnits: Int, highUnits: Int, spots: List<SceneSpot>, still: Boolean, backdrop: (DrawScope.(scale: Int) -> Unit)? = null, scaleFor: (Int) -> Int) {
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(wideUnits / highUnits.toFloat()).clipToBounds().background(Pixel.Shade)) {
        val wide = constraints.maxWidth
        val scale = scaleFor(wide)
        backdrop?.let { paint -> Canvas(Modifier.fillMaxSize()) { paint(scale) } }
        plate?.let { Image(it, label, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.High) }
        spots.sortedBy { it.y }.forEach { spot ->
            val size = scale * spot.times
            val box = SCENE_MON_BOX * size
            Box(Modifier.offset(pixelsDp(spot.x * wide / wideUnits - box / 2), pixelsDp(spot.y * wide / wideUnits - box))) {
                AnimatedSprite(spot.formId, spot.shiny, spot.name, size = pixelsDp(box), animate = !still, ground = pixelsDp(0), action = spot.action, fixedScale = size)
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
    val grouped = LocalInBox.current
    val frame = if (!grouped) Modifier.pickFrame(picked) else if (picked) Modifier.clip(PixelShape).background(Module.WORLD.look.accent.copy(alpha = PICK_WASH)) else Modifier
    Row(
        Modifier.fillMaxWidth().then(frame).quietClickable(onClick = onClick).semantics(mergeDescendants = true) { selected = picked }.padding(Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
    ) {
        Portrait(formId, shiny, "", size = Sizes.SpriteS)
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, color = Pixel.Ink)
            Text(note, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        }
        if (grouped && picked) Glyph("check", Module.WORLD.look.accent, size = Sizes.IconS)
    }
    if (grouped) Rule()
}

private const val WIDE_TEXT = 1.2f
private const val HURT_SHARE = 0.5f
private const val DANGER_SHARE = 0.25f
private const val MAIN_SHARE = 2.4f
internal const val DIMMED = 0.4f
private const val BALL = "poke-ball"

@Composable
internal fun wideText(): Boolean = LocalDensity.current.fontScale > WIDE_TEXT

@Composable
internal fun SheetHead(title: String, right: String = "", color: Color = Pixel.InkSoft) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
        if (right.isNotEmpty()) Text(right, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

@Composable
internal fun MoveKey(
    name: String, type: PokemonType?, modifier: Modifier = Modifier, uses: String = "", tag: String = "", note: String = "",
    ready: Boolean = true, picked: Boolean = false, state: String = "", enabled: Boolean = true, lit: Boolean = false, harm: String = "",
    mark: String = "", does: String = "Use $name",
    plate: (@Composable () -> Unit)? = type?.let { { TypePlate(it, width = Sizes.SpriteS) } }, onClick: (() -> Unit)? = null,
) {
    val live = onClick != null && ready
    val ink = if (ready) Pixel.Ink else Pixel.InkSoft
    Column(
        modifier.defaultMinSize(minHeight = Spacing.Target).pickFrame(picked || lit, live)
            .then(if (onClick == null) Modifier else Modifier.quietClickable(enabled = enabled, onClickLabel = does, onClick = onClick))
            .semantics(mergeDescendants = true) {
                if (state.isNotEmpty()) stateDescription = state
                if (picked) selected = true
            }.padding(horizontal = Spacing.M, vertical = Spacing.S),
        verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = ink)
            if (mark.isNotEmpty()) Text(mark, style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning, maxLines = 1)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
            plate?.invoke()
            Text(tag, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1)
            if (harm.isNotEmpty()) Text(harm, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger, maxLines = 1)
            if (uses.isNotEmpty()) Text(uses, style = MaterialTheme.typography.bodyMedium, color = ink, maxLines = 1)
        }
        if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
internal fun MoveKeys(count: Int, key: @Composable (Int, Modifier) -> Unit) = EvenGrid(count, if (wideText()) 1 else 2, key)

@Composable
internal fun EvenGrid(count: Int, across: Int, cell: @Composable (Int, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        (0 until count).chunked(across).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                row.forEach { cell(it, Modifier.weight(1f).fillMaxHeight()) }
                repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

internal fun healthColor(share: Float): Color = if (share < DANGER_SHARE) Pixel.Danger else if (share < HURT_SHARE) Pixel.Warning else Pixel.Green

@Composable
internal fun BattleHealth(name: String, share: Float, right: String) = HealthLines(name, share) {
    Text(right, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1)
}

@Composable
internal fun BattleHealth(name: String, share: Float, standing: List<Boolean>) = HealthLines(name, share) {
    Row(
        Modifier.semantics { contentDescription = "${standing.count { it }} of ${standing.size} left" },
        horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        standing.sortedDescending().forEach { up -> PlainItemIcon(BALL, Modifier.alpha(if (up) 1f else DIMMED), size = Sizes.IconS) }
    }
}

@Composable
private fun HealthLines(name: String, share: Float, right: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = Pixel.Ink)
            right()
        }
        PixelBar(share, color = healthColor(share), label = "$name health")
    }
}

@Composable
internal fun BattleBlock(foe: @Composable () -> Unit, mine: @Composable () -> Unit) = GamePanel(Modifier.fillMaxWidth()) {
    foe()
    mine()
}

@Composable
internal fun <T> PickKeys(options: List<T>, picked: T, label: (T) -> String, across: Int = options.size, enabled: (T) -> Boolean = { true }, pick: (T) -> Unit) {
    if (across == options.size && options.size in 2..4 && options.all(enabled)) {
        PageTabs(options, picked, label, onSelect = pick)
        return
    }
    EvenGrid(options.size, across) { at, modifier ->
        val one = options[at]
        val on = one == picked
        val open = enabled(one)
        Box(
            modifier.defaultMinSize(minHeight = Spacing.Target).pickFrame(on).quietClickable(enabled = open) { pick(one) }
                .semantics(mergeDescendants = true) { selected = on }.padding(Spacing.S),
            contentAlignment = Alignment.Center,
        ) { Text(label(one), style = MaterialTheme.typography.bodyLarge, color = if (open) Pixel.Ink else Pixel.InkSoft.copy(alpha = DIMMED), textAlign = TextAlign.Center) }
    }
}

@Composable
internal fun GameFoot(side: String, onSide: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, main: @Composable (Modifier) -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        PixelButton(side, onSide, Modifier.weight(1f), color = Pixel.InkSoft, enabled = enabled)
        main(Modifier.weight(MAIN_SHARE))
    }
}
