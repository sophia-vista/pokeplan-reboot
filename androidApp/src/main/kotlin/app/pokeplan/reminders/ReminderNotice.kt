package app.pokeplan.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.pokeplan.MainActivity
import app.pokeplan.app.reminders.ReminderActions
import app.pokeplan.app.reminders.ReminderRequest
import app.pokeplan.ui.Place

internal class ReminderNotice(
    val id: Int,
    val place: Place,
    val icon: String,
    val title: String,
    val request: ReminderRequest,
    val actions: List<String>,
    val text: String? = null,
    val publicTitle: String? = null,
    val private: Boolean = publicTitle != null,
    val category: String = Notification.CATEGORY_REMINDER,
)

internal fun postReminder(context: Context, channel: NotificationChannel, notice: ReminderNotice) {
    val manager = context.getSystemService(NotificationManager::class.java) ?: return
    manager.createNotificationChannel(channel)
    val open = PendingIntent.getActivity(
        context, notice.id, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_TAB, notice.place.name),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val icon = notificationIcon(context, notice.icon)
    val builder = Notification.Builder(context, channel.id)
        .setSmallIcon(icon)
        .setContentTitle(notice.title)
        .setCategory(notice.category)
        .setContentIntent(open)
        .setAutoCancel(true)
    notice.text?.let { builder.setContentText(it) }
    if (notice.private) builder.setVisibility(Notification.VISIBILITY_PRIVATE)
    notice.publicTitle?.let { builder.setPublicVersion(Notification.Builder(context, channel.id).setSmallIcon(icon).setContentTitle(it).build()) }
    notice.actions.forEach { key -> builder.addAction(Notification.Action.Builder(null, label(key), SharedReminders.actionIntent(context, notice.request, key)).build()) }
    notifySafely(context, notice.id, builder.build())
}

private fun label(key: String): String = when (key) {
    ReminderActions.DONE -> "Done"
    ReminderActions.SNOOZE_10 -> "10 min"
    ReminderActions.SNOOZE_30 -> "In 30 min"
    ReminderActions.SNOOZE_60 -> "1 hour"
    ReminderActions.TOMORROW -> "Tomorrow"
    else -> error(key)
}

internal fun privateChannel(id: String, name: String) =
    NotificationChannel(id, name, NotificationManager.IMPORTANCE_LOW).apply { lockscreenVisibility = Notification.VISIBILITY_PRIVATE }
