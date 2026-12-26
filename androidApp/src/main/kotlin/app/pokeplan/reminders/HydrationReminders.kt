package app.pokeplan.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import app.pokeplan.app.reminders.ReminderActions
import app.pokeplan.app.reminders.ReminderRequest
import app.pokeplan.ui.Place

object HydrationReminders {
    fun notificationId(ref: String) = ("hydration" to ref).hashCode()

    fun show(context: Context, ref: String, title: String, request: ReminderRequest) {
        val huawei = ref == app.pokeplan.app.heal.HuaweiReadReminder.REF
        val medication = request.kind == "medication" || request.kind == "medlow"
        postReminder(
            context, NotificationChannel(Channels.HEAL_HYDRATION, "Heal reminders", NotificationManager.IMPORTANCE_LOW),
            ReminderNotice(
                notificationId(ref), Place.HEAL, when { huawei -> "oaks-parcel"; medication -> "potion"; else -> "fresh-water" }, title, request,
                listOf(ReminderActions.SNOOZE_30), private = true,
                text = when {
                    huawei -> "Heal → Connections → Read Huawei Health"
                    request.kind == "medication" -> "From your own schedule."
                    request.kind == "medlow" -> "From the count you keep."
                    else -> "Only if you would like one."
                },
            ),
        )
    }
}
