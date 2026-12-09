package app.pokeplan.app

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CrashLogFramesTest {
    @Test
    fun theLogKeepsTheAppsOwnFramesEvenWhenTheTopIsAllLibrary() {
        val error = Throwable()
        error.stackTrace = ((1..60).map { StackTraceElement("kotlinx.serialization.W$it", "write", "W.kt", it) } +
            StackTraceElement("app.pokeplan.data.LinkTables", "read", "LinkTables.kt", 40)).toTypedArray()
        val text = CrashLog.format(1_000_000L, "0.366.0", "main", error)
        assertTrue("LinkTables.read" in text, "the caller in the app is kept")
        assertTrue("W1.write" in text, "the top frames are kept")
        assertFalse("W30.write" in text, "the library frames between are not")
    }
}
