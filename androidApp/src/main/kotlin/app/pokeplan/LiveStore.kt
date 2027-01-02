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
import app.pokeplan.data.KeyMissingException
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
import app.pokeplan.data.RowCipher
import app.pokeplan.data.UpgradeBackup
import app.pokeplan.data.UpgradeHeldException
import java.io.File

class DatabaseStorage(private val live: LiveDocuments, private val name: String) : Storage {
    override val shareKey: Any get() = name
    override val deferred: Boolean get() = true
    override val decoded: DecodedCache? get() = if (name == "save") LiveStore.decodedSave(live) else null

    override fun load(): String? = live.readOrRefuse(name)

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
        var known: LiveBackup? = null
        return try {
            val backups = LiveBackup(
                File(app.filesDir, "backups"), everyMillis = 20 * 60 * 60 * 1000L,
                sealWith = runCatching { backupKey(app, now) }.onFailure { Log.w(TAG, "no backup key this run: ${it.javaClass.simpleName}") }.getOrNull(),
                requireSeal = true, offsetMillis = { java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis()).toLong() },
            )
            known = backups
            open(app, backups, now).also { backupStore = backups; store = it }
        } catch (e: RecoveryPending) {
            Log.w(TAG, "the database was damaged and no backup could be put back: waiting for the player's choice")
            gaveUp = true
            null
        } catch (e: UpgradeHeldException) {
            Log.w(TAG, "the database was not upgraded, and is as it was: ${e.why}, ${e.cause?.javaClass?.simpleName}")
            held = HeldUpgrade(e.why, e.missingBytes, runCatching { known?.newestReadable() }.getOrNull())
            gaveUp = true
            null
        } catch (t: Throwable) {
            Log.e(TAG, "the database is not used this run: ${t.javaClass.simpleName}")
            gaveUp = true
            null
        }
    }

    private fun open(app: Context, backups: LiveBackup, now: Long): DataStore {
        val recovery = SaveRecovery(app)
        val opened = openOrRecover(app, recovery, backups, now)
        var s = opened.store
        try {
            var sealedNow = fill(app, s, opened.legacy, now)
            if (opened.restore) {
                val restored = runCatching { hasEveryKey(s) && backups.restoreNewest(s.live, now) }.onFailure { Log.w(TAG, "no backup put back: ${it.javaClass.simpleName}") }.getOrDefault(false)
                if (restored) Log.w(TAG, "the database was damaged; the newest backup was restored")
                else {
                    s.close()
                    recovery.dropUnfinished()
                    if (upgradeChoice(app) == UpgradeChoice.LAST_BACKUP) {
                        upgradeBackup(app).run { copies().firstOrNull { !it.passed }?.let(::putBack) }
                        recovery.finish()
                        File(app.filesDir, UPGRADE_FLAG).delete()
                        throw UpgradeHeldException(UpgradeHeldException.Why.FAILED)
                    }
                    if (recovery.wasLive) throw RecoveryPending()
                    s = AndroidDatabase.open(app)
                    sealedNow = fill(app, s, true, now)
                }
            }
            recovery.markLive()
            runCatching { RetiredBaseRecords.erase(s, backups, now) }.onFailure { Log.w(TAG, "Old Base records not removed this run: ${it.javaClass.simpleName}") }
            runCatching { s.linkTables.sweepPhotoFiles(now, 24 * 60 * 60 * 1000L) }
            if (sealedNow) runCatching { if (backups.refreshAfterSealing(s.live, now)) upgradeBackup(app).deleteClear() }.onFailure { Log.w(TAG, "backup refresh failed: ${it.javaClass.simpleName}") }
            s.live.markInUse()
            recovery.finish()
            File(app.filesDir, UPGRADE_FLAG).delete()
            runCatching { removeOldFiles(s, backups, recovery) }.onFailure { Log.w(TAG, "old files not removed this run: ${it.javaClass.simpleName}") }
            // The daily copy is WorkManager's job (BackupWorker.runSoon at start, and its daily periodic run): taking it here
            // would put AES sealing of every document on whichever thread first opened the store, often the main one.
            return s
        } catch (t: Throwable) {
            runCatching { s.close() }
            throw t
        }
    }

    private fun fill(app: Context, s: DataStore, useLegacy: Boolean, now: Long): Boolean {
        fun legacy(file: String): String? = if (useLegacy) read(app, file) else null
        s.photoFiles = AndroidPhotoFiles(File(app.filesDir, "link-photos"))
        s.noteFiles = AndroidPhotoFiles(File(app.filesDir, "note-files"))
        s.recipeFiles = AndroidPhotoFiles(File(app.filesDir, "recipe-photos"))
        s.live.normalizer = GameStore::normalizeDocument
        s.live.phoneLayout = LauncherLayout(app)
        s.newKey = { name -> runCatching { keyFor(name, create = true) }.onFailure { Log.w(TAG, "no new key for $name: ${it.javaClass.simpleName}") }.getOrNull() }
        useKeys(s)
        s.live.activate(legacy("save.json"), null, now)
        if (s.careCipher != null) runCatching {
            legacy("care.json")?.let { legacy -> if (!s.careTables.isActive() && s.live.read("care") == null) s.live.write("care", legacy, now) }
            s.live.moveCareToTables(now)
        }.onFailure { Log.w(TAG, "Care tables not active this run: ${it.javaClass.simpleName}") }
        runCatching { s.live.movePlanToTables(now) }.onFailure { Log.w(TAG, "Plan tables not active this run: ${it.javaClass.simpleName}") }
        if (s.healCipher != null) runCatching {
            legacy("heal.json")?.let { legacy -> if (!s.healTables.isActive() && s.live.read("heal") == null) s.live.write("heal", legacy, now) }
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
            legacy("home.json")?.let { legacy -> if (!s.baseTables.isActive() && s.live.read("home") == null) s.live.write("home", legacy, now) }
            s.live.moveBaseToTables(now)
        }.onFailure { Log.w(TAG, "Base tables not active this run: ${it.javaClass.simpleName}") }
        if (s.linkCipher != null) runCatching {
            legacy("link.json")?.let { legacy -> if (!s.linkTables.isActive() && s.live.read("link") == null) s.live.write("link", legacy, now) }
            s.live.moveLinkToTables(now)
        }.onFailure { Log.w(TAG, "Link tables not active this run: ${it.javaClass.simpleName}") }
        // LINK photos stored inline move to files once (a copy of the old text is kept aside first); a failure leaves the document as it was and is tried again at the next start.
        if (s.linkCipher != null) runCatching { s.live.moveLinkPhotosToFiles(now) }.onFailure { Log.w(TAG, "Link photos not moved this run: ${it.javaClass.simpleName}") }
        val linkSealedNow = runCatching {
            val sealedNow = s.linkTables.seal(now)
            if (s.linkTables.needsScrub() && !s.linkTables.scrub()) Log.w(TAG, "The Link file scrub did not finish; it is tried again at the next start")
            sealedNow
        }.onFailure { Log.w(TAG, "Link not sealed this run: ${it.javaClass.simpleName}") }.getOrDefault(false)
        runCatching { s.live.moveMintToTables(now) }.onFailure { s.mintCipher = null; Log.w(TAG, "Mint tables not active this run: ${it.javaClass.simpleName}") }
        runCatching { s.live.movePokemonToTables(now) }.onFailure { Log.w(TAG, "Pokémon tables not active this run: ${it.javaClass.simpleName}") }
        return healSealedNow || careSealedNow || linkSealedNow
    }

    private fun removeOldFiles(s: DataStore, backups: LiveBackup, recovery: SaveRecovery) {
        if (s.linkTables.isSealed()) recovery.removeOldFile("link.json")
        if (recovery.hasOldFile("heal.json") && s.healTables.isSealed() && backups.holds(LiveDocuments.HEAL)) recovery.removeOldFile("heal.json")
        if (recovery.hasOldFile("home.json") && s.baseTables.isActive() && backups.holds(LiveDocuments.BASE)) recovery.removeOldFile("home.json")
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
        val app = context.applicationContext
        if (SaveRecovery(app).run { wasLive || step() != null }) return UnavailableStorage
        return FileStorage(File(app.filesDir, legacyFile), deferred = true)
    }

    fun mintKey(context: Context): RowCipher = try {
        KeystoreMintKey.cipher()
    } catch (e: KeyMissingException) {
        get(context)?.mintCipher ?: throw e
    }

    @Synchronized
    fun unavailable(context: Context): Boolean = get(context) == null && SaveRecovery(context.applicationContext).wasLive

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

    private class RecoveryPending : RuntimeException()

    fun recoveryPending(context: Context): Boolean { get(context); return SaveRecovery(context.applicationContext).step() == SaveRecovery.Step.PENDING }

    fun olderFilesMillis(context: Context): Long? = SaveRecovery(context.applicationContext).olderMillis()

    @Synchronized
    fun resolveRecovery(context: Context, useOlder: Boolean) {
        val recovery = SaveRecovery(context.applicationContext)
        if (recovery.step() != SaveRecovery.Step.PENDING) return
        recovery.set(if (useOlder) SaveRecovery.Step.OLDER else SaveRecovery.Step.FRESH)
        gaveUp = false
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

    private class Opened(val store: DataStore, val legacy: Boolean, val restore: Boolean)

    private fun openOrRecover(context: Context, recovery: SaveRecovery, backups: LiveBackup, now: Long): Opened {
        context.getDatabasePath(AndroidDatabase.FILE_NAME).parentFile?.let { dir ->
            runCatching { pruneCorruptCopies(dir, now) }.onFailure { Log.w(TAG, "old damaged copies not pruned: ${it.javaClass.simpleName}") }
        }
        val asked = upgradeChoice(context)
        val guarded = { upgradeBackup(context).open(DataStore.SCHEMA_VERSION, now, withoutCopy = asked == UpgradeChoice.WITHOUT_COPY) { AndroidDatabase.open(context) } }
        val step = recovery.step()
        if (step != null && step != SaveRecovery.Step.MOVING) {
            if (recovery.databaseExists) {
                runCatching(guarded).onFailure { if (it is UpgradeHeldException) throw it }.getOrNull()?.let { s ->
                    if (runCatching { s.live.isInUse() }.getOrDefault(false)) return Opened(s, legacy = false, restore = false)
                    s.close()
                }
                recovery.dropUnfinished()
            }
            if (step == SaveRecovery.Step.FRESH) recovery.keepOldFiles()
            return Opened(AndroidDatabase.open(context), legacy = step == SaveRecovery.Step.OLDER, restore = step == SaveRecovery.Step.PENDING)
        }
        val gone = !recovery.databaseExists && (recovery.wasLive || step == SaveRecovery.Step.MOVING)
        if (!gone && asked == UpgradeChoice.LAST_BACKUP) {
            if (backups.newestReadable() == null) {
                File(context.filesDir, UPGRADE_FLAG).delete()
                throw UpgradeHeldException(UpgradeHeldException.Why.FAILED)
            }
        } else if (!gone) {
            val first = runCatching { guarded().also { s -> if (s.integrityIssues(full = false).isNotEmpty()) { s.close(); error("integrity") } } }
            first.getOrNull()?.let { return Opened(it, legacy = !recovery.oldFilesKept, restore = false) }
            val error = first.exceptionOrNull()!!
            if (error is NewerSchemaException || error is UpgradeHeldException) throw error
            if (!looksCorrupt(error)) throw error
        }
        recovery.moveDamagedAside(now)
        return Opened(AndroidDatabase.open(context), legacy = false, restore = true)
    }

    private fun backupKey(context: Context, now: Long): RowCipher {
        val missing = File(context.filesDir, SaveRecovery.KEY_MISSING)
        return try {
            KeystoreBackupKey.cipher().also { missing.delete() }
        } catch (e: KeyMissingException) {
            if (!LiveBackup.anySealed(File(context.filesDir, "backups"))) return KeystoreBackupKey.cipher(create = true)
            val since = missing.takeIf { it.exists() }?.readText()?.toLongOrNull()?.takeIf { it <= now }
            if (since == null) missing.writeText(now.toString())
            if (since == null || now - since < LiveBackup.DAY) throw e
            KeystoreBackupKey.cipher(create = true).also { missing.delete() }
        }
    }

    private fun keyFor(name: String, create: Boolean): RowCipher = when (name) {
        LiveDocuments.MINT -> KeystoreMintKey.cipher(create)
        LiveDocuments.HEAL -> KeystoreHealKey.cipher(create)
        LiveDocuments.CARE -> KeystoreCareKey.cipher(create)
        LiveDocuments.LINK -> KeystoreLinkKey.cipher(create)
        else -> KeystoreNotesKey.cipher(create)
    }

    private fun hasEveryKey(s: DataStore): Boolean = listOf(s.mintCipher, s.healCipher, s.careCipher, s.linkCipher, s.notesCipher).none { it == null }

    private fun useKeys(s: DataStore) {
        fun held(name: String) = s.live.holdsSealed(name) || (name == LiveDocuments.NOTES && s.live.holdsSealed(LiveDocuments.PLACES))
        fun key(name: String): RowCipher? = runCatching {
            try { keyFor(name, create = false) } catch (e: KeyMissingException) { if (held(name)) throw e; keyFor(name, create = true) }
        }.onFailure { Log.w(TAG, "no key for $name this run: ${it.javaClass.simpleName}") }.getOrNull()
        if (s.mintCipher == null) s.mintCipher = key(LiveDocuments.MINT)
        if (s.healCipher == null) s.healCipher = key(LiveDocuments.HEAL)
        if (s.careCipher == null) s.careCipher = key(LiveDocuments.CARE)
        if (s.linkCipher == null) s.linkCipher = key(LiveDocuments.LINK)
        if (s.notesCipher == null) s.notesCipher = key(LiveDocuments.NOTES)
    }

    private fun looksCorrupt(t: Throwable): Boolean = generateSequence(t) { it.cause }.any {
        it.javaClass.simpleName.contains("Corrupt") || (it.message ?: "").let { m -> "malformed" in m || "not a database" in m || m == "integrity" }
    }
}
