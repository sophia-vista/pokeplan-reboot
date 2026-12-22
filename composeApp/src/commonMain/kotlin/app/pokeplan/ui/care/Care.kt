package app.pokeplan.ui.care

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
import app.pokeplan.ui.theme.drawPixelDisc
import app.pokeplan.ui.theme.drawPixelRing

import app.pokeplan.ui.theme.ModuleAccent
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import app.pokeplan.care.CareRules
import app.pokeplan.care.Emotion
import app.pokeplan.care.Skill
import app.pokeplan.care.Skills
import app.pokeplan.care.Visitors
import app.pokeplan.core.dex.Dex
import app.pokeplan.app.BuddyReaction
import app.pokeplan.app.BuddyScene
import app.pokeplan.ui.Sfx
import androidx.compose.foundation.clickable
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
import app.pokeplan.ui.screens.BuddyStage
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
import app.pokeplan.ui.screens.VisitorScene
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.screens.short

enum class CareSection(val label: String, val icon: String) {
    ROUTINES("Routines", "oaks-parcel"), CALM("Calm", "soothe-bell"), DREAM("Dream", "town-map"),
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun CareScreen(model: AppModel, openPokemon: (String) -> Unit = {}) {
    val section = model.careSection
    val page = model.carePage
    // A page inside a place (a skill's guide, Care Play) closes first; then a CARE page; the place's Back leaves Care.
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
                // Dream keeps its own name (CARE.md); the other sections stay under Care.
                null -> if (section == CareSection.DREAM) section.label else Module.CARE.label
                is CarePage.CheckIn -> "Check in"
                is CarePage.Write -> "Write"
                is CarePage.Day -> page.day.dayMonth()
                CarePage.Visitors -> "Visitors"
            },
            mark = { app.pokeplan.ui.screens.ModuleMark(Module.CARE) }, onBack = back, color = Module.CARE.look.header,
            // Nothing to confirm on Check in (it saves by itself): Done only closes the page.
            trailing = { if (page is CarePage.CheckIn) PixelButton("Done", { model.carePage = page.from }, color = Pixel.InkSoft, compact = true) else CareMenuKey(model) },
        )
        UpProvider(up) {
            when (page) {
                is CarePage.CheckIn -> CheckInPage(model, page)
                is CarePage.Write -> WritePage(model, page)
                is CarePage.Day -> androidx.compose.runtime.key(page.day) { DayPage(model, page) }
                CarePage.Visitors -> CareScroll { DreamView(model, openPokemon, visitors = true) }
                null -> ScreenSwitch(section) { shown -> SectionPage(model, shown, openPokemon) }
            }
        }
    }
}

@Composable
private fun SectionPage(model: AppModel, page: CareSection?, openPokemon: (String) -> Unit) {
    // Journal search sits behind the pull-down at the top of the page (DESIGN_SYSTEM 12B), live only on Dream.
    val scroll = rememberScrollState()
    var journalQuery by remember { mutableStateOf("") }
    val reveal = app.pokeplan.ui.screens.rememberPullReveal(scroll, keepOpen = { journalQuery.isNotBlank() }, onClose = { journalQuery = "" })
    val pulling = page == CareSection.DREAM && model.careData.journal.size > 3
    LaunchedEffect(pulling) { if (!pulling) reveal.close() }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().then(if (pulling) Modifier.pullReveal(reveal) else Modifier).verticalScroll(scroll).pageFrame(),
        ) {
            if (pulling) PullRevealSlot(reveal, model.data.settings.reduceMotion) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelField(journalQuery, { journalQuery = it.take(60) }, Modifier.weight(1f), singleLine = true, placeholder = "Search the journal")
                    PixelIconButton("close", "Close search", reveal::close)
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                when (page) {
                    null -> TodayView(model, openPokemon)
                    CareSection.ROUTINES -> RoutinesView(model)
                    CareSection.CALM -> CalmView(model)
                    CareSection.DREAM -> DreamView(model, openPokemon) {
                        if (pulling && !reveal.open) PixelButton("Search the journal", reveal::show, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                        DreamDays(model, journalQuery, reveal::close)
                    }
                }
            }
        }
        if (page == CareSection.DREAM) WritingFoot(model)
    }
}

@Composable
private fun CareMenuKey(model: AppModel) {
    val tint = ModuleAccent.CARE.accent
    val sections = CareSection.entries.map { MenuEntry(it.name, it.icon, it.label, tint = tint) }
    ModuleMenuKey(model, Module.CARE, sections, model.careSection?.name) { key -> model.carePage = null; model.careSection = key?.let(CareSection::valueOf) }
}

@Composable
private fun TodayView(model: AppModel, openPokemon: (String) -> Unit) {
    val care = model.care
    val data = model.careData
    val today = care.todayRoutines()
    val done = today.count { it.doneOn(care.today) }
    var open by remember { mutableStateOf<String?>(null) }
    CareBuddy(model, openPokemon)
    FirstRecordEgg(model, app.pokeplan.app.Tutorials.CARE_BREATH, data.routines.size + data.breaks.size + data.practices.size + data.diary.size + data.journal.size)
    if (today.isEmpty()) {
        EmptyState(
            if (data.routines.none { !it.archived }) "No routines yet" else "Nothing planned for today",
            action = "Add a routine" to { model.careSection = CareSection.ROUTINES }, sleeper = true,
        )
    } else TextBox {
        Column {
            SectionLabel(if (done == 0) "Today" else "$done done today", icon = CareSection.ROUTINES.icon)
            today.forEachIndexed { i, r ->
                if (i > 0) HorizontalDivider(color = Pixel.Border)
                RoutineLine(model, r, onToday = true) { open = if (open == r.id) null else r.id }
                if (open == r.id) RoutineOptions(model, r, framed = false) { open = null }
            }
        }
    }
    MoodRow(model)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton("Calm", { model.careSection = CareSection.CALM }, Modifier.weight(1f), ModuleAccent.CARE.accent, main = true)
        PixelButton("Write", { model.carePage = CarePage.Write() }, Modifier.weight(1f), Pixel.InkSoft)
    }
    app.pokeplan.ui.pokemon.MethodPanel(model, app.pokeplan.core.life.LifeModule.CARE, line = true)
    CarePartyPanel(model, openPokemon)
}

@Composable
private fun CalmView(model: AppModel) {
    var skillId by remember { mutableStateOf<String?>(null) }
    val skill = skillId?.let { Skills.byId(it) }
    if (skill != null) { UpTo { skillId = null }; SkillGuide(model, skill) { skillId = null }; return }
    CalmBreakView(model)
    if (model.calmBreakStartedAt == null) SkillsList(model) { skillId = it }
}

@Composable
private fun CareBuddy(model: AppModel, openPokemon: (String) -> Unit) {
    val store = model.store
    val data = model.data
    // The scene comes first even before CARE has a lead of its own: the buddy stands in, as in Dream.
    val buddy = store.careBuddy ?: data.player.buddy ?: return
    BuddyStage(
        buddy = buddy, scene = CARE_SPRING, darkness = BuddyScene.darkness(store.now.hour, store.now.minute),
        progress = store.levelProgress(buddy), event = store.buddyEvent(care = true),
        calm = data.settings.reduceMotion, resting = data.focus != null,
        onPet = { avoid -> store.pet(buddy.id); model.cry(buddy); BuddyReaction.pet(buddy, store.now.hour, avoid = avoid) },
        onOpen = { openPokemon(buddy.id) }, onHaptic = { model.haptic() },
        onEvent = { model.cry(buddy) },
        celebrated = model.celebratedAt, onCelebrated = { model.celebratedAt = it },
        compact = true, pixel = springPixel(), drop = SPRING_SHORT,
    )
}

@Composable
private fun RoutineLine(model: AppModel, routine: Routine, day: LocalDate = model.care.today, onToday: Boolean = false, onOpen: (() -> Unit)? = null) {
    val care = model.care
    val isToday = day == care.today
    val done = routine.doneOn(day)
    val skipped = routine.skippedOn(day)
    val due = routine.isDueOn(day)
    Row(
        Modifier.fillMaxWidth()
            .let { if (onOpen != null) it.clickable(onClickLabel = "Show options", role = Role.Button, onClick = onOpen) else it }
            .padding(vertical = Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            routine.archived || !due -> Unit
            done -> TickButton("Undo", { care.undoRoutine(routine.id, day) }, Pixel.Green, done = true)
            skipped -> PixelIconButton("undo", "Bring back", { care.unskipRoutine(routine.id, day) }, Pixel.InkSoft)
            else -> TickButton("Done", { model.confirmFeel(Sfx.SELECT); care.completeRoutine(routine.id, day) })
        }
        Column(Modifier.weight(1f)) {
            Text(routine.title, style = MaterialTheme.typography.bodyLarge)
            val state = if (done) (if (isToday && !onToday) "Done today" else "Done") else if (skipped) "Skipped" else null
            Text(
                // Today's rows name only the state and the time: every one of them is for today.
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
    else -> DayOfWeek.entries.filter { it in days }.joinToString(" ") { dayNames[it.ordinal] }
}

private val WEEKDAYS = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutinesView(model: AppModel) {
    val care = model.care
    val data = model.careData
    var title by rememberSaveable { mutableStateOf("") }
    var more by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(data.routines.none { !it.archived }) }
    var time by remember { mutableStateOf<LocalTime?>(null) }
    var days by remember { mutableStateOf(emptySet<DayOfWeek>()) }
    var open by remember { mutableStateOf<String?>(null) }
    var yesterday by remember { mutableStateOf(false) }
    val shownDay = if (yesterday) care.today.minus(DatePeriod(days = 1)) else care.today
    fun add() {
        if (title.isBlank()) return
        care.addRoutine(title, time, days)
        title = ""; more = false; time = null; days = emptySet(); adding = false
    }

    val (archived, active) = data.routines.partition { it.archived }
    SectionGroup {
        if (!adding) PixelButton("Add routine", { adding = true }, Modifier.fillMaxWidth(), ModuleAccent.CARE.accent, main = true)
        else FormBox {
            FormStack {
                PixelField(
                    title, { title = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, label = "New routine",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                )
                FormDisclosure("Additional details", more, { more = !more }) { RoutineFields(time, { time = it }, days, { days = it }) }
                FormSave("Add routine", ::add, ModuleAccent.CARE.accent, enabled = title.isNotBlank())
            }
        }

        if (active.isEmpty()) EmptyState("No routines yet", icon = CareSection.ROUTINES.icon, addAbove = "Add a routine")
        val sorted = active.sortedWith(compareBy(nullsLast()) { it.time })
        if (sorted.isNotEmpty()) TextBox {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    TabButton("Today", !yesterday, { yesterday = false }, Modifier.weight(1f))
                    TabButton("Yesterday", yesterday, { yesterday = true }, Modifier.weight(1f))
                }
                val (done, planned) = care.routineCount(shownDay)
                if (planned > 0) SectionLabel(if (yesterday) "$done of $planned yesterday" else "$done of $planned today")
                sorted.forEachIndexed { i, r ->
                    if (i > 0) HorizontalDivider(color = Pixel.Border)
                    RoutineLine(model, r, shownDay) { open = if (open == r.id) null else r.id }
                    if (open == r.id) RoutineOptions(model, r, framed = false) { open = null }
                }
            }
        }
    }
    if (archived.isNotEmpty()) {
        SectionLabel("Put away")
        TextBox {
            Column {
                archived.forEachIndexed { i, r ->
                    if (i > 0) HorizontalDivider(color = Pixel.Border)
                    RoutineLine(model, r) { open = if (open == r.id) null else r.id }
                    if (open == r.id) RoutineOptions(model, r, framed = false) { open = null }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutineFields(time: LocalTime?, onTime: (LocalTime?) -> Unit, days: Set<DayOfWeek>, onDays: (Set<DayOfWeek>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelTimeField(time, onTime, ModuleAccent.CARE.accent, label = "Time", noneLabel = "No time")
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            FormLabel("Days")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                DayOfWeek.entries.forEach { d -> TabButton(dayNames[d.ordinal], d in days, { onDays(if (d in days) days - d else days + d) }) }
            }
        }
    }
}

@Composable
internal fun RoutineOptions(model: AppModel, routine: Routine, startEditing: Boolean = false, framed: Boolean = true, onDone: () -> Unit) {
    var asking by remember { mutableStateOf(false) }
    var editing by remember(routine.id) { mutableStateOf(startEditing) }
    var title by remember(routine.id) { mutableStateOf(routine.title) }
    var time by remember(routine.id) { mutableStateOf(routine.time) }
    var days by remember(routine.id) { mutableStateOf(routine.days) }
    if (editing) {
        val body: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelField(
                    title, { title = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, label = "Edit routine",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                )
                RoutineFields(time, { time = it }, days, { days = it })
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    PixelIconButton("check", "Save", { model.care.updateRoutine(routine.copy(title = title.trim(), time = time, days = days)); editing = false; onDone() }, enabled = title.isNotBlank())
                    PixelIconButton("close", "Cancel", { editing = false; title = routine.title; time = routine.time; days = routine.days }, Pixel.InkSoft)
                }
            }
        }
        if (framed) TextBox { body() } else Box(Modifier.padding(vertical = Spacing.S)) { body() }
        return
    }
    val today = model.care.today
    if (!asking && !routine.archived && routine.isDueOn(today) && !routine.doneOn(today) && !routine.skippedOn(today)) {
        PixelButton("Skip today", { model.care.skipRoutine(routine.id); onDone() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        if (asking) {
            Text("Delete it and its history?", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
            PixelIconButton("trash", "Delete", { model.care.deleteRoutine(routine.id); onDone() }, Pixel.Danger)
            PixelButton("Keep", { asking = false }, color = Pixel.InkSoft, compact = true)
        } else {
            PixelIconButton("pencil", "Edit", { editing = true }, Pixel.Tone)
            PixelButton(if (routine.archived) "Bring back" else "Put away", { model.care.archiveRoutine(routine.id, !routine.archived); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelIconButton("trash", "Delete", { asking = true }, Pixel.InkSoft)
        }
    }
}

private const val BREATHE_IN_MILLIS = 4_000
private const val BREATH_MILLIS = 10_000

@Composable
private fun CalmBreakView(model: AppModel) {
    val care = model.care
    val reduce = model.data.settings.reduceMotion
    var seconds by model::calmBreakSeconds
    var startedAt by model::calmBreakStartedAt
    var result by remember { mutableStateOf<String?>(null) }
    val buddy = model.store.careBuddy
    var wake by remember { mutableStateOf(0) }
    var waking by remember { mutableStateOf(false) }
    var breathing by remember { mutableStateOf(false) }

    fun finish(length: Int) {
        val short = length < CareRules.BREAK_MIN_SECONDS
        val paid = care.finishCalmBreak(length).isNotEmpty()
        startedAt = null
        buddy?.let { model.cry(it) }
        if (paid) model.effect(Sfx.CALM_BREAK_END)
        if (!reduce) { waking = true; wake++ }
        result = when {
            paid -> "A calm break, done. Well rested."
            short -> "That one was under a minute, so it doesn't earn anything. It still counts in Trends." // copy-ok: result
            else -> "This one earned nothing this time. It still counts in Trends." // copy-ok: result
        }
    }

    val start = startedAt
    val elapsed = if (start == null) 0L else (model.now - start).coerceAtLeast(0)
    val timeUp = start != null && elapsed >= seconds * 1000L
    LaunchedEffect(timeUp) { if (timeUp) { if (elapsed > (seconds + 600) * 1000L) startedAt = null else finish(seconds) } }

    val breath = if (start == null) -1L else elapsed / BREATH_MILLIS
    LaunchedEffect(breath) { if (breath >= 0 && !reduce) { breathing = true; wake++ } }
    val pixel = springPixel()
    if (buddy != null) Box(Modifier.fillMaxWidth().height(200.dp).clip(PixelShape).border(1.dp, Pixel.Border, PixelShape)) {
        SceneImage(CARE_SPRING, Modifier.matchParentSize(), scale = pixel, drop = SPRING_SHORT)
        AnimatedSprite(
            buddy.form.id, buddy.isShiny, if (start != null) "${buddy.nickname}, resting" else buddy.nickname,
            Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.XXL).clickable(enabled = start == null, onClickLabel = "Hear ${buddy.nickname}", role = Role.Button) {
                model.haptic(); model.cry(buddy)
                if (!reduce) { waking = true; wake++ }
            },
            size = 120.dp, animate = !reduce, fixedScale = pixel,
            action = when {
                start != null && breathing -> SpriteAction.DEEP_BREATH
                start != null -> SpriteAction.SLEEP
                waking -> SpriteAction.WAKE
                else -> SpriteAction.IDLE
            },
            actionKey = wake, onActionDone = { waking = false; breathing = false }, cosmetic = CosmeticForms.artKey(buddy),
        )
        if (start != null) StatusIcon(StatusKind.SLEEP, pixel, Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.XXL + 96.dp).offset(x = 36.dp), loop = true, animate = !reduce)
    }
    if (start == null) {
        result?.let { line -> TextBox { Text(line, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }
        FormBox {
            FormStack {
                PixelChoice(listOf(60, 120), seconds, { if (it == 60) "1 minute" else "2 minutes" }, { s -> if (s != null) seconds = s }, label = "How long", key = ModuleAccent.CARE.accent)
                FormSave("Start", { result = null; waking = false; model.haptic(); model.effect(Sfx.CALM_BREAK_START); startedAt = model.now }, ModuleAccent.CARE.accent)
            }
        }
    } else {
        val inhale = elapsed % BREATH_MILLIS < BREATHE_IN_MILLIS
        val left = (seconds - (elapsed / 1000).toInt()).coerceAtLeast(0)
        TextBox {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                BreathCircle(inhale, still = reduce)
                Text(if (inhale) "Breathe in" else "Breathe out", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text("${left / 60}:${(left % 60).toString().padStart(2, '0')} left", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                PixelButton("End now", { finish((elapsed / 1000).toInt()) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            }
        }
    }
}

@Composable
private fun BreathCircle(inhale: Boolean, still: Boolean) {
    val target = if (still || inhale) 1f else 0.55f
    val scale by animateFloatAsState(target, tween(if (still) 0 else if (inhale) BREATHE_IN_MILLIS else BREATH_MILLIS - BREATHE_IN_MILLIS))
    val fill = Pixel.Tone.copy(alpha = 0.18f)
    val edge = Pixel.Tone
    Canvas(Modifier.size(160.dp).semantics { contentDescription = if (inhale) "Breathe in" else "Breathe out" }) {
        val radius = size.minDimension / 2 * (if (still) 0.8f else scale)
        val center = Offset(size.width / 2, size.height / 2)
        drawPixelDisc(fill, center, radius)
        drawPixelRing(edge, center, radius, 4.dp.toPx())
    }
}


@Composable
private fun SkillsList(model: AppModel, onOpen: (String) -> Unit) {
    model.careData
    val practised = model.care.practisedToday()
    app.pokeplan.care.SkillGroup.entries.forEach { group ->
        SectionLabel(group.label)
        TextBox {
            Column {
                Skills.inGroup(group).forEachIndexed { i, k ->
                    if (i > 0) HorizontalDivider(color = Pixel.Border)
                    Column(
                        Modifier.fillMaxWidth().clickable(onClickLabel = "Open ${k.name}", role = Role.Button) { onOpen(k.id) }.padding(vertical = Spacing.S),
                    ) {
                        Text(k.name, style = MaterialTheme.typography.bodyLarge)
                        Text(if (k.id in practised) "Practised today" else k.use, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillGuide(model: AppModel, skill: Skill, onClose: () -> Unit) {
    val care = model.care
    model.careData
    val practised = skill.id in care.practisedToday()
    var page by remember(skill.id) { mutableStateOf(0) }
    // What you type on a step stays on this page of the walk-through only: never saved, logged or sent (skills responses are private).
    val answers = remember(skill.id) { mutableStateMapOf<Int, String>() }
    val steps = skill.steps.size
    val end = steps + 1
    val where = when (page) { 0 -> skill.name; end -> "${skill.name}: the last page"; else -> "${skill.name}: step $page of $steps" }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelBar(page.toFloat() / end, color = Pixel.Tone, label = where)
            when (page) {
                0 -> {
                    Text(skill.name, style = MaterialTheme.typography.titleLarge)
                    Text(skill.group.label, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    Text(skill.use, style = MaterialTheme.typography.bodyLarge)
                    Text("From ${skill.source}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                end -> {
                    Text(if (skill.calmBreak) "Ready to breathe?" else "That was the last step.", style = MaterialTheme.typography.titleLarge) // copy-ok: result
                    if (practised) Text("Practised today.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                else -> {
                    Text("Step $page", style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
                    val step = skill.steps[page - 1]
                    Text(step.text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    step.detail?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                    step.prompt?.let { ask ->
                        PixelField(
                            answers[page] ?: "", { answers[page] = it.take(280) }, Modifier.fillMaxWidth(), label = ask,
                            helper = "Only for you, on this page. Nothing is saved.", minLines = 2,
                        )
                    }
                }
            }
            if (page == end) {
                if (skill.calmBreak) PixelButton("Start the breathing", onClose, Modifier.fillMaxWidth(), ModuleAccent.CARE.accent, main = true)
                else PixelButton(if (practised) "Practised again" else "I practised this", { model.effect(Sfx.LEARN); model.haptic(); care.practiseSkill(skill.id); onClose() }, Modifier.fillMaxWidth(), ModuleAccent.CARE.accent)
            } else PixelButton(if (page == 0) "Begin" else "Next", { model.haptic(); page++ }, Modifier.fillMaxWidth(), ModuleAccent.CARE.accent, main = true)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                if (page > 0) PixelButton("Back", { page-- }, color = Pixel.InkSoft, compact = true)
                PixelButton("All skills", onClose, color = Pixel.InkSoft, compact = true)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun JournalEditor(model: AppModel, e: JournalEntry, onDelete: () -> Unit, onDone: () -> Unit) {
    var text by remember(e.id) { mutableStateOf(e.text) }
    var at by remember(e.id) { mutableStateOf(e.atMillis) }
    var tags by remember(e.id) { mutableStateOf(e.tags) }
    FormBox {
        FormStack {
            PixelField(text, { text = it.take(5_000) }, Modifier.fillMaxWidth(), minLines = 4, label = "Entry", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            FormGroup {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    FormLabel("Tags")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        JOURNAL_TAGS.forEach { t -> TabButton(t, t in tags, { tags = if (t in tags) tags - t else tags + t }) }
                    }
                }
                PixelMomentField(at, { at = it }, model.store.nowMillis, ModuleAccent.CARE.accent, label = "Written")
            }
            // Other records tied to this entry (REP-121). Only the ids are stored, and they show this entry as "Journal entry" and its date, never its text.
            FormGroup { LinkedRecordsSection(model, RecordRef(RecordRef.JOURNAL, e.id), listOf(RecordRef.MEMORY, RecordRef.EVENT, RecordRef.BILL, RecordRef.CHORE, RecordRef.ACTIVITY)) }
            // A memory started from this entry carries its day only, never its text (REP-121).
            if (canStart(model, app.pokeplan.ui.screens.Module.LINK)) PixelButton(
                "Make it a memory",
                { startMemory(model, RecordRef(RecordRef.JOURNAL, e.id), journalMemoryPreset(e.day)) },
                Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Cancel", onDone, Modifier.weight(1f), Pixel.InkSoft)
                PixelButton("Delete", onDelete, Modifier.weight(1f), Pixel.InkSoft)
                FormSave("Save", { model.care.editEntry(e.id, text, at, tags); model.say("Saved."); onDone() }, ModuleAccent.CARE.accent, Modifier.weight(1f), enabled = text.isNotBlank())
            }
        }
    }
}

@Composable
internal fun CareTrendsView(model: AppModel) = app.pokeplan.ui.theme.ModuleTone(ModuleAccent.CARE) { TrendsView(model) }

@Composable
private fun TrendsView(model: AppModel) {
    val care = model.care
    model.careData
    var emotion by remember { mutableStateOf(Emotion.JOY) }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("The last 7 days")
            listOf(
                "Routines" to "${care.routinesLast7Days()}",
                "Skills" to "${care.skillsLast7Days()}",
                "Calm breaks" to "${care.calmMinutesLast7Days()} min",
                "Best week" to "${care.bestWeek()}",
            ).forEach { (label, value) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text(value, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
    val moods = care.moodDays(14)
    if (moods.any { it.second != null }) TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("How days felt")
            moods.filter { it.second != null }.asReversed().forEach { (day, level) ->
                val name = moodNames[level!! - 1]
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text("${day.dayMonth()}: $name", style = MaterialTheme.typography.bodyMedium)
                    PixelBar(level / 5f, Modifier.fillMaxWidth(), ModuleAccent.CARE.accent, label = name)
                }
            }
        }
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Feelings, week by week")
            val weeks = care.feelingWeeks(8)
            if (weeks.all { it.cards == 0 }) {
                Text("No ratings yet", style = MaterialTheme.typography.bodyLarge)
                return@Column
            }
            PixelDropdown(Emotion.entries.toList(), emotion, { it?.label ?: "" }, { e -> if (e != null) emotion = e }, Modifier.fillMaxWidth(), label = "Feeling")
            weeks.asReversed().filter { it.averages[emotion] != null }.forEach { w ->
                val avg = w.averages[emotion]
                val label = if (avg == null) "not rated" else "${emotion.label} ${(avg * 10).roundToInt() / 10.0} of 5, ${w.cards} card${if (w.cards == 1) "" else "s"}"
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text("Week of ${w.weekStart.dayMonth()}: $label", style = MaterialTheme.typography.bodyMedium)
                    if (avg != null) PixelBar((avg / 5).toFloat(), Modifier.fillMaxWidth(), Pixel.Tone, label = label)
                }
            }
        }
    }
}

internal val moodNames = listOf("Rough", "Low", "Okay", "Good", "Great")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoodKeys(chosen: Int?, key: Color = ModuleAccent.CARE.accent, onPick: (Int?) -> Unit) {
    // Five on one row, each as wide as its word needs, so the scale reads left to right.
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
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
        MoodKeys(mood, Pixel.InkSoft) { val before = model.careData; model.care.setMood(it); model.confirmFeel(Sfx.SELECT); model.offerUndo("Mood set") { model.care.restore(before) } }
        if (mood != null) PixelButton("Add more", { model.carePage = CarePage.CheckIn() }, color = Pixel.InkSoft, compact = true)
    }
}
