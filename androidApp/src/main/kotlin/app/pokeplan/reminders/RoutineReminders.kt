package app.pokeplan.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import app.pokeplan.app.care.CareReminders
import app.pokeplan.app.reminders.ReminderActions
import app.pokeplan.app.reminders.ReminderRequest
import app.pokeplan.ui.Place

object RoutineReminders {
    fun notificationId(routineId: String) = ("routine" to routineId).hashCode()

    fun show(context: Context, routineId: String, title: String, request: ReminderRequest) {
        val checkIn = routineId == CareReminders.CHECK_IN
        val done = listOf(ReminderActions.DONE).filter { !checkIn }
        postReminder(
            context, NotificationChannel(Channels.CARE_ROUTINES, "Care routines", NotificationManager.IMPORTANCE_DEFAULT).withGameSound(context),
            ReminderNotice(
                notificationId(routineId), Place.CARE, "oaks-parcel", title, request, done + ReminderActions.SNOOZE_30,
                text = if (checkIn) "Only if you want to." else "A small thing for you, whenever you're ready.",
            ),
        )
    }
}

