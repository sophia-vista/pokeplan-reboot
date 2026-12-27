package app.pokeplan.ui.link

import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.SwipeRow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import app.pokeplan.ui.screens.saved
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import app.pokeplan.kit.Calendars
import app.pokeplan.link.DateKind
import app.pokeplan.link.FollowUp
import app.pokeplan.link.FollowUpStatus
import app.pokeplan.link.LinkRules
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.DateField
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.TickButton
import kotlinx.datetime.LocalDate

internal fun todoLine(data: app.pokeplan.link.LinkData, f: FollowUp, today: LocalDate): String {
    val who = f.personId?.let { id -> data.people.firstOrNull { it.id == id }?.let(LinkRules::displayName) }
    val due = dueText(f, today) ?: "No day"
    return if (who == null) due else "$who, ${due.replaceFirstChar { it.lowercase() }}"
}

@Composable
internal fun RemindersPage(model: AppModel, openPokemon: (String) -> Unit) {
    val jump = remember { takeJump(LinkSection.REMINDERS) }
    val link = model.link
    val data = model.linkData
    val today = model.store.today
    val accent = ModuleAccent.LINK.accent
    var openTodo by remember { mutableStateOf(jump?.id?.takeIf { jump.tab != REMINDERS_DATES }) }
    var openDate by remember { mutableStateOf(jump?.id?.takeIf { jump.tab == REMINDERS_DATES }) }
    var showDone by remember { mutableStateOf(jump?.tab == REMINDERS_DONE) }
    var donePages by remember { mutableStateOf(1) }
    var addingTodo by rememberSaveable { mutableStateOf(jump?.tab == REMINDERS_ADD_TODO) }
    var addingDate by rememberSaveable { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (jump?.id != null) { addingTodo = false; addingDate = false }
        if (jump?.tab == REMINDERS_ADD_TODO) addingTodo = true
    }
    val adding = addingTodo || addingDate
    val foot: (@Composable RowScope.() -> Unit)? = if (adding) null else { {
        PixelButton("Add to do", { addingTodo = true }, Modifier.weight(1f), Pixel.InkSoft)
        PixelButton("Add date", { addingDate = true }, Modifier.weight(1f), accent, main = true)
    } }
    SectionScaffold(
        LinkSection.REMINDERS.label, null, onBack = { model.linkSection = null }, icon = LinkSection.REMINDERS.icon, color = Module.LINK.look.header,
        trailing = { LinkMenuKey(model) }, foot = foot,
    ) {
        if (addingTodo) { TodoForm(model) { addingTodo = false }; return@SectionScaffold }
        if (addingDate) { FormBox { DateForm(model, null, onDone = { addingDate = false }) }; return@SectionScaffold }
        LinkScene(model, LinkPlaceArt.REMINDERS, openPokemon)

        val open = link.openFollowUps()
        val months = LinkRules.reminderMonths(data, today)
        if (open.isEmpty() && months.isEmpty()) Text("Nothing to do and no dates yet.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (open.isNotEmpty()) LinkColumn {
            Heading("To do")
            open.forEach { f ->
                val task = planTask(model, f)
                androidx.compose.runtime.key(f.id) {
                    SwipeRow({ deleteFollowUp(model, f) }, "Delete to do", model.stillMotion()) {
                        RecordRow(
                            f.title, listOfNotNull(task?.let(::planWord), todoLine(data, f, today)).joinToString(", "),
                            lead = { if (task == null) TickButton("Mark ${f.title} done", { completeFollowUp(model, f.id, f.title) }) },
                            onClick = { openTodo = if (openTodo == f.id) null else f.id }, onClickLabel = if (openTodo == f.id) "Hide options" else "Show options",
                        )
                    }
                }
                if (openTodo == f.id) FollowUpOptions(model, f) { openTodo = null }
                Rule()
            }
        }
        months.forEach { (month, dates) ->
            LinkColumn {
                Heading(
                    if (month == null) "Passed and archived"
                    else Calendars.monthName(month.second) + if ((month.first - today.year) * 12 + month.second - today.monthNumber < 12) "" else " ${month.first}",
                )
                dates.forEach { (d, u) ->
                    val day = u?.day ?: LinkRules.observed(d.month, d.day, d.year ?: today.year)
                    val years = u?.years?.let { n -> if (d.kind == DateKind.BIRTHDAY) "Turns $n" else "${d.kind.label}, $n years" }
                    val who = LinkRules.dateWho(data, d)?.takeIf { it !in LinkRules.dateTitle(data, d) }
                    androidx.compose.runtime.key(d.id) {
                        SwipeRow({ deleteDate(model, d) }, "Delete date", model.stillMotion()) {
                            RecordRow(
                                LinkRules.dateTitle(data, d), listOfNotNull(who, years ?: if (d.annual) "Every year" else null).joinToString(", "),
                                lead = {
                                    Column(Modifier.widthIn(min = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(weekdayShort(day), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                                        Text("${day.dayOfMonth}", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
                                    }
                                },
                                trail = { Text(d.remindDays?.takeIf { u != null }?.let(::remindLabel) ?: "Off", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) },
                                onClick = { openDate = if (openDate == d.id) null else d.id }, onClickLabel = if (openDate == d.id) "Close the date" else "Open the date",
                            )
                        }
                    }
                    if (openDate == d.id) Column(Modifier.padding(bottom = app.pokeplan.ui.theme.Spacing.S)) { DateForm(model, d, onDone = { openDate = null }) }
                    Rule()
                }
            }
        }
        val done = link.followUpHistory()
        if (done.isNotEmpty()) LinkColumn {
            LinkLine("Done", "${done.size}") { showDone = !showDone }
            val shownDone = done.take(donePages * DONE_PAGE)
            if (showDone) shownDone.forEach { f ->
                RecordRow(
                    f.title, listOfNotNull(f.personId?.let { id -> data.people.firstOrNull { it.id == id }?.let(LinkRules::displayName) }, closedLine(f, today)).joinToString(", "),
                    trail = { if (f.status != FollowUpStatus.OPEN && planTask(model, f) == null) PixelButton("Reopen", { link.reopen(f.id) }, color = Pixel.InkSoft, compact = true) },
                )
            }
            if (showDone) ShowMore(done.size - shownDone.size) { donePages++ }
        }
    }
}

@Composable
private fun TodoForm(model: AppModel, onDone: () -> Unit) {
    val draft = model.formDraft("link:todo")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    var title by draft.saved("title") { mutableStateOf("") }
    var due by draft.kept("due") { mutableStateOf<LocalDate?>(null) }
    val accent = ModuleAccent.LINK.accent
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    fun add() {
        if (title.isBlank()) return
        val out = model.link.addFollowUp(title, null, due)
        if (out.record != null) { model.saved(); onDone() } else out.refused?.let(model::refused)
    }
    FormBox {
        FormStack {
            PixelField(
                title, { title = it.take(LinkRules.NAME_MAX) }, Modifier.fillMaxWidth().focusRequester(focus), label = "To do", placeholder = "Add something to do", singleLine = true, large = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { add() }),
            )
            Column {
                FormSetting("Day", due?.let { app.pokeplan.ui.AppFormats.date(it) }.orEmpty(), editing, { editing = it }) {
                    DateField("Day", due, { due = it }, model.store.today, accent, optional = true)
                }
            }
            FormSave("Add", ::add, accent, enabled = title.isNotBlank())
        }
    }
}

private const val DONE_PAGE = 30
