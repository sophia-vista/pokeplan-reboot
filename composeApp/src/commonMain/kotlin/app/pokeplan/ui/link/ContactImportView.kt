package app.pokeplan.ui.link

import app.pokeplan.app.platform.ContactSource
import app.pokeplan.kit.Calendars
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.link.ContactBirthday
import app.pokeplan.link.PersonChanges
import app.pokeplan.link.ChangeChoice
import app.pokeplan.link.ContactField
import app.pokeplan.link.ContactImport
import app.pokeplan.link.ImportKind
import app.pokeplan.link.ImportPick
import app.pokeplan.link.ImportResult
import app.pokeplan.link.ImportRow
import app.pokeplan.link.LinkRules
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.screens.Actions
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.PixelToggle
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.SkeletonRows
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val IMPORT_PAGE = 40

private enum class Stage { ASK, DENIED, PICK, CHANGED, DONE }

private fun ImportRow.key() = card.sourceId.ifBlank { card.name }

private fun birthdayText(b: ContactBirthday) = "${b.day} ${Calendars.monthName(b.month, short = true)}"

private fun ImportRow.detail(): String = listOfNotNull(
    if (kind == ImportKind.MAYBE) "May be ${matches.joinToString(" or ") { LinkRules.displayName(it) }}" else null,
    card.organization.takeIf { it.isNotBlank() },
    if (card.phones.size > 1) "${card.phones.size} numbers" else card.phones.firstOrNull(),
    card.birthday?.let { "Birthday ${birthdayText(it)}" },
).joinToString(", ")

private fun resultLine(r: ImportResult, changed: Int): String = listOfNotNull(
    "Added ${r.added}".takeIf { r.added > 0 },
    "Linked ${r.linked}".takeIf { r.linked > 0 },
    (if (r.birthdays == 1) "1 birthday" else "${r.birthdays} birthdays").takeIf { r.birthdays > 0 },
    "${r.skipped} unchanged".takeIf { r.skipped > 0 },
    (if (changed == 1) "1 value saved" else "$changed values saved").takeIf { changed > 0 },
).joinToString(", ").ifEmpty { "Nothing to import." }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ContactImportView(model: AppModel, source: ContactSource, onClose: () -> Unit) {
    val accent = ModuleAccent.LINK.accent
    var stage by remember { mutableStateOf(if (source.permitted()) Stage.PICK else Stage.ASK) }
    var picked by remember { mutableStateOf(setOf<String>()) }
    var query by remember { mutableStateOf("") }
    var shown by remember { mutableStateOf(IMPORT_PAGE) }
    var remind by remember { mutableStateOf<Int?>(null) }
    var result by remember { mutableStateOf<ImportResult?>(null) }
    var sameAs by remember { mutableStateOf(mapOf<String, String>()) }
    var plan by remember { mutableStateOf<app.pokeplan.link.ContactImportPlan?>(null) }
    var withGroups by remember { mutableStateOf(false) }
    var changes by remember { mutableStateOf(listOf<PersonChanges>()) }
    var changed by remember { mutableStateOf(0) }

    LaunchedEffect(stage) {
        if (stage == Stage.PICK && plan == null) plan = withContext(Dispatchers.Default) { model.link.planImport(source.contacts()) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        PixelTitle("Import contacts")
        when (stage) {
            Stage.ASK, Stage.DENIED -> {
                app.pokeplan.ui.screens.PermissionBox(
                    "Link reads your contacts once, when you choose.", allowed = false,
                    onAllow = { source.requestPermission { ok -> stage = if (ok) Stage.PICK else Stage.DENIED } },
                )
                if (stage == Stage.DENIED) Report(model, "Contacts were not allowed. Adding people by hand still works.", NoticeTone.WARNING)
                Actions {
                    PixelButton("Cancel", onClose, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                }
            }
            Stage.PICK -> {
                val plan = plan
                if (plan == null) {
                    SkeletonRows(count = 4)
                    return@Column
                }
                val q = query.trim().lowercase()
                val known = plan.rows.filter { it.kind == ImportKind.KNOWN }
                val open = plan.rows.filter { it.kind != ImportKind.KNOWN }
                val rows = open.filter { q.isEmpty() || it.card.name.lowercase().contains(q) || it.card.organization.lowercase().contains(q) }
                val chosen = open.filter { it.key() in picked }
                if (plan.rows.isEmpty()) {
                    Text("No contacts with a name.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    Actions { PixelButton("Close", onClose, Modifier.weight(1f), Pixel.InkSoft, compact = true) }
                    return@Column
                }
                PixelField(query, { query = it.take(40); shown = IMPORT_PAGE }, Modifier.fillMaxWidth(), label = "Search contacts", singleLine = true)
                val news = open.filter { it.kind == ImportKind.NEW }
                PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    if (news.isNotEmpty()) PixelButton("Pick ${news.size} new", { picked = picked + news.map { it.key() } }, color = Pixel.InkSoft, compact = true)
                    if (picked.isNotEmpty()) PixelButton("Clear", { picked = emptySet() }, color = Pixel.InkSoft, compact = true)
                }
                if (plan.unnamed > 0) Text("${plan.unnamed} without a name left out", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                val page = rows.sortedBy { it.kind != ImportKind.NEW }.take(shown)
                page.forEachIndexed { i, row ->
                    if (i == 0 || page[i - 1].kind != row.kind) Heading(if (row.kind == ImportKind.NEW) "New" else "Maybe already here")
                    else Rule()
                    val on = row.key() in picked
                    RecordRow(
                        row.card.name, row.detail(), warn = row.kind == ImportKind.MAYBE,
                        onClick = { picked = if (on) picked - row.key() else picked + row.key() }, onClickLabel = if (on) "Leave out ${row.card.name}" else "Pick ${row.card.name}",
                        trail = { PixelToggle(on) },
                    )
                    if (on && row.kind == ImportKind.MAYBE) {
                        val matchIds = row.matches.map { it.id }
                        PixelDropdown(
                            listOf(null) + matchIds, sameAs[row.key()],
                            { id -> row.matches.firstOrNull { it.id == id }?.let { "Same as ${LinkRules.displayName(it)}" } ?: "New person" },
                            { id -> sameAs = if (id == null) sameAs - row.key() else sameAs + (row.key() to id) },
                            Modifier.fillMaxWidth(), key = accent,
                        )
                    }
                }
                if (rows.size > shown) PixelButton("Show ${minOf(IMPORT_PAGE, rows.size - shown)} more of ${rows.size - shown}", { shown += IMPORT_PAGE }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                if (rows.isEmpty() && q.isNotEmpty()) Text("Nothing matches.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                if (known.isNotEmpty()) Text(if (known.size == 1) "1 more is already in Link" else "${known.size} more are already in Link", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                val groupNames = chosen.flatMap { it.card.groups }.distinctBy { it.lowercase() }
                if (groupNames.isNotEmpty()) RecordRow(
                    "Bring their phone groups too", groupNames.joinToString(", "),
                    onClick = { withGroups = !withGroups }, onClickLabel = if (withGroups) "Leave the groups out" else "Bring the groups",
                    trail = { PixelToggle(withGroups) },
                )
                if (chosen.any { it.card.birthday != null } || known.any { it.card.birthday != null }) {
                    PixelChoice(listOf<Int?>(null) + LinkRules.REMIND_PRESETS, remind, { n -> if (n == null) "No" else remindLabel(n) }, { remind = it }, label = "Remind me of birthdays", key = accent)
                }
                val waiting = remember(plan) { model.link.contactChanges(known.map { it.card }) }
                Actions {
                    val label = when {
                        chosen.isNotEmpty() -> "Bring in ${chosen.size}"
                        waiting.isNotEmpty() -> "See changes"
                        else -> "Bring in"
                    }
                    PixelButton(label, {
                        val before = model.linkData
                        val picks = chosen.map { ImportPick(it.card, linkTo = if (it.kind == ImportKind.MAYBE) sameAs[it.key()] else null) }
                        val out = model.link.importContacts(picks, remind, withGroups)
                        result = out
                        if (out.added + out.linked + out.birthdays > 0) {
                            model.haptic()
                            model.offerUndo("Imported contacts") { model.link.restore(before) }
                        }
                        val links = chosen.mapNotNull { row -> sameAs[row.key()]?.let { row.card.sourceId to it } }.toMap()
                        changes = model.link.contactChanges((known + chosen.filter { it.key() in sameAs }).map { it.card }, links)
                        stage = if (changes.isEmpty()) Stage.DONE else Stage.CHANGED
                    }, Modifier.weight(1f), accent, enabled = chosen.isNotEmpty() || waiting.isNotEmpty(), compact = true)
                    PixelButton("Cancel", onClose, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                }
            }
            Stage.CHANGED -> {
                val found = changes.firstOrNull()
                if (found == null) stage = Stage.DONE
                else ChangedPerson(model, found) { saved ->
                    changed += saved
                    changes = changes.drop(1)
                    if (changes.isEmpty()) stage = Stage.DONE
                }
            }
            Stage.DONE -> {
                Text(resultLine(result ?: ImportResult(), changed), style = MaterialTheme.typography.bodyLarge)
                Actions { PixelButton("Done", onClose, Modifier.weight(1f), accent, compact = true) }
            }
        }
    }
}

/** One person whose contact differs (REP-043): LINK's value stays picked unless the player picks the phone's. */
@Composable
internal fun ChangedPerson(model: AppModel, found: PersonChanges, onDone: (Int) -> Unit) {
    val accent = ModuleAccent.LINK.accent
    val person = model.linkData.people.firstOrNull { it.id == found.personId }
    if (person == null) {
        LaunchedEffect(found) { onDone(0) }
        return
    }
    var choices by remember(found) { mutableStateOf(found.changes.map(ContactImport::startingChoice)) }
    fun set(i: Int, choice: ChangeChoice) { choices = choices.toMutableList().also { it[i] = choice } }
    Text("These differ from your phone. Link keeps its own unless you pick.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
    Heading(LinkRules.displayName(person))
    found.changes.forEachIndexed { i, change ->
        val choice = choices[i]
        val what = change.field.label.lowercase()
        if (change.extra) {
            PickRow("Also keep ${change.theirs}", "Another $what", choice.keepOther) { set(i, choice.copy(keepOther = !choice.keepOther)) }
        } else if (change.mine.isBlank()) {
            SectionLabel(change.field.label)
            PickRow(change.theirs, "Add from contacts", choice.useTheirs) { set(i, choice.copy(useTheirs = !choice.useTheirs)) }
        } else {
            SectionLabel(change.field.label)
            PickRow(change.mine, "In Link", !choice.useTheirs) { set(i, choice.copy(useTheirs = false)) }
            Rule()
            PickRow(change.theirs, "In contacts", choice.useTheirs) { set(i, choice.copy(useTheirs = true)) }
            if (change.field == ContactField.PHONE || change.field == ContactField.EMAIL) {
                val other = if (choice.useTheirs) change.mine else change.theirs
                PickRow("Also keep $other as another", "", choice.keepOther) { set(i, choice.copy(keepOther = !choice.keepOther)) }
            }
        }
        Rule()
    }
    val count = found.changes.zip(choices).count { (change, choice) -> if (change.extra) choice.keepOther else choice.useTheirs || choice.keepOther }
    Actions {
        PixelButton(when (count) { 0 -> "Save changes"; 1 -> "Save 1 change"; else -> "Save $count changes" }, {
            val before = model.linkData
            val saved = model.link.applyContactChanges(found, choices)
            if (saved > 0) {
                model.haptic()
                model.offerUndo("Updated: ${LinkRules.displayName(person)}") { model.link.restore(before) }
            }
            onDone(saved)
        }, Modifier.weight(1f), accent, enabled = count > 0, compact = true)
        PixelButton("Skip", { onDone(0) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun PickRow(title: String, detail: String, on: Boolean, onClick: () -> Unit) {
    RecordRow(title, detail, onClick = onClick, onClickLabel = if (on) "Picked: $title" else "Pick $title", trail = { PixelToggle(on) })
}
