package app.pokeplan.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

object BackupArchive {
    const val VERSION = 3
    private const val ALL_SEALED_SINCE = 3

    private const val MANIFEST = "manifest.json"
    private const val DOCUMENT = "doc/"
    private const val PHOTO = "photo/"
    private const val MANIFEST_MAX = 4 * 1024 * 1024
    private const val ENTRY_MAX = 64 * 1024 * 1024
    private const val NEWER = "That backup was made by a newer PokéLife. Update the app and try again."
    private const val DAMAGED = "That backup is damaged."

    private val json = Json { prettyPrint = false }
    private val photoId = Regex("[A-Za-z0-9_-]{1,100}")

    sealed interface Checked {
        data class Ready(val names: List<String>, val createdAtMillis: Long, val needsPassphrase: Boolean, val leftOut: List<String>) : Checked

        data class Refused(val reason: String) : Checked
    }

    class Unlocked(val documents: Map<String, String>, val photos: List<String>, val photo: (String) -> ByteArray?)

    class Written(val missingPhotos: Int)

    fun isArchive(file: File): Boolean = file.inputStream().use { it.read() == 'P'.code && it.read() == 'K'.code }

    private fun locked(version: Int, name: String): Boolean = version >= ALL_SEALED_SINCE || name in BackupBundle.SEALED

    private fun InputStream.upTo(limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (out.size() < limit) {
            val n = read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (n < 0) break
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    fun write(
        file: File,
        documents: Map<String, String>,
        devices: Map<String, RowCipher>,
        passphrase: String,
        sealer: Pbkdf2Sealer,
        schema: Int,
        createdAtMillis: Long,
        leftOut: List<String> = emptyList(),
        photo: (String) -> ByteArray? = { null },
    ): Written? {
        require(PassphraseSealer.refusal(passphrase) == null) { "the passphrase is too short" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val key = sealer.keyed(passphrase, salt, sealer.iterations)
        val sums = sortedMapOf<String, String>()
        var missing = 0
        ZipOutputStream(file.outputStream().buffered()).use { zip ->
            fun entry(path: String, bytes: ByteArray) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(bytes)
                zip.closeEntry()
                sums[path] = Sha256.hex(bytes)
            }
            for ((name, stored) in documents.filterKeys { it in BackupBundle.KNOWN }.toSortedMap()) {
                var plain = when {
                    RowCipher.isSealed(stored) -> devices[name]?.open(stored) ?: return null
                    PassphraseSealer.isSealed(stored) -> return null
                    else -> stored
                }
                if (name == LiveDocuments.LINK) plain = apart(plain, photo, { missing++ }) { id, bytes -> entry(PHOTO + id, key.seal(bytes, PHOTO + id)) }
                entry(DOCUMENT + name, key.seal(plain.encodeToByteArray(), DOCUMENT + name))
            }
            val manifest = buildJsonObject {
                put("format", BackupBundle.FORMAT); put("version", VERSION); put("schema", schema); put("createdAtMillis", createdAtMillis)
                put("salt", Base64.getEncoder().encodeToString(salt)); put("iterations", sealer.iterations)
                put("leftOut", JsonArray(leftOut.map { JsonPrimitive(it) }))
                put("entries", buildJsonObject { for ((path, sum) in sums) put(path, sum) })
            }
            zip.putNextEntry(ZipEntry(MANIFEST))
            zip.write(json.encodeToString(JsonObject.serializer(), manifest).encodeToByteArray())
            zip.closeEntry()
        }
        return Written(missing)
    }

    private fun apart(document: String, photo: (String) -> ByteArray?, gone: () -> Unit, keep: (String, ByteArray) -> Unit): String {
        val doc = json.parseToJsonElement(document) as? JsonObject ?: return document
        val array = doc["photos"] as? JsonArray ?: return document
        val written = mutableSetOf<String>()
        val slimmed = array.map { element ->
            val o = element as? JsonObject ?: return@map element
            val id = (o["id"] as? JsonPrimitive)?.contentOrNull?.takeIf(photoId::matches) ?: return@map element
            val inline = (o["data"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val bytes = if (inline.isEmpty()) photo(id) else runCatching { Base64.getDecoder().decode(inline) }.getOrNull()
            if (bytes == null) {
                if (written.add(id)) gone()
                return@map element
            }
            if (written.add(id)) keep(id, bytes)
            JsonObject(o + ("data" to JsonPrimitive("")))
        }
        return json.encodeToString(JsonObject.serializer(), JsonObject(doc + ("photos" to JsonArray(slimmed))))
    }

    private class Manifest(val version: Int, val schema: Int, val createdAtMillis: Long, val salt: ByteArray, val iterations: Int, val leftOut: List<String>, val entries: Map<String, String>) {
        val names: List<String> get() = entries.keys.filter { it.startsWith(DOCUMENT) }.map { it.removePrefix(DOCUMENT) }.sorted()
        val sealed: Boolean get() = names.any { locked(version, it) }
        val photos: List<String> get() = entries.keys.filter { it.startsWith(PHOTO) }.map { it.removePrefix(PHOTO) }.sorted()
    }

    private fun bytesOf(zip: ZipFile, path: String, limit: Int): ByteArray? {
        val entry = zip.getEntry(path) ?: return null
        val bytes = zip.getInputStream(entry).use { it.upTo(limit + 1) }
        return bytes.takeIf { it.size <= limit }
    }

    private fun manifestOf(zip: ZipFile, supportedSchema: Int): Pair<Manifest?, String> {
        val root = bytesOf(zip, MANIFEST, MANIFEST_MAX)?.let { json.parseToJsonElement(it.decodeToString()) as? JsonObject }
            ?: return null to "That file is not a PokéLife backup, or it was cut short."
        fun text(key: String) = (root[key] as? JsonPrimitive)?.contentOrNull
        fun number(key: String) = (root[key] as? JsonPrimitive)?.intOrNull
        if (text("format") != BackupBundle.FORMAT) return null to "That file is not a PokéLife backup."
        val version = number("version") ?: return null to "That backup has no version."
        if (version > VERSION) return null to NEWER
        val schema = number("schema") ?: return null to "That backup has no schema version."
        if (schema > supportedSchema) return null to NEWER
        val entries = (root["entries"] as? JsonObject)?.mapValues { (_, v) -> (v as? JsonPrimitive)?.contentOrNull ?: return null to DAMAGED }
        val salt = text("salt")?.let { runCatching { Base64.getDecoder().decode(it) }.getOrNull() }
        val iterations = number("iterations")
        if (entries == null || salt == null || iterations == null || iterations !in 1..Pbkdf2Sealer.MAX_ITERATIONS) return null to DAMAGED
        val leftOut = (root["leftOut"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        val manifest = Manifest(version, schema, (root["createdAtMillis"] as? JsonPrimitive)?.longOrNull ?: 0L, salt, iterations, leftOut, entries)
        if (manifest.names.isEmpty()) return null to "That backup holds no data."
        val known = manifest.names.all { it in BackupBundle.KNOWN } && manifest.photos.all(photoId::matches) && entries.keys.all { it.startsWith(DOCUMENT) || it.startsWith(PHOTO) }
        if (!known) return null to "That backup holds something this version does not know."
        return manifest to ""
    }

    fun check(file: File, supportedSchema: Int): Checked = try {
        ZipFile(file).use { zip ->
            val (manifest, why) = manifestOf(zip, supportedSchema)
            if (manifest == null) return Checked.Refused(why)
            if (zip.size() != manifest.entries.size + 1) return Checked.Refused(DAMAGED)
            for ((path, sum) in manifest.entries) {
                val bytes = bytesOf(zip, path, ENTRY_MAX) ?: return Checked.Refused(DAMAGED)
                if (Sha256.hex(bytes) != sum) return Checked.Refused("That backup is damaged: its checksum does not match.")
            }
            Checked.Ready(manifest.names, manifest.createdAtMillis, manifest.sealed, manifest.leftOut)
        }
    } catch (e: Exception) {
        Checked.Refused("That file is not a PokéLife backup, or it was cut short.")
    }

    fun unlock(file: File, passphrase: String?, sealer: Pbkdf2Sealer, supportedSchema: Int): Unlocked? {
        if (check(file, supportedSchema) !is Checked.Ready) return null
        ZipFile(file).use { zip ->
            val manifest = manifestOf(zip, supportedSchema).first ?: return null
            val key = if (!manifest.sealed) null else sealer.keyed(passphrase ?: return null, manifest.salt, manifest.iterations)
            val documents = manifest.names.associateWith { name ->
                val bytes = bytesOf(zip, DOCUMENT + name, ENTRY_MAX) ?: return null
                if (locked(manifest.version, name)) (key?.open(bytes, DOCUMENT + name) ?: return null).decodeToString() else bytes.decodeToString()
            }
            for (id in manifest.photos) if (key?.open(bytesOf(zip, PHOTO + id, ENTRY_MAX) ?: return null, PHOTO + id) == null) return null
            return Unlocked(documents, manifest.photos) { id ->
                ZipFile(file).use { again -> bytesOf(again, PHOTO + id, ENTRY_MAX)?.let { key?.open(it, PHOTO + id) } }
            }
        }
    }
}
