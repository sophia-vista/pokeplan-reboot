package app.pokeplan.app.care

import app.pokeplan.care.CareData
import app.pokeplan.plan.QuietHours
import app.pokeplan.plan.toEpochMillis
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import app.pokeplan.app.AppData
import app.pokeplan.app.reminders.FocusWindow
import app.pokeplan.app.reminders.ReminderModule
import app.pokeplan.app.reminders.ReminderPolicy
import app.pokeplan.app.reminders.ReminderRequest

data class RoutineReminder(val routineId: String, val title: String, val day: LocalDate, val atMillis: Long)

object CareReminders {
    const val DAYS_AHEAD = 2

    /** The daily check-in stands where a routine's id would. */
    const val CHECK_IN = "check-in"
    const val KIND_ROUTINE = "routine"
    const val KIND_CHECK_IN = "checkin"

    fun upcoming(care: CareData, app: AppData, nowMillis: Long, zone: TimeZone): List<RoutineReminder> {
        val focus = ReminderPolicy.focusWindow(app.focus)
        val today = nowMillis.toLocalDateTime(zone).date
        return (0..DAYS_AHEAD).flatMap { offset ->
            val day = today.plus(DatePeriod(days = offset))
            val routines = if (!care.settings.reminders) emptyList() else
                care.routines.filter { it.time != null && it.plannedOn(day) && !it.doneOn(day) }.map { r ->
                    reminder(r.id, KIND_ROUTINE, r.title, day, r.time!!, app.settings.quietHours, zone, focus)
                }
            // Its own switch: the routines switch does not turn the check-in off or on.
            val checkIn = care.settings.checkInAt?.takeIf { !loggedOn(care, day) }?.let {
                reminder(CHECK_IN, KIND_CHECK_IN, "Check in", day, it, app.settings.quietHours, zone, focus)
            }
            routines + listOfNotNull(checkIn)
        }.filter { it.atMillis > nowMillis }.sortedBy { it.atMillis }
    }

    private fun loggedOn(care: CareData, day: LocalDate) = care.diary.any { it.day == day } || care.journal.any { it.day == day }

    private fun reminder(id: String, kind: String, title: String, day: LocalDate, time: LocalTime, quiet: QuietHours, zone: TimeZone, focus: FocusWindow?): RoutineReminder {
        val at = LocalDateTime(day, time).toEpochMillis(zone)
        val request = ReminderRequest(ReminderModule.CARE, id, kind, at, occurrence = day.toString())
        return RoutineReminder(id, title, day, ReminderPolicy.deliverAt(request, quiet, zone, focus))
    }

    fun stillWanted(care: CareData, app: AppData, routineId: String, day: LocalDate): Boolean {
        if (routineId == CHECK_IN) return care.settings.checkInAt != null && !loggedOn(care, day)
        if (!care.settings.reminders) return false
        val r = care.routines.firstOrNull { it.id == routineId } ?: return false
        return r.plannedOn(day) && !r.doneOn(day)
    }
}
