package app.pokeplan.app.platform

import app.pokeplan.plan.CalendarEvent
import app.pokeplan.plan.DeviceCalendar
import kotlinx.datetime.LocalDate

interface CalendarOverlay {
    fun events(from: LocalDate, to: LocalDate): List<CalendarEvent>

    fun owns(eventId: String): Boolean

    fun open(eventId: String)
}

interface CalendarWriteAccess {
    fun writePermitted(): Boolean

    fun requestWritePermission(done: (Boolean) -> Unit)
}

interface CalendarSource {
    fun permitted(): Boolean

    fun requestPermission(done: (Boolean) -> Unit)

    fun calendars(): List<DeviceCalendar>

    fun events(calendarIds: Set<Long>, from: LocalDate, to: LocalDate): List<CalendarEvent>

    fun eventExists(calendarId: Long, providerId: Long): Boolean? = null
}
