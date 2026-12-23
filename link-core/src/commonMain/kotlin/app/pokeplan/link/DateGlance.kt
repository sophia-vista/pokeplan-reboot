package app.pokeplan.link

import kotlinx.datetime.LocalDate

data class DateLine(val day: LocalDate, val daysAway: Int, val text: String)

object DateGlance {
    const val WEEK_DAYS = 7

    fun lines(data: LinkData, today: LocalDate, withinDays: Int = LinkRules.DATES_SOON_DAYS): List<DateLine> =
        LinkRules.upcoming(data, today, withinDays).map { next ->
            val person = data.people.firstOrNull { it.id == next.date.personId }?.takeUnless { it.isMe }
            val first = person?.let { LinkRules.displayName(it).substringBefore(' ') }
            val what = if (next.date.kind == DateKind.CUSTOM || next.date.kind == DateKind.MILESTONE) next.date.title else next.date.kind.label.lowercase()
            DateLine(next.day, next.daysAway, if (first == null) next.date.title else "$first, $what")
        }

    fun counts(lines: List<DateLine>): List<String> {
        val today = lines.count { it.daysAway == 0 }
        val week = lines.count { it.daysAway in 1..WEEK_DAYS }
        return listOfNotNull(
            if (today > 0) "Today: $today ${if (today == 1) "date" else "dates"}" else null,
            if (week > 0) "This week: $week ${if (today > 0) "more" else if (week == 1) "date" else "dates"}" else null,
        ).ifEmpty { listOf("No dates this week") }
    }
}
