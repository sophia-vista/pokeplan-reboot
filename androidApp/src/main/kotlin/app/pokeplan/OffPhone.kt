package app.pokeplan

import android.content.Context
import app.pokeplan.app.platform.CopyAge
import app.pokeplan.app.storage.StoreWrites
import app.pokeplan.reminders.CopyAgeNotice
import android.net.Uri
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.pokeplan.data.BackupFolder
import app.pokeplan.data.DataStore
import app.pokeplan.data.KeystoreOffPhoneKey
import app.pokeplan.data.LiveDocuments
import app.pokeplan.data.OffPhoneBackup
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

object OffPhone {
    private const val TAG = "OffPhone"
    private const val PREFS = "offphone"
    private const val TREE = "tree"
    private const val PASS = "pass"
    private const val LAST_OK = "last_ok"
    private const val PROBLEM = "problem"
    private const val NOTICED = "noticed"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun treeOf(context: Context): Uri? = prefs(context).getString(TREE, null)?.let(Uri::parse)

    fun isSetUp(context: Context): Boolean = treeOf(context) != null && prefs(context).contains(PASS)

    data class Status(val folderName: String, val lastMillis: Long?, val problem: String?)

    fun status(context: Context): Status? {
        val tree = treeOf(context)?.takeIf { isSetUp(context) } ?: return null
        val p = prefs(context)
        val usable = hasPermission(context, tree)
        return Status(
            SafBackupFolder.nameOf(context, tree) ?: "the folder", p.getLong(LAST_OK, 0L).takeIf { it > 0 },
            if (!usable) "The folder is not available any more. Choose it again." else p.getString(PROBLEM, null),
        )
    }

    private fun hasPermission(context: Context, tree: Uri): Boolean =
        context.contentResolver.persistedUriPermissions.any { it.uri == tree && it.isReadPermission && it.isWritePermission }

    fun configure(context: Context, tree: Uri, passphrase: String): Boolean {
        val sealed = runCatching { KeystoreOffPhoneKey.cipher(create = true).seal(passphrase) }.onFailure { Log.w(TAG, "no key to keep the passphrase: ${it.javaClass.simpleName}") }.getOrNull() ?: return false
        prefs(context).edit().putString(TREE, tree.toString()).putString(PASS, sealed).remove(LAST_OK).remove(PROBLEM).remove(NOTICED).apply()
        return true
    }

    /** Sets the copies up in [tree], chosen just now. The previous folder is let go only once the new one is kept; if it is not, the new one is let go instead. */
    fun choose(context: Context, tree: Uri, passphrase: String, release: (Uri) -> Unit = { releaseTree(context, it) }): String {
        val previous = treeOf(context)
        if (!configure(context, tree, passphrase)) {
            if (tree != previous) release(tree)
            return "This phone could not keep the passphrase safely, so the copies were not set up."
        }
        if (previous != null && previous != tree) release(previous)
        return run(context, force = true)
    }

    private fun releaseTree(context: Context, tree: Uri) {
        runCatching { context.contentResolver.releasePersistableUriPermission(tree, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
    }

    fun forget(context: Context) {
        val tree = treeOf(context)
        prefs(context).edit().clear().apply()
        CopyAgeNotice.clear(context)
        if (tree != null) releaseTree(context, tree)
    }

    private fun passphrase(context: Context): String? =
        prefs(context).getString(PASS, null)?.let { sealed -> runCatching { KeystoreOffPhoneKey.cipher().open(sealed) }.getOrNull() }

    fun newestCopy(context: Context, into: File, folder: BackupFolder? = null): String? {
        val f = folder ?: treeOf(context)?.takeIf { hasPermission(context, it) }?.let { SafBackupFolder(context, it) } ?: return "The folder is not available. Choose it again."
        val b = OffPhoneBackup(f)
        val copy = runCatching { b.copies().firstOrNull() }.getOrNull() ?: return "There is no copy in the folder yet."
        return if (b.read(copy, into)) null else "The newest copy could not be read."
    }

    @Synchronized
    fun run(context: Context, force: Boolean, now: Long = System.currentTimeMillis(), folder: BackupFolder? = null): String {
        val p = prefs(context)
        val tree = treeOf(context)
        if (tree == null || !p.contains(PASS)) return "Backup off the phone is not set up."
        val target = folder ?: if (hasPermission(context, tree)) SafBackupFolder(context, tree) else return problem(p, "The folder is not available any more. Choose it again.")
        val pass = passphrase(context) ?: return problem(p, "The passphrase could not be read on this phone. Set the backup up again.")
        val store = LiveStore.get(context) ?: return problem(p, "The data could not be opened, so no copy was made.")
        val devices = listOfNotNull(store.mintCipher?.let { LiveDocuments.MINT to it }, store.healCipher?.let { LiveDocuments.HEAL to it }, store.careCipher?.let { LiveDocuments.CARE to it }, store.linkCipher?.let { LiveDocuments.LINK to it }, store.notesCipher?.let { LiveDocuments.NOTES to it }, store.notesCipher?.let { LiveDocuments.PLACES to it }).toMap()
        return try {
            val backup = OffPhoneBackup(target, scratch = context.cacheDir)
            if (!force && !backup.due(now)) return "A recent copy is already there."
            // A copy taken while earlier edits are still queued would miss them.
            if (!StoreWrites.flush()) return problem(p, "The copy could not be made. It will be tried again.")
            when (val r = backup.run(store.live, devices, pass, DataStore.SCHEMA_VERSION, now)) {
                is OffPhoneBackup.Result.Done -> {
                    val without = BackupNotes.without(r.leftOut, r.missing)
                    CopyAgeNotice.clear(context)
                    p.edit().putLong(LAST_OK, r.millis).apply { if (without.isEmpty()) remove(PROBLEM) else putString(PROBLEM, "The last copy is$without.") }.apply()
                    "Copied to the folder" + (if (without.isEmpty()) "." else ",$without.")
                }
                is OffPhoneBackup.Result.Failed -> problem(p, r.why)
            }
        } catch (e: Exception) {
            Log.w(TAG, "copy failed: ${e.javaClass.simpleName}")
            problem(p, "The copy could not be made. It will be tried again.")
        }
    }

    private fun problem(p: android.content.SharedPreferences, why: String): String { p.edit().putString(PROBLEM, why).apply(); return why }

    class Worker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            if (!isSetUp(applicationContext)) return Result.success()
            // A folder that is gone or a passphrase that cannot be read will not mend by retrying; the card says so. Only a store that is not open yet is retried.
            if (LiveStore.get(applicationContext) == null) return if (runAttemptCount >= 2) Result.failure() else Result.retry()
            return withContext(Dispatchers.IO) {
                run(applicationContext, force = false)
                Result.success()
            }
        }
    }

    fun noticeIfOld(context: Context, now: Long = System.currentTimeMillis(), show: (Int) -> Boolean = { CopyAgeNotice.show(context, it) }) {
        if (!isSetUp(context)) return
        val p = prefs(context)
        fun at(key: String) = p.getLong(key, 0L).takeIf { it > 0 }
        val last = at(LAST_OK) ?: return
        if (CopyAge.noticeDue(last, at(NOTICED), now) && show(CopyAge.days(last, now))) p.edit().putLong(NOTICED, now).apply()
    }

    class AgeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result { noticeIfOld(applicationContext); return Result.success() }
    }

    fun watchAge(context: Context) {
        val work = WorkManager.getInstance(context.applicationContext)
        if (isSetUp(context)) work.enqueueUniquePeriodicWork(AGE_WORK, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<AgeWorker>(1, TimeUnit.DAYS).setInitialDelay(1, TimeUnit.HOURS).build())
        else work.cancelUniqueWork(AGE_WORK)
    }

    private const val AGE_WORK = "offphone-age"
    private const val WORK = "offphone-backup"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<Worker>(1, TimeUnit.DAYS).setConstraints(Constraints.Builder().setRequiresStorageNotLow(true).setRequiresBatteryNotLow(true).build()).build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }
}
