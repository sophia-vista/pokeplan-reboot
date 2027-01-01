package app.pokeplan.ui.theme

import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.tween
import app.pokeplan.ui.pixelDissolve
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.ui.pressScale
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.pokeplan.plan.Rank
import app.pokeplan.ui.ItemIcon

val Rank.title: String
    get() = when (this) {
        Rank.E -> "Tiny"
        Rank.D -> "Easy"
        Rank.C -> "Medium"
        Rank.B -> "Hard"
        Rank.A -> "Very hard"
    }

val Rank.spoken: String get() = "difficulty $letter, $title"

fun rankColor(rank: Rank): Color = when (rank) {
    Rank.E -> Pixel.InkSoft
    Rank.D -> Pixel.Green
    Rank.C -> Pixel.Blue
    Rank.B -> Pixel.Warning
    Rank.A -> Pixel.Danger
}

@Composable
fun RankBadge(rank: Rank, modifier: Modifier = Modifier, selected: Boolean = true, onClick: (() -> Unit)? = null) {
    val badge = Modifier
        .size(36.dp)
        .clip(DialogueShape)
        .background(if (selected) rankColor(rank) else Pixel.Shade)
    Box(
        modifier
            .then(if (onClick != null) Modifier.defaultMinSize(Spacing.Target, Spacing.Target).clickable(role = Role.RadioButton, onClick = onClick) else Modifier)
            .semantics { contentDescription = rank.spoken; if (onClick != null) this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        Box(badge, contentAlignment = Alignment.Center) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
                Text(rank.letter.toString(), style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else Pixel.InkSoft)
            }
        }
    }
}

@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    footer: (@Composable () -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    color: Color = Pixel.Chrome,
    /** What the status and navigation bars take: [color], unless the header is drawn over a picture. */
    chromeColor: Color = color,
    trailing: @Composable () -> Unit = {},
    /** The module's own icon beside the back key: where its identity lands when a card opens the module. */
    mark: (@Composable () -> Unit)? = null,
    flatBottom: Boolean = false,
) {
    val shape = StairShape(intArrayOf(4, 2, 1, 0), roundTop = false, roundBottom = !flatBottom)
    val chrome = LocalChromeColor.current
    // Only the page that is showing (or coming in) sets the bars' colour: a page still leaving must not paint them its own, as Plan did on the way back to Home.
    if (LocalPageActive.current) androidx.compose.runtime.SideEffect { chrome?.value = chromeColor }
    OnBand(color) { Column(modifier.fillMaxWidth().clip(shape).background(color, shape)) {
        if (onBack == null && mark == null && subtitle == null) MainHeading(title, trailing)
        else Row(
            Modifier.fillMaxWidth()
                .padding(start = if (onBack != null) Spacing.XS else Spacing.Page, end = Spacing.XS, top = Spacing.S, bottom = if (footer == null) Spacing.M else Spacing.XS)
                .defaultMinSize(minHeight = Spacing.Target),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            if (onBack != null) BackButton(onBack)
            mark?.invoke()
            Column(Modifier.weight(1f)) {
                PixelTitle(title, Modifier.semantics { heading() }, large = true, onLight = false, maxLines = 2)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            }
            trailing()
        }
        if (footer != null) Box(Modifier.fillMaxWidth().padding(start = Spacing.Page, end = Spacing.Page, bottom = Spacing.M)) { footer() }
    } }
}

@Composable
private fun MainHeading(title: String, trailing: @Composable () -> Unit) = Layout(
    contents = listOf(
        { Box { PixelTitle(title, Modifier.semantics { heading() }, onLight = false, maxLines = 2, grow = 2) } },
        { Box { trailing() } },
    ),
    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.XS).padding(top = Spacing.S, bottom = Spacing.M),
) { (titles, keys), constraints ->
    val width = constraints.maxWidth
    val key = keys.first().measure(Constraints())
    val edge = (Spacing.Page - Spacing.XS).roundToPx()
    val end = maxOf(key.width + if (key.width > 0) Spacing.XS.roundToPx() else 0, edge)
    val words = titles.first().measure(Constraints(maxWidth = (width - edge - end).coerceAtLeast(0)))
    val height = maxOf(words.height, key.height, Spacing.Target.roundToPx())
    layout(width, height) {
        words.place(((width - words.width) / 2).coerceAtMost(width - end - words.width).coerceAtLeast(edge), (height - words.height) / 2)
        key.place(width - key.width, (height - key.height) / 2)
    }
}

@Composable
fun MainText(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val larger = mainTextScale(density.fontScale)
    if (larger == density.fontScale) content()
    else CompositionLocalProvider(LocalDensity provides Density(density.density, larger), content = content)
}

internal fun mainTextScale(chosen: Float): Float = maxOf(chosen, minOf(chosen * MAIN_TEXT, MAIN_TEXT_TOP))

private const val MAIN_TEXT = 1.2f
private const val MAIN_TEXT_TOP = 1.5f

class HeaderNote(val warning: Boolean = false, val label: String? = null, val onClick: (() -> Unit)? = null)

@Composable
fun RegionHeader(title: String, subtitle: String?, onBack: () -> Unit, color: Color, trailing: @Composable () -> Unit, footer: (@Composable () -> Unit)? = null, note: HeaderNote = HeaderNote()) {
    val shape = StairShape(intArrayOf(4, 2, 1, 0), roundTop = false, roundBottom = true)
    val chrome = LocalChromeColor.current
    if (LocalPageActive.current) androidx.compose.runtime.SideEffect { chrome?.value = color }
    Column(
        Modifier.fillMaxWidth().clip(shape).background(color, shape).padding(start = Spacing.XL, end = Spacing.L, top = Spacing.S, bottom = Spacing.S),
        verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        OnBand(color) { BackButton(onBack) }
        val tap = note.onClick
        Column(
            Modifier.weight(1f).let { if (tap == null) it else it.clickable(onClickLabel = note.label, role = Role.Button, onClick = tap) },
            verticalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = Color.White)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = if (note.warning) Pixel.Amber else Color.White)
        }
        OnBand(color, trailing)
    }
    footer?.invoke()
    }
}

@Composable
fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    GlyphKey("chevron-left", "Back", onBack, modifier)
}

@Composable
fun GlyphKey(glyph: String, name: String, onClick: () -> Unit, modifier: Modifier = Modifier, sound: app.pokeplan.ui.Sfx? = null, preview: KeyPreview? = null) {
    PixelKey(onClick, modifier.width(Spacing.Target).semantics { contentDescription = name }, key = Pixel.InkSoft, compact = true, horizontal = 0.dp, sound = sound, icon = true, preview = preview) { look -> KeyGlyph(glyph, look) }
}

@Composable
internal fun KeyGlyph(glyph: String, look: KeyLook) {
    if (LocalKeyBand.current == null) app.pokeplan.ui.Glyph(glyph, look.ink, size = Sizes.IconS)
    else Box {
        app.pokeplan.ui.Glyph(glyph, Color.Black.copy(alpha = look.ink.alpha), Modifier.offset(2.dp, 2.dp), size = Sizes.Icon)
        app.pokeplan.ui.Glyph(glyph, look.ink, size = Sizes.Icon)
    }
}

/** False inside a page that is leaving a [app.pokeplan.ui.screens.ScreenSwitch]. */
val LocalPageActive = androidx.compose.runtime.staticCompositionLocalOf { true }

val LocalChromeColor = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.MutableState<Color>?> { null }

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, icon: String? = null) {
    Row(modifier.padding(top = Spacing.S), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (icon != null) ItemIcon(icon, size = 28.dp, description = null)
        PixelTitle(text, Modifier.semantics { heading() })
    }
}

enum class NoticeTone { INFO, WARNING, DANGER }

@Composable
fun Notice(text: String, modifier: Modifier = Modifier, tone: NoticeTone = NoticeTone.INFO) {
    val color = when (tone) { NoticeTone.INFO -> Pixel.Blue; NoticeTone.WARNING -> Pixel.Warning; NoticeTone.DANGER -> Pixel.Danger }
    Row(
        modifier.fillMaxWidth().pixelPlate(color.copy(alpha = 0.10f).compositeOver(Pixel.Panel), color.copy(alpha = 0.6f)).padding(Spacing.M)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) { Text(text, style = MaterialTheme.typography.bodyLarge) }
}

@Composable
fun StatChip(text: String, icon: @Composable () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .pixelPlate()
            .padding(start = Spacing.XS, end = Spacing.M),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        icon()
        RollingNumber(text, MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    Box(
        modifier.defaultMinSize(minWidth = Spacing.XXL, minHeight = Spacing.XXL).background(Pixel.Red, DialogueShape).padding(horizontal = Spacing.XS),
        contentAlignment = Alignment.Center,
    ) {
        Text("$count", style = MaterialTheme.typography.labelMedium, color = onFill(Pixel.Red), maxLines = 1)
    }
}

fun Modifier.quietClickable(enabled: Boolean = true, onClickLabel: String? = null, onClick: () -> Unit): Modifier =
    clickable(interactionSource = null, indication = null, enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)

@Composable
fun Modifier.focusRing(shape: Shape, color: Color = Pixel.Blue, forced: Boolean = false): Modifier {
    var focused by remember { mutableStateOf(false) }
    return this.onFocusChanged { focused = it.isFocused }.then(if (focused || forced) Modifier.border(2.dp, color, shape) else Modifier)
}

@Composable
fun ListRow(
    modifier: Modifier = Modifier,
    lead: @Composable () -> Unit = {},
    trail: @Composable () -> Unit = {},
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    highlight: Boolean = true,
    content: @Composable () -> Unit,
) {
    val shape = GroupShape
    val source = remember { MutableInteractionSource() }
    val hovering by source.collectIsHoveredAsState()
    Row(
        modifier
            .let { if (onClick != null) it.pressScale(source) else it }
            .fillMaxWidth()
            .groupPlate()
            .clip(shape)
            .let { if (hovering && onClick != null) it.background(Pixel.Blue.copy(alpha = 0.06f)) else it }
            .let {
                when {
                    onClick == null -> it
                    highlight -> it.focusRing(shape).clickable(interactionSource = source, indication = LocalIndication.current, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
                    else -> it.focusRing(shape).clickable(interactionSource = source, indication = null, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
                }
            }
            .defaultMinSize(minHeight = 64.dp)
            .padding(horizontal = Spacing.XL, vertical = Spacing.M + Spacing.XS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        lead()
        Column(Modifier.weight(1f)) { content() }
        trail()
    }
}

@Composable
fun ToggleRow(label: String, on: Boolean, modifier: Modifier = Modifier, detail: String? = null, onChange: (Boolean) -> Unit) {
    val ui = app.pokeplan.ui.LocalUiSound.current
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Spacing.Target)
            .clip(PixelShape)
            .focusRing(PixelShape)
            .toggleable(value = on, role = Role.Switch, onValueChange = { ui(app.pokeplan.ui.Sfx.SELECT); onChange(it) })
            .padding(vertical = Spacing.S),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        PixelToggle(on)
    }
}

@Composable
fun ChoiceRow(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, lead: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    val shape = DialogueShape
    val fill = if (selected) Pixel.Blue.copy(alpha = 0.10f).compositeOver(Pixel.Panel) else Pixel.Panel
    val frame = if (LocalInBox.current) Modifier.background(fill, shape) else Modifier.pixelFrame(fill, if (selected) Pixel.Blue else Pixel.Border)
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Spacing.Target)
            .then(frame)
            .clip(shape)
            .focusRing(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Spacing.M, vertical = Spacing.XS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        Box(Modifier.size(20.dp).pixelFrame(Pixel.Panel, if (selected) Pixel.Blue else Pixel.InkSoft), contentAlignment = Alignment.Center) {
            if (selected) Box(Modifier.size(8.dp).background(Pixel.Blue))
        }
        lead()
        Box(Modifier.weight(1f)) { content() }
    }
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { caption = true }, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
}

@Composable
fun Accordion(
    title: String, modifier: Modifier = Modifier, summary: String? = null, startOpen: Boolean = false,
    /** A number shown beside the title, "Quick actions (7)", so a closed header still says what is inside. */
    count: Int? = null,
    /** Where the open state lives when it has to outlast this screen (Home); null keeps it with the composition. */
    memory: androidx.compose.runtime.snapshots.SnapshotStateMap<String, Boolean>? = null,
    content: @Composable () -> Unit,
) {
    val ui = app.pokeplan.ui.LocalUiSound.current
    var local by remember { mutableStateOf(startOpen) }
    val open = memory?.get(title) ?: local
    val toggle = { if (memory != null) memory[title] = !open else local = !open }
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clip(DialogueShape)
                .focusRing(DialogueShape)
                .clickable(role = Role.Button, onClickLabel = if (open) "Hide $title" else "Show $title") { ui(app.pokeplan.ui.Sfx.CURSOR); toggle() }
                .semantics { stateDescription = if (open) "Shown" else "Hidden" },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            // The title keeps its full width; the summary is the part that gives way (an ellipsis) when the text is large.
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(if (count != null) "$title ($count)" else title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
                if (!open && summary != null) Text(summary, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
            }
            app.pokeplan.ui.Glyph(if (open) "chevron-up" else "chevron-down", Pixel.Ink, size = 20.dp)
        }
        Reveal(open) { content() }
    }
}
