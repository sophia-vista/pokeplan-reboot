package app.pokeplan.ui.link

import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.SwipeRow
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.saved
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import app.pokeplan.ui.integrations.catchUpTitle
import app.pokeplan.ui.integrations.startEvent
import app.pokeplan.ui.integrations.aboutPrompt
import app.pokeplan.ui.integrations.startJournal
import app.pokeplan.ui.integrations.canStart
import app.pokeplan.kit.Calendars
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.focusRequester
import app.pokeplan.ui.screens.pullReveal
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import app.pokeplan.ui.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.pokeplan.app.Tutorials
import app.pokeplan.link.DateKind
import app.pokeplan.link.FollowUp
import app.pokeplan.link.FollowUpState
import app.pokeplan.link.FollowUpStatus
import app.pokeplan.link.HitKind
import app.pokeplan.link.ImportantDate
import app.pokeplan.link.LinkKinds
import app.pokeplan.link.LinkRules
import app.pokeplan.link.MemoryPhoto
import app.pokeplan.link.PartialDate
import app.pokeplan.link.Person
import app.pokeplan.link.Sort
import app.pokeplan.plan.TaskState
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.screens.PullRevealSlot
import app.pokeplan.ui.screens.pullReveal
import app.pokeplan.ui.screens.rememberPullReveal
import app.pokeplan.ui.theme.Notice
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.DigitsField
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.theme.ToggleRow
import app.pokeplan.ui.theme.focusRing
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import app.pokeplan.ui.pokemon.LinkPartyPanel
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.Actions
import app.pokeplan.ui.screens.DateField
import app.pokeplan.ui.screens.FirstRecordEgg
import app.pokeplan.ui.screens.MenuEntry
import app.pokeplan.ui.screens.MenuGrid
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.screens.ModuleMenuKey
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.segmentInset
import app.pokeplan.ui.screens.segmentWeight
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.ModuleLeadStage
import app.pokeplan.ui.screens.ModuleTabs
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.screens.SearchFieldRow
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.screens.short
import app.pokeplan.app.plan.linkedTask
import app.pokeplan.app.plan.unlinkTask

enum class LinkSection(val label: String, val icon: String) {
    PEOPLE("People", "friend-ball"), MEMORIES("Memories", "tropic-mail"), REMINDERS("Reminders", "timer-ball"),
    SETTINGS("Settings", "storage-key"),
}

private val accent: androidx.compose.ui.graphics.Color @Composable get() = ModuleAccent.LINK.accent

private val phoneKeys = KeyboardOptions(keyboardType = KeyboardType.Phone)
private val emailKeys = KeyboardOptions(keyboardType = KeyboardType.Email)
private val wordKeys = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
private val sentenceKeys = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

internal class LinkJump(val section: LinkSection, val id: String? = null, val tab: Int? = null)

private var pendingLinkJump: LinkJump? = null

internal fun go(model: AppModel, section: LinkSection, id: String? = null, tab: Int? = null) {
    if (section == LinkSection.PEOPLE) {
        if (id != null) openPerson(model, id, tab ?: 0) else { model.linkPersonId = null; model.linkSection = section }
        return
    }
    pendingLinkJump = LinkJump(section, id, tab)
    model.linkPersonId = null
    model.linkSection = section
}

internal fun openMemory(model: AppModel, id: String) = go(model, LinkSection.MEMORIES, id)

internal fun openChapter(model: AppModel, eraId: String) = go(model, LinkSection.MEMORIES, eraId, MEMORIES_CHAPTERS)

internal fun addPersonNow(model: AppModel) {
    model.addPersonRequested = true
    go(model, LinkSection.PEOPLE)
}

internal fun addMemoryNow(model: AppModel) {
    model.addMemoryRequested = true
    go(model, LinkSection.MEMORIES)
}

internal fun openPerson(model: AppModel, id: String, tab: Int = 0) {
    model.linkPersonTab = tab
    model.linkPersonId = id
    model.linkSection = LinkSection.PEOPLE
}

internal fun openReminders(model: AppModel, dates: Boolean) = go(model, LinkSection.REMINDERS, tab = if (dates) REMINDERS_DATES else 0)

internal fun takeJump(section: LinkSection): LinkJump? = pendingLinkJump?.takeIf { it.section == section }?.also { pendingLinkJump = null }

internal fun linkSubtitle(model: AppModel): String {
    model.linkData
    val n = model.link.dueNow().size
    return if (n > 0) "$n due" else "people, memories, reminders"
}

@Composable
internal fun LinkScreen(model: AppModel, openPokemon: (String) -> Unit = {}) {
    LaunchedEffect(model.data.tasks, model.linkData.followUps) { model.link.syncFromPlan() }
    val personId = model.linkPersonId?.takeIf { id -> model.linkData.people.any { it.id == id } }
    ScreenSwitch(LinkPlace(model.linkSection, personId.takeIf { model.linkSection == LinkSection.PEOPLE }), depth = { if (it.section == null) 0 else if (it.personId == null) 1 else 2 }) { place -> LinkPage(model, place, openPokemon) }
}

private data class LinkPlace(val section: LinkSection?, val personId: String? = null)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LinkPage(model: AppModel, place: LinkPlace, openPokemon: (String) -> Unit) {
    val section = place.section
    if (section == null) {
        val toModules = { model.module = null }
        BackHandler(enabled = true, onBack = toModules)
        LinkMenu(model, toModules, openPokemon)
        return
    }
    if (place.personId != null) {
        PersonScreen(model, place.personId)
        return
    }
    when (section) {
        LinkSection.PEOPLE -> PeopleScreen(model, openPokemon)
        LinkSection.MEMORIES -> MemoriesScreen(model, openPokemon)
        LinkSection.REMINDERS -> RemindersPage(model, openPokemon)
        LinkSection.SETTINGS -> {
            var questions by rememberSaveable { mutableStateOf(false) }
            SectionScaffold(if (questions) "Slambook questions" else section.label, null, onBack = { model.linkSection = null }, icon = section.icon, color = Module.LINK.look.header, trailing = { LinkMenuKey(model) }) {
                if (questions) {
                    app.pokeplan.ui.screens.UpTo { questions = false }
                    QuestionSetsBox(model)
                } else app.pokeplan.ui.screens.SettingsFrame(model, app.pokeplan.ui.screens.Module.LINK) { LinkSettingsView(model) { questions = true } }
            }
        }
    }
}

@Composable
internal fun LinkMenuKey(model: AppModel) {
    val sections = listOf(LinkSection.PEOPLE, LinkSection.MEMORIES, LinkSection.REMINDERS, LinkSection.SETTINGS)
        .map { MenuEntry(it.name, it.icon, it.label, tint = if (it == LinkSection.SETTINGS) Pixel.InkSoft else ModuleAccent.LINK.accent) }
    ModuleMenuKey(model, Module.LINK, sections, model.linkSection?.name) { key -> model.linkPersonId = null; model.linkSection = key?.let(LinkSection::valueOf) }
}

@Composable
private fun LinkMenu(model: AppModel, onBack: () -> Unit, openPokemon: (String) -> Unit) {
    val data = model.linkData
    val scroll = rememberScrollState()
    var query by remember { mutableStateOf("") }
    val reveal = app.pokeplan.ui.screens.rememberPullReveal(scroll, keepOpen = { query.isNotBlank() }, onClose = { query = "" })
    LaunchedEffect(model.linkSearchRequest) { model.linkSearchRequest?.let { query = it; reveal.show(); model.linkSearchRequest = null } }
    val hasRecords = LinkRules.hasRecords(data)
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(if (query.isBlank()) Module.LINK.label else "Search", mark = { app.pokeplan.ui.screens.ModuleMark(Module.LINK) }, onBack = if (query.isBlank()) onBack else reveal::close, color = Module.LINK.look.header, trailing = { LinkMenuKey(model) })
        Column(
            Modifier.weight(1f).pullReveal(reveal).verticalScroll(scroll).pageFrame(),
        ) {
            if (hasRecords) app.pokeplan.ui.screens.PullRevealSlot(reveal, model.stillMotion()) { LinkSearch(model, query, { query = it }, reveal::close) }
            if (query.isBlank()) app.pokeplan.ui.screens.TodayStack(
                scene = {
                    LinkScene(model, LinkPlaceArt.TODAY, openPokemon)
                    FirstRecordEgg(model, Tutorials.LINK_POSTCARD, data.people.size + data.dates.size + data.followUps.size)
                },
                today = { LinkToday(model) },
                actions = { LinkKeys(model) },
                lines = {
                    app.pokeplan.ui.screens.QuickFillEntry(model, app.pokeplan.ui.screens.Module.LINK, line = true)
                    app.pokeplan.ui.pokemon.MethodPanel(model, app.pokeplan.core.life.LifeModule.LINK, line = true, found = false)
                },
                party = { if (data.people.isNotEmpty() || data.followUps.isNotEmpty() || model.data.player.partyOf(app.pokeplan.core.pokemon.PartyIds.LINK).isNotEmpty()) LinkPartyPanel(model, openPokemon) },
                found = { app.pokeplan.ui.pokemon.MethodPanel(model, app.pokeplan.core.life.LifeModule.LINK, found = true) },
            )
        }
    }
}

internal fun planTask(model: AppModel, f: FollowUp): app.pokeplan.plan.Task? {
    model.data
    return model.store.linkedTask(app.pokeplan.plan.LinkKind.LINK_FOLLOW_UP, f.id)
}

internal fun planWord(t: app.pokeplan.plan.Task): String = when (t.state) { TaskState.DONE -> "Done in Plan"; TaskState.OPEN -> "In Plan"; else -> "In Plan, closed" }

internal fun dueText(f: FollowUp, today: LocalDate): String? = f.due?.let { if (it < today) "Due since ${if (today.toEpochDays() - it.toEpochDays() < 7) weekdayShort(it) else it.short()}" else if (it == today) "Due today" else "Due ${it.short()}" }

internal fun closedLine(f: FollowUp, today: LocalDate): String =
    "${if (f.status == FollowUpStatus.COMPLETED) "Done" else "Cancelled"}, ${(f.completedMillis?.let(::dayOf) ?: f.completedDay ?: today).short()}"

private const val HITS_PER_KIND = 5
private const val HISTORY_PAGE = 10

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkSearch(model: AppModel, query: String, onQuery: (String) -> Unit, onDone: () -> Unit) {
    var filter by remember { mutableStateOf(app.pokeplan.link.SearchFilter()) }
    var filtersOpen by remember { mutableStateOf(false) }
    val hits = remember(model.linkData, query, filter) { model.link.search(query, filter) }
    SearchFieldRow(query, onQuery, onDone, "Search Link", 40)
    if (query.isBlank()) return
    val people = setOf(HitKind.PERSON)
    val memories = setOf(HitKind.MEMORY, HitKind.ERA, HitKind.PHOTO)
    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ChoiceChip("All", filter.kinds.isEmpty(), { filter = filter.copy(kinds = emptySet()) }, key = accent)
        ChoiceChip("People", filter.kinds == people, { filter = filter.copy(kinds = people) }, key = accent)
        ChoiceChip("Memories", filter.kinds == memories, { filter = filter.copy(kinds = memories) }, key = accent)
        ChoiceChip("Filter", filtersOpen, { filtersOpen = !filtersOpen }, key = accent)
    }
    if (filtersOpen) SearchFilters(model, filter) { filter = it }
    if (hits.isEmpty()) Text("Nothing matches.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    var hitPages by remember(query, filter) { mutableStateOf(emptyMap<HitKind, Int>()) }
    hits.groupBy { it.kind }.forEach { (kind, group) ->
        val pages = hitPages[kind] ?: 1
        val shown = group.take(pages * HITS_PER_KIND)
        SectionLabel(if (group.size > HITS_PER_KIND) "${kind.plural}, ${group.size}" else kind.plural)
        shown.forEach { h -> HitRow(model, h, query.trim()) { openHit(model, h.kind, h.id); onDone() } }
        ShowMore(group.size - shown.size) { hitPages = hitPages + (kind to pages + 1) }
    }
}

@Composable
private fun HitRow(model: AppModel, h: app.pokeplan.link.Hit, query: String, onClick: () -> Unit) {
    val data = model.linkData
    val person = if (h.kind == HitKind.PERSON || h.kind == HitKind.NOTE || h.kind == HitKind.CONNECTION) data.people.firstOrNull { it.id == h.id } else null
    val memory = if (h.kind == HitKind.MEMORY || h.kind == HitKind.PHOTO) data.memories.firstOrNull { it.id == h.id } else null
    val wash = accent.copy(alpha = 0.25f)
    fun marked(text: String) = buildAnnotatedString {
        append(text)
        var at = if (query.isEmpty()) -1 else text.indexOf(query, ignoreCase = true)
        while (at >= 0) {
            addStyle(SpanStyle(background = wash), at, at + query.length)
            at = text.indexOf(query, at + query.length, ignoreCase = true)
        }
    }
    Row(
        Modifier.fillMaxWidth().rowTap("Open", onClick = onClick).padding(vertical = Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (person != null) Avatar(person.avatar, 48.dp, LinkRules.displayName(person))
        if (memory != null) MemoryLead(data, memory, h.title, 48.dp)
        Column(Modifier.weight(1f)) {
            Text(marked(h.title), style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
            if (h.detail.isNotBlank()) Text(marked(h.detail), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
}

private fun openHit(model: AppModel, kind: HitKind, id: String) {
    when (kind) {
        HitKind.PERSON -> go(model, LinkSection.PEOPLE, id)
        HitKind.CONNECTION -> go(model, LinkSection.PEOPLE, id)
        HitKind.NOTE -> go(model, LinkSection.PEOPLE, id, 2)
        HitKind.MEMORY, HitKind.PHOTO -> openMemory(model, id)
        HitKind.ERA -> openChapter(model, id)
        HitKind.DATE -> go(model, LinkSection.REMINDERS, id, REMINDERS_DATES)
        HitKind.FOLLOW_UP -> go(model, LinkSection.REMINDERS, id, if (model.linkData.followUps.firstOrNull { it.id == id }?.status == FollowUpStatus.OPEN) 0 else 1)
    }
}

private const val DIRECTORY_PAGE = 40
private const val NO_GROUP = "No group"

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeopleScreen(model: AppModel, openPokemon: (String) -> Unit) {
    val link = model.link
    val data = model.linkData
    var name by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(model.addPersonRequested) }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (model.addPersonRequested) adding = true; model.addPersonRequested = false }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var group by remember { mutableStateOf<String?>(null) }
    var favorites by remember { mutableStateOf(false) }
    var sort by remember { mutableStateOf(Sort.GROUP) }
    var message by remember { mutableStateOf<String?>(null) }
    var shown by remember { mutableStateOf(DIRECTORY_PAGE) }
    var importing by remember { mutableStateOf(false) }
    val contacts = model.contacts
    val scroll = rememberScrollState()
    val reveal = rememberPullReveal(
        scroll,
        keepOpen = { query.isNotBlank() || category != null || group != null || favorites || sort != Sort.GROUP },
        onClose = { query = ""; category = null; group = null; favorites = false; sort = Sort.GROUP },
    )
    SectionScaffold(
        LinkSection.PEOPLE.label, null, onBack = { model.linkSection = null }, icon = LinkSection.PEOPLE.icon, color = Module.LINK.look.header,
        scrollState = scroll, bodyModifier = Modifier.pullReveal(reveal),
        trailing = { LinkMenuKey(model) },
        foot = if (adding || importing) null else { { PixelButton("Add person", { adding = true }, Modifier.weight(1f), accent, main = true) } },
    ) {
        if (importing && contacts != null) {
            ContactImportView(model, contacts) { importing = false }
            return@SectionScaffold
        }
        var showArchivedPeople by remember { mutableStateOf(false) }
        val people = remember(data, query, category, favorites, sort, group) { link.directory(query, category, null, favorites, sort, group) }
        if (data.people.isNotEmpty()) PullRevealSlot(reveal, model.stillMotion()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelField(query, { query = it.take(40) }, Modifier.weight(1f), placeholder = "Search people", singleLine = true)
                PixelIconButton("close", "Close search", reveal::close)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                val pinnedKey = "\u0001pinned"
                val filterKeys = listOf<String?>(null) + (if (data.people.any { it.favorite }) listOf(pinnedKey) else emptyList()) +
                    LinkRules.categories(data).filter { c -> data.people.any { it.category.equals(c, ignoreCase = true) } }
                PixelDropdown(
                    filterKeys, if (favorites) pinnedKey else category, { k -> if (k == null) "All" else if (k == pinnedKey) "Pinned" else k },
                    { k -> if (k == pinnedKey) { favorites = true; category = null } else { category = k; favorites = false } },
                    Modifier.weight(1f), key = accent,
                )
                PixelDropdown(
                    Sort.entries.toList(), sort,
                    { s -> when (s) { Sort.RECENT -> "Recent"; Sort.MANUAL -> "My order"; Sort.GROUP -> "By group"; else -> "By name" } },
                    { s -> sort = s ?: Sort.NAME }, Modifier.weight(1f), key = accent,
                )
            }
            val groupChips = data.settings.groups.filter { g -> data.people.any { g.id in it.groupIds } }
            if (groupChips.isNotEmpty()) {
                FieldLabel("Groups")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    groupChips.forEach { g -> ChoiceChip(g.name, group == g.id, { group = if (group == g.id) null else g.id }, key = accent) }
                }
            }
        }
        if (adding) app.pokeplan.ui.screens.UpTo { adding = false; name = ""; message = null }
        if (adding) FormBox {
            FormStack {
                FormGroup {
                    PixelField(name, { name = it.take(LinkRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Person", placeholder = "Add a person", singleLine = true, keyboardOptions = wordKeys)
                    FormSave("Add", {
                        val out = link.addPerson(name)
                        if (out.record == null) { message = out.refused; out.refused?.let(model::refused) } else { name = ""; message = null; adding = false; model.saved(); openPerson(model, out.record!!.id) }
                    }, accent, enabled = name.isNotBlank())
                }
                message?.let { Report(model, it, NoticeTone.WARNING) }
                val similar = if (name.isBlank()) emptyList() else link.possibleDuplicates(name)
                if (similar.isNotEmpty()) Text("Already in your list: ${similar.joinToString { LinkRules.displayName(it) }}. You can still add another.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
            }
        } else if (!reveal.open) LinkScene(model, LinkPlaceArt.PEOPLE, openPokemon)
        LinkRules.upcoming(data, model.store.today, 365).firstOrNull()?.let { next ->
            app.pokeplan.ui.theme.LeadBox {
                PixelTitle("Next date")
                Text(LinkRules.dateTitle(data, next.date) + ", " + weekdayShort(next.day) + " " + dayMonth(next.day), style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (data.people.isEmpty() && !adding) Text("No people yet. Add your first person.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (data.people.isNotEmpty()) {
                    if (people.isEmpty()) Text("Nothing matches.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    val upTo = shown
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        val firstMovable = people.indexOfFirst { !it.isMe }
                        val ids = people.map { it.id }
                        var lastHeading: String? = null
                        people.take(upTo).forEachIndexed { i, p ->
                            if (sort == Sort.GROUP) {
                                val heading = if (p.isMe) null else LinkRules.groupOf(data, p) ?: NO_GROUP
                                if (heading != null && heading != lastHeading) {
                                    Heading(heading)
                                    lastHeading = heading
                                }
                            }
                            val sub = listOfNotNull(p.category.takeIf { it.isNotBlank() }, p.organization.takeIf { it.isNotBlank() }).joinToString(", ")
                                .ifEmpty { p.role }
                                .ifEmpty { LinkRules.datesOf(data, p.id).firstOrNull { it.kind == DateKind.BIRTHDAY }?.let { "Birthday ${app.pokeplan.ui.AppFormats.dayMonth(it.month, it.day)}" }.orEmpty() }
                            val moveKeys: (@Composable () -> Unit)? = if (sort == Sort.MANUAL && !p.isMe) {
                                {
                                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                                        PixelIconButton("arrow-up", "Move ${LinkRules.displayName(p)} up", { link.moveInOrder(p.id, ids, -1) }, accent, enabled = i > firstMovable)
                                        PixelIconButton("arrow-down", "Move ${LinkRules.displayName(p)} down", { link.moveInOrder(p.id, ids, 1) }, accent, enabled = i < people.lastIndex)
                                    }
                                }
                            } else null
                            val met = LinkRules.metShort(data, p.id, model.store.today).orEmpty()
                            if (moveKeys == null) PersonTile(p, sub, met) { openPerson(model, p.id) }
                            else Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                                PersonTile(p, sub, met) { openPerson(model, p.id) }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { moveKeys() }
                            }
                            Rule()
                        }
                    }
                    if (people.size > upTo) PixelButton("Show ${minOf(DIRECTORY_PAGE, people.size - upTo)} more of ${people.size - upTo}", { shown = upTo + DIRECTORY_PAGE }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
                val archivedPeople = remember(data) { link.directory(archivedOnly = true) }
                if (archivedPeople.isNotEmpty()) app.pokeplan.ui.screens.ArchivedRecords(archivedPeople, showArchivedPeople, { showArchivedPeople = !showArchivedPeople }, { LinkRules.displayName(it) }, accent, { link.setArchived(it.id, false) }, model.stillMotion()) { p ->
                    val before = model.linkData
                    link.deletePerson(p.id, true, true)
                    model.offerUndo("Deleted: ${LinkRules.displayName(p)}", link.undoTo(before))
                }
                val noMe = data.people.none { it.isMe }
                Accordion("Groups") { GroupsManager(model) }
                if (noMe || contacts != null) Accordion("More") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        if (noMe) PixelButton("Set up my profile", {
                            link.createMe(model.data.trainerName).record?.let { me -> model.haptic(); openPerson(model, me.id, 1) }
                        }, Modifier.fillMaxWidth(), accent, compact = true)
                        if (contacts != null) PixelButton("Import contacts", { importing = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    }
                }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupsManager(model: AppModel) {
    val link = model.link
    val data = model.linkData
    var renaming by remember { mutableStateOf<String?>(null) }
    var text by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        data.settings.groups.forEach { g ->
            fun delete() {
                val before = model.linkData
                link.deleteGroup(g.id)
                renaming = null
                model.offerUndo("Deleted: ${g.name}", link.undoTo(before))
            }
            val group: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    if (renaming == g.id) {
                        PixelField(text, { text = it.take(LinkRules.TAG_MAX) }, Modifier.fillMaxWidth(), label = "Group", singleLine = true, keyboardOptions = wordKeys)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelButton("Save", {
                                val out = link.renameGroup(g.id, text)
                                if (out.record == null) { message = out.refused; out.refused?.let(model::refused) } else { renaming = null; message = null; model.saved() }
                            }, Modifier.weight(1f), accent, compact = true, enabled = text.isNotBlank(), main = true)
                            PixelButton("Cancel", { renaming = null; message = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        }
                    } else {
                        val at = data.settings.groups.indexOf(g)
                        Text(g.name, style = MaterialTheme.typography.titleMedium, color = Pixel.Ink, maxLines = 1)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                            PixelButton("Up", { link.moveGroup(g.id, -1) }, Modifier.weight(1f), Pixel.InkSoft, enabled = at > 0, compact = true)
                            PixelButton("Down", { link.moveGroup(g.id, 1) }, Modifier.weight(1f), Pixel.InkSoft, enabled = at < data.settings.groups.lastIndex, compact = true)
                            PixelButton("Rename", { renaming = g.id; text = g.name; message = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                            PixelButton("Delete", { delete() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        }
                    }
                }
            }
            androidx.compose.runtime.key(g.id) {
                if (renaming == g.id) group()
                else SwipeRow({ delete() }, "Delete group", model.stillMotion()) { group() }
            }
        }
        val unused = LinkRules.STARTING_GROUPS.filter { s -> data.settings.groups.none { it.name.equals(s, ignoreCase = true) } }
        if (unused.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            unused.forEach { s -> ChoiceChip(s, false, { newName = s }, key = accent) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
            PixelField(newName, { newName = it.take(LinkRules.TAG_MAX) }, Modifier.weight(1f), label = "New group", singleLine = true, keyboardOptions = wordKeys)
            PixelButton("Add group", {
                val out = link.addGroup(newName)
                if (out.record == null) { message = out.refused; out.refused?.let(model::refused) } else { newName = ""; message = null; model.saved() }
            }, color = accent, enabled = newName.isNotBlank())
        }
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@Composable
internal fun PersonNotes(model: AppModel, p: Person) {
    val link = model.link
    var text by rememberSaveable(p.id) { mutableStateOf("") }
    var message by remember(p.id) { mutableStateOf<String?>(null) }
    var editing by remember(p.id) { mutableStateOf<String?>(null) }
    var draft by remember(p.id) { mutableStateOf("") }
    FormGroup {
        PixelField(text, { text = it.take(LinkRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note", placeholder = "Add a note", keyboardOptions = sentenceKeys)
        FormSave("Add", {
            val out = link.addNote(p.id, text)
            if (out.record == null) { message = out.refused; out.refused?.let(model::refused) } else { text = ""; message = null; model.saved() }
        }, accent, enabled = text.isNotBlank())
    }
    message?.let { Report(model, it, NoticeTone.WARNING) }
    val notes = remember(model.linkData, p.id) { link.notesOf(p.id) }
    if (notes.isEmpty()) Text("No notes yet. Write one above, like what you talked about.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    notes.forEachIndexed { i, n ->
        if (i > 0) Rule()
        fun delete() {
            val before = model.linkData
            link.deleteNote(n.id)
            if (editing == n.id) editing = null
            model.offerUndo("Deleted: note", link.undoTo(before))
        }
        androidx.compose.runtime.key(n.id) {
            SwipeRow({ delete() }, "Delete note", model.stillMotion()) {
                RecordRow(
                    n.text.lineSequence().first(), "${dayOf(n.atMillis).short()}${if (n.text.contains('\n')) ", …" else ""}",
                    onClick = { editing = if (editing == n.id) null else n.id; draft = n.text }, onClickLabel = if (editing == n.id) "Close the note" else "Open the note",
                )
            }
        }
        if (editing == n.id) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S)) {
            PixelField(draft, { draft = it.take(LinkRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note", minLines = 4, keyboardOptions = sentenceKeys, long = true)
            Actions {
                PixelButton("Save", { val out = link.updateNote(n.id, draft); if (out.record != null) { editing = null; model.saved() } else out.refused?.let(model::refused) }, Modifier.weight(1f), accent, enabled = draft.isNotBlank(), compact = true, main = true)
                PixelButton("Cancel", { editing = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Delete", { delete() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
    }
}

private fun dayOf(millis: Long): LocalDate = millis.toLocalDateTime(kotlinx.datetime.TimeZone.currentSystemDefault()).date

@Composable
internal fun PersonFollowUps(model: AppModel, p: Person) {
    val link = model.link
    val today = model.store.today
    var title by rememberSaveable(p.id) { mutableStateOf("") }
    var due by remember(p.id) { mutableStateOf<LocalDate?>(null) }
    var openId by remember(p.id) { mutableStateOf<String?>(null) }
    var editing by remember(p.id) { mutableStateOf<String?>(null) }
    FormGroup {
        PixelField(title, { title = it.take(LinkRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "To do", placeholder = "Add something to do", singleLine = true, large = true, keyboardOptions = sentenceKeys)
        Column {
            FormSetting("Day", due?.let { app.pokeplan.ui.AppFormats.date(it) }.orEmpty(), editing, { editing = it }) {
                DateField("Day", due, { due = it }, today, accent, optional = true)
            }
        }
        FormSave("Add", { val out = link.addFollowUp(title, p.id, due); if (out.record != null) { title = ""; due = null; model.saved() } else out.refused?.let(model::refused) }, accent, enabled = title.isNotBlank())
    }
    val open = link.openFollowUps(p.id)
    var historyPages by remember(p.id) { mutableStateOf(1) }
    val closed = link.followUpHistory(p.id)
    val history = closed.take(historyPages * HISTORY_PAGE)
    if (open.isEmpty() && history.isEmpty()) Text("Nothing to do. Add one above if you owe this person a call or a reply.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    open.forEach { f ->
        val task = planTask(model, f)
        androidx.compose.runtime.key(f.id) {
            SwipeRow({ deleteFollowUp(model, f) }, "Delete to do", model.stillMotion()) {
                RecordRow(
                    f.title, listOfNotNull(task?.let(::planWord), dueText(f, today)).joinToString(", "),
                    lead = { if (task == null) TickButton("Mark ${f.title} done", { completeFollowUp(model, f.id, f.title) }) },
                    onClick = { openId = if (openId == f.id) null else f.id }, onClickLabel = if (openId == f.id) "Hide options" else "Show options",
                )
            }
        }
        if (openId == f.id) FollowUpOptions(model, f) { openId = null }
    }
    history.forEach { f ->
        RecordRow(f.title, closedLine(f, today), trail = { if (planTask(model, f) == null) PixelButton("Reopen", { link.reopen(f.id) }, color = Pixel.InkSoft, compact = true) })
    }
    ShowMore(closed.size - history.size) { historyPages++ }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonForm(model: AppModel, p: Person, onDone: () -> Unit) {
    val draft = model.formDraft("link:person:${p.id}")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    val link = model.link
    val data = model.linkData
    var name by draft.saved("name") { mutableStateOf(p.name) }
    var preferred by draft.saved("preferred") { mutableStateOf(p.preferred) }
    var phone by draft.saved("phone") { mutableStateOf(p.phone) }
    var email by draft.saved("email") { mutableStateOf(p.email) }
    var morePhones by draft.saved("morePhones") { mutableStateOf(ArrayList(p.morePhones)) }
    var moreEmails by draft.saved("moreEmails") { mutableStateOf(ArrayList(p.moreEmails)) }
    var organization by draft.saved("organization") { mutableStateOf(p.organization) }
    var role by draft.saved("role") { mutableStateOf(p.role) }
    var address by draft.saved("address") { mutableStateOf(p.address) }
    var category by draft.kept("category") { mutableStateOf(p.category) }
    var groupIds by draft.kept("groupIds") { mutableStateOf(p.groupIds) }
    var tags by draft.saved("tags") { mutableStateOf(p.tags.joinToString(", ")) }
    var newGroup by draft.saved("newGroup") { mutableStateOf("") }
    var message by remember(p.id) { mutableStateOf<String?>(null) }
    val similar = link.possibleDuplicates(name, phone, email, exceptId = p.id)
    var more by draft.kept("more") { mutableStateOf(listOf(organization, role, address, tags, p.preferred).any { it.isNotBlank() }) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    FormStack {
        PixelField(name, { name = it.take(LinkRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name", singleLine = true, large = true, keyboardOptions = wordKeys)
        Column {
            FormSetting("Phone", (listOf(phone) + morePhones).filter { it.isNotBlank() }.joinToString(", "), editing, { editing = it }) {
                SeveralFields("phone", "a phone", phone, morePhones, phoneKeys) { main, more -> phone = main; morePhones = ArrayList(more) }
            }
            FormSetting("Email", (listOf(email) + moreEmails).filter { it.isNotBlank() }.joinToString(", "), editing, { editing = it }) {
                SeveralFields("email", "an email", email, moreEmails, emailKeys) { main, more -> email = main; moreEmails = ArrayList(more) }
            }
            val categoryList = LinkRules.categories(data)
            FormSetting("Main category", category.ifBlank { "No category" }, editing, { editing = it }) {
                PixelDropdown(
                    listOf<String?>(null) + categoryList, if (category.isBlank()) null else (categoryList.firstOrNull { it.equals(category, ignoreCase = true) } ?: category),
                    { it ?: "No category" }, { category = it ?: ""; editing = null }, Modifier.fillMaxWidth(), key = accent, label = "Main category",
                )
            }
            val groups = data.settings.groups
            FormSetting("Groups", (groups.filter { it.id in groupIds }.map { it.name } + listOfNotNull(newGroup.trim().takeIf { it.isNotEmpty() })).joinToString(", "), editing, { editing = it }) {
                if (groups.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    groups.forEach { g -> ChoiceChip(g.name, g.id in groupIds, { groupIds = if (g.id in groupIds) groupIds - g.id else groupIds + g.id }, key = accent) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                    PixelField(newGroup, { newGroup = it.take(LinkRules.TAG_MAX) }, Modifier.weight(1f), label = "New group", singleLine = true, keyboardOptions = wordKeys)
                    PixelButton("Add", {
                        val out = link.addGroup(newGroup)
                        val made = out.record
                        if (made == null) { message = out.refused; out.refused?.let(model::refused) } else { groupIds = groupIds + made.id; newGroup = ""; message = null; model.saved() }
                    }, color = accent, enabled = newGroup.isNotBlank())
                }
            }
        }
        FormDisclosure("Additional details", more, { more = !more }) {
            Column {
                FormSetting("Called", preferred, editing, { editing = it }) {
                    PixelField(preferred, { preferred = it.take(LinkRules.FIELD_MAX) }, Modifier.fillMaxWidth(), label = "Called", singleLine = true, keyboardOptions = wordKeys)
                }
                FormSetting("Organization", organization, editing, { editing = it }) {
                    PixelField(organization, { organization = it.take(LinkRules.FIELD_MAX) }, Modifier.fillMaxWidth(), label = "Organization", singleLine = true, keyboardOptions = wordKeys)
                }
                FormSetting("Role", role, editing, { editing = it }) {
                    PixelField(role, { role = it.take(LinkRules.FIELD_MAX) }, Modifier.fillMaxWidth(), label = "Role", singleLine = true, keyboardOptions = wordKeys)
                }
                FormSetting("Address", address, editing, { editing = it }) {
                    PixelField(address, { address = it.take(LinkRules.FIELD_MAX) }, Modifier.fillMaxWidth(), label = "Address", singleLine = true, keyboardOptions = wordKeys)
                }
                FormSetting("Tags", tags, editing, { editing = it }) {
                    PixelField(tags, { tags = it.take(120) }, Modifier.fillMaxWidth(), label = "Tags, separated by commas", singleLine = true)
                }
            }
        }
        if (similar.isNotEmpty()) Text("This may be ${similar.joinToString(" or ") { LinkRules.displayName(it) }}, already in your list. Nothing is merged.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
        FormSave("Save", {
            val typed = newGroup.trim().takeIf { it.isNotEmpty() }?.let { name -> link.addGroup(name).record?.id ?: model.linkData.settings.groups.firstOrNull { it.name.equals(name, ignoreCase = true) }?.id }
            val out = link.updatePerson(p.copy(name = name, preferred = preferred, phone = phone, email = email, morePhones = morePhones, moreEmails = moreEmails, organization = organization, role = role, address = address, category = category, groupIds = (groupIds + listOfNotNull(typed)).distinct(), tags = LinkRules.tags(tags)))
            if (out.record == null) (out.refused ?: "Not saved. Check the fields and try again.").let { message = it; model.refused(it) } else { model.saved(); onDone() }
        }, accent, enabled = name.isNotBlank())
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@Composable
private fun SeveralFields(
    what: String, aWhat: String, main: String, more: List<String>, keys: KeyboardOptions, onChange: (String, List<String>) -> Unit,
) {
    val title = what.replaceFirstChar { it.uppercase() }
    PixelField(main, { onChange(it.take(LinkRules.FIELD_MAX), more) }, Modifier.fillMaxWidth(), label = if (more.isEmpty()) title else "$title, main", singleLine = true, keyboardOptions = keys)
    more.forEachIndexed { i, value ->
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
            PixelField(value, { v -> onChange(main, more.toMutableList().also { it[i] = v.take(LinkRules.FIELD_MAX) }) }, Modifier.weight(1f), label = "Another $what", singleLine = true, keyboardOptions = keys)
            PixelButton("Make main", { onChange(value, more.toMutableList().also { it[i] = main }) }, color = Pixel.InkSoft, enabled = value.isNotBlank(), compact = true)
            PixelButton("Remove", { onChange(main, more.filterIndexed { j, _ -> j != i }) }, color = Pixel.InkSoft, compact = true)
        }
    }
    if (main.isNotBlank() && more.size < LinkRules.MORE_MAX && more.all { it.isNotBlank() }) {
        PixelButton("Add $aWhat", { onChange(main, more + "") }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DateForm(model: AppModel, initial: ImportantDate?, onDone: () -> Unit, presetPerson: String? = null) {
    val draft = model.formDraft("link:date:${initial?.id}:$presetPerson")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    val link = model.link
    val data = model.linkData
    val key = initial?.id ?: "new"
    var kind by draft.kept("kind") { mutableStateOf(initial?.kind ?: DateKind.BIRTHDAY) }
    var title by draft.saved("title") { mutableStateOf(initial?.title.orEmpty()) }
    var month by draft.saved("month") { mutableStateOf(initial?.month?.toString().orEmpty()) }
    var day by draft.saved("day") { mutableStateOf(initial?.day?.toString().orEmpty()) }
    var year by draft.saved("year") { mutableStateOf(initial?.year?.toString().orEmpty()) }
    var annual by draft.kept("annual") { mutableStateOf(initial?.annual ?: true) }
    var personId by draft.kept("personId") { mutableStateOf(initial?.personId ?: presetPerson) }
    var partnerId by draft.kept("partnerId") { mutableStateOf(initial?.partnerId) }
    var note by draft.saved("note") { mutableStateOf(initial?.note.orEmpty()) }
    var message by remember(key) { mutableStateOf<String?>(null) }
    var remind by draft.kept("remind") { mutableStateOf<Int?>(null) }
    var more by draft.saved("more") { mutableStateOf(initial != null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    FormStack {
        if (initial == null) PixelTitle("Add a date")
        PixelField(title, { title = it.take(LinkRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Title", singleLine = true, large = true, keyboardOptions = sentenceKeys)
        Column {
            FormSetting("Kind", kind.label, editing, { editing = it }) {
                PixelChoice(DateKind.entries.toList(), kind, { it?.label ?: "" }, { k -> if (k != null) { kind = k; if (title.isBlank() || DateKind.entries.any { it.label == title }) title = k.label; editing = null } }, label = "Kind", key = accent)
            }
            FormSetting("Date", listOfNotNull(listOfNotNull(month.toIntOrNull()?.takeIf { it in 1..12 }?.let { Calendars.monthName(it, short = true) }, day.takeIf { it.isNotBlank() }).joinToString(" ").takeIf { it.isNotEmpty() }, year.takeIf { it.isNotBlank() }).joinToString(", "), editing, { editing = it }) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelDropdown((1..12).toList(), month.toIntOrNull(), { m -> if (m == null) "" else Calendars.monthName(m, short = true) }, { m -> if (m != null) month = m.toString() }, Modifier.weight(1.2f), key = accent, label = "Month")
                    DigitsField(day, { day = it }, 2, Modifier.weight(0.8f), label = "Day")
                    DigitsField(year, { year = it }, 4, Modifier.weight(1f), label = "Year", placeholder = "unknown")
                }
            }
        }
        FormDisclosure("Additional details", more, { more = !more }) {
            Column {
                ToggleRow("Every year", annual) { annual = it }
                val people = data.people.filter { !it.archived || it.id == personId }
                if (people.isNotEmpty()) FormSetting("Person", people.firstOrNull { it.id == personId }?.let(LinkRules::displayName) ?: "No one", editing, { editing = it }) {
                    PersonPicker(people, personId) { personId = it; partnerId = null; editing = null }
                }
                val partners = personId?.let { id -> LinkRules.partnersOf(data, id) }.orEmpty()
                if (kind == DateKind.ANNIVERSARY && partners.size > 1) {
                    FormSetting("Together with", partners.firstOrNull { it.id == partnerId }?.let(LinkRules::displayName) ?: "Just them", editing, { editing = it }) {
                        PixelChoice(listOf<String?>(null) + partners.map { it.id }, partnerId, { id -> partners.firstOrNull { it.id == id }?.let(LinkRules::displayName) ?: "Just them" }, { partnerId = it; editing = null }, label = "Together with", key = accent)
                    }
                }
                FormSetting("Note", note, editing, { editing = it }) {
                    PixelField(note, { note = it.take(LinkRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note", singleLine = true, keyboardOptions = sentenceKeys)
                }
                val saved = if (initial != null) data.dates.firstOrNull { it.id == initial.id }?.remindDays else remind
                FormSetting("Remind me", saved?.let(::remindLabel) ?: "No", editing, { editing = it }) {
                    PixelChoice(
                        listOf<Int?>(null) + LinkRules.REMIND_PRESETS, saved, { n -> if (n == null) "No" else remindLabel(n) },
                        { n -> if (initial != null) link.setDateRemind(initial.id, n) else remind = n; editing = null }, label = "Remind me", key = accent,
                    )
                }
            }
        }
        FormSave(if (initial == null) "Add" else "Save", {
            val m = month.toIntOrNull(); val d = day.toIntOrNull()
            if (m == null || d == null) { message = "Write the day and the month as numbers."; model.refused("Write the day and the month as numbers.") } // copy-ok: result
            else {
                val out = if (initial == null) link.addDate(kind, title, m, d, year.toIntOrNull(), annual, personId, note, remind, partnerId)
                else link.updateDate(initial.copy(kind = kind, title = title, month = m, day = d, year = year.toIntOrNull(), annual = annual, personId = personId, note = note, partnerId = partnerId))
                if (out.record == null) (out.refused ?: "Not saved. Check the fields and try again.").let { message = it; model.refused(it) }
                else {
                    message = null; model.saved()
                    onDone()
                }
            }
        }, accent, enabled = title.isNotBlank() && month.isNotBlank() && day.isNotBlank())
        if (title.isBlank() || month.isBlank() || day.isBlank()) Text("A title, a month and a day are needed.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (initial != null) PixelButton("Delete", {
            onDone()
            deleteDate(model, initial)
        }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonPicker(people: List<Person>, selected: String?, none: String = "No one", onPick: (String?) -> Unit) {
    if (people.isEmpty()) return
    var query by remember { mutableStateOf("") }
    val chosen = people.firstOrNull { it.id == selected }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelField(query, { query = it.take(30) }, Modifier.fillMaxWidth(), label = "Person", placeholder = chosen?.let { LinkRules.displayName(it) } ?: "Search to choose", singleLine = true)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            ChoiceChip(none, selected == null, { onPick(null) }, key = accent)
            chosen?.let { ChoiceChip(LinkRules.displayName(it), true, { onPick(null) }, key = accent) }
            val matches = people.filter { it.id != selected && (query.isNotBlank() || people.size <= 6) && (query.isBlank() || LinkRules.displayName(it).contains(query.trim(), ignoreCase = true)) }
            matches.sortedBy { LinkRules.displayName(it).lowercase() }.take(6).forEach { p -> ChoiceChip(LinkRules.displayName(p), false, { onPick(p.id); query = "" }, key = accent) }
        }
    }
}

internal const val REMINDERS_DONE = 1
internal const val REMINDERS_DATES = 2
internal const val REMINDERS_ADD_TODO = 3

internal fun remindLabel(days: Int) = when (days) { 0 -> "On the day"; 1 -> "1 day before"; 7 -> "A week before"; else -> "$days days before" }

@Composable
internal fun FollowUpOptions(model: AppModel, f: FollowUp, onDone: () -> Unit) {
    val link = model.link
    val data = model.linkData
    var title by remember(f.id) { mutableStateOf(f.title) }
    var due by remember(f.id) { mutableStateOf(f.due) }
    var note by remember(f.id) { mutableStateOf(f.note) }
    var personId by remember(f.id) { mutableStateOf(f.personId) }
    var message by remember(f.id) { mutableStateOf<String?>(null) }
    var more by remember(f.id) { mutableStateOf(f.note.isNotBlank() || f.personId != null) }
    var editing by remember(f.id) { mutableStateOf<String?>(null) }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        PixelField(title, { title = it.take(LinkRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Title", singleLine = true, large = true, keyboardOptions = sentenceKeys)
        Column {
            FormSetting("Day", due?.let { app.pokeplan.ui.AppFormats.date(it) }.orEmpty(), editing, { editing = it }) {
                DateField("Day", due, { due = it }, model.store.today, accent, optional = true)
            }
        }
        FormDisclosure("Additional details", more, { more = !more }) {
            Column {
                val people = data.people.filter { !it.archived || it.id == personId }
                if (people.isNotEmpty()) FormSetting("Person", people.firstOrNull { it.id == personId }?.let(LinkRules::displayName) ?: "No one", editing, { editing = it }) {
                    PersonPicker(people, personId) { personId = it; editing = null }
                }
                FormSetting("Note", note, editing, { editing = it }) {
                    PixelField(note, { note = it.take(LinkRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note", minLines = 2, keyboardOptions = sentenceKeys, long = true)
                }
            }
        }
        FormSave("Save", {
            val out = link.updateFollowUp(f.copy(title = title, due = due, note = note, personId = personId))
            if (out.record == null) (out.refused ?: "Not saved. Check the fields and try again.").let { message = it; model.refused(it) } else { model.saved(); onDone() }
        }, accent, enabled = title.isNotBlank())
        Actions {
            if (f.status == FollowUpStatus.OPEN && planTask(model, f) == null) PixelButton("Cancel it", { link.cancel(f.id); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Delete", {
                onDone()
                deleteFollowUp(model, f)
            }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        val task = planTask(model, f)
        if (data.settings.reminders && f.status == FollowUpStatus.OPEN && f.due != null && !f.converted) {
            val now = data.followUps.firstOrNull { it.id == f.id }?.remind == true
            PixelButton(if (now) "Reminder on" else "Remind me on the day", { link.setFollowUpRemind(f.id, !now) }, Modifier.fillMaxWidth(), if (now) accent else Pixel.InkSoft, compact = true)
        }
        if (canStart(model, Module.CARE)) PixelButton("Write about this", { startJournal(model, null, aboutPrompt(f.title)) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (f.status == FollowUpStatus.OPEN) {
            if (task == null) PixelButton("Make it a Plan task", { model.link.convertToPlan(f.id); model.haptic() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            else PixelButton("Stop linking to Plan", { model.store.unlinkTask(task.id) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkSettingsView(model: AppModel, onQuestions: () -> Unit) {
    val link = model.link
    val data = model.linkData
    app.pokeplan.ui.screens.SettingsSection {
        if (data.settings.postcardTrail) app.pokeplan.ui.screens.SettingSwitch("Friend Safari on each person", data.settings.safari) { link.setSafari(it) }
        app.pokeplan.ui.screens.MeLine("Slambook questions", "${app.pokeplan.link.ProfileKit.questionsOfSet(data.settings, app.pokeplan.link.ProfileKit.GENERAL).size}", onClick = onQuestions)
        app.pokeplan.ui.screens.SettingSwitch("Dates widget: show first names", data.settings.dateWidgetNames) { link.setDateWidgetNames(it) }
    }
    ArchiveCheckBox(model)
    app.pokeplan.ui.screens.InMe(model, if (data.settings.reminders) "On, ${app.pokeplan.ui.AppFormats.hour(data.settings.reminderHour)}" else "Off", data.settings.postcardTrail, app.pokeplan.ui.screens.Module.LINK.name in model.data.settings.lockedModules)
    app.pokeplan.ui.screens.CopyModulePrompt(model, app.pokeplan.ui.screens.Module.LINK)
}

internal fun deleteDate(model: AppModel, date: ImportantDate) {
    val before = model.linkData
    val label = LinkRules.dateTitle(before, date)
    model.link.deleteDate(date.id)
    model.offerUndo("Deleted: $label", model.link.undoTo(before))
}

internal fun deleteFollowUp(model: AppModel, f: FollowUp) {
    val before = model.linkData
    model.link.deleteFollowUp(f.id)
    model.offerUndo("Deleted: ${f.title}", model.link.undoTo(before))
}

internal fun completeFollowUp(model: AppModel, id: String, title: String) {
    val undo = model.link.undoTo(model.linkData)
    val out = model.link.complete(id)
    if (out.record == null) out.refused?.let(model::refused) else model.done("Done: $title", undo)
}
