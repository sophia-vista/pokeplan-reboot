package app.pokeplan.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.ItemIcon

val GroupShape: Shape = StairShape(pixelRound(5))

@Composable
fun Modifier.groupPlate(fill: Color = Pixel.Panel): Modifier = pixelFrame(fill, Pixel.Border).clip(GroupShape)

@Composable
fun GroupBox(
    title: String? = null,
    modifier: Modifier = Modifier,
    trail: String? = null,
    footer: String? = null,
    color: Color = Pixel.Ink,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        if (title != null) Row(
            Modifier.fillMaxWidth().padding(end = Spacing.L, bottom = Spacing.S),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = color)
            if (trail != null) Text(trail, style = MaterialTheme.typography.titleSmall)
        }
        Column(Modifier.fillMaxWidth().groupPlate().padding(horizontal = Spacing.L, vertical = Spacing.Tight), content = content)
        if (footer != null) Text(footer, Modifier.padding(top = Spacing.S), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
fun GroupLine(start: Dp = 0.dp) = Box(Modifier.fillMaxWidth().padding(start = start).height(Sizes.Hairline).background(Pixel.Border))

@Composable
fun IconTile(icon: String, tint: Color) = Box(
    Modifier.size(Sizes.TileM).background(tint.copy(alpha = if (Pixel.dark) 0.34f else 0.22f).compositeOver(Pixel.Panel), GroupShape), contentAlignment = Alignment.Center,
) { ItemIcon(icon, size = 28.dp, description = null) }
