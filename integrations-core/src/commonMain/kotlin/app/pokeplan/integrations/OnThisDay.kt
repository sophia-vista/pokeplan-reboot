package app.pokeplan.integrations

import kotlinx.datetime.LocalDate

data class DatedItem(val module: String, val title: String, val day: LocalDate, val ref: RecordRef? = null, val kind: String = "")

object OnThisDay {
    const val SHOWN = 5

    fun entries(today: LocalDate, items: List<DatedItem>): List<DatedItem> = items
        .filter { it.day.monthNumber == today.monthNumber && it.day.dayOfMonth == today.dayOfMonth && it.day.year < today.year }
        .sortedWith(compareByDescending<DatedItem> { it.day.year }.thenBy { moduleOrder(it.module) }.thenBy { it.title.lowercase() })

    fun shown(entries: List<DatedItem>, max: Int = SHOWN): Pair<List<DatedItem>, Int> = entries.take(max) to (entries.size - max).coerceAtLeast(0)

    private fun moduleOrder(module: String) = when (module) {
        RecordRef.MEMORY -> 0
        RecordRef.EVENT -> 1
        RecordRef.JOURNAL -> 2
        RecordRef.ACTIVITY -> 3
        else -> 4
    }
}

object PersonTimeline {
    const val SHOWN = 8

    fun order(items: List<DatedItem>): List<DatedItem> = items.sortedWith(compareByDescending<DatedItem> { it.day }.thenBy { it.kind }.thenBy { it.title.lowercase() })
}
