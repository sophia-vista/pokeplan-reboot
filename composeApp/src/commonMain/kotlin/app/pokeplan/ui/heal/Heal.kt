package app.pokeplan.ui.heal

import app.pokeplan.ui.screens.Headline
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import androidx.compose.runtime.LaunchedEffect
import app.pokeplan.ui.integrations.LinkedRecordsSection
import app.pokeplan.integrations.RecordRef
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.screens.StatRow
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.ModuleAccent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.pokeplan.heal.SourceKind
import app.pokeplan.kit.Check
import app.pokeplan.kit.Periods
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.screens.UpTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import app.pokeplan.ui.BackHandler
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.pokeplan.app.Tutorials
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.heal.ActivityRecord
import app.pokeplan.heal.ActivityType
import app.pokeplan.heal.DoseStatus
import app.pokeplan.heal.GoalKind
import app.pokeplan.heal.GoalStatus
import app.pokeplan.heal.HealKinds
import app.pokeplan.heal.HealInsights
import app.pokeplan.heal.InsightView
import app.pokeplan.heal.HealTrends
import app.pokeplan.heal.TrendView
import app.pokeplan.heal.HealRules
import app.pokeplan.heal.HealSettings
import app.pokeplan.heal.HealUnits
import app.pokeplan.heal.HydrationEntry
import app.pokeplan.heal.Measurement
import app.pokeplan.heal.Medication
import app.pokeplan.heal.MedicationStatus
import app.pokeplan.heal.SleepRecord
import app.pokeplan.heal.TodayMetric
import app.pokeplan.heal.FoodRules
import app.pokeplan.heal.MealSlot
import app.pokeplan.heal.Nutrient
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.heal.MeasureType
import app.pokeplan.heal.ReadingGroup
import app.pokeplan.heal.ReadingGroups
import app.pokeplan.heal.VitalType
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.Notice
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.DigitsField
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.ui.theme.PixelField
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.theme.ToggleRow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.math.roundToInt
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.pokemon.HealPartyPanel
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.FirstRecordEgg
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.MenuEntry
import app.pokeplan.ui.screens.MenuGrid
import app.pokeplan.ui.screens.ModuleMenuKey
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.ModuleLeadStage
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.PixelDatePicker
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.PixelDurationField
import app.pokeplan.ui.screens.PixelMomentField
import app.pokeplan.ui.screens.PixelTimeField
import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.screens.short

enum class HealSection(val label: String, val icon: String) {
    ACTIVITY("Activity", "x-speed"), WELLNESS("Body", "hp-up"), RECORDS("Records", "potion"),
    SETTINGS("Settings", "storage-key"), CONNECTIONS("Connections", "town-map");

    companion object {
        /** The side menu's places (HEAL.md "Today screen" order). Connections opens from Settings and from Today's read key. */
        val menu = listOf(ACTIVITY, WELLNESS, RECORDS, SETTINGS)
    }
}

private val zone: TimeZone get() = TimeZone.currentSystemDefault()
internal fun clockText(t: LocalTime) = app.pokeplan.ui.AppFormats.time(t)
private fun shift(t: LocalTime, minutes: Int): LocalTime { val m = ((t.hour * 60 + t.minute + minutes) % 1440 + 1440) % 1440; return LocalTime(m / 60, m % 60) }
private fun Long.localTime(): LocalTime = toLocalDateTime(zone).time
private fun momentText(millis: Long): String = millis.toLocalDateTime(zone).let { "${it.date.short()}, ${clockText(it.time)}" }
private fun exercisesText(drafts: List<ExerciseDraft>) = when (drafts.size) { 0 -> ""; 1 -> "1 exercise"; else -> "${drafts.size} exercises" }
private fun ml(v: Int) = if (v >= 1000) HealRules.format(v / 1000.0) + " L" else "$v ml"

internal fun healSubtitle(model: AppModel): String {
    val minutes = HealRules.activeMinutes(model.healData, model.store.today)
    return if (minutes == null) "activity, water, sleep" else HealRules.duration(minutes) + " active today"
}

@Composable
internal fun HealScreen(model: AppModel, openPokemon: (String) -> Unit = {}) {
    androidx.compose.runtime.CompositionLocalProvider(LocalHealOpen provides openPokemon) {
        ScreenSwitch(model.healSection, depth = { if (it == null) 0 else 1 }) { section -> HealPage(model, section, openPokemon) }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun HealPage(model: AppModel, section: HealSection?, openPokemon: (String) -> Unit) {
    if (section == null) {
        val toModules = { model.module = null }
        BackHandler(enabled = true, onBack = toModules)
        HealMenu(model, toModules, openPokemon)
        return
    }
    if (section == HealSection.WELLNESS && model.healWellnessTab == 5) {
        FoodView(model, openPokemon = openPokemon)
        return
    }
    if (section == HealSection.ACTIVITY && model.healGoalsOpen) {
        GoalsPage(model)
        return
    }
    val footed = section == HealSection.ACTIVITY || section == HealSection.RECORDS || section == HealSection.WELLNESS
    SectionScaffold(if (section == HealSection.WELLNESS) bodyTitle(model) else section.label, null, onBack = { model.healSection = null }, icon = section.icon, color = Module.HEAL.look.header, trailing = { HealMenuKey(model) }, scroll = !footed) {
        when (section) {
            HealSection.ACTIVITY -> ActivityView(model)
            HealSection.WELLNESS -> WellnessPlace(model)
            HealSection.RECORDS -> RecordsPlace(model)
            HealSection.CONNECTIONS -> HealConnectionsView(model)
            HealSection.SETTINGS -> app.pokeplan.ui.screens.SettingsFrame(model, app.pokeplan.ui.screens.Module.HEAL) { HealSettingsView(model) }
        }
    }
}

/** A metric's own page is headed by its name. */
private fun bodyTitle(model: AppModel) = when (model.healWellnessTab) {
    1 -> "Water"
    2 -> "Measures"
    3 -> if (model.healPeriodOpen) "Period" else model.healReadingGroup?.label ?: HealSection.WELLNESS.label
    4 -> "Sleep"
    else -> HealSection.WELLNESS.label
}

@Composable
private fun HealMenuKey(model: AppModel) {
    val sections = HealSection.menu.map { MenuEntry(it.name, it.icon, it.label, tint = if (it == HealSection.SETTINGS) Pixel.InkSoft else ModuleAccent.HEAL.accent) }
    ModuleMenuKey(model, Module.HEAL, sections, model.healSection?.name) { key -> model.healWellnessTab = 0; model.healAdd = false; model.healGoalsOpen = false; model.healSection = key?.let(HealSection::valueOf) }
}

@Composable
private fun HealMenu(model: AppModel, onBack: () -> Unit, openPokemon: (String) -> Unit) {
    val data = model.healData
    app.pokeplan.ui.screens.ModuleHome(Module.HEAL, onBack, { HealMenuKey(model) }, Modifier.verticalScroll(rememberScrollState()).pageFrame()) {
            val empty = nothingLogged(data)
            app.pokeplan.ui.screens.TodayStack(
                scene = {
                    HealScene(model, HealPlace.TODAY, app.pokeplan.ui.theme.Sizes.TodayScene)
                    FirstRecordEgg(model, Tutorials.HEAL_WALK, data.activities.size + data.hydration.size + data.sleep.size)
                },
                today = { if (empty) EmptyToday() else TodayList(model, HealRules.gentleIdeas(model.healData, model.store.today, model.data.settings.weekStart).firstOrNull()) },
                actions = {
                    if (empty) EmptyKeys(model)
                    HealRead(model)
                },
                lines = {
                    NextVisit(model)
                    WaitingLine(model)
                    app.pokeplan.ui.pokemon.LuresAtWork(model, app.pokeplan.core.life.LifeModule.HEAL)
                },
                party = { HealPartyPanel(model, openPokemon) },
                found = { app.pokeplan.ui.mint.OutbreakPanel(model, app.pokeplan.core.life.LifeModule.HEAL) },
            )
            val inset = app.pokeplan.ui.LocalOverlayInset.current
            if (inset > 0.dp) Spacer(Modifier.height(inset))
    }
}

@Composable
private fun NextVisit(model: AppModel) {
    val today = model.store.today
    val visit = model.healData.appointments.filter { it.day >= today }.minWithOrNull(compareBy({ it.day }, { it.time }))  ?: return
    Column {
        Rule()
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).rowTap("Open records") { model.healSection = HealSection.RECORDS },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            Text("Next visit", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text("${visit.name}, ${visit.day.short()} >", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
}

@Composable
internal fun HistoryRow(onClick: (() -> Unit)? = null, onClickLabel: String? = null, trail: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.defaultMinSize(minHeight = Spacing.Target).rowTap(onClickLabel, onClick = onClick) else it }.padding(vertical = Spacing.S),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Column(Modifier.weight(1f)) { content() }
        trail()
    }
}

/** The keys of an opened row: Edit and Delete, both neutral (the group's Add key leads). A row with no edit form passes a null [onEdit]. */
@Composable
internal fun RowKeys(onEdit: (() -> Unit)?, onDelete: () -> Unit) {
    Row(Modifier.padding(bottom = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        if (onEdit != null) PixelButton("Edit", onEdit, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        PixelButton("Delete", onDelete, Modifier.weight(1f), Pixel.InkSoft, compact = true)
    }
}

/** Body is one list of every metric (HEAL.md "How the pages look"); a line opens that metric's own view. */
@Composable
private fun WellnessPlace(model: AppModel) {
    val tab = model.healWellnessTab
    if (tab != 0 && tab != 5) UpTo { model.healWellnessTab = 0; model.healReadingGroup = null; model.healPeriodOpen = false; model.healAdd = false }
    when (tab) {
        1 -> { LaunchedEffect(Unit) { model.healAdd = false }; HydrationView(model) }
        2 -> BodyView(model)
        3 -> ReadingsView(model)
        4 -> SleepView(model)
        else -> WellnessOverview(model)
    }
}

/** Records opens on today's medications (HEAL.md "Records"); visits, symptoms and notes join below when they are built. */
@Composable
private fun RecordsPlace(model: AppModel) {
    var form by remember { mutableStateOf<RecordForm?>(null) }
    var query by remember { mutableStateOf("") }
    form?.let { RecordFormPage(model, it) { form = null }; return }
    MedicationView(model, query, { query = it }, { form = it }) { OtherRecords(model, query) { form = it } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivityView(model: AppModel) {
    val heal = model.heal
    var type by remember { mutableStateOf(ActivityType.WALK) }
    var minutes by remember { mutableStateOf<Int?>(30) }
    var endedAt by remember { mutableStateOf<Long?>(null) }
    var distance by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var more by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    if (adding) UpTo { adding = false }
    var message by remember { mutableStateOf<Pair<String, NoticeTone>?>(null) }
    var open by remember { mutableStateOf<String?>(null) }
    val weightUnit = model.healData.settings.weightUnit
    val drafts = remember { androidx.compose.runtime.mutableStateListOf<ExerciseDraft>() }
    var templateId by remember { mutableStateOf<String?>(null) }
    val usedNames = remember(model.healData.activities) { model.healData.activities.sortedByDescending { it.startMillis }.flatMap { a -> a.exercises.map { it.name } }.distinct() }
    // A link opened an exact activity (REP-122): take the request once and open that row.
    val wanted = model.openRequest?.takeIf { it.module == RecordRef.ACTIVITY }
    LaunchedEffect(wanted) { if (wanted != null) { open = wanted.id; model.openRequest = null } }
    fun save() {
        val km = distance.replace(',', '.').toDoubleOrNull()
        val out = heal.logActivity(type, minutes ?: 0, endedAtMillis = endedAt ?: model.store.nowMillis, distanceMeters = km?.let { (it * 1000).roundToInt() }, note = note, exercises = drafts.toLines(weightUnit), templateId = templateId)
        if (out.record == null) { message = (out.refused ?: "Not saved. Check the entry and try again.") to NoticeTone.WARNING; model.refusedSave(out.refused) }
        else { message = null; model.saved(); note = ""; distance = ""; more = false; endedAt = null; adding = false; drafts.clear(); templateId = null; model.effect(Sfx.HEAL) }
    }
    LaunchedEffect(model.healAdd) { if (model.healAdd) { adding = true; model.healAdd = false } }
    val activities = model.healData.activities
    val all = remember(activities) { activities.sortedByDescending { it.startMillis } }
    var shown by remember { mutableStateOf(PAGE) }
    LaunchedEffect(open) { val i = all.indexOfFirst { it.id == open }; if (i >= shown) shown = i + 1 }
    val savedTemplates = model.healData.workoutTemplates
    var showTemplates by remember { mutableStateOf(false) }
    FootedPage(
        foot = if (adding) null else ({
            if (savedTemplates.isNotEmpty()) PixelButton("Templates", { showTemplates = !showTemplates }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Add activity", { adding = true; showTemplates = false }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true)
        }),
    ) {
        if (adding) {
            OpenSection {
                FormStack {
                    Column {
                        if (savedTemplates.isNotEmpty()) FormSetting("Template", savedTemplates.firstOrNull { it.id == templateId }?.name ?: "None", editing, { editing = it }) {
                            PixelDropdown(
                                listOf<app.pokeplan.heal.WorkoutTemplate?>(null) + savedTemplates, savedTemplates.firstOrNull { it.id == templateId }, { it?.name ?: "None" },
                                { t -> templateId = t?.id; if (t != null) { type = t.type; minutes = t.minutes; drafts.clear(); drafts.addAll(t.exercises.toDrafts()); more = true }; editing = null },
                                Modifier.fillMaxWidth(), label = "From a template",
                            )
                        }
                        FormSetting("Activity", type.label, editing, { editing = it }) {
                            PixelDropdown(ActivityType.entries.toList(), type, { it?.label ?: "" }, { t -> if (t != null) type = t; editing = null }, Modifier.fillMaxWidth(), label = "What did you do?")
                        }
                        FormSetting("How long", minutes?.let { HealRules.duration(it) }.orEmpty(), editing, { editing = it }) {
                            PixelDurationField(minutes, { minutes = it }, ModuleAccent.HEAL.accent, label = "How long", presets = listOf(15, 30, 45, 60))
                        }
                    }
                    FormDisclosure("Additional details", more, { more = !more }) {
                        Column {
                            FormSetting("It ended", endedAt?.let { momentText(it) } ?: "Now", editing, { editing = it }) {
                                PixelMomentField(endedAt ?: model.store.nowMillis, { endedAt = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "It ended")
                            }
                            FormSetting("Distance", if (distance.isBlank()) "" else "$distance km", editing, { editing = it }) {
                                DecimalField(distance, { distance = it }, 7, Modifier.fillMaxWidth(), label = "Distance (km)")
                            }
                            FormSetting("Exercises", exercisesText(drafts), editing, { editing = it }) { ExercisesEditor(drafts, weightUnit, usedNames) }
                            FormSetting("Note", note, editing, { editing = it }) {
                                PixelField(note, { note = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                            }
                        }
                    }
                    FormSave("Save", ::save, ModuleAccent.HEAL.accent, enabled = (minutes ?: 0) > 0)
                    message?.let { (text, tone) -> Report(model, text, tone) }
                }
            }
            return@FootedPage
        }
        if (showTemplates && savedTemplates.isNotEmpty()) TemplateList(model)
        HealScene(model, HealPlace.ACTIVITY)
        ActivityWeek(model)
        InsightLine(model, InsightView.ACTIVITY)
        val today = model.store.today
        StartAgain(model, all)
        val longer = remember(model.healData, today) { HealTrends.of(TrendView.ACTIVITY, model.healData, today, HealTrends.WINDOW) != null }
        if (longer) Accordion("Longer view") { MetricChart(model, TrendView.ACTIVITY) }
        if (all.isEmpty()) EmptyState("Nothing logged yet.", icon = HealSection.ACTIVITY.icon)
        else Column {
            var month: Pair<Int, Int>? = null
            all.take(shown).forEach { a ->
                val of = a.day.year to a.day.month.ordinal
                if (of != month) {
                    month = of
                    SectionLabel(AppFormats.month(a.day) + if (a.day.year == today.year) "" else " ${a.day.year}")
                } else Rule()
                androidx.compose.runtime.key(a.id) {
                    app.pokeplan.ui.screens.SwipeRow({ deleteActivityRecord(model, a); if (open == a.id) open = null }, "Delete activity", model.stillMotion()) {
                        ActivityRow(model, a) { open = if (open == a.id) null else a.id }
                    }
                }
                if (open == a.id) ActivityOptions(model, a) { open = null }
            }
        }
        if (all.size > shown) ShowOlder { shown += PAGE }
        HealPokemon(model, app.pokeplan.core.life.PokemonMethod.POKE_RADAR, app.pokeplan.core.life.PokemonMethod.SAFARI_ZONE)
    }
}

@Composable
private fun StartAgain(model: AppModel, all: List<ActivityRecord>) {
    val recent = all.filter { it.source == SourceKind.MANUAL }.distinctBy { a -> againName(model, a) }.take(AGAIN_KEYS)
    if (recent.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelTitle("Start again")
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            recent.forEach { a ->
                val name = againName(model, a)
                PixelButton(name, {
                    val out = model.heal.repeatActivity(a)
                    val added = out.record
                    if (added == null) model.refusedSave(out.refused)
                    else { model.haptic(); model.effect(Sfx.HEAL); model.offerUndo("Added: $name") { model.heal.deleteActivity(added.id) } }
                }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
    }
}

private fun againName(model: AppModel, a: ActivityRecord): String =
    model.healData.workoutTemplates.firstOrNull { it.id == a.templateId }?.name ?: a.type.label

private const val AGAIN_KEYS = 3

@Composable
private fun TemplateList(model: AppModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        SectionLabel("Templates")
        model.healData.workoutTemplates.forEach { t ->
            fun delete() {
                val before = model.healData
                model.heal.deleteTemplate(t.id)
                model.offerUndo("Deleted: template", model.heal.undoTo(before))
            }
            androidx.compose.runtime.key(t.id) {
                app.pokeplan.ui.screens.SwipeRow(::delete, "Delete template ${t.name}", model.stillMotion()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        Column(Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.bodyLarge)
                            Text(listOf(t.type.label, HealRules.duration(t.minutes), t.exercises.size.takeIf { it > 0 }?.let { "$it exercises" }).filterNotNull().joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        }
                        app.pokeplan.ui.theme.PixelIconButton("trash", "Delete template ${t.name}", ::delete, Pixel.InkSoft)
                    }
                }
            }
        }
    }
}

/** This week by day, Monday or the player's own first day, with the weekly goals beside its title. A day with nothing is a dash, never a zero. */
@Composable
private fun ActivityWeek(model: AppModel) {
    val data = model.healData
    val today = model.store.today
    val first = model.data.settings.weekStart
    val start = Periods.weekStartOf(today, first)
    val days = (0..6).map { LocalDate.fromEpochDays(start.toEpochDays() + it) }
    val minutes = days.map { HealRules.activeMinutes(data, it) }
    val goals = data.goals.filter { it.kind != GoalKind.DAILY_HYDRATION && it.status != GoalStatus.ARCHIVED }
    val active = goals.firstOrNull { it.status == GoalStatus.ACTIVE }
    val figure = when {
        active != null -> "${HealRules.progress(active, data, today, first).done ?: 0} of ${active.target} ${active.kind.unit}"
        goals.isNotEmpty() -> "Goal paused"
        else -> "Set a goal"
    }
    app.pokeplan.ui.theme.LeadBox {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).rowTap("Goals") { model.healGoalsOpen = true },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PixelTitle("This week", Modifier.weight(1f))
            Text("$figure >", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        WeekBars(days, minutes, today, "minutes")
    }
}

@Composable
internal fun WeekBars(days: List<LocalDate>, values: List<Int?>, today: LocalDate, unit: String) {
    val top = values.maxOf { it ?: 0 }.coerceAtLeast(1)
    val said = days.indices.joinToString(", ") { days[it].short() + " " + (values[it]?.let { v -> "$v $unit" } ?: "nothing logged") }
    Row(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = said }, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        days.forEachIndexed { i, d ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Box(Modifier.height(WEEK_BAR).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    val v = values[i]
                    if (v == null) Box(Modifier.fillMaxWidth(0.6f).height(2.dp).background(Pixel.Border))
                    else Box(Modifier.fillMaxWidth(0.6f).height((WEEK_BAR * (v.toFloat() / top)).coerceAtLeast(4.dp)).background(ModuleAccent.HEAL.accent))
                }
                Text(AppFormats.weekday(d).take(1), style = MaterialTheme.typography.bodySmall, color = if (d == today) Pixel.Ink else Pixel.InkSoft)
            }
        }
    }
}

private val WEEK_BAR = 64.dp

private fun deleteActivityRecord(model: AppModel, a: ActivityRecord) {
    val before = model.healData
    model.heal.deleteActivity(a.id)
    model.offerUndo("Deleted: activity", model.heal.undoTo(before))
}

@Composable
private fun ActivityRow(model: AppModel, a: ActivityRecord, onClick: () -> Unit) {
    HistoryRow(onClick = onClick, onClickLabel = "Show options") {
        Text(a.type.label, style = MaterialTheme.typography.bodyLarge)
        val day = if (a.day == model.store.today) "Today" else a.day.short()
        val extra = listOfNotNull(HealRules.duration(a.minutes), a.distanceMeters?.let { HealRules.format(it / 1000.0) + " km" }, a.exercises.size.takeIf { it > 0 }?.let { if (it == 1) "1 exercise" else "$it exercises" }, a.note.takeIf { it.isNotBlank() }, a.provenance?.let { "imported" })
        Text((listOf(day + " " + clockText(a.startMillis.localTime())) + extra).joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivityOptions(model: AppModel, a: ActivityRecord, onDone: () -> Unit) {
    var editing by remember(a.id) { mutableStateOf(false) }
    if (editing) UpTo { editing = false }
    var type by remember(a.id) { mutableStateOf(a.type) }
    var minutes by remember(a.id) { mutableStateOf<Int?>(a.minutes) }
    var started by remember(a.id) { mutableStateOf(a.startMillis) }
    var note by remember(a.id) { mutableStateOf(a.note) }
    var error by remember(a.id) { mutableStateOf<String?>(null) }
    val weightUnit = model.healData.settings.weightUnit
    val drafts = remember(a.id) { androidx.compose.runtime.mutableStateListOf<ExerciseDraft>().also { it.addAll(a.exercises.toDrafts()) } }
    var naming by remember(a.id) { mutableStateOf(false) }
    var templateName by remember(a.id) { mutableStateOf("") }
    val usedNames = remember(model.healData.activities) { model.healData.activities.sortedByDescending { it.startMillis }.flatMap { x -> x.exercises.map { it.name } }.distinct() }
    Column(Modifier.padding(bottom = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (editing) {
            var line by remember(a.id) { mutableStateOf<String?>(null) }
            Column {
                FormSetting("Activity", type.label, line, { line = it }) {
                    PixelDropdown(ActivityType.entries.toList(), type, { it?.label ?: "" }, { t -> if (t != null) type = t; line = null }, Modifier.fillMaxWidth(), label = "Activity")
                }
                FormSetting("How long", minutes?.let { HealRules.duration(it) }.orEmpty(), line, { line = it }) {
                    PixelDurationField(minutes, { minutes = it }, ModuleAccent.HEAL.accent, label = "How long", presets = listOf(15, 30, 45, 60))
                }
                FormSetting("It started", momentText(started), line, { line = it }) {
                    PixelMomentField(started, { started = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "It started")
                }
                FormSetting("Exercises", exercisesText(drafts), line, { line = it }) { ExercisesEditor(drafts, weightUnit, usedNames) }
                FormSetting("Note", note, line, { line = it }) {
                    PixelField(note, { note = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note")
                }
            }
            error?.let { Report(model, it, NoticeTone.WARNING) }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Save", {
                    val out = model.heal.updateActivity(a.copy(type = type, minutes = minutes ?: 0, startMillis = started, note = note, exercises = drafts.toLines(weightUnit)))
                    if (out.record == null) { error = out.refused; model.refusedSave(out.refused) } else { model.saved(); onDone() }
                }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true)
            }
        } else {
            a.exercises.forEach { e ->
                val parts = listOfNotNull(
                    if (e.sets != null && e.reps != null) "${e.sets} x ${e.reps}" else e.sets?.let { "$it sets" } ?: e.reps?.let { "$it reps" },
                    e.load?.let { HealRules.format(it) + " " + e.unit }, e.minutes?.let { HealRules.duration(it) },
                )
                Text(listOf(e.name).plus(parts.joinToString(", ").takeIf { it.isNotEmpty() }).filterNotNull().joinToString(": "), style = MaterialTheme.typography.bodyMedium)
            }
            if (naming) {
                UpTo { naming = false; error = null }
                PixelField(templateName, { templateName = it.take(HealRules.EXERCISE_NAME_MAX) }, Modifier.fillMaxWidth(), singleLine = true, label = "Template name")
                error?.let { Report(model, it, NoticeTone.WARNING) }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    PixelButton("Save template", {
                        val out = model.heal.saveTemplate(templateName, a.type, a.minutes, a.exercises)
                        if (out.record == null) { error = out.refused; model.refusedSave(out.refused) } else { model.saved("Template saved."); naming = false; error = null }
                    }, Modifier.weight(1f), Pixel.Tone, compact = true)
                }
            } else PixelButton("Save as template", { templateName = a.type.label; naming = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            LinkedRecordsSection(model, RecordRef(RecordRef.ACTIVITY, a.id), listOf(RecordRef.MEMORY, RecordRef.EVENT, RecordRef.JOURNAL))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("Edit", { editing = true }, Modifier.weight(1f), Pixel.Tone, compact = true)
            PixelButton("Delete", { deleteActivityRecord(model, a); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Close", onDone, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HydrationView(model: AppModel) {
    val heal = model.heal
    val data = model.healData
    val today = model.store.today
    var custom by remember { mutableStateOf("") }
    var otherAmount by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var day by remember(today) { mutableStateOf(today) }
    var time by remember { mutableStateOf<LocalTime?>(null) }
    var timing by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    if (adding) UpTo { adding = false }
    LaunchedEffect(model.healAdd) { if (model.healAdd) { adding = true; model.healAdd = false } }
    val targetFirst = remember { openingWaterTarget.also { openingWaterTarget = false } }
    fun add(v: Int) {
        val at = time?.let { LocalDateTime(day, it).toInstant(zone).toEpochMilliseconds() } ?: if (day == today) model.store.nowMillis else heal.noonOf(day)
        val out = heal.logDrink(v, atMillis = at)
        message = if (out.record == null) out.refused else null
        val added = out.record
        if (added == null) model.refusedSave(out.refused)
        else { custom = ""; adding = false; otherAmount = false; model.done("Added: $v ml") { model.heal.deleteDrink(added.id) } }
    }
    val target = data.settings.hydrationTargetMl
    val drinks = data.hydration.filter { it.day == day }.sortedByDescending { it.atMillis }
    FootedPage(foot = if (adding) null else ({
        val next = HealRules.nextDrinkMl(data)
        PixelButton("Other amount", { otherAmount = true; adding = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        PixelButton("+ $next ml", {
            val out = heal.logDrink(next, HealRules.lastDrink(data)?.drink.orEmpty())
            val added = out.record
            if (added == null) { message = out.refused; model.refusedSave(out.refused) }
            else { message = null; day = today; model.done("Added: $next ml") { model.heal.deleteDrink(added.id) } }
        }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true)
    })) {
        if (adding) {
            OpenSection {
                FormStack {
                    FormGroup {
                        FormLabel("Add a drink")
                        PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            HealRules.drinkSizes(data.settings).forEach { v -> PixelButton("+$v ml", { add(v) }, color = if (v == HealRules.nextDrinkMl(data) && !otherAmount) Pixel.Tone else Pixel.InkSoft, compact = true) }
                            if (!otherAmount) PixelButton("Other amount", { otherAmount = true }, color = Pixel.InkSoft, compact = true)
                        }
                        if (otherAmount) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                            DigitsField(custom, { custom = it }, 4, Modifier.weight(1f), label = "Another amount (ml)")
                            PixelButton("Add", { custom.toIntOrNull()?.let(::add) }, color = Pixel.Tone, enabled = custom.toIntOrNull() != null, compact = true)
                        }
                        message?.let { Report(model, it, NoticeTone.WARNING) }
                    }
                    FormDisclosure("Additional details", timing, { timing = !timing; if (!timing) { day = today; time = null } }) {
                        var line by remember { mutableStateOf<String?>(null) }
                        Column {
                            FormSetting("Day", when (day) { today -> "Today"; LocalDate.fromEpochDays(today.toEpochDays() - 1) -> "Yesterday"; else -> day.short() }, line, { line = it }) {
                                PixelDatePicker(day, today, ModuleAccent.HEAL.accent, { day = it })
                            }
                            FormSetting("At", time?.let { clockText(it) } ?: if (day == today) "Now" else "Noon", line, { line = it }) {
                                PixelTimeField(
                                    time, { time = it }, ModuleAccent.HEAL.accent, label = "At", noneLabel = if (day == today) "Now" else "Noon",
                                    reject = { t -> if (day == today && t > model.store.nowMillis.localTime()) "That time has not happened yet" else null },
                                )
                            }
                        }
                    }
                }
            }
            return@FootedPage
        }
        if (targetFirst) WaterTarget(model, startEditing = true)
        HealScene(model, HealPlace.WATER)
        message?.let { Report(model, it, NoticeTone.WARNING) }
        val drunk = HealRules.hydrationOn(data, day) ?: 0
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle((if (day == today) "Today " else "${day.short()} ") + (target?.let { "${litres(drunk)} of ${litres(it)} L" } ?: "${litres(drunk)} L"))
            target?.let { PixelBar((drunk.toFloat() / it).coerceIn(0f, 1f), color = Pixel.Tone, label = null) }
        }
        Column {
            if (drinks.isEmpty()) Text("No drinks logged", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            var openDrink by remember { mutableStateOf<String?>(null) }
            drinks.forEach { d ->
                androidx.compose.runtime.key(d.id) { DrinkRow(model, d, openDrink == d.id) { openDrink = if (openDrink == d.id) null else d.id } }
                Rule()
            }
        }
        val earlier = (1..7).mapNotNull { back ->
            val earlierDay = LocalDate.fromEpochDays(today.toEpochDays() - back)
            HealRules.hydrationOn(data, earlierDay)?.let { earlierDay to it }
        }
        Accordion("Trends and target") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                MetricPage(model, TrendView.HYDRATION, note = target?.let { ". Target ${ml(it)}" }.orEmpty())
                InsightLine(model, InsightView.HYDRATION)
                if (!targetFirst) WaterTarget(model)
                Column {
                    earlier.forEach { (d, v) -> Box(Modifier.padding(vertical = Spacing.S)) { StatRow(d.short(), ml(v)) } }
                }
            }
        }
        HealPokemon(model, app.pokeplan.core.life.PokemonMethod.FISHING_ROD)
    }
}

private var openingWaterTarget = false

/** The one daily target, changed where it is measured (HEAL.md "Water"). HEAL never suggests an amount. */
@Composable
private fun WaterTarget(model: AppModel, startEditing: Boolean = false) {
    val saved = model.healData.settings.hydrationTargetMl
    var editing by remember { mutableStateOf(startEditing) }
    if (editing) UpTo { editing = false }
    var target by remember(saved) { mutableStateOf(saved?.toString().orEmpty()) }
    if (!editing) PixelButton(if (saved == null) "Set a daily target" else "Change target", { editing = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    else Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        DigitsField(target, { target = it }, 5, Modifier.fillMaxWidth(), label = "Daily target (ml)")
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("Save target", { model.heal.setHydrationTarget(target.toIntOrNull()); model.saved(); editing = false }, Modifier.weight(1f), Pixel.Tone, compact = true)
            PixelButton("No target", { model.heal.setHydrationTarget(null); editing = false }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun DrinkRow(model: AppModel, d: HydrationEntry, open: Boolean, onToggle: () -> Unit) {
    val heal = model.heal
    var editing by remember(d.id) { mutableStateOf(false) }
    if (editing) UpTo { editing = false }
    var ml by remember(d.id) { mutableStateOf(d.ml.toString()) }
    var name by remember(d.id) { mutableStateOf(d.drink) }
    var at by remember(d.id) { mutableStateOf(d.atMillis) }
    var error by remember(d.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(open) { if (!open) editing = false }
    fun delete() {
        val before = model.healData
        heal.deleteDrink(d.id)
        model.offerUndo("Deleted: drink", heal.undoTo(before))
    }
    app.pokeplan.ui.screens.SwipeRow(::delete, "Delete drink", model.stillMotion()) {
        RowWithChevron(onToggle, "moomoo-milk") {
            Text("${d.drink.ifBlank { "Water" }}, ${ml(d.ml)}", style = MaterialTheme.typography.bodyLarge)
            Text(clockText(d.atMillis.localTime()), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    if (open && !editing) RowKeys({ editing = true }, ::delete)
    if (open && editing) Column(Modifier.padding(bottom = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        var line by remember(d.id) { mutableStateOf<String?>(null) }
        DigitsField(ml, { ml = it }, 4, Modifier.fillMaxWidth(), label = "Amount (ml)", large = true)
        Column {
            FormSetting("What was it?", name.ifBlank { "Water" }, line, { line = it }) {
                PixelField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), label = "What was it?", singleLine = true)
            }
            FormSetting("When", momentText(at), line, { line = it }) {
                PixelMomentField(at, { at = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "When")
            }
        }
        error?.let { Report(model, it, NoticeTone.WARNING) }
        PixelButton("Save", {
            val out = heal.updateDrink(d.copy(ml = ml.toIntOrNull() ?: 0, drink = name, atMillis = at))
            if (out.record == null) { error = out.refused; model.refusedSave(out.refused) } else { error = null; editing = false; model.saved() }
        }, Modifier.fillMaxWidth(), Pixel.Tone, main = true)
    }
}

@Composable
private fun SleepView(model: AppModel) {
    val heal = model.heal
    val data = model.healData
    val nowMillis = model.store.nowMillis
    val usual = remember {
        val now = nowMillis.toLocalDateTime(zone)
        val seven = LocalDateTime(now.date, LocalTime(7, 0)).toInstant(zone).toEpochMilliseconds()
        if (seven <= nowMillis) seven else seven - 86_400_000L
    }
    var woke by remember { mutableStateOf(usual) }
    var asleep by remember { mutableStateOf(usual - 8 * 3_600_000L) }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    if (adding) UpTo { adding = false }
    LaunchedEffect(model.healAdd) { if (model.healAdd) { adding = true; model.healAdd = false } }
    var message by remember { mutableStateOf<Pair<String, NoticeTone>?>(null) }
    fun save() {
        val out = heal.logSleep(asleep, woke)
        message = if (out.record == null) (out.refused ?: "Not saved. Check the entry and try again.").also { model.refusedSave(out.refused) } to NoticeTone.WARNING else { model.effect(Sfx.HEAL); model.saved(); adding = false; null }
    }
    var sleepRange by remember { mutableStateOf(7) }
    var alarm by remember { mutableStateOf(LocalTime(7, 0)) }
    var settingAlarm by remember { mutableStateOf(false) }
    val nights = remember(data.sleep) { data.sleep.sortedByDescending { it.endMillis } }
    var shown by remember { mutableStateOf(PAGE) }
    FootedPage(foot = if (adding) null else ({ PixelButton("Add sleep", { adding = true }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true) })) {
        if (adding) {
            OpenSection {
                FormStack {
                    FormGroup {
                        Column {
                            FormSetting("Fell asleep", momentText(asleep), editing, { editing = it }) {
                                PixelMomentField(asleep, { asleep = it }, nowMillis, ModuleAccent.HEAL.accent, label = "Fell asleep", dayPresets = listOf("Today" to 0, "Yesterday" to -1))
                            }
                            FormSetting("Woke up", momentText(woke), editing, { editing = it }) {
                                PixelMomentField(woke, { woke = it }, nowMillis, ModuleAccent.HEAL.accent, label = "Woke up")
                            }
                        }
                        Text(
                            if (woke > asleep) "Slept for ${HealRules.duration(((woke - asleep) / 60_000L).toInt())}." else "Waking up has to be after falling asleep.", // copy-ok: result
                            style = MaterialTheme.typography.bodyLarge, color = if (woke > asleep) Pixel.Ink else Pixel.Danger,
                        )
                    }
                    FormSave("Save", ::save, ModuleAccent.HEAL.accent, enabled = woke > asleep)
                    message?.let { (text, tone) -> Report(model, text, tone) }
                }
            }
            return@FootedPage
        }
        HealScene(model, HealPlace.SLEEP, night = NIGHT_SHADE, says = "z z z", saysWidth = androidx.compose.ui.unit.Dp.Unspecified, saysAt = Alignment.TopEnd)
        val week = (6 downTo 0).map { LocalDate.fromEpochDays(model.store.today.toEpochDays() - it) }
        app.pokeplan.ui.theme.LeadBox {
            PixelTitle("This week")
            WeekBars(week, week.map { d -> HealTrends.unionMinutes(data.sleep.filter { it.day == d && it.minutes > 0 }).takeIf { it > 0 } }, model.store.today, "minutes")
        }
        Column {
            SectionLabel("Nights")
            if (nights.isEmpty()) Text("No nights logged", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            var openNight by remember { mutableStateOf<String?>(null) }
            val mainNight = nights.filter { it.day == model.store.today }.maxByOrNull { it.minutes }?.id
            nights.take(shown).forEach { s ->
                androidx.compose.runtime.key(s.id) { NightRow(model, s, s.day == model.store.today && s.id != mainNight, openNight == s.id) { openNight = if (openNight == s.id) null else s.id } }
                Rule()
            }
        }
        if (nights.size > shown) ShowOlder { shown += PAGE }
        Accordion("Trends and alarm") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                MetricPage(model, TrendView.SLEEP, range = sleepRange, onRange = { sleepRange = it }, long = false)
                InsightLine(model, InsightView.SLEEP)
                SleepChart(model, sleepRange)
                model.phone?.takeIf { it.canSetAlarm }?.let { phone ->
                    // One line with the time on a tap (REP-223); it sets an alarm in the phone's own clock.
                    SettingLine("Alarm", clockText(alarm), { settingAlarm = !settingAlarm })
                    if (settingAlarm) FormStack {
                        PixelTimeField(alarm, { it?.let { t -> alarm = t } }, ModuleAccent.HEAL.accent, label = "Wake-up alarm: ring at")
                        FormSave("Set the alarm", { phone.setAlarm(alarm.hour, alarm.minute, "PokéLife"); settingAlarm = false }, ModuleAccent.HEAL.accent)
                    }
                }
            }
        }
        HealPokemon(model, app.pokeplan.core.life.PokemonMethod.POKEMON_SLEEP)
    }
}

@Composable
private fun NightRow(model: AppModel, s: SleepRecord, nap: Boolean, open: Boolean, onToggle: () -> Unit) {
    val heal = model.heal
    var editing by remember(s.id) { mutableStateOf(false) }
    if (editing) UpTo { editing = false }
    var asleep by remember(s.id) { mutableStateOf(s.startMillis) }
    var woke by remember(s.id) { mutableStateOf(s.endMillis) }
    var note by remember(s.id) { mutableStateOf(s.note) }
    var error by remember(s.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(open) { if (!open) editing = false }
    val today = model.store.today
    fun delete() {
        val before = model.healData
        heal.deleteSleep(s.id)
        model.offerUndo("Deleted: sleep", heal.undoTo(before))
    }
    app.pokeplan.ui.screens.SwipeRow(::delete, "Delete sleep", model.stillMotion()) {
        RowWithChevron(onToggle, null) {
            Text(if (nap) "Nap today" else if (s.day == today) "Last night" else s.day.short(), style = MaterialTheme.typography.bodyLarge)
            Text("${clockText(s.startMillis.localTime())} to ${clockText(s.endMillis.localTime())}, ${HealRules.duration(s.minutes)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    if (open && !editing) RowKeys({ editing = true }, ::delete)
    if (open && editing) Column(Modifier.padding(bottom = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        var line by remember(s.id) { mutableStateOf<String?>(null) }
        Column {
            FormSetting("Fell asleep", momentText(asleep), line, { line = it }) {
                PixelMomentField(asleep, { asleep = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "Fell asleep")
            }
            FormSetting("Woke up", momentText(woke), line, { line = it }) {
                PixelMomentField(woke, { woke = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "Woke up")
            }
            FormSetting("Note", note, line, { line = it }) {
                PixelField(note, { note = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note")
            }
        }
        error?.let { Report(model, it, NoticeTone.WARNING) }
        PixelButton("Save", {
            val out = heal.updateSleep(s.copy(startMillis = asleep, endMillis = woke, note = note))
            if (out.record == null) { error = out.refused; model.refusedSave(out.refused) } else { error = null; editing = false; model.saved() }
        }, Modifier.fillMaxWidth(), Pixel.Tone, main = true)
    }
}

@Composable
private fun RowWithChevron(onClick: () -> Unit, icon: String?, content: @Composable () -> Unit) {
    HistoryRow(onClick = onClick, onClickLabel = "Show options", trail = { app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L) }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            if (icon != null) app.pokeplan.ui.ItemIcon(icon, description = null)
            Column { content() }
        }
    }
}

private fun litres(ml: Int) = HealRules.format(ml / 1000.0)

private const val NIGHT_SHADE = 0.45f

private const val PAGE = 30

private fun entries(n: Int) = "$n ${if (n == 1) "entry" else "entries"}"

@Composable
private fun ShowOlder(onClick: () -> Unit) = PixelButton("Show older", onClick, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BodyView(model: AppModel) {
    val heal = model.heal
    val data = model.healData
    var type by remember { mutableStateOf(MeasureType.WEIGHT) }
    var at by remember { mutableStateOf<Long?>(null) }
    var unit by remember { mutableStateOf(data.settings.weightUnit) }
    var value by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    if (adding) UpTo { adding = false }
    var message by remember { mutableStateOf<Pair<String, NoticeTone>?>(null) }
    LaunchedEffect(model.healAdd) { if (model.healAdd) { adding = true; model.healAdd = false } }
    var viewed by remember { mutableStateOf(MeasureType.WEIGHT) }
    fun pick(t: MeasureType) { type = t; unit = if (t == MeasureType.WEIGHT) data.settings.weightUnit else t.units.first() }
    fun save() {
        val v = value.replace(',', '.').toDoubleOrNull()
        val out = if (v == null) null else heal.logMeasurement(type, v, unit, label, atMillis = at ?: model.store.nowMillis)
        message = when {
            out == null -> "Enter a number." to NoticeTone.WARNING
            out.record == null -> (out.refused ?: "Not saved. Check the entry and try again.") to NoticeTone.WARNING
            else -> null
        }
        if (out?.record != null) { viewed = type; value = ""; label = ""; at = null; adding = false; model.saved(heard = Sfx.LOGGED) }
        else message?.let { model.refused(it.first) }
    }
    var shown by remember { mutableStateOf(10) }
    var openMeasure by remember { mutableStateOf<String?>(null) }
    val again = HealRules.lastWeightToRepeat(data, model.store.today)
    FootedPage(
        foot = if (adding) null else ({
            again?.let { last ->
                val what = HealUnits.show(last, data.settings.weightUnit)
                PixelButton("Again: $what", {
                    val out = heal.repeatWeight(model.store.today)
                    val added = out.record
                    if (added != null) { model.confirmFeel(Sfx.LOGGED); model.offerUndo("Added: $what") { model.heal.deleteMeasurement(added.id) } }
                    else model.refusedSave(out.refused)
                }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
            PixelButton("Add a measurement", { adding = true }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true)
        }),
    ) {
        if (adding) {
            OpenSection {
                FormStack {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                        DecimalField(
                            value, { value = it }, 8, Modifier.weight(1f), label = "Value", placeholder = if (type == MeasureType.WEIGHT) (if (unit == "lb") "150.8" else "68.4") else null,
                            large = true,
                        )
                        if (type.units.size > 1) type.units.forEach { u -> TabButton(u, u == unit, { unit = u }) }
                        else if (type.units.first().isNotEmpty()) Text(type.units.first(), style = MaterialTheme.typography.bodyLarge)
                    }
                    Column {
                        FormSetting("Measure", type.label, editing, { editing = it }) {
                            PixelChoice(MeasureType.entries.toList(), type, { it?.label ?: "" }, { t -> if (t != null) pick(t); editing = null }, label = "What did you measure?", key = ModuleAccent.HEAL.accent)
                        }
                        if (type == MeasureType.OTHER) FormSetting("What is it?", label, editing, { editing = it }) {
                            PixelField(label, { label = it.take(40) }, Modifier.fillMaxWidth(), label = "What is it?", singleLine = true)
                        }
                        FormSetting("When", at?.let { momentText(it) } ?: "Now", editing, { editing = it }) {
                            PixelMomentField(at ?: model.store.nowMillis, { at = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "When")
                        }
                    }
                    FormSave("Save", ::save, ModuleAccent.HEAL.accent, enabled = value.isNotBlank())
                    message?.let { (text, tone) -> Report(model, text, tone) }
                }
            }
            return@FootedPage
        }
        HealScene(model, HealPlace.BODY)
        val logged = MeasureType.entries.filter { t -> t == MeasureType.WEIGHT || data.measurements.any { it.type == t } }
        val showing = viewed.takeIf { it in logged } ?: MeasureType.WEIGHT
        if (logged.size > 1) PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            logged.forEach { t -> TabButton(t.label, t == showing, { viewed = t; openMeasure = null; shown = 10 }) }
        }
        val own = data.measurements.filter { it.type == showing }.sortedByDescending { it.atMillis }
        val trend = own.firstOrNull()?.let { HealRules.trendText(data, showing, it.unit) }
        val sentence = if (showing == MeasureType.WEIGHT) {
            MetricPage(model, TrendView.WEIGHT)
            HealInsights.forView(InsightView.WEIGHT, data, model.store.today, model.data.settings.weekStart) ?: trend
        } else {
            MeasureCharts(model, showing, own.firstOrNull())
            trend
        }
        sentence?.let { Text(it, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
        if (data.measurements.isEmpty()) EmptyState("Nothing logged yet.", icon = HealSection.WELLNESS.icon)
        if (own.isNotEmpty()) Accordion("Entries", summary = entries(own.size)) {
            Column {
                own.take(shown).forEach { m ->
                    androidx.compose.runtime.key(m.id) { MeasurementRow(model, m, openMeasure == m.id) { openMeasure = if (openMeasure == m.id) null else m.id } }
                    Rule()
                }
                if (own.size > shown) ShowOlder { shown += PAGE }
            }
        }
    }
}

@Composable
private fun MeasureCharts(model: AppModel, type: MeasureType, latest: Measurement?) {
    val data = model.healData
    val today = model.store.today
    val range = model.healChartRange ?: TrendView.MEASURE.defaultDays
    val charts = remember(data, today, type, range) { HealTrends.measures(type, data, today, range) }
    val charted = latest != null && charts.any { type != MeasureType.OTHER || it.name.equals(latest.label.trim().ifEmpty { type.label }, ignoreCase = true) }
    if (latest != null && !charted) Headline(HealUnits.show(latest, latest.unit), dayName(latest.day, today), large = true)
    charts.forEach { TrendChart(model, it, range, bare = type != MeasureType.OTHER && charts.size == 1) }
}

/** One reading's own page, or the period calendar, opened from a Body line. Readings are history only: values as read, never judged and never edited. */
@Composable
private fun ReadingsView(model: AppModel) {
    val data = model.healData
    val group = model.healReadingGroup?.takeIf { it in ReadingGroups.withData(data) }
    if (model.healPeriodOpen) PeriodPage(model)
    else if (group != null) ReadingList(model, group)
    else LaunchedEffect(Unit) { model.healWellnessTab = 0; model.healReadingGroup = null }
}

internal fun readingTrend(g: ReadingGroup): TrendView? = when (g) {
    ReadingGroup.STEPS -> TrendView.STEPS
    ReadingGroup.HEART -> TrendView.HEART
    ReadingGroup.SPO2 -> TrendView.SPO2
    ReadingGroup.SKIN_TEMPERATURE -> TrendView.SKIN_TEMPERATURE
    ReadingGroup.SLEEP -> null
    ReadingGroup.STRESS -> TrendView.STRESS
}

/** One reading's own page: a line per day, newest first, with Delete for a day. Nothing is typed here, so the foot only reads the watch. */
@Composable
private fun ReadingList(model: AppModel, group: ReadingGroup) {
    val heal = model.heal
    val days = ReadingGroups.daily(model.healData, group, app.pokeplan.ui.AppFormats.fahrenheit)
    var shown by remember { mutableStateOf(PAGE) }
    var openDay by remember { mutableStateOf<kotlinx.datetime.LocalDate?>(null) }
    val read: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? =
        if (model.huawei == null) null else ({ PixelButton("Read Huawei Health", { model.healSection = HealSection.CONNECTIONS }, Modifier.weight(1f), Pixel.InkSoft, compact = true) })
    FootedPage(foot = read) {
        val trend = readingTrend(group)
        val latest = days.firstOrNull()
        // The Sleep group's length and score come from Huawei's day totals; its chart is on the Sleep page's own nights.
        if (trend != null) MetricPage(model, trend, fallback = latest?.let { it.line to it.day })
        else latest?.let { Headline(it.line, dayName(it.day, model.store.today), large = true) }
        if (group == ReadingGroup.STEPS) InsightLine(model, InsightView.STEPS)
        Column {
            SectionLabel("Days")
            days.take(shown).forEach { d ->
                fun delete() {
                    val before = model.healData
                    heal.deleteReadingDay(group, d.day)
                    model.offerUndo("Deleted: ${group.label.lowercase()}", heal.undoTo(before))
                    if (openDay == d.day) openDay = null
                }
                androidx.compose.runtime.key(d.day) {
                    app.pokeplan.ui.screens.SwipeRow(::delete, "Delete day", model.stillMotion()) {
                        HistoryRow(onClick = { openDay = if (openDay == d.day) null else d.day }, onClickLabel = "Show options", trail = { Text(d.line, style = MaterialTheme.typography.bodyLarge) }) {
                            Text(d.day.short(), style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
                        }
                    }
                }
                if (openDay == d.day) RowKeys(null, ::delete)
                Rule()
            }
        }
        if (days.size > shown) ShowOlder { shown += PAGE }
    }
}

@Composable
private fun MeasurementRow(model: AppModel, m: Measurement, open: Boolean, onToggle: () -> Unit) {
    val heal = model.heal
    var editing by remember(m.id) { mutableStateOf(false) }
    if (editing) UpTo { editing = false }
    var value by remember(m.id) { mutableStateOf(HealRules.format(m.value)) }
    var unit by remember(m.id) { mutableStateOf(m.unit) }
    var at by remember(m.id) { mutableStateOf(m.atMillis) }
    var error by remember(m.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(open) { if (!open) editing = false }
    fun delete() {
        val before = model.healData
        heal.deleteMeasurement(m.id)
        model.offerUndo("Deleted: measurement", heal.undoTo(before))
    }
    app.pokeplan.ui.screens.SwipeRow(::delete, "Delete measurement", model.stillMotion()) {
        HistoryRow(onClick = onToggle, onClickLabel = "Show options") {
            Text((m.label.takeIf { it.isNotBlank() }?.let { "$it: " }.orEmpty()) + HealUnits.show(m, m.unit), style = MaterialTheme.typography.bodyLarge)
            Text(m.day.short() + " " + clockText(m.atMillis.localTime()), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    if (open && !editing) RowKeys({ editing = true }, ::delete)
    if (open && editing) Column(Modifier.padding(bottom = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            DecimalField(value, { value = it }, 8, Modifier.weight(1f), label = "Value", large = true)
            if (m.type.units.size > 1) m.type.units.forEach { u -> TabButton(u, u == unit, { unit = u }) }
        }
        var line by remember(m.id) { mutableStateOf<String?>(null) }
        Column {
            FormSetting("When", momentText(at), line, { line = it }) {
                PixelMomentField(at, { at = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "When")
            }
        }
        error?.let { Report(model, it, NoticeTone.WARNING) }
        PixelButton("Save", {
            val v = value.replace(',', '.').toDoubleOrNull()
            val out = if (v == null) null else heal.updateMeasurement(m.copy(value = v, unit = unit, atMillis = at))
            if (out?.record != null) { error = null; editing = false; model.saved() }
            else { val why = out?.refused ?: "Enter a number."; error = why; model.refused(why) }
        }, Modifier.fillMaxWidth(), Pixel.Tone, main = true)
    }
}

private const val SEARCH_OVER = 8

@Composable
private fun MedicationView(model: AppModel, query: String, onQuery: (String) -> Unit, onForm: (RecordForm) -> Unit, below: @Composable () -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    var listed by remember { mutableStateOf(false) }
    val data = model.healData
    val today = model.store.today
    var adding by remember { mutableStateOf(false) }
    if (adding) UpTo { adding = false }
    var editing by remember { mutableStateOf<String?>(null) }
    if (editing != null) UpTo { editing = null }
    var open by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<Pair<String, NoticeTone>?>(null) }
    val medications = data.medications.filter { HealRules.matches(query, it.name, it.strength, it.instructions, it.note) }
        .sortedWith(compareBy({ it.status != MedicationStatus.ACTIVE }, { it.name.lowercase() }))
    val searchable = data.medications.size + data.symptoms.size + data.appointments.size + data.healthNotes.size > 0
    val edited = editing?.let { id -> data.medications.firstOrNull { it.id == id } }
    val formOpen = adding || edited != null
    FootedPage(
        foot = if (formOpen) null else ({
            if (choosing) {
                PixelButton("Medicine", { choosing = false; adding = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Visit", { choosing = false; onForm(RecordForm.Visit(null)) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Symptom", { choosing = false; onForm(RecordForm.Symptom(null)) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Note", { choosing = false; onForm(RecordForm.Note(null)) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            } else PixelButton("Add", { choosing = true }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true)
        }),
    ) {
        message?.let { (text, tone) -> Report(model, text, tone) }
        if (edited != null) { MedicationForm(model, edited) { editing = null }; return@FootedPage }
        if (adding) { MedicationForm(model, null) { adding = false }; return@FootedPage }
        HealScene(model, HealPlace.RECORDS)
        if (data.medications.size + data.symptoms.size + data.appointments.size + data.healthNotes.size > SEARCH_OVER) PixelField(query, onQuery, Modifier.fillMaxWidth(), label = "Search records", singleLine = true)
        if (!searchable) EmptyState("Nothing logged yet.", icon = HealSection.RECORDS.icon)
        val due = medications.flatMap { m -> HealRules.medicationTimesOn(m, today).map { m to it } }.sortedBy { it.second }
        val asNeeded = medications.filter { it.status == MedicationStatus.ACTIVE && it.times.isEmpty() }
        val toggle = { key: String -> open = if (open == key) null else key }
        @Composable
        fun options(m: Medication, key: String) { if (open == key) MedicationOptions(model, m, { editing = m.id; open = null }, { message = it }) }
        if (due.isNotEmpty()) Column {
            PixelTitle("Medicines today")
            due.groupBy { dayPart(it.second) }.values.forEach { rows ->
                rows.forEach { (m, time) ->
                    val key = "due:${m.id}:$time"
                    DueRow(model, m, time, { toggle(key) }) { message = it }
                    if (open == key && data.doses.none { it.medicationId == m.id && it.day == today && it.time == time }) PixelButton("Skip ${clockText(time)}", {
                        val out = model.heal.logDose(m.id, today, time, DoseStatus.SKIPPED)
                        val added = out.record
                        if (added == null) { message = (out.refused ?: "Not saved. Check the entry and try again.") to NoticeTone.WARNING; model.refusedSave(out.refused) }
                        else model.done("Skipped: ${m.name}") { model.heal.deleteDose(added.id) }
                    }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    options(m, key)
                    Rule()
                }
            }
        }
        if (asNeeded.isNotEmpty()) Column {
            SectionLabel("As needed")
            asNeeded.forEach { m ->
                val key = "need:${m.id}"
                fun log(status: DoseStatus) {
                    val out = model.heal.logDose(m.id, today, model.store.nowMillis.localTime(), status)
                    val added = out.record
                    if (added == null) { message = (out.refused ?: "Not saved. Check the entry and try again.") to NoticeTone.WARNING; model.refusedSave(out.refused) }
                    else model.done("${status.label}: ${m.name}", if (status == DoseStatus.TAKEN) Sfx.LOGGED else Sfx.SELECT) { model.heal.deleteDose(added.id) }
                }
                androidx.compose.runtime.key(m.id) {
                    app.pokeplan.ui.screens.SwipeRow({ deleteMedicationRecord(model, m) }, "Delete medication", model.stillMotion()) {
                        HistoryRow(onClick = { toggle(key) }, onClickLabel = "Show options", trail = { PixelButton("Taken now", { log(DoseStatus.TAKEN) }, color = ModuleAccent.HEAL.accent, compact = true) }) {
                            Text(medicationName(m), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                if (open == key) PixelButton("Skip now", { log(DoseStatus.SKIPPED) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                options(m, key)
                Rule()
            }
        }
        if (medications.isNotEmpty()) Column {
            app.pokeplan.ui.screens.SettingLine("All medicines", if (medications.size == 1) "1 medicine" else "${medications.size} medicines", { listed = !listed }, placeholder = "")
            if (listed || query.isNotBlank()) medications.forEach { m ->
                val key = "all:${m.id}"
                androidx.compose.runtime.key(m.id) {
                    app.pokeplan.ui.screens.SwipeRow({ deleteMedicationRecord(model, m) }, "Delete medication", model.stillMotion()) {
                        HistoryRow(onClick = { toggle(key) }, onClickLabel = "Show options", trail = { Text(medicationFigure(m) + " >", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }) {
                            Text(medicationName(m), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                options(m, key)
                Rule()
            }
        }
        if (query.isBlank()) MedicationLog(model)
        below()
        HealPokemon(model, app.pokeplan.core.life.PokemonMethod.POKEMON_CENTER)
    }
}

private fun medicationName(m: Medication) = listOf(m.name, m.strength).filter { it.isNotBlank() }.joinToString(", ")

private fun medicationFigure(m: Medication): String = when {
    m.status == MedicationStatus.STOPPED -> "Stopped"
    m.status == MedicationStatus.PAUSED -> "Paused"
    m.supplyLeft != null -> "${m.supplyLeft} left"
    else -> ""
}

/** The three parts of a day Records lists doses under. */
private fun dayPart(t: LocalTime) = when {
    t.hour < 12 -> "Morning"
    t.hour < 17 -> "Afternoon"
    else -> "Evening"
}

/** One dose due today: a tick box that takes it (or takes the entry back), and the line that opens the medication's options. */
@Composable
private fun DueRow(model: AppModel, m: Medication, time: LocalTime, onOpen: () -> Unit, onMessage: (Pair<String, NoticeTone>) -> Unit) {
    val today = model.store.today
    val dose = model.healData.doses.firstOrNull { it.medicationId == m.id && it.day == today && it.time == time }
    val taken = dose?.status == DoseStatus.TAKEN
    val accent = ModuleAccent.HEAL.accent
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Box(
            Modifier.size(Spacing.Target).toggleable(value = taken, role = androidx.compose.ui.semantics.Role.Checkbox) {
                if (dose != null) {
                    val before = model.healData
                    model.heal.deleteDose(dose.id)
                    model.done("Deleted: dose", model.heal.undoTo(before))
                } else {
                    val out = model.heal.logDose(m.id, today, time, DoseStatus.TAKEN)
                    val added = out.record
                    if (added == null) { onMessage((out.refused ?: "Not saved. Check the entry and try again.") to NoticeTone.WARNING); model.refusedSave(out.refused) }
                    else model.done("Taken: ${m.name}", Sfx.LOGGED) { model.heal.deleteDose(added.id) }
                }
            }.semantics { contentDescription = "${medicationName(m)} at ${clockText(time)}" },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(24.dp).border(2.dp, accent).background(if (taken) accent else androidx.compose.ui.graphics.Color.Transparent))
        }
        Column(Modifier.weight(1f).defaultMinSize(minHeight = Spacing.Target).rowTap("Show options", onClick = onOpen).padding(vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(medicationName(m), style = MaterialTheme.typography.bodyLarge)
            val state = dose?.let { if (taken) "taken ${clockText(it.atMillis.localTime())}" else "skipped" }
            Text(listOfNotNull(clockText(time), state).joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
}

private fun deleteMedicationRecord(model: AppModel, m: Medication) {
    val before = model.healData
    model.heal.deleteMedication(m.id)
    model.offerUndo("Deleted: medication", model.heal.undoTo(before))
}

@Composable
private fun MedicationOptions(model: AppModel, m: Medication, onEdit: () -> Unit, onMessage: (Pair<String, NoticeTone>) -> Unit) {
    val heal = model.heal
    var refillText by remember(m.id, m.supplyLeft) { mutableStateOf(m.supplyLeft?.toString().orEmpty()) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (m.instructions.isNotBlank()) Text(m.instructions, style = MaterialTheme.typography.bodyMedium)
        if (m.note.isNotBlank()) Text(m.note, style = MaterialTheme.typography.bodyMedium)
        Text(
            "Started ${m.startDay}" + (m.endDay?.let { ", ends $it" } ?: "") + (m.refillAt?.let { ", warn at $it left" } ?: ""),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (m.times.isNotEmpty()) ToggleRow("Remind me", m.remind) { heal.setMedicationRemind(m.id, it) }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            DigitsField(
                refillText, { refillText = it }, 6, Modifier.weight(1f), label = "Doses left",
            )
            PixelButton("Save count", {
                val count = refillText.toIntOrNull()
                if (count == null) { onMessage("Enter a count." to NoticeTone.WARNING); model.refused("Enter a count.") }
                else { val out = heal.refillMedication(m.id, count); if (out.record == null) model.refusedSave(out.refused) else model.saved() }
            }, color = Pixel.InkSoft, compact = true)
        }
        PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Edit", onEdit, color = Pixel.Tone, compact = true)
            when (m.status) {
                MedicationStatus.ACTIVE -> PixelButton("Pause", { heal.setMedicationStatus(m.id, MedicationStatus.PAUSED) }, color = Pixel.InkSoft, compact = true)
                MedicationStatus.PAUSED, MedicationStatus.STOPPED -> PixelButton("Resume", { heal.setMedicationStatus(m.id, MedicationStatus.ACTIVE) }, color = Pixel.InkSoft, compact = true)
            }
            if (m.status != MedicationStatus.STOPPED) {
                PixelButton("Stop", { heal.setMedicationStatus(m.id, MedicationStatus.STOPPED) }, color = Pixel.InkSoft, compact = true)
            }
            PixelButton("Delete", { deleteMedicationRecord(model, m) }, color = Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun MedicationLog(model: AppModel) {
    val heal = model.heal
    val data = model.healData
    val doses = data.doses.sortedByDescending { it.atMillis }.take(15)
    if (doses.isEmpty()) return
    Accordion("Earlier doses") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            doses.forEachIndexed { i, d ->
                fun delete() {
                    val before = model.healData
                    heal.deleteDose(d.id)
                    model.offerUndo("Deleted: dose", heal.undoTo(before))
                }
                if (i > 0) Rule()
                androidx.compose.runtime.key(d.id) {
                    app.pokeplan.ui.screens.SwipeRow(::delete, "Delete dose", model.stillMotion()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(vertical = Spacing.XS)) {
                            Column(Modifier.weight(1f)) {
                                Text(data.medications.firstOrNull { it.id == d.medicationId }?.name ?: "Removed medication", style = MaterialTheme.typography.bodyMedium)
                                Text("${app.pokeplan.ui.AppFormats.date(d.day)} ${clockText(d.time)}, ${d.status.label.lowercase()}", style = MaterialTheme.typography.bodyMedium)
                            }
                            PixelButton("Delete", ::delete, color = Pixel.InkSoft, compact = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MedicationForm(model: AppModel, editing: Medication?, onDone: () -> Unit) {
    val draft = model.formDraft("heal:medication:${editing?.id}")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    val heal = model.heal
    val today = model.store.today
    var name by draft.kept("name") { mutableStateOf(editing?.name.orEmpty()) }
    var strength by draft.kept("strength") { mutableStateOf(editing?.strength.orEmpty()) }
    var instructions by draft.kept("instructions") { mutableStateOf(editing?.instructions.orEmpty()) }
    var note by draft.kept("note") { mutableStateOf(editing?.note.orEmpty()) }
    var times by draft.kept("times") { mutableStateOf(editing?.times.orEmpty()) }
    var startDay by draft.kept("startDay") { mutableStateOf(editing?.startDay ?: today) }
    var endDay by draft.kept("endDay") { mutableStateOf(editing?.endDay) }
    var supply by draft.kept("supply") { mutableStateOf(editing?.supplyLeft?.toString().orEmpty()) }
    var refillAt by draft.kept("refillAt") { mutableStateOf(editing?.refillAt?.toString().orEmpty()) }
    var remind by draft.kept("remind") { mutableStateOf(editing?.remind ?: true) }
    var more by draft.kept("more") { mutableStateOf(editing != null) }
    var line by draft.kept("editing") { mutableStateOf<String?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(name, strength, instructions, note, times, startDay, endDay, supply, refillAt) { problem = null }
    fun save() {
        val supplyCount = supply.toIntOrNull()
        val refillCount = refillAt.toIntOrNull()
        val out = if (editing == null) {
            heal.addMedication(name, strength, instructions, times, startDay, endDay, note, remind, supplyCount, refillCount)
        } else {
            heal.updateMedication(
                editing.copy(
                    name = name, strength = strength, instructions = instructions, note = note, times = times,
                    startDay = startDay, endDay = endDay, remind = remind, supplyLeft = supplyCount, refillAt = refillCount,
                ),
            )
        }
        if (out.record == null) { problem = out.refused ?: "Not saved. Check the entry and try again."; model.refusedSave(out.refused) }
        else { model.saved(); onDone() }
    }
    OpenSection {
        FormStack {
            FormGroup {
                PixelField(name, { name = it.take(HealRules.MEDICATION_NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name", singleLine = true, large = true)
            }
            Column {
                FormSetting("Times", times.joinToString(", ") { clockText(it) }, line, { line = it }) {
                    times.forEach { time ->
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelTimeField(time, { nt -> nt?.let { times = (times - time + it).distinct().sorted() } }, ModuleAccent.HEAL.accent, Modifier.weight(1f), label = "Time")
                            PixelButton("Remove", { times = times - time }, color = Pixel.InkSoft, compact = true)
                        }
                    }
                    if (times.size < HealRules.MEDICATION_TIMES_MAX) {
                        var next by draft.kept("next") { mutableStateOf(if (times.isEmpty()) LocalTime(9, 0) else shift(times.last(), 120)) }
                        PixelTimeField(next, { it?.let { t -> next = t } }, ModuleAccent.HEAL.accent, label = "New time")
                        PixelButton("Add a time at ${clockText(next)}", { times = (times + next).distinct().sorted() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    }
                }
                if (times.isNotEmpty()) ToggleRow("Remind me", remind) { remind = it }
            }
            FormDisclosure("Additional details", more, { more = !more }) {
                Column {
                    FormSetting("Strength", strength, line, { line = it }) {
                        PixelField(strength, { strength = it.take(HealRules.MEDICATION_STRENGTH_MAX) }, Modifier.fillMaxWidth(), label = "Strength", singleLine = true)
                    }
                    FormSetting("Instructions", instructions, line, { line = it }) {
                        PixelField(instructions, { instructions = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Instructions from your clinician")
                    }
                    FormSetting("Notes", note, line, { line = it }) {
                        PixelField(note, { note = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Notes")
                    }
                    FormSetting("Started", startDay.short(), line, { line = it }) {
                        PixelDateField(startDay, today, ModuleAccent.HEAL.accent, { it?.let { d -> startDay = d } })
                    }
                    FormSetting("Ends", endDay?.short() ?: "No end date", line, { line = it }) {
                        PixelDateField(endDay, today, ModuleAccent.HEAL.accent, { d -> endDay = d }, noneLabel = "No end date")
                    }
                    FormSetting("Doses left", supply, line, { line = it }) {
                        DigitsField(supply, { supply = it }, 6, Modifier.fillMaxWidth(), label = "Doses left")
                    }
                    FormSetting("Warn at", refillAt, line, { line = it }) {
                        DigitsField(refillAt, { refillAt = it }, 6, Modifier.fillMaxWidth(), label = "Warn at")
                    }
                }
            }
            FormSave(if (editing == null) "Add" else "Save", { save() }, ModuleAccent.HEAL.accent, enabled = name.isNotBlank())
            problem?.let { Report(model, it, NoticeTone.WARNING) }
        }
    }
}

@Composable
internal fun WaterReminderTimes(model: AppModel) {
    val heal = model.heal
    val settings = model.healData.settings
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        settings.hydrationReminders.forEach { t ->
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelTimeField(t, { nt -> nt?.let { heal.setHydrationReminders(settings.hydrationReminders - t + it) } }, ModuleAccent.HEAL.accent, Modifier.weight(1f), label = "Reminder")
                PixelButton("Remove", { heal.setHydrationReminders(settings.hydrationReminders - t) }, color = Pixel.InkSoft, compact = true)
            }
        }
        if (settings.hydrationReminders.size < HealSettings.MAX_REMINDERS) {
            var next by remember(settings.hydrationReminders) { mutableStateOf(if (settings.hydrationReminders.isEmpty()) LocalTime(10, 0) else shift(settings.hydrationReminders.last(), 120)) }
            PixelTimeField(next, { it?.let { t -> next = t } }, ModuleAccent.HEAL.accent, label = "New reminder")
            PixelButton("Add a reminder at ${clockText(next)}", { heal.setHydrationReminders(settings.hydrationReminders + next) }, Modifier.fillMaxWidth(), Pixel.Tone, compact = true)
        }
    }
}

@Composable
internal fun DrinkSizes(model: AppModel) {
    val saved = model.healData.settings.drinkSizesMl
    val sizes = HealRules.drinkSizes(model.healData.settings)
    var typed by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf<String?>(null) }
    fun add() {
        val ml = typed.toIntOrNull() ?: return
        problem = (HealRules.checkDrinkSize(sizes, ml) as? Check.Refused)?.reason
        if (problem == null) { model.heal.setDrinkSizes(sizes + ml); typed = "" }
    }
    app.pokeplan.ui.screens.BoxRows {
        sizes.forEach { ml ->
            RecordRow("$ml ml", trail = { if (sizes.size > 1) PixelIconButton("close", "Remove $ml ml", { problem = null; model.heal.setDrinkSizes(sizes - ml) }, Pixel.InkSoft) })
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
        DigitsField(typed, { typed = it; problem = null }, 4, Modifier.weight(1f), label = "Another size (ml)", error = problem)
        PixelButton("Add", ::add, color = Pixel.InkSoft, enabled = typed.toIntOrNull() != null, compact = true)
    }
    if (saved != null) PixelButton("Back to the usual sizes", { problem = null; model.heal.setDrinkSizes(null) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HealSettingsView(model: AppModel) {
    val heal = model.heal
    val settings = model.healData.settings
    app.pokeplan.ui.screens.SettingsSection {
        app.pokeplan.ui.screens.MeLine("Import", "Connections") { model.healSection = HealSection.CONNECTIONS }
        app.pokeplan.ui.screens.MeLine("Water target", settings.hydrationTargetMl?.let { "${litres(it)} L" } ?: "Not set") {
            openingWaterTarget = true
            model.healAdd = false
            model.healWellnessTab = 1
            model.healSection = HealSection.WELLNESS
        }
        var sizing by remember { mutableStateOf(false) }
        app.pokeplan.ui.screens.MeLine("Drink sizes", app.pokeplan.kit.plural(HealRules.drinkSizes(settings).size, "size", "sizes")) { sizing = !sizing }
        if (sizing) app.pokeplan.ui.screens.SettingBlock { DrinkSizes(model) }
    }
    app.pokeplan.ui.screens.SettingsSection("Today") {
        app.pokeplan.ui.screens.SettingBlock {
            Accordion("Lines on Today", summary = "${TodayMetric.entries.count { HealRules.onToday(settings, it) }} of ${TodayMetric.entries.size}") {
                app.pokeplan.ui.screens.BoxRows { TodayMetric.entries.forEach { m -> app.pokeplan.ui.screens.SettingSwitch(m.label, HealRules.onToday(settings, m)) { heal.setTodayMetric(m, it) } } }
            }
        }
        app.pokeplan.ui.screens.SettingSwitch("Gentle ideas towards your targets", settings.gentleIdeas) { heal.setGentleIdeas(it) }
    }
    app.pokeplan.ui.screens.SettingsSection("Food") {
        app.pokeplan.ui.screens.SettingBlock {
            Accordion("Names of the meals") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    var open by remember { mutableStateOf<MealSlot?>(null) }
                    MealSlot.entries.forEach { m ->
                        app.pokeplan.ui.screens.MeLine(m.label, FoodRules.slotLabel(settings, m)) { open = if (open == m) null else m }
                        if (open == m) {
                            var label by remember { mutableStateOf(FoodRules.slotLabel(settings, m)) }
                            PixelField(label, { label = it.take(FoodRules.LABEL_MAX); heal.setMealLabel(m, label) }, Modifier.fillMaxWidth(), label = m.label, singleLine = true)
                        }
                    }
                }
            }
        }
        app.pokeplan.ui.screens.SettingBlock {
            Accordion("Daily targets, if you want them") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    var open by remember { mutableStateOf<Nutrient?>(null) }
                    Nutrient.entries.forEach { n ->
                        app.pokeplan.ui.screens.MeLine(n.label, settings.foodTargets[n]?.let { "${figure(it)} ${n.unit}" } ?: "Not set") { open = if (open == n) null else n }
                        if (open == n) {
                            var value by remember { mutableStateOf(settings.foodTargets[n]?.let { figure(it) }.orEmpty()) }
                            DecimalField(value, { value = it; heal.setFoodTarget(n, it.replace(',', '.').toDoubleOrNull()) }, 8, Modifier.fillMaxWidth(), label = "${n.label} (${n.unit})")
                        }
                    }
                }
            }
        }
    }
    app.pokeplan.ui.screens.InMe(model, if (settings.reminders) "On" else "Off", settings.fieldResearch, app.pokeplan.ui.screens.Module.HEAL.name in model.data.settings.lockedModules)
    app.pokeplan.ui.screens.CopyModulePrompt(model, app.pokeplan.ui.screens.Module.HEAL)
}

/** The suggestions towards the player's own targets, under today's box (HEAL.md "Gentle ideas"). */
/** One plain fact about the player's own data at the top of a place (HEAL.md 2.4): softer ink, no colour, nothing when there is too little to say. */
@Composable
internal fun InsightLine(model: AppModel, view: InsightView) {
    val text = HealInsights.forView(view, model.healData, model.store.today, model.data.settings.weekStart) ?: return
    Text(text, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
}
