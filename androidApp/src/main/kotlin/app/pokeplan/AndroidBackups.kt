package app.pokeplan

import app.pokeplan.app.platform.BackupAccess
import app.pokeplan.app.platform.BackupEntry
import app.pokeplan.app.platform.OffPhoneState
import app.pokeplan.app.storage.StoreWrites
import app.pokeplan.app.platform.StagedBackup
import android.net.Uri
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.io.InputStream
import app.pokeplan.data.BackupArchive
import app.pokeplan.data.BackupBundle
import app.pokeplan.data.DataStore
import app.pokeplan.data.LiveDocuments
import app.pokeplan.data.PassphraseSealer
import app.pokeplan.data.Pbkdf2Sealer

class AndroidBackups(private val activity: ComponentActivity) : BackupAccess {
    private val tag = "AndroidBackups"
    private var pendingFile: File? = null
    private var onSaved: ((String) -> Unit)? = null
    private var savedWithout = ""
    private var staged: BackupBundle.Staged.Ready? = null
    private var archive: BackupArchive.Checked.Ready? = null
    private val chosenFile get() = File(activity.cacheDir, "restore-backup.tmp")
    private val madeFile get() = File(activity.cacheDir, "save-backup.tmp")
    private var onChosen: ((StagedBackup?, String?) -> Unit)? = null

    private val create = activity.registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        val file = pendingFile; val done = onSaved; val without = savedWithout; pendingFile = null; onSaved = null; savedWithout = ""
        if (uri == null || file == null) { file?.delete(); done?.invoke("Nothing was saved."); return@registerForActivityResult }
        Thread {
            val note = runCatching { activity.contentResolver.openOutputStream(uri, "wt")!!.use { out -> file.inputStream().use { it.copyTo(out) } }; if (without.isEmpty()) "Saved." else "Saved,$without." }.getOrElse { "Could not save the file." }
            file.delete()
            activity.runOnUiThread { done?.invoke(note) }
        }.start()
    }

    private val open = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val done = onChosen; onChosen = null; staged = null; archive = null
        if (uri == null || done == null) return@registerForActivityResult
        Thread {
            val read = runCatching { activity.contentResolver.openInputStream(uri)!!.use { copyCapped(it, chosenFile) } }.getOrDefault(false)
            if (read) stage(done) else activity.runOnUiThread { done(null, "That file could not be read, or it is too large to be a backup.") }
        }.start()
    }

    private fun copyCapped(input: InputStream, into: File): Boolean = into.outputStream().use { out ->
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (total <= MAX_ARCHIVE_BYTES) {
            val n = input.read(buffer)
            if (n < 0) return@use true
            out.write(buffer, 0, n)
            total += n
        }
        false
    }

    private fun stage(done: (StagedBackup?, String?) -> Unit) {
        val file = chosenFile
        val result: Pair<StagedBackup?, String?> = runCatching {
            if (BackupArchive.isArchive(file)) when (val checked = BackupArchive.check(file, DataStore.SCHEMA_VERSION)) {
                is BackupArchive.Checked.Ready -> { archive = checked; StagedBackup(checked.createdAtMillis, checked.names, checked.needsPassphrase) to null }
                is BackupArchive.Checked.Refused -> null to checked.reason
            } else if (file.length() > MAX_BYTES) null to "That file could not be read, or it is too large to be a backup."
            else when (val old = BackupBundle.stage(file.readText(), DataStore.SCHEMA_VERSION)) {
                is BackupBundle.Staged.Ready -> { staged = old; StagedBackup(old.createdAtMillis, old.documents.keys.sorted(), old.needsPassphrase) to null }
                is BackupBundle.Staged.Refused -> null to old.reason
            }
        }.getOrElse { null to "That file could not be read." }
        if (archive == null) file.delete()
        activity.runOnUiThread { done(result.first, result.second) }
    }

    private var passphraseForFolder: String? = null
    private var onFolder: ((String) -> Unit)? = null

    private val pickFolder = activity.registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        val pass = passphraseForFolder; val done = onFolder; passphraseForFolder = null; onFolder = null
        if (done == null) return@registerForActivityResult
        if (uri == null || pass == null) { done("No folder was chosen."); return@registerForActivityResult }
        runCatching {
            activity.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }.onFailure { done("That folder cannot be kept for later. Choose another one."); return@registerForActivityResult }
        Thread {
            val note = OffPhone.choose(activity, uri, pass)
            activity.runOnUiThread { done(note) }
        }.start()
    }

    override val hasOffPhone: Boolean get() = true

    override fun offPhone(): OffPhoneState? = OffPhone.status(activity)?.let { OffPhoneState(it.folderName, it.lastMillis, it.problem) }

    override fun setUpOffPhone(passphrase: String, onDone: (String) -> Unit) {
        PassphraseSealer.refusal(passphrase)?.let { return onDone(it) }
        passphraseForFolder = passphrase; onFolder = onDone
        pickFolder.launch(null)
    }

    override fun backUpOffPhoneNow(onDone: (String) -> Unit) {
        Thread { val note = OffPhone.run(activity, force = true); activity.runOnUiThread { onDone(note) } }.start()
    }

    override fun stopOffPhone(): String { OffPhone.forget(activity); return "Stopped. The copies already in the folder stay there." }

    override fun chooseOffPhoneCopy(onChosen: (StagedBackup?, String?) -> Unit) {
        staged = null; archive = null
        Thread {
            val why = runCatching { OffPhone.newestCopy(activity, chosenFile) }.getOrElse { "The newest copy could not be read." }
            if (why == null) stage(onChosen) else activity.runOnUiThread { onChosen(null, why) }
        }.start()
    }

    private val store: DataStore? get() = LiveStore.get(activity)
    private val backups get() = LiveStore.backups(activity)

    override fun automatic(): List<BackupEntry> = backups?.list()?.map { BackupEntry(it.millis, it.bytes, BackupNotes.names(it.leftOut) + BackupNotes.files(it.missing)) }.orEmpty()

    override fun eraseLeftovers(locked: List<String>): String = runCatching {
        StoreWrites.flush()
        store?.live?.eraseKeptCopiesAndHolds()
        store?.live?.eraseUnopenable(locked)
        backups?.deleteAll()
        DeviceReset.clear(activity)
        "The daily backups, kept-aside copies, old save files, launcher layout and reminders were removed too."
    }.getOrElse { Log.w(tag, "erase leftovers failed: ${it.javaClass.simpleName}"); "Some backups could not be removed." }

    override val canStartFresh: Boolean get() = true

    override fun startFresh(document: String, onDone: (String) -> Unit) {
        val s = store ?: return onDone("The data could not be opened.")
        Thread {
            StoreWrites.flush()
            val done = runCatching {
                s.live.startOver(document)
                if (document == LiveDocuments.MINT) s.live.moveMintToTables(System.currentTimeMillis())
                s.live.canOpen(document)
            }.onFailure { Log.w(tag, "start fresh failed: ${it.javaClass.simpleName}") }.getOrDefault(false)
            activity.runOnUiThread { if (done) activity.recreate() else onDone("That did not work. Nothing was changed.") }
        }.start()
    }

    override fun lowStorage(): Boolean = backups?.lowStorage == true || LiveStore.writeFailed

    override fun backupNow(): String {
        val s = store ?: return "The data could not be opened, so nothing was backed up."
        val b = backups ?: return "No backup folder."
        if (!StoreWrites.flush()) return STILL_SAVING
        return runCatching {
            val at = System.currentTimeMillis()
            if (b.take(s.live, at) != null) BackupNotes.without(b.list().firstOrNull { it.millis == at }?.leftOut.orEmpty(), s.live.missingFiles()).let { if (it.isEmpty()) "Backed up." else "Backed up,$it." } else if (b.keyMissing) NO_KEY else if (b.lowStorage) "Not enough storage for a backup. Free some space and try again." else "Nothing to back up yet."
        }.getOrElse { Log.w(tag, "backup failed: ${it.javaClass.simpleName}"); "The backup could not be written." }
    }

    override fun restoreAutomatic(millis: Long): String {
        val s = store ?: return "The data could not be opened, so nothing was restored."
        StoreWrites.flush()
        val locked = s.live.lockedNames()
        return runCatching { if (StoreWrites.replacing(LIVE_DOCUMENTS) { backups?.restore(s.live, millis, System.currentTimeMillis()) } == true) restoredNote(backups?.leftByLastRestore.orEmpty(), locked) else "That backup is gone." }
            .getOrElse { Log.w(tag, "restore failed: ${it.javaClass.simpleName}"); "Could not restore it; nothing was changed." }
    }

    override fun beforeUpdate(): List<BackupEntry> = LiveStore.upgradeBackup(activity).copies().map { BackupEntry(it.millis, it.file.length()) }

    override fun restoreBeforeUpdate(millis: Long): String {
        val s = store ?: return "The data could not be opened, so nothing was restored."
        val upgrade = LiveStore.upgradeBackup(activity)
        val copy = upgrade.copies().firstOrNull { it.millis == millis } ?: return "That backup is gone."
        StoreWrites.flush()
        val docs = runCatching { upgrade.documents(copy, File(activity.cacheDir, "before-update.db")) { LiveStore.openCopy(activity, it, s) } }
            .getOrElse { Log.w(tag, "the copy from before the upgrade did not open: ${it.javaClass.simpleName}"); return NOT_YET } ?: return "That backup is damaged. Nothing was changed."
        val locked = s.live.lockedNames()
        return runCatching { restoredNote(StoreWrites.replacing(LIVE_DOCUMENTS) { s.live.replaceAll(docs, System.currentTimeMillis()) }, locked) }
            .getOrElse { Log.w(tag, "restore failed: ${it.javaClass.simpleName}"); "Could not restore it; nothing was changed." }
    }

    override fun saveCopy(millis: Long?, passphrase: String, onDone: (String) -> Unit) {
        val s = store ?: return onDone("The data could not be opened.")
        val keys = listOfNotNull(s.mintCipher?.let { LiveDocuments.MINT to it }, s.healCipher?.let { LiveDocuments.HEAL to it }, s.careCipher?.let { LiveDocuments.CARE to it }, s.linkCipher?.let { LiveDocuments.LINK to it }, s.notesCipher?.let { LiveDocuments.NOTES to it }, s.notesCipher?.let { LiveDocuments.PLACES to it }).toMap()
        Thread {
            // A stored backup does not depend on the queue; a copy of the data now does.
            if (!StoreWrites.flush() && millis == null) { activity.runOnUiThread { onDone(STILL_SAVING) }; return@Thread }
            val made = madeFile
            var without = ""
            val problem = runCatching {
                val docs = (if (millis != null) backups?.documentsOf(millis) else s.live.snapshot(photosApart = true)) ?: return@runCatching "That backup is gone."
                PassphraseSealer.refusal(passphrase)?.let { return@runCatching it }
                val leftOut = if (millis == null) s.live.leftOutOf(docs) else backups?.list()?.firstOrNull { it.millis == millis }?.leftOut.orEmpty()
                val whole = s.live.withFiles(docs)
                val written = BackupArchive.write(made, whole.documents, keys, passphrase, Pbkdf2Sealer(), DataStore.SCHEMA_VERSION, millis ?: System.currentTimeMillis(), leftOut, s.live::linkPhoto)
                without = BackupNotes.without(leftOut, whole.missing + (if (written != null && written.missingPhotos > 0) mapOf(LiveDocuments.LINK to written.missingPhotos) else emptyMap()))
                if (written != null) null else "Mint, Heal, Care, Link or Notes in that backup was sealed on another phone, or its key is not open on this run, so this phone cannot open it to re-seal it."
            }.getOrElse { Log.w(tag, "copy failed: ${it.javaClass.simpleName}"); "The copy could not be made." }
            activity.runOnUiThread {
                if (problem != null) { made.delete(); onDone(problem) }
                else { pendingFile = made; onSaved = onDone; savedWithout = without; create.launch("pokelife-backup-${java.time.LocalDate.now()}.zip") }
            }
        }.start()
    }

    override fun chooseFile(onChosen: (StagedBackup?, String?) -> Unit) {
        this.onChosen = onChosen
        open.launch(arrayOf("application/zip", "application/json", "application/octet-stream", "text/plain", "*/*"))
    }

    override fun applyChosen(passphrase: String?, onDone: (String) -> Unit) {
        val ready = staged
        val zipped = archive
        if (ready == null && zipped == null) return onDone("Choose a file first.")
        val s = store ?: return onDone("The data could not be opened, so nothing was restored.")
        Thread {
            StoreWrites.flush()
            val locked = s.live.lockedNames()
            val note = runCatching {
                if (ready != null) {
                    val docs = BackupBundle.unlock(ready, passphrase, Pbkdf2Sealer())
                    if (docs == null) WRONG_PASSPHRASE
                    else restoredNote(StoreWrites.replacing(LIVE_DOCUMENTS) { s.live.replaceAll(docs, System.currentTimeMillis()) }, locked)
                } else {
                    val opened = BackupArchive.unlock(chosenFile, passphrase, Pbkdf2Sealer(), DataStore.SCHEMA_VERSION)
                    if (opened == null) WRONG_PASSPHRASE
                    else restoredNote(StoreWrites.replacing(LIVE_DOCUMENTS) { s.live.restore(opened.documents, opened.photos, opened.photo, System.currentTimeMillis()) }, locked) +
                        BackupNotes.names(zipped?.leftOut.orEmpty()).let { if (it.isEmpty()) "" else " The backup was made without ${it.joinToString(", ")}." }
                }
            }.getOrElse { Log.w(tag, "restore failed: ${it.javaClass.simpleName}"); "Could not restore it; nothing was changed." }
            activity.runOnUiThread {
                if (note.startsWith("Restored")) { staged = null; archive = null; chosenFile.delete() }
                onDone(note)
            }
        }.start()
    }

    private fun restoredNote(left: List<String>, locked: List<String>): String {
        val opened = (locked - left.toSet()).map { it.replaceFirstChar(Char::uppercase) }
        val names = left.map { if (it == LiveDocuments.SAVE) "Plan and Pokémon" else it.replaceFirstChar(Char::uppercase) }
        return "Restored. What was here is kept aside." + if (names.isEmpty()) "" else " Not in this backup, so left as ${if (names.size == 1) "it was" else "they were"}: ${names.joinToString(", ")}." + BackupNotes.gone(store?.live?.missingFiles().orEmpty()) + if (opened.isEmpty()) "" else " Close PokéLife and open it again to see ${opened.joinToString(", ")}."
    }

    private companion object {
        const val MAX_BYTES = 64 * 1024 * 1024
        const val MAX_ARCHIVE_BYTES = 2L * 1024 * 1024 * 1024
        const val WRONG_PASSPHRASE = "That passphrase does not open this backup. Nothing was changed."
        const val NO_KEY = "This phone's backup key could not be opened, so nothing was backed up. Close the app, open it and try again."
        const val NOT_YET = "This version of PokéLife cannot open that backup. Nothing was changed. It stays here, so try again after the next update."
        const val STILL_SAVING = "The latest changes are still being saved. Try again in a moment."
        /** The open stores' share keys (`DatabaseStorage.shareKey` is the document's name): a restore makes each read its document again. */
        val LIVE_DOCUMENTS: List<Any> = listOf(LiveDocuments.SAVE, LiveDocuments.CARE, LiveDocuments.HEAL, LiveDocuments.MINT, LiveDocuments.BASE, LiveDocuments.LINK, LiveDocuments.INTEGRATIONS, LiveDocuments.NOTES, LiveDocuments.PLACES)
    }
}
