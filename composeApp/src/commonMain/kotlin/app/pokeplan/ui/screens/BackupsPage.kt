package app.pokeplan.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import app.pokeplan.app.platform.BackupAccess
import app.pokeplan.app.platform.StagedBackup
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.LoadingOverlay
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

internal sealed interface BackupView {
    data object Root : BackupView
    data object Dates : BackupView
    data class One(val millis: Long) : BackupView
    data class Save(val millis: Long?) : BackupView
    data class File(val staged: StagedBackup) : BackupView
    data object OffPhone : BackupView

    val up: BackupView get() = when (this) {
        is One -> Dates
        is Save -> millis?.let { One(it) } ?: Root
        else -> Root
    }
}

private fun dayWords(model: AppModel, millis: Long): String {
    val day = model.store.dayOf(millis)
    return if (day == model.store.today) "Today" else AppFormats.date(day)
}

private fun timeWords(millis: Long): String = AppFormats.time(kotlinx.datetime.Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault()).time)

@Composable
internal fun BackupsPage(model: AppModel, start: BackupView = BackupView.Root) {
    val backups = model.backups
    if (backups == null) {
        ModuleExportsCard(model)
        ResetCard(model)
        return
    }
    var view by remember { mutableStateOf(start) }
    var entries by remember { mutableStateOf(backups.automatic()) }
    var note by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun go(next: BackupView) { note = null; view = next }
    fun told(text: String?) {
        note = text
        if (text != null && MADE.any(text::startsWith)) model.confirmFeel(Sfx.BACKED_UP)
    }
    fun restored(text: String) {
        model.store.reload(); model.care.reload(); model.heal.reload(); model.mint.reload(); model.base.reload(); model.link.reload(); model.notes?.reload()
        entries = backups.automatic(); note = text; busy = false
    }
    if (view != BackupView.Root) UpTo { go(view.up) }
    Box {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            when (val at = view) {
                BackupView.Root -> {
                    val off = remember(note) { backups.offPhone() }
                    val latest = entries.maxOfOrNull { it.millis }
                    PixelTitle(latest?.let { "Backed up ${dayWords(model, it).let { d -> if (d == "Today") "today" else d }}, ${timeWords(it)}" } ?: "No backup yet", maxLines = 3)
                    if (backups.lowStorage()) Text("This phone is almost out of storage, so a backup was skipped and some changes may not be saved. Free some space and it carries on by itself.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) // copy-ok: warning or legal
                    if (off == null) Text("On this phone only. If the phone is lost, these backups are lost too.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: warning or legal
                    else Text("Copies also go to ${off.folderName}" + (off.lastCopyMillis?.let { ", last one ${backupLabel(it)}" } ?: ", none yet"), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    off?.problem?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
                    val setUpFirst = backups.hasOffPhone && off == null
                    if (setUpFirst) PixelButton("Keep a copy off this phone", { go(BackupView.OffPhone) }, Modifier.fillMaxWidth(), Pixel.Blue, main = true)
                    PixelButton("Back up now", {
                        busy = true
                        scope.launch {
                            val text = withContext(Dispatchers.Default) { backups.backupNow() }
                            entries = backups.automatic(); told(text); busy = false
                        }
                    }, Modifier.fillMaxWidth(), Pixel.Blue, loading = busy, main = !setUpFirst)
                    note?.let { Note(it) }
                    Column {
                        Text("Copies", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        MeLine("Go back to a backup", "${entries.size}") { go(BackupView.Dates) }
                        Rule()
                        MeLine("Save a copy as a file", "", "Needs a passphrase, opens on any phone") { go(BackupView.Save(null)) }
                        Rule()
                        MeLine("Restore from a file", "") {
                            note = null
                            backups.chooseFile { staged, why -> if (staged != null) go(BackupView.File(staged)) else note = why }
                        }
                        if (off != null) {
                            Rule()
                            MeLine("Copy off this phone", off.folderName) { go(BackupView.OffPhone) }
                        }
                    }
                    Column {
                        Text("More", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        ModuleExportsCard(model)
                        ResetCard(model)
                    }
                }
                BackupView.Dates -> {
                    Column {
                        entries.sortedByDescending { it.millis }.forEachIndexed { i, e ->
                            if (i > 0) Rule()
                            MeLine(dayWords(model, e.millis), if (e.leftOut.isEmpty()) timeWords(e.millis) else "${timeWords(e.millis)}, without ${e.leftOut.joinToString(", ")}") { go(BackupView.One(e.millis)) }
                        }
                    }
                    Text(
                        if (entries.isEmpty()) "No backup yet." else "Tap one to restore it or save it as a file. What is on the phone now is kept aside first, so you can undo it.", // copy-ok: warning or legal
                        style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                    )
                }
                is BackupView.One -> {
                    PixelTitle("Backup from ${backupLabel(at.millis)}", maxLines = 3)
                    Text("Restoring puts this back. What is on this phone now is kept aside, so this can be undone.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) // copy-ok: warning or legal
                    PixelButton("Restore", {
                        busy = true
                        scope.launch { restored(withContext(Dispatchers.Default) { backups.restoreAutomatic(at.millis) }) }
                    }, Modifier.fillMaxWidth(), Pixel.Warning, loading = busy, enabled = !busy)
                    PixelButton("Save as a file", { go(BackupView.Save(at.millis)) }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = !busy)
                    note?.let { Note(it) }
                }
                is BackupView.Save -> SaveCopy(backups, at.millis, note, ::told)
                is BackupView.File -> {
                    var pass by remember { mutableStateOf("") }
                    var done by remember { mutableStateOf(false) }
                    val c = at.staged
                    PixelTitle("Backup from ${backupLabel(c.createdAtMillis)}", maxLines = 3)
                    Text("It holds ${c.documents.joinToString(", ")}. Restoring replaces what is on this phone. What is here now is kept aside.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) // copy-ok: warning or legal
                    if (c.needsPassphrase && !done) PassphraseField(pass, "Backup passphrase", false) { pass = it }
                    if (!done) PixelButton("Restore", {
                        busy = true
                        backups.applyChosen(pass.takeIf { c.needsPassphrase }) { restored(it); if (it.startsWith("Restored")) { done = true; pass = "" } }
                    }, Modifier.fillMaxWidth(), Pixel.Warning, enabled = !busy && (!c.needsPassphrase || pass.isNotEmpty()), loading = busy)
                    note?.let { Note(it) }
                }
                BackupView.OffPhone -> {
                    OffPhoneSection(backups, nowMillis = model.store.nowMillis, onNote = { told(it); entries = backups.automatic() }, onStaged = { staged, why -> if (staged != null) go(BackupView.File(staged)) else note = why }, startSetting = remember { backups.offPhone() == null })
                    note?.let { Note(it) }
                }
            }
        }
        if (busy && view !is BackupView.Root) LoadingOverlay("Working…", Modifier.matchParentSize())
    }
}

@Composable
private fun Note(text: String) = Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium)

@Composable
private fun SaveCopy(backups: BackupAccess, millis: Long?, note: String?, onNote: (String?) -> Unit) {
    var pass by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var shown by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    PixelTitle("Save a copy as a file", maxLines = 3)
    Text("The passphrase opens it on any phone. It cannot be recovered, so keep it somewhere safe.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: warning or legal
    PassphraseField(pass, "Passphrase (at least ${backups.minPassphrase} characters)", shown) { pass = it }
    PassphraseField(again, "Passphrase again", shown, if (again.isNotEmpty() && again != pass) "The two do not match." else null) { again = it }
    PixelButton(if (shown) "Hide" else "Show", { shown = !shown }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    note?.let { Note(it) }
    PixelButton("Save the copy", {
        saving = true
        onNote(null)
        backups.saveCopy(millis, pass) { saving = false; onNote(it); if (it.startsWith("Saved")) { pass = ""; again = "" } }
    }, Modifier.fillMaxWidth(), Pixel.Blue, enabled = !saving && pass.length >= backups.minPassphrase && pass == again, loading = saving, main = true)
}
