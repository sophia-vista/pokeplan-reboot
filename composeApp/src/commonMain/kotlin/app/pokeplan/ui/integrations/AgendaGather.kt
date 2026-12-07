package app.pokeplan.ui.integrations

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
import app.pokeplan.ui.link.openReminders
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.theme.ModuleAccent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/**
 * The day's entries across modules (REP-121 part 3; DESIGN_SYSTEM 12C). One gather feeds both the agenda on Home and the bill and
 * chore overlays in the PLAN calendar, so the two cannot disagree. Each source follows its module's own visibility: a locked module
 * contributes nothing, MINT only while it is open and not behind its gate, and no entry carries more than a title, a time and an id
 * (never an amount, a note or a journal's text).
 */
private fun AppModel.visible(module: Module) = module.name !in data.settings.lockedModules

private fun minuteOf(h: Int, m: Int) = h * 60 + m

/** PLAN's own events (with repeats) and the open tasks planned for [day]. */
internal fun planAgenda(model: AppModel, day: LocalDate): List<AgendaEntry> {
    if (!model.visible(Module.PLAN)) return emptyList()
    val events = model.data.events.flatMap { it.occurrences(day, day) }.map {
        AgendaEntry("PLAN", it.title, RecordRef(RecordRef.EVENT, PlanEvent.seriesOf(it.id)), if (it.allDay) null else it.startMinute, "event")
    }
    val tasks = model.data.tasks.filter { it.isOpen && it.planned == day }.map {
        AgendaEntry("PLAN", it.title, null, it.plannedTime?.let { t -> minuteOf(t.hour, t.minute) }, "task")
    }
    return events + tasks
}

/** LINK's dates and open follow-ups due on [day], as the calendar already shows them, honouring the same two switches. */
internal fun linkAgenda(model: AppModel, day: LocalDate): List<AgendaEntry> {
    val settings = model.integrationData
    if (!model.visible(Module.LINK) || !model.linkReady || (!settings.linkDatesInCalendar && !settings.linkFollowUpsInCalendar)) return emptyList()
    return LinkInPlan.entries(model.linkData, day, day, model.store.today, settings.linkDatesInCalendar, settings.linkFollowUpsInCalendar)
        .map { AgendaEntry("LINK", it.title, null, null, if (it.id.startsWith("link:follow:")) "follow" else "date") }
}

/**
 * Bills due, by the day they fall due; what is due today also includes what is overdue. Only today and later (a settled past day is
 * MINT's to show). Nothing while MINT is locked, still opening or behind its gate.
 */
internal fun mintAgendaRange(model: AppModel, from: LocalDate, to: LocalDate): Map<LocalDate, List<AgendaEntry>> {
    if (!model.visible(Module.MINT) || !model.mintReady || model.mintData.settings.gate) return emptyMap()
    val today = model.store.today
    if (to < today) return emptyMap()
    return MintRules.upcoming(model.mintData, today, today.daysUntil(to).coerceAtLeast(0)).mapNotNull { o ->
        val at = if (o.payDay <= today) today else o.payDay
        if (at < from || at > to) null else at to AgendaEntry("MINT", o.bill.name, RecordRef(RecordRef.BILL, o.bill.id), null, "bill")
    }.groupBy({ it.first }, { it.second })
}

/** Chores due, the same way. */
internal fun baseAgendaRange(model: AppModel, from: LocalDate, to: LocalDate): Map<LocalDate, List<AgendaEntry>> {
    if (!model.visible(Module.BASE) || !model.baseReady) return emptyMap()
    val today = model.store.today
    if (to < today) return emptyMap()
    return BaseRules.views(model.baseData, today).mapNotNull { v ->
        val due = v.dueDay ?: return@mapNotNull null
        if (v.state != ChoreState.DUE && v.state != ChoreState.OVERDUE && v.state != ChoreState.UPCOMING) return@mapNotNull null
        val at = if (due <= today) today else due
        if (at < from || at > to) null else at to AgendaEntry("BASE", v.chore.title, RecordRef(RecordRef.CHORE, v.chore.id), null, "chore")
    }.groupBy({ it.first }, { it.second })
}

/** Everything on [day], in the agenda's order. */
internal fun agendaOn(model: AppModel, day: LocalDate): List<AgendaEntry> = DayAgenda.ordered(
    planAgenda(model, day) + linkAgenda(model, day) + mintAgendaRange(model, day, day)[day].orEmpty() + baseAgendaRange(model, day, day)[day].orEmpty(),
)

/**
 * Ticks a chore from Home (REP-122). It is BASE's own completion, so the chore pays once exactly as in BASE (the same occurrence key,
 * the same dedupe) and Undo is the same. Only chores can be completed here: a bill needs an amount, which Home never shows.
 */
internal fun completeChoreFromAgenda(model: AppModel, e: AgendaEntry) {
    val ref = e.ref?.takeIf { it.module == RecordRef.CHORE } ?: return
    val entry = model.base.complete(ref.id).record ?: return
    model.haptic()
    model.offerUndo("Done: ${e.title}") { model.base.undo(entry.id) }
}

/** Opens what an agenda row is about: its record when it has one, else the place in its module that lists it. */
internal fun openAgendaEntry(model: AppModel, e: AgendaEntry) {
    val ref = e.ref
    if (ref != null) { openRecord(model, ref); return }
    when (e.module) {
        "PLAN" -> { model.open(Place.PLAN, false); model.planSection = PlanSection.TASKS }
        "LINK" -> { model.open(Place.LINK, false); openReminders(model, dates = e.kind != "follow") }
        "MINT" -> { model.open(Place.MINT, false); model.mintPlansTab = 1; model.mintSection = MintSection.PLANS }
        "BASE" -> { model.open(Place.BASE, false); model.baseSection = BaseSection.CHORES }
    }
}

/**
 * Bills (MINT) or chores (BASE) as read-only all-day entries in the PLAN calendar, off when the player turns them off. The bill overlay
 * is off until turned on. A tap opens the bill or chore in its module.
 */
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

