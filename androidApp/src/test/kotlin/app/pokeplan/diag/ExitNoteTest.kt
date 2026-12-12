package app.pokeplan.diag

import kotlin.test.Test
import kotlin.test.assertEquals

class ExitNoteTest {
    @Test
    fun aCrashNoteKeepsOnlyTheExceptionClassNames() {
        val note = "java.lang.RuntimeException: Unable to start receiver app.pokeplan.widgets.Receiver: java.lang.IllegalStateException: a private note"
        assertEquals(listOf("java.lang.RuntimeException", "java.lang.IllegalStateException"), AndroidPerfRecorder.exceptionNames(note))
        assertEquals(emptyList(), AndroidPerfRecorder.exceptionNames(null))
        assertEquals(emptyList(), AndroidPerfRecorder.exceptionNames("crash"))
    }
}
