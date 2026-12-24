package app.pokeplan.ui.screens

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
    Layout(content = { slots.forEach { (slot, gap) -> Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) { slot() } } }) { parts, constraints ->
        val placeables = parts.map { it.measure(constraints.copy(minHeight = 0)) }
        val shown = placeables.count { it.height > 0 }
        val gap = Spacing.L.roundToPx()
        layout(constraints.maxWidth, placeables.sumOf { it.height } + gap * (shown - 1).coerceAtLeast(0)) {
            var y = 0
            placeables.forEach { it.placeRelative(0, y); if (it.height > 0) y += it.height + gap }
        }
    }
}
