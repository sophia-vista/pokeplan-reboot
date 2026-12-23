package app.pokeplan.app.platform

import app.pokeplan.mint.CaptureCandidate
import app.pokeplan.mint.CaptureScope

interface MessageCapture {
    fun notificationsGranted(): Boolean

    fun openNotificationSettings()

    fun messagesGranted(): Boolean

    fun requestMessages(done: (Boolean) -> Unit)

    fun alertNotificationsAllowed(): Boolean

    fun requestAlertNotifications(done: (Boolean) -> Unit)

    fun watch(notifications: Boolean, messages: Boolean, scope: CaptureScope)

    suspend fun take(): List<CaptureCandidate>

    suspend fun keep(found: List<CaptureCandidate>)

    suspend fun erase()
}
