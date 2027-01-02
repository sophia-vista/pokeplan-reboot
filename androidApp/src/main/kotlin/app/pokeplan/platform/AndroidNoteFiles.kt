package app.pokeplan.platform

import app.pokeplan.data.readAtMost

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import app.pokeplan.app.platform.NoteFile
import app.pokeplan.app.platform.NoteFiles
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class AndroidNoteFiles(private val activity: ComponentActivity) : NoteFiles {
    private var waiting: ((List<NoteFile>, String?) -> Unit)? = null

    private val open = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val done = waiting; waiting = null
        if (done == null) return@registerForActivityResult
        if (uri == null) return@registerForActivityResult done(emptyList(), null)
        Thread {
            val (files, problem) = read(activity, uri)
            activity.runOnUiThread { done(files, problem) }
        }.start()
    }

    override fun pick(done: (files: List<NoteFile>, problem: String?) -> Unit) {
        if (waiting != null) return done(emptyList(), "A file is already being chosen.")
        waiting = done
        runCatching { open.launch(arrayOf("text/*", "application/json", "application/zip", "application/octet-stream")) }
            .onFailure { waiting = null; done(emptyList(), "This phone has no file picker.") }
    }

    override fun export(files: List<NoteFile>): String = try {
        val dir = File(activity.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val one = files.singleOrNull()
        val file = File(dir, one?.name?.substringAfterLast('/') ?: "pokelife-notes.zip")
        if (one != null) file.writeBytes(one.bytes ?: one.text.toByteArray()) else file.outputStream().use { out ->
            ZipOutputStream(out).use { zip ->
                files.forEach { zip.putNextEntry(ZipEntry(it.name)); zip.write(it.bytes ?: it.text.toByteArray()); zip.closeEntry() }
            }
        }
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).setType(if (one != null) "text/markdown" else "application/zip")
            .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        activity.startActivity(Intent.createChooser(send, "Save your notes"))
        "Choose where to keep the file."
    } catch (e: Exception) {
        "Could not export the notes."
    }

    companion object {
        private const val MAX_BYTES = 5 * 1024 * 1024
        private const val MAX_ZIP_BYTES = 30 * 1024 * 1024
        private const val MAX_FILES = 500
        private const val ATTACHMENTS = "attachments/"
        private val ENDINGS = listOf(".md", ".markdown", ".txt", ".json")

        fun shared(context: Context, intent: Intent): Pair<List<NoteFile>, String?> {
            @Suppress("DEPRECATION")
            val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            if (uri != null) return read(context, uri)
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() } ?: return emptyList<NoteFile>() to "Nothing to import."
            val name = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.takeIf { it.isNotBlank() }?.replace('/', '-') ?: "Shared note"
            return listOf(NoteFile("$name.md", text)) to null
        }

        fun read(context: Context, uri: Uri): Pair<List<NoteFile>, String?> = try {
            require(uri.scheme == "content")
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "Shared note.md"
            val zipped = name.endsWith(".zip", true)
            val limit = if (zipped) MAX_ZIP_BYTES else MAX_BYTES
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readAtMost(limit + 1) }
            when {
                bytes == null -> emptyList<NoteFile>() to "That file could not be opened."
                bytes.size > limit -> emptyList<NoteFile>() to "That file is too big to import."
                zipped -> unzip(bytes)
                else -> listOf(NoteFile(name, bytes.decodeToString(throwOnInvalidSequence = true))) to null
            }
        } catch (e: CharacterCodingException) {
            emptyList<NoteFile>() to "That is not a text file."
        } catch (e: Exception) {
            emptyList<NoteFile>() to "That file could not be read."
        }

        internal fun unzip(bytes: ByteArray): Pair<List<NoteFile>, String?> {
            val out = mutableListOf<NoteFile>()
            var total = 0
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val attached = entry.name.startsWith(ATTACHMENTS)
                    if (entry.isDirectory || (!attached && ENDINGS.none { entry.name.endsWith(it, true) })) continue
                    val data = zip.readAtMost(MAX_ZIP_BYTES - total + 1)
                    total += data.size
                    if (total > MAX_ZIP_BYTES || out.size >= MAX_FILES) return emptyList<NoteFile>() to "That zip is too big to import."
                    out += if (attached) NoteFile(entry.name, "", data) else NoteFile(entry.name, data.decodeToString())
                }
            }
            return out to if (out.isEmpty()) "That zip holds no notes." else null
        }
    }
}
