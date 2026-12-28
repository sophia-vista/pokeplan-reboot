package app.pokeplan.ui.theme

import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.LocalUiSound
import app.pokeplan.ui.Sfx
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance

enum class KeyState { Rest, Hovered, Pressed, Disabled, Loading }

enum class KeyBuild { Bare, Flat, Raised, Sunk }

class KeyLook(val face: Color, val edge: Color, val ink: Color, val tinted: Boolean, val build: KeyBuild = KeyBuild.Flat, val shine: Color = face)

val LocalKeyBand = staticCompositionLocalOf<Color?> { null }

@Composable
fun OnBand(color: Color, content: @Composable () -> Unit) = CompositionLocalProvider(LocalKeyBand provides color, content = content)

internal fun isNeutralKey(key: Color) = key == Pixel.InkSoft || key == Pixel.Ink || key == Pixel.Gray

private fun contrast(a: Color, b: Color): Float {
    val la = a.luminance(); val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

internal fun onFill(face: Color): Color = if (contrast(Color.White, face) >= contrast(Pixel.Outline, face)) Color.White else Pixel.Outline

private const val READABLE = 4.5f
private const val DEEPEN = 0.1f

private fun readable(ink: Color, face: Color): Color {
    val towards = if (face.luminance() > 0.18f) Color.Black else Color.White
    var tried = ink
    repeat(10) { if (contrast(tried, face) >= READABLE) return tried; tried = lerp(tried, towards, DEEPEN) }
    return tried
}

private fun iconLook(key: Color, letters: Color, state: KeyState, band: Color?): KeyLook {
    val none = Color.Transparent
    val off = state == KeyState.Disabled || state == KeyState.Loading
    val ink = when {
        band != null -> if (off) Color.White.copy(alpha = 0.55f) else Color.White
        off -> Pixel.InkSoft.copy(alpha = 0.55f)
        else -> letters
    }
    val patch = when (state) {
        KeyState.Pressed -> if (band != null) lerp(band, Color.Black, 0.4f) else key.copy(alpha = 0.22f)
        KeyState.Hovered -> if (band != null) lerp(band, Color.Black, 0.2f) else key.copy(alpha = 0.10f)
        else -> return KeyLook(none, none, ink, tinted = band == null, build = KeyBuild.Bare)
    }
    return KeyLook(patch, patch, ink, tinted = band == null)
}

fun keyLook(key: Color, state: KeyState, selected: Boolean = false, main: Boolean = false, icon: Boolean = false, band: Color? = null): KeyLook {
    val dark = Pixel.dark
    val neutral = isNeutralKey(key)
    val base = if (neutral) Pixel.InkSoft else key
    val ground = if (dark) Pixel.Panel else Color.White
    val pressed = state == KeyState.Pressed
    val soft = { share: Float -> lerp(ground, base, share) }
    val quietFace = soft(if (dark) 0.14f else 0.12f)
    val letters = if (neutral) Pixel.Ink else readable(if (dark) key else lerp(key, Color.Black, 0.25f), if (icon) ground else soft(0.3f))
    if (icon && !selected && !main) return iconLook(base, letters, state, band)
    if (state == KeyState.Disabled || state == KeyState.Loading) return KeyLook(Pixel.Shade, Pixel.Border, Pixel.InkSoft.copy(alpha = 0.55f), tinted = true)
    if (selected) {
        val face = if (pressed) lerp(base, Color.Black, 0.2f) else base
        return KeyLook(face, lerp(base, Color.Black, 0.42f), onFill(face), tinted = false, build = KeyBuild.Sunk)
    }
    if (main) {
        val face = if (pressed) lerp(base, Color.Black, 0.14f) else base
        return KeyLook(face, lerp(base, Color.Black, 0.42f), onFill(face), tinted = false, build = if (pressed) KeyBuild.Sunk else KeyBuild.Raised, shine = lerp(base, Color.White, 0.38f))
    }
    if (band != null) {
        val face = lerp(Color.White, band, if (pressed) 0.3f else 0.12f)
        return KeyLook(face, lerp(band, Color.Black, 0.5f), readable(lerp(band, Color.Black, 0.35f), face), tinted = true, build = if (pressed) KeyBuild.Sunk else KeyBuild.Raised, shine = Color.White)
    }
    val face = if (pressed) soft(0.3f) else if (state == KeyState.Hovered) soft(0.2f) else quietFace
    val foot = if (dark) lerp(base, Color.Black, 0.45f) else lerp(Color.White, base, 0.62f)
    return KeyLook(face, foot, letters, tinted = true, build = if (pressed) KeyBuild.Sunk else KeyBuild.Raised, shine = if (dark) lerp(face, Color.White, 0.18f) else Color.White)
}

private val KeyCorner = pixelRound(5)
private val KeyCornerInside = pixelRound(4)
private val PlateCorner = pixelRound(4)
private val PlateCornerInside = pixelRound(3)
private val SmallCorner = intArrayOf(1, 0)
private val SmallCornerInside = intArrayOf(0)

fun DrawScope.pixelKey(look: KeyLook, left: Float = 0f, top: Float = 0f, right: Float = size.width, bottom: Float = size.height, corner: IntArray = KeyCorner, inside: IntArray = KeyCornerInside) {
    val p = 2.dp.toPx()
    when (look.build) {
        KeyBuild.Bare -> Unit
        KeyBuild.Flat -> {
            drawPath(stairRect(p, left, top, right, bottom, corner), look.edge)
            drawPath(stairRect(p, left + p, top + p, right - p, bottom - p, inside), look.face)
        }
        KeyBuild.Raised -> {
            drawPath(stairRect(p, left, top, right, bottom, corner), look.edge)
            drawPath(stairRect(p, left + p, top + p, right - p, bottom - 3 * p, inside), look.shine)
            drawPath(stairRect(p, left + p, top + 2 * p, right - p, bottom - 3 * p, inside), look.face)
        }
        KeyBuild.Sunk -> {
            drawPath(stairRect(p, left, top + p, right, bottom, corner), look.edge)
            drawPath(stairRect(p, left + p, top + 2 * p, right - p, bottom - p, inside), look.face)
        }
    }
}

private fun DrawScope.faceTop(visible: Dp?): Pair<Float, Float> {
    val h = if (visible == null || size.height > Spacing.Target.toPx()) size.height else minOf(size.height, visible.toPx())
    return (size.height - h) / 2 to h
}

fun Modifier.pixelFrame(face: Color, edge: Color, visible: Dp? = null): Modifier = drawBehind {
    val (top, h) = faceTop(visible)
    val wide = size.width > h * 1.2f
    val (corner, inside) = when {
        h > 40.dp.toPx() -> KeyCorner to KeyCornerInside
        wide && h > 22.dp.toPx() -> PlateCorner to PlateCornerInside
        else -> SmallCorner to SmallCornerInside
    }
    pixelKey(KeyLook(face, edge, edge, tinted = false), top = top, bottom = top + h, corner = corner, inside = inside)
}

private const val SUNK_MS = 80L

@Composable
private fun rememberSunk(source: MutableInteractionSource): Boolean {
    var sunk by remember { mutableStateOf(false) }
    LaunchedEffect(source) {
        source.interactions.filterIsInstance<PressInteraction>().collectLatest { press ->
            if (press is PressInteraction.Press) sunk = true
            else { delay(SUNK_MS); sunk = false }
        }
    }
    return sunk
}

class KeyPreview(val state: KeyState, val focused: Boolean = false)

val LocalWrappedKeys = androidx.compose.runtime.compositionLocalOf { false }

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PillFlow(
    modifier: Modifier = Modifier,
    horizontalArrangement: androidx.compose.foundation.layout.Arrangement.Horizontal = androidx.compose.foundation.layout.Arrangement.spacedBy(Spacing.S),
    verticalArrangement: androidx.compose.foundation.layout.Arrangement.Vertical = androidx.compose.foundation.layout.Arrangement.spacedBy(Spacing.S),
    content: @Composable androidx.compose.foundation.layout.FlowRowScope.() -> Unit,
) {
    androidx.compose.runtime.CompositionLocalProvider(LocalWrappedKeys provides true) {
        androidx.compose.foundation.layout.FlowRow(modifier, horizontalArrangement = horizontalArrangement, verticalArrangement = verticalArrangement, content = content)
    }
}

val KeyFace = SemanticsPropertyKey<Float>("KeyFace")
val Caption = SemanticsPropertyKey<Boolean>("Caption")
var SemanticsPropertyReceiver.caption by Caption
var SemanticsPropertyReceiver.keyFace by KeyFace

@Composable
fun PixelKey(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    key: Color = Pixel.Blue,
    selected: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false,
    fill: Boolean = false,
    role: Role = Role.Button,
    quiet: Boolean = false,
    sound: Sfx? = null,
    vertical: Dp = if (compact) Spacing.S else Spacing.M,
    horizontal: Dp = vertical * 2,
    preview: KeyPreview? = null,
    main: Boolean = false,
    yields: Boolean = role == Role.Tab,
    icon: Boolean = false,
    content: @Composable BoxScope.(KeyLook) -> Unit,
) {
    val ui = LocalUiSound.current
    val source = remember { MutableInteractionSource() }
    val held = rememberSunk(source)
    val hovering by source.collectIsHoveredAsState()
    val active = enabled && !loading && onClick != null
    val state = preview?.state ?: when {
        loading -> KeyState.Loading
        !enabled -> KeyState.Disabled
        held -> KeyState.Pressed
        hovering -> KeyState.Hovered
        else -> KeyState.Rest
    }
    val band = LocalKeyBand.current
    val look = keyLook(key, state, selected, main, icon, band)
    val visible = when {
        fill || LocalWrappedKeys.current -> null
        icon || band != null -> KeyHeights.Icon
        compact -> KeyHeights.Compact
        else -> KeyHeights.Regular
    }
    val ringed = preview?.focused
    Box(
        modifier
            .defaultMinSize(minWidth = Spacing.Target, minHeight = Spacing.Target)
            .drawBehind { val (top, h) = faceTop(visible); pixelKey(look, top = top, bottom = top + h) }
            .clip(DialogueShape)
            .let { if (ringed == null) it.focusRing(DialogueShape) else if (ringed) it.focusRing(DialogueShape, forced = true) else it }
            .let {
                if (onClick == null) it else it.clickable(interactionSource = source, indication = null, enabled = active, role = role) {
                    onClick()
                    if (!quiet) ui(sound ?: if (role == Role.Tab) Sfx.CURSOR else Sfx.CONFIRM)
                }
            }
            .semantics {
                keyFace = visible?.value ?: 0f
                if (role == Role.Tab || selected) this.selected = selected
                if (loading) stateDescription = "Working"
            }
            .let { if (yields) it.yieldingPadding(horizontal, vertical) else it.padding(horizontal = horizontal, vertical = vertical) },
        contentAlignment = Alignment.Center,
    ) { Box(Modifier.offset(y = look.build.lift), contentAlignment = Alignment.Center) { content(look) } }
}

private val KeyBuild.lift: Dp get() = when (this) { KeyBuild.Raised -> (-2).dp; KeyBuild.Sunk -> 1.dp; else -> 0.dp }

object KeyHeights {
    val Regular = 42.dp
    val Compact = 36.dp
    val Icon = 38.dp
}

private fun Modifier.yieldingPadding(horizontal: Dp, vertical: Dp): Modifier = layout { measurable, c ->
    val side = horizontal.roundToPx()
    val floor = minOf(side, Spacing.Tight.roundToPx())
    val v = vertical.roundToPx()
    val placeable = measurable.measure(
        Constraints(
            maxWidth = if (c.hasBoundedWidth) (c.maxWidth - 2 * floor).coerceAtLeast(0) else Constraints.Infinity,
            minHeight = (c.minHeight - 2 * v).coerceAtLeast(0),
            maxHeight = if (c.hasBoundedHeight) (c.maxHeight - 2 * v).coerceAtLeast(0) else Constraints.Infinity,
        ),
    )
    val width = (placeable.width + 2 * side).coerceIn(c.minWidth, c.maxWidth)
    val height = (placeable.height + 2 * v).coerceIn(c.minHeight, c.maxHeight)
    layout(width, height) { placeable.placeRelative((width - placeable.width) / 2, (height - placeable.height) / 2) }
}

@Composable
fun KeyLabel(text: String, look: KeyLook, lines: Int = 1) = PixelLabel(text, look.ink, small = true, tinted = look.tinted, maxLines = lines)

fun Modifier.pixelPlate(face: Color = Color.Unspecified, edge: Color = Pixel.Border): Modifier =
    this.pixelFrame(if (face == Color.Unspecified) Pixel.Panel else face, edge)
