package app.pokeplan.plan

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

object QuickAdd {
    data class Result(
        val title: String,
        val rank: Rank? = null,
        val listName: String? = null,
        val planned: LocalDate? = null,
        val plannedTime: LocalTime? = null,
        val due: LocalDateTime? = null,
        val estimateMinutes: Int? = null,
        val evening: Boolean = false,
    )

    private val weekdays = mapOf(
        "mon" to 1, "monday" to 1, "tue" to 2, "tues" to 2, "tuesday" to 2, "wed" to 3, "wednesday" to 3,
        "thu" to 4, "thur" to 4, "thurs" to 4, "thursday" to 4, "fri" to 5, "friday" to 5,
        "sat" to 6, "saturday" to 6, "sun" to 7, "sunday" to 7,
    )
    private val monthNames = mapOf(
        "jan" to 1, "january" to 1, "feb" to 2, "february" to 2, "mar" to 3, "march" to 3, "apr" to 4, "april" to 4,
        "may" to 5, "jun" to 6, "june" to 6, "jul" to 7, "july" to 7, "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9, "oct" to 10, "october" to 10, "nov" to 11, "november" to 11,
        "dec" to 12, "december" to 12,
    )
    private val timeAmPm = Regex("^(\\d{1,2})(?::(\\d{2}))?(am|pm)$", RegexOption.IGNORE_CASE)
    private val time24 = Regex("^([01]?\\d|2[0-3]):([0-5]\\d)$")
    private val durationCompact = Regex("^(\\d+)(m|min|mins|minutes?|h|hr|hrs|hours?)$", RegexOption.IGNORE_CASE)
    private val durationHm = Regex("^(\\d+)h(\\d+)m?$", RegexOption.IGNORE_CASE)
    private val unit = Regex("^(m|min|mins|minutes?|h|hr|hrs|hours?)$", RegexOption.IGNORE_CASE)
    private val iso = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    private const val MAX_ESTIMATE_MINUTES = 24 * 60

    private fun minutesOf(amount: String, unit: String): Int? = estimate(amount.toIntOrNull()?.takeIf { it <= MAX_ESTIMATE_MINUTES }?.let {
        if (unit.lowercase().startsWith("h")) it * 60 else it
    })

    private fun durationOf(token: String): Int? {
        durationHm.matchEntire(token)?.let { m ->
            val hours = m.groupValues[1].toIntOrNull()?.takeIf { it <= 24 } ?: return null
            return estimate(m.groupValues[2].toIntOrNull()?.let { hours * 60 + it })
        }
        return durationCompact.matchEntire(token)?.let { m -> minutesOf(m.groupValues[1], m.groupValues[2]) }
    }

    private fun estimate(minutes: Int?): Int? = minutes?.takeIf { it in 1..MAX_ESTIMATE_MINUTES }

    private fun parseTime(token: String): LocalTime? {
        timeAmPm.matchEntire(token)?.let { m ->
            var hour = m.groupValues[1].toInt()
            val minute = m.groupValues[2].ifEmpty { "0" }.toInt()
            if (hour !in 1..12 || minute > 59) return null
            val pm = m.groupValues[3].lowercase() == "pm"
            hour = hour % 12 + if (pm) 12 else 0
            return LocalTime(hour, minute)
        }
        time24.matchEntire(token)?.let { return LocalTime(it.groupValues[1].toInt(), it.groupValues[2].toInt()) }
        return null
    }

    private fun safeDate(year: Int, month: Int, day: Int): LocalDate? = try { LocalDate(year, month, day) } catch (e: IllegalArgumentException) { null }

    private fun parseDate(t: List<String>, i: Int, today: LocalDate): Pair<LocalDate, Int>? {
        val w = t[i].lowercase()
        when (w) {
            "today", "tonight" -> return today to 1
            "tomorrow", "tmr", "tmrw" -> return today.plus(DatePeriod(days = 1)) to 1
        }
        weekdays[w]?.let { target ->
            var ahead = (target - today.dayOfWeek.isoDayNumber + 7) % 7
            if (ahead == 0) ahead = 7
            return today.plus(DatePeriod(days = ahead)) to 1
        }
        if (w == "in" && i + 2 <= t.lastIndex) {
            val n = t[i + 1].toIntOrNull()
            val u = t[i + 2].lowercase()
            if (n != null && n in 1..365) {
                if (u == "day" || u == "days") return today.plus(DatePeriod(days = n)) to 3
                if (u == "week" || u == "weeks") return today.plus(DatePeriod(days = 7 * n)) to 3
            }
        }
        if (iso.matches(t[i])) return runCatching { LocalDate.parse(t[i]) }.getOrNull()?.let { it to 1 }
        monthNames[w]?.let { month ->
            if (i + 1 <= t.lastIndex) t[i + 1].toIntOrNull()?.let { day -> return resolveMonthDay(month, day, today)?.let { it to 2 } }
        }
        t[i].toIntOrNull()?.let { day ->
            if (i + 1 <= t.lastIndex) monthNames[t[i + 1].lowercase()]?.let { month -> return resolveMonthDay(month, day, today)?.let { it to 2 } }
        }
        return null
    }

    /** The next time [month] [day] comes, today included; Feb 29 waits for a leap year. */
    private fun resolveMonthDay(month: Int, day: Int, today: LocalDate): LocalDate? =
        (today.year..today.year + 4).firstNotNullOfOrNull { y -> safeDate(y, month, day)?.takeIf { it >= today } }

    private val dayWords = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val monthWords = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    private fun dayLabel(d: LocalDate, today: LocalDate) = when (d) {
        today -> "Today"
        today.plus(DatePeriod(days = 1)) -> "Tomorrow"
        else -> "${dayWords[d.dayOfWeek.isoDayNumber - 1]} ${d.dayOfMonth} ${monthWords[d.monthNumber - 1]}"
    }

    private fun clock(t: LocalTime) = "${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}"

    fun hints(result: Result, today: LocalDate): List<String> = buildList {
        result.planned?.let { add(dayLabel(it, today)) }
        result.plannedTime?.let { add(clock(it)) }
        result.due?.let { add("Due ${dayLabel(it.date, today)} ${clock(it.time)}") }
        result.listName?.let { add("List $it") }
        result.rank?.let { add("Difficulty ${it.letter}") }
        result.estimateMinutes?.let { add(if (it % 60 == 0) "${it / 60} h" else if (it > 60) "${it / 60} h ${it % 60} min" else "$it min") }
    }

    /** What kind of thing a stretch of the typed line was read as, so the line can mark it. */
    enum class Kind { WHEN, LIST, OTHER }

    data class Mark(val from: Int, val until: Int, val kind: Kind)

    /** The stretches of [input] that [parse] takes out of the title, in order; neighbours of one kind are one mark. */
    fun marks(input: String, today: LocalDate): List<Mark> {
        val kinds = read(input, today).second
        val out = mutableListOf<Mark>()
        var previous: Kind? = null
        Regex("\\S+").findAll(input).forEachIndexed { i, m ->
            val kind = kinds.getOrNull(i)
            if (kind != null) {
                if (kind == previous) out[out.lastIndex] = out.last().copy(until = m.range.last + 1)
                else out += Mark(m.range.first, m.range.last + 1, kind)
            }
            previous = kind
        }
        return out
    }

    fun parse(input: String, today: LocalDate): Result = read(input, today).first

    private fun read(input: String, today: LocalDate): Pair<Result, List<Kind?>> {
        val tokens = input.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val used = arrayOfNulls<Kind>(tokens.size)
        var rank: Rank? = null
        var listName: String? = null
        var estimate: Int? = null
        var evening = false
        var dueMode = false
        var plannedDate: LocalDate? = null
        var plannedTime: LocalTime? = null
        var dueDate: LocalDate? = null
        var dueTime: LocalTime? = null

        fun use(from: Int, count: Int, kind: Kind = Kind.WHEN) { for (k in from until from + count) used[k] = kind }
        fun startsDateOrTime(i: Int) = i <= tokens.lastIndex && (parseDate(tokens, i, today) != null || parseTime(tokens[i]) != null)

        var i = 0
        while (i < tokens.size) {
            val tok = tokens[i]
            val lower = tok.lowercase()
            when {
                tok.length == 2 && tok[0] == '!' && Rank.fromLetter(tok[1]) != null -> { rank = Rank.fromLetter(tok[1]); use(i, 1, Kind.OTHER); i++ }
                tok.length > 1 && tok[0] == '#' -> {
                    val name = tok.substring(1)
                    listName = name
                    use(i, 1, Kind.LIST); i++
                }
                (lower == "by" || lower == "due") && startsDateOrTime(i + 1) -> { dueMode = true; use(i, 1); i++ }
                lower == "at" && i + 1 <= tokens.lastIndex && parseTime(tokens[i + 1]) != null -> { use(i, 1); i++ }
                lower == "next" && i + 1 <= tokens.lastIndex && weekdays.containsKey(tokens[i + 1].lowercase()) -> { use(i, 1); i++ }
                lower == "for" && i + 1 <= tokens.lastIndex && (durationOf(tokens[i + 1]) != null ||
                    (i + 2 <= tokens.lastIndex && unit.matches(tokens[i + 2]) && minutesOf(tokens[i + 1], tokens[i + 2]) != null)) -> { use(i, 1, Kind.OTHER); i++ }
                durationOf(tok) != null -> { estimate = durationOf(tok); use(i, 1, Kind.OTHER); i++ }
                i + 1 <= tokens.lastIndex && unit.matches(tokens[i + 1]) && minutesOf(tok, tokens[i + 1]) != null && parseDate(tokens, i, today) == null -> {
                    estimate = minutesOf(tok, tokens[i + 1]); use(i, 2, Kind.OTHER); i += 2
                }
                parseTime(tok) != null -> {
                    if (dueMode) dueTime = parseTime(tok) else plannedTime = parseTime(tok)
                    use(i, 1); i++
                }
                else -> {
                    val date = parseDate(tokens, i, today)
                    if (date != null) {
                        if (dueMode) dueDate = date.first else plannedDate = date.first
                        if (lower == "tonight") { evening = true; if (plannedTime == null) plannedTime = LocalTime(20, 0) }
                        use(i, date.second); i += date.second
                    } else i++
                }
            }
        }
        if (plannedTime != null && plannedDate == null) plannedDate = today
        val due = if (dueDate != null || dueTime != null) LocalDateTime(dueDate ?: today, dueTime ?: LocalTime(23, 59)) else null
        val title = tokens.filterIndexed { index, _ -> used[index] == null }.joinToString(" ")
        return Result(title, rank, listName, plannedDate, plannedTime, due, estimate, evening) to used.toList()
    }
}
