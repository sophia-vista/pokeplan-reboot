package app.pokeplan.app.ai

import app.pokeplan.app.GameStore
import app.pokeplan.plan.PlanCalendar
import app.pokeplan.plan.PlanEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import app.pokeplan.app.plan.addAllDayEvent
import app.pokeplan.app.plan.addEvent
import app.pokeplan.app.plan.applyEventChanges
import app.pokeplan.app.plan.deleteEvent
import app.pokeplan.app.plan.setEventDetails

fun planTargets(store: GameStore): List<AiTarget> = listOf(AiAnswers.planTask(store), PlanEventTarget(store))

private const val TITLE_MAX = 200

private class PlanEventTarget(private val store: GameStore) : AiTarget {
    override val id = "plan.event"
    override val module = "PLAN"
    override val label = "Event"
    override val textField = "title"
    override val fields = listOf(
        AiField("title", "Event", required = true),
        AiField("date", "Day", AiKind.DATE, required = true),
        AiField("time", "Time", AiKind.TIME, hint = "left out for all day"),
        AiField("minutes", "Minutes", AiKind.NUMBER, needs = "time", hint = "needs time"),
        AiField("lastDate", "Last day", AiKind.DATE, hint = "all day events only"),
        AiField("place", "Place"),
        AiField("notes", "Notes"),
    )

    override val edits: AiEdits = EventEdits()

    private fun shaped(base: PlanEvent, values: Map<String, String?>): PlanEvent {
        fun given(key: String, now: String?) = if (key in values) values[key] else now
        val title = given("title", base.title)?.trim().orEmpty()
        if (title.isEmpty() || title.length > TITLE_MAX) throw AiRefused("The title is empty or too long.")
        val day = date(given("date", base.day.toString()) ?: throw AiRefused("An event needs a day."))
        val time = given("time", base.start.toString().takeUnless { base.allDay })?.let(::time)
        val place = given("place", base.location).orEmpty()
        val notes = given("notes", base.description).orEmpty()
        if (place.length > PlanEvent.MAX_TEXT || notes.length > PlanEvent.MAX_TEXT) throw AiRefused("The place or notes are too long.")
        val named = base.copy(title = title, day = day, location = place, description = notes)
        if (time == null) {
            if (values["minutes"] != null) throw AiRefused("Minutes need a time.")
            val last = given("lastDate", base.lastDay?.toString()?.takeIf { "date" !in values })?.let(::date)
            if (last != null && last < day) throw AiRefused("It ends before it starts.")
            return named.copy(allDay = true, lastDay = last?.takeIf { it > day }, start = LocalTime(0, 0))
        }
        if (values["lastDate"] != null) throw AiRefused("Only an all day event has a last day.")
        val minutes = given("minutes", base.minutes.toString().takeUnless { base.allDay })
            ?.let { it.toIntOrNull()?.takeIf { n -> n in 1..24 * 60 } ?: throw AiRefused("Minutes is a number above 0.") }
            ?: PlanEvent.DEFAULT_MINUTES
        return named.copy(allDay = false, lastDay = null, start = time, minutes = minutes)
    }

    private fun blank(values: Map<String, String>) =
        shaped(PlanCalendar.allDay("", values.getValue("title"), date(values.getValue("date")), date(values.getValue("date")), null, null), values)

    private fun added(values: Map<String, String>): PlanEvent {
        val event = blank(values)
        if (store.data.events.any { it.title.equals(event.title, ignoreCase = true) && it.day == event.day && it.allDay == event.allDay && it.start == event.start }) {
            throw AiRefused("It is already in your calendar.")
        }
        return event
    }

    override fun check(values: Map<String, String>) { added(values) }

    override fun add(values: Map<String, String>): AiAdded {
        val w = added(values)
        val id = if (w.allDay) store.addAllDayEvent(w.title, w.day, w.lastDay ?: w.day).id else store.addEvent(w.title, w.day, w.start, w.minutes).id
        if (w.location.isNotEmpty() || w.description.isNotEmpty()) store.setEventDetails(id, w.description, w.location, null)
        val made = store.data.events.first { it.id == id }
        return AiAdded(made.title, describe(made)) {
            (store.data.events.firstOrNull { it.id == id } == made).also { if (it) store.deleteEvent(id) }
        }
    }

    private fun describe(e: PlanEvent) =
        listOfNotNull(e.day.toString(), e.lastDay?.let { "to $it" }, if (e.allDay) "all day" else e.start.toString(), e.location.ifEmpty { null }).joinToString(", ")

    private fun date(text: String): LocalDate = runCatching { LocalDate.parse(text) }.getOrNull() ?: throw AiRefused("A date or time could not be read.")

    private fun time(text: String): LocalTime = runCatching { LocalTime.parse(text) }.getOrNull() ?: throw AiRefused("A date or time could not be read.")

    private fun current(e: PlanEvent, field: String): String? = when (field) {
        "title" -> e.title
        "date" -> e.day.toString()
        "time" -> e.start.toString().takeUnless { e.allDay }
        "minutes" -> e.minutes.toString().takeUnless { e.allDay }
        "lastDate" -> e.lastDay?.toString().takeIf { e.allDay }
        "place" -> e.location.ifEmpty { null }
        "notes" -> e.description.ifEmpty { null }
        else -> null
    }

    private inner class EventEdits : AiEdits {
        override val key = "events"

        private fun editable(e: PlanEvent) = e.repeat == null && e.endDay >= store.today

        override fun export(): JsonArray = buildJsonArray {
            store.data.events.filter(::editable).forEach { e ->
                add(buildJsonObject {
                    put("id", e.id)
                    fields.forEach { f -> current(e, f.key)?.let { put(f.key, it) } }
                })
            }
        }

        override fun propose(item: JsonObject): AiEdit {
            val (_, next, keys) = read(item)
            return AiEdit(next.title, keys.joinToString(", ") { "$it: ${current(next, it)?.take(60) ?: "none"}" })
        }

        override fun apply(item: JsonObject): AiChange {
            val (before, next, _) = read(item)
            val detail = propose(item).detail
            if (next != before) store.applyEventChanges(listOf(before to next), emptyList())
            val kept = store.data.events.first { it.id == before.id }
            return AiChange(kept.title, AiOutcome.CHANGED, detail, undo = {
                (store.data.events.firstOrNull { it.id == kept.id } == kept).also { if (it) store.applyEventChanges(listOf(kept to before), emptyList()) }
            })
        }

        private fun values(of: JsonElement?): Map<String, String?> = (of as? JsonObject ?: throw AiRefused("It does not say what to change."))
            .mapValues { (_, v) -> if (v == JsonNull) null else (v as? JsonPrimitive)?.content ?: throw AiRefused("A value could not be read.") }

        private fun read(item: JsonObject): Triple<PlanEvent, PlanEvent, Set<String>> {
            val id = (item["id"] as? JsonPrimitive)?.content
            val event = store.data.events.firstOrNull { it.id == id && editable(it) } ?: throw AiRefused("That event is no longer here.")
            val changes = values(item["fields"])
            val was = values(item["was"])
            if (changes.isEmpty()) throw AiRefused("It changes nothing.")
            if (changes.keys.any { key -> fields.none { it.key == key } }) throw AiRefused("It has a field PokéLife does not know.")
            for (key in changes.keys) {
                if (key !in was) throw AiRefused("It does not say what \"$key\" was.")
                if (was[key].orEmpty() != current(event, key).orEmpty()) throw AiRefused("You changed it after the export.")
            }
            return Triple(event, shaped(event, changes), changes.keys)
        }
    }
}
