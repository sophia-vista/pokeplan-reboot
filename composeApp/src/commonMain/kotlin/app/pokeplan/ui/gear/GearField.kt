package app.pokeplan.ui.gear

import app.pokeplan.ui.Sfx
import app.pokeplan.app.platform.SensorMath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import app.pokeplan.ui.rememberInForeground
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.pokeplan.app.Waypoint
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.gear.Geo
import app.pokeplan.ui.gear.NetworkCheck
import app.pokeplan.ui.gear.QrCode
import app.pokeplan.ui.gear.RatesClient
import app.pokeplan.ui.gear.SoundMath
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.Spacing
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.TimeSource
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.TabButton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long
import app.pokeplan.app.gear.changeGear


@Composable
internal fun WaypointsTool(model: AppModel, onUse: () -> Unit) {
    val feed = model.services.location
    if (feed == null) return Missing("No location on this device")
    val store = model.store
    val gear = model.data.gear
    val clipboard = LocalClipboardManager.current
    var here by remember { mutableStateOf<app.pokeplan.app.platform.Fix?>(null) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    var editText by remember { mutableStateOf("") }
    fun locate(save: Boolean) {
        busy = true; message = "Looking for a fix…"
        feed.fix { fix, reason ->
            busy = false
            if (fix == null) { message = reason ?: "No fix."; return@fix }
            here = fix
            message = "Accurate to about ${fix.accuracyMeters.toInt()} m."
            if (save) store.changeGear { g ->
                val n = g.waypoints.size + 1
                g.copy(waypoints = (listOf(Waypoint("w${fix.atMillis}", "Place $n", fix.latitude, fix.longitude, fix.accuracyMeters, fix.atMillis)) + g.waypoints).take(Waypoint.MAX))
            }
            if (save) model.confirmFeel(Sfx.SELECT)
            onUse()
        }
    }
    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                PixelButton("Mark this place", { if (!busy) locate(true) }, Modifier.weight(1f), Pixel.Tone, enabled = !busy, loading = busy)
                PixelButton("Where am I", { if (!busy) locate(false) }, Modifier.weight(1f), Pixel.InkSoft, enabled = !busy)
            }
            if (message.isNotEmpty()) Text(message, style = MaterialTheme.typography.bodyMedium)
            here?.let { Text("You: ${Geo.coordinates(it.latitude, it.longitude)}", style = MaterialTheme.typography.bodyLarge) }
        }
    }
    if (gear.waypoints.isEmpty()) Text("No places saved yet. Stand where you want it and tap Mark this place.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    gear.waypoints.forEach { w ->
        ToolBody {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (editing == w.id) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                        PixelField(editText, { editText = it.take(24) }, Modifier.weight(1f), singleLine = true, label = "Name")
                        PixelIconButton("check", "Save the name", { store.changeGear { g -> g.copy(waypoints = g.waypoints.map { if (it.id == w.id) it.copy(name = editText.trim().ifEmpty { it.name }) else it }) }; editing = null; model.confirmFeel(Sfx.SELECT) })
                    }
                } else Text(w.name, style = MaterialTheme.typography.titleSmall)
                Text(Geo.coordinates(w.latitude, w.longitude), style = MaterialTheme.typography.bodyMedium)
                here?.let { h ->
                    val d = Geo.distanceMeters(h.latitude, h.longitude, w.latitude, w.longitude)
                    val b = Geo.bearingDegrees(h.latitude, h.longitude, w.latitude, w.longitude).toFloat()
                    Text("From you: ${Geo.distanceText(d)}, ${SensorMath.cardinal(b)} (${b.toInt()}°)", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    PixelIconButton("pencil", "Rename ${w.name}", { editing = w.id; editText = w.name })
                    PixelIconButton("copy", "Copy the map link for ${w.name}", { clipboard.setText(AnnotatedString(Geo.mapLink(w.latitude, w.longitude))); model.confirmFeel(Sfx.SELECT) })
                    PixelIconButton("trash", "Delete ${w.name}", {
                        val at = model.data.gear.waypoints.indexOfFirst { it.id == w.id }
                        store.changeGear { g -> g.copy(waypoints = g.waypoints.filterNot { it.id == w.id }) }
                        model.offerUndo("Deleted ${w.name}") {
                            store.changeGear { g -> if (g.waypoints.any { it.id == w.id }) g else g.copy(waypoints = g.waypoints.toMutableList().apply { add(at.coerceIn(0, size), w) }) }
                        }
                    })
                }
            }
        }
    }
}

@Composable
internal fun SoundTool(model: AppModel, onUse: () -> Unit) {
    val feed = model.services.sound
    if (feed == null) return Missing("No microphone on this device")
    val store = model.store
    val offset = model.data.gear.soundOffsetDb
    var reading by remember { mutableStateOf<SoundReading?>(null) }
    var problem by remember { mutableStateOf("") }
    val meter = remember { SoundMeter() }
    val frames = remember(feed) { Channel<SoundFrame>(Channel.CONFLATED) }
    // The microphone runs only while the meter is on screen and the app is in front; leaving either stops it.
    val foreground = rememberInForeground()
    DisposableEffect(feed, foreground) {
        var stop: (() -> Unit)? = null
        meter.reset()
        if (foreground) stop = feed.start({ frame, rate -> frames.trySend(SoundFrame(frame.copyOf(), rate)) }, { problem = it })
        if (stop == null && foreground) problem = "No microphone was found."
        if (foreground) onUse()
        onDispose { stop?.invoke(); meter.reset() }
    }
    LaunchedEffect(feed, foreground) {
        if (!foreground) return@LaunchedEffect
        val started = TimeSource.Monotonic.markNow()
        reading = null
        while (isActive) {
            val frame = frames.receive()
            val now = started.elapsedNow().inWholeMilliseconds
            // dB, FFT, peaks and bars are computed on a background thread; only the finished reading touches UI state.
            val next = withContext(Dispatchers.Default) { meter.onFrame(frame.samples, frame.rate, now) } ?: continue
            reading = next
        }
    }
    if (problem.isNotEmpty()) return Missing(problem)
    val r = reading
    val est = r?.let { SoundMath.estimate(it.dbFs, offset) }
    ToolBody {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(est?.let { "${it.toInt()} dB" } ?: "Listening", style = MaterialTheme.typography.displaySmall)
            est?.let { Text(SoundMath.describe(it), style = MaterialTheme.typography.bodyLarge) }
            r?.takeIf { it.samples > 0 }?.let { Text("Quietest ${SoundMath.estimate(it.low, offset).toInt()}, average ${SoundMath.estimate(it.average, offset).toInt()}, loudest ${SoundMath.estimate(it.high, offset).toInt()} dB", style = MaterialTheme.typography.bodyMedium) }
            Canvas(Modifier.fillMaxWidth().height(96.dp)) {
                val bands = r?.bands.orEmpty()
                val n = bands.size.coerceAtLeast(1); val w = size.width / n
                val peak = (bands.maxOrNull() ?: 0f).coerceAtLeast(2f)
                bands.forEachIndexed { i, v ->
                    val h = (v / peak).coerceIn(0f, 1f) * size.height
                    drawRect(Pixel.Blue, Offset(i * w + 1f, size.height - h), Size(w - 2f, h))
                }
            }
            r?.pitchHz?.takeIf { it > 0f }?.let { Text("Pitch: ${it.toInt()} Hz, about ${SoundMath.noteName(it)}", style = MaterialTheme.typography.bodyLarge) }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelIconButton("minus", "One decibel lower", { store.changeGear { it.copy(soundOffsetDb = (it.soundOffsetDb - 1f).coerceAtLeast(60f)) } })
                Text("Offset ${offset.toInt()}", style = MaterialTheme.typography.bodyMedium)
                PixelIconButton("plus", "One decibel higher", { store.changeGear { it.copy(soundOffsetDb = (it.soundOffsetDb + 1f).coerceAtMost(120f)) } })
                PixelIconButton("reload", "Start the quietest and loudest again", { meter.resetExtremes() })
            }
        }
    }
}

/** One microphone frame handed from the capture thread to the background processing coroutine. */
private class SoundFrame(val samples: ShortArray, val rate: Int)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QrTool(model: AppModel, onUse: () -> Unit) {
    val scanner = model.services.scanner
    val clipboard = LocalClipboardManager.current
    var text by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(QrCode.Level.M) }
    var scanned by remember { mutableStateOf<String?>(null) }
    var scanNote by remember { mutableStateOf("") }
    val code = remember(text, level) { if (text.isEmpty()) null else QrCode.encode(text, level) }
    ToolBody {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S), horizontalAlignment = Alignment.CenterHorizontally) {
            PixelField(text, { text = it.take(400); onUse() }, Modifier.fillMaxWidth(), label = "Text or link for the code")
            PixelDropdown(
                QrCode.Level.entries, level,
                { l -> when (l) { QrCode.Level.L -> "Low repair"; QrCode.Level.M -> "Medium"; QrCode.Level.Q -> "High"; QrCode.Level.H -> "Highest"; null -> "" } },
                { l -> if (l != null) level = l }, Modifier.fillMaxWidth(),
            )
            if (text.isNotEmpty() && code == null) Text("That is too long for a code at this level (${text.encodeToByteArray().size} bytes; the most is ${QrCode.capacity(level)}). Pick Low repair or shorten it.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Red) // copy-ok: result
            code?.let { c ->
                Canvas(Modifier.size(240.dp).background(Color.White).semantics { contentDescription = "QR code for the text" }) {
                    val quiet = 4; val cells = c.size + quiet * 2; val cell = size.minDimension / cells
                    for (y in 0 until c.size) for (x in 0 until c.size) if (c.dark(x, y)) drawRect(Color.Black, Offset((x + quiet) * cell, (y + quiet) * cell), Size(cell + 0.5f, cell + 0.5f))
                }
            }
        }
    }
    if (scanner != null) ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Scan a code", { scanNote = ""; scanner.scan { r -> scanned = r; scanNote = if (r == null) "Nothing was scanned." else ""; onUse() } }, Modifier.fillMaxWidth(), Pixel.Tone)
            if (scanNote.isNotEmpty()) Text(scanNote, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            scanned?.let { r ->
                val reading = app.pokeplan.ui.gear.QrPayload.read(r)
                Text(reading.kind.label, style = MaterialTheme.typography.titleSmall)
                Text(r, style = MaterialTheme.typography.bodyLarge)
                reading.warnings.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
                Text("Nothing was opened. Check it before you use it.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: result
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    PixelIconButton("copy", "Copy what was scanned", { clipboard.setText(AnnotatedString(r)); model.confirmFeel(Sfx.SELECT) })
                    PixelIconButton("arrow-up", "Make a code from it", { text = r.take(400) })
                }
            }
        }
    }
}

@Composable
internal fun NetworkTool(model: AppModel, onUse: () -> Unit) {
    val feed = model.services.network
    var info by remember { mutableStateOf(feed?.info()) }
    var result by remember { mutableStateOf<NetworkCheck.Result?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(feed) { onUse() }
    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val i = info
            if (i != null) {
                Text("Connection: ${i.kind}", style = MaterialTheme.typography.titleSmall)
                if (i.online) Text((if (i.metered) "Metered" else "Not metered") + if (i.validated) ", online" else ", not confirmed", style = MaterialTheme.typography.bodyMedium)
                PixelIconButton("reload", "Look again", { info = feed?.info() })
            }
            PixelButton("Check the connection", {
                if (!busy) scope.launch {
                    busy = true; onUse()
                    val http = RatesClient.newHttpClient()
                    val times = mutableListOf<Long?>()
                    repeat(3) {
                        val t = TimeSource.Monotonic.markNow()
                        times += try { http.get("https://www.cloudflare.com/cdn-cgi/trace").bodyAsText(); t.elapsedNow().inWholeMilliseconds } catch (e: Exception) { null }
                    }
                    http.close()
                    result = NetworkCheck.Result(times); busy = false
                }
            }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = !busy, loading = busy)
            result?.let { r ->
                Text(NetworkCheck.verdict(r), style = MaterialTheme.typography.bodyLarge)
                r.median?.let { Text("Answers in about $it ms" + (r.jitter?.let { j -> ", varying by up to $j ms" } ?: "") + ".", style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}
