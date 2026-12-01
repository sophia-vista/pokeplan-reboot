package app.pokeplan.ui.gear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.app.platform.LocketNode
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlinx.coroutines.delay

/** The Locket Photo Dater, stage 1 (GEAR 5.23, temporary): shows what the phone can read from Locket's screens. */
@Composable
internal fun LocketTool(model: AppModel, onUse: () -> Unit) {
    val locket = model.services.locket
    if (locket == null) { TextBox { Text("This tool needs the Android app.", style = MaterialTheme.typography.bodyLarge) }; return }
    var state by remember { mutableStateOf(locket.state()) }
    var readings by remember { mutableStateOf(locket.readings()) }
    var note by remember { mutableStateOf("") }
    var run by remember { mutableStateOf(locket.run()) }
    var access by remember { mutableStateOf(locket.photoAccess()) }
    var limit by remember { mutableStateOf(5) }
    var swipeRight by remember { mutableStateOf(true) }
    var startNote by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { while (true) { state = locket.state(); readings = locket.readings(); run = locket.run(); access = locket.photoAccess(); delay(1000) } }
    DisposableEffect(Unit) { onDispose { locket.clear() } }

    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Temporary tool. Locket saves a photo with the time of the download, not the time it was taken. This tool reads the date and time off Locket's own screen and saves a dated copy of each photo.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text("It looks at the Locket app only, only while a reading or a copy run is going, and keeps what it reads in memory until you clear it or leave this tool. Nothing is logged or sent. Copies go to Pictures/Locket-dated; your Locket downloads are not touched.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text(if (state.appLabel != null) "Locket: found (${state.appLabel})" else "Locket: not found on this phone", style = MaterialTheme.typography.titleSmall, color = if (state.appLabel != null) Pixel.Ink else Pixel.Danger)
            Text(if (state.screenReading) "Screen reading: on" else "Screen reading: off", style = MaterialTheme.typography.titleSmall)
            if (!state.screenReading) {
                PixelButton("Turn on screen reading", {
                    onUse(); note = ""
                    locket.turnOn { problem -> if (problem != null) { note = problem; locket.openScreenReadingSettings() }; state = locket.state() }
                }, Modifier.fillMaxWidth(), Pixel.Tone)
                Text("If the phone says the setting is restricted, open this app's info page, tap the three dots and choose Allow restricted settings, then try again.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            } else {
                PixelButton(
                    if (state.waiting > 0) "Reading in ${state.waiting} s: open a Locket photo" else "Read the Locket screen",
                    { onUse(); note = ""; locket.read(READ_AFTER_SECONDS) { problem -> if (problem != null) note = problem; state = locket.state(); readings = locket.readings() }; state = locket.state() },
                    Modifier.fillMaxWidth(), Pixel.Tone, enabled = state.appLabel != null && state.waiting == 0,
                )
                Text("Locket opens. Go to a photo, then wait; the reading happens $READ_AFTER_SECONDS seconds later and you can come back here. Read the photo screen first, then tap the share button and read that menu too.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                PixelButton("Turn off screen reading", { locket.turnOff(); state = locket.state() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
            if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
            if (readings.isNotEmpty()) PixelButton("Clear the readings", { locket.clear(); readings = locket.readings() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Copy and date the photos", style = MaterialTheme.typography.titleSmall)
            Text("Turn on screen reading above. Then open the first photo you want in Locket and press Start here: for each photo it taps share and Download, saves a copy named by its date and time, and swipes to the next. Keep the phone unlocked. Start with 5 to check it works.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (!access) {
                PixelButton("Allow photo access (choose Allow all)", { onUse(); locket.askPhotoAccess { access = it; if (!it) startNote = "Without photo access the tool cannot find the picture Locket downloads." } }, Modifier.fillMaxWidth(), Pixel.Tone)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                listOf(5 to "5 photos", 50 to "50 photos", 0 to "All").forEach { (n, label) ->
                    PixelButton(label, { limit = n }, Modifier.weight(1f), if (limit == n) Pixel.Tone else Pixel.InkSoft, compact = true, enabled = !run.running)
                }
            }
            PixelButton("Next photo: swipe ${if (swipeRight) "right" else "left"} (tap to change)", { swipeRight = !swipeRight }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true, enabled = !run.running)
            if (run.running) {
                PixelButton("Stop", { locket.stop(); run = locket.run() }, Modifier.fillMaxWidth(), Pixel.Danger)
            } else {
                PixelButton("Start from the photo open in Locket", {
                    onUse(); startNote = ""
                    locket.start(limit, swipeRight) { problem -> if (problem != null) startNote = problem; run = locket.run() }
                }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = state.screenReading && access && state.appLabel != null)
                if (!state.screenReading) Text("Turn on screen reading first.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            if (!run.running && state.screenReading) {
                PixelButton("Fix the dates of copies already saved", { onUse(); locket.redate(); run = locket.run() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                PixelButton("Show the dates saved on the copies", { onUse(); locket.report(); run = locket.run() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
            if (startNote.isNotEmpty()) Text(startNote, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
            if (run.message.isNotEmpty()) Text((if (run.running) "Running: " else "") + run.message, style = MaterialTheme.typography.bodyMedium)
            if (run.copied > 0 || run.duplicates > 0) Text("Saved ${run.copied} copies" + (if (run.duplicates > 0) ", ${run.duplicates} already there" else ""), style = MaterialTheme.typography.titleSmall)
            if (run.skipped.isNotEmpty()) {
                Text("Skipped ${run.skipped.size} (not copied; the tool went on):", style = MaterialTheme.typography.titleSmall, color = Pixel.Danger)
                run.skipped.takeLast(20).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
            run.report.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (run.last.isNotEmpty()) Text("Last: ${run.last}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    readings.forEachIndexed { i, r ->
        TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text("Reading ${i + 1}${if (i == 0) " (newest)" else ""}: ${r.nodes.size} items", style = MaterialTheme.typography.titleSmall)
                val f = r.found
                Text(
                    if (f == null) "Date and time: not found on this screen" else "Date and time found: ${f.date} ${f.time}${if (f.year == null) " (no year shown)" else ""}",
                    style = MaterialTheme.typography.bodyMedium, color = if (f == null) Pixel.InkSoft else Pixel.Ink,
                )
                Text(if (r.gestures) "Taps and swipes: allowed" else "Taps and swipes: not allowed on this phone", style = MaterialTheme.typography.bodyMedium)
                r.nodes.forEach { n -> Text(describe(n), style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

private const val READ_AFTER_SECONDS = 15

private fun describe(n: LocketNode): String = buildString {
    if (n.clickable) append("[tap] ")
    if (n.scrollable) append("[scroll] ")
    append(n.text.ifEmpty { "-" })
    if (n.description.isNotEmpty() && n.description != n.text) append(" (${n.description})")
    if (n.id.isNotEmpty()) append(" #${n.id}")
    append(" ${n.kind} ${n.bounds}")
}
