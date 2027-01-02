package app.pokeplan

import android.content.Context
import app.pokeplan.data.AndroidDatabase
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal class SaveRecovery(context: Context) {
    enum class Step(val word: String) { MOVING("moving"), PENDING("pending"), OLDER("older"), FRESH("fresh") }

    private val files: File = context.filesDir
    private val database: File = context.getDatabasePath(AndroidDatabase.FILE_NAME)
    private val flag = File(files, FLAG)
    private val live = File(files, LIVE)
    private val keepOld = File(files, KEEP_OLD)

    val wasLive: Boolean get() = live.exists()

    val databaseExists: Boolean get() = database.exists()

    fun markLive() { if (!live.exists()) live.writeText("database") }

    fun step(): Step? = flag.takeIf { it.exists() }?.readText()?.trim()?.let { w -> Step.entries.firstOrNull { it.word == w } }

    fun set(step: Step) {
        val temp = File(files, "$FLAG.tmp")
        temp.outputStream().use { out -> out.write(step.word.encodeToByteArray()); out.fd.sync() }
        Files.move(temp.toPath(), flag.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }

    fun finish() { if (flag.exists() && !flag.delete()) throw IOException("the recovery step could not be cleared") }

    fun moveDamagedAside(nowMillis: Long) {
        set(Step.MOVING)
        for (part in parts()) {
            if (part.exists() && !part.renameTo(File("${part.path}.corrupt-$nowMillis"))) throw IOException("the damaged database could not be moved aside")
        }
        set(Step.PENDING)
    }

    fun dropUnfinished() {
        for (part in parts()) if (part.exists() && !part.delete()) throw IOException("an unfinished database could not be removed")
    }

    val oldFilesKept: Boolean get() = keepOld.exists()

    fun keepOldFiles() {
        keepOld.writeText("kept")
        for (name in FILE_FOLDERS) {
            val kept = File(files, "$name.kept")
            if (!kept.exists() && File(files, name).exists() && !File(files, name).renameTo(kept)) throw IOException("the old files could not be kept")
        }
    }

    fun olderMillis(): Long? = SAVES.map { File(files, it) }.filter { it.exists() }.maxOfOrNull { it.lastModified() }

    fun hasOldFile(name: String): Boolean = copiesOf(name).any { it.exists() }

    fun removeOldFile(name: String) { if (!oldFilesKept) copiesOf(name).forEach { it.delete() } }

    fun eraseOldFiles() {
        for (name in SAVES + OLD_MODULES) copiesOf(name).forEach { it.delete() }
        files.listFiles { f -> f.isFile && (SAVES + OLD_MODULES).any { f.name.startsWith("$it.unreadable-") } }.orEmpty().forEach { it.delete() }
        for (name in listOf(KEEP_OLD, KEY_MISSING)) File(files, name).delete()
        for (name in FILE_FOLDERS) File(files, "$name.kept").deleteRecursively()
    }

    private fun parts(): List<File> = listOf("", "-wal", "-shm", "-journal").map { File(database.path + it) }

    private fun copiesOf(name: String): List<File> = listOf(name, "$name.bak", "$name.tmp", "$name.bak.tmp").map { File(files, it) }

    companion object {
        private const val FLAG = "recovery.choice"
        private const val LIVE = "live.active"
        const val KEY_MISSING = "backup.key.missing"
        private const val KEEP_OLD = "old.files.kept"
        private val FILE_FOLDERS = listOf("link-photos", "note-files", "recipe-photos")
        private val SAVES = listOf("save.json", "care.json")
        private val OLD_MODULES = listOf("heal.json", "home.json", "link.json", "integrations.json")
    }
}
