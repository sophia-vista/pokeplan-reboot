package app.pokeplan.capture

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import app.pokeplan.mint.CaptureChannel
import app.pokeplan.mint.CaptureSource

/**
 * Reads the alerts of the banks on MINT's list, and nothing else (MINT.md 10.4, INTEGRATIONS_AND_PRIVACY.md 7.3).
 *
 * The component is declared off and is enabled only while the player has bank notifications switched on, so while it is
 * off Android never binds this service. Android grants notification access to an app, not to one listener, and every
 * notification reaches it: each is dropped on its package name here, before any field is read, and only a package the player's accounts allow
 * ([MintCaptureScopeBox]) goes on to [AlertReader]. Nothing from another app is read, kept, counted or logged.
 *
 * Android can unbind a listener (a battery manager, an update, the process being killed) and a bank alert that arrives
 * meanwhile never reaches [onNotificationPosted]. So the service asks to be bound again when it is dropped, and when it
 * reconnects it reads the bank alerts still in the shade that are newer than the last one it saw.
 */
class MintNotificationService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        read(sbn ?: return)
    }

    override fun onListenerConnected() {
        // Catch up on bank alerts that arrived while the listener was unbound. Only the package is looked at to choose
        // them, and only those newer than the last one seen are read, so a skipped alert does not come back.
        val since = lastSeen(this)
        if (since == 0L) {
            // The first time: capture starts now, so alerts from before the player switched it on are not swept in.
            markSeen(this, System.currentTimeMillis())
            return
        }
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        active.filter { it.postTime > since }.sortedBy { it.postTime }.forEach { read(it) }
    }

    override fun onListenerDisconnected() {
        // Ask Android to bind again; it does so only while the player still has notification access switched on.
        runCatching { requestRebind(ComponentName(this, MintNotificationService::class.java)) }
    }

    private fun read(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        // The player's accounts decide which apps are read; any other package is dropped before a field is touched.
        val app = MintCaptureScopeBox.scope(this).appOf(pkg) ?: return
        val source = CaptureSource.ofName(app.source) ?: return
        val n = sbn.notification ?: return
        // A group summary only counts its children, which arrive on their own.
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = n.extras ?: return
        val title = field(extras, Notification.EXTRA_TITLE).ifBlank { field(extras, Notification.EXTRA_TITLE_BIG) }
        val text = bodyOf(extras)
        if (title.isBlank() && text.isBlank()) return
        markSeen(this, sbn.postTime)
        AlertReader.read(
            this, source, CaptureChannel.NOTIFICATION, title, text, sbn.postTime,
            appLabel = if (source == CaptureSource.APP) app.label else "", packageName = pkg,
        )
    }

    private companion object {
        private const val PREFS = "mint-capture-state"
        private const val LAST_SEEN = "last-seen"

        fun field(extras: Bundle, key: String): String = extras.getCharSequence(key)?.toString()?.trim().orEmpty()

        /**
         * The fullest text the bank put in: the collapsed line is often cut off with an ellipsis ("...cashback on..."),
         * while the expanded one and the inbox lines carry the whole alert.
         */
        fun bodyOf(extras: Bundle): String {
            val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.joinToString("\n") { it.toString().trim() }.orEmpty()
            return listOf(
                field(extras, Notification.EXTRA_TEXT),
                field(extras, Notification.EXTRA_BIG_TEXT),
                lines,
                field(extras, Notification.EXTRA_SUB_TEXT),
            ).maxByOrNull { it.length }.orEmpty()
        }

        /** The post time of the newest bank alert seen: a time only, never any of the alert. */
        fun lastSeen(context: Context): Long =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(LAST_SEEN, 0L)

        fun markSeen(context: Context, postTime: Long) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (postTime > prefs.getLong(LAST_SEEN, 0L)) prefs.edit().putLong(LAST_SEEN, postTime).apply()
        }
    }
}
