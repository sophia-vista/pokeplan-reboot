package app.pokeplan.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** A page that scrolls on its own leaves as much room under its last row as the saved, error and undo bars are tall (0.376.3 follow-up). */
class OverlayRoomTest {
    private fun scrollRange(inset: Float): Int {
        val state = androidx.compose.foundation.ScrollState(0)
        val scene = ImageComposeScene(width = 200, height = 400, density = Density(1f, 1f)) {
            CompositionLocalProvider(LocalOverlayInset provides inset.dp) {
                Column(Modifier.height(400.dp).fillMaxWidth().verticalScroll(state).overlayRoom()) { Box(Modifier.size(width = 100.dp, height = 600.dp)) }
            }
        }
        try { scene.render(0); scene.render(16_000_000) } finally { scene.close() }
        return state.maxValue
    }

    @Test
    fun theLastRowCanScrollClearOfTheBars() {
        val none = scrollRange(0f)
        assertEquals(200, none, "600 tall in a 400 window")
        assertEquals(none + 80, scrollRange(80f), "the bars' height is added under the last row")
    }
}
