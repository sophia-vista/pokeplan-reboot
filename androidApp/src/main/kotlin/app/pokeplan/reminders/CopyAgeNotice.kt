package app.pokeplan.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.pokeplan.MainActivity
import app.pokeplan.ui.OPEN_BACKUPS
import app.pokeplan.ui.Place

internal object CopyAgeNotice {
    const val ID = 7_432

    fun show(context: Context, days: Int): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)?.takeIf { it.areNotificationsEnabled() } ?: return false
        manager.createNotificationChannel(NotificationChannel(Channels.BACKUP_AGE, "Old backups", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(
            context, ID, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_TAB, Place.ME.name).putExtra(MainActivity.EXTRA_PANEL_TARGET, OPEN_BACKUPS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        notifySafely(
            context, ID,
            Notification.Builder(context, Channels.BACKUP_AGE).setSmallIcon(notificationIcon(context, "poke-ball"))
                .setContentTitle("Your copy off this phone is $days days old").setContentText("Tap to make a new one.")
                .setCategory(Notification.CATEGORY_REMINDER).setContentIntent(open).setAutoCancel(true).build(),
        )
        return true
    }

    fun clear(context: Context) { context.getSystemService(NotificationManager::class.java)?.cancel(ID) }
}
