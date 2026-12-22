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

/** One item of an answer file before anything is written. [problem] says why it cannot be applied. */
data class AiProposal(
    val title: String,
    val to: String,
    val detail: String = "",
    val problem: String? = null,
    /** Money, health and marking done: left unticked until the player ticks them. */
    val sensitive: Boolean = false,
    /** The record to add, or null for a change. */
    val values: Map<String, String>? = null,
    /** The file's item, kept for a change so it is checked again when applied. */
    internal val change: JsonObject? = null,
    val asksDone: Boolean = false,
    /** An add that could not go as written, for the player to finish by hand. */
    val unfinished: Map<String, String>? = null,
) {
    val isAdd: Boolean get() = values != null
}

/** What happened to one applied item. */
data class AiChange(
    val title: String,
    val outcome: AiOutcome,
    val detail: String = "",
    /** PLAN, CARE and so on, for the group and its colour. */
    val module: String = "",
    /** Takes it back; false when the record was changed since. */
    val undo: (() -> Boolean)? = null,
)

/**
 * AI answer files (`FEATURES/AI_FORMAT.md`). The text is untrusted: [preview] writes nothing and [apply] does only what the
 * player ticked. It adds records and changes open tasks; it never deletes or sets a reward.
 */
object AiAnswers {
    const val MAX_CHARS = 200_000
    const val PLAN_TASK = "plan.task"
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

    /** What the file holds, item by item. A refused file is one item that says why. Writes nothing. */
    fun preview(store: GameStore, targets: List<AiTarget>, text: String): List<AiProposal> {
        if (text.length > MAX_CHARS) return refused("That file is too big.")
        val root = runCatching { Json.parseToJsonElement(body(text)) as JsonObject }.getOrNull() ?: return refused("That file could not be read.")
        if ((root["pokelife"] as? JsonPrimitive)?.content != "1") return refused("This version of PokéLife cannot read that file.")
        val items = root["items"] as? JsonArray ?: return refused("That file holds no items.")
        if (items.size > MAX_ITEMS) return refused("That file has more than $MAX_ITEMS items.")
        if (items.isEmpty()) return refused("That file holds no items.")
        return items.map { item -> one(store, targets, item) }
    }

    /** Adds or changes each of [chosen], checking again. [complete] marks a task done, the player's tick being the yes. */
    fun apply(store: GameStore, targets: List<AiTarget>, chosen: List<AiProposal>, complete: (String) -> Unit = { store.completeTask(it) }): List<AiChange> =
        chosen.filter { it.problem == null }.map { p ->
            val module = targets.firstOrNull { it.id == p.to }?.module.orEmpty()
            try {
                if (p.values != null) {
                    val target = targets.first { it.id == p.to }
                    target.check(p.values)
                    val added = target.add(p.values)
                    AiChange(added.title, AiOutcome.ADDED, added.detail, target.module, added.undo)
                } else if (p.to == PLAN_TASK) {
                    update(store, p.change!!, complete).copy(module = "PLAN")
                } else {
                    val target = targets.first { it.id == p.to } as AiEditable
                    val done = change(target, p.change!!, apply = true)
                    AiChange(done.title, AiOutcome.CHANGED, done.detail, target.module, done.undo)
                }
            } catch (e: AiRefused) {
                AiChange(p.title, AiOutcome.LEFT_OUT, e.why, module)
            } catch (e: Exception) {
                // No message from the exception: it can hold the record's own words.
                AiChange(p.title, AiOutcome.LEFT_OUT, "It could not be applied.", module)
            }
        }

    /** Open tasks the player may hand to an AI app, with the prompt. Lists are codes only: their names stay on the phone. */
    fun export(store: GameStore, about: String): String = buildJsonObject {
        put("pokelife", 1)
        put("about", about)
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

    /** What to paste into an AI app. Names of the player's own (accounts, people, lists) are not in it. */
    fun prompt(targets: List<AiTarget>): String = buildString {
        appendLine("When I ask you to add or change something in my PokéLife app, reply with one downloadable .json file and nothing else.")
        appendLine("If you cannot make a file, reply with only one code block. Otherwise chat normally.")
        appendLine("""{"pokelife":1,"items":[{"op":"add","to":"plan.task","fields":{"title":"Book the dentist","planned":"2027-01-04"}}]}""")
        appendLine("Dates are 2027-01-04, times 09:30, a date and time 2027-01-04T17:00. Work out words like Friday from today.")
        appendLine("At most $MAX_ITEMS items. You cannot delete. Never invent a value: leave optional fields out, and ask me if a needed one is missing.")
        appendLine("Kinds you can add (\"to\", then its fields; * is needed):")
        targets.forEach { t ->
            appendLine("- ${t.id}: " + t.fields.joinToString(", ") { it.key + (if (it.required) "*" else "") + (if (it.hint.isEmpty()) "" else " (${it.hint})") })
        }
        appendLine("For an account, category, person or list, write the name only if I told you it. Otherwise leave it out.")
        appendLine("To change a task from my export: {\"op\":\"update\",\"to\":\"plan.task\",\"id\":\"...\",\"was\":{exported values of the fields you change, null if none},\"fields\":{...}}.")
        appendLine("\"done\": true in the fields of such a change marks the task done.")
        targets.filterIsInstance<AiEditable>().forEach { t ->
            appendLine("A record from my ${t.exportKey} export changes the same way, with \"to\":\"${t.id}\".")
        }
    }.trim()

    private fun refused(why: String) = listOf(AiProposal("Nothing can be added", "", problem = why))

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

    private fun one(store: GameStore, targets: List<AiTarget>, element: JsonElement): AiProposal {
        var name = "An item"
        var to = ""
        var unfinished: Map<String, String>? = null
        return try {
            val item = element as? JsonObject ?: throw AiRefused("It is not an item.")
            val fields = item["fields"] as? JsonObject ?: throw AiRefused("It has no fields.")
            (string(fields["title"]) ?: string(fields["name"]))?.let { name = it.take(MAX_TITLE) }
            to = string(item["to"]).orEmpty()
            val target = targets.firstOrNull { it.id == to } ?: throw AiRefused("PokéLife cannot take \"${to.take(40)}\".")
            if (name == "An item") name = target.label
            val done = fields["done"]?.let { if (to != PLAN_TASK || bool(it) != true || string(item["op"]) != "update") throw AiRefused("Only a task you already have can be marked done.") else true } ?: false
            when (string(item["op"])) {
                "add" -> {
                    val values = fields.filterKeys { it != "done" }.filterValues { it != JsonNull }
                        .mapValues { (_, v) -> (v as? JsonPrimitive)?.content ?: throw AiRefused("A value could not be read.") }
                    unfinished = values.filterKeys { k -> target.fields.any { it.key == k } }
                    val clean = target.clean(values)
                    target.check(clean)
                    val detail = target.fields.mapNotNull { f ->
                        clean[f.key]?.takeIf { f.key != target.textField }?.let { v -> "${f.label}: " + (f.choices().firstOrNull { it.first == v }?.second ?: v).take(60) }
                    }.joinToString(", ")
                    AiProposal(name, to, detail, sensitive = target.sensitive, values = clean)
                }
                "update" -> {
                    if (to != PLAN_TASK) {
                        val editable = target as? AiEditable ?: throw AiRefused("That cannot be changed.")
                        val checked = change(editable, item, apply = false)
                        return AiProposal(checked.title, to, checked.detail, sensitive = editable.sensitive, change = item)
                    }
                    val (task, next) = proposed(store, item)
                    val detail = (fields.keys - "done").joinToString(", ") { "$it: ${show(current(next, it))}" }
                    AiProposal(task.title, to, listOfNotNull(detail.ifEmpty { null }, "mark done".takeIf { done }).joinToString(", "), sensitive = done, change = item, asksDone = done)
                }
                else -> throw AiRefused("Only add and update are possible.")
            }
        } catch (e: AiRefused) {
            AiProposal(name, to, problem = e.why, unfinished = unfinished)
        }
    }

    /** Records of [targets] the player may hand to an AI app, with the prompt. */
    fun exportRecords(targets: List<AiEditable>, about: String, today: String): String = buildJsonObject {
        put("pokelife", 1)
        put("about", about)
        put("today", today)
        targets.forEach { target ->
            put(target.exportKey, buildJsonArray {
                target.records().forEach { (id, fields) ->
                    add(buildJsonObject {
                        put("id", id)
                        fields.forEach { (key, value) -> if (value != null) put(key, value) }
                    })
                }
            })
        }
    }.toString()

    private fun change(target: AiEditable, item: JsonObject, apply: Boolean): AiAdded {
        fun values(of: JsonElement?): Map<String, String?> = (of as? JsonObject ?: throw AiRefused("It does not say what to change."))
            .mapValues { (_, v) -> if (v == JsonNull) null else (v as? JsonPrimitive)?.content ?: throw AiRefused("A value could not be read.") }
        val id = string(item["id"]) ?: throw AiRefused("It does not say which one.")
        val was = values(item["was"])
        val fields = values(item["fields"])
        return if (apply) target.change(id, was, fields) else target.checkChange(id, was, fields)
    }

    /** The task a change is for and what it would become, or [AiRefused] when it no longer matches the export. */
    private fun proposed(store: GameStore, item: JsonObject): Pair<Task, Task> {
        val id = string(item["id"])
        val task = store.data.tasks.firstOrNull { it.id == id && editable(it) } ?: throw AiRefused("That task is no longer open here.")
        val fields = item["fields"] as JsonObject
        (fields.keys - FIELDS.toSet() - "done").firstOrNull()?.let { throw AiRefused("Unknown field \"${it.take(40)}\".") }
        val was = item["was"] as? JsonObject
        for (f in fields.keys - "done") {
            val old = was?.get(f) ?: throw AiRefused("It does not say what \"$f\" was.")
            if (!same(old, current(task, f))) throw AiRefused("You changed it after the export.")
        }
        return task to changed(store, task, JsonObject(fields.filterKeys { it != "done" }))
    }

    private fun update(store: GameStore, item: JsonObject, complete: (String) -> Unit): AiChange {
        val (task, next) = proposed(store, item)
        val done = "done" in (item["fields"] as JsonObject)
        if (next != task) store.updateTask(next)
        if (done) {
            complete(task.id)
            // The completion has its own Undo window.
            return AiChange(next.title, AiOutcome.CHANGED, "Marked done", undo = { store.undoCompletion(task.id) })
        }
        return AiChange(next.title, AiOutcome.CHANGED, undo = {
            // A task the player touched since is theirs now.
            (store.data.tasks.firstOrNull { it.id == task.id } == next).also { if (it) store.restoreTaskStates(listOf(task)) }
        })
    }

    /** The PLAN task target: what an add, from a file or from shared text, can set. */
    fun planTask(store: GameStore): AiTarget = object : AiTarget {
        override val id = PLAN_TASK
        override val module = "PLAN"
        override val label = "Task"
        override val textField = "title"
        override val fields = listOf(
            AiField("title", "Task", required = true),
            AiField("planned", "Day", AiKind.DATE),
            AiField("time", "Time", AiKind.TIME, needs = "planned", hint = "needs planned"),
            AiField("list", "List", AiKind.CHOICE) { store.data.lists.filter { !it.archived }.map { it.id to it.name } },
            AiField("rank", "Rank", AiKind.CHOICE, hint = Rank.entries.joinToString(", ") { it.letter.toString() }) { Rank.entries.map { it.letter.toString() to it.letter.toString() } },
            AiField("notes", "Notes"),
            AiField("evening", "Evening", AiKind.CHOICE, needs = "planned", hint = "true or false, needs planned") { listOf("true" to "Yes", "false" to "No") },
            AiField("due", "Due", AiKind.DATETIME),
            AiField("estimateMinutes", "Minutes", AiKind.NUMBER, hint = "number"),
        )

        private fun wanted(values: Map<String, String>): Task {
            val blank = Task(id = "", title = "?", createdAtMillis = 0, reward = store.data.settings.defaultReward)
            val json = values.mapValues { (k, v) -> if (k == "evening") JsonPrimitive(v.toBoolean()) else JsonPrimitive(v) }
            if ("title" !in values) throw AiRefused("A new task needs a title.")
            val task = changed(store, blank, JsonObject(json))
            if (store.data.tasks.any { it.isOpen && it.title.equals(task.title, ignoreCase = true) && it.planned == task.planned }) {
                throw AiRefused("It is already in your list.")
            }
            return task
        }

        override fun check(values: Map<String, String>) { wanted(values) }

        override fun add(values: Map<String, String>): AiAdded {
            val w = wanted(values)
            val made = store.addTask(w.title, w.rank, w.planned, w.due, w.estimateMinutes, w.notes, w.listId, w.plannedTime, w.evening)
            return AiAdded(made.title, describe(made)) {
                (store.data.tasks.firstOrNull { it.id == made.id } == made).also { if (it) store.deleteTask(made.id) }
            }
        }
    }

    private fun changed(store: GameStore, task: Task, fields: JsonObject): Task {
        var t = task
        for ((f, v) in fields) {
            val none = v == JsonNull
            t = when (f) {
                "title" -> t.copy(title = string(v)?.trim()?.takeIf { it.isNotEmpty() && it.length <= MAX_TITLE } ?: throw AiRefused("The title is empty or too long."))
                "notes" -> t.copy(notes = if (none) "" else string(v)?.takeIf { it.length <= MAX_NOTES } ?: throw AiRefused("The notes are too long."))
                "rank" -> t.copy(rank = string(v)?.singleOrNull()?.let { Rank.fromLetter(it) } ?: throw AiRefused("The rank is not E, D, C, B or A."))
                "list" -> t.copy(listId = if (none) null else string(v)?.takeIf { id -> store.data.lists.any { it.id == id } } ?: throw AiRefused("That list is not on this phone."))
                "planned" -> t.copy(planned = if (none) null else read(v) { LocalDate.parse(it) })
                "time" -> t.copy(plannedTime = if (none) null else read(v) { LocalTime.parse(it) })
                "evening" -> t.copy(evening = !none && (bool(v) ?: throw AiRefused("evening is true or false.")))
                "due" -> t.copy(due = if (none) null else read(v) { LocalDateTime.parse(it) })
                "estimateMinutes" -> t.copy(estimateMinutes = if (none) null else (v as? JsonPrimitive)?.content?.toIntOrNull()?.takeIf { it > 0 } ?: throw AiRefused("estimateMinutes is a number above 0."))
                else -> t
            }
        }
        if (t.planned == null) {
            if (("time" in fields && t.plannedTime != null) || ("evening" in fields && t.evening)) throw AiRefused("A time or evening needs a planned day.")
            t = t.copy(plannedTime = null, evening = false)
        }
        return t
    }

    private fun string(v: JsonElement?): String? = (v as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun bool(v: JsonElement): Boolean? = (v as? JsonPrimitive)?.takeIf { !it.isString }?.content?.toBooleanStrictOrNull()

    private fun <T> read(v: JsonElement, parse: (String) -> T): T =
        string(v)?.let { s -> runCatching { parse(s) }.getOrNull() } ?: throw AiRefused("A date or time could not be read.")

    /** An empty note and none are the same thing, and so is evening left out of the export. */
    private fun same(was: JsonElement, now: JsonElement): Boolean =
        was == now || (now == JsonNull && string(was) == "") || (was == JsonNull && now == JsonPrimitive(false))

    private fun show(v: JsonElement): String = if (v == JsonNull) "none" else (v as JsonPrimitive).content.take(60)

    private fun describe(t: Task): String =
        listOfNotNull(t.planned?.toString(), t.plannedTime?.toString(), t.due?.let { "due $it" }, "rank ${t.rank.letter}").joinToString(", ")
}
