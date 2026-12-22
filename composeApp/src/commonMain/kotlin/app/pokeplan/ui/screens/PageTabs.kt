package app.pokeplan.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.focusRing

/**
 * One row of underlined tabs under a page's header: the selected one has its words and a bar in the page's accent. Each tab takes
 * room for its own word, so a long one is not cut at large text.
 */
@Composable
internal fun <T> PageTabs(tabs: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val accent = Pixel.Tone
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.M).height(IntrinsicSize.Min).selectableGroup()) {
            tabs.forEach { t ->
                val on = t == selected
                Box(
                    Modifier.weight(label(t).length + 3f).fillMaxHeight().defaultMinSize(minHeight = Spacing.Target).focusRing(PixelShape)
                        .selectable(on, role = Role.Tab) { onSelect(t) },
                ) {
                    Text(
                        label(t), Modifier.align(Alignment.Center).padding(horizontal = Spacing.XS, vertical = Spacing.M),
                        style = MaterialTheme.typography.bodyLarge, color = if (on) accent else Pixel.InkSoft, textAlign = TextAlign.Center,
                    )
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp).background(if (on) accent else Color.Transparent))
                }
            }
        }
        HorizontalDivider(color = Pixel.Border)
    }
}
