package app.pokeplan.ui.theme

import kotlin.math.roundToInt
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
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
        val outer = LocalGroupEdges.current.takeIf { title == null && LocalInBox.current }
        val own = remember { GroupEdges() }
        val edges = outer ?: own
        val plate = if (LocalInBox.current) Modifier else Modifier.groupPlate().padding(horizontal = Spacing.L, vertical = Spacing.S)
        CompositionLocalProvider(LocalInBox provides true, LocalGroupEdges provides edges) {
            Column(Modifier.fillMaxWidth().then(plate).onPlaced { own.place = it; own.height = it.size.height }, content = content)
        }
        if (footer != null) Text(footer, Modifier.padding(top = Spacing.S), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
fun ContentGroup(
    title: String? = null, modifier: Modifier = Modifier, trail: String? = null, footer: String? = null, gap: Dp = Spacing.M,
    content: @Composable ColumnScope.() -> Unit,
) {
    val air = if (LocalInBox.current) 0.dp else Spacing.S
    GroupBox(title, modifier, trail, footer) {
        Column(Modifier.fillMaxWidth().padding(vertical = air), verticalArrangement = Arrangement.spacedBy(gap), content = content)
    }
}

val LocalInBox = compositionLocalOf { false }

private class GroupEdges {
    var place: LayoutCoordinates? = null
    var height by mutableIntStateOf(0)
}

private val LocalGroupEdges = compositionLocalOf<GroupEdges?> { null }

@Composable
internal fun Modifier.betweenRows(): Modifier {
    val edges = LocalGroupEdges.current ?: return this
    var top by remember { mutableIntStateOf(-1) }
    return onGloballyPositioned { line ->
        val place = edges.place
        if (place != null && place.isAttached && place.findRootCoordinates() == line.findRootCoordinates()) top = place.localPositionOf(line, Offset.Zero).y.roundToInt()
    }.drawWithContent {
        val edge = (Spacing.XS + Sizes.Hairline).roundToPx()
        if (top < 0 || (top > edge && top < edges.height - edge)) drawContent()
    }
}

@Composable
fun GroupLine(start: Dp = 0.dp) = Box(Modifier.fillMaxWidth().padding(start = start).betweenRows().height(Sizes.Hairline).background(Pixel.Border))

val AfterTick = Spacing.Target + Spacing.M

@Composable
fun IconTile(icon: String, tint: Color) = Box(
    Modifier.size(Sizes.TileM).background(tint.copy(alpha = if (Pixel.dark) 0.34f else 0.22f).compositeOver(Pixel.Panel), GroupShape), contentAlignment = Alignment.Center,
) { ItemIcon(icon, size = 28.dp, description = null) }
