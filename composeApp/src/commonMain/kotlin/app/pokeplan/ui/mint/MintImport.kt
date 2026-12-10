package app.pokeplan.ui.mint

import androidx.compose.foundation.layout.Arrangement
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
import app.pokeplan.ui.Report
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

@Composable
internal fun MintImportView(model: AppModel) {
    val mint = model.mint
    val chooser = model.textFiles
    val clipboard = LocalClipboardManager.current
    val data = model.mintData
    val accounts = data.accounts.filter { it.status == AccountStatus.ACTIVE }
    var accountId by remember { mutableStateOf<String?>(null) }
    var fileName by remember { mutableStateOf("") }
    var text by remember { mutableStateOf<String?>(null) }
    var columns by remember { mutableStateOf<StatementImport.Columns?>(null) }
    var order by remember { mutableStateOf<StatementImport.DateOrder?>(null) }
    var flipped by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var note by remember { mutableStateOf<String?>(null) }
    var asking by remember { mutableStateOf<String?>(null) }
    val chosen = accounts.firstOrNull { it.id == accountId } ?: accounts.singleOrNull()

    if (accounts.isEmpty()) {
        EmptyState("Add an account first", icon = "member-card", action = "Add account" to { model.mintSection = MintSection.ACCOUNTS })
        return
    }
    SectionGroup {
    FormBox {
        FormStack {
            if (accounts.size > 1) PixelDropdown(accounts.map { it.id }, chosen?.id, { id -> accounts.firstOrNull { it.id == id }?.name ?: "" }, { id -> if (id != null) accountId = id }, Modifier.fillMaxWidth(), key = ModuleAccent.MINT.accent, label = "Account")
            chosen?.let { acct ->
                PixelButton("Copy the prompt for a chat assistant", {
                    val live = data.categories.filter { !it.archived }
                    clipboard.setText(AnnotatedString(StatementImport.prompt(acct, live.filter { it.kind == CategoryKind.EXPENSE }.map { it.name }, live.filter { it.kind == CategoryKind.INCOME }.map { it.name })))
                    note = "Prompt copied. Paste it into a chat with your screenshots, then paste the CSV it gives back here."
                }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = true)
            }
            chosen?.let { acct ->
                AiReadBox(model, acct, { csv, label -> text = csv; fileName = label; columns = null; order = null; flipped = emptySet(); note = null }, { note = it })
            }
            PixelButton("Paste the CSV", {
                val pasted = clipboard.getText()?.text.orEmpty()
                if (pasted.isBlank()) note = "Nothing to paste. Copy the CSV first."
                else { text = pasted; fileName = "Pasted CSV"; columns = null; order = null; flipped = emptySet(); note = null }
            }, Modifier.fillMaxWidth(), ModuleAccent.MINT.accent, enabled = chosen != null)
            if (chooser != null) PixelButton(if (text == null) "Import a CSV file" else "Choose another file", {
                chooser.choose { name, body, problem ->
                    if (body == null) note = problem ?: "Could not read that file. Try another."
                    else { text = body; fileName = name.orEmpty(); columns = null; order = null; flipped = emptySet(); note = null }
                }
            }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = chosen != null)
            Text("Imports don't sync or match plans.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            note?.let { Report(model, it) }
        }
    }

    val body = text
    if (body != null && chosen != null) {
        val read = remember(body, chosen.id, columns, order, data.transactions.size) { mint.previewStatement(body, chosen.id, columns, order) }
        if (read.refused != null) {
            Report(model, read.refused!!, tone = NoticeTone.WARNING)
        } else {
            val header = read.table.first()
            val cols = read.columns
            FormBox {
                FormStack {
                    PixelTitle("Check the columns")
                    FormGroup {
                    Picker("Date", header, cols.date) { columns = cols.copy(date = it) }
                    Picker("What it was", header, cols.description) { columns = cols.copy(description = it) }
                    if (cols.debit == null && cols.credit == null) {
                        Picker("Amount", header, cols.amount) { columns = cols.copy(amount = it) }
                        ToggleRow("Charges are shown as plus", cols.flip) { columns = cols.copy(flip = it) }
                        PixelButton("It has separate money out and money in columns", { columns = cols.copy(amount = null, debit = 0.coerceAtMost(header.lastIndex), credit = 1.coerceAtMost(header.lastIndex)) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true) // copy-ok: result
                    } else {
                        Picker("Money out", header, cols.debit) { columns = cols.copy(debit = it) }
                        Picker("Money in", header, cols.credit) { columns = cols.copy(credit = it) }
                        PixelButton("It has one amount column", { columns = cols.copy(debit = null, credit = null, amount = StatementImport.guess(header).amount ?: 0.coerceAtMost(header.lastIndex)) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    }
                    Picker("Bank's reference", header, cols.reference) { columns = cols.copy(reference = it) }
                    Picker("Category", header, cols.category) { columns = cols.copy(category = it) }
                    PixelDropdown(StatementImport.DateOrder.entries.toList(), read.order, { o -> o?.let { "${it.label}, like ${it.example}" } ?: "" }, { o -> if (o != null) order = o }, Modifier.fillMaxWidth(), key = ModuleAccent.MINT.accent, label = "Dates are written")
                    }
                    if (!read.orderCertain) Notice("This file's dates could be read either way. Check the preview below before you add anything.", tone = NoticeTone.WARNING) // copy-ok: result
                }
            }
            val preview = read.preview
            if (preview == null) Notice("Choose which column is the date and which is the amount.", tone = NoticeTone.WARNING) // copy-ok: result
            else {
                val keep = preview.rows.filter { it.state != StatementImport.RowState.PROBLEM && it.state != StatementImport.RowState.DUPLICATE && (it.keptByDefault != (it.line in flipped)) }.map { it.line }.toSet()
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
                            MintLine(onClick = if (togglable) ({ flipped = if (r.line in flipped) flipped - r.line else flipped + r.line }) else null, onClickLabel = if (!togglable) null else if (included) "Leave this record out" else "Add this record") {
                                if (r.state == StatementImport.RowState.PROBLEM) Text(r.problem, style = MaterialTheme.typography.bodyLarge)
                                else {
                                    Text(r.description.ifBlank { "No description" }, style = MaterialTheme.typography.bodyLarge)
                                    Text("${r.day}  ·  ${model.mint.show(r.signedMinor, chosen.currency)}  ·  $tag" + (data.categories.firstOrNull { it.id == r.categoryId }?.let { "  ·  ${it.name}" } ?: ""), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                                }
                            }
                        }
                        if (preview.rows.size > 60) Text("+${preview.rows.size - 60} more", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        FormSave(if (keep.isEmpty()) "Nothing to add" else "Add ${keep.size}", {
                            val result = mint.importStatement(preview, keep, fileName.ifBlank { "statement.csv" })
                            note = result.note
                            if (result.rewards.isNotEmpty()) model.effect(Sfx.ITEM_GET)
                            text = null
                        }, ModuleAccent.MINT.accent, enabled = keep.isNotEmpty())
                        PixelButton("Cancel", { text = null }, Modifier.fillMaxWidth(), Pixel.InkSoft)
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
                        if (b.unreviewed > 0) PixelButton("Mark reviewed", { mint.markBatchReviewed(b.id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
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
