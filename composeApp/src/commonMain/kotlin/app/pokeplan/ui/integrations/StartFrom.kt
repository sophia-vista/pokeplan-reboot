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

internal sealed interface StartRequest {
    val from: RecordRef?
}

internal data class StartMemory(override val from: RecordRef?, val preset: MemoryPreset) : StartRequest
internal data class StartJournal(override val from: RecordRef?, val prompt: String) : StartRequest
internal data class StartEvent(override val from: RecordRef?, val title: String, val day: LocalDate, val personIds: List<String> = emptyList(), val allDay: Boolean = true) : StartRequest

internal const val BILL_EVENT_TITLE = "Bill due"

private fun partial(day: LocalDate) = PartialDate(day.year, day.monthNumber, day.dayOfMonth)

internal fun journalMemoryPreset(day: LocalDate) = MemoryPreset("", partial(day))

internal fun choreMemoryPreset(title: String, day: LocalDate) = MemoryPreset(title.trim(), partial(day))

internal fun catchUpTitle(firstName: String) = "Catch up with ${firstName.trim()}"

internal fun aboutPrompt(title: String) = "About ${title.trim()}: "

internal fun canStart(model: AppModel, target: Module): Boolean = target.name !in model.data.settings.lockedModules

internal fun startMemory(model: AppModel, from: RecordRef?, preset: MemoryPreset) {
    model.startRequest = StartMemory(from, preset)
    model.open(Place.LINK, false)
    go(model, LinkSection.MEMORIES)
}

internal fun startJournal(model: AppModel, from: RecordRef?, prompt: String) {
    val kept = model.journalDraft.ifEmpty { model.careData.journalDraft }
    model.journalDraft = if (kept.isBlank()) prompt else kept.trimEnd() + "\n\n" + prompt
    model.startRequest = StartJournal(from, prompt)
    model.open(Place.CARE, false)
    model.careSection = CareSection.DREAM
    model.carePage = app.pokeplan.ui.care.CarePage.Write()
}

internal fun startEvent(model: AppModel, from: RecordRef?, title: String, day: LocalDate, personIds: List<String> = emptyList(), allDay: Boolean = true) {
    model.startRequest = StartEvent(from, title, day, personIds, allDay)
    model.open(Place.PLAN, false)
    model.planSection = PlanSection.CALENDAR
}
