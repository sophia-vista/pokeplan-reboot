package app.pokeplan

import android.content.Context
import android.util.Log
import app.pokeplan.app.storage.DecodedCache
import app.pokeplan.app.storage.FileStorage
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Storage
import app.pokeplan.data.AndroidDatabase
import app.pokeplan.data.AndroidDatabaseFiles
import app.pokeplan.launcher.LauncherLayout
import app.pokeplan.data.DataStore
import app.pokeplan.data.KeystoreBackupKey
import app.pokeplan.data.KeystoreCareKey
import app.pokeplan.data.KeystoreHealKey
import app.pokeplan.data.KeystoreLinkKey
import app.pokeplan.data.KeystoreMintKey
import app.pokeplan.data.KeystoreNotesKey
import app.pokeplan.data.LiveBackup
import app.pokeplan.data.RetiredBaseRecords
import app.pokeplan.data.LiveDocuments
import app.pokeplan.data.NewerSchemaException
import app.pokeplan.data.UpgradeBackup
import app.pokeplan.data.UpgradeHeldException
import java.io.File

class DatabaseStorage(private val live: LiveDocuments, private val name: String) : Storage {
    override val shareKey: Any get() = name
    override val deferred: Boolean get() = true
    override val decoded: DecodedCache? get() = if (name == "save") LiveStore.decodedSave(live) else null

    override fun load(): String? = live.read(name)

    override fun save(text: String) { saved(text) }

    override fun saved(text: String): Boolean =
        try {
            live.write(name, text, System.currentTimeMillis())
            decoded?.clear()
            LiveStore.writeFailed = false
            true
        } catch (e: android.database.sqlite.SQLiteFullException) {
            LiveStore.writeFailed = true
            false
        } catch (e: android.database.sqlite.SQLiteDiskIOException) {
            LiveStore.writeFailed = true
            false
        }
    override fun keepAside(text: String) = live.keepAside(name, text, System.currentTimeMillis())

    override fun photo(id: String): ByteArray? = if (name == "link") live.linkPhoto(id) else null

    override fun sweepPhotos(keep: Set<String>, graceMillis: Long) {
        if (name == "link") live.sweepLinkPhotos(keep, System.currentTimeMillis(), graceMillis)
    }
}

class StoreUnavailableException(message: String) : IllegalStateException(message)

object LiveStore {
    private const val TAG = "LiveStore"
    private var store: DataStore? = null
    private var gaveUp = false
    private var backupStore: LiveBackup? = null

    @Volatile var writeFailed: Boolean = false

    private var saveCache: Pair<LiveDocuments, DecodedCache>? = null

    @Synchronized
    internal fun decodedSave(live: LiveDocuments): DecodedCache =
        saveCache?.takeIf { it.first === live }?.second ?: DecodedCache().also { saveCache = live to it }

    fun backups(context: Context): LiveBackup? = backupStore ?: get(context)?.let { backupStore }

    @Synchronized
    fun get(context: Context): DataStore? {
        store?.let { return it }
        if (gaveUp) return null
        val app = context.applicationContext
        val now = System.currentTimeMillis()
        val choice = recoveryFlag(app)
        if (choice == Recovery.PENDING) return null
        val backups = LiveBackup(
            File(app.filesDir, "backups"), everyMillis = 20 * 60 * 60 * 1000L,
            sealWith = runCatching { KeystoreBackupKey.cipher() }.onFailure { Log.w(TAG, "no backup key this run: ${it.javaClass.simpleName}") }.getOrNull(),
            requireSeal = true, offsetMillis = { java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis()).toLong() },
        )
        return try {
            val s = openOrRecover(app, backups, now, choice)
            s.photoFiles = AndroidPhotoFiles(File(app.filesDir, "link-photos"))
            s.noteFiles = AndroidPhotoFiles(File(app.filesDir, "note-files"))
            s.recipeFiles = AndroidPhotoFiles(File(app.filesDir, "recipe-photos"))
            s.live.normalizer = GameStore::normalizeDocument
            s.live.phoneLayout = LauncherLayout(app)
            s.live.activate(legacy(app, choice, "save.json"), legacy(app, choice, "care.json"), now)
            File(app.filesDir, ACTIVE_FLAG).writeText("database")
            runCatching { s.live.moveCareToTables(now) }.onFailure { Log.w(TAG, "Care tables not active this run: ${it.javaClass.simpleName}") }
            runCatching { s.live.movePlanToTables(now) }.onFailure { Log.w(TAG, "Plan tables not active this run: ${it.javaClass.simpleName}") }
            useKeys(s)
            runCatching {
                legacy(app, choice, "heal.json")?.let { legacy -> if (!s.healTables.isActive() && s.live.read("heal") == null) s.live.write("heal", legacy, now) }
                s.live.moveHealToTables(now)
            }.onFailure { Log.w(TAG, "Heal tables not active this run: ${it.javaClass.simpleName}") }
            val healSealedNow = runCatching {
                val sealedNow = s.healTables.seal(now)
                if (s.healTables.needsScrub() && !s.healTables.scrub()) Log.w(TAG, "The Heal file scrub did not finish; it is tried again at the next start")
                sealedNow
            }.onFailure { Log.w(TAG, "Heal rows not sealed this run: ${it.javaClass.simpleName}") }.getOrDefault(false)
            val careSealedNow = runCatching {
                val sealedNow = s.careTables.seal(now)
                if (s.careTables.needsScrub() && !s.careTables.scrub()) Log.w(TAG, "The Care file scrub did not finish; it is tried again at the next start")
                sealedNow
            }.onFailure { Log.w(TAG, "Care rows not sealed this run: ${it.javaClass.simpleName}") }.getOrDefault(false)
            runCatching {
                legacy(app, choice, "home.json")?.let { legacy -> if (!s.baseTables.isActive() && s.live.read("home") == null) s.live.write("home", legacy, now) }
                s.live.moveBaseToTables(now)
            }.onFailure { Log.w(TAG, "Base tables not active this run: ${it.javaClass.simpleName}") }
            runCatching { RetiredBaseRecords.erase(s, backups, now) }.onFailure { Log.w(TAG, "Old Base records not removed this run: ${it.javaClass.simpleName}") }
            runCatching {
                legacy(app, choice, "link.json")?.let { legacy -> if (!s.linkTables.isActive() && s.live.read("link") == null) s.live.write("link", legacy, now) }
                s.live.moveLinkToTables(now)
            }.onFailure { Log.w(TAG, "Link tables not active this run: ${it.javaClass.simpleName}") }
            // LINK photos stored inline move to files once (a copy of the old text is kept aside first); a failure leaves the document as it was and is tried again at the next start.
            runCatching { s.live.moveLinkPhotosToFiles(now) }.onFailure { Log.w(TAG, "Link photos not moved this run: ${it.javaClass.simpleName}") }
            val linkSealedNow = runCatching {
                val sealedNow = s.linkTables.seal(now)
                if (s.linkTables.needsScrub() && !s.linkTables.scrub()) Log.w(TAG, "The Link file scrub did not finish; it is tried again at the next start")
                if (s.linkTables.isSealed()) File(app.filesDir, "link.json").delete()
                sealedNow
            }.onFailure { Log.w(TAG, "Link not sealed this run: ${it.javaClass.simpleName}") }.getOrDefault(false)
            runCatching { s.linkTables.sweepPhotoFiles(now, 24 * 60 * 60 * 1000L) }
            runCatching { s.live.moveMintToTables(now) }.onFailure { s.mintCipher = null; Log.w(TAG, "Mint tables not active this run: ${it.javaClass.simpleName}") }
            runCatching { s.live.movePokemonToTables(now) }.onFailure { Log.w(TAG, "Pokémon tables not active this run: ${it.javaClass.simpleName}") }
            if (healSealedNow || careSealedNow || linkSealedNow) runCatching { if (backups.refreshAfterSealing(s.live, now)) upgradeBackup(app).deleteClear() }.onFailure { Log.w(TAG, "backup refresh failed: ${it.javaClass.simpleName}") }
            // The daily copy is WorkManager's job (BackupWorker.runSoon at start, and its daily periodic run): taking it here
            // would put AES sealing of every document on whichever thread first opened the store, often the main one.
            backupStore = backups
            store = s
            if (choice != null) File(app.filesDir, RECOVERY_FLAG).delete()
            File(app.filesDir, UPGRADE_FLAG).delete()
            s
        } catch (e: RecoveryPending) {
            Log.w(TAG, "the database was damaged and there is no backup: waiting for the player's choice")
            null
        } catch (e: UpgradeHeldException) {
            Log.w(TAG, "the database was not upgraded, and is as it was: ${e.why}, ${e.cause?.javaClass?.simpleName}")
            held = HeldUpgrade(e.why, e.missingBytes, runCatching { backups.newestReadable() }.getOrNull())
            gaveUp = true
            null
        } catch (t: Throwable) {
            Log.e(TAG, "the database is not used this run: ${t.javaClass.simpleName}")
            gaveUp = true
            null
        }
    }

    internal fun forgetForTests() {
        // A test's "process death" comes after the writer has caught up, as it does when the app is left through onStop.
        app.pokeplan.app.storage.StoreWrites.flush()
        synchronized(this) {
            runCatching { store?.close() }
            store = null
            gaveUp = false
            held = null
            backupStore = null
            saveCache = null
            writeFailed = false
        }
    }

    fun storage(context: Context, name: String, legacyFile: String): Storage {
        val s = get(context)
        if (s != null) return DatabaseStorage(s.live, name)
        val files = context.applicationContext.filesDir
        if (File(files, ACTIVE_FLAG).exists()) return UnavailableStorage
        return FileStorage(File(files, legacyFile), deferred = true)
    }

    private const val ACTIVE_FLAG = "live.active"

    @Synchronized
    fun unavailable(context: Context): Boolean = get(context) == null && File(context.applicationContext.filesDir, ACTIVE_FLAG).exists()

    @Synchronized
    fun retry() { gaveUp = false; held = null }

    data class HeldUpgrade(val why: UpgradeHeldException.Why, val missingBytes: Long?, val backupMillis: Long?)

    enum class UpgradeChoice(val word: String) { WITHOUT_COPY("without"), LAST_BACKUP("backup") }

    private var held: HeldUpgrade? = null

    private const val UPGRADE_FLAG = "upgrade.choice"

    @Synchronized
    fun heldUpgrade(context: Context): HeldUpgrade? { get(context); return held }

    @Synchronized
    fun retryHeldUpgrade() { if (held != null) retry() }

    @Synchronized
    fun resolveUpgrade(context: Context, choice: UpgradeChoice) {
        if (held == null) return
        File(context.applicationContext.filesDir, UPGRADE_FLAG).writeText(choice.word)
        retry()
    }

    internal fun upgradeBackup(context: Context): UpgradeBackup = context.applicationContext.let { app ->
        UpgradeBackup(app.getDatabasePath(AndroidDatabase.FILE_NAME), File(app.filesDir, "before-upgrade"), AndroidDatabaseFiles)
    }

    internal fun openCopy(context: Context, file: File, live: DataStore): DataStore = AndroidDatabase.open(context, file.path).apply {
        photoFiles = live.photoFiles
        mintCipher = live.mintCipher
        healCipher = live.healCipher
        careCipher = live.careCipher
        linkCipher = live.linkCipher
        notesCipher = live.notesCipher
    }

    private fun upgradeChoice(context: Context): UpgradeChoice? =
        File(context.filesDir, UPGRADE_FLAG).takeIf { it.exists() }?.readText()?.trim()?.let { w -> UpgradeChoice.entries.firstOrNull { it.word == w } }

    private object UnavailableStorage : Storage {
        private fun fail(): Nothing = throw StoreUnavailableException("The PokéLife database could not be opened; your data is untouched. Restart the phone or free some storage.")
        override fun load(): String? = fail()
        override fun save(text: String) = fail()
        override fun keepAside(text: String) = fail()
    }

    private fun read(context: Context, file: String): String? = File(context.filesDir, file).takeIf { it.exists() }?.readText()

    private fun legacy(context: Context, choice: Recovery?, file: String): String? = if (choice == Recovery.FRESH) null else read(context, file)

    private enum class Recovery(val word: String) { PENDING("pending"), OLDER("older"), FRESH("fresh") }

    private fun recoveryFlag(context: Context): Recovery? =
        File(context.filesDir, RECOVERY_FLAG).takeIf { it.exists() }?.readText()?.trim()?.let { w -> Recovery.entries.firstOrNull { it.word == w } }

    private const val RECOVERY_FLAG = "recovery.choice"

    private class RecoveryPending : RuntimeException()

    fun recoveryPending(context: Context): Boolean { get(context); return recoveryFlag(context.applicationContext) == Recovery.PENDING }

    fun olderFilesMillis(context: Context): Long? =
        listOf("save.json", "care.json").mapNotNull { File(context.applicationContext.filesDir, it).takeIf(File::exists)?.lastModified() }.maxOrNull()

    @Synchronized
    fun resolveRecovery(context: Context, useOlder: Boolean) {
        val app = context.applicationContext
        if (recoveryFlag(app) != Recovery.PENDING) return
        File(app.filesDir, RECOVERY_FLAG).writeText((if (useOlder) Recovery.OLDER else Recovery.FRESH).word)
    }

    /** Damaged copies older than this are deleted when the store opens; the newest set always stays (owner, 12 December 2026, review question 8A). */
    const val CORRUPT_KEEP_MILLIS = 30L * 24 * 60 * 60 * 1000

    /**
     * Deletes the `.corrupt-<ms>` sets (the database and its `-wal`, `-shm`, `-journal` files moved aside together) older than
     * [CORRUPT_KEEP_MILLIS], keeping the newest set whatever its age. Returns how many files went.
     */
    internal fun pruneCorruptCopies(dir: File, now: Long): Int {
        val marker = ".corrupt-"
        val copies = dir.listFiles().orEmpty().mapNotNull { f ->
            val at = f.name.substringAfterLast(marker, "").toLongOrNull()
            if (f.name.startsWith(AndroidDatabase.FILE_NAME) && marker in f.name && at != null) f to at else null
        }
        val newest = copies.maxOfOrNull { it.second } ?: return 0
        return copies.count { (f, at) -> at != newest && now - at > CORRUPT_KEEP_MILLIS && f.delete() }
    }

    internal fun deleteCorruptCopies(dir: File): Int =
        dir.listFiles().orEmpty().count { it.name.startsWith(AndroidDatabase.FILE_NAME) && ".corrupt-" in it.name && it.delete() }

    private fun openOrRecover(context: Context, backups: LiveBackup, now: Long, choice: Recovery?): DataStore {
        context.getDatabasePath(AndroidDatabase.FILE_NAME).parentFile?.let { dir ->
            runCatching { pruneCorruptCopies(dir, now) }.onFailure { Log.w(TAG, "old damaged copies not pruned: ${it.javaClass.simpleName}") }
        }
        val asked = upgradeChoice(context)
        if (asked == UpgradeChoice.LAST_BACKUP) return openLastBackup(context, backups, now)
        val first = runCatching {
            upgradeBackup(context).open(DataStore.SCHEMA_VERSION, now, withoutCopy = asked == UpgradeChoice.WITHOUT_COPY) { AndroidDatabase.open(context) }
                .also { check(it.integrityIssues(full = false).isEmpty()) { "integrity" } }
        }
        first.getOrNull()?.let { return it }
        val error = first.exceptionOrNull()!!
        if (error is NewerSchemaException || error is UpgradeHeldException) throw error
        if (!looksCorrupt(error)) throw error
        moveAside(context, now)
        val fresh = AndroidDatabase.open(context)
        fresh.live.normalizer = GameStore::normalizeDocument
        useKeys(fresh)
        if (backups.restoreNewest(fresh.live, now)) {
            fresh.live.activate(null, null, now)
            Log.w(TAG, "the database was damaged; the newest backup was restored")
        } else if (choice == null && File(context.filesDir, ACTIVE_FLAG).exists() && listOf("save.json", "care.json").any { File(context.filesDir, it).exists() }) {
            File(context.filesDir, RECOVERY_FLAG).writeText(Recovery.PENDING.word)
            runCatching { fresh.close() }
            throw RecoveryPending()
        }
        return fresh
    }

    private fun moveAside(context: Context, now: Long) {
        val db = context.getDatabasePath(AndroidDatabase.FILE_NAME)
        for (suffix in listOf("", "-wal", "-shm", "-journal")) {
            File(db.path + suffix).takeIf { it.exists() }?.renameTo(File(db.path + suffix + ".corrupt-$now"))
        }
    }

    private fun openLastBackup(context: Context, backups: LiveBackup, now: Long): DataStore {
        val upgrade = upgradeBackup(context)
        val flag = File(context.filesDir, UPGRADE_FLAG)
        if (backups.newestReadable() == null) {
            flag.delete()
            throw UpgradeHeldException(UpgradeHeldException.Why.FAILED)
        }
        moveAside(context, now)
        val fresh = AndroidDatabase.open(context)
        try {
            fresh.live.normalizer = GameStore::normalizeDocument
            useKeys(fresh)
            check(backups.restoreNewest(fresh.live, now)) { "no backup could be opened" }
            fresh.live.activate(null, null, now)
            Log.w(TAG, "the upgrade failed; the newest backup was opened instead, as asked")
            return fresh
        } catch (t: Throwable) {
            runCatching { fresh.close() }
            flag.delete()
            upgrade.copies().firstOrNull { !it.passed }?.let(upgrade::putBack)
            throw UpgradeHeldException(UpgradeHeldException.Why.FAILED, cause = t)
        }
    }

    private fun useKeys(s: DataStore) {
        if (s.mintCipher == null) runCatching { s.mintCipher = KeystoreMintKey.cipher() }.onFailure { Log.w(TAG, "no Mint key this run: ${it.javaClass.simpleName}") }
        if (s.healCipher == null) runCatching { s.healCipher = KeystoreHealKey.cipher() }.onFailure { Log.w(TAG, "no Heal key this run: ${it.javaClass.simpleName}") }
        if (s.careCipher == null) runCatching { s.careCipher = KeystoreCareKey.cipher() }.onFailure { Log.w(TAG, "no Care key this run: ${it.javaClass.simpleName}") }
        if (s.linkCipher == null) runCatching { s.linkCipher = KeystoreLinkKey.cipher() }.onFailure { Log.w(TAG, "no Link key this run: ${it.javaClass.simpleName}") }
        if (s.notesCipher == null) runCatching { s.notesCipher = KeystoreNotesKey.cipher() }.onFailure { Log.w(TAG, "no Notes key this run: ${it.javaClass.simpleName}") }
    }

    private fun looksCorrupt(t: Throwable): Boolean = generateSequence(t) { it.cause }.any {
        it.javaClass.simpleName.contains("Corrupt") || (it.message ?: "").let { m -> "malformed" in m || "not a database" in m || m == "integrity" }
    }
}
