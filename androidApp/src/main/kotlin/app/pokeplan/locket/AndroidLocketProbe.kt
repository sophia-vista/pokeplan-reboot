package app.pokeplan.locket

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import app.pokeplan.app.platform.LocketProbe
import app.pokeplan.app.platform.LocketReading
import app.pokeplan.app.platform.LocketRun
import app.pokeplan.app.platform.LocketState

/**
 * The Locket Photo Dater's phone side (GEAR 5.23, stage 1). It finds the Locket app by its name, opens it, and after a pause asks [LocketService]
 * to read whichever Locket screen is showing. It switches the service on by itself only where this app already holds the secure-settings
 * permission (as Heal's Huawei reader does); otherwise it opens Accessibility settings.
 */
class AndroidLocketProbe(private val activity: ComponentActivity) : LocketProbe {
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var deadline = 0L
    private var found: Pair<String, String>? = null
    private var looked = false
    private var accessWaiting: ((Boolean) -> Unit)? = null
    private val accessLauncher = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> accessWaiting?.invoke(ok); accessWaiting = null }
    private val photoPermission get() = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE

    /** The installed app called Locket: its name and package. Looked up once per run of the app. */
    private fun locket(): Pair<String, String>? {
        if (looked) return found
        looked = true
        val pm = activity.packageManager
        val hit = runCatching {
            pm.getInstalledApplications(0)
                .filter { it.packageName != activity.packageName && pm.getLaunchIntentForPackage(it.packageName) != null }
                .map { pm.getApplicationLabel(it).toString() to it.packageName }
                .filter { it.first.contains("locket", ignoreCase = true) }
                .minByOrNull { if (it.first.equals("Locket", ignoreCase = true) || it.first.startsWith("Locket", ignoreCase = true)) 0 else 1 }
        }.getOrNull()
        found = hit
        return hit
    }

    override fun state(): LocketState {
        val left = ((deadline - System.currentTimeMillis() + 999) / 1000).toInt().coerceAtLeast(0)
        val app = locket()
        return LocketState(app?.first, app?.second, LocketLink.service != null, canSwitch(), left)
    }

    private fun canSwitch() = activity.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    override fun turnOn(done: (String?) -> Unit) {
        if (LocketLink.service != null) return done(null)
        if (!canSwitch() || !switchOn()) return done("Turn on \"PokéLife: Locket photo dates\" in the phone's Accessibility settings.")
        var tries = 0
        fun waitForIt() {
            when {
                LocketLink.service != null -> done(null)
                ++tries > 30 -> done("Screen reading did not start.")
                else -> main.postDelayed(::waitForIt, 100)
            }
        }
        waitForIt()
    }

    private fun switchOn(): Boolean = runCatching {
        val me = ComponentName(activity, LocketService::class.java).flattenToString()
        val cr = activity.contentResolver
        val enabled = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        if (enabled.split(':').none { it.equals(me, ignoreCase = true) }) {
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, if (enabled.isBlank()) me else "$enabled:$me")
        }
        Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
        true
    }.getOrDefault(false)

    override fun turnOff() { LocketLink.service?.turnOff() }

    override fun openScreenReadingSettings() {
        runCatching { activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    override fun read(afterSeconds: Int, done: (String?) -> Unit) {
        val service = LocketLink.service ?: return done("Turn on screen reading first.")
        val app = locket() ?: return done("The Locket app was not found on this phone.")
        if (deadline > System.currentTimeMillis()) return done("A reading is already waiting.")
        val launch = activity.packageManager.getLaunchIntentForPackage(app.second) ?: return done("Locket cannot be opened.")
        runCatching { activity.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { return done("Locket cannot be opened.") }
        deadline = System.currentTimeMillis() + afterSeconds * 1000L
        main.postDelayed({
            deadline = 0L
            val reading = runCatching { service.read(app.second) }.getOrNull()
            done(if (reading == null) "Locket was not on screen after $afterSeconds seconds, so nothing was read." else null)
        }, afterSeconds * 1000L)
    }

    override fun photoAccess(): Boolean = activity.checkSelfPermission(photoPermission) == PackageManager.PERMISSION_GRANTED

    override fun askPhotoAccess(done: (Boolean) -> Unit) {
        if (photoAccess()) return done(true)
        accessWaiting = done
        runCatching { accessLauncher.launch(photoPermission) }.onFailure { accessWaiting = null; done(false) }
    }

    override fun start(limit: Int, swipeRight: Boolean, done: (String?) -> Unit) {
        val service = LocketLink.service ?: return done("Turn on screen reading first.")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return done("Saving needs Android 10 or newer.")
        if (!photoAccess()) return done("Allow photo access first.")
        val app = locket() ?: return done("The Locket app was not found on this phone.")
        if (run().running) return done("A run is already going.")
        val launch = activity.packageManager.getLaunchIntentForPackage(app.second) ?: return done("Locket cannot be opened.")
        runCatching { activity.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { return done("Locket cannot be opened.") }
        service.runner.start(app.second, limit, swipeRight)
        done(null)
    }

    override fun stop() { LocketLink.service?.runner?.stop() }

    override fun redate() { LocketLink.service?.runner?.redate() }

    override fun report() { LocketLink.service?.runner?.report() }

    override fun run(): LocketRun = LocketLink.service?.runner?.state ?: LocketRun(false, 0, 0, "", "")

    override fun readings(): List<LocketReading> = LocketLink.readings()

    override fun clear() = LocketLink.clear()
}
