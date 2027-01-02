package app.pokeplan.capture

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import app.pokeplan.mint.CaptureChannel
import app.pokeplan.mint.CaptureSource

class MintNotificationService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn != null) AlertReader.submit { read(sbn) }
    }

    override fun onListenerConnected() = AlertReader.submit {
        val since = lastSeen(this)
        if (since == 0L) {
            markSeen(this, System.currentTimeMillis())
            return@submit
        }
        val active = runCatching { activeNotifications }.getOrNull() ?: return@submit
        active.filter { it.postTime > since }.sortedBy { it.postTime }.forEach { read(it) }
    }

    override fun onListenerDisconnected() {
        runCatching { requestRebind(ComponentName(this, MintNotificationService::class.java)) }
    }

    private fun read(sbn: StatusBarNotification) {
        val pkg = sbn.packageName ?: return
        val app = MintCaptureScopeBox.scope(this).appOf(pkg) ?: return
        val source = CaptureSource.ofName(app.source) ?: return
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = n.extras ?: return
        val title = field(extras, Notification.EXTRA_TITLE).ifBlank { field(extras, Notification.EXTRA_TITLE_BIG) }
        val text = bodyOf(extras)
        if (title.isBlank() && text.isBlank()) return
        markSeen(this, sbn.postTime)
        AlertReader.readNow(
            applicationContext, source, CaptureChannel.NOTIFICATION, title, text, sbn.postTime,
            appLabel = if (source == CaptureSource.APP) app.label else "", packageName = pkg,
        )
    }

    private companion object {
        private const val PREFS = "mint-capture-state"
        private const val LAST_SEEN = "last-seen"

        fun field(extras: Bundle, key: String): String = extras.getCharSequence(key)?.toString()?.trim().orEmpty()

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

        fun lastSeen(context: Context): Long =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(LAST_SEEN, 0L)

        fun markSeen(context: Context, postTime: Long) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (postTime > prefs.getLong(LAST_SEEN, 0L)) prefs.edit().putLong(LAST_SEEN, postTime).apply()
        }
    }
}
