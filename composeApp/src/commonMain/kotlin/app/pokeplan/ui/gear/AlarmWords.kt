package app.pokeplan.ui.gear

import app.pokeplan.app.ExactInput
import app.pokeplan.app.gear.WakeAlarm
import app.pokeplan.app.gear.WakeSound
import app.pokeplan.core.pokemon.GearTool
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.screens.dayNames
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.daysUntil

internal enum class ClockTab(val label: String, val tool: GearTool) {
    ALARM("Alarm", GearTool.ALARM), TIMER("Timer", GearTool.TIMER), STOPWATCH("Stopwatch", GearTool.STOPWATCH), WORLD("World", GearTool.WORLD_CLOCK);

    companion object {
        fun of(tool: GearTool): ClockTab? = entries.firstOrNull { it.tool == tool }
    }
}

internal object AlarmWords {
    const val SHORTEST_RUN = 3

    fun days(days: Set<DayOfWeek>, week: List<DayOfWeek> = AppFormats.display.week()): String {
        val picked = week.filter { it in days }
        if (picked.size == week.size) return "Every day"
        val first = week.indexOfFirst { it in days }
        val run = picked.size >= SHORTEST_RUN && picked == week.subList(first, first + picked.size)
        return if (run) "${name(picked.first())} to ${name(picked.last())}" else picked.joinToString(", ") { name(it) }
    }

    private fun name(day: DayOfWeek) = dayNames[day.ordinal]

    fun day(day: LocalDate, today: LocalDate): String = when (today.daysUntil(day)) {
        0 -> "today"
        1 -> "tomorrow"
        else -> "${AppFormats.weekdayShort(day)} ${AppFormats.dayMonth(day)}"
    }

    fun whenIt(alarm: WakeAlarm, today: LocalDate, snoozedUntil: LocalTime? = null, skips: Boolean = false): String {
        val days = if (alarm.once) alarm.onceOn?.let { "${day(it, today)} only" } ?: "once" else days(alarm.days)
        val state = when {
            snoozedUntil != null -> "snoozed until ${AppFormats.time(snoozedUntil)}"
            skips -> alarm.skip?.let { "skips ${day(it, today)}" }
            else -> null
        }
        return listOfNotNull(alarm.name.ifEmpty { null }, days, state).joinToString(", ").replaceFirstChar { it.uppercase() }
    }

    fun rings(alarm: WakeAlarm, today: LocalDate): String = when {
        alarm.once -> "Rings ${alarm.onceOn?.let { day(it, today) } ?: "once"} only"
        alarm.days.size == WEEK -> "Rings every day"
        else -> "Rings ${days(alarm.days)}"
    }

    fun ringsIn(millis: Long): String {
        val minutes = ((millis + 59_999) / 60_000).toInt()
        val days = minutes / MINUTES_A_DAY
        return when {
            minutes <= 0 -> "Rings now"
            days > 0 -> "Rings in $days ${if (days == 1) "day" else "days"}" + (minutes % MINUTES_A_DAY / 60).let { if (it > 0) " $it h" else "" }
            else -> "Rings in ${ExactInput.formatMinutes(minutes)}"
        }
    }

    fun sound(alarm: WakeAlarm): String = when (alarm.sound) {
        WakeSound.CRY -> "Its cry"
        WakeSound.TUNE -> alarm.tune.label
        WakeSound.PHONE -> "The phone's own"
    }

    fun louder(seconds: Int): String = when (seconds) {
        0 -> "Full at once"
        60 -> "Over 1 minute"
        else -> "Over $seconds seconds"
    }

    fun snooze(minutes: Int, times: Int): String = if (minutes == 0) "Off" else "$minutes min, ${times(times)}"

    fun times(n: Int): String = if (n == 1) "once" else "$n times"

    private const val WEEK = 7
    private const val MINUTES_A_DAY = 24 * 60
}

internal class TypedTime(time: LocalTime, val hour12: Boolean) {
    val pm = time.hour >= NOON
    val hours: String = if (hour12) (time.hour % NOON).let { if (it == 0) NOON else it }.toString() else two(time.hour)
    val minutes: String = two(time.minute)

    companion object {
        const val NOON = 12

        private fun two(n: Int) = n.toString().padStart(2, '0')

        fun read(hours: String, minutes: String, pm: Boolean, hour12: Boolean): LocalTime? {
            val h = hours.toIntOrNull() ?: return null
            val m = if (minutes.isEmpty()) 0 else minutes.toIntOrNull() ?: return null
            if (m > 59) return null
            if (!hour12) return if (h in 0..23) LocalTime(h, m) else null
            if (h !in 1..NOON) return null
            return LocalTime(h % NOON + if (pm) NOON else 0, m)
        }
    }
}
