package app.pokeplan.app.diag

/** Turns what the recorder holds into the shareable report. Every string passes through [clean], so no stray text can ride along. */
object PerfText {
    const val STALL_NOTE_MILLIS = 700L

    /** One line, no tabs, at most [max] characters. */
    fun clean(text: String, max: Int): String = text.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ').trim().take(max)

    /**
     * Keeps only code locations (`app.pokeplan.Foo.bar(Foo.kt:12)`), never a message: the top few frames (where it is stuck) and then the app's own
     * frames (who asked), because the frames between are mostly framework and fill the line before the useful part (the first report was cut off that way).
     */
    fun frames(stack: List<String>, top: Int = 3, appLimit: Int = 12): String {
        val all = stack.map { it.trim() }.filter { it.isNotEmpty() }
        val mine = all.drop(top).filter { it.startsWith("app.pokeplan") }.take(appLimit)
        return (all.take(top) + mine).joinToString(" < ") { clean(it, 110) }
    }

    fun time(millis: Long): String {
        val total = millis / 1000
        val s = ((total % 60) + 60) % 60
        val m = ((total / 60) % 60 + 60) % 60
        val h = ((total / 3600) % 24 + 24) % 24
        fun two(n: Long) = n.toString().padStart(2, '0')
        return "${two(h)}:${two(m)}:${two(s)}Z"
    }

    fun body(tally: PerfTally): String = buildString {
        appendLine("## Frames by screen (a frame over 16 ms missed 60 Hz; over 700 ms is frozen)")
        val frames = tally.frameStats.sortedByDescending { it.frames }
        if (frames.isEmpty()) appendLine("none") else frames.forEach {
            appendLine("${it.screen}: ${it.frames} frames, avg ${it.averageMillis} ms, >16 ${it.over16}, >32 ${it.over32}, >100 ${it.over100}, frozen ${it.frozen}, worst ${it.worstMillis} ms, ${it.jankPercent}% slow")
        }
        appendLine()
        appendLine("## Timed work (ms): count, median, 95th percentile, worst")
        val spans = tally.spanSummary()
        if (spans.isEmpty()) appendLine("none") else spans.forEach { appendLine("${it.name}: n=${it.count}, p50 ${it.p50}, p95 ${it.p95}, max ${it.max}") }
        appendLine()
        appendLine("## Events (newest last)")
        val events = tally.recent
        if (events.isEmpty()) appendLine("none") else events.forEach {
            appendLine("${time(it.timeMillis)} ${it.kind} ${it.name} ${it.value}${if (it.detail.isEmpty()) "" else " | ${it.detail}"}")
        }
    }

    fun report(header: List<String>, current: String, previous: String?, crash: String?): String = buildString {
        appendLine("# PokéLife diagnostics")
        appendLine("Numbers and code locations only: no names, notes, health, money or people.")
        appendLine()
        appendLine("## Device and app")
        header.forEach { appendLine(it) }
        appendLine()
        append(current)
        if (!previous.isNullOrBlank()) { appendLine(); appendLine("# PREVIOUS RUN (the one before this start)"); append(previous) }
        if (!crash.isNullOrBlank()) { appendLine(); appendLine("# LAST CRASH"); appendLine(crash) }
    }
}
