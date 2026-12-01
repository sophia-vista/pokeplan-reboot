package app.pokeplan.huawei

import app.pokeplan.app.platform.HuaweiReader
import app.pokeplan.app.platform.HuaweiReaderState
import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.core.app.NotificationManagerCompat
import app.pokeplan.integrations.huawei.HuaweiHealth
import app.pokeplan.integrations.huawei.HuaweiSeen

class AndroidHuaweiReader(private val activity: ComponentActivity) : HuaweiReader {
    override fun state() = HuaweiReaderState(
        installed = activity.packageManager.getLaunchIntentForPackage(HuaweiHealth.PACKAGE) != null,
        screenReading = HuaweiCapture.screen != null,
        notificationReading = activity.packageName in NotificationManagerCompat.getEnabledListenerPackages(activity),
        walking = HuaweiCapture.screen?.walking == true,
        browsing = HuaweiCapture.screen?.browsing == true,
        canSwitchItself = canSwitch(),
    )

    private fun canSwitch() = activity.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    private fun switchOn(): Boolean = runCatching {
        val me = ComponentName(activity, HuaweiScreenService::class.java).flattenToString()
        val cr = activity.contentResolver
        val enabled = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        if (enabled.split(':').none { it.equals(me, ignoreCase = true) }) {
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, if (enabled.isBlank()) me else "$enabled:$me")
        }
        Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
        true
    }.getOrDefault(false)

    override fun turnOff() { HuaweiCapture.screen?.turnOff() }

    override fun seen(): HuaweiSeen = HuaweiCapture.seen()

    override fun clear() = HuaweiCapture.clear()

    override fun walk(known: app.pokeplan.integrations.huawei.HuaweiWalk.Known, done: (String?) -> Unit, scan: app.pokeplan.integrations.huawei.HuaweiWalk.Scan) =
        withService(done) { it.walk(known, done, scan) }

    override fun startBrowsing(done: (String?) -> Unit) = withService(done) { it.startBrowsing(done) }

    override fun finishBrowsing() { HuaweiCapture.screen?.finishBrowsing() }

    /** Runs [use] with the screen service, switching it on first when this app may; the service is bound a moment after the setting changes, so wait for it (up to about 3 seconds). */
    private fun withService(done: (String?) -> Unit, use: (HuaweiScreenService) -> Unit) {
        HuaweiCapture.screen?.let { return use(it) }
        if (!canSwitch() || !switchOn()) return done("Turn on screen reading first") // copy-ok: result
        val main = Handler(Looper.getMainLooper())
        var tries = 0
        fun waitForIt() {
            val screen = HuaweiCapture.screen
            when {
                screen != null -> use(screen)
                ++tries > 30 -> done("Screen reading did not start") // copy-ok: result
                else -> main.postDelayed(::waitForIt, 100)
            }
        }
        waitForIt()
    }

    override fun openScreenReadingSettings() { open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }

    override fun openNotificationSettings() { open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }

    fun sync() { HuaweiComponents.rebind(activity) }

    override fun openAppInfo() = open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${activity.packageName}")))

    private fun open(intent: Intent) { runCatching { activity.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
}
