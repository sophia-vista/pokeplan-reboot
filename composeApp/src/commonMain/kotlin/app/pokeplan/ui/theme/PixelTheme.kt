package app.pokeplan.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import app.pokeplan.ui.Glide
import app.pokeplan.ui.PixelGlide
import app.pokeplan.ui.rememberGlide
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import res.Res
import res.pokemon_dp
import res.pokemon_dp_bold

object Pixel {
    internal var dark by mutableStateOf(false)

    val Paper: Color get() = if (dark) Color(0xFF14151F) else Color(0xFFF7F5F0)
    val Panel: Color get() = if (dark) Color(0xFF1F2132) else Color(0xFFFFFFFF)
    val Shade: Color get() = if (dark) Color(0xFF2B2E44) else Color(0xFFECECF2)
    val Border: Color get() = if (dark) Color(0xFF3A3E58) else Color(0xFFE1E1E8)
    val Ink: Color get() = if (dark) Color(0xFFECEDF5) else Color(0xFF252637)
    val OnInk: Color get() = if (dark) Color(0xFF14151F) else Color.White
    val Outline: Color get() = Color(0xFF252637)
    val InkSoft: Color get() = if (dark) Color(0xFFB4B9CD) else Color(0xFF5A5F72)
    val Red: Color get() = if (dark) Color(0xFFF2665A) else Color(0xFFD23B2E)
    val Blue: Color get() = if (dark) Color(0xFF5B96EE) else Color(0xFF2C6CCC)
    val Tone: Color @androidx.compose.runtime.Composable get() = LocalFrameTone.current?.band ?: Blue
    val Green: Color get() = if (dark) Color(0xFF34B07A) else Color(0xFF1E7F52)
    /** The five mood colours of CARE's month, Rough to Great, and the ink on the first four; the day's number and spoken name carry the same fact. */
    val MoodScale: List<Color> = listOf(Color(0xFF9AA0A6), Color(0xFF6FA8DC), Color(0xFFB7E1B0), Color(0xFF5DBB63), Color(0xFF1F7A4D))
    val MoodInk: Color = Color(0xFF15171F)
    /** A breathing break's page, the same in light and dark: a deep green, its soft words and the part being breathed. */
    val GateAdd: Color = Color(0xFF2C6CCC)
    val GateTimes: Color = Color(0xFF996800)
    val GateTake: Color = Color(0xFFC0362B)
    val Trail: Color = Color(0xFFCC9900)
    val Hush: Color = Color(0xFF12352A)
    val HushInk: Color = Color(0xFFC4D6CD)
    val Warning: Color get() = if (dark) Color(0xFFD99A1E) else Color(0xFF946000)
    val Danger: Color get() = if (dark) Color(0xFFEC6A75) else Color(0xFFB42332)
    val Chrome = Color(0xFF2B3050)
    val Meadow = Color(0xFF1E7F52)
    val Yellow = Color(0xFFFFCB05)
    /** Starred, shiny, complete: a mark or a bar, never small letters (3:1 on a panel). [Warning] is only for something to heed. */
    val Gold: Color get() = if (dark) Color(0xFFFFCB05) else Color(0xFFB07E00)
    val Gray = Color(0xFF9AA1B5)
    val Violet: Color get() = if (dark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
    val Pink = Color(0xFFEC4899)
    /** A marked first day on HEAL's period calendar, as drawn (`care-heal-more`); white figures read on it. */
    val Rose = Color(0xFF9B4F49)
    val Teal: Color get() = if (dark) Color(0xFF2DB5A8) else Color(0xFF0F766E)
    val Amber = Color(0xFFF59E0B)
    val Night = Color(0xFF101C3C)
    val PickBand = Color(0xFFCFE3B5)
    val AvenueFloor = Color(0xFF283058)
    val AvenueLine = Color(0xFF5A5F80)
    val SoldOnArt = Color(0xFF34B07A)
    val LostOnArt = Color(0xFFF2665A)
    val PickInk = Color(0xFF26263A)
    val CameraInk = Color(0xFF12131A)
    val CameraCell = Color(0xFF1D1F2B)
    val CameraLine = Color(0xFF3C3F52)
    val Scrim = Color(0xFF000000)
}

object Spacing {
    val XS = 4.dp
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val XL = 20.dp
    val XXL = 24.dp

    val BoxX = 24.dp
    val BoxY = 18.dp

    val Tight = 2.dp

    val Page = 16.dp

    val Section = 24.dp

    val Target = 48.dp
}

/** The one frame of every scrolling page: same side inset and top and bottom inset on every screen. Put it on the page's scrolling column, with `Arrangement.spacedBy(Spacing.L)` between boxes. */
fun Modifier.pageFrame(): Modifier = this.padding(horizontal = Spacing.Page, vertical = Spacing.L)

object Sizes {
    val Hairline = 1.dp
    val Line = 2.dp
    val Frame = 3.dp
    val IconS = 24.dp
    val Icon = 32.dp
    val IconL = 40.dp
    val TileM = 36.dp
    val SpriteS = 56.dp
    val SpriteM = 72.dp
    val SpriteL = 96.dp
    val LockScene = 200.dp
    val TodayScene = 208.dp
    val PageScene = 128.dp
    val DexRegionKey = 120.dp
}

@Composable
fun pixelFont(): FontFamily = FontFamily(
    Font(Res.font.pokemon_dp, FontWeight.Normal),
    Font(Res.font.pokemon_dp_bold, FontWeight.Bold),
)

@Composable
fun bodyFont(): FontFamily = FontFamily(
    Font(Res.font.pokemon_dp, FontWeight.Normal),
    Font(Res.font.pokemon_dp, FontWeight.Medium),
    Font(Res.font.pokemon_dp_bold, FontWeight.SemiBold),
    Font(Res.font.pokemon_dp_bold, FontWeight.Bold),
)

@Composable
fun PixelTheme(dark: Boolean = false, content: @Composable () -> Unit) {
    remember(dark) { Pixel.dark = dark }
    val display = pixelFont()
    val body = bodyFont()
    fun style(font: FontFamily, size: Int, line: Int, weight: FontWeight = FontWeight.Normal, color: Color = Pixel.Ink) = TextStyle(
        fontFamily = font, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, color = color,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
    MaterialTheme(
        colorScheme = if (dark) {
            darkColorScheme(
                primary = Pixel.Blue, onPrimary = Color.White, secondary = Pixel.Blue, tertiary = Pixel.Green,
                background = Pixel.Paper, surface = Pixel.Panel, onBackground = Pixel.Ink, onSurface = Pixel.Ink,
                surfaceVariant = Pixel.Shade, onSurfaceVariant = Pixel.InkSoft, error = Pixel.Danger, outline = Pixel.Border,
            )
        } else {
            lightColorScheme(
                primary = Pixel.Blue, onPrimary = Color.White, secondary = Pixel.Blue, tertiary = Pixel.Green,
                background = Pixel.Paper, surface = Pixel.Panel, onBackground = Pixel.Ink, onSurface = Pixel.Ink,
                error = Pixel.Danger, outline = Pixel.Border,
            )
        },
        shapes = androidx.compose.material3.Shapes(extraSmall = RoundedCornerShape(2.dp), small = RoundedCornerShape(2.dp), medium = RoundedCornerShape(2.dp)),
        typography = Typography(
            headlineLarge = style(display, 36, 36, FontWeight.Bold),
            headlineMedium = style(display, 24, 24, FontWeight.Bold),
            headlineSmall = style(display, 24, 24, FontWeight.Bold),
            displaySmall = style(display, 36, 36, FontWeight.Bold),
            titleLarge = style(display, 24, 24, FontWeight.Bold),
            titleMedium = style(display, 18, 18, FontWeight.Bold),
            titleSmall = style(display, 18, 18, FontWeight.Bold),
            bodyLarge = style(body, 18, 18),
            bodyMedium = style(body, 16, 16, color = Pixel.InkSoft),
            labelLarge = style(display, 18, 18, FontWeight.Bold),
            labelMedium = style(body, 16, 16, FontWeight.Medium),
            bodySmall = style(body, 16, 16, color = Pixel.InkSoft),
            labelSmall = style(body, 16, 16, FontWeight.Medium),
        ),
    ) { content() }
}

@Composable
fun LeadBox(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    TextBox(modifier) { Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S), content = content) }
}

val LocalPlainText = staticCompositionLocalOf { false }

@Composable
fun TextStyle.longText(): TextStyle = if (LocalPlainText.current) copy(fontFamily = FontFamily.Default, lineHeight = fontSize * 1.3f) else this

private val cardShape = PixelShape

val LocalOpenSections = androidx.compose.runtime.staticCompositionLocalOf { false }

@Composable
fun TextBox(modifier: Modifier = Modifier, contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.BoxX, vertical = Spacing.BoxY), content: @Composable () -> Unit) {
    if (LocalOpenSections.current) {
        Box(modifier.fillMaxWidth().groupPlate().padding(horizontal = Spacing.L, vertical = Spacing.M)) {
            androidx.compose.runtime.CompositionLocalProvider(LocalOpenSections provides false, LocalInBox provides true, content = content)
        }
        return
    }
    Box(
        modifier
            .fillMaxWidth()
            .dialogueBox()
            .clip(DialogueShape)
            .padding(contentPadding),
    ) { androidx.compose.runtime.CompositionLocalProvider(LocalInBox provides true, content = content) }
}

@Composable
fun PixelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = LocalFrameTone.current?.band ?: Pixel.Blue,
    enabled: Boolean = true,
    compact: Boolean = false,
    sound: app.pokeplan.ui.Sfx? = null,
    loading: Boolean = false,
    preview: KeyPreview? = null,
    /** The one filled key of this screen or form: Save, Pay, Start (DESIGN_SYSTEM 5.6). Every other key stays an outline. */
    main: Boolean = false,
    /** Lines a long label may wrap to before it is cut. */
    maxLines: Int = 1,
) {
    PixelKey(
        onClick, modifier, key = color, main = main, enabled = enabled, loading = loading, compact = compact, preview = preview, fill = maxLines > 1, yields = true,
        sound = sound ?: if (text.endsWith("Back")) app.pokeplan.ui.Sfx.BACK else app.pokeplan.ui.Sfx.CONFIRM,
    ) { look ->
        if (loading || preview?.state == KeyState.Loading) {
            Box(contentAlignment = Alignment.Center) {
                // The label stays where it was, unseen, so the key keeps its width while the pixels blink (5.6).
                KeyLabel(text, KeyLook(look.face, look.edge, Color.Transparent, look.tinted))
                LoadingDots(color = Pixel.InkSoft, description = null)
            }
        } else KeyLabel(text, look, maxLines)
    }
}

/** The tick of an undone item: an empty box, filled with a tick once done. A drawn tick on an undone row read as already finished. */
@Composable
fun TickButton(description: String, onClick: () -> Unit, color: Color = Pixel.Tone, done: Boolean = false, enabled: Boolean = true, modifier: Modifier = Modifier, glyph: String = "check") {
    val source = remember { MutableInteractionSource() }
    val ui = app.pokeplan.ui.LocalUiSound.current
    val tappable = enabled && LocalFinishing.current == null
    Box(
        modifier.size(Spacing.Target).clip(DialogueShape).focusRing(DialogueShape)
            .clickable(interactionSource = source, indication = null, enabled = tappable, role = androidx.compose.ui.semantics.Role.Button) { onClick(); ui(app.pokeplan.ui.Sfx.CONFIRM) }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        val edge = if (enabled) color else Pixel.Border
        TickBox(done, edge, edge, glyph)
    }
}

@Composable
fun PixelIconButton(
    glyph: String,
    description: String,
    onClick: () -> Unit,
    color: Color = Pixel.InkSoft,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    preview: KeyPreview? = null,
) {
    PixelKey(
        onClick, modifier.width(Spacing.Target).semantics { contentDescription = description }, key = color, enabled = enabled,
        loading = loading, compact = true, horizontal = 0.dp, sound = app.pokeplan.ui.Sfx.CONFIRM, icon = true, preview = preview,
    ) { look ->
        if (loading) Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { LoadingDots(color = look.ink, dot = 4.dp, gap = 3.dp, description = null) }
        else KeyGlyph(glyph, look)
    }
}

fun darker(c: Color): Color = Color(c.red * 0.72f, c.green * 0.72f, c.blue * 0.72f, c.alpha)

private class BarGlide(var shown: Float) {
    var width = 0f
    var art = 1
    var from = shown
    var target = shown

    fun millis(to: Float): Int {
        val fill = PixelGlide.millisFor((to - shown) * width, art, PixelGlide.BAR_MS)
        return if (blinks(shown, to)) fill + PixelGlide.BAR_BLINK_MS else fill
    }

    fun blinks(start: Float, to: Float) = (to - start) * width >= BRIGHT_FROM * art
}

private const val BRIGHT_FROM = 3

@Composable
private fun rememberBar(target: Float): DrawScope.(Color) -> Unit {
    val bar = remember { BarGlide(target) }
    val millis = remember(target) { bar.millis(target) }
    val glide = rememberGlide(target, millis) { bar.from = bar.shown }
    bar.target = target
    return { color -> drawBar(bar, glide, millis, color) }
}

private fun DrawScope.drawBar(bar: BarGlide, glide: Glide, millis: Int, color: Color) {
    val p = 2.dp.toPx()
    drawPath(stairRect(p, 0f, 0f, size.width, size.height, intArrayOf(1, 0)), Pixel.Outline)
    drawPath(stairRect(p, p, p, size.width - p, size.height - p, intArrayOf(0)), Pixel.Shade)
    val room = size.width - 2 * p
    val art = PixelGlide.artPixel(this)
    bar.width = room
    bar.art = art
    val bright = bar.blinks(bar.from, bar.target)
    val filling = if (bright) (millis - PixelGlide.BAR_BLINK_MS).toFloat() / millis else 1f
    val part = (glide.progress / filling).coerceAtMost(1f)
    bar.shown = if (glide.moving) PixelGlide.mix(bar.from, bar.target, PixelGlide.Out.transform(part)) else bar.target
    if (bar.shown <= 0f) return
    val fill = PixelGlide.snap(room * bar.shown, art).toFloat().coerceIn(p.coerceAtMost(room), room)
    drawPath(stairRect(p, p, p, p + fill, size.height - p, intArrayOf(0)), color)
    if (!glide.moving || !bright) return
    val left = (glide.progress - filling) / (1f - filling)
    val glow = if (left <= 0f) 1f else if (left < 0.5f) 0.6f else 0.25f
    val front = art.toFloat().coerceAtMost(fill)
    drawRect(lerp(color, Color.White, 0.7f * glow), Offset(p + fill - front, p), Size(front, size.height - 2 * p))
}

@Composable
fun PixelBar(fraction: Float, modifier: Modifier = Modifier, color: Color = Pixel.Green, label: String? = null) {
    val f = fraction.coerceIn(0f, 1f)
    val draw = rememberBar(f)
    Box(
        modifier
            .fillMaxWidth()
            .height(12.dp)
            .drawBehind { draw(color) }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(f, 0f..1f)
                if (label != null) contentDescription = label
            },
    )
}

@Composable
fun ExpBar(fraction: Float, label: String, modifier: Modifier = Modifier, tag: String = "EXP", color: Color = Pixel.Blue, tagColor: Color = Color.White, barHeight: Dp = 14.dp) {
    val f = fraction.coerceIn(0f, 1f)
    val draw = rememberBar(f)
    androidx.compose.foundation.layout.Row(
        modifier.fillMaxWidth().semantics { contentDescription = label; progressBarRangeInfo = ProgressBarRangeInfo(f, 0f..1f) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Spacing.S),
    ) {
        if (tag.isNotEmpty()) Text(tag, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = pixelFont(), fontWeight = FontWeight.Bold), color = tagColor)
        Box(
            Modifier.weight(1f).height(barHeight).drawBehind { draw(color) },
        )
    }
}

@Composable
fun GameBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val outer = cardShape
    val inner = PixelShape
    Box(
        modifier
            .fillMaxWidth()
            .border(BorderStroke(Sizes.Frame, Pixel.Ink), outer)
            .padding(Sizes.Frame)
            .border(BorderStroke(Sizes.Line, Pixel.Border), inner)
            .background(Pixel.Panel, inner)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) { content() }
}
