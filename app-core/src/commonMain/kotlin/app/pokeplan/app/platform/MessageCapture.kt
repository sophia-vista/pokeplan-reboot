package app.pokeplan.app.platform

import app.pokeplan.mint.CaptureCandidate
import app.pokeplan.mint.CaptureScope

/**
 * What the phone can do for MINT's capture of bank alerts (MINT.md 10.4, INTEGRATIONS_AND_PRIVACY.md 7.3). Null where
 * there is nothing to read (desktop and web): the settings box then draws nothing, and no alert is ever taken.
 */
interface MessageCapture {
    /** Whether Android has given this app the notification access it needs. */
    fun notificationsGranted(): Boolean

    /** Opens Android's own notification-access page, where the player grants or revokes it. */
    fun openNotificationSettings()

    /** Whether the player has allowed reading text messages. */
    fun messagesGranted(): Boolean

    /** Asks for the text-message permission and reports whether it was granted. */
    fun requestMessages(done: (Boolean) -> Unit)

    /** Whether Android lets PokéLife post the "a transaction is waiting" notification. */
    fun alertNotificationsAllowed(): Boolean

    /** Asks for the notification permission and reports whether it was granted. */
    fun requestAlertNotifications(done: (Boolean) -> Unit)

    /**
     * Switches the Android parts that read alerts on or off. Off means they are disabled components: Android never
     * binds the listener and never wakes the receiver, so nothing is read at all.
     */
    fun watch(notifications: Boolean, messages: Boolean, scope: CaptureScope)

    /** Takes every proposal waiting on the phone, oldest first, and clears them from it; the file work is off-thread. */
    suspend fun take(): List<CaptureCandidate>

    /** Puts proposals no account claimed yet back, so they wait for the player to pick one even if MINT is closed. */
    suspend fun keep(found: List<CaptureCandidate>)

    /** Throws away every waiting proposal. */
    suspend fun erase()
}
