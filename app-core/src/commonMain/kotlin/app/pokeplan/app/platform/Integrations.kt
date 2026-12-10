package app.pokeplan.app.platform

import app.pokeplan.integrations.ProviderAvailability
import app.pokeplan.heal.HealthKind
import app.pokeplan.heal.ProviderRead

interface HealthSource {
    fun availability(): ProviderAvailability

    fun granted(done: (Set<HealthKind>) -> Unit)

    fun request(kinds: Set<HealthKind>, done: (Set<HealthKind>) -> Unit)

    fun read(kinds: Set<HealthKind>, days: Int, done: (ProviderRead?, String?) -> Unit)

    fun revoke(done: (Boolean) -> Unit)

    fun openSettings()
}

interface TextFileChooser {
    fun choose(done: (name: String?, text: String?, problem: String?) -> Unit)
}

interface ImageChooser {
    fun choose(done: (png: ByteArray?, problem: String?) -> Unit)
}

/** Chooses several pictures in one go: the system gallery picker or the system file picker, up to [max]. */
interface PhotoBatchChooser {
    fun choose(max: Int, done: (pngs: List<ByteArray>?, problem: String?) -> Unit)
}

/**
 * The switch and the API key of Mint's opt-in AI screenshot reader (REP-137). Deliberately outside the Mint data: the key
 * is sealed on the phone (Android Keystore), is never in a backup, a record or a log, and leaves the phone only as the
 * request header to the provider the player chose. [enabled] is off until the player turns it on.
 */
interface AiKeyVault {
    fun enabled(): Boolean

    fun setEnabled(on: Boolean)

    fun hasKey(): Boolean

    /** Seals [key]; false when the phone's key store refused it. */
    fun saveKey(key: String): Boolean

    /** The key for one request, or null when none is saved. Never log it. */
    fun key(): String?

    /** Removes the key and switches the reader off. */
    fun forget()
}

interface ImageViewer {
    fun bright(on: Boolean)

    fun share(png: ByteArray, name: String): String
}

data class InstalledApp(val label: String, val packageName: String)

interface AppLauncher {
    fun installed(): List<InstalledApp>

    fun label(packageName: String): String?

    fun open(packageName: String): Boolean
}

data class HuaweiReaderState(
    val installed: Boolean,
    val screenReading: Boolean,
    val notificationReading: Boolean,
    val walking: Boolean,
    val canSwitchItself: Boolean = false,
    /** The player is browsing Huawei Health themselves and the reader is only capturing (HuaweiReader.startBrowsing). */
    val browsing: Boolean = false,
)

interface HuaweiReader {
    fun state(): HuaweiReaderState

    fun seen(): app.pokeplan.integrations.huawei.HuaweiSeen

    fun clear()

    /**
     * Opens Huawei Health, walks it (INTEGRATIONS_AND_PRIVACY.md 5.2.2, rule 3) and comes back; screen reading is turned on first when [HuaweiReaderState.canSwitchItself]
     * and is off again afterwards. [known] is what HEAL already holds; a [HuaweiWalk.Scan.NEW] read skips what has nothing new, while a [HuaweiWalk.Scan.ALL] read
     * opens every page and its All data again. [done] gets null, or what stopped it in words, on the main thread.
     */
    fun walk(known: app.pokeplan.integrations.huawei.HuaweiWalk.Known, done: (String?) -> Unit, scan: app.pokeplan.integrations.huawei.HuaweiWalk.Scan = app.pokeplan.integrations.huawei.HuaweiWalk.Scan.NEW)

    /**
     * Browse yourself (owner, 1 December 2026): opens Huawei Health and then only captures every page the player opens, scrolled or not, until [finishBrowsing]; it never
     * taps, scrolls or goes Back. [done] gets null once browsing began, or what stopped it. Off by itself after 20 minutes.
     */
    fun startBrowsing(done: (String?) -> Unit) { done("Not available here") } // copy-ok: result

    /** Ends browsing: captures the page in front, turns screen reading off and brings the app back. */
    fun finishBrowsing() {}

    fun turnOff()

    fun openScreenReadingSettings()

    fun openNotificationSettings()

    fun openAppInfo()
}
