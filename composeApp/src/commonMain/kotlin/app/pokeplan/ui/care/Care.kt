package app.pokeplan.ui.care

import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.theme.GlyphKey
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import app.pokeplan.ui.SceneImage
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import kotlinx.datetime.toInstant
import kotlinx.datetime.LocalDateTime
import app.pokeplan.ui.integrations.journalMemoryPreset
import app.pokeplan.ui.link.MemoryPreset
import app.pokeplan.ui.integrations.startMemory
import app.pokeplan.ui.integrations.canStart
import app.pokeplan.ui.integrations.StartJournal
import app.pokeplan.ui.integrations.LinkedRecordsSection
import app.pokeplan.integrations.RecordRef
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Accordion

import app.pokeplan.ui.theme.ModuleAccent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.LocalDensity
import app.pokeplan.ui.StatusKind
import app.pokeplan.ui.StatusIcon
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.reward.RewardEngine
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import app.pokeplan.ui.BackHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.care.CareRules
import app.pokeplan.care.Emotion
import app.pokeplan.care.Skill
import app.pokeplan.care.Skills
import app.pokeplan.care.Visitors
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.Sfx
import androidx.compose.ui.semantics.Role
import app.pokeplan.ui.Sprite
import app.pokeplan.care.JournalEntry
import app.pokeplan.care.Prompts
import app.pokeplan.app.ExactInput
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.TimeZone
import app.pokeplan.care.Routine
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.PixelBar
import androidx.compose.ui.graphics.Color
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.theme.TextBox
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.LocalTime
import kotlin.math.roundToInt
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.plan.clock
import app.pokeplan.ui.pokemon.CarePartyPanel
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.FirstRecordEgg
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.SwipeRow
import app.pokeplan.ui.screens.PullRevealSlot
import app.pokeplan.ui.screens.pullReveal
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormDivider
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.MenuEntry
import app.pokeplan.ui.screens.MenuGrid
import app.pokeplan.ui.screens.ModuleMenuKey
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.PixelMomentField
import app.pokeplan.ui.screens.PixelTimeField
import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.UpProvider
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.rememberUpSlot
import app.pokeplan.ui.screens.StageGuest
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.PageTabs
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.ui.screens.VisitorScene
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.ModuleLeadStage
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.screens.short
import app.pokeplan.app.buddyEvent
import app.pokeplan.app.careBuddy

enum class CareSection(val label: String, val icon: String) {
    ROUTINES("Routines", "oaks-parcel"), CALM("Calm", "soothe-bell"), DREAM("Dream", "town-map"), HISTORY("History", "vs-recorder"),
    SETTINGS("Settings", "storage-key"),
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun CareScreen(model: AppModel, openPokemon: (String) -> Unit = {}) {
    val section = model.careSection
    val page = model.carePage
    val up = rememberUpSlot()
    val leave = {
        when {
            page != null -> model.backOr { model.carePage = page.from }
            section == null -> model.module = null
            else -> model.backOr { model.careSection = null }
        }
    }
    val back = { up.up?.invoke() ?: leave() }
    BackHandler(enabled = true, onBack = back)
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            when (page) {
                null -> section?.label ?: Module.CARE.label
                is CarePage.Edit -> if (page.id == null) "New routine" else "Edit routine"
                is CarePage.Steps -> "Steps"
                is CarePage.Skill -> "Skill"
                is CarePage.History -> "History"
                is CarePage.CheckIn -> "Check in"
                is CarePage.Write -> "Write"
                is CarePage.Day -> page.day.dayMonth()
                CarePage.Visitors -> "Visitors"
                is CarePage.Notebook -> "Notebook"
            },
            mark = if (page == null && section == null) ({ app.pokeplan.ui.screens.ModuleMark(Module.CARE) }) else null, onBack = back, color = Module.CARE.look.header,
            trailing = { if (page is CarePage.CheckIn) GlyphKey("check", "Done", { model.carePage = page.from }) else CareMenuKey(model) },
        )
        UpProvider(up) {
            when (page) {
                is CarePage.CheckIn -> CheckInPage(model, page)
                is CarePage.Write -> WritePage(model, page)
                is CarePage.Day -> androidx.compose.runtime.key(page.day) { DayPage(model, page) }
                is CarePage.History -> RoutineHistoryPage(model, page)
                CarePage.Visitors -> CareScroll { CareScene(model, openPokemon, CareStage.VISITORS) }
                is CarePage.Notebook -> NotebookPage(model)
                is CarePage.Edit -> androidx.compose.runtime.key(page.id) { RoutinePage(model, page) }
                is CarePage.Steps -> androidx.compose.runtime.key(page.id) { RoutineStepsPage(model, page) }
                is CarePage.Skill -> Skills.byId(page.id)?.let { skill -> SkillPage(model, skill) { model.carePage = page.from } }
                null -> if (section == CareSection.CALM && model.calmBreakStartedAt != null) BreathPage(model)
                else ScreenSwitch(section) { shown -> SectionPage(model, shown, openPokemon) }
            }
        }
    }
}

@Composable
private fun SectionPage(model: AppModel, page: CareSection?, openPokemon: (String) -> Unit) {
    val scroll = rememberScrollState()
    var journalQuery by remember { mutableStateOf("") }
    val reveal = app.pokeplan.ui.screens.rememberPullReveal(scroll, keepOpen = { journalQuery.isNotBlank() }, onClose = { journalQuery = "" })
    val pulling = page == CareSection.DREAM && model.careData.journal.size > 3
    LaunchedEffect(pulling) { if (!pulling) reveal.close() }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().then(if (pulling) Modifier.pullReveal(reveal) else Modifier).verticalScroll(scroll).pageFrame(),
        ) {
            if (pulling) PullRevealSlot(reveal, model.stillMotion()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelField(journalQuery, { journalQuery = it.take(60) }, Modifier.weight(1f), singleLine = true, placeholder = "Search the journal")
                    PixelIconButton("close", "Close search", reveal::close)
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                when (page) {
                    null -> TodayView(model, openPokemon)
                    CareSection.SETTINGS -> app.pokeplan.ui.screens.SettingsFrame(model, app.pokeplan.ui.screens.Module.CARE) { CareSettingsView(model) }
                    CareSection.HISTORY -> CareHistoryView(model)
                    CareSection.ROUTINES -> RoutinesView(model, openPokemon)
                    CareSection.CALM -> CalmView(model, openPokemon)
                    CareSection.DREAM -> CareScene(model, openPokemon, CareStage.DREAM) {
                        DreamDays(model, journalQuery, reveal::close)
                    }
                }
            }
        }
        if (page == CareSection.ROUTINES) RoutinesFoot(model)
        if (page == CareSection.DREAM) WritingFoot(model)
        if (page == CareSection.HISTORY) JournalExportFoot(model)
    }
}

@Composable
private fun CareMenuKey(model: AppModel) {
    val tint = ModuleAccent.CARE.accent
    val sections = CareSection.entries.map { MenuEntry(it.name, it.icon, it.label, tint = if (it == CareSection.SETTINGS) Pixel.InkSoft else tint) }
    ModuleMenuKey(model, Module.CARE, sections, model.careSection?.name) { key -> model.carePage = null; model.careSection = key?.let(CareSection::valueOf) }
}

@Composable
private fun TodayView(model: AppModel, openPokemon: (String) -> Unit) {
    val care = model.care
    val data = model.careData
    val today = care.todayRoutines()
    val done = today.count { it.doneOn(care.today) }
    var open by remember { mutableStateOf<String?>(null) }
    app.pokeplan.ui.screens.TodayStack(
        scene = {
            CareBuddy(model, openPokemon)
            FirstRecordEgg(model, app.pokeplan.app.Tutorials.CARE_BREATH, data.routines.size + data.breaks.size + data.practices.size + data.diary.size + data.journal.size)
        },
        today = {
            if (today.isEmpty()) {
                EmptyState(
                    if (data.routines.none { !it.archived }) "No routines yet" else "Nothing planned for today",
                    action = "Add routine" to { model.careSection = CareSection.ROUTINES }, sleeper = true,
                )
            } else app.pokeplan.ui.theme.LeadBox {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { SectionLabel("Today") }
                    if (done > 0) Text("$done done", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                Column {
                    today.forEachIndexed { i, r ->
                        if (i > 0) Rule()
                        SwipeRoutine(model, r) { RoutineLine(model, r, onToday = true) { open = if (open == r.id) null else r.id } }
                        if (open == r.id) RoutineOptions(model, r) { open = null }
                    }
                }
            }
        },
        actions = {
            TextBox {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    MoodRow(model)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PixelButton("Write", { model.carePage = CarePage.Write() }, Modifier.weight(1f), Pixel.InkSoft)
                        PixelButton("Calm", { model.careSection = CareSection.CALM }, Modifier.weight(1f), ModuleAccent.CARE.accent, main = true)
                    }
                }
            }
        },
        lines = {
            app.pokeplan.ui.pokemon.MethodPanel(model, app.pokeplan.core.life.LifeModule.CARE, line = true, found = false)
            CareFoundRows(model)
        },
        party = { if (model.data.player.partyOf(PartyIds.CARE).isNotEmpty()) CarePartyPanel(model, openPokemon) },
        found = { app.pokeplan.ui.pokemon.MethodPanel(model, app.pokeplan.core.life.LifeModule.CARE, found = true) },
    )
}

@Composable
private fun CalmView(model: AppModel, openPokemon: (String) -> Unit) {
    CalmStage(model, openPokemon)
    SkillsList(model) { model.carePage = CarePage.Skill(it) }
}

@Composable
private fun CareBuddy(model: AppModel, openPokemon: (String) -> Unit, height: Dp = FOREST_STAGE) {
    val store = model.store
    val buddy = store.careBuddy ?: model.data.player.buddy ?: return
    ModuleLeadStage(
        model, Module.CARE, buddy, store.buddyEvent(care = true), resting = model.data.focus != null || model.phoneQuiet,
        scene = CARE_FOREST, height = height, keep = FOREST_KEPT, openPokemon = openPokemon,
    )
}

private const val CARE_FOREST = "fa-healing-forest"

private val FOREST_STAGE = app.pokeplan.ui.theme.Sizes.TodayScene

private const val FOREST_KEPT = 200f / 336f

@Composable
private fun RoutineLine(model: AppModel, routine: Routine, day: LocalDate = model.care.today, onToday: Boolean = false, onOpen: (() -> Unit)? = null) {
    val care = model.care
    val isToday = day == care.today
    val done = routine.doneOn(day)
    val skipped = routine.skippedOn(day)
    val due = routine.isDueOn(day)
    Row(
        Modifier.fillMaxWidth()
            .let { if (onOpen != null) it.rowTap("Show options", onClick = onOpen) else it }
            .padding(vertical = Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            routine.archived || !due -> Unit
            done -> TickButton("Undo", { care.undoRoutine(routine.id, day) }, done = true)
            skipped -> PixelIconButton("undo", "Bring back", { care.unskipRoutine(routine.id, day) }, Pixel.InkSoft)
            else -> TickButton("Done", {
                care.completeRoutine(routine.id, day)
                model.done("Done: ${routine.title}") { care.undoRoutine(routine.id, day) }
            })
        }
        Column(Modifier.weight(1f)) {
            Text(routine.title, style = MaterialTheme.typography.bodyLarge)
            val state = if (done) (if (isToday && !onToday) "Done today" else "Done") else if (skipped) "Skipped" else null
            Text(
                if (onToday) listOfNotNull(state, routine.time?.let { clock(it) }).joinToString(", ").ifEmpty { "Any time" }
                else listOfNotNull(state, routine.time?.let { clock(it) }, routineDays(routine.days)).joinToString(", "),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private fun routineDays(days: Set<DayOfWeek>): String = when {
    days.isEmpty() || days.size == 7 -> "Every day"
    days == WEEKDAYS -> "Weekdays"
    else -> app.pokeplan.ui.AppFormats.display.week().filter { it in days }.joinToString(" ") { dayNames[it.ordinal] }
}

private val WEEKDAYS = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)

@Composable
private fun RoutinesView(model: AppModel, openPokemon: (String) -> Unit) {
    val care = model.care
    val data = model.careData
    var open by remember { mutableStateOf<String?>(null) }
    var yesterday by remember { mutableStateOf(false) }
    val shownDay = if (yesterday) care.today.minus(DatePeriod(days = 1)) else care.today
    val (archived, active) = data.routines.partition { it.archived }
    CareBuddy(model, openPokemon, app.pokeplan.ui.theme.Sizes.PageScene)
    SectionGroup {
        if (active.isEmpty()) FirstRoutineForm(model)
        val sorted = active.sortedWith(compareBy(nullsLast()) { it.time })
        val listed = if (yesterday) sorted.filter { it.isDueOn(shownDay) } else sorted
        if (sorted.isNotEmpty()) Column {
            PageTabs(listOf(false, true), yesterday, { if (it) "Yesterday" else "Today" }) { yesterday = it }
            val (done, planned) = care.routineCount(shownDay)
            if (planned > 0) SectionLabel(if (yesterday) "$done of $planned yesterday" else "$done of $planned today")
            if (listed.isEmpty()) Text("Nothing was due yesterday", Modifier.padding(vertical = Spacing.S), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            listed.forEachIndexed { i, r ->
                if (i > 0) Rule()
                SwipeRoutine(model, r) { RoutineLine(model, r, shownDay) { open = if (open == r.id) null else r.id } }
                if (open == r.id) RoutineOptions(model, r) { open = null }
            }
        }
    }
    if (archived.isNotEmpty()) {
        SectionLabel("Put away")
        TextBox {
            Column {
                archived.forEachIndexed { i, r ->
                    if (i > 0) Rule()
                    SwipeRoutine(model, r) { RoutineLine(model, r) { open = if (open == r.id) null else r.id } }
                    if (open == r.id) RoutineOptions(model, r) { open = null }
                }
            }
        }
    }
}

@Composable
private fun RoutinesFoot(model: AppModel) {
    if (model.careData.routines.none { !it.archived }) return
    PageFoot { PixelButton("Add routine", { model.carePage = CarePage.Edit() }, Modifier.weight(1f), ModuleAccent.CARE.accent, main = true) }
}

private fun deleteRoutine(model: AppModel, routine: Routine) {
    val before = model.careData
    model.care.deleteRoutine(routine.id)
    model.offerUndo("Deleted: ${routine.title}", model.care.undoTo(before))
}

@Composable
private fun SwipeRoutine(model: AppModel, routine: Routine, line: @Composable () -> Unit) {
    androidx.compose.runtime.key(routine.id) {
        SwipeRow({ deleteRoutine(model, routine) }, "Delete routine", model.stillMotion()) { line() }
    }
}

@Composable
internal fun RoutineOptions(model: AppModel, routine: Routine, onDone: () -> Unit) {
    val today = model.care.today
    if (!routine.archived && routine.steps.isNotEmpty()) {
        PixelButton("Go through ${routine.steps.size} ${if (routine.steps.size == 1) "step" else "steps"}", { onDone(); model.carePage = CarePage.Steps(routine.id) }, Modifier.fillMaxWidth(), ModuleAccent.CARE.accent)
    }
    if (!routine.archived && routine.isDueOn(today) && !routine.doneOn(today) && !routine.skippedOn(today)) {
        PixelButton("Skip today", { model.care.skipRoutine(routine.id); onDone() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        PixelIconButton("pencil", "Edit", { onDone(); model.carePage = CarePage.Edit(routine.id) }, Pixel.Tone)
        PixelButton("History", { onDone(); model.carePage = CarePage.History(routine.id, model.carePage) }, color = Pixel.InkSoft, compact = true)
        PixelButton(if (routine.archived) "Bring back" else "Put away", { model.care.archiveRoutine(routine.id, !routine.archived); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        PixelIconButton("trash", "Delete", {
            deleteRoutine(model, routine)
            onDone()
        }, Pixel.InkSoft)
    }
}

@Composable
private fun SkillsList(model: AppModel, onOpen: (String) -> Unit) {
    model.careData
    val practised = model.care.practisedToday()
    var openGroup by rememberSaveable { mutableStateOf<String?>(null) }
    SectionLabel("Skills")
    TextBox {
        Column {
            app.pokeplan.care.SkillGroup.entries.forEachIndexed { g, group ->
                if (g > 0) Rule()
                val shown = openGroup == group.label
                FormDisclosure(group.label, shown, { openGroup = if (shown) null else group.label }, detail = group.line) {
                    Column {
                        Skills.inGroup(group).forEach { k ->
                            Rule()
                            Column(
                                Modifier.fillMaxWidth().rowTap("Open ${k.name}") { onOpen(k.id) }.padding(vertical = Spacing.S),
                            ) {
                                Text(k.name, style = MaterialTheme.typography.bodyLarge)
                                Text(if (k.id in practised) "Practised today" else k.use, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun JournalEditor(model: AppModel, e: JournalEntry, onDelete: () -> Unit, onDone: () -> Unit) {
    val draft = model.formDraft("care:journal:${e.id}")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    var text by draft.kept("text") { mutableStateOf(e.text) }
    var at by draft.kept("at") { mutableStateOf(e.atMillis) }
    var tags by draft.kept("tags") { mutableStateOf(e.tags) }
    FormBox {
        FormStack {
            PixelField(text, { text = it.take(5_000) }, Modifier.fillMaxWidth(), minLines = 4, label = "Entry", long = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            FormGroup {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    FormLabel("Tags")
                    TagChips(model, tags) { tags = it }
                }
                PixelMomentField(at, { at = it }, model.store.nowMillis, ModuleAccent.CARE.accent, label = "Written")
            }
            FormGroup { LinkedRecordsSection(model, RecordRef(RecordRef.JOURNAL, e.id), listOf(RecordRef.MEMORY, RecordRef.EVENT, RecordRef.BILL, RecordRef.CHORE, RecordRef.ACTIVITY)) }
            if (canStart(model, app.pokeplan.ui.screens.Module.LINK)) PixelButton(
                "Make it a memory",
                { startMemory(model, RecordRef(RecordRef.JOURNAL, e.id), journalMemoryPreset(e.day)) },
                Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Delete", onDelete, Modifier.weight(1f), Pixel.InkSoft)
                FormSave("Save", { model.care.editEntry(e.id, text, at, tags); model.say("Saved."); onDone() }, ModuleAccent.CARE.accent, Modifier.weight(1f), enabled = text.isNotBlank())
            }
        }
    }
}

internal val moodNames = listOf("Rough", "Low", "Okay", "Good", "Great")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoodKeys(chosen: Int?, key: Color = ModuleAccent.CARE.accent, onPick: (Int?) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        moodNames.forEachIndexed { i, name ->
            val level = i + 1
            TabButton(name, chosen == level, { onPick(if (chosen == level) null else level) }, Modifier.weight(name.length + 2f), key = key, horizontal = Spacing.XS)
        }
    }
}

@Composable
private fun MoodRow(model: AppModel) {
    model.careData
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FormLabel("How is today?")
        val mood = model.care.diaryToday()?.mood
        MoodKeys(mood, Pixel.InkSoft) { val before = model.careData; model.care.setMood(it); model.confirmFeel(Sfx.SELECT); model.offerUndo("Mood set", model.care.undoTo(before)) }
        if (mood != null) PixelButton("Add more", { model.carePage = CarePage.CheckIn() }, color = Pixel.InkSoft, compact = true)
    }
}
