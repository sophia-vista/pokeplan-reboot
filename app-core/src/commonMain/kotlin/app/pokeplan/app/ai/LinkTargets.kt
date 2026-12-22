package app.pokeplan.app.ai

import kotlinx.serialization.json.put
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.add
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonArray
import app.pokeplan.link.FollowUpStatus
import app.pokeplan.app.link.LinkStore
import app.pokeplan.kit.Check
import app.pokeplan.link.DateKind
import app.pokeplan.link.FollowUp
import app.pokeplan.link.ImportantDate
import app.pokeplan.link.LinkRules
import app.pokeplan.link.Memory
import app.pokeplan.link.PartialDate
import kotlinx.datetime.LocalDate

/** What shared text or an AI file can add to Link: a memory, a date and a follow-up (`FEATURES/AI_FORMAT.md`). */
fun linkTargets(store: () -> LinkStore): List<AiTarget> = listOf(MemoryTarget(store), DateTarget(store), FollowUpTarget(store))

private fun personField(store: () -> LinkStore) = AiField("person", "Person", AiKind.CHOICE, choices = {
    store().data.people.filter { !it.archived }.map { it.id to it.name }
})

private fun day(value: String?): LocalDate? = value?.let {
    try {
        LocalDate.parse(it)
    } catch (_: IllegalArgumentException) {
        throw AiRefused("Write the date as year-month-day.")
    }
}

private fun require(check: Check) {
    if (check is Check.Refused) throw AiRefused(check.reason)
}

private fun same(a: String, b: String) = a.trim().equals(b.trim(), ignoreCase = true)

private class MemoryTarget(private val store: () -> LinkStore) : AiTarget {
    override val id = "link.memory"
    override val module = "LINK"
    override val label = "Memory"
    override val textField = "title"
    override val fields = listOf(
        AiField("title", "Title", required = true),
        AiField("text", "Text"),
        AiField("date", "Date", AiKind.DATE),
        personField(store),
    )

    private fun parse(values: Map<String, String>): Memory {
        val v = clean(values)
        val date = day(v["date"])?.let { PartialDate(it.year, it.monthNumber, it.dayOfMonth) } ?: PartialDate()
        val m = Memory("", v.getValue("title"), v["text"].orEmpty(), date, personIds = listOfNotNull(v["person"]))
        require(LinkRules.checkMemory(m))
        if (store().data.memories.any { same(it.title, m.title) && it.date == m.date }) throw AiRefused("That memory is already there.")
        return m
    }

    override fun check(values: Map<String, String>) {
        parse(values)
    }

    override fun add(values: Map<String, String>): AiAdded {
        val m = parse(values)
        val link = store()
        // The same save the memory form uses, so a new memory pays as one typed by hand.
        val out = link.saveMemory(null, m.title, m.date, m.note, personIds = m.personIds)
        val made = out.record ?: throw AiRefused(out.refused ?: "That memory was not saved.")
        return AiAdded(made.title, undo = {
            val s = store()
            val untouched = s.data.memories.any { it == made } && s.photosOf(made.id).isEmpty()
            if (untouched) s.deleteMemory(made.id)
            untouched
        })
    }
}

private class DateTarget(private val store: () -> LinkStore) : AiTarget {
    override val id = "link.date"
    override val module = "LINK"
    override val label = "Date"
    override val textField = "title"
    override val fields = listOf(
        AiField("title", "Title", required = true),
        AiField("date", "Date", AiKind.DATE, required = true),
        personField(store),
    )

    private fun parse(values: Map<String, String>): ImportantDate {
        val v = clean(values)
        val on = day(v["date"]) ?: throw AiRefused("Date is needed.")
        val d = ImportantDate("", DateKind.CUSTOM, v.getValue("title"), on.monthNumber, on.dayOfMonth, on.year, personId = v["person"])
        require(LinkRules.checkDate(d))
        val there = store().data.dates.any { same(it.title, d.title) && it.month == d.month && it.day == d.day && it.personId == d.personId }
        if (there) throw AiRefused("That date is already there.")
        return d
    }

    override fun check(values: Map<String, String>) {
        parse(values)
    }

    override fun add(values: Map<String, String>): AiAdded {
        val d = parse(values)
        val out = store().addDate(d.kind, d.title, d.month, d.day, d.year, d.annual, d.personId)
        val made = out.record ?: throw AiRefused(out.refused ?: "That date was not saved.")
        return AiAdded(made.title, undo = {
            val s = store()
            val untouched = s.data.dates.any { it == made }
            if (untouched) s.deleteDate(made.id)
            untouched
        })
    }
}

private class FollowUpTarget(private val store: () -> LinkStore) : AiTarget {
    override val id = "link.followup"
    override val module = "LINK"
    override val label = "To do"
    override val textField = "title"
    override val fields = listOf(
        AiField("title", "Title", required = true),
        AiField("day", "Day", AiKind.DATE),
        personField(store),
    )

    override val edits: AiEdits = FollowUpEdits(store)

    private fun parse(values: Map<String, String>): FollowUp {
        val v = clean(values)
        val f = FollowUp("", v.getValue("title"), v["person"], day(v["day"]))
        require(LinkRules.checkFollowUp(f))
        // Only an open one counts: the same thing may be followed up again once the last one is done.
        val there = store().openFollowUps().any { same(it.title, f.title) && it.due == f.due && it.personId == f.personId }
        if (there) throw AiRefused("That to do is already there.")
        return f
    }

    override fun check(values: Map<String, String>) {
        parse(values)
    }

    override fun add(values: Map<String, String>): AiAdded {
        val f = parse(values)
        val out = store().addFollowUp(f.title, f.personId, f.due)
        val made = out.record ?: throw AiRefused(out.refused ?: "That to do was not saved.")
        return AiAdded(made.title, undo = {
            val s = store()
            val untouched = s.data.followUps.any { it == made } && s.planTask(made.id) == null
            if (untouched) s.deleteFollowUp(made.id)
            untouched
        })
    }
}

/** Open to dos an AI file may change: title, day and done (REP-236). One that became a PLAN task is PLAN's to change. */
private class FollowUpEdits(private val store: () -> LinkStore) : AiEdits {
    override val key = "linkTodos"

    private fun editable(): List<FollowUp> = store().let { s -> s.data.followUps.filter { it.status == FollowUpStatus.OPEN && s.planTask(it.id) == null } }

    /** [text] with every person's name, preferred name and first name replaced by their code. */
    private fun coded(text: String): String {
        val names = store().data.people.flatMap { p ->
            listOf(p.name, p.preferred, p.name.substringBefore(' '), p.preferred.substringBefore(' ')).map { it.trim() to p.id }
        }.filter { it.first.length >= 2 }.distinctBy { it.first.lowercase() }.sortedByDescending { it.first.length }
        return names.fold(text) { acc, (name, id) ->
            acc.replace(Regex("(?<![\\p{L}\\p{N}{])" + Regex.escape(name) + "(?![\\p{L}\\p{N}}])", RegexOption.IGNORE_CASE)) { "{$id}" }
        }
    }

    private fun named(text: String): String {
        val people = store().data.people.associateBy { it.id }
        return Regex("\\{([^{}]*)\\}").replace(text) { m ->
            val p = people[m.groupValues[1]] ?: throw AiRefused("It names a person PokéLife does not know.")
            LinkRules.displayName(p).substringBefore(' ')
        }
    }

    override fun export(): JsonArray = buildJsonArray {
        editable().forEach { f ->
            add(buildJsonObject {
                put("id", f.id)
                put("title", coded(f.title))
                f.due?.let { put("day", it.toString()) }
                f.personId?.let { put("person", "{$it}") }
            })
        }
    }

    private class Change(val old: FollowUp, val next: FollowUp, val done: Boolean)

    private fun read(item: JsonObject): Change {
        val id = text(item["id"])
        val old = editable().firstOrNull { it.id == id } ?: throw AiRefused("That to do is no longer open here.")
        val fields = item["fields"] as? JsonObject ?: throw AiRefused("It has no fields.")
        if (fields.keys.any { it !in setOf("title", "day", "done") }) throw AiRefused("Only the title, the day and done can change.")
        val was = item["was"] as? JsonObject
        var next = old
        if ("title" in fields) {
            if (text(was?.get("title")) != coded(old.title)) throw AiRefused("You changed it after the export.")
            next = next.copy(title = named(text(fields["title"]) ?: throw AiRefused("The title is empty.")).trim())
        }
        if ("day" in fields) {
            val before = was?.get("day") ?: throw AiRefused("It does not say what \"day\" was.")
            if (text(before)?.ifEmpty { null } != old.due?.toString()) throw AiRefused("You changed it after the export.")
            val value = fields.getValue("day")
            next = next.copy(due = if (value == JsonNull) null else day(text(value) ?: throw AiRefused("A date could not be read.")))
        }
        require(LinkRules.checkFollowUp(next))
        return Change(old, next, "done" in fields)
    }

    private fun text(v: JsonElement?): String? = (v as? JsonPrimitive)?.takeIf { it.isString }?.content

    override fun propose(item: JsonObject): AiEdit {
        val c = read(item)
        val who = store().data.people.firstOrNull { it.id == c.old.personId }?.let { LinkRules.displayName(it) }
        val detail = listOfNotNull(
            who,
            "Title: ${c.next.title.take(60)}".takeIf { c.next.title != c.old.title },
            "Day ${c.old.due ?: "none"} to ${c.next.due ?: "none"}".takeIf { c.next.due != c.old.due },
            "Mark as done".takeIf { c.done },
        ).joinToString(". ")
        return AiEdit(c.old.title, detail)
    }

    override fun apply(item: JsonObject): AiChange {
        val c = read(item)
        val s = store()
        var saved = c.old
        if (c.next != c.old) saved = s.updateFollowUp(c.next).let { it.record ?: throw AiRefused(it.refused ?: "That to do was not saved.") }
        if (c.done) {
            s.complete(c.old.id).let { if (it.record == null) throw AiRefused(it.refused ?: "That to do was not marked done.") }
            return AiChange(saved.title, AiOutcome.CHANGED, "Marked done", undo = {
                val now = store().data.followUps.firstOrNull { it.id == c.old.id }
                (now?.status == FollowUpStatus.COMPLETED).also { if (it) store().reopen(c.old.id) }
            })
        }
        return AiChange(saved.title, AiOutcome.CHANGED, undo = {
            // A to do the player touched since is theirs now.
            val untouched = store().data.followUps.firstOrNull { it.id == c.old.id } == saved
            if (untouched) store().updateFollowUp(c.old)
            untouched
        })
    }
}
