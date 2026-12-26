package app.pokeplan.reminders

import android.content.Context
import app.pokeplan.app.mint.MintReminders
import app.pokeplan.app.reminders.ReminderActions
import app.pokeplan.app.reminders.ReminderRequest
import app.pokeplan.ui.Place

object BillReminders {
    fun notificationId(ref: String) = ("bill" to ref).hashCode()

    fun show(context: Context, ref: String, title: String, request: ReminderRequest) {
        postReminder(
            context, privateChannel(Channels.MINT_BILLS, "Bill reminders"),
            ReminderNotice(notificationId(ref), Place.MINT, "amulet-coin", title, request, listOf(ReminderActions.TOMORROW), publicTitle = MintReminders.PUBLIC_TEXT),
        )
    }
}
