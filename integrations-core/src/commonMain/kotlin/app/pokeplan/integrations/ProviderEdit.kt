package app.pokeplan.integrations

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

data class ProviderFields(
    val title: String,
    val description: String,
    val location: String,
    val allDay: Boolean,
    val day: LocalDate,
    val last: LocalDate,
    val start: LocalTime,
    val minutes: Int,
)

object ProviderEdit {
    private val UTC = TimeZone.UTC
    private const val MINUTE = 60_000L

    fun repeats(p: ProviderEvent): Boolean = !p.rrule.isNullOrBlank()

    fun fields(p: ProviderEvent, zone: TimeZone): ProviderFields? {
        val base = Instant.fromEpochMilliseconds(p.startMillis)
        if (p.allDay) {
            val day = base.toLocalDateTime(UTC).date
            val last = when {
                p.endMillis != null -> Instant.fromEpochMilliseconds(p.endMillis).toLocalDateTime(UTC).date.minus(DatePeriod(days = 1))
                p.duration != null -> day.plus(DatePeriod(days = (CalendarEventMapping.daysOf(p.duration) ?: 1) - 1))
                else -> day
            }
            return ProviderFields(p.title, p.description.orEmpty(), p.location.orEmpty(), true, day, maxOf(day, last), LocalTime(0, 0), 24 * 60)
        }
        val minutes = when {
            p.endMillis != null -> ((p.endMillis - p.startMillis) / MINUTE).toInt()
            p.duration != null -> CalendarEventMapping.minutesOf(p.duration) ?: return null
            else -> return null
        }.takeIf { it > 0 } ?: return null
        val local = base.toLocalDateTime(zone)
        return ProviderFields(p.title, p.description.orEmpty(), p.location.orEmpty(), false, local.date, local.date, LocalTime(local.hour, local.minute), minutes)
    }

    fun series(old: ProviderEvent, f: ProviderFields, zone: TimeZone): ProviderEvent {
        val was = fields(old, zone)
        if (was != null && was.copy(title = f.title, description = f.description, location = f.location) == f) {
            return old.copy(title = f.title.trim().ifEmpty { old.title }, description = f.description.trim().ifEmpty { null }, location = f.location.trim().ifEmpty { null })
        }
        return rewritten(old, f, zone)
    }

    private fun rewritten(old: ProviderEvent, f: ProviderFields, zone: TimeZone): ProviderEvent {
        val repeating = repeats(old)
        return if (f.allDay) {
            val start = f.day.atStartOfDayIn(UTC).toEpochMilliseconds()
            val days = f.day.until(f.last) + 1
            old.copy(
                title = f.title.trim().ifEmpty { old.title }, description = f.description.trim().ifEmpty { null }, location = f.location.trim().ifEmpty { null },
                allDay = true, startMillis = start, timezone = UTC.id,
                endMillis = if (repeating) null else f.last.plus(DatePeriod(days = 1)).atStartOfDayIn(UTC).toEpochMilliseconds(),
                duration = if (repeating) "P${days}D" else null,
            )
        } else {
            val start = LocalDateTime(f.day, f.start).toInstant(zone).toEpochMilliseconds()
            old.copy(
                title = f.title.trim().ifEmpty { old.title }, description = f.description.trim().ifEmpty { null }, location = f.location.trim().ifEmpty { null },
                allDay = false, startMillis = start, timezone = zone.id,
                endMillis = if (repeating) null else start + f.minutes * MINUTE,
                duration = if (repeating) CalendarEventMapping.durationText(f.minutes) else null,
            )
        }
    }

    fun occurrence(old: ProviderEvent, f: ProviderFields, zone: TimeZone): ProviderEvent {
        val single = rewritten(old.copy(rrule = null, exdate = null), f, zone)
        return single.copy(rrule = null, exdate = null, duration = null)
    }

    private fun LocalDate.until(other: LocalDate): Int = (other.toEpochDays() - toEpochDays()).toInt()
}
