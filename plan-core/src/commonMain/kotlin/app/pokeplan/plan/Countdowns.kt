package app.pokeplan.plan

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable

@Serializable
data class Countdown(
    val id: String,
    val title: String,
    val date: LocalDate,
    val everyMonths: Int = 0,
    val remindDays: Int? = null,
    val since: Boolean = false,
) {
    init {
        require(title.isNotBlank()) { "a countdown needs a title" }
        require(everyMonths >= 0) { "a repeat is a number of months" }
        require(remindDays == null || remindDays >= 0) { "a reminder is days ahead" }
    }

    fun next(today: LocalDate): LocalDate {
        if (everyMonths == 0 || date >= today) return date
        var times = 1
        while (date.plus(times * everyMonths, DateTimeUnit.MONTH) < today) times++
        return date.plus(times * everyMonths, DateTimeUnit.MONTH)
    }
}

data class CountdownRow(val countdown: Countdown, val day: LocalDate, val days: Int)

data class DueCountdownReminder(val countdownId: String, val day: LocalDate, val atMillis: Long)

object Countdowns {
    val REMIND_DAYS: List<Int> = listOf(0, 1, 7)

    fun remindLabel(days: Int): String = when (days) {
        0 -> "On the day"
        1 -> "A day before"
        7 -> "A week before"
        else -> "$days days before"
    }

    fun repeatLabel(months: Int): String = when {
        months == 0 -> "None"
        months == 12 -> "Every year"
        months % 12 == 0 -> "Every ${months / 12} years"
        months == 1 -> "Every month"
        else -> "Every $months months"
    }

    fun coming(all: List<Countdown>, today: LocalDate): List<CountdownRow> =
        all.filter { !it.since && it.next(today) >= today }.map { row(it, it.next(today), today) }.sortedWith(compareBy({ it.day }, { it.countdown.title }))

    fun since(all: List<Countdown>, today: LocalDate): List<CountdownRow> =
        all.filter { it.since && it.date <= today }.map { CountdownRow(it, it.date, it.date.daysUntil(today)) }.sortedByDescending { it.days }

    fun past(all: List<Countdown>, today: LocalDate): List<CountdownRow> =
        all.filter { !it.since && it.next(today) < today }.map { CountdownRow(it, it.date, it.date.daysUntil(today)) }.sortedBy { it.days }

    fun widget(all: List<Countdown>, chosen: String?, today: LocalDate): CountdownRow? =
        (coming(all, today) + since(all, today)).let { rows -> rows.firstOrNull { it.countdown.id == chosen } ?: rows.firstOrNull() }

    private fun row(c: Countdown, day: LocalDate, today: LocalDate) = CountdownRow(c, day, today.daysUntil(day))

    fun reminders(
        all: List<Countdown>, nowMillis: Long, zone: TimeZone, quiet: QuietHours = QuietHours(), restDays: Set<LocalDate> = emptySet(),
    ): List<DueCountdownReminder> {
        val today = nowMillis.toLocalDateTime(zone).date
        val horizon = today.plus(EventReminders.HORIZON_DAYS, DateTimeUnit.DAY)
        return all.filter { !it.since && it.remindDays != null }.mapNotNull { c ->
            val lead = c.remindDays!!
            val day = c.next(today.plus(lead, DateTimeUnit.DAY)).takeIf { it >= today } ?: return@mapNotNull null
            val ahead = day.minus(lead, DateTimeUnit.DAY)
            if (ahead > horizon) return@mapNotNull null
            val at = Reminders.outOfQuietHours(LocalDateTime(ahead, EventReminders.ALL_DAY_TIME), quiet)
            if (at.date > day || at.date in restDays) return@mapNotNull null
            DueCountdownReminder(c.id, day, at.toEpochMillis(zone)).takeIf { it.atMillis > nowMillis }
        }.sortedBy { it.atMillis }
    }

    fun stillWanted(all: List<Countdown>, id: String, day: LocalDate): Boolean {
        val c = all.firstOrNull { it.id == id } ?: return false
        return !c.since && c.remindDays != null && c.next(day) == day
    }
}
