package app.pokeplan.app.diag

/** One line of the report: when, what kind, which name, how much, and a short detail with no personal text. */
data class PerfEvent(val timeMillis: Long, val kind: String, val name: String, val value: Long, val detail: String)

/** Frame timings for one screen, in buckets so the report stays small however long the app has run. */
class ScreenFrames(val screen: String) {
    var frames = 0L; private set
    var over16 = 0L; private set
    var over32 = 0L; private set
    var over100 = 0L; private set
    var frozen = 0L; private set
    var worstMillis = 0L; private set
    private var totalMillis = 0L

    fun add(millis: Long) {
        frames++
        totalMillis += millis
        if (millis > 16) over16++
        if (millis > 32) over32++
        if (millis > 100) over100++
        if (millis > FROZEN_MILLIS) frozen++
        if (millis > worstMillis) worstMillis = millis
    }

    val averageMillis: Long get() = if (frames == 0L) 0 else totalMillis / frames
    /** Percent of frames that missed a 60 Hz deadline. */
    val jankPercent: Int get() = if (frames == 0L) 0 else (over16 * 100 / frames).toInt()

    companion object { const val FROZEN_MILLIS = 700L }
}

/** Not thread safe: the platform recorder wraps it in a lock. */
class PerfTally(private val maxEvents: Int = 300, private val spanSamples: Int = 120, private val slowSpanMillis: Long = 100) {
    private val events = ArrayDeque<PerfEvent>()
    private val screens = LinkedHashMap<String, ScreenFrames>()
    private val spans = LinkedHashMap<String, ArrayDeque<Long>>()
    private val spanCounts = HashMap<String, Long>()
    private val spanWorst = HashMap<String, Long>()
    var currentScreen = "start"; private set

    fun screen(name: String) { currentScreen = PerfText.clean(name, 40) }

    fun frame(millis: Long, nowMillis: Long) {
        screens.getOrPut(currentScreen) { ScreenFrames(currentScreen) }.add(millis)
        if (millis > 100) note(nowMillis, "slow-frame", currentScreen, millis, "")
    }

    fun span(name: String, millis: Long, nowMillis: Long) {
        val key = PerfText.clean(name, 60)
        val samples = spans.getOrPut(key) { ArrayDeque() }
        samples.addLast(millis)
        while (samples.size > spanSamples) samples.removeFirst()
        spanCounts[key] = (spanCounts[key] ?: 0) + 1
        if (millis > (spanWorst[key] ?: -1)) spanWorst[key] = millis
        if (millis >= slowSpanMillis) note(nowMillis, "slow", key, millis, currentScreen)
    }

    fun note(nowMillis: Long, kind: String, name: String, value: Long, detail: String) {
        events.addLast(PerfEvent(nowMillis, PerfText.clean(kind, 20), PerfText.clean(name, 60), value, PerfText.clean(detail, 1_000)))
        while (events.size > maxEvents) events.removeFirst()
    }

    fun clear() { events.clear(); screens.clear(); spans.clear(); spanCounts.clear(); spanWorst.clear() }

    val frameStats: List<ScreenFrames> get() = screens.values.toList()
    val recent: List<PerfEvent> get() = events.toList()

    fun spanSummary(): List<SpanSummary> = spans.map { (name, samples) ->
        val sorted = samples.sorted()
        SpanSummary(name, spanCounts[name] ?: 0, percentile(sorted, 50), percentile(sorted, 95), spanWorst[name] ?: 0)
    }.sortedByDescending { it.p95 }

    /** A few plain lines for the Diagnostics screen. */
    fun summaryLines(): List<String> {
        val all = screens.values
        val frames = all.sumOf { it.frames }
        if (frames == 0L && events.isEmpty()) return listOf("Nothing recorded yet. Use the app for a while, then come back.")
        val janky = all.sumOf { it.over16 }
        val worst = all.maxOfOrNull { it.worstMillis } ?: 0
        val stalls = events.count { it.kind == "stall" }
        return buildList {
            add("$frames frames drawn, ${if (frames == 0L) 0 else janky * 100 / frames}% slower than 16 ms, worst $worst ms")
            add("$stalls freezes of the screen noted (over ${PerfText.STALL_NOTE_MILLIS} ms)")
            all.filter { it.frames >= 30 }.sortedByDescending { it.jankPercent }.firstOrNull()?.let { add("Slowest screen: ${it.screen} (${it.jankPercent}% slow)") }
        }
    }

    private fun percentile(sorted: List<Long>, p: Int): Long = if (sorted.isEmpty()) 0 else sorted[((sorted.size - 1) * p / 100)]
}

data class SpanSummary(val name: String, val count: Long, val p50: Long, val p95: Long, val max: Long)
