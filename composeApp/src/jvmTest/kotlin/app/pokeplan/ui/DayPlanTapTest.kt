package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class DayPlanTapTest {
    @get:Rule val uiThread = UiThread()
    @Test
    fun tapATaskThenAnHour() {
        val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
        val store = GameStore(MemoryStorage(), clock).also { it.start("Tester", 25); it.markRewardsSeen(); it.changeSettings { s -> s.copy(calendarHintDismissed = true) } }
        store.addTask("Reply to mail", app.pokeplan.plan.Rank.E, planned = store.today)
        val model = AppModel(store).also { it.eventsView = app.pokeplan.ui.plan.EventsView.DAY }
        val scene = ImageComposeScene(width = 540, height = 2400, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.PlanView(model, app.pokeplan.ui.screens.PlanSection.CALENDAR, {}, {}, {}) } }
        }
        var nanos = 0L
        fun settle(n: Int = 30) = repeat(n) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
        fun shot(name: String) = File("build/screenshots/$name.png").apply { parentFile.mkdirs() }.writeBytes(scene.render(nanos).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        fun tap(x: Float, y: Float) { scene.sendPointerEvent(PointerEventType.Press, Offset(x, y)); settle(2); scene.sendPointerEvent(PointerEventType.Release, Offset(x, y)); settle() }
        settle()
        tap(270f, 2370f)
        shot("daytap-0")
        tap(165f, 2346f)
        shot("daytap-1")
        tap(300f, 930f)
        shot("daytap-2")
        scene.close()
        val picked = store.data.tasks.first { it.title == "Finish your first task" }
        kotlin.test.assertEquals(14, picked.plannedTime?.hour, "tapping the task, then the 14:00 hour, plans it for the afternoon (no dragging)")
        kotlin.test.assertEquals(store.today, picked.planned)
    }
}
