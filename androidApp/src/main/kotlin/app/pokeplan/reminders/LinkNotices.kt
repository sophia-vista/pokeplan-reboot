package app.pokeplan.reminders

import android.content.Context
import app.pokeplan.app.link.LinkReminderKind
import app.pokeplan.app.link.LinkReminders
import app.pokeplan.app.reminders.ReminderActions
import app.pokeplan.app.reminders.ReminderRequest
import app.pokeplan.ui.Place

object LinkNotices {
    fun notificationId(ref: String, kind: String) = ("link-$kind" to ref).hashCode()

    fun show(context: Context, request: ReminderRequest, title: String) {
        val kind = LinkReminderKind.of(request.kind) ?: return
        val done = listOf(ReminderActions.DONE).filter { kind == LinkReminderKind.FOLLOW_UP }
        postReminder(
            context, privateChannel(Channels.LINK_NOTICES, "Link reminders"),
            ReminderNotice(notificationId(request.sourceRef, request.kind), Place.LINK, "friend-ball", title, request, done + ReminderActions.TOMORROW, publicTitle = LinkReminders.GENERIC),
        )
    }
}
