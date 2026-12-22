package app.pokeplan.app.ai

import app.pokeplan.app.care.CareStore
import app.pokeplan.care.Routine
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/** CARE takes routines only: the journal, Diary Card and other sealed records are never written from shared text. */
fun careTargets(store: () -> CareStore): List<AiTarget> = listOf(CareRoutineTarget(store))

private class CareRoutineTarget(private val store: () -> CareStore) : AiEditable {
    override val id = "care.routine"
    override val module = "CARE"
    override val label = "Routine"
    override val textField = "name"
    override val fields = listOf(
        AiField("name", "Name", required = true),
        AiField("days", "Days", hint = "every day, weekdays, weekends, or names such as mon, thu"),
        AiField("time", "Time", AiKind.TIME),
    )

    override val exportKey = "routines"

    override fun records(): List<Pair<String, Map<String, String?>>> = store().data.routines.filter { !it.archived }.map { r ->
        r.id to mapOf(
            "name" to r.title,
            "days" to r.days.takeIf { it.isNotEmpty() && it.size < 7 }?.let { days -> DayOfWeek.entries.filter { it in days }.joinToString(", ") { it.name.take(3).lowercase() } },
            "time" to r.time?.toString(),
        )
    }

    override fun checkChange(id: String, was: Map<String, String?>, fields: Map<String, String?>): AiAdded {
        val next = changed(id, was, fields)
        val detail = fields.keys.joinToString(", ") { key ->
            "$key: " + when (key) {
                "name" -> next.title
                "days" -> daysText(next.days)
                else -> next.time?.toString() ?: "none"
            }
        }
        return AiAdded(next.title, detail)
    }

    override fun change(id: String, was: Map<String, String?>, fields: Map<String, String?>): AiAdded {
        val checked = checkChange(id, was, fields)
        val care = store()
        val before = care.data.routines.first { it.id == id }
        val next = changed(id, was, fields)
        care.updateRoutine(next)
        val kept = care.data.routines.first { it.id == id }
        return AiAdded(checked.title, checked.detail) {
            // Ticked or edited since: it is the player's now.
            (care.data.routines.firstOrNull { it.id == id } == kept).also { if (it) care.updateRoutine(before) }
        }
    }

    private fun changed(id: String, was: Map<String, String?>, fields: Map<String, String?>): Routine {
        val routine = store().data.routines.firstOrNull { it.id == id && !it.archived } ?: throw AiRefused("That routine is no longer here.")
        if (fields.isEmpty()) throw AiRefused("It changes nothing.")
        fields.keys.firstOrNull { key -> this.fields.none { it.key == key } }?.let { throw AiRefused("It has a field PokéLife does not know.") }
        for (key in fields.keys) {
            if (key !in was) throw AiRefused("It does not say what the routine held before.")
            val same = when (key) {
                "name" -> was[key] == routine.title
                "days" -> was[key].orEmpty().let { if (it.isBlank()) emptySet() else parseDays(it) }.everyDayAsNone() == routine.days.everyDayAsNone()
                else -> was[key]?.takeIf { it.isNotBlank() }?.let { time(it) } == routine.time
            }
            if (!same) throw AiRefused("You changed it after the export.")
        }
        var next = routine
        if ("name" in fields) next = next.copy(title = name(fields["name"]?.trim().orEmpty(), except = id))
        if ("days" in fields) next = next.copy(days = fields["days"]?.takeIf { it.isNotBlank() }?.let { parseDays(it) }.orEmpty())
        if ("time" in fields) next = next.copy(time = fields["time"]?.takeIf { it.isNotBlank() }?.let { time(it) })
        return next
    }

    private fun Set<DayOfWeek>.everyDayAsNone(): Set<DayOfWeek> = if (size == 7) emptySet() else this

    private fun name(name: String, except: String? = null): String {
        if (name.isEmpty()) throw AiRefused("Name is needed.")
        // The same length the routine form takes.
        if (name.length > 60) throw AiRefused("Name is too long.")
        if (store().data.routines.any { it.id != except && !it.archived && it.title.equals(name, ignoreCase = true) }) {
            throw AiRefused("That routine is already there.")
        }
        return name
    }

    private fun time(text: String): LocalTime =
        runCatching { LocalTime.parse(text) }.getOrNull() ?: throw AiRefused("Time must look like 09:30.")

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
        val name = name(clean["name"] ?: throw AiRefused("Name is needed."))
        return Parsed(name, clean["days"]?.let { parseDays(it) }.orEmpty(), clean["time"]?.let { time(it) })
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
