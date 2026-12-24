package app.pokeplan.ui.integrations

import app.pokeplan.ui.link.LinkSection
import app.pokeplan.ui.link.REMINDERS_DATES
import app.pokeplan.ui.link.go
import kotlinx.datetime.plus
import kotlinx.datetime.DateTimeUnit
import app.pokeplan.link.PartialDate
import app.pokeplan.integrations.Links
import app.pokeplan.integrations.PersonTimeline
import app.pokeplan.integrations.OnThisDay
import app.pokeplan.integrations.DatedItem
import androidx.compose.ui.graphics.toArgb
import app.pokeplan.app.platform.CalendarOverlay
import app.pokeplan.base.BaseRules
import app.pokeplan.base.ChoreState
import app.pokeplan.integrations.AgendaEntry
import app.pokeplan.integrations.AgendaInPlan
import app.pokeplan.integrations.DayAgenda
import app.pokeplan.integrations.LinkInPlan
import app.pokeplan.integrations.RecordRef
import app.pokeplan.mint.MintRules
import app.pokeplan.plan.CalendarEvent
import app.pokeplan.plan.PlanEvent
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Place
import app.pokeplan.ui.base.BaseSection
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.theme.ModuleAccent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus

private fun AppModel.visible(module: Module) = module.name !in data.settings.lockedModules

private fun minuteOf(h: Int, m: Int) = h * 60 + m

internal fun planAgenda(model: AppModel, day: LocalDate): List<AgendaEntry> {
    if (!model.visible(Module.PLAN)) return emptyList()
    val events = model.data.events.flatMap { it.occurrences(day, day) }.map {
        AgendaEntry("PLAN", it.title, RecordRef(RecordRef.EVENT, PlanEvent.seriesOf(it.id)), if (it.allDay) null else it.startMinute, "event")
    }
    val tasks = model.data.tasks.filter { it.isOpen && it.planned == day }.map {
        AgendaEntry("PLAN", it.title, null, it.plannedTime?.let { t -> minuteOf(t.hour, t.minute) }, "task", it.id)
    }
    return events + tasks
}

internal fun mintAgendaRange(model: AppModel, from: LocalDate, to: LocalDate): Map<LocalDate, List<AgendaEntry>> {
    if (!model.visible(Module.MINT) || !model.mintReady || model.mintData.settings.gate) return emptyMap()
    val today = model.store.today
    fun entry(o: app.pokeplan.mint.Occurrence) = AgendaEntry("MINT", o.bill.name, RecordRef(RecordRef.BILL, o.bill.id), null, "bill")
    val past = if (from >= today) emptyList() else {
        val last = minOf(to, today.minus(1, DateTimeUnit.DAY))
        model.mintData.bills.flatMap { MintRules.occurrences(model.mintData, it, from, last, today) }
            .filter { it.state != app.pokeplan.mint.OccurrenceState.SKIPPED && it.payDay >= from && it.payDay <= last }
            .map { it.payDay to entry(it) }
    }
    val ahead = if (to < today) emptyList() else MintRules.upcoming(model.mintData, today, today.daysUntil(to).coerceAtLeast(0)).mapNotNull { o ->
        val at = if (o.payDay <= today) today else o.payDay
        if (at < from || at > to) null else at to entry(o)
    }
    return (past + ahead).groupBy({ it.first }, { it.second })
}

internal fun baseAgendaRange(model: AppModel, from: LocalDate, to: LocalDate): Map<LocalDate, List<AgendaEntry>> {
    if (!model.visible(Module.BASE) || !model.baseReady) return emptyMap()
    val data = model.baseData
    val today = model.store.today
    val past = if (from >= today) emptyList() else {
        val last = minOf(to, today.minus(1, DateTimeUnit.DAY))
        val chores = data.entries.filter { it.status == app.pokeplan.base.EntryStatus.DONE && it.day >= from && it.day <= last }.mapNotNull { e ->
            data.chores.firstOrNull { it.id == e.choreId }?.let { e.day to AgendaEntry("BASE", it.title, RecordRef(RecordRef.CHORE, it.id), null, "done") }
        }
        chores + data.maintenance.filter { it.day >= from && it.day <= last }.map { it.day to AgendaEntry("BASE", it.title, null, null, "done") }
    }
    if (to < today) return past.groupBy({ it.first }, { it.second })
    fun ahead(due: LocalDate): LocalDate? = (if (due <= today) today else due).takeIf { it >= from && it <= to }
    val chores = BaseRules.views(data, today, app.pokeplan.ui.AppFormats.weekStart).mapNotNull { v ->
        val due = v.dueDay ?: return@mapNotNull null
        if (v.state != ChoreState.DUE && v.state != ChoreState.OVERDUE && v.state != ChoreState.UPCOMING) return@mapNotNull null
        ahead(due)?.let { it to AgendaEntry("BASE", v.chore.title, RecordRef(RecordRef.CHORE, v.chore.id), null, "chore") }
    }
    val upkeep = BaseRules.schedules(data, today).filter { it.schedule.status == app.pokeplan.base.RecordStatus.ACTIVE }.mapNotNull { v ->
        ahead(v.schedule.nextDue)?.let { it to AgendaEntry("BASE", v.schedule.title, null, null, "upkeep") }
    }
    return (past + chores + upkeep).groupBy({ it.first }, { it.second })
}

internal fun linkAgendaRange(model: AppModel, from: LocalDate, to: LocalDate): Map<LocalDate, List<AgendaEntry>> {
    val settings = model.integrationData
    if (!model.visible(Module.LINK) || !model.linkReady || (!settings.linkDatesInCalendar && !settings.linkFollowUpsInCalendar)) return emptyMap()
    return LinkInPlan.entries(model.linkData, from, to, model.store.today, settings.linkDatesInCalendar, settings.linkFollowUpsInCalendar)
        .groupBy({ it.start.date }) { AgendaEntry("LINK", it.title, null, null, if (it.id.startsWith("link:follow:")) "follow" else "date", it.id.split(':').getOrNull(2)) }
}

internal fun agendaRange(model: AppModel, from: LocalDate, to: LocalDate): Map<LocalDate, List<AgendaEntry>> {
    val link = linkAgendaRange(model, from, to)
    val mint = mintAgendaRange(model, from, to)
    val base = baseAgendaRange(model, from, to)
    val days = generateSequence(from) { it.plus(1, DateTimeUnit.DAY) }.takeWhile { it <= to }.toList()
    return days.associateWith { d -> DayAgenda.ordered(planAgenda(model, d) + link[d].orEmpty() + mint[d].orEmpty() + base[d].orEmpty()) }
}

internal fun agendaOn(model: AppModel, day: LocalDate): List<AgendaEntry> = agendaRange(model, day, day)[day].orEmpty()

private fun exactDay(p: PartialDate): LocalDate? =
    if (p.year != null && p.month != null && p.day != null && !p.approximate) runCatching { LocalDate(p.year!!, p.month!!, p.day!!) }.getOrNull() else null

internal fun onThisDayItems(model: AppModel): List<DatedItem> {
    val out = mutableListOf<DatedItem>()
    if (model.visible(Module.LINK) && model.linkReady) model.link.memories().forEach { m ->
        exactDay(m.date)?.let { out += DatedItem(RecordRef.MEMORY, m.title.trim().ifBlank { "A memory" }, it, RecordRef(RecordRef.MEMORY, m.id)) }
    }
    if (model.visible(Module.CARE) && model.careReady) model.careData.journal.forEach { e ->
        out += DatedItem(RecordRef.JOURNAL, "Journal entry", e.day, RecordRef(RecordRef.JOURNAL, e.id))
    }
    if (model.visible(Module.PLAN) && model.integrationsReady) model.data.events.filter { PlanEvent.seriesOf(it.id) == it.id }.forEach { e ->
        val ref = RecordRef(RecordRef.EVENT, e.id)
        if (Links.count(model.integrationData.links, ref) > 0) out += DatedItem(RecordRef.EVENT, e.title, e.day, ref)
    }
    return OnThisDay.entries(model.store.today, out)
}

internal fun personTimelineItems(model: AppModel, personId: String): List<DatedItem> {
    val out = mutableListOf<DatedItem>()
    val today = model.store.today
    if (model.visible(Module.LINK) && model.linkReady) {
        model.link.memoriesOf(personId).forEach { m ->
            val p = m.date
            val day = p.year?.let { y -> runCatching { LocalDate(y, p.month ?: 1, p.day ?: 1) }.getOrNull() } ?: return@forEach
            out += DatedItem(RecordRef.MEMORY, m.title.trim().ifBlank { "A memory" }, day, RecordRef(RecordRef.MEMORY, m.id), "memory")
        }
        app.pokeplan.link.LinkRules.datesOf(model.linkData, personId).forEach { d -> app.pokeplan.link.LinkRules.next(d, today)?.let { out += DatedItem("LINK", d.title, it.day, null, "date") } }
        app.pokeplan.link.LinkRules.open(model.linkData, today, personId).forEach { f -> f.due?.let { out += DatedItem("LINK", f.title, it, null, "follow") } }
    }
    if (model.visible(Module.PLAN)) {
        val ids = model.integrationData.eventPeople.filter { personId in it.personIds }.map { it.eventId }.toSet()
        model.data.events.filter { it.id in ids && PlanEvent.seriesOf(it.id) == it.id }.forEach { e ->
            out += DatedItem(RecordRef.EVENT, e.title, e.day, RecordRef(RecordRef.EVENT, e.id), "event")
        }
    }
    return PersonTimeline.order(out)
}

internal fun completeChoreFromAgenda(model: AppModel, e: AgendaEntry) {
    val ref = e.ref?.takeIf { it.module == RecordRef.CHORE } ?: return
    val entry = model.base.complete(ref.id).record ?: return
    model.haptic()
    model.offerUndo("Done: ${e.title}") { model.base.undo(entry.id) }
}

internal fun openAgendaEntry(model: AppModel, e: AgendaEntry) {
    val ref = e.ref
    if (ref != null) { openRecord(model, ref); return }
    jump(model, null) { openAgendaPlace(model, e) }
}

private fun openAgendaPlace(model: AppModel, e: AgendaEntry) {
    when (e.module) {
        "PLAN" -> { model.open(Place.PLAN, false); model.planSection = PlanSection.TASKS; e.id?.let { model.openTask(it) } }
        "LINK" -> { model.open(Place.LINK, false); go(model, LinkSection.REMINDERS, e.id, if (e.kind == "follow") 0 else REMINDERS_DATES) }
        "CARE" -> model.open(Place.CARE, false)
        "MINT" -> { model.open(Place.MINT, false); model.mintPlansTab = 1; model.mintSection = MintSection.PLANS }
        "BASE" -> { model.open(Place.BASE, false); model.baseSection = BaseSection.CHORES }
    }
}

class AgendaCalendarOverlay(private val model: AppModel, private val bills: Boolean) : CalendarOverlay {
    private val calendar = if (bills) AgendaInPlan.MINT_CALENDAR_ID else AgendaInPlan.BASE_CALENDAR_ID
    private val prefix = if (bills) "mint:" else "base:"

    override fun events(from: LocalDate, to: LocalDate): List<CalendarEvent> {
        val on = if (bills) model.integrationData.billsInCalendar else model.integrationData.choresInCalendar
        if (!on || to < from || from.daysUntil(to) > MAX_DAYS) return emptyList()
        val color = (if (bills) ModuleAccent.MINT else ModuleAccent.BASE).accent.toArgb().toLong() and 0xFFFFFFL
        val byDay = if (bills) mintAgendaRange(model, from, to) else baseAgendaRange(model, from, to)
        return byDay.flatMap { (day, entries) -> entries.mapNotNull { AgendaInPlan.entry(it, day, color) } }
    }

    override fun owns(eventId: String): Boolean = eventId.startsWith(prefix)

    override fun open(eventId: String) {
        AgendaInPlan.target(eventId)?.let { openRecord(model, it) }
    }

    private companion object { const val MAX_DAYS = 62 }
}

