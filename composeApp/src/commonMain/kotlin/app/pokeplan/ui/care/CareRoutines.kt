package app.pokeplan.ui.care

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.pokeplan.care.Routine
import app.pokeplan.care.RoutineStep
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.PixelTimeField
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

private val STARTERS = listOf(
    "Water" to "Drink a glass of water", "Stretch" to "Stretch for five minutes",
    "Walk" to "Go for a short walk", "Wind down" to "Wind down without the phone",
)

/** A step as it is being typed: the timer stays text until it is saved. */
private data class TypedStep(val text: String = "", val minutes: String = "")

/** What the routine editor holds until Save (CARE.md, "Routines"). */
internal class RoutineDraft(routine: Routine?) {
    var title by mutableStateOf(routine?.title.orEmpty())
    var time by mutableStateOf<LocalTime?>(routine?.time)
    var days by mutableStateOf(routine?.days.orEmpty())
    private val steps = mutableStateListOf<TypedStep>().apply {
        routine?.steps?.forEach { add(TypedStep(it.text, it.minutes?.toString().orEmpty())) }
    }

    val canSave: Boolean get() = title.isNotBlank()

    fun save(model: AppModel, id: String?) {
        if (!canSave) return
        val kept = steps.map { RoutineStep(it.text, it.minutes.toIntOrNull()) }
        // Read the routine as it is now: it may have been ticked since the page opened.
        val current = model.care.data.routines.firstOrNull { it.id == id }
        if (current == null) model.care.addRoutine(title, time, days, steps = kept)
        else model.care.updateRoutine(current.copy(title = title.trim(), time = time, days = days, steps = kept))
    }

    @Composable
    fun Fields() {
        var timeOpen by remember { mutableStateOf(false) }
        PixelField(
            title, { title = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, label = "Name",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        SettingLine("Time", time?.let { AppFormats.time(it) }.orEmpty(), { timeOpen = !timeOpen }, placeholder = "Any time")
        if (timeOpen) PixelTimeField(time, { time = it }, ModuleAccent.CARE.accent, label = "Time", noneLabel = "No time")
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            FormLabel("Days")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                DayOfWeek.entries.forEach { d ->
                    TabButton(
                        dayNames[d.ordinal].take(2), d in days, { days = if (d in days) days - d else days + d },
                        Modifier.weight(1f).semantics { contentDescription = d.name.lowercase().replaceFirstChar { it.uppercase() } },
                        key = ModuleAccent.CARE.accent, horizontal = 0.dp,
                    )
                }
            }
            if (days.isEmpty()) Text("None chosen means every day.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            SectionLabel("Steps")
            steps.forEachIndexed { i, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                    PixelField(
                        step.text, { steps[i] = step.copy(text = it.take(RoutineStep.MAX_TEXT)) }, Modifier.weight(1f), singleLine = true, label = "Step ${i + 1}",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                    PixelField(
                        step.minutes, { typed -> steps[i] = step.copy(minutes = typed.filter { it.isDigit() }.take(2)) }, Modifier.width(72.dp), singleLine = true,
                        label = "Minutes", placeholder = "-", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    PixelIconButton("trash", "Remove step ${i + 1}", { steps.removeAt(i) }, Pixel.InkSoft)
                }
            }
            if (steps.size < RoutineStep.MAX_STEPS) PixelButton("Add a step", { steps.add(TypedStep()) }, color = Pixel.InkSoft, compact = true)
        }
    }
}

/** A page with a scrolling body and keys at its foot. */
@Composable
internal fun CareStepPage(foot: @Composable RowScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).pageFrame(), verticalArrangement = Arrangement.spacedBy(Spacing.L), content = content)
        PageFoot(content = foot)
    }
}

/** The name of what is being walked through over one bar a step; [done] bars are filled. */
@Composable
internal fun StepBars(name: String, done: Int, total: Int, spoken: String) {
    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = spoken }, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(name, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            repeat(total) { i -> Box(Modifier.weight(1f).height(6.dp).background(if (i < done) ModuleAccent.CARE.accent else Pixel.Border)) }
        }
    }
}

@Composable
internal fun RoutinePage(model: AppModel, page: CarePage.Edit) {
    val data = model.careData
    val draft = remember(page.id) { RoutineDraft(data.routines.firstOrNull { it.id == page.id }) }
    CareStepPage(foot = {
        PixelButton("Save", { draft.save(model, page.id); model.carePage = page.from }, Modifier.weight(1f), ModuleAccent.CARE.accent, enabled = draft.canSave, main = true)
    }) { draft.Fields() }
}

/** The editor inside the Routines page while it has none (DESIGN_SYSTEM: the form is already open on an empty list). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FirstRoutineForm(model: AppModel) {
    val draft = remember { RoutineDraft(null) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        // Ideas that fill the name; nothing is added until the player saves.
        PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            STARTERS.forEach { (label, name) -> PixelButton(label, { draft.title = name }, color = Pixel.InkSoft, compact = true) }
        }
        draft.Fields()
        FormSave("Add routine", { draft.save(model, null) }, ModuleAccent.CARE.accent, enabled = draft.canSave)
    }
}

/** A routine's steps, one a page. The last one ticks the routine; leaving early changes nothing. */
@Composable
internal fun RoutineStepsPage(model: AppModel, page: CarePage.Steps) {
    val routine = model.careData.routines.firstOrNull { it.id == page.id }
    var at by rememberSaveable(page.id) { mutableStateOf(0) }
    if (routine == null || routine.steps.isEmpty()) {
        LaunchedEffect(Unit) { model.carePage = page.from }
        return
    }
    val index = at.coerceIn(0, routine.steps.lastIndex)
    val step = routine.steps[index]
    val last = index == routine.steps.lastIndex
    var startedAt by rememberSaveable(page.id, index) { mutableStateOf<Long?>(null) }
    val total = (step.minutes ?: 0) * 60
    val left = startedAt?.let { (total - ((model.now - it) / 1000).toInt()).coerceIn(0, total) } ?: total
    val over = startedAt != null && left == 0
    LaunchedEffect(over) { if (over) model.haptic() }
    CareStepPage(foot = {
        if (index > 0) PixelButton("Back", { at = index - 1 }, Modifier.weight(1f), Pixel.InkSoft)
        PixelButton(if (last) "Done" else "Next", {
            if (!last) { model.haptic(); at = index + 1 } else {
                model.confirmFeel(Sfx.SELECT)
                if (!routine.doneOn(model.care.today)) model.care.completeRoutine(routine.id)
                model.carePage = page.from
            }
        }, Modifier.weight(2f), ModuleAccent.CARE.accent, main = true)
    }) {
        StepBars(routine.title, index + 1, routine.steps.size, "${routine.title}: step ${index + 1} of ${routine.steps.size}")
        Text(step.text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (total > 0) {
            Text("${left / 60}:${(left % 60).toString().padStart(2, '0')}", style = MaterialTheme.typography.displaySmall, color = Pixel.Ink)
            if (over) Text("Time is up.", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            else PixelButton(if (startedAt == null) "Start timer" else "Start again", { startedAt = model.now }, color = Pixel.InkSoft, compact = true)
        }
    }
}
