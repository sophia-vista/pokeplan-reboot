package app.pokeplan.diag

import android.app.Activity
import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.Window
import app.pokeplan.CrashGuard
import app.pokeplan.app.diag.Diagnostics
import app.pokeplan.app.diag.PerfRecorder
import app.pokeplan.app.diag.PerfTally
import app.pokeplan.app.diag.PerfText
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Performance diagnostics for the phone: frame timings per screen, freezes of the main thread (with where it was stuck),
 * memory pressure, start-up time, timed work and why the previous run ended. It keeps a small report in memory, saves it so a
 * run that was killed can still be read at the next start, and hands it to Settings → Diagnostics to share.
 * It records numbers and code locations only, never text from the player's data.
 */
class AndroidPerfRecorder private constructor(private val app: Application) : PerfRecorder, Application.ActivityLifecycleCallbacks, ComponentCallbacks2 {
    private val lock = Any()
    private val tally = PerfTally()
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val dir = File(app.filesDir, "diagnostics")
    private val io = Executors.newSingleThreadExecutor { r -> Thread(r, "diag-io").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }
    private val thread = HandlerThread("diag-frames", Process.THREAD_PRIORITY_BACKGROUND).apply { start() }
    private val handler = Handler(thread.looper)
    @Volatile private var previous: String? = null
    private var started = 0
    private var firstFrameDone = false
    private var lastFlush = 0L
    private val watching = AtomicBoolean(false)
    private val listeners = HashMap<Window, Window.OnFrameMetricsAvailableListener>()

    @Volatile private var on = prefs.getBoolean(ENABLED, true)

    override var enabled: Boolean
        get() = on
        set(value) {
            on = value
            prefs.edit().putBoolean(ENABLED, value).apply()
            if (!value) { synchronized(lock) { tally.clear() }; io.execute { dir.listFiles()?.forEach { it.delete() } } }
        }

    private fun now() = System.currentTimeMillis()

    private fun init() {
        val current = File(dir, CURRENT)
        // All file work runs on the diag-io thread, in order, so the saved run is read before the first flush replaces it and the main thread never waits on the disk.
        io.execute {
            runCatching {
                dir.mkdirs()
                val saved = File(dir, CURRENT).takeIf { it.exists() }?.readText()
                val lastScreenRun = File(dir, LAST_SCREEN_RUN)
                // A widget or reminder can start the process without any screen; such a run must not push out the last run that drew frames.
                if (saved != null && " frames, avg " in saved) lastScreenRun.writeText(saved)
                previous = lastScreenRun.takeIf { it.exists() }?.readText()
            }
        }
        app.registerActivityLifecycleCallbacks(this)
        app.registerComponentCallbacks(this)
        if (enabled) {
            val sinceStart = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
            note("start", "process", sinceStart, "app object created ${sinceStart} ms after the process began")
        }
    }

    // --- PerfRecorder -----------------------------------------------------------------------------------------------

    override fun screen(name: String) { if (enabled) synchronized(lock) { tally.screen(name) } }

    override fun span(name: String, millis: Long) { if (enabled) { synchronized(lock) { tally.span(name, millis, now()) }; flushSoon() } }

    override fun note(kind: String, name: String, value: Long, detail: String) {
        if (!enabled) return
        synchronized(lock) { tally.note(now(), kind, name, value, detail) }
        if (kind == "stall" || kind == "trim" || kind == "start") flush()
    }

    override fun summary(): List<String> = synchronized(lock) { tally.summaryLines() }

    override fun clear() {
        synchronized(lock) { tally.clear() }
        previous = null
        io.execute { dir.listFiles()?.forEach { it.delete() } }
    }

    override fun report(): String {
        val body = synchronized(lock) { PerfText.body(tally) }
        return PerfText.report(header(), body, previous, crash())
    }

    private fun crash(): String? = CrashGuard.log(app).takeUnless { it.startsWith("No crash log") }

    // --- Saving ---------------------------------------------------------------------------------------------------

    private fun flushSoon() { if (SystemClock.elapsedRealtime() - lastFlush > FLUSH_EVERY_MILLIS) flush() }

    private fun flush() {
        lastFlush = SystemClock.elapsedRealtime()
        io.execute {
            runCatching {
                val body = synchronized(lock) { PerfText.body(tally) }
                val tmp = File(dir, "$CURRENT.tmp")
                tmp.writeText(body)
                tmp.renameTo(File(dir, CURRENT))
            }
        }
    }

    // --- Frames and the activity lifecycle -------------------------------------------------------------------------

    override fun onActivityStarted(activity: Activity) {
        if (!enabled) return
        started++
        val window = activity.window
        if (window != null && listeners[window] == null) {
            val l = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
                val total = metrics.getMetric(FrameMetrics.TOTAL_DURATION) / 1_000_000
                val first = metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L
                synchronized(lock) { tally.frame(total, now()) }
                if (first && !firstFrameDone) {
                    firstFrameDone = true
                    val sinceStart = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
                    note("start", "first-frame", sinceStart, "${activity.javaClass.simpleName}, first frame took $total ms")
                }
            }
            listeners[window] = l
            runCatching { window.addOnFrameMetricsAvailableListener(l, handler) }
        }
        if (started == 1) watch()
    }

    override fun onActivityStopped(activity: Activity) {
        listeners.remove(activity.window)?.let { runCatching { activity.window.removeOnFrameMetricsAvailableListener(it) } }
        started = (started - 1).coerceAtLeast(0)
        if (started == 0) { watching.set(false); memory("background"); flush() }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityResumed(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}

    // --- Main-thread freezes -------------------------------------------------------------------------------------

    /** While the app is on screen, a helper thread asks the main thread to answer every half second; a late answer is a freeze, and the stack taken while it waited says where. */
    private fun watch() {
        if (!watching.compareAndSet(false, true)) return
        val main = Handler(Looper.getMainLooper())
        val mainThread = Looper.getMainLooper().thread
        Thread({
            var ticks = 0
            while (watching.get()) {
                val answered = AtomicBoolean(false)
                val asked = SystemClock.uptimeMillis()
                main.post { answered.set(true) }
                try { Thread.sleep(PROBE_MILLIS) } catch (_: InterruptedException) { return@Thread }
                if (!answered.get()) {
                    // Blocked at least a probe long: sample where it is stuck now and until it answers; the report keeps the first sample and the last one inside the app.
                    val first = stack(mainThread)
                    var last = first
                    while (!answered.get() && watching.get() && SystemClock.uptimeMillis() - asked < GIVE_UP_MILLIS) {
                        try { Thread.sleep(150) } catch (_: InterruptedException) { return@Thread }
                        val now = stack(mainThread)
                        if (!answered.get() && now.contains("app.pokeplan")) last = now
                    }
                    val stuck = SystemClock.uptimeMillis() - asked
                    if (stuck >= PerfText.STALL_NOTE_MILLIS) note("stall", "main-thread", stuck, if (first == last) first else "first: $first || last: $last")
                }
                if (++ticks % MEMORY_EVERY_TICKS == 0) memory("sample")
            }
        }, "diag-watchdog").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }

    private fun stack(t: Thread): String = PerfText.frames(t.stackTrace.map { "${it.className}.${it.methodName}(${it.fileName}:${it.lineNumber})" })

    // --- Memory --------------------------------------------------------------------------------------------------

    private fun memory(why: String) {
        val rt = Runtime.getRuntime()
        val usedMb = (rt.totalMemory() - rt.freeMemory()) shr 20
        val maxMb = rt.maxMemory() shr 20
        note("memory", why, usedMb, "heap ${usedMb} of ${maxMb} MB, native ${android.os.Debug.getNativeHeapAllocatedSize() shr 20} MB")
    }

    override fun onTrimMemory(level: Int) { note("trim", "level", level.toLong(), trimName(level)); memory("trim") }
    override fun onLowMemory() { note("trim", "low-memory", 0, "the system reports low memory"); memory("low") }
    override fun onConfigurationChanged(newConfig: Configuration) {}

    private fun trimName(level: Int) = when {
        level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> "app is first to be killed"
        level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> "app is in the middle of the kill list"
        level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> "app went to the background and the system needs memory"
        level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> "screen hidden"
        level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> "running and the phone is critically low on memory"
        level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> "running and the phone is low on memory"
        else -> "running and memory is a little tight"
    }

    // --- The device -----------------------------------------------------------------------------------------------

    private fun header(): List<String> = buildList {
        val info = runCatching { app.packageManager.getPackageInfo(app.packageName, 0) }.getOrNull()
        add("app: ${info?.versionName ?: "unknown"} (${app.packageName})")
        add("phone: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.SUPPORTED_ABIS.firstOrNull() ?: "?"}")
        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        add("memory: ${mi.totalMem shr 20} MB total, ${mi.availMem shr 20} MB free now, app heap limit ${am.memoryClass} MB, low-ram phone ${am.isLowRamDevice}, system low-memory ${mi.lowMemory}")
        val pm = app.getSystemService(Context.POWER_SERVICE) as PowerManager
        add("power: battery saver ${pm.isPowerSaveMode}" + if (Build.VERSION.SDK_INT >= 29) ", heat level ${pm.currentThermalStatus} (0 none, 3 severe, 6 shutdown)" else "")
        val hz = runCatching { (app.getSystemService(Context.DISPLAY_SERVICE) as android.hardware.display.DisplayManager).getDisplay(0)?.refreshRate }.getOrNull()
        add("screen: ${app.resources.displayMetrics.widthPixels} x ${app.resources.displayMetrics.heightPixels} px, ${app.resources.displayMetrics.densityDpi} dpi" + (hz?.let { ", ${it.toInt()} Hz" } ?: ""))
        add("processors: ${Runtime.getRuntime().availableProcessors()}")
        add("uptime of this run: ${(SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()) / 1000} s")
        addAll(exits())
    }

    /** Why recent earlier runs of the app ended (Android 11 and newer): a freeze answered with "ANR", a kill for memory, a crash. */
    private fun exits(): List<String> {
        if (Build.VERSION.SDK_INT < 30) return emptyList()
        return runCatching {
            val am = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val list = am.getHistoricalProcessExitReasons(app.packageName, 0, 6)
            if (list.isEmpty()) listOf("earlier exits: none recorded") else listOf("earlier exits (newest first):") + list.map { e ->
                val why = when (e.reason) {
                    ApplicationExitInfo.REASON_ANR -> "ANR (app stopped answering)"
                    ApplicationExitInfo.REASON_CRASH -> "crash"
                    ApplicationExitInfo.REASON_CRASH_NATIVE -> "native crash"
                    ApplicationExitInfo.REASON_LOW_MEMORY -> "killed for memory"
                    ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "killed for using too many resources"
                    ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "failed to start"
                    ApplicationExitInfo.REASON_USER_REQUESTED -> "closed by you"
                    ApplicationExitInfo.REASON_USER_STOPPED -> "force-stopped"
                    ApplicationExitInfo.REASON_SIGNALED -> "killed by a signal"
                    ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "a dependency died"
                    ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "permission changed"
                    ApplicationExitInfo.REASON_EXIT_SELF -> "exited on its own"
                    ApplicationExitInfo.REASON_OTHER -> "other"
                    14 -> "frozen by the system (cached app freezer)"
                    15 -> "package state changed"
                    16 -> "app was updated"
                    else -> "reason ${e.reason}"
                }
                // The system's own note is kept for a freeze, where it names the cause of the wait (no player text is in it). For a
                // crash only the exception class names in it are kept, never its message (a 0.376.0 report had crashes and no log).
                val note = when (e.reason) {
                    ApplicationExitInfo.REASON_ANR -> e.description?.let { " | " + PerfText.clean(it, 160) }.orEmpty()
                    ApplicationExitInfo.REASON_CRASH, ApplicationExitInfo.REASON_CRASH_NATIVE, ApplicationExitInfo.REASON_INITIALIZATION_FAILURE ->
                        exceptionNames(e.description).takeIf { it.isNotEmpty() }?.let { " | " + it.joinToString(" < ") }.orEmpty()
                    else -> ""
                }
                "  ${PerfText.time(e.timestamp)} $why, resident ${e.rss / 1024} MB, was ${if (e.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND) "on screen" else "in the background"}$note"
            }
        }.getOrElse { listOf("earlier exits: not available") }
    }

    companion object {
        private val EXCEPTION_NAME = Regex("""\b(?:[a-z][a-z0-9_]*\.)+[A-Z][A-Za-z0-9_$]*(?:Exception|Error)\b""")

        /** The exception class names in a system note, at most three, and nothing else from it. */
        internal fun exceptionNames(description: String?): List<String> =
            description?.let { EXCEPTION_NAME.findAll(it).map { m -> m.value }.distinct().take(3).toList() }.orEmpty()

        private const val PREFS = "diagnostics"
        private const val ENABLED = "enabled"
        private const val CURRENT = "this-run.txt"
        private const val LAST_SCREEN_RUN = "last-screen-run.txt"
        private const val FLUSH_EVERY_MILLIS = 10_000L
        private const val PROBE_MILLIS = 500L
        private const val GIVE_UP_MILLIS = 8_000L
        private const val MEMORY_EVERY_TICKS = 120

        fun install(app: Application) {
            val r = AndroidPerfRecorder(app)
            r.init()
            Diagnostics.recorder = r
        }
    }
}
