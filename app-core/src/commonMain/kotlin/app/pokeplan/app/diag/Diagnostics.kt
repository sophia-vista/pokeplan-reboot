package app.pokeplan.app.diag

import kotlin.time.TimeSource

object Diagnostics {
    var recorder: PerfRecorder? = null

    fun screen(name: String) { recorder?.screen(name) }

    fun note(kind: String, name: String, value: Long = 0, detail: String = "") { recorder?.note(kind, name, value, detail) }

    inline fun <T> span(name: String, block: () -> T): T {
        val r = recorder ?: return block()
        val start = TimeSource.Monotonic.markNow()
        try {
            return block()
        } finally {
            r.span(name, start.elapsedNow().inWholeMilliseconds)
        }
    }
}

interface PerfRecorder {
    var enabled: Boolean
    fun screen(name: String)
    fun span(name: String, millis: Long)
    fun note(kind: String, name: String, value: Long, detail: String)
    fun report(): String
    fun summary(): List<String>
    fun clear()
}
