package app.pokeplan.platform

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import app.pokeplan.app.platform.PaperText
import app.pokeplan.app.platform.PdfText
import app.pokeplan.app.platform.PdfWorkshop
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.ByteArrayInputStream
import java.util.concurrent.ExecutionException

class AndroidPdfWorkshop(private val activity: ComponentActivity) : PdfWorkshop {
    private var waiting: ((PdfText?, String?) -> Unit)? = null
    private var saving: Pair<String, (String?) -> Unit>? = null

    private val open = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val done = waiting; waiting = null
        if (done == null) return@registerForActivityResult
        if (uri == null) return@registerForActivityResult done(null, null)
        Thread {
            val (pdf, problem) = read(uri)
            activity.runOnUiThread { done(pdf, problem) }
        }.start()
    }

    private val create = activity.registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        val (text, done) = saving ?: return@registerForActivityResult
        saving = null
        if (uri == null) return@registerForActivityResult done(null)
        val saved = runCatching { activity.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } != null }.getOrDefault(false)
        done(if (saved) "Saved." else "Could not save the file.")
    }

    override fun pick(done: (pdf: PdfText?, problem: String?) -> Unit) {
        if (waiting != null) return done(null, "A file is already being chosen.")
        waiting = done
        runCatching { open.launch(arrayOf("application/pdf")) }.onFailure { waiting = null; done(null, "This phone has no file picker.") }
    }

    override fun save(name: String, text: String, done: (message: String?) -> Unit) {
        saving = text to done
        runCatching { create.launch(name) }.onFailure { saving = null; done("This phone has no file picker.") }
    }

    private fun read(uri: Uri): Pair<PdfText?, String?> = try {
        val name = activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "Document.pdf"
        val bytes = activity.contentResolver.openInputStream(uri)?.use { it.readNBytes(MAX_BYTES + 1) }
        when {
            bytes == null -> null to "That file could not be opened."
            bytes.size > MAX_BYTES -> null to "That PDF is over 30 MB, which is too big."
            else -> {
                PDFBoxResourceLoader.init(activity.applicationContext)
                PDDocument.load(ByteArrayInputStream(bytes), "", null, null, MemoryUsageSetting.setupTempFileOnly()).use { doc ->
                    if (doc.numberOfPages > MAX_PAGES) null to "That PDF is over $MAX_PAGES pages, which is too long."
                    else {
                        val stripper = PDFTextStripper()
                        withPictures(PdfText(name, (1..doc.numberOfPages).map { page ->
                            stripper.startPage = page
                            stripper.endPage = page
                            stripper.getText(doc).trim()
                        }), bytes)
                    }
                }
            }
        }
    } catch (e: InvalidPasswordException) {
        null to "That PDF needs a password."
    } catch (e: Exception) {
        null to "That PDF could not be read."
    } catch (e: OutOfMemoryError) {
        null to "That PDF is too big for this phone."
    }

    private fun withPictures(pdf: PdfText, bytes: ByteArray): Pair<PdfText, String?> {
        val blank = pdf.pages.indices.filter { pdf.pages[it].isEmpty() }.take(MAX_PICTURES)
        if (blank.isEmpty()) return pdf to null
        val read = try {
            blank.associateWith { PaperText.lines(PaperReader.pieces(PdfPages.bitmap(activity, bytes, it, PAGE_WIDTH))) }
        } catch (e: ExecutionException) {
            return pdf to READER_MISSING.takeIf { pdf.text.isEmpty() }
        }
        return pdf.copy(pages = pdf.pages.mapIndexed { i, text -> read[i] ?: text }) to null
    }

    private companion object {
        const val MAX_PICTURES = 30
        const val PAGE_WIDTH = 1600
        const val MAX_BYTES = 30 * 1024 * 1024
        const val MAX_PAGES = 500
    }
}
