package app.pokeplan.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class UiThreadTest {
    @Test
    fun everyTestThatDrawsAPageRunsOnTheUiThread() {
        val missing = SourceScan.kotlinUnder(File("src/jvmTest/kotlin/app/pokeplan/ui"), atLeast = 80)
            .filterValues { lines -> lines.any { "@Test" in it } && lines.any { "ImageComposeScene(" in it } && lines.none { "= UiThread()" in it } }.keys
        assertEquals(emptySet(), missing, "add `@get:Rule val uiThread = UiThread()`: Compose's timer runs on that thread")
    }
}
