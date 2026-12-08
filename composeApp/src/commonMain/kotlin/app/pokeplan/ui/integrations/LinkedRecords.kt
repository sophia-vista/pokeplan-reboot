package app.pokeplan.ui.integrations

import app.pokeplan.ui.heal.HealSection
import app.pokeplan.ui.base.openChore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.app.integrations.linksOf
import app.pokeplan.integrations.EventKeys
import app.pokeplan.integrations.LinkDirectory
import app.pokeplan.integrations.LinkEntry
import app.pokeplan.integrations.LinkSource
import app.pokeplan.integrations.Links
import app.pokeplan.integrations.RecordLabel
import app.pokeplan.integrations.RecordRef
import app.pokeplan.integrations.SourceSnapshot
import app.pokeplan.link.PartialDate
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.PlanStatus
import app.pokeplan.base.BaseRules
import app.pokeplan.base.RecordStatus
import app.pokeplan.plan.PlanEvent
import app.pokeplan.plan.PlanGoalStatus
import androidx.compose.runtime.LaunchedEffect
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.link.openMemory
import app.pokeplan.ui.base.BaseSection
import app.pokeplan.ui.care.CareSection
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.Place
import app.pokeplan.ui.RecordReturn
import app.pokeplan.ui.Tab
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.KeyLabel
import app.pokeplan.ui.theme.PixelKey
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.LocalDate

private fun PartialDate.asDay(): LocalDate? =
    if (year != null && month != null && day != null) runCatching { LocalDate(year!!, month!!, day!!) }.getOrNull() else null

private fun AppModel.locked(module: Module) = module.name in data.settings.lockedModules

/**
 * The link layer's only view of the modules (REP-121): each module hands over an id, a label other screens may show and a day, and
 * whether it can be read right now (open, not locked, and for MINT not behind its gate). A journal entry's label is "Journal entry"
 * and nothing else; a bill's is its name; no amount and no journal text is ever in an entry.
 */
internal fun linkDirectory(model: AppModel): LinkDirectory = LinkDirectory(mapOf(
    RecordRef.MEMORY to LinkSource({ !model.locked(Module.LINK) && model.linkReady }, {
        model.link.memories().map { LinkEntry(it.id, model.link.memoryLabel(it), it.date.asDay()) }
    }),
    RecordRef.EVENT to LinkSource({ !model.locked(Module.PLAN) }, {
        val own = model.data.events.filter { PlanEvent.seriesOf(it.id) == it.id }.map { LinkEntry(it.id, it.title, it.day) }
        val phone = model.integrationData.enrichments.filter { EventKeys.isDevice(it.key) }.mapNotNull { e ->
            e.seen?.let { LinkEntry(e.key, it.title, runCatching { LocalDate.parse(it.day) }.getOrNull()) }
        }
        own + phone
    }, exists = { EventKeys.isDevice(it) }),
    RecordRef.GOAL to LinkSource({ !model.locked(Module.PLAN) }, {
        model.data.goals.map { LinkEntry(it.id, it.title, archived = it.status == PlanGoalStatus.ARCHIVED) }
    }),
    RecordRef.JOURNAL to LinkSource({ !model.locked(Module.CARE) && model.careReady }, {
        model.careData.journal.map { LinkEntry(it.id, "Journal entry", it.day) }
    }),
    RecordRef.BILL to LinkSource({ !model.locked(Module.MINT) && model.mintReady && !model.mintData.settings.gate }, {
        val next = MintRules.upcoming(model.mintData, model.store.today, 366).groupBy { it.bill.id }.mapValues { (_, o) -> o.minOf { it.dueDay } }
        model.mintData.bills.map { LinkEntry(it.id, it.name, next[it.id], archived = it.status == PlanStatus.ARCHIVED) }
    }),
    // A HEAL activity is a link end by id only (REP-122): its label is "Activity" and its day, never its kind, length, distance or note.
    RecordRef.ACTIVITY to LinkSource({ !model.locked(Module.HEAL) && model.healReady }, {
        model.healData.activities.map { LinkEntry(it.id, "Activity", it.day) }
    }),
    RecordRef.CHORE to LinkSource({ !model.locked(Module.BASE) && model.baseReady }, {
        val due = BaseRules.views(model.baseData, model.store.today).associate { it.chore.id to (it.dueDay ?: it.occurrence) }
        model.baseData.chores.map { LinkEntry(it.id, it.title, due[it.id], archived = it.status == RecordStatus.ARCHIVED) }
    }),
))

/**
 * Opens a linked record in the module that owns it, on the record itself where its screen can show one (REP-122): a memory, a chore, a
 * journal entry, a bill and a PLAN event open at the record; a goal opens its section. The module's own lock still applies, and this
 * reads and shows nothing of the record. A phone-calendar event opens the calendar on the day it was last seen.
 */
internal fun openRecord(model: AppModel, ref: RecordRef, from: RecordRef? = null) = jump(model, from) { openRecordHere(model, ref) }

/**
 * Goes somewhere else in the app and remembers where from (REP-127): Back on the screen it lands on returns to the start, once. The start
 * is [from] reopened when it is a record, else the screen it was on (the tab, the module and its section). The tab is switched too, so a tap on
 * Home arrives in the module instead of changing it behind Home.
 */
internal fun jump(model: AppModel, from: RecordRef?, navigate: () -> Unit) {
    val tab = model.currentTab
    val code = model.navCode(); val mint = model.mintSection; val heal = model.healSection; val person = model.linkPersonId
    navigate()
    model.tabRequest = Tab.MODULES
    model.recordReturn = RecordReturn(tab, model.landingKey()) {
        if (from != null) openRecordHere(model, from)
        else { model.restoreNav(code); model.mintSection = mint; model.healSection = heal; model.linkPersonId = person }
    }
}

private fun openRecordHere(model: AppModel, ref: RecordRef) {
    model.openRequest = null
    when (ref.module) {
        RecordRef.MEMORY -> { model.open(Place.LINK, false); openMemory(model, ref.id) }
        RecordRef.EVENT -> { model.openRequest = ref; model.open(Place.PLAN, false); model.planSection = PlanSection.CALENDAR }
        RecordRef.GOAL -> { model.open(Place.PLAN, false); model.planSection = PlanSection.GOALS }
        RecordRef.JOURNAL -> { model.openRequest = ref; model.open(Place.CARE, false); model.careSection = CareSection.REFLECT }
        RecordRef.BILL -> { model.openRequest = ref; model.open(Place.MINT, false); model.mintPlansTab = 1; model.mintSection = MintSection.PLANS }
        RecordRef.CHORE -> { model.open(Place.BASE, false); openChore(model, ref.id) }
        RecordRef.ACTIVITY -> { model.openRequest = ref; model.open(Place.HEAL, false); model.healSection = HealSection.ACTIVITY }
    }
}

private fun moduleOf(module: String) = when (module) {
    RecordRef.MEMORY -> Module.LINK
    RecordRef.JOURNAL -> Module.CARE
    RecordRef.BILL -> Module.MINT
    RecordRef.CHORE -> Module.BASE
    RecordRef.ACTIVITY -> Module.HEAL
    else -> Module.PLAN
}

private fun noun(module: String) = when (module) {
    RecordRef.MEMORY -> "memory"
    RecordRef.EVENT -> "event"
    RecordRef.GOAL -> "goal"
    RecordRef.JOURNAL -> "journal entry"
    RecordRef.BILL -> "bill"
    RecordRef.CHORE -> "chore"
    RecordRef.ACTIVITY -> "activity"
    else -> "record"
}

private fun labelText(label: RecordLabel, ref: RecordRef): String = when (label) {
    is RecordLabel.Found -> label.day?.let { "${label.text} · ${it.short()}" } ?: label.text
    RecordLabel.Missing -> "No longer in ${moduleOf(ref.module).label}"
    is RecordLabel.Unavailable -> label.name
}

/**
 * Every record tied to [self] (REP-121; INTEGRATIONS_AND_PRIVACY 8.1A): a chip to open each and a key to detach it (with Undo), and
 * "Link a …" pickers for the modules in [offer]. A record of a locked module shows only its generic name and opens nothing;
 * a journal entry shows "Journal entry" and its date, never its text. Only ids are stored, nothing pays, and neither record changes.
 */
@Composable
internal fun LinkedRecordsSection(model: AppModel, self: RecordRef, offer: List<String>, snapshot: SourceSnapshot? = null, title: String = "Linked", editable: Boolean = true) {
    // The link document opens on its own; LINK opens too (unless locked) so memories can be offered and named.
    val linkLocked = model.locked(Module.LINK)
    LaunchedEffect(linkLocked) { model.openIntegrations(); if (!linkLocked) model.openModule(Module.LINK) }
    if (!model.integrationsReady) return
    val dir = remember(model.integrationData, model.mintData, model.baseData, model.careData, model.linkData, model.data) { linkDirectory(model) }
    val store = model.integrations
    val linked = model.integrationData.linksOf(self).filter { it.module in offer }
    val full = Links.count(model.integrationData.links, self) >= Links.MAX
    val pickers = offer.filter { it != self.module && dir.readable(it) }.map { m ->
        m to dir.candidates(m, exclude = linked.filter { it.module == m }.map { it.id }.toSet())
    }.filter { it.second.isNotEmpty() }
    if (linked.isEmpty() && (!editable || full || pickers.isEmpty())) return
    FieldLabel(title)
    linked.forEach { ref ->
        val label = dir.label(ref)
        val text = labelText(label, ref)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            // The key grows with a long title (fill) instead of clipping the second line, and a label that already names its kind
            // ("Journal entry · 12/08") is not given the kind a second time.
            val kind = noun(ref.module).replaceFirstChar { it.uppercase() }
            val shown = if (text.startsWith(kind, ignoreCase = true)) text else "$kind: $text"
            PixelKey(
                { openRecord(model, ref, from = self) }, Modifier.weight(1f).semantics { contentDescription = "Open $text" },
                key = moduleOf(ref.module).look.accent, compact = true, fill = true, enabled = label is RecordLabel.Found,
                sound = app.pokeplan.ui.Sfx.CONFIRM,
            ) { look -> KeyLabel(shown, look) }
            if (editable) PixelIconButton("trash", "Detach $text", {
                store.unlinkRecords(self, ref)
                model.offerUndo("Detached a ${noun(ref.module)}") { store.linkRecords(self, ref, snapshot) }
            }, Pixel.InkSoft)
        }
    }
    if (editable && !full) pickers.forEach { (module, options) ->
        PixelDropdown(
            listOf<String?>(null) + options.map { it.id }, null,
            { id -> if (id == null) "Link a ${noun(module)}" else options.firstOrNull { it.id == id }?.let { e -> e.day?.let { "${e.label} · ${it.short()}" } ?: e.label }.orEmpty() },
            { id -> if (id != null) store.linkRecords(self, RecordRef(module, id), snapshot) }, Modifier.fillMaxWidth(), key = moduleOf(module).look.accent, label = noun(module).replaceFirstChar { it.uppercase() },
        )
    }
}
