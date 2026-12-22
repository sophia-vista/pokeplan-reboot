package app.pokeplan.ui.plan

import app.pokeplan.ui.theme.KeyLabel
import app.pokeplan.ui.theme.PixelKey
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

private val Repeat.unit: String get() = when (this) {
    is Repeat.Daily -> "day"
    is Repeat.Weekly -> "week"
    is Repeat.Monthly -> "month"
    is Repeat.Yearly -> "year"
}

/** The longest interval each unit takes (PLAN "Tasks: repeats"). */
private val Repeat.most: Int get() = when (this) {
    is Repeat.Daily -> 365
    is Repeat.Weekly -> 52
    is Repeat.Monthly -> 24
    is Repeat.Yearly -> 10
}

private val KIND_KEYS = listOf(
    RepeatKind.NEVER to "Never", RepeatKind.DAILY to "Day", RepeatKind.WEEKDAYS to "Weekdays",
    RepeatKind.WEEKLY to "Week", RepeatKind.MONTHLY to "Month", RepeatKind.YEARLY to "Year",
)

/** The repeat in one sentence, as the top of the repeat page says it. */
internal fun repeatSentence(repeat: Repeat?, start: LocalDate): String {
    if (repeat == null) return "Does not repeat"
    val rule = (repeat as? Repeat.Monthly)?.rule
    val on = when (rule) {
        is MonthlyRule.DayOfMonth -> " on day ${rule.day}"
        MonthlyRule.LastDay -> " on the last day"
        else -> ""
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
    val kind = RepeatKind.of(repeat)
    // Two even rows of three.
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        KIND_KEYS.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                row.forEach { (k, label) -> TabButton(label, k == kind, { if (k != kind) onChange(k.toRepeat(start)) }, Modifier.weight(1f), role = Role.RadioButton, horizontal = 0.dp) }
            }
        }
    }
    if (repeat != null) {
        EveryRow(repeat, onChange)
        if (repeat is Repeat.Weekly) WeekdayKeys(repeat, start, weekStart, onChange)
        if (repeat is Repeat.Monthly && kind == RepeatKind.MONTHLY) MonthDay(repeat, onChange)
    }
    if (store != null) SavedRepeats(store, repeat, start, onPreset, keepKey, onChange)
}

/** One less, the number itself (typed for a long interval), one more. */
@Composable
private fun EveryRow(repeat: Repeat, onChange: (Repeat?) -> Unit) {
    val max = repeat.most
    val every = repeat.every
    var typing by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        Text("Every", style = MaterialTheme.typography.bodyLarge)
        TabButton("-", false, { if (every > 1) onChange(repeat.withEvery(every - 1)) }, Modifier.semantics { contentDescription = "One less" }, enabled = every > 1, role = Role.Button)
        if (typing) TypedValueField(
            every, { n -> if (n != null && n in 1..max && n != every) onChange(repeat.withEvery(n)) },
            { it.trim().toIntOrNull() }, { it.toString() },
            placeholder = "Every", takes = "A number from 1 to $max", modifier = Modifier.weight(1f),
            reject = { if (it !in 1..max) "A number from 1 to $max" else null },
        ) else Box(
            Modifier.weight(1f).defaultMinSize(minHeight = Spacing.Target).clickable(onClickLabel = "Type the number", role = Role.Button) { typing = true },
            contentAlignment = Alignment.Center,
        ) { Text("$every", style = MaterialTheme.typography.titleLarge) }
        TabButton("+", false, { if (every < max) onChange(repeat.withEvery(every + 1)) }, Modifier.semantics { contentDescription = "One more" }, enabled = every < max, role = Role.Button)
        Text(if (every == 1) repeat.unit else "${repeat.unit}s", style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun WeekdayKeys(weekly: Repeat.Weekly, start: LocalDate, weekStart: DayOfWeek, onChange: (Repeat?) -> Unit) {
    val on = weekly.days.ifEmpty { setOf(start.dayOfWeek) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        PlanDays.week(weekStart).forEach { d ->
            TabButton(dayNames[d.ordinal].take(2), d in on, {
                val next = if (d in on) on - d else on + d
                if (next.isNotEmpty()) onChange(weekly.copy(days = next))
            }, Modifier.weight(1f).semantics { contentDescription = d.titleCased }, role = Role.Checkbox, horizontal = 0.dp)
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
private fun KeepRepeat(store: GameStore, repeat: Repeat?, start: LocalDate) {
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
    var more by remember { mutableStateOf(false) }
    // It copies to the repeats that exist, so it waits for a changed repeat to be saved first.
    val canCopy = series != null && draft == series.repeat && task.isOpen && task.link == null
    if (more) NavSheet("More", { more = false }) {
        KeepRepeat(store, draft, start)
        if (canCopy) {
            PixelButton(
                "Use this for future repeats", { if (store.applyToFutureRepeats(task.id)) model.say("Later repeats now match this one."); more = false },
                Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
            )
            Text("Copies the title, notes, steps, list, time and the rest to the later repeats you haven't touched. Done ones stay as they were.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    SectionScaffold(
        "Repeat", null, onBack = close, color = ModuleAccent.PLAN.header,
        trailing = { if (draft != null) PixelKey({ more = true }, key = Pixel.InkSoft, compact = true, horizontal = Spacing.S) { look -> KeyLabel("More", look) } },
        foot = {
            PixelButton("Save", {
                val r = draft
                if (r != series?.repeat) { if (r == null) store.stopRepeating(task.id) else store.makeRepeating(task.id, r) }
                close()
            }, Modifier.weight(1f), ModuleAccent.PLAN.accent, main = true)
        },
    ) {
        UpTo(close)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
            PixelTitle(repeatSentence(draft, start))
            RepeatEditor(draft, start, weekStart, store, keepKey = false) { draft = it }
            draft?.let { r ->
                if (series?.mode == RepeatMode.AFTER_COMPLETION) Text("Counts from the day you finish it.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                else {
                    val days = remember(r, series, start, weekStart) { nextDays(r, series, start, store.today, weekStart) }
                    if (days.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                        FieldLabel("Next days")
                        Text(days.joinToString(", ") { it.short() }, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
