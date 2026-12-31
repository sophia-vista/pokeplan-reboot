package app.pokeplan

import app.pokeplan.data.PhotoFiles
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * LINK photo bytes as one file per photo in the app's private storage (`MODULES/LINK.md` 3.3A). A file is written under a temporary name and renamed,
 * so a crash or a full disk never leaves a half-written image standing in for a photo.
 */
class AndroidPhotoFiles(private val dir: File) : PhotoFiles {
    private fun file(id: String): File {
        require(id.isNotEmpty() && id.none { it == '/' || it == '\\' } && id != "." && id != "..") { "not a photo id" }
        return File(dir, id)
    }

    override fun put(id: String, bytes: ByteArray) {
        dir.mkdirs()
        val target = file(id)
        val temp = File(dir, "$id.tmp")
        temp.outputStream().use { it.write(bytes); it.fd.sync() }
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    override fun get(id: String): ByteArray? = runCatching { file(id).takeIf { it.isFile }?.readBytes() }.getOrNull()

    override fun size(id: String): Long? = runCatching { file(id).takeIf { it.isFile }?.length() }.getOrNull()

    override fun delete(id: String) { runCatching { file(id).delete() } }

    override fun clearPartial() { dir.listFiles()?.filter { it.name.endsWith(".tmp") }?.forEach { it.delete() } }

    override fun list(): List<Pair<String, Long>> =
        dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") }?.map { it.name to it.lastModified() } ?: emptyList()
}
