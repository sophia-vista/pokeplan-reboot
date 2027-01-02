package app.pokeplan.data

import java.io.File
import java.io.IOException
import kotlin.io.encoding.Base64
import kotlinx.serialization.json.Json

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
        Info(f.name.toLong(), namesOf(f), f.listFiles()?.filter { it.name.endsWith(".json") || it.name.endsWith(".photo") }?.sumOf { it.length() } ?: 0L, leftOutOf(f), missingOf(f))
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
        val separate = requireSeal && sealWith != null
        val docs = live.snapshot(linkClear = separate, photosApart = separate)
        if (docs.isEmpty()) return null
        lowStorage = !hasRoomFor(docs.values.sumOf { it.length.toLong() })
        if (lowStorage) return null
        var stamp = nowMillis
        var folder = File(dir, stamp.toString())
        while (!folder.mkdir()) {
            if (!folder.exists() || stamp == Long.MAX_VALUE) return null
            folder = File(dir, (++stamp).toString())
        }
        try {
            val missing = live.missingFiles().toMutableMap()
            for ((name, json) in docs) {
                val temp = File(folder, "$name.json.tmp")
                val text = if (separate && name == LiveDocuments.LINK) {
                    val ids = live.linkFileIds(json)
                    val saved = mutableListOf<String>()
                    for (id in ids) {
                        val bytes = live.linkPhoto(id) ?: continue
                        if (!hasRoomFor(bytes.size.toLong())) {
                            lowStorage = true
                            folder.deleteRecursively()
                            return null
                        }
                        File(folder, "${saved.size}.photo").writeText(SEALED + sealWith!!.seal("$id\n${Base64.encode(bytes)}"))
                        saved += id
                    }
                    if (saved.size < ids.size) missing[name] = ids.size - saved.size
                    if (saved.isEmpty()) json else PHOTOS + Json.encodeToString(saved.toList()) + "\n" + json
                } else json
                temp.writeText(sealWith?.let { SEALED + it.seal(text) } ?: text)
                check(temp.renameTo(File(folder, "$name.json"))) { "could not finish the backup of '$name'" }
            }
            live.leftOutOf(docs).takeIf { it.isNotEmpty() }?.let { File(folder, LEFT).writeText(it.joinToString(",")) }
            missing.takeIf { it.isNotEmpty() }?.let { gone -> File(folder, MISSING).writeText(gone.entries.joinToString(",") { "${it.key}=${it.value}" }) }
            val marker = File(folder, "$DONE.tmp")
            marker.writeText(docs.keys.sorted().joinToString(","))
            check(marker.renameTo(File(folder, DONE))) { "could not finish the backup" }
        } catch (e: Exception) {
            folder.deleteRecursively()
            throw e
        }
        if (stamp == nowMillis) prune(nowMillis)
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

    fun documentsOf(millis: Long): Map<String, String>? = open(millis)?.documents

    fun open(millis: Long): BackupArchive.Unlocked? = open(File(dir, millis.toString()))

    private fun open(folder: File): BackupArchive.Unlocked? {
        return try {
            val names = File(folder, DONE).readText().split(",")
            if (names.any { it.isBlank() || '/' in it || '\\' in it }) return null
            val docs = names.associateWith { name ->
                read(File(folder, "$name.json"))?.takeIf { it.isNotBlank() } ?: return null
            }.toMutableMap()
            val link = docs[LiveDocuments.LINK]
            if (link == null || !link.startsWith(PHOTOS)) return BackupArchive.Unlocked(docs, emptyList()) { null }
            val ids = Json.decodeFromString<List<String>>(link.removePrefix(PHOTOS).substringBefore('\n'))
            docs[LiveDocuments.LINK] = link.substringAfter('\n', "").takeIf { it.isNotBlank() } ?: return null
            val indices = ids.withIndex().associate { it.value to it.index }
            fun photo(id: String): ByteArray? {
                val index = indices[id] ?: return null
                val text = read(File(folder, "$index.photo")) ?: return null
                if (text.substringBefore('\n') != id) return null
                return Base64.decode(text.substringAfter('\n'))
            }
            if (ids.size != indices.size || ids.any { photo(it) == null }) return null
            BackupArchive.Unlocked(docs, ids, ::photo)
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun bundleOf(millis: Long, schema: Int): String? = open(millis)?.takeIf { it.photos.isEmpty() }?.let { BackupBundle.encode(it.documents, schema, millis) }

    var leftByLastRestore: List<String> = emptyList()
        private set

    fun restore(live: LiveDocuments, millis: Long, nowMillis: Long): Boolean {
        val copy = open(millis) ?: return false
        leftByLastRestore = live.restore(copy.documents, copy.photos, copy.photo, nowMillis)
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
        val copy = (past + ahead).firstNotNullOfOrNull { open(it) } ?: return false
        leftByLastRestore = live.restore(copy.documents, copy.photos, copy.photo, nowMillis)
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
        private const val PHOTOS = "PH1:"

        const val SEALED = "BK1:"

        const val MARGIN = 5L * 1024 * 1024

        fun anySealed(dir: File): Boolean =
            dir.listFiles().orEmpty().any { folder -> folder.listFiles { f -> f.name.endsWith(".json") }.orEmpty().any { f -> f.reader().use { r -> CharArray(SEALED.length).let { r.read(it) == it.size && String(it) == SEALED } } } }
    }
}
