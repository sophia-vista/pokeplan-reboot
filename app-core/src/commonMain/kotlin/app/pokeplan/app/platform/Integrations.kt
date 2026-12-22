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

interface PhotoBatchChooser {
    fun choose(max: Int, done: (pngs: List<ByteArray>?, problem: String?) -> Unit)
}

interface AiKeyVault {
    fun enabled(): Boolean

    fun setEnabled(on: Boolean)

    fun hasKey(): Boolean

    fun saveKey(key: String): Boolean

    fun key(): String?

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
    val browsing: Boolean = false,
)

interface HuaweiReader {
    fun state(): HuaweiReaderState

    fun seen(): app.pokeplan.integrations.huawei.HuaweiSeen

    fun clear()

    fun walk(known: app.pokeplan.integrations.huawei.HuaweiWalk.Known, done: (String?) -> Unit, scan: app.pokeplan.integrations.huawei.HuaweiWalk.Scan = app.pokeplan.integrations.huawei.HuaweiWalk.Scan.NEW)

    fun startBrowsing(done: (String?) -> Unit) { done("Not available here") } // copy-ok: result

    fun finishBrowsing() {}

    fun turnOff()

    fun openScreenReadingSettings()

    fun openNotificationSettings()

    fun openAppInfo()
}
