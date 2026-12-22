package app.pokeplan.app.ai

import app.pokeplan.app.GameStore
import app.pokeplan.plan.Rank
import app.pokeplan.plan.Task
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

enum class AiOutcome { ADDED, CHANGED, LEFT_OUT }

/** What happened to one item of an answer file. [before] and [after] are for Undo. */
data class AiChange(
    val title: String,
    val outcome: AiOutcome,
    val detail: String = "",
    val taskId: String? = null,
    val before: Task? = null,
    val after: Task? = null,
    /** The file asked to mark it done, which waits for the player's yes. */
    val asksDone: Boolean = false,
)

/**
 * AI answer files (`FEATURES/AI_FORMAT.md`), PLAN tasks only. The text is untrusted: it only adds or changes open tasks,
 * never deletes, completes or sets a reward.
 */
object AiAnswers {
    const val MAX_CHARS = 200_000
    const val MAX_ITEMS = 100
    private const val MAX_TITLE = 200
    private const val MAX_NOTES = 10_000
    private val FIELDS = listOf("title", "notes", "rank", "list", "planned", "time", "evening", "due", "estimateMinutes")

    /** True when [text] is meant to be an answer file, so it is not imported as a note or a new task. */
    fun looksLike(text: String): Boolean = body(text).let { it.startsWith("{") && "\"pokelife\"" in it }

    /** An AI app often wraps the JSON in a code block. */
    private fun body(text: String): String {
        val t = text.trim()
        return if (t.startsWith("```")) t.substringAfter('\n', "").substringBeforeLast("```").trim() else t
    }

    fun apply(store: GameStore, text: String): List<AiChange> {
        if (text.length > MAX_CHARS) return refused("That file is too big.")
        val root = runCatching { Json.parseToJsonElement(body(text)) as JsonObject }.getOrNull() ?: return refused("That file could not be read.")
        if ((root["pokelife"] as? JsonPrimitive)?.content != "1") return refused("This version of PokéLife cannot read that file.")
        val items = root["items"] as? JsonArray ?: return refused("That file holds no items.")
        if (items.size > MAX_ITEMS) return refused("That file has more than $MAX_ITEMS items.")
        if (items.isEmpty()) return refused("That file holds no items.")
        return items.map { item -> one(store, item) }
    }

    fun undo(store: GameStore, change: AiChange): Boolean {
        val id = change.taskId ?: return false
        // A task the player touched since is theirs now.
        if (store.data.tasks.firstOrNull { it.id == id } != change.after) return false
        val before = change.before
        if (before == null) store.deleteTask(id) else store.restoreTaskStates(listOf(before))
        return true
    }

    /** Open tasks the player may hand to an AI app, with the prompt. Lists are codes only: their names stay on the phone. */
    fun export(store: GameStore): String = buildJsonObject {
        put("pokelife", 1)
        put("about", PROMPT)
        put("today", store.today.toString())
        put("lists", buildJsonArray { store.data.lists.filter { !it.archived }.forEach { l -> add(buildJsonObject { put("code", l.id) }) } })
        put("tasks", buildJsonArray {
            store.data.tasks.filter { editable(it) }.forEach { t ->
                add(buildJsonObject {
                    put("id", t.id)
                    FIELDS.forEach { f -> current(t, f).takeIf { it != JsonNull }?.let { put(f, it) } }
                })
            }
        })
    }.toString()

    val PROMPT: String = """
        You are preparing changes for my PokéLife to-do list. Reply with one downloadable .json file and nothing else:
        {"pokelife":1,"items":[
        {"op":"add","to":"plan.task","fields":{"title":"Book the dentist","planned":"2027-01-04","time":"09:30"}},
        {"op":"update","to":"plan.task","id":"(id from my export)","was":{"planned":"2027-01-05"},"fields":{"planned":"2027-01-08"}}
        ]}
        Fields: title, notes, rank (E, D, C, B or A), list (a code from my export), planned (date), time (needs planned),
        evening (true or false), due (date and time, like 2027-01-04T17:00), estimateMinutes, done (true).
        To change a task, use its id and put in "was" the exported value of every field you change (null if it had none).
        You cannot delete. At most $MAX_ITEMS items.
    """.trimIndent()

    private fun refused(why: String) = listOf(AiChange("Nothing was changed", AiOutcome.LEFT_OUT, why))

    private fun editable(t: Task) = t.isOpen && t.link == null && !t.tutorial

    private fun text(v: String?) = if (v == null) JsonNull else JsonPrimitive(v)

    private fun current(t: Task, field: String): JsonElement = when (field) {
        "title" -> JsonPrimitive(t.title)
        "notes" -> text(t.notes.ifEmpty { null })
        "rank" -> JsonPrimitive(t.rank.letter.toString())
        "list" -> text(t.listId)
        "planned" -> text(t.planned?.toString())
        "time" -> text(t.plannedTime?.toString())
        "evening" -> JsonPrimitive(t.evening)
        "due" -> text(t.due?.toString())
        "estimateMinutes" -> t.estimateMinutes?.let { JsonPrimitive(it) } ?: JsonNull
        else -> JsonNull
    }

    private class Bad(val why: String) : Exception()

    private fun one(store: GameStore, element: JsonElement): AiChange {
        var name = "An item"
        return try {
            val item = element as? JsonObject ?: throw Bad("It is not an item.")
            val fields = item["fields"] as? JsonObject ?: throw Bad("It has no fields.")
            (fields["title"] as? JsonPrimitive)?.takeIf { it.isString }?.let { name = it.content.take(MAX_TITLE) }
            val to = string(item["to"])
            if (to != "plan.task") throw Bad("PokéLife cannot take \"${to.orEmpty().take(40)}\" yet.")
            (fields.keys - FIELDS.toSet() - "done").firstOrNull()?.let { throw Bad("Unknown field \"${it.take(40)}\".") }
            val done = fields["done"]?.let { if (bool(it) != true) throw Bad("done can only be true.") else true } ?: false
            when (string(item["op"])) {
                "add" -> add(store, fields, done)
                "update" -> {
                    val id = string(item["id"])
                    val task = store.data.tasks.firstOrNull { it.id == id && editable(it) } ?: throw Bad("That task is no longer open here.")
                    name = task.title
                    update(store, task, fields, item["was"] as? JsonObject, done)
                }
                else -> throw Bad("Only add and update are possible.")
            }
        } catch (e: Bad) {
            AiChange(name, AiOutcome.LEFT_OUT, e.why)
        }
    }

    private fun add(store: GameStore, fields: JsonObject, done: Boolean): AiChange {
        val blank = Task(id = "", title = "?", createdAtMillis = 0, reward = store.data.settings.defaultReward)
        if ("title" !in fields) throw Bad("A new task needs a title.")
        val wanted = changed(store, blank, fields)
        if (store.data.tasks.any { it.isOpen && it.title.equals(wanted.title, ignoreCase = true) && it.planned == wanted.planned }) {
            throw Bad("It is already in your list.")
        }
        val made = store.addTask(
            wanted.title, wanted.rank, wanted.planned, wanted.due, wanted.estimateMinutes, wanted.notes, wanted.listId,
            wanted.plannedTime, wanted.evening,
        )
        return AiChange(made.title, AiOutcome.ADDED, describe(made), made.id, null, made, done)
    }

    private fun update(store: GameStore, task: Task, fields: JsonObject, was: JsonObject?, done: Boolean): AiChange {
        val names = fields.keys - "done"
        for (f in names) {
            val old = was?.get(f) ?: throw Bad("It does not say what \"$f\" was.")
            if (!same(old, current(task, f))) throw Bad("You changed it after the export.")
        }
        val next = changed(store, task, fields)
        if (next != task) store.updateTask(next)
        val detail = names.joinToString(", ") { "$it: ${show(current(next, it))}" }
        return AiChange(next.title, AiOutcome.CHANGED, detail, next.id, task, next, done)
    }

    private fun changed(store: GameStore, task: Task, fields: JsonObject): Task {
        var t = task
        for ((f, v) in fields) {
            val none = v == JsonNull
            t = when (f) {
                "title" -> t.copy(title = string(v)?.trim()?.takeIf { it.isNotEmpty() && it.length <= MAX_TITLE } ?: throw Bad("The title is empty or too long."))
                "notes" -> t.copy(notes = if (none) "" else string(v)?.takeIf { it.length <= MAX_NOTES } ?: throw Bad("The notes are too long."))
                "rank" -> t.copy(rank = string(v)?.singleOrNull()?.let { Rank.fromLetter(it) } ?: throw Bad("The rank is not E, D, C, B or A."))
                "list" -> t.copy(listId = if (none) null else string(v)?.takeIf { id -> store.data.lists.any { it.id == id } } ?: throw Bad("That list is not on this phone."))
                "planned" -> t.copy(planned = if (none) null else read(v) { LocalDate.parse(it) })
                "time" -> t.copy(plannedTime = if (none) null else read(v) { LocalTime.parse(it) })
                "evening" -> t.copy(evening = !none && (bool(v) ?: throw Bad("evening is true or false.")))
                "due" -> t.copy(due = if (none) null else read(v) { LocalDateTime.parse(it) })
                "estimateMinutes" -> t.copy(estimateMinutes = if (none) null else (v as? JsonPrimitive)?.content?.toIntOrNull()?.takeIf { it > 0 } ?: throw Bad("estimateMinutes is a number above 0."))
                else -> t
            }
        }
        if (t.planned == null) {
            if (("time" in fields && t.plannedTime != null) || ("evening" in fields && t.evening)) throw Bad("A time or evening needs a planned day.")
            t = t.copy(plannedTime = null, evening = false)
        }
        return t
    }

    private fun string(v: JsonElement?): String? = (v as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun bool(v: JsonElement): Boolean? = (v as? JsonPrimitive)?.takeIf { !it.isString }?.content?.toBooleanStrictOrNull()

    private fun <T> read(v: JsonElement, parse: (String) -> T): T =
        string(v)?.let { s -> runCatching { parse(s) }.getOrNull() } ?: throw Bad("A date or time could not be read.")

    /** An empty note and none are the same thing, and so is evening left out of the export. */
    private fun same(was: JsonElement, now: JsonElement): Boolean =
        was == now || (now == JsonNull && string(was) == "") || (was == JsonNull && now == JsonPrimitive(false))

    private fun show(v: JsonElement): String = if (v == JsonNull) "none" else (v as JsonPrimitive).content.take(60)

    private fun describe(t: Task): String =
        listOfNotNull(t.planned?.toString(), t.plannedTime?.toString(), t.due?.let { "due $it" }, "rank ${t.rank.letter}").joinToString(", ")
}
