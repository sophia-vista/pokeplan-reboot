package app.pokeplan.reminders

import android.content.Context
import app.pokeplan.app.base.BaseReminderKind
import app.pokeplan.app.reminders.ReminderActions
import app.pokeplan.app.reminders.ReminderRequest
import app.pokeplan.ui.Place

object UpkeepReminders {
    fun notificationId(ref: String, kind: String) = ("home-$kind" to ref).hashCode()

    fun show(context: Context, request: ReminderRequest, title: String) {
        val kind = BaseReminderKind.of(request.kind) ?: return
        val done = listOf(ReminderActions.DONE).filter { kind == BaseReminderKind.CHORE }
        postReminder(
            context, privateChannel(Channels.HOME_UPKEEP, "Base reminders"),
            ReminderNotice(notificationId(request.sourceRef, request.kind), Place.BASE, "chipped-pot", title, request, done + ReminderActions.TOMORROW, publicTitle = kind.publicText),
        )
    }
}
