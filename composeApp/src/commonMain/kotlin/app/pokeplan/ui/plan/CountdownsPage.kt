package app.pokeplan.ui.plan

import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.SwipeRow
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.pokeplan.plan.Countdown
import app.pokeplan.plan.CountdownRow
import app.pokeplan.plan.Countdowns
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.LocalOverlayInset
import app.pokeplan.ui.screens.DateField
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.ModuleTabs
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.theme.ToggleRow
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import app.pokeplan.app.plan.deleteCountdown
import app.pokeplan.app.plan.restoreCountdown
import app.pokeplan.app.plan.saveCountdown

private const val NEW_COUNTDOWN = "new"

private fun dayWords(day: LocalDate, today: LocalDate) = if (day.year == today.year) day.short() else "${day.short()} ${day.year}"

private fun CountdownRow.detail(today: LocalDate): String {
    val c = countdown
    val words = if (c.since) "Since ${day.short()} ${day.year}" else dayWords(day, today)
    val more = listOfNotNull(
        c.everyMonths.takeIf { it > 0 }?.let { Countdowns.repeatLabel(it).replaceFirstChar(Char::lowercase) },
        c.remindDays?.let { "reminder " + Countdowns.remindLabel(it).replaceFirstChar(Char::lowercase) },
    )
    return (listOf(words) + more).joinToString(", ")
}

@Composable
internal fun CountdownsPage(model: AppModel, editing: String?, edit: (String?) -> Unit) {
    val store = model.store
    val today = store.today
    val all = model.data.dayCounts
    if (editing != null) {
        UpTo { edit(null) }
        CountdownForm(model, all.firstOrNull { it.id == editing }) { edit(null) }
        return
    }
    val inset = LocalOverlayInset.current
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.Page, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                if (all.isEmpty()) Text("No countdowns yet.", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
                listOf("Coming" to Countdowns.coming(all, today), "Since" to Countdowns.since(all, today), "Past" to Countdowns.past(all, today))
                    .filter { it.second.isNotEmpty() }
                    .forEach { (name, rows) ->
                        Text(name, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
                        Column {
                            rows.forEach { row ->
                                androidx.compose.runtime.key(row.countdown.id) {
                                    SwipeRow({ deleteCountdown(model, row.countdown) }, "Delete countdown", model.stillMotion()) { CountLine(row, today) { edit(row.countdown.id) } }
                                }
                            }
                        }
                    }
            }
        }
        PageFoot { FormSave("New countdown", { edit(NEW_COUNTDOWN) }, ModuleAccent.PLAN.accent, Modifier.weight(1f)) }
        if (inset > 0.dp) Spacer(Modifier.height(inset))
    }
}

@Composable
private fun CountLine(row: CountdownRow, today: LocalDate, open: () -> Unit) {
    val unit = if (row.days == 1) "day" else "days"
    val detail = row.detail(today)
    Row(
        Modifier.fillMaxWidth().rowTap(null, onClick = open)
            .semantics(mergeDescendants = true) { contentDescription = "${row.countdown.title}, ${row.days} $unit, $detail" }
            .padding(vertical = Spacing.M),
        horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(64.dp * LocalDensity.current.fontScale).clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${row.days}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Pixel.Ink)
            Text(unit, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        Column(Modifier.weight(1f).clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(row.countdown.title, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    Rule()
}

internal fun deleteCountdown(model: AppModel, existing: Countdown) {
    val store = model.store
    val target = app.pokeplan.plan.notes.NoteCountdowns.target(existing.id)
    val gone = store.data.dayCounts.firstOrNull { it.id == existing.id }
    target?.let { (note, key) -> model.openNotes()?.stopCounting(note, key) }
    store.deleteCountdown(existing.id)
    gone?.let {
        model.offerUndo("Deleted: ${it.title}") {
            target?.let { (note, key) -> model.openNotes()?.startCounting(note, key) }
            store.restoreCountdown(it)
        }
    }
}

private val REPEATS = listOf<Int?>(0, 1, 3, 6, 12)

@Composable
private fun CountdownForm(model: AppModel, existing: Countdown?, done: () -> Unit) {
    val store = model.store
    val today = store.today
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var date by rememberSaveable { mutableStateOf((existing?.date ?: today).toString()) }
    var since by rememberSaveable { mutableStateOf(existing?.since ?: false) }
    var every by rememberSaveable { mutableStateOf(existing?.everyMonths ?: 0) }
    var remind by rememberSaveable { mutableStateOf(existing?.remindDays ?: -1) }
    var onWidget by rememberSaveable { mutableStateOf(existing != null && model.data.settings.widgetCountdown == existing.id) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val day = LocalDate.parse(date)
    EventFormPage(
        save = { store.saveCountdown(existing?.id, title, day, every, remind.takeIf { it >= 0 }, since, onWidget); done() },
        canSave = title.isNotBlank() && (!since || day <= today),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
            EventTitleField(title) { title = it }
            GroupBox {
                FormSetting("Kind", if (since) "Days since" else "Countdown", editing, { editing = it }) {
                    ModuleTabs(listOf("Countdown", "Days since"), if (since) 1 else 0, ModuleAccent.PLAN.accent) { since = it == 1; editing = null }
                }
                FormSetting("Date", AppFormats.date(day), editing, { editing = it }) {
                    DateField("Date", day, { it?.let { picked -> date = picked.toString() } }, today, ModuleAccent.PLAN.accent, past = since)
                }
                if (!since) {
                    FormSetting("Repeat", Countdowns.repeatLabel(every), editing, { editing = it }) {
                        val repeats = REPEATS + listOfNotNull(every.takeIf { it !in REPEATS })
                        PixelChoice(repeats, every, { Countdowns.repeatLabel(it ?: 0) }, { every = it ?: 0; editing = null }, label = "Repeat")
                    }
                    FormSetting("Reminder", if (remind < 0) "None" else Countdowns.remindLabel(remind), editing, { editing = it }) {
                        val reminders = listOf<Int?>(-1) + Countdowns.REMIND_DAYS
                        PixelChoice(reminders, remind, { if (it == null || it < 0) "None" else Countdowns.remindLabel(it) }, { remind = it ?: -1; editing = null }, label = "Reminder")
                    }
                }
            }
            ToggleRow("On the home screen widget", onWidget) { onWidget = it }
            if (existing != null) PixelButton("Delete", {
                done()
                deleteCountdown(model, existing)
            }, color = Pixel.InkSoft, compact = true)
        }
    }
}
