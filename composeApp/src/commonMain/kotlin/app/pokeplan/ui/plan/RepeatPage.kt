package app.pokeplan.ui.plan

import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.plan.RepeatEnd
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.width
import app.pokeplan.ui.screens.NavSheet
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.app.GameStore
import app.pokeplan.plan.MonthlyRule
import app.pokeplan.plan.PlanDays
import app.pokeplan.plan.Recurrence
import app.pokeplan.plan.Repeat
import app.pokeplan.plan.RepeatMode
import app.pokeplan.plan.RepeatPresets
import app.pokeplan.plan.Task
import app.pokeplan.plan.words
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.TypedValueField
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.title
import app.pokeplan.ui.titleCased
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

private val Repeat.every: Int get() = when (this) {
    is Repeat.Daily -> every
    is Repeat.Weekly -> every
    is Repeat.Monthly -> every
    is Repeat.Yearly -> every
}

private fun Repeat.withEvery(n: Int): Repeat = when (this) {
    is Repeat.Daily -> copy(every = n)
    is Repeat.Weekly -> copy(every = n)
    is Repeat.Monthly -> copy(every = n)
    is Repeat.Yearly -> copy(every = n)
}

/** The longest interval each unit takes (PLAN "Tasks: repeats"). */
private val Repeat.most: Int get() = when (this) {
    is Repeat.Daily -> 365
    is Repeat.Weekly -> 52
    is Repeat.Monthly -> 24
    is Repeat.Yearly -> 10
}

private val KIND_KEYS = listOf(
    RepeatKind.DAILY to "Day", RepeatKind.WEEKLY to "Week", RepeatKind.MONTHLY to "Month", RepeatKind.YEARLY to "Year",
)

/** Which unit key is on. Weekdays is a week with five days picked. */
private val Repeat?.unitKind: RepeatKind? get() = when (this) {
    null -> null
    is Repeat.Daily -> RepeatKind.DAILY
    is Repeat.Weekly -> RepeatKind.WEEKLY
    is Repeat.Monthly -> RepeatKind.MONTHLY
    is Repeat.Yearly -> RepeatKind.YEARLY
}

/** The repeat in one sentence, as the top of the repeat page says it. */
internal fun repeatSentence(repeat: Repeat?, start: LocalDate): String {
    if (repeat == null) return "Does not repeat"
    val rule = (repeat as? Repeat.Monthly)?.rule
    val on = when (rule) {
        is MonthlyRule.DayOfMonth -> " on day ${rule.day}"
        MonthlyRule.LastDay -> " on the last day"
        else -> ""
    }
    if (repeat is Repeat.Weekly) {
        val days = repeat.days.ifEmpty { setOf(start.dayOfWeek) }.sorted().map { it.titleCased }
        val listed = if (days.size == 1) days[0] else days.dropLast(1).joinToString(", ") + " and " + days.last()
        val every = if (repeat.every == 1) "Every week" else "Every ${repeat.every} weeks"
        return "$every, on $listed"
    }
    return (repeat.words(start) + on).replaceFirstChar { it.uppercase() }
}

/**
 * The repeat controls shared by the quick add (set before the task is made) and the repeat page: a key for the unit, how
 * many of them between two repeats, all seven weekdays on one line, then the saved repeats.
 */
@Composable
internal fun RepeatEditor(
    repeat: Repeat?, start: LocalDate, weekStart: DayOfWeek, store: GameStore? = null, onPreset: () -> Unit = {}, keepKey: Boolean = true, onChange: (Repeat?) -> Unit,
) {
    val kind = repeat.unitKind
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        KIND_KEYS.forEach { (k, label) ->
            ChoiceKey(label, k == kind, Modifier.weight(1f), Role.Checkbox) { onChange(if (k == kind) null else k.toRepeat(start)) }
        }
    }
    if (repeat != null) {
        EveryRow(repeat, onChange)
        if (repeat is Repeat.Weekly) WeekdayKeys(repeat, start, weekStart, onChange)
        if (repeat is Repeat.Monthly && (repeat.rule is MonthlyRule.DayOfMonth || repeat.rule is MonthlyRule.LastDay)) MonthDay(repeat, onChange)
    }
    if (store != null) SavedRepeats(store, repeat, start, onPreset, keepKey, onChange)
}

/** A choice as drawn: dark words on a plain key, filled with the module's colour when it is the one. */
@Composable
private fun ChoiceKey(label: String, on: Boolean, modifier: Modifier = Modifier, role: Role = Role.RadioButton, onClick: () -> Unit) {
    if (on) TabButton(label, true, onClick, modifier, role = role, horizontal = 0.dp)
    else TabButton(label, false, onClick, modifier, key = Pixel.InkSoft, role = role, horizontal = 0.dp)
}

/** One less, the number itself (typed for a long interval), one more. */
@Composable
private fun EveryRow(repeat: Repeat, onChange: (Repeat?) -> Unit) {
    val max = repeat.most
    val every = repeat.every
    var typing by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        Text("Every", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        TabButton("-", false, { if (every > 1) onChange(repeat.withEvery(every - 1)) }, Modifier.width(Spacing.Target).semantics { contentDescription = "One less" }, enabled = every > 1, key = Pixel.InkSoft, role = Role.Button, horizontal = 0.dp)
        if (typing) TypedValueField(
            every, { n -> if (n != null && n in 1..max && n != every) onChange(repeat.withEvery(n)) },
            { it.trim().toIntOrNull() }, { it.toString() },
            placeholder = "Every", takes = "A number from 1 to $max", modifier = Modifier.width(72.dp),
            reject = { if (it !in 1..max) "A number from 1 to $max" else null },
        ) else Box(
            Modifier.width(72.dp).defaultMinSize(minHeight = Spacing.Target).clickable(onClickLabel = "Type the number", role = Role.Button) { typing = true },
            contentAlignment = Alignment.Center,
        ) { Text("$every", style = MaterialTheme.typography.titleLarge) }
        TabButton("+", false, { if (every < max) onChange(repeat.withEvery(every + 1)) }, Modifier.width(Spacing.Target).semantics { contentDescription = "One more" }, enabled = every < max, key = Pixel.InkSoft, role = Role.Button, horizontal = 0.dp)
    }
}

@Composable
private fun WeekdayKeys(weekly: Repeat.Weekly, start: LocalDate, weekStart: DayOfWeek, onChange: (Repeat?) -> Unit) {
    val on = weekly.days.ifEmpty { setOf(start.dayOfWeek) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        PlanDays.week(weekStart).forEach { d ->
            ChoiceKey(dayNames[d.ordinal].take(2), d in on, Modifier.weight(1f).semantics { contentDescription = d.titleCased }, Role.Checkbox) {
                val next = if (d in on) on - d else on + d
                if (next.isNotEmpty()) onChange(weekly.copy(days = next))
            }
        }
    }
}

@Composable
private fun MonthDay(monthly: Repeat.Monthly, onChange: (Repeat?) -> Unit) {
    val day = (monthly.rule as? MonthlyRule.DayOfMonth)?.day
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        Text("On day", style = MaterialTheme.typography.bodyLarge)
        TypedValueField(
            day, { d -> if (d != null) onChange(monthly.copy(rule = MonthlyRule.DayOfMonth(d))) },
            { it.trim().toIntOrNull() }, { it.toString() },
            placeholder = "1 to 31", takes = "A day from 1 to 31", modifier = Modifier.weight(1f),
            reject = { if (it !in 1..31) "A day from 1 to 31" else null },
        )
        TabButton("Last day", monthly.rule is MonthlyRule.LastDay, { if (monthly.rule !is MonthlyRule.LastDay) onChange(monthly.copy(rule = MonthlyRule.LastDay)) })
    }
}

/** The saved repeats (PLAN 5.1A): a key each, then Save this repeat or Forget this repeat for the one on screen. */
@Composable
private fun SavedRepeats(store: GameStore, repeat: Repeat?, start: LocalDate, onPreset: () -> Unit, keepKey: Boolean, onChange: (Repeat?) -> Unit) {
    val all = store.data.repeatPresets
    val current = RepeatPresets.matching(all, repeat, start)
    if (all.isNotEmpty()) {
        FieldLabel("Saved")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            all.forEach { p ->
                TabButton(RepeatPresets.label(p.repeat), p == current, { if (p != current) { onChange(p.repeat); onPreset() } })
            }
        }
    }
    if (keepKey) KeepRepeat(store, repeat, start)
}

/** Save this repeat, or Forget this repeat for one already saved. */
@Composable
internal fun KeepRepeat(store: GameStore, repeat: Repeat?, start: LocalDate) {
    val all = store.data.repeatPresets
    val current = RepeatPresets.matching(all, repeat, start)
    if (current != null) PixelButton("Forget this repeat", { store.forgetRepeatPreset(current.id) }, color = Pixel.InkSoft, compact = true)
    else if (repeat != null && all.size < RepeatPresets.MAX) PixelButton("Save this repeat", { store.saveRepeatPreset(repeat, start) }, color = Pixel.InkSoft, compact = true)
}

/** The next [count] days [repeat] falls on from today, keeping what the task's series already skips and where it ends. */
internal fun nextDays(repeat: Repeat, series: Recurrence?, start: LocalDate, today: LocalDate, weekStart: DayOfWeek, count: Int = 3): List<LocalDate> {
    val rule = series?.copy(repeat = repeat, skipped = series.skipped - series.start) ?: Recurrence(repeat, start)
    val from = maxOf(today, rule.start)
    // Ten-yearly is the longest interval, so three of them lie inside this.
    return rule.copy(mode = RepeatMode.FIXED).occurrences(from, from.plus(DatePeriod(years = 31)), weekStart).take(count)
}

/** The task's repeat on a page of its own: said in words, set with a few keys, with the next days listed. Saved by Save. */
@Composable
internal fun RepeatPage(model: AppModel, task: Task, close: () -> Unit) {
    val store = model.store
    val weekStart = store.data.settings.weekStart
    val series = store.seriesOf(task)?.recurrence
    val start = series?.start ?: task.planned ?: store.today
    var draft by remember(task.id, series?.repeat) { mutableStateOf(series?.repeat) }
    var mode by remember(task.id, series?.mode) { mutableStateOf(series?.mode ?: RepeatMode.FIXED) }
    var end by remember(task.id, series?.end) { mutableStateOf(series?.end ?: RepeatEnd.Never) }
    var sheet by remember { mutableStateOf<String?>(null) }
    val after = mode == RepeatMode.AFTER_COMPLETION
    when (sheet) {
        "ends" -> NavSheet("Ends", { sheet = null }) { EndChoices(end, after, start, store.today, weekStart) { end = it } }
        "from" -> NavSheet("Counts from", { sheet = null }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                ChoiceKey(FROM_PLANNED, !after, Modifier.weight(1f)) { mode = RepeatMode.FIXED; sheet = null }
                ChoiceKey(FROM_DONE, after, Modifier.weight(1f)) {
                    mode = RepeatMode.AFTER_COMPLETION
                    // Counting from the day finished has no number of times to count.
                    if (end is RepeatEnd.After) end = RepeatEnd.Never
                    sheet = null
                }
            }
        }
    }
    SectionScaffold(
        "Repeat", null, onBack = close, color = ModuleAccent.PLAN.header,
        foot = {
            PixelButton("Save", {
                val r = draft
                if (r == null) { if (series != null) store.stopRepeating(task.id) }
                else if (r != series?.repeat || mode != series.mode || end != series.end) store.makeRepeating(task.id, r, mode, end)
                close()
            }, Modifier.weight(1f), ModuleAccent.PLAN.accent, main = true)
        },
    ) {
        UpTo(close)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
            Text(repeatSentence(draft, start), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal))
            RepeatEditor(draft, start, weekStart, store, keepKey = false) { draft = it }
            draft?.let { r ->
                Column(Modifier.fillMaxWidth()) {
                    SettingLine("Ends", endWords(end), { sheet = "ends" })
                    SettingLine("Counts from", if (after) FROM_DONE else FROM_PLANNED, { sheet = "from" })
                }
                if (!after) {
                    val days = remember(r, series, start, end, weekStart) { nextDays(r, series?.copy(end = end, mode = mode) ?: Recurrence(r, start, end = end), start, store.today, weekStart) }
                    if (days.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PixelTitle("Next days")
                        Text(days.joinToString(", ") { it.short() }, style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
                    }
                }
            }
        }
    }
}

private const val FROM_PLANNED = "The planned day"
private const val FROM_DONE = "The day done"

private fun endWords(end: RepeatEnd): String = when (end) {
    RepeatEnd.Never -> "Never"
    is RepeatEnd.On -> end.date.short()
    is RepeatEnd.After -> if (end.count == 1) "After 1 time" else "After ${end.count} times"
}

/** Never, on a day, or (counting from the planned day) after a number of times. */
@Composable
private fun EndChoices(end: RepeatEnd, afterCompletion: Boolean, start: LocalDate, today: LocalDate, weekStart: DayOfWeek, onChange: (RepeatEnd) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ChoiceKey("Never", end == RepeatEnd.Never, Modifier.weight(1f)) { onChange(RepeatEnd.Never) }
        ChoiceKey("On a day", end is RepeatEnd.On, Modifier.weight(1f)) { if (end !is RepeatEnd.On) onChange(RepeatEnd.On(maxOf(start, today).plus(DatePeriod(months = 1)))) }
        if (!afterCompletion) ChoiceKey("After", end is RepeatEnd.After, Modifier.weight(1f)) { if (end !is RepeatEnd.After) onChange(RepeatEnd.After(10)) }
    }
    if (end is RepeatEnd.On) PixelDateField(
        end.date, today, Pixel.Tone, { d -> if (d != null) onChange(RepeatEnd.On(d)) },
        presets = emptyList(), min = maxOf(start, today), weekStart = weekStart, initiallyOpen = true, keys = false,
    )
    if (end is RepeatEnd.After) TypedValueField(
        end.count, { n -> if (n != null && n in 1..999) onChange(RepeatEnd.After(n)) },
        { it.trim().toIntOrNull() }, { it.toString() },
        placeholder = "Times", takes = "How many times, from 1 to 999", modifier = Modifier.fillMaxWidth(),
        reject = { if (it !in 1..999) "A number from 1 to 999" else null },
    )
}
