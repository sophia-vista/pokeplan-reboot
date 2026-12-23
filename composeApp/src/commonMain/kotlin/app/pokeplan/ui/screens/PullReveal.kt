package app.pokeplan.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import app.pokeplan.ui.BackHandler
import app.pokeplan.ui.theme.Spacing

private const val REVEAL_MS = 140

@Stable
class PullRevealState internal constructor(private val scroll: ScrollableState, private val threshold: Float, private val keepOpen: () -> Boolean, private val onClose: () -> Unit) {
    var open by mutableStateOf(false)
        private set
    private var pulled = 0f

    fun show() { open = true }

    fun close() { open = false; onClose() }

    val connection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || scroll.canScrollBackward || available.y <= 0f) {
                pulled = 0f
                return Offset.Zero
            }
            if (open) return Offset(0f, available.y)
            pulled += available.y
            if (pulled < threshold) return Offset(0f, available.y)
            pulled = 0f
            open = true
            return Offset(0f, available.y)
        }

        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || !open || scroll.canScrollBackward || keepOpen() || available.y >= 0f) return Offset.Zero
            close()
            return Offset(0f, available.y)
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            pulled = 0f
            return Velocity.Zero
        }
    }
}

@Composable
fun rememberPullReveal(scroll: ScrollableState, keepOpen: () -> Boolean = { false }, onClose: () -> Unit = {}): PullRevealState {
    val threshold = with(LocalDensity.current) { Spacing.XXL.toPx() }
    val state = remember(scroll, threshold) { PullRevealState(scroll, threshold, keepOpen, onClose) }
    BackHandler(enabled = state.open, onBack = state::close)
    return state
}

fun Modifier.pullReveal(state: PullRevealState): Modifier = nestedScroll(state.connection)

@Composable
fun PullRevealSlot(state: PullRevealState, reduceMotion: Boolean, content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(
        visible = state.open,
        enter = if (reduceMotion) EnterTransition.None else expandVertically(tween(REVEAL_MS), expandFrom = Alignment.Top) + fadeIn(tween(REVEAL_MS)),
        exit = if (reduceMotion) ExitTransition.None else shrinkVertically(tween(REVEAL_MS), shrinkTowards = Alignment.Top) + fadeOut(tween(REVEAL_MS)),
    ) {
        Column(Modifier.padding(bottom = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M), content = content)
    }
}
