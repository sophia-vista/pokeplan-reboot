package app.pokeplan.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onLayoutRectChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule

class UiThreadTest {
    @get:Rule val uiThread = UiThread()

    @Test
    fun composesTimerNeverRunsBesideASlowLayout() {
        val threads = ConcurrentHashMap.newKeySet<Thread>()
        var side by mutableStateOf(10)
        val scene = ImageComposeScene(width = 100, height = 100, density = Density(1f)) {
            Column {
                Box(Modifier.size(side.dp).onLayoutRectChanged(throttleMillis = 0, debounceMillis = 0) { threads += Thread.currentThread() })
                Layout(content = {}) { _, _ -> layout(side, 1) { Thread.sleep(60) } }
            }
        }
        try {
            repeat(5) { side++; scene.render(it * 50_000_000L).close() }
        } finally { scene.close() }
        assertEquals<Set<Thread>>(setOf(Thread.currentThread()), threads)
    }

    @Test
    fun everyTestThatDrawsAPageRunsOnTheUiThread() {
        val missing = SourceScan.kotlinUnder(File("src/jvmTest/kotlin/app/pokeplan/ui"), atLeast = 80)
            .filterValues { lines -> lines.any { "ImageComposeScene(" in it } && lines.none { "= UiThread()" in it } }.keys
        assertEquals(emptySet(), missing, "add `@get:Rule val uiThread = UiThread()`: Compose's timer runs on that thread")
    }
}
