package app.pokeplan.ui.heal

import androidx.compose.runtime.LaunchedEffect
import app.pokeplan.ui.integrations.LinkedRecordsSection
import app.pokeplan.integrations.RecordRef
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.screens.StatRow
import app.pokeplan.ui.screens.Confirm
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
import app.pokeplan.kit.Periods
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.screens.UpTo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import app.pokeplan.ui.plan.duration
import app.pokeplan.ui.pokemon.HealPartyPanel
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.FirstRecordEgg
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
private fun ml(v: Int) = if (v >= 1000) HealRules.format(v / 1000.0) + " L" else "$v ml"

internal fun healSubtitle(model: AppModel): String {
    val minutes = HealRules.activeMinutes(model.healData, model.store.today)
    return if (minutes == null) "activity, water, sleep" else HealRules.duration(minutes) + " active today"
}

@Composable
internal fun HealScreen(model: AppModel, openPokemon: (String) -> Unit = {}) {
    ScreenSwitch(model.healSection, depth = { if (it == null) 0 else 1 }) { section -> HealPage(model, section, openPokemon) }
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
    val footed = section == HealSection.ACTIVITY || section == HealSection.RECORDS || section == HealSection.WELLNESS
    SectionScaffold(if (section == HealSection.WELLNESS) bodyTitle(model) else section.label, null, onBack = { model.healSection = null }, icon = section.icon, color = Module.HEAL.look.header, trailing = { HealMenuKey(model) }, scroll = !footed) {
        when (section) {
            HealSection.ACTIVITY -> ActivityView(model)
            HealSection.WELLNESS -> WellnessPlace(model)
            HealSection.RECORDS -> RecordsPlace(model)
            HealSection.CONNECTIONS -> HealConnectionsView(model)
            HealSection.SETTINGS -> HealSettingsView(model)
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
    ModuleMenuKey(model, Module.HEAL, sections, model.healSection?.name) { key -> model.healWellnessTab = 0; model.healAdd = false; model.healSection = key?.let(HealSection::valueOf) }
}

@Composable
private fun HealMenu(model: AppModel, onBack: () -> Unit, openPokemon: (String) -> Unit) {
    val data = model.healData
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(Module.HEAL.label, mark = { app.pokeplan.ui.screens.ModuleMark(Module.HEAL) }, onBack = onBack, color = Module.HEAL.look.header, trailing = { HealMenuKey(model) })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame(),
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
        ) {
            ModuleLeadStage(model, Module.HEAL, model.data.player.healLead, model.store.moduleEvent(app.pokeplan.app.GameStore.HEAL_LOG_PREFIX), openPokemon = openPokemon)
            FirstRecordEgg(model, Tutorials.HEAL_WALK, data.activities.size + data.hydration.size + data.sleep.size)
            TodayList(model)
            GentleIdeas(model)
            app.pokeplan.ui.pokemon.MethodPanel(model, app.pokeplan.core.life.LifeModule.HEAL)
            HealPartyPanel(model, openPokemon)
        }
    }
}

@Composable
private fun HistoryBox(content: @Composable () -> Unit) = Column { content() }

@Composable
internal fun HistoryRow(onClick: (() -> Unit)? = null, onClickLabel: String? = null, trail: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().let { if (onClick != null) it.defaultMinSize(minHeight = Spacing.Target).clickable(onClickLabel = onClickLabel, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick) else it }.padding(vertical = Spacing.S),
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
    MedicationView(model, query, { query = it }) { OtherRecords(model, query) { form = it } }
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
    var adding by remember { mutableStateOf(false) }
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
        if (out.record == null) message = (out.refused ?: "Not saved. Check the entry and try again.") to NoticeTone.WARNING
        else { message = null; model.say("Saved."); note = ""; distance = ""; more = false; endedAt = null; adding = false; drafts.clear(); templateId = null; model.haptic(); model.effect(Sfx.HEAL) }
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
                    FormGroup {
                        if (savedTemplates.isNotEmpty()) PixelDropdown(
                            listOf<app.pokeplan.heal.WorkoutTemplate?>(null) + savedTemplates, savedTemplates.firstOrNull { it.id == templateId }, { it?.name ?: "None" },
                            { t -> templateId = t?.id; if (t != null) { type = t.type; minutes = t.minutes; drafts.clear(); drafts.addAll(t.exercises.toDrafts()); more = true } },
                            Modifier.fillMaxWidth(), label = "From a template",
                        )
                        PixelDropdown(ActivityType.entries.toList(), type, { it?.label ?: "" }, { t -> if (t != null) type = t }, Modifier.fillMaxWidth(), label = "What did you do?")
                        PixelDurationField(minutes, { minutes = it }, ModuleAccent.HEAL.accent, label = "How long", presets = listOf(15, 30, 45, 60))
                    }
                    FormDisclosure("Additional details", more, { more = !more }) {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelMomentField(endedAt ?: model.store.nowMillis, { endedAt = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "It ended")
                            DecimalField(distance, { distance = it }, 7, Modifier.fillMaxWidth(), label = "Distance (km)")
                            ExercisesEditor(drafts, weightUnit, usedNames)
                            PixelField(note, { note = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                        }
                    }
                    FormSave("Save", ::save, ModuleAccent.HEAL.accent, enabled = (minutes ?: 0) > 0)
                    PixelButton("Cancel", { adding = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    message?.let { (text, tone) -> Report(model, text, tone) }
                }
            }
            return@FootedPage
        }
        if (showTemplates && savedTemplates.isNotEmpty()) TemplateList(model)
        ActivityWeek(model)
        InsightLine(model, InsightView.ACTIVITY)
        val today = model.store.today
        val longer = remember(model.healData, today) { HealTrends.of(TrendView.ACTIVITY, model.healData, today, HealTrends.WINDOW) != null }
        if (longer) Accordion("Longer view") { MetricChart(model, TrendView.ACTIVITY) }
        if (all.isEmpty()) EmptyState("Nothing logged yet", icon = HealSection.ACTIVITY.icon)
        else Column {
            var month: Pair<Int, Int>? = null
            all.take(shown).forEach { a ->
                val of = a.day.year to a.day.month.ordinal
                if (of != month) {
                    month = of
                    SectionLabel(a.day.month.name.lowercase().replaceFirstChar { it.uppercase() } + if (a.day.year == today.year) "" else " ${a.day.year}")
                } else HorizontalDivider(color = Pixel.Border)
                ActivityRow(model, a) { open = if (open == a.id) null else a.id }
                if (open == a.id) ActivityOptions(model, a) { open = null }
            }
        }
        if (all.size > shown) ShowOlder { shown += PAGE }
    }
}

@Composable
private fun TemplateList(model: AppModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        SectionLabel("Templates")
        model.healData.workoutTemplates.forEach { t ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Column(Modifier.weight(1f)) {
                    Text(t.name, style = MaterialTheme.typography.bodyLarge)
                    Text(listOf(t.type.label, HealRules.duration(t.minutes), t.exercises.size.takeIf { it > 0 }?.let { "$it exercises" }).filterNotNull().joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                app.pokeplan.ui.theme.PixelIconButton("trash", "Delete template ${t.name}", { val before = model.healData; model.heal.deleteTemplate(t.id); model.offerUndo("Deleted: template") { model.heal.restore(before) } }, Pixel.InkSoft)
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
    var editing by remember { mutableStateOf(false) }
    val active = goals.firstOrNull { it.status == GoalStatus.ACTIVE }
    val figure = when {
        active != null -> "${HealRules.progress(active, data, today, first).done ?: 0} of ${active.target} ${active.kind.unit}"
        goals.isNotEmpty() -> "Goal paused"
        else -> "Set a goal"
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clickable(onClickLabel = "Goals", role = androidx.compose.ui.semantics.Role.Button) { editing = !editing },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PixelTitle("This week", Modifier.weight(1f))
            Text("$figure >", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        WeekBars(days, minutes, today, "minutes")
        if (editing) ActivityGoals(model)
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
                Text(d.dayOfWeek.name.take(1), style = MaterialTheme.typography.bodySmall, color = if (d == today) Pixel.Ink else Pixel.InkSoft)
            }
        }
    }
}

private val WEEK_BAR = 64.dp

@Composable
private fun ActivityRow(model: AppModel, a: ActivityRecord, onClick: () -> Unit) {
    val again: @Composable () -> Unit = {
        if (a.source == SourceKind.MANUAL) PixelButton("Again", {
            val out = model.heal.repeatActivity(a)
            val added = out.record
            if (added == null) model.say(out.refused ?: "Not saved. Check the entry and try again.", app.pokeplan.ui.FeedbackKind.ERROR)
            else { model.haptic(); model.effect(Sfx.HEAL); model.offerUndo("Added: ${a.type.label}") { model.heal.deleteActivity(added.id) } }
        }, color = Pixel.InkSoft, compact = true)
    }
    HistoryRow(onClick = onClick, onClickLabel = "Show options", trail = again) {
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
            PixelDropdown(ActivityType.entries.toList(), type, { it?.label ?: "" }, { t -> if (t != null) type = t }, Modifier.fillMaxWidth(), label = "Activity")
            PixelDurationField(minutes, { minutes = it }, ModuleAccent.HEAL.accent, label = "How long", presets = listOf(15, 30, 45, 60))
            PixelMomentField(started, { started = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "It started")
            ExercisesEditor(drafts, weightUnit, usedNames)
            error?.let { Report(model, it, NoticeTone.WARNING) }
            PixelField(note, { note = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Save", {
                    val out = model.heal.updateActivity(a.copy(type = type, minutes = minutes ?: 0, startMillis = started, note = note, exercises = drafts.toLines(weightUnit)))
                    if (out.record == null) error = out.refused else onDone()
                }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true)
                PixelButton("Cancel", { editing = false }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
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
                PixelField(templateName, { templateName = it.take(HealRules.EXERCISE_NAME_MAX) }, Modifier.fillMaxWidth(), singleLine = true, label = "Template name")
                error?.let { Report(model, it, NoticeTone.WARNING) }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    PixelButton("Save template", {
                        val out = model.heal.saveTemplate(templateName, a.type, a.minutes, a.exercises)
                        if (out.record == null) error = out.refused else { model.say("Template saved."); naming = false; error = null }
                    }, Modifier.weight(1f), Pixel.Tone, compact = true)
                    PixelButton("Cancel", { naming = false; error = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                }
            } else PixelButton("Save as template", { templateName = a.type.label; naming = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            LinkedRecordsSection(model, RecordRef(RecordRef.ACTIVITY, a.id), listOf(RecordRef.MEMORY, RecordRef.EVENT, RecordRef.JOURNAL))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("Edit", { editing = true }, Modifier.weight(1f), Pixel.Tone, compact = true)
            PixelButton("Delete", { val before = model.healData; model.heal.deleteActivity(a.id); model.offerUndo("Deleted: activity") { model.heal.restore(before) }; onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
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
    LaunchedEffect(model.healAdd) { if (model.healAdd) { adding = true; model.healAdd = false } }
    fun add(v: Int) {
        val at = time?.let { LocalDateTime(day, it).toInstant(zone).toEpochMilliseconds() } ?: if (day == today) model.store.nowMillis else heal.noonOf(day)
        val out = heal.logDrink(v, atMillis = at)
        message = if (out.record == null) out.refused else null
        if (out.record != null) { model.haptic(); model.effect(Sfx.HEAL); custom = ""; adding = false; otherAmount = false }
    }
    val target = data.settings.hydrationTargetMl
    val drinks = data.hydration.filter { it.day == day }.sortedByDescending { it.atMillis }
    FootedPage(foot = if (adding) null else ({ PixelButton("Add a drink", { adding = true }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true) })) {
        if (adding) {
            OpenSection {
                FormStack {
                    FormGroup {
                        FormLabel("Add a drink")
                        PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            listOf(150, 250, 330, 500).forEach { v -> PixelButton("+$v ml", { add(v) }, color = if (v == 250 && !otherAmount) Pixel.Tone else Pixel.InkSoft, compact = true) }
                            if (!otherAmount) PixelButton("Other amount", { otherAmount = true }, color = Pixel.InkSoft, compact = true)
                        }
                        if (otherAmount) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                            DigitsField(custom, { custom = it }, 4, Modifier.weight(1f), label = "Another amount (ml)")
                            PixelButton("Add", { custom.toIntOrNull()?.let(::add) }, color = Pixel.Tone, enabled = custom.toIntOrNull() != null, compact = true)
                        }
                        message?.let { Report(model, it, NoticeTone.WARNING) }
                    }
                    FormDisclosure("Additional details", timing, { timing = !timing; if (!timing) { day = today; time = null } }) {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelDatePicker(day, today, ModuleAccent.HEAL.accent, { day = it })
                            PixelTimeField(
                                time, { time = it }, ModuleAccent.HEAL.accent, label = "At", noneLabel = if (day == today) "Now" else "Noon",
                                reject = { t -> if (day == today && t > model.store.nowMillis.localTime()) "That time has not happened yet" else null },
                            )
                        }
                    }
                    PixelButton("Cancel", { adding = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
            }
            return@FootedPage
        }
        MetricPage(model, TrendView.HYDRATION, note = target?.let { ". Target ${ml(it)}" }.orEmpty())
        InsightLine(model, InsightView.HYDRATION)
        WaterTarget(model)
        Column {
            SectionLabel(if (day == today) "Today" else day.short())
            if (drinks.isEmpty()) Text("No drinks logged", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            var openDrink by remember { mutableStateOf<String?>(null) }
            drinks.forEach { d ->
                DrinkRow(model, d, openDrink == d.id) { openDrink = if (openDrink == d.id) null else d.id }
                HorizontalDivider(color = Pixel.Border)
            }
        }
        val earlier = (1..7).mapNotNull { back ->
            val earlierDay = LocalDate.fromEpochDays(today.toEpochDays() - back)
            HealRules.hydrationOn(data, earlierDay)?.let { earlierDay to it }
        }
        if (earlier.isNotEmpty()) Accordion("Earlier this week", summary = "${earlier.size} ${if (earlier.size == 1) "day" else "days"}") {
            Column {
                earlier.forEach { (d, v) -> Box(Modifier.padding(vertical = Spacing.S)) { StatRow(d.short(), ml(v)) } }
            }
        }
    }
}

/** The one daily target, changed where it is measured (HEAL.md "Water"). HEAL never suggests an amount. */
@Composable
private fun WaterTarget(model: AppModel) {
    val saved = model.healData.settings.hydrationTargetMl
    var editing by remember { mutableStateOf(false) }
    var target by remember(saved) { mutableStateOf(saved?.toString().orEmpty()) }
    if (!editing) PixelButton(if (saved == null) "Set a daily target" else "Change target", { editing = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    else Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        DigitsField(target, { target = it }, 5, Modifier.fillMaxWidth(), label = "Daily target (ml)")
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("Save target", { model.heal.setHydrationTarget(target.toIntOrNull()); editing = false }, Modifier.weight(1f), Pixel.Tone, compact = true)
            PixelButton("No target", { model.heal.setHydrationTarget(null); editing = false }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun DrinkRow(model: AppModel, d: HydrationEntry, open: Boolean, onToggle: () -> Unit) {
    val heal = model.heal
    var editing by remember(d.id) { mutableStateOf(false) }
    var ml by remember(d.id) { mutableStateOf(d.ml.toString()) }
    var name by remember(d.id) { mutableStateOf(d.drink) }
    var at by remember(d.id) { mutableStateOf(d.atMillis) }
    var error by remember(d.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(open) { if (!open) editing = false }
    HistoryRow(onClick = onToggle, onClickLabel = "Show options", trail = { Text(ml(d.ml), style = MaterialTheme.typography.bodyLarge) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Text(clockText(d.atMillis.localTime()), style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
            Text(d.drink.ifBlank { "Water" }, style = MaterialTheme.typography.bodyLarge)
        }
    }
    if (open && !editing) RowKeys({ editing = true }) { val before = model.healData; heal.deleteDrink(d.id); model.offerUndo("Deleted: drink") { heal.restore(before) } }
    if (open && editing) Column(Modifier.padding(bottom = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        DigitsField(ml, { ml = it }, 4, Modifier.fillMaxWidth(), label = "Amount (ml)")
        PixelField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), label = "What was it?", singleLine = true)
        PixelMomentField(at, { at = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "When")
        error?.let { Report(model, it, NoticeTone.WARNING) }
        PixelButton("Save", {
            val out = heal.updateDrink(d.copy(ml = ml.toIntOrNull() ?: 0, drink = name, atMillis = at))
            if (out.record == null) error = out.refused else { error = null; editing = false; model.say("Saved.") }
        }, Modifier.fillMaxWidth(), Pixel.Tone, main = true)
        PixelButton("Cancel", { editing = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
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
    LaunchedEffect(model.healAdd) { if (model.healAdd) { adding = true; model.healAdd = false } }
    var message by remember { mutableStateOf<Pair<String, NoticeTone>?>(null) }
    fun save() {
        val out = heal.logSleep(asleep, woke)
        message = if (out.record == null) (out.refused ?: "Not saved. Check the entry and try again.") to NoticeTone.WARNING else { model.effect(Sfx.HEAL); model.say("Saved."); adding = false; null }
    }
    var sleepRange by remember { mutableStateOf(7) }
    var alarm by remember { mutableStateOf(LocalTime(7, 0)) }
    var settingAlarm by remember { mutableStateOf(false) }
    val nights = remember(data.sleep) { data.sleep.sortedByDescending { it.endMillis } }
    var shown by remember { mutableStateOf(PAGE) }
    FootedPage(foot = if (adding) null else ({ PixelButton("Add a night", { adding = true }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true) })) {
        if (adding) {
            OpenSection {
                FormStack {
                    FormGroup {
                        PixelMomentField(asleep, { asleep = it }, nowMillis, ModuleAccent.HEAL.accent, label = "Fell asleep", dayPresets = listOf("Today" to 0, "Yesterday" to -1))
                        PixelMomentField(woke, { woke = it }, nowMillis, ModuleAccent.HEAL.accent, label = "Woke up")
                        Text(
                            if (woke > asleep) "Slept for ${HealRules.duration(((woke - asleep) / 60_000L).toInt())}." else "Waking up has to be after falling asleep.", // copy-ok: result
                            style = MaterialTheme.typography.bodyLarge, color = if (woke > asleep) Pixel.Ink else Pixel.Danger,
                        )
                    }
                    FormSave("Save", ::save, ModuleAccent.HEAL.accent, enabled = woke > asleep)
                    PixelButton("Cancel", { adding = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    message?.let { (text, tone) -> Report(model, text, tone) }
                }
            }
            return@FootedPage
        }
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
        Column {
            SectionLabel("Nights")
            if (nights.isEmpty()) Text("No nights logged", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            var openNight by remember { mutableStateOf<String?>(null) }
            nights.take(shown).forEach { s ->
                NightRow(model, s, openNight == s.id) { openNight = if (openNight == s.id) null else s.id }
                HorizontalDivider(color = Pixel.Border)
            }
        }
        if (nights.size > shown) ShowOlder { shown += PAGE }
    }
}

@Composable
private fun NightRow(model: AppModel, s: SleepRecord, open: Boolean, onToggle: () -> Unit) {
    val heal = model.heal
    var editing by remember(s.id) { mutableStateOf(false) }
    var asleep by remember(s.id) { mutableStateOf(s.startMillis) }
    var woke by remember(s.id) { mutableStateOf(s.endMillis) }
    var note by remember(s.id) { mutableStateOf(s.note) }
    var error by remember(s.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(open) { if (!open) editing = false }
    HistoryRow(onClick = onToggle, onClickLabel = "Show options") {
        Text(HealRules.duration(s.minutes), style = MaterialTheme.typography.bodyLarge)
        Text("${clockText(s.startMillis.localTime())} to ${clockText(s.endMillis.localTime())}, woke ${s.day.short()}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
    if (open && !editing) RowKeys({ editing = true }) { val before = model.healData; heal.deleteSleep(s.id); model.offerUndo("Deleted: sleep") { heal.restore(before) } }
    if (open && editing) Column(Modifier.padding(bottom = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        PixelMomentField(asleep, { asleep = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "Fell asleep")
        PixelMomentField(woke, { woke = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "Woke up")
        PixelField(note, { note = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note")
        error?.let { Report(model, it, NoticeTone.WARNING) }
        PixelButton("Save", {
            val out = heal.updateSleep(s.copy(startMillis = asleep, endMillis = woke, note = note))
            if (out.record == null) error = out.refused else { error = null; editing = false; model.say("Saved.") }
        }, Modifier.fillMaxWidth(), Pixel.Tone, main = true)
        PixelButton("Cancel", { editing = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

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
    var message by remember { mutableStateOf<Pair<String, NoticeTone>?>(null) }
    LaunchedEffect(model.healAdd) { if (model.healAdd) { adding = true; model.healAdd = false } }
    fun pick(t: MeasureType) { type = t; unit = if (t == MeasureType.WEIGHT) data.settings.weightUnit else t.units.first() }
    fun save() {
        val v = value.replace(',', '.').toDoubleOrNull()
        val out = if (v == null) null else heal.logMeasurement(type, v, unit, label, atMillis = at ?: model.store.nowMillis)
        message = when {
            out == null -> "Enter a number." to NoticeTone.WARNING
            out.record == null -> (out.refused ?: "Not saved. Check the entry and try again.") to NoticeTone.WARNING
            else -> null
        }
        if (out?.record != null) { value = ""; label = ""; at = null; adding = false; model.say("Saved.") }
    }
    var shown by remember { mutableStateOf(10) }
    var openMeasure by remember { mutableStateOf<String?>(null) }
    val again = HealRules.lastWeightToRepeat(data, model.store.today)
    FootedPage(
        foot = if (adding) null else ({
            again?.let { last ->
                val what = HealUnits.show(last, data.settings.weightUnit)
                PixelButton("Again: $what", {
                    val added = heal.repeatWeight(model.store.today).record
                    if (added != null) { model.haptic(); model.offerUndo("Added: $what") { model.heal.deleteMeasurement(added.id) } }
                }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
            PixelButton("Add a measurement", { adding = true }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true)
        }),
    ) {
        if (adding) {
            OpenSection {
                FormStack {
                    FormGroup {
                        PixelChoice(MeasureType.entries.toList(), type, { it?.label ?: "" }, { t -> if (t != null) pick(t) }, label = "What did you measure?", key = ModuleAccent.HEAL.accent)
                        if (type == MeasureType.OTHER) PixelField(label, { label = it.take(40) }, Modifier.fillMaxWidth(), label = "What is it?", singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                        DecimalField(
                            value, { value = it }, 8, Modifier.weight(1f), label = "Value", placeholder = if (type == MeasureType.WEIGHT) (if (unit == "lb") "150.8" else "68.4") else null,
                            large = true,
                        )
                        if (type.units.size > 1) type.units.forEach { u -> TabButton(u, u == unit, { unit = u }) }
                        else if (type.units.first().isNotEmpty()) Text(type.units.first(), style = MaterialTheme.typography.bodyLarge)
                    }
                    FormDivider()
                    PixelMomentField(at ?: model.store.nowMillis, { at = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "When")
                    FormSave("Save", ::save, ModuleAccent.HEAL.accent, enabled = value.isNotBlank())
                    PixelButton("Cancel", { adding = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    message?.let { (text, tone) -> Report(model, text, tone) }
                }
            }
            return@FootedPage
        }
        MetricPage(model, TrendView.WEIGHT)
        InsightLine(model, InsightView.WEIGHT)
        if (data.measurements.isEmpty()) EmptyState("Nothing here", icon = HealSection.WELLNESS.icon)
        MeasureType.entries.forEach { t ->
            val own = data.measurements.filter { it.type == t }
            if (own.isEmpty()) return@forEach
            Column {
                SectionLabel(t.label)
                own.map { it.unit }.distinct().forEach { u ->
                    HealRules.trendText(data, t, u)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                }
                own.sortedByDescending { it.atMillis }.take(shown).forEach { m ->
                    MeasurementRow(model, m, openMeasure == m.id) { openMeasure = if (openMeasure == m.id) null else m.id }
                    HorizontalDivider(color = Pixel.Border)
                }
            }
        }
        if (MeasureType.entries.any { t -> data.measurements.count { it.type == t } > shown }) ShowOlder { shown += PAGE }
    }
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
    val days = ReadingGroups.daily(model.healData, group)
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
                HistoryRow(onClick = { openDay = if (openDay == d.day) null else d.day }, onClickLabel = "Show options", trail = { Text(d.line, style = MaterialTheme.typography.bodyLarge) }) {
                    Text(d.day.short(), style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
                }
                if (openDay == d.day) RowKeys(null) { val before = model.healData; heal.deleteReadingDay(group, d.day); model.offerUndo("Deleted: ${group.label.lowercase()}") { heal.restore(before) }; openDay = null }
                HorizontalDivider(color = Pixel.Border)
            }
        }
        if (days.size > shown) ShowOlder { shown += PAGE }
    }
}

@Composable
private fun MeasurementRow(model: AppModel, m: Measurement, open: Boolean, onToggle: () -> Unit) {
    val heal = model.heal
    var editing by remember(m.id) { mutableStateOf(false) }
    var value by remember(m.id) { mutableStateOf(HealRules.format(m.value)) }
    var unit by remember(m.id) { mutableStateOf(m.unit) }
    var at by remember(m.id) { mutableStateOf(m.atMillis) }
    var error by remember(m.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(open) { if (!open) editing = false }
    HistoryRow(onClick = onToggle, onClickLabel = "Show options") {
        Text((m.label.takeIf { it.isNotBlank() }?.let { "$it: " }.orEmpty()) + HealUnits.show(m, m.unit), style = MaterialTheme.typography.bodyLarge)
        Text(m.day.short() + " " + clockText(m.atMillis.localTime()), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
    if (open && !editing) RowKeys({ editing = true }) { val before = model.healData; heal.deleteMeasurement(m.id); model.offerUndo("Deleted: measurement") { heal.restore(before) } }
    if (open && editing) Column(Modifier.padding(bottom = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            DecimalField(value, { value = it }, 8, Modifier.weight(1f), label = "Value")
            if (m.type.units.size > 1) m.type.units.forEach { u -> TabButton(u, u == unit, { unit = u }) }
        }
        PixelMomentField(at, { at = it }, model.store.nowMillis, ModuleAccent.HEAL.accent, label = "When")
        error?.let { Report(model, it, NoticeTone.WARNING) }
        PixelButton("Save", {
            val v = value.replace(',', '.').toDoubleOrNull()
            val out = if (v == null) null else heal.updateMeasurement(m.copy(value = v, unit = unit, atMillis = at))
            if (out?.record != null) { error = null; editing = false; model.say("Saved.") } else error = out?.refused ?: "Enter a number."
        }, Modifier.fillMaxWidth(), Pixel.Tone, main = true)
        PixelButton("Cancel", { editing = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

private val GoalKind.title: String get() = label.substringBefore(" (")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivityGoals(model: AppModel) {
    val heal = model.heal
    val data = model.healData
    var adding by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<String?>(null) }
    var kind by remember { mutableStateOf(GoalKind.WEEKLY_ACTIVE_MINUTES) }
    var target by remember { mutableStateOf("") }
    val goals = data.goals.filter { it.kind != GoalKind.DAILY_HYDRATION && it.status != GoalStatus.ARCHIVED }
    SectionGroup {
    if (goals.isEmpty()) {
        if (!adding) Text("No goals", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    } else {
        HistoryBox {
            goals.forEachIndexed { i, g ->
                if (i > 0) HorizontalDivider(color = Pixel.Border)
                val p = HealRules.progress(g, data, model.store.today, model.data.settings.weekStart)
                val figure = if (g.status == GoalStatus.PAUSED) "Paused" else "${p.done ?: "—"} / ${g.target} ${g.kind.unit}"
                Column(
                    Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).clickable(onClickLabel = "Show options", role = androidx.compose.ui.semantics.Role.Button) { open = if (open == g.id) null else g.id }.padding(vertical = Spacing.S),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                        Text(g.kind.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Text(figure, style = MaterialTheme.typography.bodyLarge)
                    }
                    if (g.status != GoalStatus.PAUSED) PixelBar(p.fraction, color = if (p.met) Pixel.Green else Pixel.Tone, label = figure)
                }
                if (open == g.id) Row(Modifier.padding(bottom = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    PixelButton(if (g.status == GoalStatus.PAUSED) "Resume" else "Pause", { heal.setGoalStatus(g.id, if (g.status == GoalStatus.PAUSED) GoalStatus.ACTIVE else GoalStatus.PAUSED) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    PixelButton("Delete", { val before = model.healData; heal.deleteGoal(g.id); model.offerUndo("Deleted: goal") { heal.restore(before) }; open = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                }
            }
        }
        if (!adding) PixelButton("Add a goal", { adding = true }, Modifier.fillMaxWidth(), Pixel.Tone, compact = true, main = true)
    }
    if (adding || goals.isEmpty()) OpenSection {
        FormStack {
            FormGroup {
                PixelDropdown(GoalKind.entries.filter { it != GoalKind.DAILY_HYDRATION }, kind, { it?.title ?: "" }, { k -> if (k != null) kind = k }, Modifier.fillMaxWidth(), label = "New goal")
                DigitsField(target, { target = it }, 5, Modifier.fillMaxWidth(), label = "Target (${kind.unit})")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Cancel", { adding = false; target = "" }, Modifier.weight(1f), Pixel.InkSoft)
                FormSave("Add goal", { target.toIntOrNull()?.let { heal.addGoal(kind, it); target = ""; adding = false } }, ModuleAccent.HEAL.accent, Modifier.weight(1f), enabled = HealRules.goalTargetOk(kind, target.toIntOrNull() ?: 0))
            }
        }
    }
    }
}


@Composable
private fun MedicationView(model: AppModel, query: String, onQuery: (String) -> Unit, below: @Composable () -> Unit) {
    val data = model.healData
    val today = model.store.today
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<Pair<String, NoticeTone>?>(null) }
    val medications = data.medications.filter { HealRules.matches(query, it.name, it.strength, it.instructions, it.note) }
        .sortedWith(compareBy({ it.status != MedicationStatus.ACTIVE }, { it.name.lowercase() }))
    val searchable = data.medications.size + data.symptoms.size + data.appointments.size + data.healthNotes.size > 0
    val edited = editing?.let { id -> data.medications.firstOrNull { it.id == id } }
    val formOpen = adding || edited != null
    FootedPage(
        foot = if (formOpen) null else ({ PixelButton("Add medication", { adding = true }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true) }),
    ) {
        message?.let { (text, tone) -> Report(model, text, tone) }
        if (edited != null) { MedicationForm(model, edited, { editing = null }, { message = it }); return@FootedPage }
        if (adding) { MedicationForm(model, null, { adding = false }, { message = it }); return@FootedPage }
        if (searchable) PixelField(query, onQuery, Modifier.fillMaxWidth(), label = "Search records", singleLine = true)
        if (data.medications.isEmpty()) EmptyState("No medications yet", icon = HealSection.RECORDS.icon)
        val due = medications.flatMap { m -> HealRules.medicationTimesOn(m, today).map { m to it } }.sortedBy { it.second }
        val asNeeded = medications.filter { it.status == MedicationStatus.ACTIVE && it.times.isEmpty() }
        val toggle = { key: String -> open = if (open == key) null else key }
        @Composable
        fun options(m: Medication, key: String) { if (open == key) MedicationOptions(model, m, { editing = m.id; open = null }, { message = it }) }
        if (due.isNotEmpty()) Column {
            PixelTitle("Today")
            due.groupBy { dayPart(it.second) }.forEach { (part, rows) ->
                Text(part, Modifier.padding(top = Spacing.L, bottom = Spacing.S).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                rows.forEach { (m, time) ->
                    val key = "due:${m.id}:$time"
                    DueRow(model, m, time, { toggle(key) }) { message = it }
                    if (open == key && data.doses.none { it.medicationId == m.id && it.day == today && it.time == time }) PixelButton("Skip ${clockText(time)}", {
                        val out = model.heal.logDose(m.id, today, time, DoseStatus.SKIPPED)
                        if (out.record == null) message = (out.refused ?: "Not saved. Check the entry and try again.") to NoticeTone.WARNING
                    }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    options(m, key)
                    HorizontalDivider(color = Pixel.Border)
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
                    if (added == null) message = (out.refused ?: "Not saved. Check the entry and try again.") to NoticeTone.WARNING
                    else { model.haptic(); model.offerUndo("${status.label}: ${m.name}") { model.heal.deleteDose(added.id) } }
                }
                HistoryRow(onClick = { toggle(key) }, onClickLabel = "Show options", trail = { PixelButton("Taken now", { log(DoseStatus.TAKEN) }, color = ModuleAccent.HEAL.accent, compact = true) }) {
                    Text(medicationName(m), style = MaterialTheme.typography.bodyLarge)
                }
                if (open == key) PixelButton("Skip now", { log(DoseStatus.SKIPPED) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                options(m, key)
                HorizontalDivider(color = Pixel.Border)
            }
        }
        if (medications.isNotEmpty()) Column {
            SectionLabel("All medications")
            medications.forEach { m ->
                val key = "all:${m.id}"
                HistoryRow(onClick = { toggle(key) }, onClickLabel = "Show options", trail = { Text(medicationFigure(m) + " >", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }) {
                    Text(medicationName(m), style = MaterialTheme.typography.bodyLarge)
                }
                options(m, key)
                HorizontalDivider(color = Pixel.Border)
            }
        }
        if (query.isBlank()) MedicationLog(model)
        below()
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
                    model.offerUndo("Deleted: dose") { model.heal.restore(before) }
                } else {
                    val out = model.heal.logDose(m.id, today, time, DoseStatus.TAKEN)
                    if (out.record == null) onMessage((out.refused ?: "Not saved. Check the entry and try again.") to NoticeTone.WARNING) else model.haptic()
                }
            }.semantics { contentDescription = "${medicationName(m)} at ${clockText(time)}" },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(24.dp).border(2.dp, accent).background(if (taken) accent else androidx.compose.ui.graphics.Color.Transparent))
        }
        Column(Modifier.weight(1f).defaultMinSize(minHeight = Spacing.Target).clickable(onClickLabel = "Show options", role = androidx.compose.ui.semantics.Role.Button, onClick = onOpen).padding(vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(medicationName(m), style = MaterialTheme.typography.bodyLarge)
            val state = dose?.let { if (taken) "taken ${clockText(it.atMillis.localTime())}" else "skipped" }
            Text(listOfNotNull(clockText(time), state).joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
}

@Composable
private fun MedicationOptions(model: AppModel, m: Medication, onEdit: () -> Unit, onMessage: (Pair<String, NoticeTone>) -> Unit) {
    val heal = model.heal
    var refillText by remember(m.id, m.supplyLeft) { mutableStateOf(m.supplyLeft?.toString().orEmpty()) }
    var asking by remember(m.id) { mutableStateOf(false) }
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
                if (count == null) onMessage("Enter a count." to NoticeTone.WARNING) else heal.refillMedication(m.id, count)
            }, color = Pixel.InkSoft, compact = true)
        }
        if (asking) Confirm("Delete this medication?", "Delete", onConfirm = {
            val before = model.healData
            heal.deleteMedication(m.id)
            model.offerUndo("Deleted: medication") { heal.restore(before) }
        }, onKeep = { asking = false })
        else PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            PixelButton("Edit", onEdit, color = Pixel.Tone, compact = true)
            when (m.status) {
                MedicationStatus.ACTIVE -> PixelButton("Pause", { heal.setMedicationStatus(m.id, MedicationStatus.PAUSED) }, color = Pixel.InkSoft, compact = true)
                MedicationStatus.PAUSED, MedicationStatus.STOPPED -> PixelButton("Resume", { heal.setMedicationStatus(m.id, MedicationStatus.ACTIVE) }, color = Pixel.InkSoft, compact = true)
            }
            if (m.status != MedicationStatus.STOPPED) {
                PixelButton("Stop", { heal.setMedicationStatus(m.id, MedicationStatus.STOPPED) }, color = Pixel.InkSoft, compact = true)
            }
            PixelButton("Delete", { asking = true }, color = Pixel.InkSoft, compact = true)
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
                if (i > 0) HorizontalDivider(color = Pixel.Border)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(vertical = Spacing.XS)) {
                    Column(Modifier.weight(1f)) {
                        Text(data.medications.firstOrNull { it.id == d.medicationId }?.name ?: "Removed medication", style = MaterialTheme.typography.bodyMedium)
                        Text("${d.day} ${clockText(d.time)}, ${d.status.label.lowercase()}", style = MaterialTheme.typography.bodyMedium)
                    }
                    PixelButton("Delete", {
                        val before = model.healData
                        heal.deleteDose(d.id)
                        model.offerUndo("Deleted: dose") { heal.restore(before) }
                    }, color = Pixel.InkSoft, compact = true)
                }
            }
        }
    }
}

@Composable
private fun MedicationForm(model: AppModel, editing: Medication?, onDone: () -> Unit, onMessage: (Pair<String, NoticeTone>) -> Unit) {
    val heal = model.heal
    val today = model.store.today
    var name by remember(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
    var strength by remember(editing?.id) { mutableStateOf(editing?.strength.orEmpty()) }
    var instructions by remember(editing?.id) { mutableStateOf(editing?.instructions.orEmpty()) }
    var note by remember(editing?.id) { mutableStateOf(editing?.note.orEmpty()) }
    var times by remember(editing?.id) { mutableStateOf(editing?.times.orEmpty()) }
    var startDay by remember(editing?.id) { mutableStateOf(editing?.startDay ?: today) }
    var endDay by remember(editing?.id) { mutableStateOf(editing?.endDay) }
    var supply by remember(editing?.id) { mutableStateOf(editing?.supplyLeft?.toString().orEmpty()) }
    var refillAt by remember(editing?.id) { mutableStateOf(editing?.refillAt?.toString().orEmpty()) }
    var remind by remember(editing?.id) { mutableStateOf(editing?.remind ?: true) }
    var more by remember(editing?.id) { mutableStateOf(editing != null) }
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
        if (out.record == null) onMessage((out.refused ?: "Not saved. Check the entry and try again.") to NoticeTone.WARNING)
        else { model.say("Saved."); onDone() }
    }
    OpenSection {
        FormStack {
            FormGroup {
                PixelField(name, { name = it.take(HealRules.MEDICATION_NAME_MAX) }, Modifier.fillMaxWidth(), label = "Name", singleLine = true)
                times.forEach { time ->
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PixelTimeField(time, { nt -> nt?.let { times = (times - time + it).distinct().sorted() } }, ModuleAccent.HEAL.accent, Modifier.weight(1f), label = "Time")
                        PixelButton("Remove", { times = times - time }, color = Pixel.InkSoft, compact = true)
                    }
                }
                if (times.size < HealRules.MEDICATION_TIMES_MAX) {
                    var next by remember(times) { mutableStateOf(if (times.isEmpty()) LocalTime(9, 0) else shift(times.last(), 120)) }
                    PixelTimeField(next, { it?.let { t -> next = t } }, ModuleAccent.HEAL.accent, label = "New time")
                    PixelButton("Add a time at ${clockText(next)}", { times = (times + next).distinct().sorted() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
                if (times.isNotEmpty()) ToggleRow("Remind me", remind) { remind = it }
            }
            FormDisclosure("Additional details", more, { more = !more }) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelField(strength, { strength = it.take(HealRules.MEDICATION_STRENGTH_MAX) }, Modifier.fillMaxWidth(), label = "Strength", singleLine = true)
                    PixelField(instructions, { instructions = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Instructions from your clinician")
                    PixelField(note, { note = it.take(HealRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Notes")
                    FormLabel("Started")
                    PixelDateField(startDay, today, ModuleAccent.HEAL.accent, { it?.let { d -> startDay = d } })
                    FormLabel("Ends")
                    PixelDateField(endDay, today, ModuleAccent.HEAL.accent, { d -> endDay = d }, noneLabel = "No end date")
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        DigitsField(
                            supply, { supply = it }, 6, Modifier.weight(1f), label = "Doses left",
                        )
                        DigitsField(
                            refillAt, { refillAt = it }, 6, Modifier.weight(1f), label = "Warn at",
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Cancel", onDone, Modifier.weight(1f), Pixel.InkSoft)
                FormSave(if (editing == null) "Add" else "Save", { save() }, ModuleAccent.HEAL.accent, Modifier.weight(1f), enabled = name.isNotBlank())
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HealSettingsView(model: AppModel) {
    val heal = model.heal
    val settings = model.healData.settings
    var target by remember { mutableStateOf(settings.hydrationTargetMl?.toString().orEmpty()) }
    var note by remember { mutableStateOf<String?>(null) }
    var asking by remember { mutableStateOf<HealKinds?>(null) }
    var askingAll by remember { mutableStateOf(false) }
    SettingLine("Import", "Connections", { model.healSection = HealSection.CONNECTIONS })
    OpenSection {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Show on Today")
            TodayMetric.entries.forEach { m -> ToggleRow(m.label, HealRules.onToday(settings, m)) { heal.setTodayMetric(m, it) } }
        }
    }
    OpenSection {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Pokémon rewards")
            ToggleRow("Find Pokémon from finished records", settings.fieldResearch) { heal.setFieldResearch(it) }
        }
    }
    OpenSection {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Insights")
            ToggleRow("Show insights: a plain fact on each page", settings.showInsights) { heal.setShowInsights(it) }
            ToggleRow("Gentle ideas towards your targets", settings.gentleIdeas) { heal.setGentleIdeas(it) }
        }
    }
    OpenSection {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Water")
            DigitsField(
                target, { target = it }, 5, Modifier.fillMaxWidth(), label = "Daily target (ml)",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Save target", { heal.setHydrationTarget(target.toIntOrNull()) }, Modifier.weight(1f), Pixel.Tone, compact = true, main = true)
                PixelButton("No target", { target = ""; heal.setHydrationTarget(null) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
    }
    OpenSection {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Reminders")
            ToggleRow("All Heal reminders", settings.reminders) { heal.setReminders(it) }
        }
    }
    OpenSection {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Water reminders")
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
    OpenSection {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Body")
            PixelChoice(listOf("kg", "lb"), settings.weightUnit, { it ?: "" }, { u -> if (u != null) heal.setWeightUnit(u) }, label = "Weight unit", key = ModuleAccent.HEAL.accent)
        }
    }
    OpenSection {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Food")
            Accordion("Names of the meals") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    MealSlot.entries.forEach { m ->
                        var label by remember { mutableStateOf(FoodRules.slotLabel(settings, m)) }
                        PixelField(label, { label = it.take(FoodRules.LABEL_MAX); heal.setMealLabel(m, label) }, Modifier.fillMaxWidth(), label = m.label, singleLine = true)
                    }
                }
            }
            Accordion("Daily targets, if you want them") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Nutrient.entries.forEach { n ->
                        var value by remember { mutableStateOf(settings.foodTargets[n]?.let { figure(it) }.orEmpty()) }
                        DecimalField(value, { value = it; heal.setFoodTarget(n, it.replace(',', '.').toDoubleOrNull()) }, 8, Modifier.fillMaxWidth(), label = "${n.label} (${n.unit})")
                    }
                }
            }
        }
    }
    OpenSection {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Your data")
            val files = model.files
            if (files != null) {
                PixelButton("Export everything", { note = files.save("pokelife-heal.json", heal.export()) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                Accordion("Export") {
                    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        HealKinds.entries.forEach { k -> PixelButton("Export ${k.label.lowercase()}", { note = files.save("pokelife-heal-${k.name.lowercase()}.json", heal.export(setOf(k))) }, color = Pixel.InkSoft, compact = true) }
                    }
                }
            }
            note?.let { Report(model, it) }
            Accordion("Erase data", startOpen = asking != null || askingAll) {
              Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            HealKinds.entries.forEach { k ->
                if (asking == k) {
                    Confirm("Erase all ${k.label.lowercase()} records? This cannot be undone.", "Erase", "Keep them", { heal.erase(k); asking = null }, { asking = null })
                } else PixelButton("Erase ${k.label.lowercase()}", { asking = k; askingAll = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
            if (askingAll) {
                Confirm("Erase every Heal record? This cannot be undone.", "Erase all", "Keep them", { heal.eraseAll(); askingAll = false }, { askingAll = false })
            } else PixelButton("Erase all Heal records", { askingAll = true; asking = null }, Modifier.fillMaxWidth(), Pixel.Danger, compact = true)
              }
            }
        }
    }
}

/** The suggestions towards the player's own targets, under today's box (HEAL.md "Gentle ideas"). */
@Composable
private fun GentleIdeas(model: AppModel) {
    HealRules.gentleIdeas(model.healData, model.store.today, model.data.settings.weekStart).forEach {
        Text(it, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

/** One plain fact about the player's own data at the top of a place (HEAL.md 2.4): softer ink, no colour, nothing when there is too little to say. */
@Composable
internal fun InsightLine(model: AppModel, view: InsightView) {
    val text = HealInsights.forView(view, model.healData, model.store.today, model.data.settings.weekStart) ?: return
    Text(text, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
}
