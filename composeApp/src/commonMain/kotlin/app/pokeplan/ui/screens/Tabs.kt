package app.pokeplan.ui.screens

import app.pokeplan.ui.drawnIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.stateDescription
import app.pokeplan.ui.theme.pixelFrame
import app.pokeplan.ui.theme.GlyphKey
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import app.pokeplan.ui.pressScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.alpha
import app.pokeplan.ui.theme.Sizes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.LocalFrameTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.focusRing
import app.pokeplan.ui.theme.groupPlate
import app.pokeplan.ui.theme.KeyLabel
import app.pokeplan.ui.theme.PixelKey
import app.pokeplan.ui.pokemon.label

@Composable
fun TabButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, key: Color = LocalFrameTone.current?.band ?: Pixel.Blue, role: Role = Role.Tab, horizontal: androidx.compose.ui.unit.Dp = Spacing.M) {
    PixelKey(onClick, modifier, key = key, selected = selected, enabled = enabled, fill = true, role = role, horizontal = horizontal) { look -> KeyLabel(label, look) }
}

@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, key: Color) = TabButton(label, selected, onClick, modifier, key = key)

@Composable
fun <T> PixelDropdown(
    options: List<T?>, selected: T?, text: (T?) -> String, onSelect: (T?) -> Unit, modifier: Modifier = Modifier,
    key: Color = LocalFrameTone.current?.band ?: Pixel.Blue, placeholder: String = "Choose", enabled: Boolean = true, label: String? = null,
    lines: Int = 1,
    icon: String? = null,
) {
    if (label != null) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            FormLabel(label)
            PixelDropdown(options, selected, text, onSelect, Modifier.fillMaxWidth(), key, placeholder, enabled, lines = lines)
        }
        return
    }
    var open by remember { mutableStateOf(false) }
    var anchor by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val current = if (selected == null && null !in options) placeholder else text(selected)
    val ui = app.pokeplan.ui.LocalUiSound.current
    val ink = if (enabled) Pixel.Ink else Pixel.InkSoft.copy(alpha = 0.55f)
    Box(modifier.onSizeChanged { anchor = it }) {
        if (icon != null) GlyphKey(icon, placeholder, { open = !open }, Modifier.semantics { stateDescription = current })
        else Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target)
                .pixelFrame(if (enabled) Pixel.Panel else Pixel.Shade, if (open) key else if (enabled) Pixel.InkSoft else Pixel.Border.copy(alpha = 0.5f))
                .focusRing(PixelShape)
                .clickable(enabled = enabled, role = Role.Button) { open = !open; ui(app.pokeplan.ui.Sfx.CONFIRM) }
                .padding(horizontal = Spacing.M, vertical = Spacing.S),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(current, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = ink, maxLines = lines, overflow = TextOverflow.Ellipsis)
            app.pokeplan.ui.Glyph(if (open) "chevron-up" else "chevron-down", ink, size = 16.dp)
        }
        if (open) androidx.compose.ui.window.Popup(
            alignment = if (icon != null) Alignment.TopEnd else Alignment.TopStart, offset = androidx.compose.ui.unit.IntOffset(0, anchor.height),
            onDismissRequest = { open = false }, properties = androidx.compose.ui.window.PopupProperties(focusable = true),
        ) {
            Column(
                Modifier.drawnIn().width(if (icon != null) Sizes.DexRegionKey else with(density) { anchor.width.toDp() }).heightIn(max = 320.dp).groupPlate()
                    .verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = Spacing.M, vertical = Spacing.S),
            ) {
                options.forEach { option ->
                    val on = option == selected
                    val label = text(option)
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = Spacing.Target)
                            .selectable(selected = on, role = Role.RadioButton) { onSelect(option); open = false },
                        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (on) Pixel.Tone else Pixel.Ink)
                        if (on) app.pokeplan.ui.Glyph("check", Pixel.Tone, size = 16.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun NavButton(label: String, iconItem: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ui = app.pokeplan.ui.LocalUiSound.current
    val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val hovering by source.collectIsHoveredAsState()
    Column(
        modifier
            .pressScale(source)
            .defaultMinSize(minHeight = 64.dp)
            .clip(PixelShape)
            .background(if (selected) Color.White.copy(alpha = if (hovering) 0.32f else 0.24f) else if (hovering) Color.White.copy(alpha = 0.12f) else Color.Transparent)
            .focusRing(PixelShape)
            .clickable(interactionSource = source, indication = androidx.compose.foundation.LocalIndication.current, role = Role.Tab) { ui(app.pokeplan.ui.Sfx.CURSOR); onClick() }
            .semantics { this.selected = selected }
            .padding(bottom = Spacing.S, top = Spacing.XS),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = Spacing.XS).size(width = 20.dp, height = 3.dp).background(if (selected) Color.White else Color.Transparent))
        Box(Modifier.alpha(if (selected) 1f else 0.7f)) { ItemIcon(iconItem, size = Sizes.Icon, description = null) }
        PixelLabel(label, if (selected) Color.White else Color.White.copy(alpha = 0.78f), small = true)
    }
}
