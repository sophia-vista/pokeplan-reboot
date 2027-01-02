package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.theme.PixelTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class PageMoveTest {
    @get:Rule val uiThread = UiThread()

    private fun film(calm: Boolean = false, steps: List<Pair<Int, () -> Unit>>, content: @Composable () -> Unit): List<PixelMap> {
        val scene = ImageComposeScene(WIDE, TALL, Density(1f, 1f)) {
            PixelTheme {
                val backdrop = rememberGraphicsLayer()
                Box(Modifier.fillMaxSize().recordedIn(backdrop)) { Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Black, Color.White)))) }
                CompositionLocalProvider(LocalPageBackdrop provides backdrop, LocalReduceMotion provides calm) { content() }
            }
        }
        var nanos = 1_000_000_000L
        fun shot(): PixelMap { val map = scene.render(nanos).use { it.toComposeImageBitmap().toPixelMap() }; nanos += FRAME; return map }
        try {
            repeat(5) { shot() }
            return steps.flatMap { (frames, act) -> act(); Snapshot.sendApplyNotifications(); List(frames) { shot() } }
        } finally { scene.close() }
    }

    @Composable
    private fun Page(mark: Color, top: Int) = Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(20.dp).background(BAND))
        Box(Modifier.offset(y = top.dp).fillMaxWidth().height(20.dp).background(mark))
    }

    private fun Color.near(other: Color) = abs(red - other.red) + abs(green - other.green) + abs(blue - other.blue) < 0.03f

    private fun seenThrough(map: PixelMap): Int {
        val edge = (0 until map.width).firstOrNull { map[it, LOW].near(Color.Blue) } ?: return 0
        return (edge + NOTCH until map.width).count { map[it, HIGH].near(Color.Red) }
    }

    @Test
    fun thePageUnderNeverShowsThroughASlide() {
        val on = mutableStateOf(false)
        val film = film(steps = listOf(30 to { on.value = true }, 30 to { on.value = false })) {
            ScreenSwitch(on.value, depth = { if (it) 1 else 0 }) { if (it) Page(Color.Blue, 80) else Page(Color.Red, 40) }
        }
        assertTrue(film.any { map -> map[WIDE - 1, LOW].near(Color.Blue) && !map[0, LOW].near(Color.Blue) }, "it slides")
        assertEquals(List(film.size) { 0 }, film.map(::seenThrough))
        assertTrue(film.last()[WIDE / 2, HIGH].near(Color.Red))
    }

    @Test
    fun aSidewaysMoveKeepsTheHeaderAndTheBackgroundSolid() {
        val on = mutableStateOf(false)
        val film = film(steps = listOf(6 to { on.value = true }, 30 to { on.value = false })) {
            ScreenSwitch(on.value) { if (it) Page(Color.Blue, 80) else Page(Color.Red, 40) }
        }
        val rest = film.last()
        film.forEachIndexed { i, map ->
            for (x in 0 until WIDE step 10) {
                assertTrue(map[x, 10].near(BAND), "header at $x in frame $i")
                assertTrue(map[x, 120].near(rest[x, 120]), "background at $x in frame $i")
            }
        }
        assertTrue(rest[WIDE / 2, HIGH].near(Color.Red))
        assertTrue(rest[WIDE / 2, LOW].near(rest[WIDE / 2, 120]))
    }

    @Test
    fun pagesWithOneKeyKeepTheirStateAndDoNotMove() {
        val at = mutableStateOf(1)
        val made = mutableListOf<Int>()
        val film = film(steps = listOf(20 to { at.value = 2 })) {
            ScreenSwitch(at.value, key = { "one" }) { remember { made += it; it }; Page(if (it == 1) Color.Red else Color.Blue, 40) }
        }
        assertEquals(listOf(1), made)
        assertTrue(film[1][WIDE / 2, HIGH].near(Color.Blue))
    }

    @Test
    fun aPageOverTheTabsSlidesInAndOut() {
        val open = mutableStateOf(false)
        val content: @Composable () -> Unit = { Page(Color.Red, 40); PageOver(open.value) { Page(Color.Blue, 80) } }
        val film = film(steps = listOf(30 to { open.value = true }, 30 to { open.value = false }), content = content)
        assertEquals(List(film.size) { 0 }, film.map(::seenThrough))
        assertTrue(film[29][0, LOW].near(Color.Blue))
        assertTrue(film[33][WIDE - 1, LOW].near(Color.Blue), "it is still there while it leaves")
        assertTrue(film.last()[WIDE - 1, HIGH].near(Color.Red))
        val still = film(calm = true, steps = listOf(2 to { open.value = true }, 2 to { open.value = false }), content = content)
        assertTrue(still[1][0, LOW].near(Color.Blue))
        assertTrue(still[3][0, HIGH].near(Color.Red))
    }

    private companion object {
        const val WIDE = 400
        const val TALL = 240
        const val LOW = 90
        const val HIGH = 50
        const val NOTCH = 24
        const val FRAME = 16_666_667L
        val BAND = Color(0xFF336699)
    }
}
