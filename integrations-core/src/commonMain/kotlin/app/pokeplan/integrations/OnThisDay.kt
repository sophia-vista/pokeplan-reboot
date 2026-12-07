package app.pokeplan.integrations

import kotlinx.datetime.LocalDate

/**
 * Something with a known day that "On this day" and a person's timeline may list (REP-122). [title] is what the owning module lets
 * another screen show: a memory's title, an event's title, "Journal entry" for a journal entry (never its text), a date's name.
 * [ref] opens it; null for entries with no record to open.
 */
data class DatedItem(val module: String, val title: String, val day: LocalDate, val ref: RecordRef? = null, val kind: String = "")

object OnThisDay {
    const val SHOWN = 5

    /** What happened on [today]'s date in an earlier year: newest year first, then by module order, then title. February 29 matches only itself. */
    fun entries(today: LocalDate, items: List<DatedItem>): List<DatedItem> = items
        .filter { it.day.monthNumber == today.monthNumber && it.day.dayOfMonth == today.dayOfMonth && it.day.year < today.year }
        .sortedWith(compareByDescending<DatedItem> { it.day.year }.thenBy { moduleOrder(it.module) }.thenBy { it.title.lowercase() })

    /** The shown rows ("2024 · Dinner at Ana's") and how many more there are. */
    fun shown(entries: List<DatedItem>, max: Int = SHOWN): Pair<List<DatedItem>, Int> = entries.take(max) to (entries.size - max).coerceAtLeast(0)

    private fun moduleOrder(module: String) = when (module) {
        RecordRef.MEMORY -> 0
        RecordRef.EVENT -> 1
        RecordRef.JOURNAL -> 2
        RecordRef.ACTIVITY -> 3
        else -> 4
    }
}

/** One person's timeline: what is directly tied to them (their memories, the events they are on, their dates and follow-ups), newest first. */
object PersonTimeline {
    const val SHOWN = 8

    fun order(items: List<DatedItem>): List<DatedItem> = items.sortedWith(compareByDescending<DatedItem> { it.day }.thenBy { it.kind }.thenBy { it.title.lowercase() })
}
