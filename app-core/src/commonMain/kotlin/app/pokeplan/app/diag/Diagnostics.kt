package app.pokeplan.app.diag

import kotlin.time.TimeSource

/**
 * Where the app reports how long things take (performance diagnostics, `ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md` "Performance diagnostics").
 * The platform installs a [recorder]; with none installed (tests, the web build) every call does nothing.
 * Only names and numbers go in: never a title, note, amount, health value or person.
 */
object Diagnostics {
    var recorder: PerfRecorder? = null

    /** The screen the player is looking at now; frame timings are filed under it. */
    fun screen(name: String) { recorder?.screen(name) }

    /** A one-off fact worth keeping in the report, such as "start" or "trim". */
    fun note(kind: String, name: String, value: Long = 0, detail: String = "") { recorder?.note(kind, name, value, detail) }

    /** Times [block] and files it under [name]; slow runs also get their own line in the report. */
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

/** What the platform provides; implementations must be safe to call from any thread. */
interface PerfRecorder {
    var enabled: Boolean
    fun screen(name: String)
    fun span(name: String, millis: Long)
    fun note(kind: String, name: String, value: Long, detail: String)
    /** The whole report as text for sharing. */
    fun report(): String
    /** A few plain lines for the Diagnostics screen. */
    fun summary(): List<String>
    fun clear()
}
