package app.pokeplan.data

import java.io.File
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

interface BackupFolder {
    fun names(): List<String>

    fun write(name: String, from: File): Boolean

    fun read(name: String, into: File): Boolean

    fun delete(name: String)
}

class OffPhoneBackup(
    private val folder: BackupFolder,
    private val keep: Int = KEEP,
    private val sealer: Pbkdf2Sealer = Pbkdf2Sealer(),
    private val scratch: File = File(System.getProperty("java.io.tmpdir")),
) {
    sealed interface Result {
        data class Done(val millis: Long, val leftOut: List<String> = emptyList(), val missing: Map<String, Int> = emptyMap()) : Result
        data class Failed(val why: String) : Result
    }

    data class Copy(val millis: Long, val name: String)

    fun copies(): List<Copy> = folder.names().mapNotNull(::parse).sortedByDescending { it.millis }

    fun due(nowMillis: Long, everyMillis: Long = EVERY): Boolean = copies().firstOrNull { it.millis <= nowMillis }?.let { nowMillis - it.millis >= everyMillis } ?: true

    fun run(live: LiveDocuments, devices: Map<String, RowCipher>, passphrase: String, schema: Int, nowMillis: Long): Result {
        PassphraseSealer.refusal(passphrase)?.let { return Result.Failed(it) }
        val (whole, leftOut) = try { live.snapshot(photosApart = true).let { live.withFiles(it) to live.leftOutOf(it) } } catch (e: Exception) { return Result.Failed("The data could not be read, so no copy was made.") }
        val docs = whole.documents
        val missing: Map<String, Int>
        if (docs.isEmpty()) return Result.Failed("There is nothing to copy yet.")
        val existing = folder.names().toSet()
        var stamp = nowMillis
        while (nameOf(stamp) in existing) {
            if (stamp == Long.MAX_VALUE) return Result.Failed("The folder already has a copy with that name.")
            stamp++
        }
        val name = nameOf(stamp)
        val made = File.createTempFile("offphone", ".zip", scratch)
        val back = File.createTempFile("offphone-read", ".zip", scratch)
        try {
            val written = try { BackupArchive.write(made, docs, devices, passphrase, sealer, schema, stamp, leftOut, live::linkPhoto) } catch (e: Exception) { return Result.Failed("The copy could not be made.") }
                ?: return Result.Failed("Mint, Heal, Care, Link or Notes could not be opened on this phone, so no copy was made.")
            missing = whole.missing + (if (written.missingPhotos > 0) mapOf(LiveDocuments.LINK to written.missingPhotos) else emptyMap())
            val accepted = try { folder.write(name, made) } catch (e: Exception) { false }
            if (!accepted) { runCatching { folder.delete(name) }; return Result.Failed("The folder did not accept the copy. Check that it is still there and has room.") }
            val same = try { folder.read(name, back) && back.length() == made.length() && digest(back) == digest(made) } catch (e: Exception) { false }
            if (!same || BackupArchive.check(back, schema) !is BackupArchive.Checked.Ready) {
                runCatching { folder.delete(name) }
                return Result.Failed("The copy could not be checked after it was written, so it was removed. Earlier copies are untouched.")
            }
        } finally {
            made.delete()
            back.delete()
        }
        copies().filter { it.millis <= nowMillis }.drop(keep).filterNot { leftOut.isNotEmpty() && mayHoldAny(it, leftOut, schema) }.forEach { runCatching { folder.delete(it.name) } }
        return Result.Done(stamp, leftOut, missing)
    }

    private fun mayHoldAny(copy: Copy, modules: List<String>, schema: Int): Boolean {
        val file = File.createTempFile("offphone-old", ".zip", scratch)
        return try {
            val inside = (if (read(copy, file)) BackupArchive.check(file, schema) as? BackupArchive.Checked.Ready else null)?.names
            inside == null || modules.any { it in inside }
        } finally {
            file.delete()
        }
    }

    fun read(copy: Copy, into: File): Boolean = try { folder.read(copy.name, into) } catch (e: Exception) { false }

    private fun digest(file: File): String {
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

    companion object {
        const val KEEP = 7
        const val EVERY = 20 * 60 * 60 * 1000L

        private const val PREFIX = "pokelife-backup-"
        private const val SUFFIX = ".zip"
        private const val OLD_SUFFIX = ".json"
        private val day = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC)

        fun nameOf(millis: Long): String = PREFIX + day.format(Instant.ofEpochMilli(millis)) + "-" + millis + SUFFIX

        fun parse(name: String): Copy? {
            val suffix = listOf(SUFFIX, OLD_SUFFIX).firstOrNull(name::endsWith) ?: return null
            if (!name.startsWith(PREFIX)) return null
            val millis = name.removePrefix(PREFIX).removeSuffix(suffix).substringAfterLast('-').toLongOrNull() ?: return null
            return Copy(millis, name).takeIf { nameOf(millis).removeSuffix(SUFFIX) + suffix == name }
        }
    }
}
