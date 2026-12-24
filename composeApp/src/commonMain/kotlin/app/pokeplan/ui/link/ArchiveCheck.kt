package app.pokeplan.ui.link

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
import app.pokeplan.link.IntegrityReport
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

internal fun integrityLines(r: IntegrityReport): List<String> = listOfNotNull(
    r.missingPeople.takeIf { it > 0 }?.let { "$it ${if (it == 1) "link points" else "links point"} at a person who is gone." },
    r.missingChapters.takeIf { it > 0 }?.let { "$it ${if (it == 1) "link points" else "links point"} at a chapter that is gone." },
    r.missingGroups.takeIf { it > 0 }?.let { "$it ${if (it == 1) "link points" else "links point"} at a group that is gone." },
    r.orphanPhotos.takeIf { it > 0 }?.let { "$it ${if (it == 1) "photo has" else "photos have"} lost ${if (it == 1) "its" else "their"} memory. ${if (it == 1) "It" else "They"} will be kept in Recovered photos." },
    r.duplicateIds.takeIf { it > 0 }?.let { "$it ${if (it == 1) "record shares" else "records share"} an id with another. Nothing is changed for that." },
)

@Composable
internal fun ArchiveCheckBox(model: AppModel) {
    var report by remember { mutableStateOf<IntegrityReport?>(null) }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Archive check")
            PixelButton("Check my archive", { report = model.link.checkIntegrity() }, Modifier.fillMaxWidth(), ModuleAccent.LINK.accent, compact = true)
            report?.let { r ->
                if (r.isClean) Text("Everything is in order.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                else {
                    integrityLines(r).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink) }
                    if (r.fixable > 0) PixelButton("Fix them", {
                        val before = model.linkData
                        model.link.repair()
                        report = model.link.checkIntegrity()
                        val undo = model.link.undoTo(before)
                        model.offerUndo("Fixed the archive") { undo(); report = null }
                    }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
            }
        }
    }
}
