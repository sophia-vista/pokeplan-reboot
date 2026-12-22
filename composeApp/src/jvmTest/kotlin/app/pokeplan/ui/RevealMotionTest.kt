package app.pokeplan.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.theme.Reveal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What opens under a row glides at the screen's own frame rate (DESIGN_SYSTEM 12C.3): never one jump, never a handful of steps. */
@OptIn(ExperimentalComposeUiApi::class)
class RevealMotionTest {
    private fun heights(calm: Boolean, from: Boolean): List<Int> {
        var open by mutableStateOf(from)
        var height = 0
        val seen = mutableListOf<Int>()
        val scene = ImageComposeScene(width = 200, height = 400, density = Density(1f, 1f)) {
            CompositionLocalProvider(LocalReduceMotion provides calm) {
                Column(Modifier.onSizeChanged { height = it.height }) { Box(Modifier.height(48.dp)); Reveal(open, gap = 0.dp) { Box(Modifier.height(200.dp)) } }
            }
        }
        var nanos = 0L
        fun frame() { scene.render(nanos); nanos += 16_666_667L }
        repeat(3) { frame() }
        open = !from
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        repeat(24) { frame(); seen += height }
        scene.close()
        return seen
    }

    @Test
    fun openingAndClosingGlide() {
        val opening = heights(calm = false, from = false)
        assertEquals(248, opening.last())
        assertEquals(opening.sorted(), opening, "opening never goes back")
        assertTrue(opening.distinct().size >= 9, "only ${opening.distinct()}")
        assertTrue(opening.zipWithNext { a, b -> b - a }.max() < 80, "one frame jumps too far: $opening")
        val closing = heights(calm = false, from = true)
        assertEquals(48, closing.last())
        assertTrue(closing.distinct().size >= 6, "only ${closing.distinct()}")
    }

    @Test
    fun reduceMotionIsInstant() = assertEquals(listOf(48, 248), (listOf(48) + heights(calm = true, from = false).drop(1)).distinct())
}
