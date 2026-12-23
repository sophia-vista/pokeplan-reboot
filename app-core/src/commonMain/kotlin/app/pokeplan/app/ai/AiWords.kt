package app.pokeplan.app.ai

import app.pokeplan.app.ExactInput
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

object AiWords {
    private val DAYS = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
    private val SPAN = Regex("""(in )?(\d{1,3}) (day|days|week|weeks)( ago)?""")
    private val NUMERIC = Regex("""(\d{1,2})[-/.](\d{1,2})[-/.]\d{4}""")
    private val YEAR = Regex("""\d{4}""")

    fun date(text: String, today: LocalDate, past: Boolean = false, monthFirst: Boolean = false): LocalDate? {
        val s = text.trim().lowercase().trimEnd('.', ',').removePrefix("on ").replace(Regex("\\s+"), " ")
        when (s) {
            "today", "tonight" -> return today
            "tomorrow", "tmr", "tmrw" -> return today.shifted(1)
            "yesterday" -> return today.shifted(-1)
        }
        SPAN.matchEntire(s)?.destructured?.let { (ahead, count, unit, ago) ->
            if (ahead.isEmpty() == ago.isEmpty()) return null
            val days = count.toInt() * if (unit.startsWith("week")) 7 else 1
            return today.shifted(if (ago.isEmpty()) days else -days)
        }
        weekday(s, today, past)?.let { return it }
        NUMERIC.matchEntire(s)?.destructured?.let { (a, b) ->
            val first = a.toInt()
            val second = b.toInt()
            val order = when {
                first > 12 -> false
                second > 12 -> true
                else -> monthFirst
            }
            return ExactInput.parseDate(s, today, order)
        }
        if (YEAR.containsMatchIn(s)) return ExactInput.parseDate(s, today)
        val years = if (past) (today.year downTo today.year - 4) else (today.year..today.year + 4)
        return years.firstNotNullOfOrNull { year ->
            ExactInput.parseDate(s, LocalDate(year, 1, 1))?.takeIf { if (past) it <= today else it >= today }
        } ?: ExactInput.parseDate(s, today)
    }

    fun time(text: String): String? = ExactInput.parseTime(text.trim().lowercase().removePrefix("at "))?.toString()

    fun dateTime(text: String, today: LocalDate, monthFirst: Boolean = false): String? {
        val s = text.trim().replace(" at ", " ")
        date(s, today, monthFirst = monthFirst)?.let { return "${it}T23:59" }
        for (i in s.indices.reversed()) {
            if (s[i] != 'T' && s[i] != ' ') continue
            val day = date(s.substring(0, i), today, monthFirst = monthFirst) ?: continue
            val clock = time(s.substring(i + 1)) ?: continue
            return "${day}T$clock"
        }
        return null
    }

    private fun weekday(s: String, today: LocalDate, past: Boolean): LocalDate? {
        val next = s.startsWith("next ")
        val last = s.startsWith("last ")
        val word = s.removePrefix("next ").removePrefix("last ")
        if (word.length < 3) return null
        val target = DAYS.indexOfFirst { it == word || it.take(3) == word || (word.length > 3 && it.startsWith(word)) } + 1
        if (target == 0) return null
        val ahead = (target - today.dayOfWeek.isoDayNumber + 7) % 7
        val back = (7 - ahead) % 7
        return today.shifted(
            when {
                next -> if (ahead == 0) 7 else ahead
                last -> if (back == 0) -7 else -back
                past -> -back
                else -> if (ahead == 0) 7 else ahead
            },
        )
    }

    private fun LocalDate.shifted(days: Int): LocalDate = plus(DatePeriod(days = days))
}
