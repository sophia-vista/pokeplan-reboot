package app.pokeplan.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.pokeplan.app.reminders.ReminderActions
import app.pokeplan.app.reminders.ReminderRequest
import app.pokeplan.plan.Task
import app.pokeplan.platform.PlaceWatch
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.ui.Place
import app.pokeplan.ui.plan.clock
import app.pokeplan.ui.screens.short
import kotlinx.datetime.TimeZone

object TaskReminders {
    fun isShowing(context: Context, taskId: String): Boolean =
        context.getSystemService(NotificationManager::class.java)?.activeNotifications.orEmpty().any { it.id == notificationId(taskId) }

    fun notificationId(taskId: String) = taskId.hashCode()

    fun eventNotificationId(eventId: String, occurrence: String) = (eventId + "@" + occurrence).hashCode()

    private fun channel(context: Context) =
        NotificationChannel(Channels.TASK_REMINDERS, "Task reminders", NotificationManager.IMPORTANCE_HIGH).withGameSound(context)

    fun show(context: Context, task: Task, nowMillis: Long, request: ReminderRequest) {
        postReminder(
            context, channel(context),
            ReminderNotice(
                notificationId(task.id), Place.PLANNER, "poke-ball", task.title, request,
                listOf(ReminderActions.DONE, ReminderActions.SNOOZE_10, ReminderActions.SNOOZE_60), text = whenText(task, nowMillis),
            ),
        )
    }

    fun showEvent(context: Context, request: ReminderRequest, title: String, body: String) {
        postReminder(
            context, channel(context),
            ReminderNotice(
                eventNotificationId(request.sourceRef, request.occurrence), Place.PLANNER, "poke-ball", title, request,
                listOf(ReminderActions.SNOOZE_10, ReminderActions.SNOOZE_60), text = body, category = Notification.CATEGORY_EVENT,
            ),
        )
    }

    private fun whenText(task: Task, nowMillis: Long): String {
        val today = nowMillis.toLocalDateTime(TimeZone.currentSystemDefault()).date
        val due = task.due
        val time = task.plannedTime
        val planned = task.planned
        return when {
            planned != null && time != null -> if (planned == today) "Planned for ${clock(time)}" else "Planned for ${planned.short()} ${clock(time)}"
            due != null -> if (due.date == today) "Due today at ${clock(due.time)}" else "Due ${due.date.short()} at ${clock(due.time)}"
            planned == today -> "Planned for today"
            else -> "Planned for ${planned?.short()}"
        }
    }
}


class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        doAsync {
            SharedReminders.rescheduleAfterReboot(app)
            AppAlerts.rescheduleFromSave(app)
            PlaceWatch.rewatch(app)
        }
    }
}
