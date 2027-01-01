package app.pokeplan.ui.screens

import app.pokeplan.ui.theme.GroupBox
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.Spacing

@Composable
internal fun TodayStack(
    scene: @Composable () -> Unit,
    today: @Composable () -> Unit,
    actions: @Composable () -> Unit = {},
    lines: @Composable () -> Unit = {},
    party: @Composable () -> Unit = {},
    found: @Composable () -> Unit = {},
) {
    val slots = listOf(scene to Spacing.M, today to Spacing.M, actions to Spacing.S, lines to 0.dp, party to Spacing.M, found to Spacing.M)
    Layout(content = { slots.forEach { (slot, gap) -> Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) { if (slot === lines) GroupBox { slot() } else slot() } } }) { parts, constraints ->
        val emptyGroup = Spacing.S.roundToPx() * 2
        val placeables = parts.mapIndexed { i, part -> part.measure(constraints.copy(minHeight = 0)).takeIf { it.height > if (slots[i].first === lines) emptyGroup else 0 } }.filterNotNull()
        val shown = placeables.size
        val gap = Spacing.L.roundToPx()
        layout(constraints.maxWidth, placeables.sumOf { it.height } + gap * (shown - 1).coerceAtLeast(0)) {
            var y = 0
            placeables.forEach { it.placeRelative(0, y); y += it.height + gap }
        }
    }
}
