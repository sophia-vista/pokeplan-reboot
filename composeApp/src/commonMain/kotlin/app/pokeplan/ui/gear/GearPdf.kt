package app.pokeplan.ui.gear

import app.pokeplan.ui.Sfx
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import app.pokeplan.app.platform.NoteFile
import app.pokeplan.app.platform.PdfText
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.world.FactRow

private const val SHOWN_CHARS = 4_000

internal fun PdfText.pagesMatching(query: String): List<Int> =
    if (query.isBlank()) emptyList() else pages.indices.filter { pages[it].contains(query.trim(), ignoreCase = true) }

internal fun PdfText.noteName(): String = name.removeSuffix(".pdf").removeSuffix(".PDF").replace('/', '-').ifBlank { "PDF text" }

@Composable
internal fun PdfTool(model: AppModel, onUse: () -> Unit) {
    val workshop = model.services.pdf
    if (workshop == null) { ToolBody { Text("This phone has no file picker, so this tool is not available here.", style = MaterialTheme.typography.bodyLarge) }; return }
    var pdf by remember { mutableStateOf<PdfText?>(null) }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    ToolBody {
        PixelButton(if (busy) "Reading the PDF" else "Choose a PDF", {
            busy = true
            note = ""
            workshop.pick { picked, problem ->
                busy = false
                if (picked != null) { pdf = picked; query = ""; onUse() }
                note = problem.orEmpty()
            }
        }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = !busy)
        if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyMedium)
        val doc = pdf
        if (doc != null) {
            val words = remember(doc) { doc.text.split(Regex("\\s+")).count { it.isNotEmpty() } }
            FactRow(doc.name, "${doc.pages.size} ${if (doc.pages.size == 1) "page" else "pages"}, $words ${if (words == 1) "word" else "words"}")
            if (words == 0) Text("No text in this PDF. A scanned page is a picture and has no text to take.", style = MaterialTheme.typography.bodyLarge)
            else {
                PixelField(query, { query = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, placeholder = "Search the text")
                val found = remember(doc, query) { doc.pagesMatching(query) }
                if (query.isNotBlank()) Text(
                    if (found.isEmpty()) "No match" else "On ${found.size} ${if (found.size == 1) "page" else "pages"}. Showing page ${found.first() + 1}",
                    style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                )
                val shown = found.firstOrNull()?.let { doc.pages[it] } ?: doc.text
                Text(shown.take(SHOWN_CHARS) + if (shown.length > SHOWN_CHARS) " ..." else "", style = MaterialTheme.typography.bodyLarge)
                PixelButton("Copy text", { clipboard.setText(AnnotatedString(doc.text)); note = "Copied."; model.confirmFeel(Sfx.SELECT) }, Modifier.fillMaxWidth(), main = true)
                PixelButton("Send to Notes", { model.openSharedNotes(listOf(NoteFile("${doc.noteName()}.md", doc.text))) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                PixelButton("Save as a text file", { workshop.save("${doc.noteName()}.txt", doc.text) { note = it.orEmpty(); if (it == "Saved.") model.confirmFeel(Sfx.SELECT) } }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            }
        }
        Text("Works with typed PDFs. A scanned page is a picture and has no text to take.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}
