package app.pokeplan.data

import java.io.File
import java.io.IOException

class LiveBackup(
    private val dir: File,
    private val keep: Int? = null,
    private val everyMillis: Long = DAY,
    private val sealWith: RowCipher? = null,
    private val requireSeal: Boolean = false,
    private val offsetMillis: () -> Long = { 0L },
) {
    fun takeIfDue(live: LiveDocuments, nowMillis: Long): File? {
        val last = complete().map { it.name.toLong() }.filter { it <= nowMillis }.maxOrNull()
        if (last != null && nowMillis - last < everyMillis) return null
        return take(live, nowMillis)
    }

    data class Info(val millis: Long, val documents: List<String>, val bytes: Long, val leftOut: List<String> = emptyList(), val missing: Map<String, Int> = emptyMap())

    fun list(): List<Info> = complete().sortedByDescending { it.name.toLong() }.map { f ->
        Info(f.name.toLong(), namesOf(f), f.listFiles()?.filter { it.name.endsWith(".json") }?.sumOf { it.length() } ?: 0L, leftOutOf(f), missingOf(f))
    }

    private fun namesOf(folder: File): List<String> = File(folder, DONE).readText().split(",").filter { it.isNotEmpty() }

    fun holds(name: String): Boolean = complete().any { f -> name in namesOf(f) && runCatching { read(File(f, "$name.json")) }.getOrNull() != null }

    private fun leftOutOf(folder: File): List<String> = File(folder, LEFT).takeIf { it.exists() }?.readText()?.split(",")?.filter { it.isNotEmpty() }.orEmpty()

    private fun missingOf(folder: File): Map<String, Int> = File(folder, MISSING).takeIf { it.exists() }?.readText().orEmpty().split(",")
        .mapNotNull { part -> part.substringAfter('=', "").toIntOrNull()?.let { part.substringBefore('=') to it } }.toMap()

    fun hasRoomFor(bytes: Long): Boolean {
        dir.mkdirs()
        return dir.usableSpace >= bytes * 2 + MARGIN
    }

    @Volatile var lowStorage: Boolean = false
        private set

    val keyMissing: Boolean get() = requireSeal && sealWith == null

    fun take(live: LiveDocuments, nowMillis: Long): File? {
        if (keyMissing) return null
        val docs = live.snapshot(linkClear = requireSeal && sealWith != null)
        if (docs.isEmpty()) return null
        lowStorage = !hasRoomFor(docs.values.sumOf { it.length.toLong() })
        if (lowStorage) return null
        val folder = File(dir, nowMillis.toString())
        folder.mkdirs()
        try {
            for ((name, json) in docs) {
                val temp = File(folder, "$name.json.tmp")
                temp.writeText(sealWith?.let { SEALED + it.seal(json) } ?: json)
                check(temp.renameTo(File(folder, "$name.json"))) { "could not finish the backup of '$name'" }
            }
            live.leftOutOf(docs).takeIf { it.isNotEmpty() }?.let { File(folder, LEFT).writeText(it.joinToString(",")) }
            live.missingFiles().takeIf { it.isNotEmpty() }?.let { gone -> File(folder, MISSING).writeText(gone.entries.joinToString(",") { "${it.key}=${it.value}" }) }
            val marker = File(folder, "$DONE.tmp")
            marker.writeText(docs.keys.sorted().joinToString(","))
            check(marker.renameTo(File(folder, DONE))) { "could not finish the backup" }
        } catch (e: Exception) {
            folder.deleteRecursively()
            throw e
        }
        prune(nowMillis)
        return folder
    }

    fun prune(nowMillis: Long) {
        val all = complete().associateBy { it.name.toLong() }.filterKeys { it <= nowMillis }
        val newestFirst = all.keys.sortedDescending()
        val locked = newestFirst.firstOrNull { it <= nowMillis }?.let { leftOutOf(all.getValue(it)) }.orEmpty()
        val lastHolding = locked.mapNotNull { name -> newestFirst.firstOrNull { name in namesOf(all.getValue(it)) } }
        val stay = (if (keep != null) newestFirst.take(keep).toSet() else BackupRetention.keep(all.keys, offsetMillis())) + lastHolding
        all.filterKeys { it !in stay }.values.forEach { it.deleteRecursively() }
        // A folder with no DONE is a take that never finished (a crash); an hour leaves room for one still under way.
        dir.listFiles { f -> f.isDirectory && !File(f, DONE).exists() && (f.name.toLongOrNull() ?: Long.MAX_VALUE) < nowMillis - HOUR }?.forEach { it.deleteRecursively() }
    }

    private fun read(file: File): String? {
        val text = file.readText()
        if (!text.startsWith(SEALED)) return text
        return sealWith?.open(text.removePrefix(SEALED))
    }

    fun documentsOf(millis: Long): Map<String, String>? = documentsOf(File(dir, millis.toString()))

    private fun documentsOf(folder: File): Map<String, String>? {
        return try {
            val names = File(folder, DONE).readText().split(",")
            if (names.any { it.isBlank() || '/' in it || '\\' in it }) return null
            names.associateWith { name ->
                read(File(folder, "$name.json"))?.takeIf { it.isNotBlank() } ?: return null
            }
        } catch (_: IOException) {
            null
        }
    }

    fun bundleOf(millis: Long, schema: Int): String? = documentsOf(millis)?.let { BackupBundle.encode(it, schema, millis) }

    var leftByLastRestore: List<String> = emptyList()
        private set

    fun restore(live: LiveDocuments, millis: Long, nowMillis: Long): Boolean {
        val docs = documentsOf(millis) ?: return false
        leftByLastRestore = live.replaceAll(docs, nowMillis)
        return true
    }

    fun refreshAfterSealing(live: LiveDocuments, nowMillis: Long): Boolean {
        val fresh = take(live, nowMillis) ?: return false
        if (leftOutOf(fresh).isNotEmpty()) return false
        for (f in complete()) {
            if (f == fresh) continue
            val inClear = listOf("heal.json", "care.json").any { name -> File(f, name).let { it.exists() && read(it)?.let { text -> !RowCipher.isSealed(text) } == true } }
            val linkInClear = File(f, "link.json").let { it.exists() && it.readText().let { text -> !text.startsWith(SEALED) && !RowCipher.isSealed(text) } }
            if (inClear || linkInClear) f.deleteRecursively()
        }
        return true
    }

    fun deleteAll(): Int = (dir.listFiles()?.toList() ?: emptyList()).count { it.deleteRecursively() }

    fun newest(): File? = complete().maxByOrNull { it.name.toLong() }

    fun newestReadable(): Long? = complete().map { it.name.toLong() }.sortedDescending().firstOrNull { documentsOf(it) != null }

    fun restoreNewest(live: LiveDocuments, nowMillis: Long): Boolean {
        val (past, ahead) = complete().sortedByDescending { it.name.toLong() }.partition { it.name.toLong() <= nowMillis }
        val docs = (past + ahead).firstNotNullOfOrNull { documentsOf(it) } ?: return false
        live.replaceAll(docs, nowMillis)
        return true
    }

    private fun complete(): List<File> =
        dir.listFiles { f -> f.isDirectory && f.name.toLongOrNull() != null && File(f, DONE).exists() }?.toList() ?: emptyList()

    companion object {
        const val DAY = 24 * 60 * 60 * 1000L
        private const val HOUR = 60 * 60 * 1000L
        private const val DONE = "DONE"
        private const val LEFT = "LEFT"
        private const val MISSING = "MISSING"

        const val SEALED = "BK1:"

        const val MARGIN = 5L * 1024 * 1024

        fun anySealed(dir: File): Boolean =
            dir.listFiles().orEmpty().any { folder -> folder.listFiles { f -> f.name.endsWith(".json") }.orEmpty().any { f -> f.reader().use { r -> CharArray(SEALED.length).let { r.read(it) == it.size && String(it) == SEALED } } } }
    }
}
