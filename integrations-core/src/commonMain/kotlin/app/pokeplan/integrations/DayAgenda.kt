package app.pokeplan.integrations

import app.pokeplan.plan.CalendarEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/**
 * One line of the day agenda on Home and, for bills and chores, one entry in the PLAN calendar (REP-121 part 3; DESIGN_SYSTEM 12C).
 * It has a title and a time and nothing else of the record: no amount, no note, no journal text. [ref] names the record to open
 * (an event, a bill, a chore) or is null for a task or a LINK date, which open their module's place by [kind].
 */
data class AgendaEntry(
    val module: String,
    val title: String,
    val ref: RecordRef? = null,
    /** Minutes after midnight, or null for an all-day entry. */
    val startMinute: Int? = null,
    /** What it is inside its module: "event", "task", "routine", "date", "follow", "bill", "chore". */
    val kind: String = "",
    /** The task's or routine's own id, so Home can tick it in place. */
    val id: String? = null,
)

/** The order and size of the agenda, pure so Home and the calendar overlays cannot disagree. */
object DayAgenda {
    /** The modules in the order their all-day entries are listed. */
    val MODULES = listOf("PLAN", "CARE", "LINK", "MINT", "BASE")

    const val SHOWN = 6

    /** All-day entries first (by module, then title), then timed ones by start (then title). */
    fun ordered(entries: List<AgendaEntry>): List<AgendaEntry> = entries.sortedWith(
        compareBy<AgendaEntry>({ it.startMinute != null }, { it.startMinute ?: 0 }, { MODULES.indexOf(it.module).let { i -> if (i < 0) MODULES.size else i } }, { it.title.lowercase() }),
    )

    /** The first [max] of [entries] in order, and how many more there are. */
    fun shown(entries: List<AgendaEntry>, max: Int = SHOWN): Pair<List<AgendaEntry>, Int> {
        val all = ordered(entries)
        return all.take(max) to (all.size - max).coerceAtLeast(0)
    }
}

/** Bills and chores as read-only all-day entries in PLAN's calendar, the way [LinkInPlan] shows LINK's dates. Pure; nothing is written back. */
object AgendaInPlan {
    const val MINT_CALENDAR_ID = -3L
    const val BASE_CALENDAR_ID = -4L

    private const val MINT = "mint:"
    private const val BASE = "base:"

    fun owns(eventId: String) = eventId.startsWith(MINT) || eventId.startsWith(BASE)

    /** An all-day calendar entry for a bill or a chore on [day]: its title only, never an amount. Null for any other entry. */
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

    /** The record a tap on [eventId] opens: a bill or a chore by id. Null when it is not one of ours. */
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
