package app.pokeplan.integrations

import app.pokeplan.plan.CalendarEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

data class AgendaEntry(
    val module: String,
    val title: String,
    val ref: RecordRef? = null,
    val startMinute: Int? = null,
    val kind: String = "",
    val id: String? = null,
)

object DayAgenda {
    val MODULES = listOf("PLAN", "CARE", "LINK", "MINT", "BASE")

    const val SHOWN = 6

    fun ordered(entries: List<AgendaEntry>): List<AgendaEntry> = entries.sortedWith(
        compareBy<AgendaEntry>({ it.startMinute != null }, { it.startMinute ?: 0 }, { MODULES.indexOf(it.module).let { i -> if (i < 0) MODULES.size else i } }, { it.title.lowercase() }),
    )

    fun shown(entries: List<AgendaEntry>, max: Int = SHOWN): Pair<List<AgendaEntry>, Int> {
        val all = ordered(entries)
        return all.take(max) to (all.size - max).coerceAtLeast(0)
    }
}

object AgendaInPlan {
    const val MINT_CALENDAR_ID = -3L
    const val BASE_CALENDAR_ID = -4L

    private const val MINT = "mint:"
    private const val BASE = "base:"

    fun owns(eventId: String) = eventId.startsWith(MINT) || eventId.startsWith(BASE)

    fun entry(e: AgendaEntry, day: LocalDate, color: Long? = null): CalendarEvent? {
        val ref = e.ref ?: return null
        val (prefix, calendar) = when (ref.module) {
            RecordRef.BILL -> MINT to MINT_CALENDAR_ID
            RecordRef.CHORE -> BASE to BASE_CALENDAR_ID
            else -> return null
        }
        val at = LocalDateTime(day, LocalTime(0, 0))
        return CalendarEvent("$prefix${ref.id}:$day", calendar, e.title, at, at, allDay = true, color = color)
    }

    fun target(eventId: String): RecordRef? {
        val parts = eventId.split(':')
        if (parts.size < 3) return null
        return when (parts[0]) {
            "mint" -> RecordRef(RecordRef.BILL, parts[1])
            "base" -> RecordRef(RecordRef.CHORE, parts[1])
            else -> null
        }
    }
}
