package app.pokeplan.app.ai

import app.pokeplan.app.care.CareStore
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/** CARE takes routines only: the journal, Diary Card and other sealed records are never written from shared text. */
fun careTargets(store: () -> CareStore): List<AiTarget> = listOf(CareRoutineTarget(store))

private class CareRoutineTarget(private val store: () -> CareStore) : AiTarget {
    override val id = "care.routine"
    override val module = "CARE"
    override val label = "Routine"
    override val textField = "name"
    override val fields = listOf(
        AiField("name", "Name", required = true),
        AiField("days", "Days", hint = "every day, weekdays, weekends, or names such as mon, thu"),
        AiField("time", "Time", AiKind.TIME),
    )

    private class Parsed(val name: String, val days: Set<DayOfWeek>, val time: LocalTime?)

    override fun check(values: Map<String, String>) {
        parse(values)
    }

    override fun add(values: Map<String, String>): AiAdded {
        val parsed = parse(values)
        val care = store()
        val routine = care.addRoutine(parsed.name, parsed.time, parsed.days)
        val detail = listOfNotNull(daysText(parsed.days), parsed.time?.toString()).joinToString(", ")
        return AiAdded(routine.title, detail) {
            // Ticked, skipped or edited since: leave it.
            if (care.data.routines.none { it == routine }) false
            else {
                care.deleteRoutine(routine.id)
                true
            }
        }
    }

    private fun parse(values: Map<String, String>): Parsed {
        val clean = clean(values)
        val name = clean["name"] ?: throw AiRefused("Name is needed.")
        // The same length the routine form takes.
        if (name.length > 60) throw AiRefused("Name is too long.")
        val days = clean["days"]?.let { parseDays(it) }.orEmpty()
        val time = clean["time"]?.let {
            runCatching { LocalTime.parse(it) }.getOrNull() ?: throw AiRefused("Time must look like 09:30.")
        }
        if (store().data.routines.any { !it.archived && it.title.equals(name, ignoreCase = true) }) {
            throw AiRefused("That routine is already there.")
        }
        return Parsed(name, days, time)
    }

    /** Day names, full or three letters, split by commas or spaces; also "every day", "weekdays" and "weekends". */
    private fun parseDays(text: String): Set<DayOfWeek> {
        val lower = text.lowercase().trim()
        if (lower == "every day" || lower == "daily") return emptySet()
        val words = lower.split(',', ' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) throw AiRefused(BAD_DAYS)
        return words.flatMap { word ->
            when (word) {
                "weekdays" -> DayOfWeek.entries.take(5)
                "weekends" -> DayOfWeek.entries.drop(5)
                else -> listOf(
                    DayOfWeek.entries.firstOrNull { word == it.name.lowercase() || word == it.name.take(3).lowercase() }
                        ?: throw AiRefused(BAD_DAYS),
                )
            }
        }.toSet()
    }

    private fun daysText(days: Set<DayOfWeek>): String =
        if (days.isEmpty() || days.size == 7) "Every day"
        else DayOfWeek.entries.filter { it in days }.joinToString(" ") { day ->
            day.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
        }

    private companion object {
        const val BAD_DAYS = "Days must look like Mon, Wed, Fri."
    }
}
