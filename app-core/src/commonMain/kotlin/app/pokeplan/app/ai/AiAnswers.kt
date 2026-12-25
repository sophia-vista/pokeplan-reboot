package app.pokeplan.app.ai

import app.pokeplan.kit.DatePattern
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
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.completeTask
import app.pokeplan.app.plan.deleteTask
import app.pokeplan.app.plan.restoreTaskStates
import app.pokeplan.app.plan.undoCompletion
import app.pokeplan.app.plan.updateTask

enum class AiOutcome { ADDED, CHANGED, LEFT_OUT }

data class AiProposal(
    val title: String,
    val to: String,
    val detail: String = "",
    val problem: String? = null,
    val sensitive: Boolean = false,
    val values: Map<String, String>? = null,
    internal val change: JsonObject? = null,
    val asksDone: Boolean = false,
    val unfinished: Map<String, String>? = null,
    val warning: String? = null,
) {
    val isAdd: Boolean get() = values != null
}

data class AiChange(
    val title: String,
    val outcome: AiOutcome,
    val detail: String = "",
    val module: String = "",
    val undo: (() -> Boolean)? = null,
)

object AiAnswers {
    const val MAX_CHARS = 200_000
    const val PLAN_TASK = "plan.task"
    const val MAX_ITEMS = 100
    private const val MAX_TITLE = 200
    private const val MAX_NOTES = 10_000
    private val FIELDS = listOf("title", "notes", "rank", "list", "planned", "time", "evening", "due", "estimateMinutes")

    fun looksLike(text: String): Boolean = body(text).let { it.startsWith("{") && "\"pokelife\"" in it }

    private fun body(text: String): String {
        val t = text.trim()
        return if (t.startsWith("```")) t.substringAfter('\n', "").substringBeforeLast("```").trim() else t
    }

    fun preview(store: GameStore, targets: List<AiTarget>, text: String): List<AiProposal> {
        if (text.length > MAX_CHARS) return refused("That file is too big.")
        val root = runCatching { Json.parseToJsonElement(body(text)) as JsonObject }.getOrNull() ?: return refused("That file could not be read.")
        if ((root["pokelife"] as? JsonPrimitive)?.content != "1") return refused("This version of PokéLife cannot read that file.")
        val items = root["items"] as? JsonArray ?: return refused("That file holds no items.")
        if (items.size > MAX_ITEMS) return refused("That file has more than $MAX_ITEMS items.")
        if (items.isEmpty()) return refused("That file holds no items.")
        return warned(targets, items.map { item -> one(store, targets, item) })
    }

    fun warned(targets: List<AiTarget>, proposals: List<AiProposal>): List<AiProposal> {
        val earlier = mutableSetOf<AiMark>()
        return proposals.map { p ->
            val target = targets.firstOrNull { it.id == p.to }
            val values = p.values
            if (target == null || values == null || p.problem != null) return@map p
            val marks = runCatching { target.marks(values) }.getOrDefault(emptySet())
            val warning = target.recorded(marks) ?: "This may be a double of another item in this file.".takeIf { marks.any { it in earlier } }
            earlier += marks
            p.copy(warning = warning)
        }
    }

    fun apply(store: GameStore, targets: List<AiTarget>, chosen: List<AiProposal>, complete: (String) -> Unit = { store.completeTask(it) }): List<AiChange> =
        store.oneImport { chosen.filter { it.problem == null }.sortedBy { p -> targets.any { it.id == p.to && it.addedLast } }.map { p ->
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
                    val target = targets.first { it.id == p.to }
                    target.edits!!.apply(p.change!!).copy(module = target.module)
                }
            } catch (e: AiRefused) {
                AiChange(p.title, AiOutcome.LEFT_OUT, e.why, module)
            } catch (e: Exception) {
                AiChange(p.title, AiOutcome.LEFT_OUT, "It could not be applied.", module)
            }
        } }

    fun export(store: GameStore, about: String, tasks: Boolean = true, others: List<AiEdits> = emptyList()): String = buildJsonObject {
        put("pokelife", 1)
        put("about", about)
        put("today", store.today.toString())
        put("lists", buildJsonArray { store.data.lists.filter { !it.archived }.forEach { l -> add(buildJsonObject { put("code", l.id) }) } })
        put("tasks", buildJsonArray {
            store.data.tasks.filter { tasks && editable(it) }.forEach { t ->
                add(buildJsonObject {
                    put("id", t.id)
                    FIELDS.forEach { f -> current(t, f).takeIf { it != JsonNull }?.let { put(f, it) } }
                })
            }
        })
        others.forEach { put(it.key, it.export()) }
    }.toString()

    fun prompt(targets: List<AiTarget>, names: AiNames.Mode = AiNames.Mode.NONE): String = buildString {
        appendLine("When I ask you to add or change something in my PokéLife app, reply with one downloadable .json file and nothing else.")
        appendLine("If you cannot make a file, reply with only one code block. Otherwise chat normally.")
        val plan = targets.any { it.id == PLAN_TASK }
        if (plan) {
            appendLine("""{"pokelife":1,"items":[{"op":"add","to":"plan.task","fields":{"title":"Book the dentist","planned":"2027-01-04"}}]}""")
        } else {
            appendLine("""{"pokelife":1,"items":[{"op":"add","to":"${targets.firstOrNull()?.id.orEmpty()}","fields":{}}]}""")
        }
        appendLine("Dates are 2027-01-04, times 09:30, a date and time 2027-01-04T17:00. Work out words like Friday from today.")
        appendLine("At most $MAX_ITEMS items. You cannot delete. Never invent a value: leave optional fields out, and ask me if a needed one is missing.")
        appendLine("Kinds you can add (\"to\", then its fields; * is needed):")
        targets.forEach { t ->
            appendLine("- ${t.id}: " + t.fields.joinToString(", ") { it.key + (if (it.required) "*" else "") + (if (it.hint.isEmpty()) "" else " (${it.hint})") })
        }
        appendLine("For an account, category, person or list, write the name only if I told you it. Otherwise leave it out.")
        val listing = AiNames.listing(targets, names)
        if (listing.lines.isNotEmpty()) {
            appendLine("My names. Write them exactly as listed:")
            listing.lines.forEach { appendLine(it) }
            if (names == AiNames.Mode.MASKED) appendLine("Stars hide letters. When I say a name that fits one, write it with the stars as listed.")
        }
        if (plan) appendLine("To change a task from my export: {\"op\":\"update\",\"to\":\"plan.task\",\"id\":\"...\",\"was\":{exported values of the fields you change, null if none},\"fields\":{...}}.")
        if (plan || targets.any { it.edits != null }) appendLine("\"done\": true in the fields of such a change marks it done.")
        if (targets.any { it.id == "plan.event" && it.edits != null }) {
            appendLine("An event in my export under events changes the same way, with \"to\":\"plan.event\".")
        }
        if (targets.any { it.id == "care.routine" && it.edits != null }) {
            appendLine("A routine in my export under routines changes the same way, with \"to\":\"care.routine\": name, days and time only.")
        }
        if (targets.any { it.id == "base.shopping" && it.edits != null }) {
            appendLine("A shopping line in my export under shopping changes the same way, with \"to\":\"base.shopping\": name only.")
        }
        if (targets.any { it.id == "base.chore" && it.edits != null }) {
            appendLine("A chore in my export under chores changes the same way, with \"to\":\"base.chore\": name, day and repeat only.")
        }
        if (targets.any { it.id == "link.followup" && it.edits != null }) {
            appendLine("A to do in my export under linkTodos changes the same way, with \"to\":\"link.followup\": title, day and done only.")
            appendLine("A code in braces, such as {a1}, stands for a person. Keep it as it is.")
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
            val done = fields["done"]?.let { if ((to != PLAN_TASK && target.edits == null) || bool(it) != true || string(item["op"]) != "update") throw AiRefused("Only a task you already have can be marked done.") else true } ?: false
            when (string(item["op"])) {
                "add" -> {
                    val values = fields.filterKeys { it != "done" }.filterValues { it != JsonNull }
                        .mapValues { (_, v) -> (v as? JsonPrimitive)?.content ?: throw AiRefused("A value could not be read.") }
                    unfinished = values.filterKeys { k -> target.fields.any { it.key == k } }
                    val clean = target.clean(values, store.today, DatePattern.monthFirst(DatePattern.resolve(store.data.settings.dateFormat)))
                    target.check(clean)
                    target.textField?.let { clean[it] }?.let { name = it.take(MAX_TITLE) }
                    val detail = target.fields.mapNotNull { f ->
                        clean[f.key]?.takeIf { f.key != target.textField }?.let { v -> "${f.label}: " + (f.choices().firstOrNull { it.first == v }?.second ?: v).replace('\n', ' ').take(60) }
                    }.joinToString(", ")
                    AiProposal(name, to, detail, sensitive = target.sensitive, values = clean)
                }
                "update" -> {
                    if (to != PLAN_TASK) {
                        val edit = (target.edits ?: throw AiRefused("Only a task, event, routine, chore, shopping line or Link to do can be changed.")).propose(item)
                        return AiProposal(edit.title, to, edit.detail, sensitive = done, change = item, asksDone = done)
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
            return AiChange(next.title, AiOutcome.CHANGED, "Marked done", undo = { store.undoCompletion(task.id) })
        }
        return AiChange(next.title, AiOutcome.CHANGED, undo = {
            (store.data.tasks.firstOrNull { it.id == task.id } == next).also { if (it) store.restoreTaskStates(listOf(task)) }
        })
    }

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

    private fun same(was: JsonElement, now: JsonElement): Boolean =
        was == now || (now == JsonNull && string(was) == "") || (was == JsonNull && now == JsonPrimitive(false))

    private fun show(v: JsonElement): String = if (v == JsonNull) "none" else (v as JsonPrimitive).content.take(60)

    private fun describe(t: Task): String =
        listOfNotNull(t.planned?.toString(), t.plannedTime?.toString(), t.due?.let { "due $it" }, "rank ${t.rank.letter}").joinToString(", ")
}
