package app.pokeplan.kit

import kotlinx.datetime.LocalDate

object DatePattern {
    const val DEFAULT = "EEE d MMM yyyy"
    const val MAX_LENGTH = 24

    private val legacy = mapOf(
        "SHORT" to "EEE d MMM",
        "LONG" to "EEEE d MMMM",
        "DAY_MONTH_YEAR" to "d MMM yyyy",
        "MONTH_DAY" to "MMM d",
        "ISO" to "yyyy-MM-dd",
        "MONTH_DAY_YEAR" to "MM/dd/yyyy",
        "DAY_MONTH_YEAR_SLASH" to "dd/MM/yyyy",
    )

    val examples = listOf("EEE d MMM yyyy", "d MMM yyyy", "yyyy-MM-dd", "dd/MM/yyyy", "MM/dd/yyyy", "EEEE d MMMM")

    private val dayNames = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    private sealed interface Part {
        data class Field(val letter: Char, val count: Int) : Part
        data class Text(val text: String) : Part
    }

    fun resolve(stored: String): String {
        val trimmed = stored.trim()
        legacy[trimmed]?.let { return it }
        return if (trimmed.isNotEmpty() && check(trimmed) == null) trimmed else DEFAULT
    }

    fun check(pattern: String): String? {
        if (pattern.isBlank()) return "Type a format such as dd/MM/yyyy"
        if (pattern.length > MAX_LENGTH) return "At most $MAX_LENGTH characters"
        val parts = parse(pattern) ?: return "Put text between single quotes"
        val fields = parts.filterIsInstance<Part.Field>()
        for (f in fields) {
            val allowed = when (f.letter) {
                'd' -> f.count in 1..2
                'M' -> f.count in 1..4
                'y' -> f.count == 1 || f.count == 2 || f.count == 4
                'E' -> f.count in 1..4
                else -> return "Use only d, M, y and E for the date"
            }
            if (!allowed) return "${f.letter.toString().repeat(f.count)} is not a date part"
        }
        if (fields.none { it.letter == 'd' || it.letter == 'M' || it.letter == 'y' }) return "Include the day, month or year"
        return null
    }

    fun format(date: LocalDate, pattern: String): String =
        (parse(resolve(pattern)) ?: parse(DEFAULT)!!).joinToString("") { part ->
            when (part) {
                is Part.Text -> part.text
                is Part.Field -> field(date, part)
            }
        }

    fun withoutYear(pattern: String): String = without(pattern, 'y')

    fun withoutWeekday(pattern: String): String = without(pattern, 'E')

    fun withYear(pattern: String): String {
        if (hasField(pattern, 'y')) return pattern
        val joiner = parse(pattern)?.filterIsInstance<Part.Text>()?.map { it.text.trim() }?.firstOrNull { it == "/" || it == "-" || it == "." }
        return if (joiner != null) "$pattern$joiner" + "yyyy" else "$pattern yyyy"
    }

    fun forTyping(pattern: String): String =
        if (pattern.contains('\'') || !hasField(pattern, 'y') || !hasField(pattern, 'd') || !hasField(pattern, 'M')) "yyyy-MM-dd"
        else withoutWeekday(pattern).replace(Regex("y+"), "yyyy")

    fun hasField(pattern: String, letter: Char): Boolean =
        parse(pattern)?.any { it is Part.Field && it.letter == letter } == true

    fun monthFirst(pattern: String): Boolean {
        val fields = parse(pattern)?.filterIsInstance<Part.Field>() ?: return false
        val month = fields.indexOfFirst { it.letter == 'M' && it.count <= 2 }
        val day = fields.indexOfFirst { it.letter == 'd' }
        return month >= 0 && day >= 0 && month < day
    }

    private fun without(pattern: String, letter: Char): String {
        val parts = (parse(pattern) ?: return pattern).toMutableList()
        val at = parts.indexOfFirst { it is Part.Field && it.letter == letter }
        if (at < 0) return pattern
        parts.removeAt(at)
        when {
            at < parts.size && parts[at] is Part.Text -> parts.removeAt(at)
            at - 1 >= 0 && parts[at - 1] is Part.Text -> parts.removeAt(at - 1)
        }
        val rest = parts.joinToString("") { if (it is Part.Text) quote(it.text) else (it as Part.Field).let { f -> f.letter.toString().repeat(f.count) } }
        return if (parts.any { it is Part.Field && (it.letter == 'd' || it.letter == 'M') }) rest.trim() else pattern
    }

    private fun quote(text: String): String =
        if (text.any { it.isLetter() }) "'${text.replace("'", "''")}'" else text

    private fun field(date: LocalDate, f: Part.Field): String = when (f.letter) {
        'd' -> date.day.toString().padStart(f.count, '0')
        'M' -> when (f.count) {
            1, 2 -> date.monthNumber.toString().padStart(f.count, '0')
            3 -> Calendars.monthName(date.monthNumber, short = true)
            else -> Calendars.monthName(date.monthNumber)
        }
        'y' -> if (f.count == 2) (date.year % 100).toString().padStart(2, '0') else date.year.toString().padStart(4, '0')
        'E' -> dayNames[date.dayOfWeek.ordinal].let { if (f.count >= 4) it else it.take(3) }
        else -> ""
    }

    private fun parse(pattern: String): List<Part>? {
        val parts = mutableListOf<Part>()
        var i = 0
        val text = StringBuilder()
        fun flush() { if (text.isNotEmpty()) { parts += Part.Text(text.toString()); text.clear() } }
        while (i < pattern.length) {
            val c = pattern[i]
            when {
                c == '\'' -> {
                    var j = i + 1
                    while (j < pattern.length) {
                        if (pattern[j] == '\'') {
                            if (j + 1 < pattern.length && pattern[j + 1] == '\'') { text.append('\''); j += 2; continue }
                            break
                        }
                        text.append(pattern[j]); j++
                    }
                    if (j >= pattern.length) return null
                    i = j + 1
                }
                c.isLetter() -> {
                    flush()
                    var j = i
                    while (j < pattern.length && pattern[j] == c) j++
                    parts += Part.Field(c, j - i)
                    i = j
                }
                else -> { text.append(c); i++ }
            }
        }
        flush()
        return parts
    }
}

object ClockText {
    fun format(hour: Int, minute: Int, hour12: Boolean = false, second: Int? = null): String {
        val seconds = second?.let { ":" + two(it) }.orEmpty()
        if (!hour12) return two(hour) + ":" + two(minute) + seconds
        val shown = if (hour % 12 == 0) 12 else hour % 12
        return "$shown:${two(minute)}$seconds ${if (hour < 12) "AM" else "PM"}"
    }

    fun ofMinute(minuteOfDay: Int, hour12: Boolean = false): String = format((minuteOfDay / 60) % 24, minuteOfDay % 60, hour12)

    private fun two(n: Int) = n.toString().padStart(2, '0')
}
