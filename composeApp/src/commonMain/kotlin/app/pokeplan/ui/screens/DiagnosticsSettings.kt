package app.pokeplan.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import app.pokeplan.ui.AppModel
import app.pokeplan.app.diag.Diagnostics
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.ToggleRow

/**
 * Settings → Diagnostics: records how smoothly the app runs (frame times per screen, freezes and where they happened, memory,
 * start-up, why earlier runs ended) so a slow phone can be looked into. It keeps numbers and code locations only, on this phone,
 * and shares nothing until the player taps Share.
 */
@Composable
internal fun DiagnosticsSettings(model: AppModel) {
    val recorder = Diagnostics.recorder
    val clipboard = LocalClipboardManager.current
    var on by remember { mutableStateOf(recorder?.enabled ?: false) }
    var lines by remember { mutableStateOf(recorder?.summary().orEmpty()) }
    var note by remember { mutableStateOf("") }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            GlyphTitle("Diagnostics", "info-box")
            listOf(
                "If the app feels slow, this keeps a small log of how it ran.", // copy-ok: privacy statement
                "It records how long screens took to draw, when it froze and where, memory, and start-up time.", // copy-ok: privacy statement
                "Numbers and code locations only: never your notes, health, money or people.", // copy-ok: privacy statement
                "It stays on this phone until you tap Share.", // copy-ok: privacy statement
            ).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            if (recorder == null) {
                Text("Diagnostics are not available on this device.", style = MaterialTheme.typography.bodyMedium)
            } else {
                ToggleRow("Record diagnostics", on) { on = it; recorder.enabled = it; lines = recorder.summary() }
                lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                val files = model.files
                if (files != null) PixelButton("Share report", { note = files.save("pokelife-diagnostics-${model.store.now.date}.txt", recorder.report()) }, Modifier.fillMaxWidth())
                PixelButton("Copy report", { clipboard.setText(AnnotatedString(recorder.report())); note = "Copied. Paste it into a message." }, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
                PixelButton("Refresh", { lines = recorder.summary() }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
                PixelButton("Clear the log", { recorder.clear(); lines = recorder.summary(); note = "Cleared." }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
                if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
    }
}
