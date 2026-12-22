package app.pokeplan.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import app.pokeplan.ui.Ease
import app.pokeplan.ui.screens.LocalReduceMotion

const val REVEAL_IN_MS = 220
const val REVEAL_OUT_MS = 160

/**
 * What a tap opens under its row (an accordion, a folded field, a picker): its height glides, so what is below moves instead of jumping
 * (DESIGN_SYSTEM 12C.3). Instant under Reduce motion. [gap] is the space above the content; it moves with it, so the parent adds none.
 */
@Composable
fun Reveal(open: Boolean, modifier: Modifier = Modifier, gap: Dp = Spacing.S, content: @Composable ColumnScope.() -> Unit) {
    val calm = LocalReduceMotion.current
    AnimatedVisibility(
        open, modifier,
        enter = if (calm) EnterTransition.None else expandVertically(tween(REVEAL_IN_MS, easing = Ease.Smooth), Alignment.Top) + fadeIn(tween(REVEAL_IN_MS, easing = Ease.Smooth)),
        exit = if (calm) ExitTransition.None else shrinkVertically(tween(REVEAL_OUT_MS, easing = Ease.Smooth), Alignment.Top) + fadeOut(tween(REVEAL_OUT_MS / 2)),
        label = "reveal",
    ) { Column(Modifier.padding(top = gap), content = content) }
}
