package app.pokeplan.ui.care

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.care.CareTrends
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import app.pokeplan.ui.theme.longText
import app.pokeplan.integrations.RecordRef
import app.pokeplan.care.DiaryCard
import app.pokeplan.care.Emotion
import app.pokeplan.care.JournalEntry
import app.pokeplan.care.Prompts
import app.pokeplan.care.Skills
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.integrations.StartJournal
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.SwipeRow
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.theme.pageFrame
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

sealed interface CarePage {
    val from: CarePage?

    data class CheckIn(val day: LocalDate? = null, override val from: CarePage? = null) : CarePage
    data class Write(val day: LocalDate? = null, override val from: CarePage? = null) : CarePage
    data class Day(val day: LocalDate, val entry: String? = null, override val from: CarePage? = null) : CarePage
    data object Visitors : CarePage { override val from: CarePage? = null }
    data class Notebook(override val from: CarePage? = CarePage.Visitors) : CarePage
    data class Edit(val id: String? = null, override val from: CarePage? = null) : CarePage
    data class Steps(val id: String, override val from: CarePage? = null) : CarePage
    data class Skill(val id: String, override val from: CarePage? = null) : CarePage
    data class History(val id: String, override val from: CarePage? = null) : CarePage
}

internal val JOURNAL_TAGS = listOf("Gratitude", "People", "Work", "Rest", "Health", "Outside")

@Composable
internal fun CareScroll(foot: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).pageFrame(), verticalArrangement = Arrangement.spacedBy(Spacing.M), content = content)
        foot?.invoke()
    }
}

@Composable
internal fun WritingFoot(model: AppModel, day: LocalDate? = null) {
    val here = model.carePage
    PageFoot {
        PixelButton("Check in", { model.carePage = CarePage.CheckIn(day, here) }, Modifier.weight(1f), Pixel.InkSoft)
        PixelButton("Write", { model.carePage = CarePage.Write(day, here) }, Modifier.weight(1f), ModuleAccent.CARE.accent, main = true)
    }
}

private fun summary(card: DiaryCard?): String = listOfNotNull(
    card?.mood?.let { moodNames[it - 1] },
    card?.feelings?.size?.takeIf { it > 0 }?.let { if (it == 1) "1 feeling" else "$it feelings" },
    card?.skills?.size?.takeIf { it > 0 }?.let { if (it == 1) "1 skill" else "$it skills" },
).joinToString(", ")

private fun monthTitle(day: LocalDate, today: LocalDate): String =
    day.month.name.lowercase().replaceFirstChar { it.uppercase() } + if (day.year == today.year) "" else " ${day.year}"

@Composable
internal fun DreamDays(model: AppModel, query: String, clearSearch: () -> Unit) {
    val care = model.care
    val data = model.careData
    val today = care.today
    var shown by remember { mutableStateOf(30) }
    val found = remember(data, query) { care.searchJournal(query) }
    val cards = if (query.isBlank()) data.diary else emptyList()
    var withTag by remember { mutableStateOf<String?>(null) }
    val tagged = remember(data) { CareTrends.tagsByDay(data) }
    val used = tagged.values.flatten().toSet()
    val chosen = withTag?.takeIf { it in used && query.isBlank() }
    val days = (found.map { it.day } + cards.map { it.day }).distinct().sortedDescending().filter { chosen == null || chosen in tagged[it].orEmpty() }

    val wanted = model.openRequest?.takeIf { it.module == RecordRef.JOURNAL }?.id
    LaunchedEffect(wanted, data) {
        val entry = data.journal.firstOrNull { it.id == wanted } ?: return@LaunchedEffect
        model.openRequest = null
        model.carePage = CarePage.Day(entry.day, entry.id)
    }

    if (query.isBlank() && care.diaryToday() == null && data.journal.none { it.day == today }) {
        Text("Not logged today", Modifier.padding(horizontal = Spacing.XS), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
    if (query.isNotBlank() && found.isEmpty()) EmptyState("Nothing found", icon = CareSection.DREAM.icon, action = "Clear the search" to clearSearch)
    if (query.isBlank() && used.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Show days with", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                TabButton("All", chosen == null, { withTag = null })
                (JOURNAL_TAGS + data.settings.tags + used.sorted()).distinct().filter { it in used }.forEach { t ->
                    TabButton(t, chosen == t, { withTag = if (chosen == t) null else t })
                }
            }
        }
    }
    Column {
        var month: String? = null
        days.take(shown).forEach { d ->
            val title = monthTitle(d, today)
            if (title != month) { month = title; SectionLabel(title, Modifier.padding(bottom = Spacing.S)) }
            val entry = found.filter { it.day == d }.maxByOrNull { it.atMillis }
            val line = entry?.text?.lineSequence()?.firstOrNull() ?: "Checked in, nothing written"
            val under = summary(cards.firstOrNull { it.day == d })
            Row(
                Modifier.fillMaxWidth().clickable(onClickLabel = "Open this day", role = Role.Button) { model.carePage = CarePage.Day(d) }
                    .semantics(mergeDescendants = true) { contentDescription = listOf(d.long(), line, under).filter { it.isNotEmpty() }.joinToString(", ") }
                    .heightIn(min = Spacing.Target).padding(vertical = Spacing.S),
                horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.width(44.dp * LocalDensity.current.fontScale), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(dayNames[d.dayOfWeek.ordinal], style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    Text("${d.dayOfMonth}", style = MaterialTheme.typography.titleLarge)
                }
                Column(Modifier.weight(1f)) {
                    Text(line, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (under.isNotEmpty()) Text(under, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
            }
            HorizontalDivider(color = Pixel.Border)
        }
    }
    if (days.size > shown) PixelButton("Show older", { shown += 30 }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
}

@Composable
internal fun DayPage(model: AppModel, page: CarePage.Day) {
    val care = model.care
    val data = model.careData
    val day = page.day
    var editingId by remember(day) { mutableStateOf(page.entry) }
    fun deleteEntry(id: String) {
        val before = model.careData
        care.deleteEntry(id)
        model.offerUndo("Deleted: journal entry", care.undoTo(before))
    }
    CareScroll(foot = { WritingFoot(model, day) }) {
        care.diaryOn(day)?.let { c ->
            ListRow(
                onClick = { model.carePage = CarePage.CheckIn(day, page) }, onClickLabel = "Open this check-in to edit",
                trail = {
                    PixelIconButton("trash", "Delete", { val before = model.careData; care.deleteDiary(c.id); model.offerUndo("Deleted: check-in", care.undoTo(before)) }, Pixel.InkSoft)
                },
            ) {
                Text("Check in", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                c.mood?.let { Text(moodNames[it - 1], style = MaterialTheme.typography.bodyLarge) }
                if (c.feelings.isNotEmpty()) Text(c.feelings.entries.sortedByDescending { it.value }.joinToString(", ") { "${it.key.label} ${it.value}" }, style = MaterialTheme.typography.bodyLarge)
                if (c.urges.isNotEmpty()) Text("Urges: " + c.urges.entries.joinToString(", ") { "${it.key} ${it.value}" }, style = MaterialTheme.typography.bodyMedium)
                if (c.skills.isNotEmpty()) Text("Skills: " + c.skills.mapNotNull { Skills.byId(it)?.name }.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                if (c.tags.isNotEmpty()) Text(c.tags.sorted().joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                c.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
        data.journal.filter { it.day == day }.sortedByDescending { it.atMillis }.forEach { e ->
            androidx.compose.runtime.key(e.id) {
                if (editingId == e.id) JournalEditor(model, e, onDelete = { editingId = null; deleteEntry(e.id) }) { editingId = null }
                else SwipeRow({ deleteEntry(e.id) }, "Delete entry", model.stillMotion()) { EntryRow(e) { editingId = e.id } }
            }
        }
    }
}

@Composable
private fun EntryRow(e: JournalEntry, open: () -> Unit) {
    ListRow(onClick = open, onClickLabel = "Edit the entry") {
        Text(AppFormats.minuteOfDay(e.atMillis.toLocalDateTime(TimeZone.currentSystemDefault()).let { it.hour * 60 + it.minute }), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        e.promptId?.let { Prompts.byId(it) }?.let { Text(it.text, style = MaterialTheme.typography.bodyMedium) }
        Text(e.text, style = MaterialTheme.typography.bodyLarge.longText())
        if (e.tags.isNotEmpty()) Text(e.tags.sorted().joinToString(", "), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun DayLine(model: AppModel, day: LocalDate, choose: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val today = model.care.today
    val name = if (day == today) "Today, ${dayNames[day.dayOfWeek.ordinal]} ${day.dayMonth()}" else day.long()
    Row(
        Modifier.fillMaxWidth().clickable(onClickLabel = "Choose the day", role = Role.Button) { open = !open }.heightIn(min = Spacing.Target),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
        Glyph("chevron-right", Pixel.InkSoft, size = 16.dp)
    }
    if (open) PixelDateField(day, today, ModuleAccent.CARE.accent, { it?.let { d -> choose(d); open = false } }, presets = listOf("Today" to 0, "Yesterday" to -1), max = today)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CheckInPage(model: AppModel, page: CarePage.CheckIn) {
    val care = model.care
    val data = model.careData
    val day = page.day ?: care.today
    val card = care.diaryOn(day)
    var touched by remember(day) { mutableStateOf(false) }
    val feelings = card?.feelings.orEmpty()
    val urges = card?.urges.orEmpty()
    val tags = card?.tags.orEmpty()
    val skills = card?.skills ?: if (!touched && day == care.today) care.practisedToday() else emptySet()
    fun save(f: Map<Emotion, Int> = feelings, u: Map<String, Int> = urges, s: Set<String> = skills, t: Set<String> = tags) {
        touched = true
        model.haptic()
        care.saveDiary(f, u, s, card?.note, day, t)
    }
    var picked by remember(day) { mutableStateOf(emptySet<Emotion>()) }
    var open by remember { mutableStateOf<String?>(null) }
    fun toggle(name: String) { open = if (open == name) null else name }
    val tracked = data.settings.urges

    CareScroll {
        DayLine(model, day) { model.carePage = page.copy(day = it) }
        val chosen = Emotion.entries.filter { it in picked || (feelings[it] ?: 0) > 0 }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
            SectionLabel("What did you feel?")
            FeelingKeys(chosen.toSet()) { e ->
                if (e in chosen) {
                    picked = picked - e
                    if ((feelings[e] ?: 0) > 0) save(f = feelings - e) else model.haptic()
                } else {
                    picked = picked + e
                    model.haptic()
                }
            }
            if (chosen.isNotEmpty()) TextBox {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                    chosen.forEach { e ->
                        Strength(e.label, feelings[e]) { v ->
                            picked = picked + e
                            save(f = if (v == null) feelings - e else feelings + (e to v))
                        }
                    }
                }
            }
        }
        Column {
            HorizontalDivider(color = Pixel.Border)
            val rated = urges.count { it.key in tracked }
            CheckRow("Urges", if (rated == 0) "None" else "$rated", open == "urges") { toggle("urges") }
            if (open == "urges") Urges(model, urges) { save(u = it) }
            CheckRow("Skills used", if (skills.isEmpty()) "None" else "${skills.size}", open == "skills") { toggle("skills") }
            if (open == "skills") SkillChips(model, skills) { save(s = it) }
            CheckRow("Tags", if (tags.isEmpty()) "None" else "${tags.size}", open == "tags") { toggle("tags") }
            if (open == "tags") TagChips(model, tags) { save(t = it) }
            CheckRow("Write something", "", false) { model.carePage = CarePage.Write(day, page) }
        }
        Text("Leave out anything you like. It saves by itself.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
private fun FeelingKeys(chosen: Set<Emotion>, toggle: (Emotion) -> Unit) {
    val columns = if (LocalDensity.current.fontScale > 1.15f) 2 else 3
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Emotion.entries.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                row.forEach { e -> TabButton(e.label, e in chosen, { toggle(e) }, Modifier.weight(1f), key = ModuleAccent.CARE.accent, horizontal = Spacing.XS) }
            }
        }
    }
}

@Composable
private fun Strength(label: String, value: Int?, onChange: (Int?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("$label, how strong?", style = MaterialTheme.typography.bodyLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            (1..5).forEach { n ->
                TabButton(
                    "$n", value == n, { onChange(if (value == n) null else n) },
                    Modifier.weight(1f).semantics { contentDescription = "$label $n of 5" }, key = if (value == n) ModuleAccent.CARE.accent else Pixel.InkSoft, horizontal = Spacing.XS,
                )
            }
        }
    }
}

@Composable
private fun Scale(label: String, value: Int?, onChange: (Int?) -> Unit) {
    val keys: @Composable (Modifier) -> Unit = { modifier ->
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            (0..5).forEach { n ->
                TabButton(
                    "$n", value == n, { onChange(if (value == n) null else n) },
                    Modifier.weight(1f).semantics { contentDescription = "$label $n of 5" }, key = if (value == n) ModuleAccent.CARE.accent else Pixel.InkSoft, horizontal = Spacing.XS,
                )
            }
        }
    }
    if (LocalDensity.current.fontScale > 1.15f) Column {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        keys(Modifier.fillMaxWidth())
    } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        keys(Modifier.width(216.dp))
    }
}

@Composable
private fun CheckRow(label: String, value: String, open: Boolean, onClick: () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "Close $label" else "Open $label", role = Role.Button, onClick = onClick)
                .heightIn(min = Spacing.Target).padding(vertical = Spacing.S),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            if (value.isNotEmpty()) Text(value, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Glyph("chevron-right", Pixel.InkSoft, size = 16.dp)
        }
        HorizontalDivider(color = Pixel.Border)
    }
}

@Composable
private fun Urges(model: AppModel, urges: Map<String, Int>, change: (Map<String, Int>) -> Unit) {
    val care = model.care
    val tracked = model.careData.settings.urges
    var newUrge by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    var stopping by remember { mutableStateOf<String?>(null) }
    fun add() {
        val u = newUrge.trim()
        if (u.isNotEmpty() && u !in tracked) care.changeSettings { s -> s.copy(urges = s.urges + u) }
        newUrge = ""
    }
    Column(Modifier.padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        tracked.forEach { u -> Scale(u, urges[u]) { v -> change(if (v == null) urges - u else urges + (u to v)) } }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
            PixelField(
                newUrge, { newUrge = it.take(40) }, Modifier.weight(1f), singleLine = true, label = "Track an urge",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
            )
            PixelIconButton("plus", "Add", ::add, Pixel.InkSoft, enabled = newUrge.isNotBlank())
        }
        if (tracked.isNotEmpty()) PixelButton(if (editing) "Done editing" else "Edit urges", { editing = !editing; stopping = null }, color = Pixel.InkSoft, compact = true)
        if (editing) tracked.forEach { u ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                if (stopping == u) {
                    Text("Stop tracking $u?", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
                    PixelButton("Stop tracking", { care.changeSettings { s -> s.copy(urges = s.urges - u) }; if (u in urges) change(urges - u); stopping = null }, color = Pixel.Danger, compact = true)
                    PixelButton("Keep", { stopping = null }, color = Pixel.InkSoft, compact = true)
                } else {
                    Text(u, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    PixelIconButton("trash", "Stop tracking $u", { stopping = u }, Pixel.InkSoft)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillChips(model: AppModel, skills: Set<String>, change: (Set<String>) -> Unit) {
    var all by remember { mutableStateOf(false) }
    val practised = model.care.practisedToday()
    val list = if (all) Skills.all else Skills.all.filter { it.id in skills || it.id in practised }
    FlowRow(Modifier.padding(vertical = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        list.forEach { k -> TabButton(k.name, k.id in skills, { change(if (k.id in skills) skills - k.id else skills + k.id) }) }
        TabButton(if (all) "Fewer skills" else "All skills", all, { all = !all })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TagChips(model: AppModel, tags: Set<String>, change: (Set<String>) -> Unit) {
    val own = model.careData.settings.tags
    var adding by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    fun add() {
        val tag = name.trim()
        if (tag.isNotEmpty()) {
            val known = (JOURNAL_TAGS + own).firstOrNull { it.equals(tag, ignoreCase = true) }
            if (known == null) model.care.changeSettings { it.copy(tags = it.tags + tag) }
            change(tags + (known ?: tag))
        }
        name = ""
        adding = false
    }
    Column(Modifier.padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            (JOURNAL_TAGS + own + tags.sorted()).distinct().forEach { t -> TabButton(t, t in tags, { change(if (t in tags) tags - t else tags + t) }) }
            TabButton("Add a tag", adding, { adding = !adding })
        }
        if (adding) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                PixelField(
                    name, { name = it.take(24) }, Modifier.weight(1f), singleLine = true, label = "New tag",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                )
                PixelButton("Add", { add() }, color = ModuleAccent.CARE.accent, compact = true, enabled = name.isNotBlank())
            }
            own.forEach { t ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    PixelIconButton("trash", "Remove the tag $t", { model.care.changeSettings { it.copy(tags = it.tags - t) } }, Pixel.InkSoft)
                }
            }
        }
    }
}

@Composable
internal fun WritePage(model: AppModel, page: CarePage.Write) {
    val care = model.care
    val data = model.careData
    val day = page.day ?: care.today
    val prompt = care.prompt()
    var text by rememberSaveable { mutableStateOf(model.journalDraft.ifEmpty { data.journalDraft }) }
    LaunchedEffect(Unit) { model.journalDraft = text }
    LaunchedEffect(text) { kotlinx.coroutines.delay(1_200); care.setJournalDraft(text) }
    DisposableEffect(Unit) { onDispose { care.setJournalDraft(model.journalDraft) } }
    var answering by remember { mutableStateOf<String?>(null) }
    var tags by remember { mutableStateOf(emptySet<String>()) }
    var more by remember { mutableStateOf(false) }
    val start = remember { model.startRequest as? StartJournal }
    LaunchedEffect(Unit) { if (model.startRequest is StartJournal) model.startRequest = null }

    fun save() {
        val at = if (day == care.today) null else LocalDateTime(day, LocalTime(12, 0)).toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
        val written = care.write(text, answering, tags, at) ?: return
        start?.from?.let { f -> model.integrations.linkRecords(f, RecordRef(RecordRef.JOURNAL, written.id)) }
        text = ""; model.journalDraft = ""
        model.confirmFeel(app.pokeplan.ui.Sfx.SELECT)
        model.say("Saved.")
        model.carePage = page.from
    }

    CareScroll(foot = { PageFoot { PixelButton("Save", ::save, Modifier.weight(1f), ModuleAccent.CARE.accent, enabled = text.isNotBlank(), main = true) } }) {
        DayLine(model, day) { model.carePage = page.copy(day = it) }
        val asked = answering?.let { Prompts.byId(it) }
        if (asked != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(asked.text, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite; heading() }, style = MaterialTheme.typography.titleSmall)
            PixelButton("Not this", { answering = null }, color = Pixel.InkSoft, compact = true)
        }
        PixelField(
            text, { text = it.take(5_000); model.journalDraft = text }, Modifier.fillMaxWidth(), minLines = 8, label = "Entry", long = true,
            placeholder = "Write anything",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        if (prompt != null && answering == null) Accordion("Need a prompt?") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(prompt.text, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    PixelButton("Write about this", { answering = prompt.id }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    PixelButton("Another question", { care.skipPrompt() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                }
            }
        }
        FormDisclosure("Additional details", more || tags.isNotEmpty(), { more = !more }) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                FormLabel("Tags")
                TagChips(model, tags) { tags = it }
            }
        }
    }
}
