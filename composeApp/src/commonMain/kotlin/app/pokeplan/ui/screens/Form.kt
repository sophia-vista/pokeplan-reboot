package app.pokeplan.ui.screens

import app.pokeplan.ui.theme.caption
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.RowScope
import app.pokeplan.ui.overlayRoom
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.LocalFrameTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.focusRing

@Composable
fun FormLabel(text: String, modifier: Modifier = Modifier, color: Color = Pixel.InkSoft) {
    Text(text, modifier.semantics { caption = true }, style = MaterialTheme.typography.bodyMedium, color = color)
}

@Composable
fun FormBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth().padding(vertical = Spacing.S)) { content() }
}

@Composable
fun FormStack(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.L)) { content() }
}

@Composable
fun FormGroup(modifier: Modifier = Modifier, title: String? = null, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.L)) { content() }
    }
}

@Composable
fun FormDivider() {
    Rule(modifier = Modifier.padding(vertical = Spacing.XS))
}

@Composable
fun <T> PixelChoice(
    options: List<T?>, selected: T?, text: (T?) -> String, onSelect: (T?) -> Unit, modifier: Modifier = Modifier, label: String? = null,
    key: Color = LocalFrameTone.current?.band ?: Pixel.Blue, placeholder: String = "Choose",
) {
    val segmented = options.size in 2..4 && options.all { text(it).length <= SEGMENT_LABEL_MAX }
    if (!segmented) { PixelDropdown(options, selected, text, onSelect, modifier, key, placeholder, label = label); return }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        if (label != null) FormLabel(label)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            options.forEach { option -> TabButton(text(option), option == selected, { onSelect(option) }, Modifier.weight(segmentWeight(text(option), options.size)), key = key, horizontal = segmentInset(options.size)) }
        }
    }
}

const val SEGMENT_LABEL_MAX = 9

/** Two or three keys share a row evenly; from four on each takes room for its own word, so "Shopping" is not cut off beside "Note". */
internal fun segmentWeight(label: String, count: Int): Float = if (count < 4) 1f else label.length + 3f

internal fun segmentInset(count: Int) = if (count < 4) Spacing.M else Spacing.S

@Composable
fun FormDisclosure(title: String, open: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, detail: String? = null, content: @Composable () -> Unit) {
    val ui = app.pokeplan.ui.LocalUiSound.current
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clip(DialogueShape).focusRing(DialogueShape)
                .clickable(role = Role.Button, onClickLabel = if (open) "Hide $title" else "Show $title") { ui(app.pokeplan.ui.Sfx.CURSOR); onToggle() }
                .semantics { stateDescription = if (open) "Shown" else "Hidden" },
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            if (detail == null) Text(title, style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
            else Column(Modifier.weight(1f).padding(vertical = Spacing.S)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            Glyph(if (open) "chevron-up" else "chevron-down", Pixel.Ink, size = 20.dp)
        }
        app.pokeplan.ui.theme.Reveal(open) { content() }
    }
}

@Composable
fun FormSave(label: String, onClick: () -> Unit, accent: Color, modifier: Modifier = Modifier, enabled: Boolean = true, loading: Boolean = false) {
    PixelButton(label, onClick, modifier.fillMaxWidth(), accent, enabled = enabled, loading = loading, main = true)
}

/** The large title or figure at the top of a form. */
@Composable
fun FormHeadline(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, color = Pixel.Ink)
}

/**
 * One set value of a form as a line: the soft [label] on the left, the [value] in ink ([placeholder], soft, while empty)
 * and a chevron. The whole line is one button. The label column grows with the text size and the value wraps.
 */
@Composable
fun SettingLine(label: String, value: String, onClick: () -> Unit, placeholder: String = "", modifier: Modifier = Modifier, end: Boolean = false) {
    val shown = value.ifEmpty { placeholder }
    val labelWidth = SettingLabelWidth * LocalDensity.current.fontScale
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).focusRing(DialogueShape)
                .rowTap(null, onClick = onClick)
                .semantics(mergeDescendants = true) { contentDescription = listOf(label, shown).filter { it.isNotEmpty() }.joinToString(", ") }
                .padding(vertical = Spacing.M),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
        ) {
            // The button's one label says it all, so a screen reader does not hear the words twice.
            Text(label, Modifier.width(labelWidth).clearAndSetSemantics {}, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text(shown, Modifier.weight(1f).clearAndSetSemantics {}, textAlign = if (end) androidx.compose.ui.text.style.TextAlign.End else null, style = MaterialTheme.typography.bodyLarge, color = if (value.isEmpty()) Pixel.InkSoft else Pixel.Ink)
            Glyph("chevron-right", Pixel.InkSoft, size = 16.dp)
        }
        Rule()
    }
}

private val SettingLabelWidth = 100.dp

@Composable
fun FormSetting(label: String, value: String, open: String?, setOpen: (String?) -> Unit, placeholder: String = "Add", editor: @Composable () -> Unit) {
    val shown = open == label
    SettingLine(label, value, { setOpen(if (shown) null else label) }, placeholder = placeholder)
    app.pokeplan.ui.theme.Reveal(shown) {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { editor() }
    }
}

/**
 * The foot of a page, above the tab bar: one main key filling the row, or two keys of equal weight. Put it after a
 * scrolling body that takes `weight(1f)`, so the body scrolls under the foot's edge and its last row stays reachable.
 */
@Composable
fun PageFoot(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().overlayRoom().padding(horizontal = Spacing.Page, vertical = Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
