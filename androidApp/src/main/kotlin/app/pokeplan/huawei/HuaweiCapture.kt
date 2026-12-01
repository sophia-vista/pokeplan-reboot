package app.pokeplan.huawei

import app.pokeplan.integrations.huawei.HuaweiProbe
import app.pokeplan.integrations.huawei.HuaweiSeen
import app.pokeplan.integrations.huawei.HuaweiVisit
import app.pokeplan.integrations.huawei.NotificationCapture
import app.pokeplan.integrations.huawei.ScreenCapture
internal object HuaweiCapture {
    private val probe = HuaweiProbe()

    @Volatile var screen: HuaweiScreenService? = null

    fun seen(): HuaweiSeen = synchronized(probe) { probe.seen }
    fun addScreen(c: ScreenCapture): Boolean = synchronized(probe) { probe.addScreen(c) }
    fun addNotification(n: NotificationCapture) = synchronized(probe) { probe.addNotification(n) }
    fun addVisit(v: HuaweiVisit) = synchronized(probe) { probe.addVisit(v) }
    fun log(line: String) = synchronized(probe) { probe.addLog(line) }
    fun clear() = synchronized(probe) { probe.clear() }

    /** How many pages are kept: more while the player browses Huawei Health themselves (a scrolled All data list is many pages), the usual number otherwise. */
    fun keepPages(n: Int) = synchronized(probe) { probe.maxScreens = n }
}
