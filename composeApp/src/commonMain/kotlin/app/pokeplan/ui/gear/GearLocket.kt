package app.pokeplan.ui.gear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
    LaunchedEffect(Unit) { while (true) { state = locket.state(); readings = locket.readings(); delay(1000) } }
    DisposableEffect(Unit) { onDispose { locket.clear() } }

    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Temporary tool. Locket saves a photo with the time of the download, not the time it was taken. This first step shows what the phone can read from Locket's own screens, so the copy step can be built on it.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text("It looks at the Locket app only, only when you start a reading, and keeps what it reads in memory until you clear it or leave this tool. Nothing is saved, logged or sent.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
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
