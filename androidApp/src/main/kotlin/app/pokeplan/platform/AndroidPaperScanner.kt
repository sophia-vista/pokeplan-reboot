package app.pokeplan.platform

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import app.pokeplan.app.platform.Paper
import app.pokeplan.app.platform.PaperPage
import app.pokeplan.app.platform.PaperPiece
import app.pokeplan.app.platform.PaperScanner
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ExecutionException

internal const val READER_MISSING = "Google's text reader is not ready yet. Try again in a few minutes."

internal object PaperReader {
    fun pieces(bitmap: Bitmap): List<PaperPiece> {
        val reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            Tasks.await(reader.process(InputImage.fromBitmap(bitmap, 0))).textBlocks.flatMap { it.lines }.mapNotNull { line ->
                line.boundingBox?.let { PaperPiece(line.text, it.left, it.top, it.right, it.bottom) }
            }
        } finally {
            reader.close()
        }
    }
}

class AndroidPaperScanner(private val activity: ComponentActivity) : PaperScanner {
    private var waiting: ((Paper?, String?) -> Unit)? = null
    private var saving: Pair<Paper, (String?) -> Unit>? = null

    private val scans = activity.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val pages = if (result.resultCode == Activity.RESULT_OK) GmsDocumentScanningResult.fromActivityResultIntent(result.data)?.pages.orEmpty().map { it.imageUri } else emptyList()
        take(pages, ours = true)
    }

    private val pictures = activity.registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { take(it.take(PaperScanner.MAX_PAGES), ours = false) }

    private val create = activity.registerForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        val (paper, done) = saving ?: return@registerForActivityResult
        saving = null
        if (uri == null) return@registerForActivityResult done(null)
        Thread {
            val saved = runCatching { activity.contentResolver.openOutputStream(uri)?.use { it.write(pdf(paper)) } != null }.getOrDefault(false)
            activity.runOnUiThread { done(if (saved) "Saved." else "Could not save the file.") }
        }.start()
    }

    override fun scan(room: Int, done: (paper: Paper?, problem: String?) -> Unit) {
        if (waiting != null) return done(null, "A paper is already being scanned.")
        waiting = done
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(false)
            .setPageLimit(room.coerceIn(1, PaperScanner.MAX_PAGES))
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        val opening = runCatching { GmsDocumentScanning.getClient(options).getStartScanIntent(activity) }.getOrElse { return fail(NO_SCANNER) }
        opening
            .addOnSuccessListener { sender -> runCatching { scans.launch(IntentSenderRequest.Builder(sender).build()) }.onFailure { fail(NO_SCANNER) } }
            .addOnFailureListener { e -> fail(if ((e as? MlKitException)?.errorCode == MlKitException.UNSUPPORTED) TOO_SMALL else NO_SCANNER) }
    }

    override fun fromPicture(done: (paper: Paper?, problem: String?) -> Unit) {
        if (waiting != null) return done(null, "A picture is already being chosen.")
        waiting = done
        runCatching { pictures.launch(arrayOf("image/*")) }.onFailure { fail("This phone has no file picker.") }
    }

    override fun savePdf(name: String, paper: Paper, done: (message: String?) -> Unit) {
        saving = paper to done
        runCatching { create.launch(name) }.onFailure { saving = null; done("This phone has no file picker.") }
    }

    private fun fail(problem: String) {
        val done = waiting ?: return
        waiting = null
        done(null, problem)
    }

    private fun take(uris: List<Uri>, ours: Boolean) {
        val done = waiting ?: return
        waiting = null
        if (uris.isEmpty()) return done(null, null)
        Thread {
            val (paper, problem) = try {
                read(uris)
            } catch (e: Exception) {
                null to "That paper could not be read."
            } catch (e: OutOfMemoryError) {
                null to "Those pages are too big for this phone."
            } finally {
                if (ours) uris.forEach { uri -> if (uri.scheme == "file") uri.path?.let { File(it).delete() } }
            }
            activity.runOnUiThread { done(paper, problem) }
        }.start()
    }

    private fun read(uris: List<Uri>): Pair<Paper?, String?> {
        var problem: String? = null
        val pages = uris.mapNotNull { shrunk(activity, it) }.map(::light).map { picture ->
            val pieces = if (problem != null) emptyList() else try {
                PaperReader.pieces(BitmapFactory.decodeByteArray(picture, 0, picture.size))
            } catch (e: ExecutionException) {
                problem = READER_MISSING
                emptyList()
            }
            PaperPage(picture, pieces)
        }
        return if (pages.isEmpty()) null to "That picture could not be opened." else Paper(pages) to problem
    }

    private fun light(picture: ByteArray): ByteArray {
        if (picture.size <= PICTURE_BYTES) return picture
        val bitmap = BitmapFactory.decodeByteArray(picture, 0, picture.size) ?: return picture
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 60, it) }.toByteArray()
    }

    private fun pdf(paper: Paper): ByteArray {
        PDFBoxResourceLoader.init(activity.applicationContext)
        return PDDocument(MemoryUsageSetting.setupTempFileOnly()).use { doc ->
            paper.pages.forEach { page ->
                val picture = JPEGFactory.createFromStream(doc, ByteArrayInputStream(page.picture))
                val height = PAGE_WIDTH * picture.height / picture.width
                val sheet = PDPage(PDRectangle(PAGE_WIDTH, height))
                doc.addPage(sheet)
                PDPageContentStream(doc, sheet).use { it.drawImage(picture, 0f, 0f, PAGE_WIDTH, height) }
            }
            ByteArrayOutputStream().also(doc::save).toByteArray()
        }
    }

    private companion object {
        const val PAGE_WIDTH = 595f
        const val PICTURE_BYTES = 1_000_000
        const val NO_SCANNER = "Google's scanner is not available on this phone. A picture or a PDF still works."
        const val TOO_SMALL = "This phone has too little memory for Google's scanner. A picture or a PDF still works."
    }
}
