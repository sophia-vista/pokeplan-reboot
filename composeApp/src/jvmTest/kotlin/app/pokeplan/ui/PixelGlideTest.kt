package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.screens.Segments
import app.pokeplan.ui.screens.segmentRows
import app.pokeplan.ui.theme.ExpBar
import app.pokeplan.ui.theme.FinishingRow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.theme.PixelToggle
import app.pokeplan.ui.theme.Reveal
import app.pokeplan.ui.theme.RollingNumber
import app.pokeplan.ui.theme.TickButton
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class PixelGlideTest {
    @get:Rule val uiThread = UiThread()

    private class Film(val changed: List<Boolean>, val hz: Int, val restless: Boolean, val last: IntArray) {
        val settled = changed.indexOfLast { it }
        val hold: Int get() {
            var run = 0
            var longest = 0
            for (i in 0..settled) if (changed[i]) run = 0 else { run++; longest = maxOf(longest, run) }
            return (longest + 1) * 1000 / hz
        }
    }

    private fun film(hz: Int, calm: Boolean = false, content: @Composable (on: Boolean) -> Unit): Film {
        val on = mutableStateOf(false)
        val scene = pumpedScene(400, 240, Density(DENSITY, 1f)) {
            CompositionLocalProvider(LocalReduceMotion provides calm) {
                PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(8.dp)) { content(on.value) } }
            }
        }
        val step = 1_000_000_000L / hz
        var nanos = 1_000_000_000L
        fun shot(): IntArray {
            val image = pumpFrame(scene, nanos, step)
            nanos += step
            return image.use { it.toComposeImageBitmap().toPixelMap().buffer.copyOf() }
        }
        try {
            var before = shot()
            repeat(20) { before = shot() }
            on.value = true
            Snapshot.sendApplyNotifications()
            val changed = List(hz) { shot().let { now -> (!now.contentEquals(before)).also { before = now } } }
            return Film(changed, hz, scene.hasInvalidations(), before)
        } finally { scene.close() }
    }

    private val moments: Map<String, @Composable (Boolean) -> Unit> = mapOf(
        "tabs" to { on -> Segments(listOf("Day", "Week", "All"), if (on) 2 else 0) {} },
        "switch" to { on -> PixelToggle(on) },
        "tick" to { on -> TickButton("Done", {}, done = on) },
        "row opens" to { on -> Column { Reveal(on) { Box(Modifier.width(120.dp).height(60.dp).background(Color.Blue)) }; Box(Modifier.width(120.dp).height(20.dp).background(Color.Red)) } },
        "row closes" to { on -> Reveal(!on) { Box(Modifier.width(120.dp).height(60.dp).background(Color.Blue)) } },
        "bar" to { on -> PixelBar(if (on) 1f else 0.1f) },
        "bar, a little" to { on -> PixelBar(if (on) 0.2f else 0.1f) },
        "bar, emptying" to { on -> PixelBar(if (on) 0.2f else 0.9f) },
        "number" to { on -> RollingNumber(if (on) "1345" else "1225", MaterialTheme.typography.bodyLarge) },
        "page" to { on -> ScreenSwitch(on, depth = { if (it) 1 else 0 }) { Box(Modifier.fillMaxSize().background(if (it) Color.Blue else Color.Green)) } },
        "page back" to { on -> ScreenSwitch(on, depth = { if (it) 0 else 1 }) { Box(Modifier.fillMaxSize().background(if (it) Color.Blue else Color.Green)) } },
    )

    @Test
    fun everyMomentAnswersInItsFirstFrameAndNeverStalls() {
        val said = moments.flatMap { (name, moment) ->
            listOf(60, 120).map { hz ->
                val film = film(hz, content = moment)
                println("$name at $hz: ${film.settled * 1000 / hz} ms, longest hold ${film.hold} ms")
                listOfNotNull(
                    "does not answer at once".takeUnless { film.changed.first() },
                    "holds ${film.hold} ms".takeIf { film.hold > HOLD_MS },
                    "lasts ${film.settled * 1000 / hz} ms".takeIf { film.settled * 1000 / hz > LONGEST_MS },
                    "still draws at rest".takeIf { film.restless },
                ).map { "$name at $hz: $it" }
            }.flatten()
        }
        assertEquals(emptyList(), said)
    }

    @Test
    fun reduceMotionShowsTheEndAtOnce() = moments.forEach { (name, moment) ->
        val film = film(60, calm = true, content = moment)
        assertTrue(film.changed.first(), name)
        assertEquals(0, film.settled, name)
        assertFalse(film.restless, name)
    }

    @Test
    fun aFullBarStaysInsideItsEdgeInEveryFrame() {
        val fill = Color(0xFFFF00FF)
        listOf<@Composable (Float) -> Unit>({ PixelBar(it, color = fill) }, { ExpBar(it, "Exp", color = fill, tag = "") }).forEach { bar ->
            listOf(0f to 1f, 0.95f to 1f, 1f to 0f).forEach { (from, to) ->
                val value = mutableStateOf(from)
                val scene = pumpedScene(300, 60, Density(DENSITY, 1f)) { PixelTheme { Box(Modifier.padding(10.dp)) { bar(value.value) } } }
                var nanos = 1_000_000_000L
                try {
                    nanos = settleScene(scene, nanos, 5, FRAME)
                    value.value = to
                    Snapshot.sendApplyNotifications()
                    repeat(40) {
                        val map = pumpFrame(scene, nanos, FRAME).use { it.toComposeImageBitmap().toPixelMap() }
                        nanos += FRAME
                        val left = 10 * DENSITY + 2 * DENSITY
                        val right = 300 - left
                        for (y in 0 until map.height) for (x in 0 until map.width) if (x < left - 1 || x >= right + 1) {
                            val c = map[x, y]
                            assertFalse(c.red > 0.9f && c.blue > 0.9f && c.green < 0.8f && c.alpha > 0.5f, "fill at $x, $y going $from to $to")
                        }
                    }
                } finally {
                    scene.close()
                }
            }
        }
    }

    @Test
    fun aFinishedRowTicksThenCloses() {
        var gone = false
        val scene = pumpedScene(300, 200, Density(DENSITY, 1f)) { PixelTheme { Column { FinishingRow(true, { gone = true }) { TickButton("Done", {}) } } } }
        var nanos = 1_000_000_000L
        var frames = 0
        try {
            while (!gone && frames < 300) {
                pumpFrame(scene, nanos, FRAME).close()
                nanos += FRAME
                frames++
            }
        } finally {
            scene.close()
        }
        assertTrue(gone)
        assertTrue(frames > 25, "$frames frames")
    }

    @Test
    fun positionsAreWholeArtPixels() {
        for (step in 0..100) assertEquals(0, PixelGlide.snap(step * 3.37f, 6) % 6)
        assertEquals(48, PixelGlide.millisFor(12f, 6, 300))
        assertEquals(300, PixelGlide.millisFor(900f, 6, 300))
    }

    @Test
    fun tabsWrapOnlyWhenTheirWordsDoNotFit() {
        assertEquals(listOf(listOf(0, 1, 2, 3)), segmentRows(listOf(40, 40, 40, 40), 160))
        assertEquals(listOf(listOf(0, 1), listOf(2, 3)), segmentRows(listOf(40, 40, 40, 40), 130))
        assertEquals(listOf(listOf(0), listOf(1)), segmentRows(listOf(400, 40), 130))
    }

    private companion object {
        const val DENSITY = 2f
        const val FRAME = 16_666_667L
        const val HOLD_MS = 60
        const val LONGEST_MS = 460
    }
}
