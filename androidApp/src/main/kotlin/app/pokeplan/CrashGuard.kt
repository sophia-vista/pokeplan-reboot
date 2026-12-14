package app.pokeplan

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.StrictMode
import app.pokeplan.app.CrashLedger
import app.pokeplan.app.CrashLog
import java.io.File

object CrashGuard {
    private const val PREFS = "crash_guard"
    private const val TIMES = "times"
    private const val LOG_FILE = "crash.log"

    fun install(app: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val now = System.currentTimeMillis()
                val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                prefs.edit().putString(TIMES, CrashLedger.encode(CrashLedger.record(CrashLedger.decode(prefs.getString(TIMES, null)), now))).commit()
                File(app.filesDir, LOG_FILE).writeText(CrashLog.format(now, BuildConfigVersion.name(app), thread.name, error))
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun safeMode(context: Context): Boolean =
        CrashLedger.inCrashLoop(CrashLedger.decode(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(TIMES, null)), System.currentTimeMillis())

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(TIMES).commit()
    }

    fun log(context: Context): String =
        runCatching { File(context.filesDir, LOG_FILE).takeIf { it.exists() }?.readText() }.getOrNull() ?: "No crash log was saved."

    fun copyLog(context: Context): Boolean = runCatching {
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("PokéLife crash log", log(context)))
    }.isSuccess
}

private object BuildConfigVersion {
    fun name(context: Context): String = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "unknown"
}

class PokeLifeApp : Application() {
    // Installed here, before the app's content providers start (they run before onCreate): a 0.376.0 report showed
    // crashes at update time in the background that left no crash log (12 December 2026).
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        CrashGuard.install(this)
    }

    override fun onCreate() {
        super.onCreate()
        app.pokeplan.diag.AndroidPerfRecorder.install(this)
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            // Catch a disk, SQLite or Keystore call that slips back onto the UI thread during development; a debug
            // violation is logged, never crashes the app.
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder().detectDiskReads().detectDiskWrites().detectCustomSlowCalls().penaltyLog().build(),
            )
        }
        // WorkManager's own database is opened by the first getInstance(); doing the two enqueues on every process start
        // (a widget or reminder wake included) is avoidable. The periodic work survives restarts, so once per install is enough.
        val workers = getSharedPreferences("workers", MODE_PRIVATE)
        if (!workers.getBoolean("scheduled", false)) {
            try {
                BackupWorker.schedule(this)
                BackupWorker.runSoon(this)
                OffPhone.schedule(this)
                workers.edit().putBoolean("scheduled", true).apply()
            } catch (e: Exception) {
                // WorkManager could not start: the daily job is tried again at the next start.
            }
        }
    }
}
