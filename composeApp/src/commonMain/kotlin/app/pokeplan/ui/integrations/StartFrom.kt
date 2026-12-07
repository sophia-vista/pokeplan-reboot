package app.pokeplan.ui.integrations

import app.pokeplan.link.PartialDate
import app.pokeplan.integrations.RecordRef
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Place
import app.pokeplan.ui.care.CareSection
import app.pokeplan.ui.link.LinkSection
import app.pokeplan.ui.link.MemoryPreset
import app.pokeplan.ui.link.go
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PlanSection
import kotlinx.datetime.LocalDate

/**
 * "Start one record from another" (REP-121, INTEGRATIONS_AND_PRIVACY 8.1A rule 7): a form of the target module opens already
 * filled in from the source, and the link between the two is stored **only when the new record is saved**. Leaving the form
 * creates nothing. The request is read once by the target screen and cleared; it carries only what the target may be given:
 * a title, a day, a prompt line. Never a journal's text, a mood, a bill's amount or a note.
 */
internal sealed interface StartRequest {
    /** The record the new one is linked to when saved; null when the source is not a link end (a person, a follow-up, a project) and nothing is linked. */
    val from: RecordRef?
}

internal data class StartMemory(override val from: RecordRef?, val preset: MemoryPreset) : StartRequest
internal data class StartJournal(override val from: RecordRef?, val prompt: String) : StartRequest
internal data class StartEvent(override val from: RecordRef?, val title: String, val day: LocalDate, val personIds: List<String> = emptyList(), val allDay: Boolean = true) : StartRequest

/** The only title a bill gives a calendar event: not its name, never an amount (the player can edit it in the form). */
internal const val BILL_EVENT_TITLE = "Bill due"

private fun partial(day: LocalDate) = PartialDate(day.year, day.monthNumber, day.dayOfMonth)

/** A memory started from a journal entry: its day only. The entry's text, mood and tags never cross. */
internal fun journalMemoryPreset(day: LocalDate) = MemoryPreset("", partial(day))

/** A memory started from a chore: its title and a day. */
internal fun choreMemoryPreset(title: String, day: LocalDate) = MemoryPreset(title.trim(), partial(day))

/** The title of an event started from a person: "Catch up with Ana", by first name only. */
internal fun catchUpTitle(firstName: String) = "Catch up with ${firstName.trim()}"

/** A memory started from a completed goal: its title and a day. */
internal fun goalMemoryPreset(title: String, day: LocalDate) = MemoryPreset(title.trim(), partial(day))

/** The first line of a journal entry started from a memory or an event: its title. Written into CARE's sealed store, which is allowed. */
internal fun aboutPrompt(title: String) = "About ${title.trim()}: "

/** A start key is offered only when the module it opens is not locked (a locked module shows nothing of itself elsewhere). */
internal fun canStart(model: AppModel, target: Module): Boolean = target.name !in model.data.settings.lockedModules

/** Opens LINK's add-a-memory form with [preset]; the memory is linked to [from] when saved. */
internal fun startMemory(model: AppModel, from: RecordRef?, preset: MemoryPreset) {
    model.startRequest = StartMemory(from, preset)
    model.open(Place.LINK, false)
    go(model, LinkSection.MEMORIES)
}

/**
 * Opens CARE's journal with a prompt line (the title of what the entry is about); the entry is linked to [from] when saved. A draft
 * the player already had is kept: the prompt goes under it, never over it.
 */
internal fun startJournal(model: AppModel, from: RecordRef?, prompt: String) {
    val kept = model.journalDraft.ifEmpty { model.careData.journalDraft }
    model.journalDraft = if (kept.isBlank()) prompt else kept.trimEnd() + "\n\n" + prompt
    model.startRequest = StartJournal(from, prompt)
    model.reflectJournal = true
    model.open(Place.CARE, false)
    model.careSection = CareSection.REFLECT
}

/** Opens PLAN's new-event form (all-day, on [day]); the event is linked to [from] when added. */
internal fun startEvent(model: AppModel, from: RecordRef?, title: String, day: LocalDate, personIds: List<String> = emptyList(), allDay: Boolean = true) {
    model.startRequest = StartEvent(from, title, day, personIds, allDay)
    model.open(Place.PLAN, false)
    model.planSection = PlanSection.CALENDAR
}
