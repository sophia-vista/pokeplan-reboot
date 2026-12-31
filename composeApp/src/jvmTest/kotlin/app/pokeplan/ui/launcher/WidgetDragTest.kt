package app.pokeplan.ui.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.GameStore
import app.pokeplan.app.grantPokemon
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Place
import app.pokeplan.ui.UiThread
import app.pokeplan.ui.pumpedScene
import app.pokeplan.ui.settleScene
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class WidgetDragTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock {
        override fun nowMillis() = 1_760_000_000_000L
    }

    private fun started() = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(7)).also { it.start("Sophia", 25) }

    private val fakeApps = listOf("Messages", "Phone").map { LauncherApp("pkg.$it", it, AppCategory.OTHER) }

    private val fakeHost = object : LauncherHost {
        override suspend fun icon(key: String) = null
        override fun open(key: String) {}
        override fun appInfo(key: String) {}
        override fun uninstall(key: String) {}
        override fun openBaseSettings() {}
        override fun openPokemon(id: String) {}
        override fun openApp(place: Place) {}
    }

    @Test
    fun aWidgetFollowsTheDragAndGrowsFromItsCorner() {
        val store = started()
        listOf(1, 4, 7, 39, 52).forEach { store.grantPokemon(it, "test") }
        val model = AppModel(store)
        var prefs by mutableStateOf(LauncherPrefs.decode("").pin("pkg.Phone").pin("pkg.Messages"))
        val env = {
            WidgetEnv(
                model, fakeApps, prefs, fakeHost, null, 3, TodayState(store.today), BuddyMood(), false, true,
                { prefs = it }, {}, {}, {}, {}, {}, {}, {},
            )
        }
        val scene = pumpedScene(width = 540, height = 1170, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Night)) { GridHomePage(env(), null) } }
        }
        var nanos = 0L
        fun frames(n: Int = 20) { nanos = settleScene(scene, nanos, n) }
        try {
            frames()
            val before = prefs.gridWidgets.first { it.kind == WidgetKind.NAV }
            val rowPx = WidgetGrid.ROW_DP * 1.5f
            val from = Offset(150f, 420f)
            scene.sendPointerEvent(PointerEventType.Press, from)
            frames(2)
            scene.sendPointerEvent(PointerEventType.Move, from + Offset(0f, rowPx))
            frames(2)
            scene.sendPointerEvent(PointerEventType.Move, from + Offset(0f, rowPx * 2))
            frames(2)
            scene.sendPointerEvent(PointerEventType.Release, from + Offset(0f, rowPx * 2))
            frames(4)
            val moved = prefs.gridWidgets.first { it.kind == WidgetKind.NAV }
            assertEquals(before.row + 2, moved.row, "the drag moved the shortcuts two rows down")
            val corner = Offset(474f, 24f + (moved.bottom * rowPx) - 42f)
            scene.sendPointerEvent(PointerEventType.Press, corner)
            frames(2)
            scene.sendPointerEvent(PointerEventType.Move, corner + Offset(0f, rowPx))
            frames(2)
            scene.sendPointerEvent(PointerEventType.Release, corner + Offset(0f, rowPx))
            frames(4)
            val resized = prefs.gridWidgets.first { it.kind == WidgetKind.NAV }
            assertEquals(moved.h + 1, resized.h, "the corner pulled it one row taller")
            assertEquals(moved.row, resized.row)
        } finally {
            scene.close()
        }
    }

    @Test
    fun aWidgetHeldAtTheEdgeHopsToTheNextPage() {
        val store = started()
        val model = AppModel(store)
        var prefs by mutableStateOf(LauncherPrefs.decode(""))
        var wentTo = -1
        val scene = pumpedScene(width = 540, height = 1170, density = Density(1.5f, 1f)) {
            PixelTheme {
                Box(Modifier.fillMaxSize().background(Pixel.Night)) {
                    GridHomePage(
                        WidgetEnv(
                            model, fakeApps, prefs, fakeHost, null, 3, TodayState(store.today), BuddyMood(), false, true,
                            { prefs = it }, {}, {}, {}, {}, {}, {}, {}, pages = prefs.pages, goToPage = { wentTo = it },
                        ), null,
                    )
                }
            }
        }
        var nanos = 0L
        fun frames(n: Int = 10, pause: Long = 50_000_000L) { nanos = settleScene(scene, nanos, n, pause) }
        try {
            frames()
            val nav = prefs.gridWidgets.first { it.kind == WidgetKind.NAV }
            val ptr = PointerEventType
            val from = Offset(150f, 24f + nav.row * WidgetGrid.ROW_DP * 1.5f + 60f)
            scene.sendPointerEvent(ptr.Press, from)
            frames(2)
            scene.sendPointerEvent(ptr.Move, from + Offset(150f, 0f))
            frames(2)
            scene.sendPointerEvent(ptr.Move, Offset(525f, from.y))
            frames(2)
            for (i in 0 until 12) {
                scene.sendPointerEvent(ptr.Move, Offset(526f - i % 2, from.y))
                frames(1, 100_000_000L)
            }
        } finally {
            scene.close()
        }
        assertEquals(WidgetPage.TODAY, prefs.gridWidgets.first { it.kind == WidgetKind.NAV }.page, "held at the right side, the shortcuts hopped to Today")
        assertEquals(1, wentTo, "and the launcher went to that page")
    }
}
