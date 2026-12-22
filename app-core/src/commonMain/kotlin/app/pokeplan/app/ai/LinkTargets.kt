package app.pokeplan.app.ai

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
    override val label = "Follow-up"
    override val textField = "title"
    override val fields = listOf(
        AiField("title", "Title", required = true),
        AiField("day", "Day", AiKind.DATE),
        personField(store),
    )

    private fun parse(values: Map<String, String>): FollowUp {
        val v = clean(values)
        val f = FollowUp("", v.getValue("title"), v["person"], day(v["day"]))
        require(LinkRules.checkFollowUp(f))
        // Only an open one counts: the same thing may be followed up again once the last one is done.
        val there = store().openFollowUps().any { same(it.title, f.title) && it.due == f.due && it.personId == f.personId }
        if (there) throw AiRefused("That follow-up is already there.")
        return f
    }

    override fun check(values: Map<String, String>) {
        parse(values)
    }

    override fun add(values: Map<String, String>): AiAdded {
        val f = parse(values)
        val out = store().addFollowUp(f.title, f.personId, f.due)
        val made = out.record ?: throw AiRefused(out.refused ?: "That follow-up was not saved.")
        return AiAdded(made.title, undo = {
            val s = store()
            val untouched = s.data.followUps.any { it == made } && s.planTask(made.id) == null
            if (untouched) s.deleteFollowUp(made.id)
            untouched
        })
    }
}
