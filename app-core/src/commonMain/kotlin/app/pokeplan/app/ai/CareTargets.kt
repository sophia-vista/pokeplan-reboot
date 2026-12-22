package app.pokeplan.app.ai

import app.pokeplan.app.care.CareStore
import app.pokeplan.care.Routine
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.put
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonArray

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

    override val edits: AiEdits = RoutineEdits()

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

    /** Routines a file may change: name, days and time, never steps, ticks or an archived one. */
    private inner class RoutineEdits : AiEdits {
        override val key = "routines"

        override fun export(): JsonArray = buildJsonArray {
            store().data.routines.filter { !it.archived }.forEach { r ->
                add(buildJsonObject {
                    put("id", r.id)
                    put("name", r.title)
                    // Left out means every day.
                    if (r.days.isNotEmpty() && r.days.size < 7) put("days", DayOfWeek.entries.filter { it in r.days }.joinToString(", ") { it.name.take(3).lowercase() })
                    r.time?.let { put("time", it.toString()) }
                })
            }
        }

        override fun propose(item: JsonObject): AiEdit {
            val (_, next, keys) = read(item)
            val detail = keys.joinToString(", ") { key ->
                "$key: " + when (key) {
                    "name" -> next.title
                    "days" -> daysText(next.days)
                    else -> next.time?.toString() ?: "none"
                }
            }
            return AiEdit(next.title, detail)
        }

        override fun apply(item: JsonObject): AiChange {
            val (before, next, _) = read(item)
            val detail = propose(item).detail
            val care = store()
            care.updateRoutine(next)
            val kept = care.data.routines.first { it.id == before.id }
            return AiChange(kept.title, AiOutcome.CHANGED, detail, undo = {
                // Ticked or edited since: it is the player's now.
                (care.data.routines.firstOrNull { it.id == kept.id } == kept).also { if (it) care.updateRoutine(before) }
            })
        }

        private fun values(of: JsonElement?): Map<String, String?> = (of as? JsonObject ?: throw AiRefused("It does not say what to change."))
            .mapValues { (_, v) -> if (v == JsonNull) null else (v as? JsonPrimitive)?.content ?: throw AiRefused("A value could not be read.") }

        private fun read(item: JsonObject): Change {
            val id = (item["id"] as? JsonPrimitive)?.content
            val routine = store().data.routines.firstOrNull { it.id == id && !it.archived } ?: throw AiRefused("That routine is no longer here.")
            val changes = values(item["fields"])
            val was = values(item["was"])
            if (changes.isEmpty()) throw AiRefused("It changes nothing.")
            if (changes.keys.any { key -> fields.none { it.key == key } }) throw AiRefused("It has a field PokéLife does not know.")
            for (key in changes.keys) {
                if (key !in was) throw AiRefused("It does not say what the routine held before.")
                val same = when (key) {
                    "name" -> was[key] == routine.title
                    "days" -> days(was[key]).everyDayAsNone() == routine.days.everyDayAsNone()
                    else -> was[key]?.takeIf { it.isNotBlank() }?.let { time(it) } == routine.time
                }
                if (!same) throw AiRefused("You changed it after the export.")
            }
            var next = routine
            if ("name" in changes) next = next.copy(title = name(changes["name"]?.trim().orEmpty(), except = routine.id))
            if ("days" in changes) next = next.copy(days = days(changes["days"]))
            if ("time" in changes) next = next.copy(time = changes["time"]?.takeIf { it.isNotBlank() }?.let { time(it) })
            return Change(routine, next, changes.keys)
        }

        private fun days(text: String?): Set<DayOfWeek> = text?.takeIf { it.isNotBlank() }?.let { parseDays(it) }.orEmpty()

        private fun Set<DayOfWeek>.everyDayAsNone(): Set<DayOfWeek> = if (size == 7) emptySet() else this
    }

    private data class Change(val before: Routine, val next: Routine, val keys: Set<String>)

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
