package app.pokeplan.ui.gear

import app.pokeplan.ui.Sfx
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.app.platform.ExifEdit
import app.pokeplan.app.platform.ExifSaved
import app.pokeplan.app.platform.ExifTags
import app.pokeplan.app.platform.PickedImage
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ExifTool(model: AppModel, onUse: () -> Unit) {
    val exif = model.services.exif
    if (exif == null) { ToolBody { Text("This phone has no photo picker, so this tool is not available here.", style = MaterialTheme.typography.bodyLarge) }; return }
    var picked by remember { mutableStateOf<PickedImage?>(null) }
    var tags by remember { mutableStateOf<ExifTags?>(null) }
    var removeLocation by remember { mutableStateOf(false) }
    var removeAll by remember { mutableStateOf(false) }
    var date by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var make by remember { mutableStateOf("") }
    var cameraModel by remember { mutableStateOf("") }
    var orientation by remember { mutableStateOf(1) }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf<ExifSaved?>(null) }
    val scope = rememberCoroutineScope()

    val handle = picked?.handle
    LaunchedEffect(handle) {
        tags = null
        if (handle != null) {
            val read = withContext(Dispatchers.Default) { exif.read(handle) }
            tags = read
            if (read == null) note = "Could not read that photo. Pick another." else {
                date = ExifFormat.showDate(read.dateTaken); description = read.description.orEmpty(); make = read.make.orEmpty(); cameraModel = read.model.orEmpty()
                orientation = read.orientation; removeLocation = false; removeAll = false
            }
        }
    }
    val t = tags
    val newDate = t?.let { if (date.trim() == ExifFormat.showDate(it.dateTaken)) null else if (date.isBlank()) null else ExifFormat.toExifDate(date) }
    val dateWrong = t != null && date.isNotBlank() && date.trim() != ExifFormat.showDate(t.dateTaken) && newDate == null
    fun changedText(now: String, before: String?): String? = if (now.trim() == before.orEmpty().trim()) null else now.trim()
    val edit = t?.let {
        ExifEdit(
            removeLocation, removeAll, newDate, changedText(description, it.description), changedText(make, it.make), changedText(cameraModel, it.model),
            orientation.takeIf { o -> o != it.orientation },
        )
    }
    val anything = edit != null && (edit.removeLocation || edit.removeAll || edit.dateTaken != null || edit.description != null || edit.make != null || edit.model != null || edit.orientation != null)

    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Everything stays on this phone. Your photo is never changed: the edits are saved in a copy.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelButton(if (picked == null) "Choose a photo" else "Choose a different photo", {
                if (!busy) exif.pick { p, problem -> if (p != null) { picked = p; saved = null; note = ""; onUse() } else if (problem != null) note = problem }
            }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = !busy)
            picked?.let { Text(it.name, style = MaterialTheme.typography.titleSmall, maxLines = 1) }
            if (note.isNotEmpty() && t == null) Text(note, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
        }
    }
    if (t != null) {
        ToolBody {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text("What this photo says", style = MaterialTheme.typography.titleSmall)
                ExifFormat.lines(t).forEach { (label, value) -> Text("$label: $value", style = MaterialTheme.typography.bodyMedium, color = if (label == "Location") Pixel.Danger else Pixel.Ink) }
                if (t.hasLocation) Text("Anyone you send this photo to can see where it was taken.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
                else Text("No location was found. Android can hide a photo's location from apps; if this photo should have one, choose it from Files instead of the gallery.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                if (!t.canWrite) Text("This kind of photo can be read but not edited here. Only JPEG, PNG and WebP can be changed.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
            }
        }
        if (t.canWrite) {
            ToolBody {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    SwitchRow("Remove the location", removeLocation) { removeLocation = it; saved = null }
                    SwitchRow("Remove every detail (camera, date, place, notes)", removeAll) { removeAll = it; saved = null }
                    Text("Changes below are added to the copy after anything removed.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    PixelField(date, { date = it.take(19); saved = null }, Modifier.fillMaxWidth(), label = "Date and time taken", placeholder = "2026-11-30 14:05", singleLine = true, error = if (dateWrong) "Use a real date and time, like 2026-11-30 14:05." else null)
                    PixelField(description, { description = it.take(200); saved = null }, Modifier.fillMaxWidth(), label = "Description", singleLine = true)
                    PixelField(make, { make = it.take(60); saved = null }, Modifier.fillMaxWidth(), label = "Camera maker", singleLine = true)
                    PixelField(cameraModel, { cameraModel = it.take(60); saved = null }, Modifier.fillMaxWidth(), label = "Camera model", singleLine = true)
                    PixelDropdown(
                        (ExifFormat.ORIENTATIONS.map { it.first } + t.orientation).distinct(), orientation, { ExifFormat.orientationLabel(it ?: 1) },
                        { o -> if (o != null) { orientation = o; saved = null } }, Modifier.fillMaxWidth(), label = "Which way up",
                    )
                }
            }
            ToolBody {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton(if (busy) "Saving" else "Save a copy", {
                        val e = edit ?: return@PixelButton
                        val source = picked ?: return@PixelButton
                        busy = true; saved = null; onUse()
                        val name = source.name.substringBeforeLast('.').ifBlank { "photo" }.take(60) + "-edited." + source.name.substringAfterLast('.', "jpg").lowercase().let { x -> if (x == "jpeg") "jpg" else x }
                        scope.launch {
                            try {
                                saved = withContext(Dispatchers.Default) { exif.save(source.handle, e, name) }
                                if (saved?.problem == null) model.confirmFeel(Sfx.SELECT)
                            } finally { busy = false }
                        }
                    }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = anything && !dateWrong && !busy, main = true)
                    if (!anything) Text("Turn something on or change a detail to save a copy.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    saved?.let { s ->
                        if (s.problem != null) Text(s.problem!!, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
                        else {
                            Text("Saved a copy in ${s.place}.", style = MaterialTheme.typography.titleSmall)
                            s.after?.let { Text(ExifFormat.remains(it), style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
            }
        }
    }
}
