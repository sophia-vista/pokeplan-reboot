package app.pokeplan.ui.mint

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import app.pokeplan.mint.AccountStatus
import app.pokeplan.mint.CategoryKind
import app.pokeplan.mint.Money
import app.pokeplan.mint.StatementImport
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.FeedbackKind
import app.pokeplan.ui.Sfx
import androidx.compose.material3.HorizontalDivider
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.Notice
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.ToggleRow
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.shortDate

/**
 * What the Import page holds between a file being chosen and "Add": kept by the model, in memory only (never saved), so a screen lock,
 * a rotation or the picker's own round trip does not drop the file the person just chose.
 */
internal class MintImportDraft {
    var accountId by mutableStateOf<String?>(null)
    var fileName by mutableStateOf("")
    var text by mutableStateOf<String?>(null)
    var columns by mutableStateOf<StatementImport.Columns?>(null)
    var order by mutableStateOf<StatementImport.DateOrder?>(null)
    var flipped by mutableStateOf<Set<Int>>(emptySet())
    /** Counts files loaded, so the page can scroll to a new one. */
    var loads by mutableStateOf(0)
        private set

    fun load(name: String, body: String) { text = body; fileName = name; columns = null; order = null; flipped = emptySet(); loads++ }

    /** Puts the file away; [forgetAccount] also forgets which account it was for. */
    fun clear(forgetAccount: Boolean = false) { text = null; fileName = ""; columns = null; order = null; flipped = emptySet(); if (forgetAccount) accountId = null }
}

@Composable
internal fun MintImportView(model: AppModel) {
    val mint = model.mint
    val chooser = model.textFiles
    val clipboard = LocalClipboardManager.current
    val data = model.mintData
    val draft = model.mintImportDraft
    val accounts = data.accounts.filter { it.status == AccountStatus.ACTIVE }
    var asking by remember { mutableStateOf<String?>(null) }
    // Always one account in hand: a disabled key with no reason is what "nothing happens" feels like (MINT.md 5.3).
    val chosen = accounts.firstOrNull { it.id == draft.accountId } ?: accounts.firstOrNull()
    val toRead = remember { BringIntoViewRequester() }
    fun tell(text: String, error: Boolean = false) = model.say(text, if (error) FeedbackKind.ERROR else FeedbackKind.SAVED)
    fun loaded(name: String, body: String) {
        draft.load(name, body)
        tell("Read ${name.ifBlank { "the CSV" }}. Check it below.")
    }
    // The preview opens under the keys, often below the fold: bring it up so a load is seen to have happened.
    LaunchedEffect(draft.loads) { if (draft.loads > 0 && draft.text != null) runCatching { toRead.bringIntoView() } }

    if (accounts.isEmpty()) {
        EmptyState("Add an account first", icon = "member-card", action = "Add account" to { model.mintSection = MintSection.ACCOUNTS })
        return
    }
    SectionGroup {
    FormBox {
        FormStack {
            if (accounts.size > 1) PixelDropdown(accounts.map { it.id }, chosen?.id, { id -> accounts.firstOrNull { it.id == id }?.name ?: "" }, { id -> if (id != null) draft.accountId = id }, Modifier.fillMaxWidth(), key = ModuleAccent.MINT.accent, label = "Account")
            chosen?.let { acct ->
                PixelButton("Copy the prompt for a chat assistant", {
                    val live = data.categories.filter { !it.archived }
                    clipboard.setText(AnnotatedString(StatementImport.prompt(acct, live.filter { it.kind == CategoryKind.EXPENSE }.map { it.name }, live.filter { it.kind == CategoryKind.INCOME }.map { it.name })))
                    tell("Prompt copied. Paste it into a chat with your screenshots, then paste the CSV it gives back here.")
                }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = true)
            }
            chosen?.let { acct ->
                AiReadBox(model, acct, { csv, label -> loaded(label, csv) }, { if (it != null) tell(it, error = true) })
            }
            PixelButton("Paste the CSV", {
                val pasted = clipboard.getText()?.text.orEmpty()
                if (pasted.isBlank()) tell("Nothing to paste. Copy the CSV first.", error = true)
                else loaded("Pasted CSV", pasted)
            }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, enabled = chosen != null)
            if (chooser != null) PixelButton(if (draft.text == null) "Import a CSV file" else "Choose another file", {
                chooser.choose { name, body, problem ->
                    // A cancelled picker answers with nothing at all: that is the person's choice, not a failure.
                    if (body != null) loaded(name.orEmpty(), body)
                    else if (problem != null) tell(problem, error = true)
                }
            }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = chosen != null)
            Text("Imports don't sync or match plans.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }

    val body = draft.text
    if (body != null && chosen != null) {
        val read = remember(body, chosen.id, draft.columns, draft.order, data.transactions.size) { mint.previewStatement(body, chosen.id, draft.columns, draft.order) }
        val refusal = read.refused
        if (refusal != null) {
            LaunchedEffect(refusal, draft.loads) { tell(refusal, error = true) }
            Box(Modifier.bringIntoViewRequester(toRead)) { Notice(refusal, tone = NoticeTone.WARNING) }
        } else {
            val header = read.table.first()
            val cols = read.columns
            FormBox(Modifier.bringIntoViewRequester(toRead)) {
                FormStack {
                    PixelTitle("Check the columns")
                    FormGroup {
                    Picker("Date", header, cols.date) { draft.columns = cols.copy(date = it) }
                    Picker("Time (optional)", header, cols.time) { draft.columns = cols.copy(time = it) }
                    Picker("What it was", header, cols.description) { draft.columns = cols.copy(description = it) }
                    if (cols.debit == null && cols.credit == null) {
                        Picker("Amount", header, cols.amount) { draft.columns = cols.copy(amount = it) }
                        ToggleRow("Charges are shown as plus", cols.flip) { draft.columns = cols.copy(flip = it) }
                        PixelButton("It has separate money out and money in columns", { draft.columns = cols.copy(amount = null, debit = 0.coerceAtMost(header.lastIndex), credit = 1.coerceAtMost(header.lastIndex)) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true) // copy-ok: result
                    } else {
                        Picker("Money out", header, cols.debit) { draft.columns = cols.copy(debit = it) }
                        Picker("Money in", header, cols.credit) { draft.columns = cols.copy(credit = it) }
                        PixelButton("It has one amount column", { draft.columns = cols.copy(debit = null, credit = null, amount = StatementImport.guess(header).amount ?: 0.coerceAtMost(header.lastIndex)) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    }
                    Picker("Bank's reference", header, cols.reference) { draft.columns = cols.copy(reference = it) }
                    Picker("Category", header, cols.category) { draft.columns = cols.copy(category = it) }
                    PixelDropdown(StatementImport.DateOrder.entries.toList(), read.order, { o -> o?.let { "${it.label}, like ${it.example}" } ?: "" }, { o -> if (o != null) draft.order = o }, Modifier.fillMaxWidth(), key = ModuleAccent.MINT.accent, label = "Dates are written")
                    }
                    if (!read.orderCertain) Notice("This file's dates could be read either way. Check the preview below before you add anything.", tone = NoticeTone.WARNING) // copy-ok: result
                }
            }
            val preview = read.preview
            if (preview == null) Notice("Choose which column is the date and which is the amount.", tone = NoticeTone.WARNING) // copy-ok: result
            else {
                val keep = preview.rows.filter { it.state != StatementImport.RowState.PROBLEM && it.state != StatementImport.RowState.DUPLICATE && (it.keptByDefault != (it.line in draft.flipped)) }.map { it.line }.toSet()
                TextBox {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                        PixelTitle("Preview")
                        Text(
                            "${preview.new} new, ${preview.duplicates} already added, ${preview.possible} may match a record you wrote, ${preview.problems} unreadable." + // copy-ok: result
                                (if (preview.firstDay != null) " ${preview.firstDay} to ${preview.lastDay}." else "") +
                                (if (preview.unmatchedCategories > 0) " ${preview.unmatchedCategories} named a category you don't have; they come in uncategorised." else ""),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        preview.rows.take(60).forEachIndexed { i, r ->
                            if (i > 0) HorizontalDivider(color = Pixel.Border)
                            val included = r.line in keep
                            val tag = when (r.state) {
                                StatementImport.RowState.NEW -> if (included) "Add" else "Left out"
                                StatementImport.RowState.DUPLICATE -> "Already added"
                                StatementImport.RowState.POSSIBLE -> if (included) "Add anyway" else "May match yours"
                                StatementImport.RowState.PROBLEM -> "Line ${r.line}"
                            }
                            val togglable = r.state == StatementImport.RowState.NEW || r.state == StatementImport.RowState.POSSIBLE
                            MintLine(onClick = if (togglable) ({ draft.flipped = if (r.line in draft.flipped) draft.flipped - r.line else draft.flipped + r.line }) else null, onClickLabel = if (!togglable) null else if (included) "Leave this record out" else "Add this record") {
                                if (r.state == StatementImport.RowState.PROBLEM) Text(r.problem, style = MaterialTheme.typography.bodyLarge)
                                else {
                                    Text(r.description.ifBlank { "No description" }, style = MaterialTheme.typography.bodyLarge)
                                    Text("${r.day}${r.secondOfDay?.let { " " + app.pokeplan.ui.AppFormats.time(it / 3600, it % 3600 / 60) }.orEmpty()}  ·  ${model.mint.show(r.signedMinor, chosen.currency)}  ·  $tag" + (data.categories.firstOrNull { it.id == r.categoryId }?.let { "  ·  ${it.name}" } ?: ""), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                                }
                            }
                        }
                        if (preview.rows.size > 60) Text("+${preview.rows.size - 60} more", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        FormSave(if (keep.isEmpty()) "Nothing to add" else "Add ${keep.size}", {
                            val result = mint.importStatement(preview, keep, draft.fileName.ifBlank { "statement.csv" })
                            if (result.added == 0) tell(result.note, error = true)
                            else { tell(result.note); model.haptic() }
                            if (result.rewards.isNotEmpty()) model.effect(Sfx.ITEM_GET)
                            draft.clear()
                        }, ModuleAccent.MINT.accent, enabled = keep.isNotEmpty())
                        if (keep.isEmpty()) Text(if (preview.new + preview.possible == 0) "Every row is already added or unreadable." else "Tap a row to add it.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
                        PixelButton("Cancel", { draft.text = null }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                    }
                }
            }
        }
    }
    }

    val batches = mint.importBatches()
    if (batches.isNotEmpty()) {
        TextBox {
            Accordion("Earlier imports", summary = batches.size.toString(), startOpen = asking != null) {
              Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                batches.forEach { b ->
                    val account = data.accounts.firstOrNull { it.id == b.accountId }?.name.orEmpty()
                    MintLine {
                        Text(b.label.ifBlank { "Statement" }, style = MaterialTheme.typography.bodyLarge)
                        Text("${b.importedMillis.shortDate()}  ·  $account  ·  ${b.count} records" + (if (b.unreviewed > 0) ", ${b.unreviewed} unreviewed" else ""), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                    if (asking == b.id) {
                        Text("Delete the ${b.count} records of this import? Records you wrote stay. This cannot be undone.", style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                            PixelButton("Delete them", {
                                val before = model.mintData
                                mint.removeImportBatch(b.id)
                                asking = null
                                model.offerUndo("Deleted: " + b.count + " imported records") { mint.restore(before) }
                            }, Modifier.weight(1f), Pixel.Danger, compact = true)
                            PixelButton("Keep them", { asking = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        }
                    } else Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        if (b.unreviewed > 0) PixelButton("Mark reviewed", { mint.markBatchReviewed(b.id); model.say("Marked reviewed.") }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                        PixelButton("Delete this import", { asking = b.id }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
              }
            }
        }
    }

}

@Composable
private fun Picker(label: String, header: List<String>, value: Int?, onChange: (Int?) -> Unit) {
    PixelDropdown(
        listOf<Int?>(null) + header.indices.toList(), value, { i -> if (i == null) "none" else header.getOrNull(i)?.ifBlank { "Column ${i + 1}" } ?: "Column ${i + 1}" }, onChange,
        Modifier.fillMaxWidth(), key = ModuleAccent.MINT.accent, label = label,
    )
}
