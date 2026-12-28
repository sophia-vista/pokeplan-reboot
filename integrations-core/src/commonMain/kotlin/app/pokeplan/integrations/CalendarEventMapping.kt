package app.pokeplan.integrations

import app.pokeplan.kit.Names
import app.pokeplan.plan.CalendarEvent
import app.pokeplan.plan.EventRepeat
import app.pokeplan.plan.PlanEvent
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

data class ProviderEvent(
    val title: String,
    val allDay: Boolean,
    val startMillis: Long,
    val endMillis: Long?,
    val duration: String?,
    val timezone: String,
    val rrule: String?,
    val exdate: String?,
    val color: Int? = null,
    val description: String? = null,
    val location: String? = null,
)

object CalendarEventMapping {
    private val UTC = TimeZone.UTC

    fun toProvider(e: PlanEvent, zone: TimeZone): ProviderEvent {
        val recurring = e.repeat != null
        val color = e.color?.let { (it or 0xFF000000L).toInt() }
        val day = firstDay(e)
        val rrule = e.repeat?.let { rrule(it, day, e.until, e.allDay, zone) }
        val exdate = e.skipped.sorted().takeIf { recurring && it.isNotEmpty() }?.joinToString(",") { exdateOf(it, e, zone) }
        if (e.allDay) {
            val start = day.atStartOfDayIn(UTC).toEpochMilliseconds()
            val end = e.endDay.plus(DatePeriod(days = 1)).atStartOfDayIn(UTC).toEpochMilliseconds()
            return ProviderEvent(e.title.trim(), true, start, if (recurring) null else end, if (recurring) "P${e.spanDays + 1}D" else null, UTC.id, rrule, exdate, color, e.description.trim().ifEmpty { null }, e.location.trim().ifEmpty { null })
        }
        val start = LocalDateTime(day, e.start).toInstant(zone).toEpochMilliseconds()
        val end = start + e.minutes * 60_000L
        return ProviderEvent(e.title.trim(), false, start, if (recurring) null else end, if (recurring) durationText(e.minutes) else null, zone.id, rrule, exdate, color, e.description.trim().ifEmpty { null }, e.location.trim().ifEmpty { null })
    }

    fun patch(held: ProviderEvent, seen: PlanEvent, wanted: PlanEvent, zone: TimeZone, changedThere: Set<LocalDate> = emptySet()): ProviderEvent {
        val whole = toProvider(wanted.copy(skipped = wanted.skipped - changedThere), zone)
        val moved = wanted.allDay != seen.allDay || firstDay(wanted) != firstDay(seen) || (!wanted.allDay && wanted.start != seen.start)
        val heldMillis = lengthMillis(held)
        val sameLength = wanted.allDay == seen.allDay && when {
            wanted.allDay -> wanted.spanDays == seen.spanDays
            wanted.minutes == seen.minutes -> true
            else -> heldMillis != null && heldMillis > seen.minutes * MINUTE && wanted.startMinute + wanted.minutes >= CalendarEvent.DAY_MINUTES
        }
        val sameRepeat = wanted.repeat == seen.repeat && (wanted.repeat == null || wanted.until == seen.until)
        val sameSkips = wanted.repeat == null || (wanted.skipped - changedThere) == (seen.skipped - changedThere)
        val timed = when {
            !moved && sameLength && (wanted.repeat == null) == (seen.repeat == null) -> held
            sameLength && !wanted.allDay && heldMillis != null ->
                if (wanted.repeat == null) whole.copy(endMillis = whole.startMillis + heldMillis, duration = null)
                else whole.copy(endMillis = null, duration = "PT${heldMillis / 1000}S")
            else -> whole
        }
        return ProviderEvent(
            title = if (wanted.title.trim() == seen.title.trim()) held.title else whole.title,
            allDay = whole.allDay, startMillis = timed.startMillis, endMillis = timed.endMillis, duration = timed.duration, timezone = timed.timezone,
            rrule = if (!moved && sameRepeat) held.rrule else whole.rrule,
            exdate = if (!moved && sameRepeat && sameSkips) held.exdate else whole.exdate,
            color = whole.color,
            description = if (wanted.description.trim() == seen.description.trim()) held.description else whole.description,
            location = if (wanted.location.trim() == seen.location.trim()) held.location else whole.location,
        )
    }

    private fun lengthMillis(p: ProviderEvent): Long? = when {
        p.endMillis != null -> p.endMillis - p.startMillis
        p.duration != null -> secondsOf(p.duration)?.let { it * 1000 }
        else -> null
    }?.takeIf { it > 0 }

    private fun firstDay(e: PlanEvent): LocalDate = when {
        e.repeat != EventRepeat.WEEKDAYS -> e.day
        e.day.dayOfWeek == DayOfWeek.SATURDAY -> e.day.plus(DatePeriod(days = 2))
        e.day.dayOfWeek == DayOfWeek.SUNDAY -> e.day.plus(DatePeriod(days = 1))
        else -> e.day
    }

    private fun zoneOf(p: ProviderEvent, otherwise: TimeZone): TimeZone = if (p.allDay) UTC else runCatching { TimeZone.of(p.timezone) }.getOrDefault(otherwise)

    fun fromProvider(p: ProviderEvent, zone: TimeZone, id: String = ""): PlanEvent? {
        val title = p.title.trim().ifEmpty { "Event" }
        val begins = Instant.fromEpochMilliseconds(p.startMillis)
        val dayThere = begins.toLocalDateTime(zoneOf(p, zone)).date
        val dayHere = begins.toLocalDateTime(if (p.allDay) UTC else zone).date
        val parsed = p.rrule?.takeIf { it.isNotBlank() }?.let { repeatOf(it, dayThere, dayHere) ?: return null }
        val repeat = parsed?.first
        val untilText = parsed?.second
        val skipped = parseExdate(p.exdate, p.allDay, zone)
        return if (p.allDay) {
            val day = dayHere
            val last = when {
                p.endMillis != null -> Instant.fromEpochMilliseconds(p.endMillis).toLocalDateTime(UTC).date.minus(DatePeriod(days = 1))
                p.duration != null -> day.plus(DatePeriod(days = (daysOf(p.duration) ?: return null) - 1))
                else -> day
            }
            if (last < day) return null
            val until = untilText?.let { parseUntil(it, true, zone) }
            PlanEvent(id, title, day, LocalTime(0, 0), allDay = true, lastDay = last.takeIf { it > day }, repeat = repeat, until = until?.let { maxOf(it, day) }, skipped = skipped, description = words(p.description), location = words(p.location))
        } else {
            val begin = begins.toLocalDateTime(zone)
            val minutes = when {
                p.endMillis != null -> ((p.endMillis - p.startMillis) / 60_000L).toInt()
                p.duration != null -> minutesOf(p.duration) ?: return null
                else -> return null
            }
            if (minutes <= 0) return null
            val start = LocalTime(begin.hour, begin.minute)
            val until = untilText?.let { parseUntil(it, false, zone) }
            PlanEvent(id, title, begin.date, start, PlanEvent.fit(start.hour * 60 + start.minute, minutes), repeat = repeat, until = until?.let { maxOf(it, begin.date) }, skipped = skipped, description = words(p.description), location = words(p.location))
        }
    }

    fun occurrenceDay(originalStartMillis: Long, allDay: Boolean, zone: TimeZone): LocalDate =
        Instant.fromEpochMilliseconds(originalStartMillis).toLocalDateTime(if (allDay) UTC else zone).date

    private fun words(text: String?): String = Names.tidy(text.orEmpty(), PlanEvent.MAX_TEXT)

    fun fingerprint(e: PlanEvent): String = listOf(
        e.title.trim(), firstDay(e), e.allDay, if (e.allDay) "" else e.start, if (e.allDay) 0 else e.minutes, if (e.allDay) firstDay(e).plus(DatePeriod(days = e.spanDays)) else firstDay(e),
        e.repeat?.name.orEmpty(), if (e.repeat == null) "" else e.until ?: "", if (e.repeat == null) "" else e.skipped.sorted().joinToString(","),
    ).joinToString("|") + (if (e.description.isBlank()) "" else "|d:" + e.description.trim()) + (if (e.location.isBlank()) "" else "|l:" + e.location.trim())

    private const val MINUTE = 60_000L
    private val WEEK = listOf("MO", "TU", "WE", "TH", "FR", "SA", "SU")
    private val WEEKDAYS = WEEK.take(5).toSet()
    private const val LONGEST_MONTH = 31
    private const val LAST_DAY = "-1"

    private fun rrule(repeat: EventRepeat, day: LocalDate, until: LocalDate?, allDay: Boolean, zone: TimeZone): String {
        val base = when (repeat) {
            EventRepeat.DAILY -> "FREQ=DAILY"
            EventRepeat.WEEKDAYS -> "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR"
            EventRepeat.WEEKLY -> "FREQ=WEEKLY"
            EventRepeat.FORTNIGHTLY -> "FREQ=WEEKLY;INTERVAL=2"
            EventRepeat.MONTHLY -> if (day.dayOfMonth == LONGEST_MONTH) "FREQ=MONTHLY;BYMONTHDAY=$LAST_DAY" else "FREQ=MONTHLY"
            EventRepeat.YEARLY -> "FREQ=YEARLY"
        }
        if (until == null) return base
        return base + ";UNTIL=" + if (allDay) dateText(until) else utcText(LocalDateTime(until, LocalTime(23, 59, 59)).toInstant(zone))
    }

    private fun repeatOf(rule: String, dayThere: LocalDate, dayHere: LocalDate): Pair<EventRepeat, String?>? {
        val parts = rule.removePrefix("RRULE:").split(';').filter { it.isNotBlank() }.associate { it.substringBefore('=').trim().uppercase() to it.substringAfter('=', "").trim().uppercase() }
        if (parts.keys.any { it !in KNOWN_PARTS }) return null
        val interval = parts["INTERVAL"]?.let { it.toIntOrNull() ?: return null } ?: 1
        val days = parts["BYDAY"]?.split(',')?.map { it.trim() }?.toSet()
        val sameDate = dayThere == dayHere
        val onDate = parts["BYMONTHDAY"]?.let { sameDate && (it.toIntOrNull() == dayThere.dayOfMonth || (it == LAST_DAY && dayThere.dayOfMonth == LONGEST_MONTH)) }
        val inMonth = parts["BYMONTH"]?.let { sameDate && it.toIntOrNull() == dayThere.monthNumber }
        val dateParts = onDate != null || inMonth != null
        val repeat = when (parts["FREQ"]) {
            "DAILY" -> if (interval == 1 && days == null && !dateParts) EventRepeat.DAILY else return null
            "WEEKLY" -> when {
                dateParts -> return null
                days == WEEKDAYS && interval == 1 && sameDate -> EventRepeat.WEEKDAYS
                days != null && days != setOf(WEEK[dayThere.dayOfWeek.isoDayNumber - 1]) -> return null
                interval == 1 -> EventRepeat.WEEKLY
                interval == 2 -> EventRepeat.FORTNIGHTLY
                else -> return null
            }
            "MONTHLY" -> if (interval == 1 && days == null && inMonth == null && onDate != false) EventRepeat.MONTHLY else return null
            "YEARLY" -> if (interval == 1 && days == null && inMonth != false && onDate != false && (onDate == null || inMonth != null)) EventRepeat.YEARLY else return null
            else -> return null
        }
        return repeat to parts["UNTIL"]?.takeIf { it.isNotBlank() }
    }

    private val KNOWN_PARTS = setOf("FREQ", "INTERVAL", "BYDAY", "BYMONTHDAY", "BYMONTH", "UNTIL", "WKST")

    private fun parseUntil(text: String, allDay: Boolean, zone: TimeZone): LocalDate? {
        val date = dateOf(text) ?: return null
        if (allDay || !text.endsWith("Z") || text.length < 16) return date
        val h = text.substring(9, 11).toIntOrNull() ?: return date
        val m = text.substring(11, 13).toIntOrNull() ?: return date
        val s = text.substring(13, 15).toIntOrNull() ?: return date
        return LocalDateTime(date, LocalTime(h, m, s)).toInstant(UTC).toLocalDateTime(zone).date
    }

    private fun exdateOf(day: LocalDate, e: PlanEvent, zone: TimeZone): String =
        if (e.allDay) dateText(day) else utcText(LocalDateTime(day, e.start).toInstant(zone))

    private fun parseExdate(text: String?, allDay: Boolean, zone: TimeZone): Set<LocalDate> {
        if (text.isNullOrBlank()) return emptySet()
        return text.split(',').mapNotNull { raw ->
            val token = raw.trim().substringAfterLast(':').substringAfterLast(';')
            val date = dateOf(token) ?: return@mapNotNull null
            if (!allDay && token.endsWith("Z") && token.length >= 16) {
                val h = token.substring(9, 11).toIntOrNull() ?: return@mapNotNull date
                val m = token.substring(11, 13).toIntOrNull() ?: return@mapNotNull date
                LocalDateTime(date, LocalTime(h, m)).toInstant(UTC).toLocalDateTime(zone).date
            } else date
        }.toSet()
    }

    private fun dateOf(text: String): LocalDate? {
        if (text.length < 8) return null
        val y = text.substring(0, 4).toIntOrNull() ?: return null
        val m = text.substring(4, 6).toIntOrNull() ?: return null
        val d = text.substring(6, 8).toIntOrNull() ?: return null
        return runCatching { LocalDate(y, m, d) }.getOrNull()
    }

    private fun dateText(d: LocalDate): String = "${d.year.toString().padStart(4, '0')}${d.monthNumber.toString().padStart(2, '0')}${d.dayOfMonth.toString().padStart(2, '0')}"

    private fun utcText(at: Instant): String {
        val t = at.toLocalDateTime(UTC)
        return dateText(t.date) + "T" + t.hour.toString().padStart(2, '0') + t.minute.toString().padStart(2, '0') + t.second.toString().padStart(2, '0') + "Z"
    }

    internal fun durationText(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return "PT" + (if (h > 0) "${h}H" else "") + (if (m > 0 || h == 0) "${m}M" else "")
    }

    internal fun daysOf(duration: String): Int? {
        if (!duration.startsWith("P") || 'T' in duration) return null
        var days = 0
        var number = ""
        for (c in duration.drop(1)) when {
            c.isDigit() -> number += c
            c == 'W' -> { days += (number.toIntOrNull() ?: return null) * 7; number = "" }
            c == 'D' -> { days += number.toIntOrNull() ?: return null; number = "" }
            else -> return null
        }
        return days.takeIf { it > 0 && number.isEmpty() }
    }

    internal fun minutesOf(duration: String): Int? = secondsOf(duration)?.let { (it / 60).toInt() }?.takeIf { it > 0 }

    private fun secondsOf(duration: String): Long? {
        if (!duration.startsWith("P")) return null
        var seconds = 0L
        var number = ""
        for (c in duration.drop(1)) {
            if (c.isDigit()) { number += c; continue }
            if (c == 'T') continue
            val each = when (c) { 'W' -> 7 * 86_400L; 'D' -> 86_400L; 'H' -> 3_600L; 'M' -> 60L; 'S' -> 1L; else -> return null }
            seconds += (number.toLongOrNull() ?: return null) * each
            number = ""
        }
        return seconds.takeIf { number.isEmpty() && it > 0 }
    }
}
