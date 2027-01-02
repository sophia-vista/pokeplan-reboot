package app.pokeplan.data

import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

class DamagedDatabaseException(cause: Throwable? = null) : IllegalStateException("the database file is damaged", cause)

class UpgradeHeldException(val why: Why, val missingBytes: Long? = null, cause: Throwable? = null) : IllegalStateException("the database was not upgraded: $why", cause) {
    enum class Why { NO_ROOM, NO_COPY, FAILED }
}

fun interface DatabaseFiles {
    fun ask(file: File, questions: List<String>): List<String>
}

class UpgradeBackup(
    private val database: File,
    private val dir: File,
    private val files: DatabaseFiles,
    private val freeBytes: () -> Long = { generateSequence(dir) { it.parentFile }.first { it.exists() }.usableSpace },
) {
    data class Copy(val millis: Long, val from: Int, val to: Int, val sha256: String, val sealed: Boolean, val passed: Boolean, val file: File)

    sealed interface Before {
        data object NotNeeded : Before

        data object Damaged : Before

        data class Ready(val copy: Copy) : Before

        data class NoRoom(val missingBytes: Long) : Before

        data class NotMade(val cause: Throwable) : Before
    }

    fun open(target: Int, nowMillis: Long, withoutCopy: Boolean = false, opener: () -> DataStore): DataStore {
        try { finishPutBack() } catch (e: Exception) { throw stopped(e) }
        val copy = when (val before = before(target, nowMillis)) {
            Before.NotNeeded, Before.Damaged -> return opener()
            is Before.Ready -> before.copy
            is Before.NoRoom -> if (withoutCopy) return unguarded(opener) else throw UpgradeHeldException(UpgradeHeldException.Why.NO_ROOM, before.missingBytes)
            is Before.NotMade -> if (withoutCopy) return unguarded(opener) else throw UpgradeHeldException(UpgradeHeldException.Why.NO_COPY, cause = before.cause)
        }
        val store = try {
            opener().also { opened ->
                try {
                    val wrong = opened.integrityIssues(full = false)
                    check(wrong.isEmpty()) { "the upgraded database is not sound" }
                } catch (t: Throwable) {
                    runCatching { opened.close() }
                    throw t
                }
            }
        } catch (t: Throwable) {
            runCatching { undo(copy) }.onFailure(t::addSuppressed)
            throw stopped(t)
        }
        runCatching { passed(copy, nowMillis) }
        return store
    }

    private fun unguarded(opener: () -> DataStore): DataStore = try { opener() } catch (t: Throwable) { throw stopped(t) }

    private fun stopped(t: Throwable) = UpgradeHeldException(if (isFull(t)) UpgradeHeldException.Why.NO_ROOM else UpgradeHeldException.Why.FAILED, cause = t)

    fun before(target: Int, nowMillis: Long): Before = try {
        finishPutBack()
        val stored = versionOf(database)
        if (stored >= target || (stored == 0 && !unsettled())) Before.NotNeeded else {
            settle()
            val from = versionOf(database)
            when {
                from == 0 || from >= target -> Before.NotNeeded
                unsettled() -> Before.NotMade(IOException("the database still has unwritten changes"))
                else -> copyOf(from, target, nowMillis)
            }
        }
    } catch (e: DamagedDatabaseException) {
        Before.Damaged
    } catch (e: Exception) {
        if (isFull(e)) Before.NoRoom(needed(database.length())) else Before.NotMade(e)
    }

    private fun copyOf(from: Int, to: Int, nowMillis: Long): Before {
        val sum = digest(database)
        copies().firstOrNull { it.from == from && it.sha256 == sum && digest(it.file) == sum }?.let { return Before.Ready(mark(it, to)) }
        val whole = copies().map { it.file.parentFile }
        dir.listFiles().orEmpty().filter { it.isDirectory && it !in whole }.forEach { it.deleteRecursively() }
        val needed = needed(database.length())
        val free = freeBytes()
        if (free < needed) return Before.NoRoom(needed - free)
        if (files.ask(database, SOUND).any { it != "ok" }) return Before.Damaged
        val folder = File(dir, freeName(nowMillis).toString())
        try {
            if (!folder.mkdirs()) throw IOException("the folder for the copy could not be made")
            val file = File(folder, FILE)
            duplicate(database, file)
            if (digest(file) != sum) throw IOException("the copy is not the same as the database")
            val sealed = files.ask(database, listOf(SEALED_PARTS)) == listOf("${SEALED_MARKS.size}")
            val copy = Copy(folder.name.toLong(), from, to, sum, sealed, false, file)
            note(copy)
            return Before.Ready(copy)
        } catch (e: Exception) {
            folder.deleteRecursively()
            throw e
        }
    }

    private fun mark(copy: Copy, to: Int): Copy {
        File(copy.file.parentFile, PASSED).delete()
        return copy.copy(to = to, passed = false).also { if (copy.to != to) note(it) }
    }

    private fun note(copy: Copy) = write(File(copy.file.parentFile, DONE), listOf(copy.from, copy.to, copy.sha256, if (copy.sealed) "sealed" else "clear").joinToString(","))

    private fun settle() { files.ask(database, listOf("SELECT count(*) FROM sqlite_master", "PRAGMA wal_checkpoint(TRUNCATE)")) }

    private fun freeName(nowMillis: Long): Long = generateSequence(nowMillis) { it + 1 }.first { !File(dir, it.toString()).exists() }

    fun passed(copy: Copy, nowMillis: Long) {
        write(File(copy.file.parentFile, PASSED), nowMillis.toString())
        prune(nowMillis)
    }

    fun prune(nowMillis: Long) {
        val all = copies()
        val newest = all.firstOrNull { it.passed }
        all.filter { if (it.passed) it != newest else nowMillis - it.millis > KEEP_FAILED_MILLIS }.forEach { it.file.parentFile.deleteRecursively() }
    }

    fun copies(): List<Copy> = dir.listFiles().orEmpty().mapNotNull { folder ->
        val millis = folder.name.toLongOrNull() ?: return@mapNotNull null
        val done = File(folder, DONE).takeIf { it.exists() }?.readText()?.split(",")?.takeIf { it.size == 4 } ?: return@mapNotNull null
        val file = File(folder, FILE).takeIf { it.exists() } ?: return@mapNotNull null
        Copy(millis, done[0].toIntOrNull() ?: return@mapNotNull null, done[1].toIntOrNull() ?: return@mapNotNull null, done[2], done[3] == "sealed", File(folder, PASSED).exists(), file)
    }.sortedByDescending { it.millis }

    fun undo(copy: Copy) {
        val untouched = runCatching { settle(); versionOf(database) == copy.from && digest(database) == copy.sha256 }.getOrDefault(false)
        if (!untouched) putBack(copy)
    }

    fun putBack(copy: Copy) {
        if (digest(copy.file) != copy.sha256) throw IOException("the copy from before the upgrade is damaged")
        write(File(dir, PUT_BACK), copy.millis.toString())
        finishPutBack()
    }

    private fun finishPutBack() {
        val marker = File(dir, PUT_BACK)
        if (!marker.exists()) return
        val copy = marker.readText().toLongOrNull()?.let { at -> copies().firstOrNull { it.millis == at } }
        if (copy != null && digest(copy.file) == copy.sha256) {
            val fresh = File(database.path + ".putback")
            val source = try {
                duplicate(copy.file, fresh)
                if (digest(fresh) != copy.sha256) throw IOException("the copy did not read back equal")
                fresh
            } catch (e: IOException) {
                fresh.delete()
                copy.file
            }
            for (side in SIDES) File(database.path + side).let { if (it.exists() && !it.delete()) throw IOException("a leftover of the failed upgrade could not be removed") }
            Files.move(source.toPath(), database.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        }
        if (!marker.delete()) throw IOException("the database was put back, but the note about it could not be removed")
    }

    fun documents(copy: Copy, scratch: File, opener: (File) -> DataStore): Map<String, String>? {
        if (digest(copy.file) != copy.sha256) return null
        fun clear() = (listOf("") + SIDES).forEach { File(scratch.path + it).delete() }
        clear()
        return try {
            duplicate(copy.file, scratch)
            val store = opener(scratch)
            try { store.live.snapshot() } finally { store.close() }
        } finally {
            clear()
        }
    }

    fun deleteClear() = copies().filterNot { it.sealed }.forEach { it.file.parentFile.deleteRecursively() }

    fun deleteAll(): Boolean = !dir.exists() || dir.deleteRecursively()

    private fun unsettled(): Boolean = File(database.path + "-wal").length() > 0L || isHotJournal(File(database.path + "-journal"))

    private fun isHotJournal(file: File): Boolean = file.length() >= JOURNAL_MAGIC.size && DataInputStream(file.inputStream()).use { input -> ByteArray(JOURNAL_MAGIC.size).also(input::readFully) }.contentEquals(JOURNAL_MAGIC)

    private fun needed(bytes: Long): Long = bytes * 2 + LiveBackup.MARGIN

    private fun isFull(t: Throwable): Boolean = generateSequence(t) { it.cause }.any { e -> e.javaClass.simpleName.contains("Full") || e.message.orEmpty().let { "disk is full" in it || "No space left" in it || "ENOSPC" in it } }

    companion object {
        const val KEEP_FAILED_MILLIS = 30L * 24 * 60 * 60 * 1000

        private const val FILE = "pokelife.db"
        private const val DONE = "DONE"
        private const val PASSED = "PASSED"
        private const val PUT_BACK = "PUT_BACK"
        private val SOUND = listOf("PRAGMA quick_check", "PRAGMA foreign_key_check")
        private val SEALED_MARKS = listOf(HealTables.META_HEAL_SEALED, CareTables.META_CARE_SEALED_ALL, LinkTables.META_LINK_SEALED)
        private val SEALED_PARTS = "SELECT count(*) FROM app_meta WHERE key IN (${SEALED_MARKS.joinToString { "'$it'" }})"
        private const val HEADER = 100
        private const val VERSION_AT = 60
        private val SIDES = listOf("-wal", "-shm", "-journal")
        private val SQLITE = "SQLite format 3\u0000".encodeToByteArray()
        private val JOURNAL_MAGIC = intArrayOf(0xd9, 0xd5, 0x05, 0xf9, 0x20, 0xa1, 0x63, 0xd7).map { it.toByte() }.toByteArray()

        fun versionOf(file: File): Int {
            if (file.length() < HEADER) return 0
            val head = DataInputStream(file.inputStream()).use { input -> ByteArray(HEADER).also(input::readFully) }
            if (!head.copyOf(SQLITE.size).contentEquals(SQLITE)) return 0
            return (0 until 4).fold(0) { n, i -> (n shl 8) or (head[VERSION_AT + i].toInt() and 0xff) }
        }

        internal fun digest(file: File): String {
            val sha = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    sha.update(buffer, 0, n)
                }
            }
            return sha.digest().joinToString("") { "%02x".format(it) }
        }

        private fun duplicate(from: File, to: File) = to.outputStream().use { out -> from.inputStream().use { it.copyTo(out, 64 * 1024) }; out.fd.sync() }

        private fun write(file: File, text: String) {
            file.parentFile.mkdirs()
            val temp = File(file.path + ".tmp")
            temp.outputStream().use { out -> out.write(text.encodeToByteArray()); out.fd.sync() }
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        }
    }
}
