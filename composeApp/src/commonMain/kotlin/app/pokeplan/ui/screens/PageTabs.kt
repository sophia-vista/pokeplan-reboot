package app.pokeplan.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.focusRing



@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun <T> PageTabs(tabs: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val accent = Pixel.Tone
    val ui = app.pokeplan.ui.LocalUiSound.current
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.bodyLarge
    val tab: @Composable (T, Modifier) -> Unit = { t, modifier ->
        val on = t == selected
        Box(
            modifier.defaultMinSize(minHeight = Spacing.Target).focusRing(PixelShape)
                .selectable(on, role = Role.Tab) { ui(app.pokeplan.ui.Sfx.CURSOR); onSelect(t) },
        ) {
            Text(
                label(t), Modifier.align(Alignment.Center).padding(horizontal = Spacing.XS, vertical = Spacing.M),
                style = style, color = if (on) accent else Pixel.InkSoft, textAlign = TextAlign.Center,
            )
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp).background(if (on) accent else Color.Transparent))
        }
    }
    Column(Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = Spacing.M)) {
            val total = tabs.sumOf { label(it).length + 3 }
            val fits = with(LocalDensity.current) {
                tabs.all { t ->
                    val word = label(t).split(' ').maxOf { measurer.measure(it, style, softWrap = false).size.width }
                    word + (Spacing.XS * 2).roundToPx() <= constraints.maxWidth * (label(t).length + 3) / total
                }
            }
            if (fits) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup()) {
                tabs.forEach { t -> tab(t, Modifier.weight(label(t).length + 3f).fillMaxHeight()) }
            } else FlowRow(Modifier.fillMaxWidth().selectableGroup()) {
                tabs.forEach { t -> tab(t, Modifier.weight(1f)) }
            }
        }
        HorizontalDivider(color = Pixel.Border)
    }
}
