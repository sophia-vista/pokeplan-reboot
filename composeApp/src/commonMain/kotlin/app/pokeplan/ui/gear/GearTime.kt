package app.pokeplan.ui.gear

import app.pokeplan.app.gear.changeGear
import app.pokeplan.ui.Sfx
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.focusRing
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import app.pokeplan.app.ExactInput
import app.pokeplan.app.GearTimer
import app.pokeplan.app.gear.GearTimers
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.gear.QUICK_TIMER_MINUTES
import app.pokeplan.ui.gear.formatStopwatch
import app.pokeplan.ui.gear.formatTimer
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.delay
import app.pokeplan.ui.plan.clock
import app.pokeplan.ui.plan.duration
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.TypedValueField
import app.pokeplan.ui.screens.label
import app.pokeplan.app.gear.stopwatchLap
import app.pokeplan.app.gear.stopwatchPause
import app.pokeplan.app.gear.stopwatchReset
import app.pokeplan.app.gear.stopwatchStart
import app.pokeplan.app.gear.timerAdd
import app.pokeplan.app.gear.timerAddTime
import app.pokeplan.app.gear.timerEdit
import app.pokeplan.app.gear.timerPause
import app.pokeplan.app.gear.timerRemove
import app.pokeplan.app.gear.timerReset
import app.pokeplan.app.gear.timerStart
import app.pokeplan.app.gear.timersDismissFinished
import app.pokeplan.app.gear.timersTick

@Composable
internal fun TimerTool(model: AppModel, onUse: () -> Unit) {
    val store = model.store
    var now by remember { mutableLongStateOf(store.nowMillis) }
    val foreground = app.pokeplan.ui.rememberInForeground()
    LaunchedEffect(foreground) { while (foreground) { now = store.nowMillis; store.timersTick(); delay(500) } }
    val timers = model.data.gear.timers
    var label by remember { mutableStateOf("") }
    var typedSeconds by remember { mutableStateOf<Long?>(null) }
    var openId by remember { mutableStateOf<String?>(null) }
    var other by remember { mutableStateOf(false) }
    val ringing = timers.filter { it.finished }

    if (ringing.isNotEmpty()) ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Time is up: ${ringing.joinToString(", ") { it.label }}", style = MaterialTheme.typography.titleSmall, color = Pixel.Red)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                PixelButton("Stop", { store.timersDismissFinished(); onUse() }, Modifier.weight(1f), Pixel.Red)
                PixelButton("+1 min", { ringing.forEach { store.timerAddTime(it.id, 60_000) }; onUse() }, Modifier.weight(1f), Pixel.InkSoft)
            }
        }
    }
    Column {
        timers.filter { !it.finished }.forEach { t ->
            val left = t.leftAt(now)
            Row(Modifier.fillMaxWidth().padding(vertical = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).heightIn(min = Spacing.Target).focusRing(DialogueShape).clickable(role = Role.Button, onClickLabel = "Name or delete ${t.label}") { openId = if (openId == t.id) null else t.id }, verticalArrangement = Arrangement.Center) {
                    Text(t.label, style = MaterialTheme.typography.bodyLarge)
                    if (t.running || t.paused) Text("of ${timerLengthWords(t.durationMs)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                Text(formatTimer(left), style = MaterialTheme.typography.headlineMedium)
                val width = Modifier.width(TIMER_KEY * LocalDensity.current.fontScale)
                if (t.running) PixelButton("Pause", { store.timerPause(t.id); onUse() }, width, Pixel.InkSoft)
                else PixelButton(if (t.paused) "Resume" else "Start", { store.timerStart(t.id); onUse() }, width, Pixel.Tone, main = true)
            }
            if (t.running || t.paused) PixelBar(left.toFloat() / t.durationMs, Modifier.fillMaxWidth(), Pixel.Tone)
            if (openId == t.id) Column(Modifier.padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton("+1 min", { store.timerAddTime(t.id, 60_000); onUse() }, Modifier.weight(1f), Pixel.InkSoft)
                    PixelButton("Reset", { store.timerReset(t.id) }, Modifier.weight(1f), Pixel.InkSoft)
                    PixelButton("Delete", {
                        val at = model.data.gear.timers.indexOfFirst { it.id == t.id }
                        store.timerRemove(t.id)
                        model.offerUndo("Deleted ${t.label}") {
                            store.changeGear { g -> if (g.timers.any { it.id == t.id }) g else g.copy(timers = g.timers.toMutableList().apply { add(at.coerceIn(0, size), t) }) }
                        }
                    }, Modifier.weight(1f), Pixel.InkSoft)
                }
                TimerEditor(t) { name, ms -> store.timerEdit(t.id, name, ms); openId = null; model.confirmFeel(Sfx.SELECT); onUse() }
            }
            HorizontalDivider(color = Pixel.Border)
        }
    }
    val room = timers.size < GearTimers.MAX_TIMERS
    ToolBody {
        Text("New timer", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
        val keys: List<Pair<String, () -> Unit>> = QUICK_TIMER_MINUTES.map { m ->
            (if (m < 60) "$m min" else "${m / 60} h") to { store.timerAdd(label, m * 60_000L)?.let { store.timerStart(it.id); label = "" }; onUse() }
        } + ((if (other) "Close" else "Other") to { other = !other })
        keys.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                row.forEach { (text, action) -> PixelButton(text, action, Modifier.weight(1f), Pixel.InkSoft, compact = true, enabled = room || text == "Other" || text == "Close") }
            }
        }
        if (other) {
            PixelField(label, { label = it.take(24) }, Modifier.fillMaxWidth(), singleLine = true, label = "Name (optional)")
            TimerLength(typedSeconds, { typedSeconds = it })
            PixelButton(
                "Start", { typedSeconds?.let { sec -> store.timerAdd(label, sec * 1000)?.let { t -> store.timerStart(t.id); label = ""; typedSeconds = null; other = false } }; onUse() },
                Modifier.fillMaxWidth(), Pixel.Tone, enabled = typedSeconds != null && room, main = true,
            )
        }
        Text(if (room) "Tap a time to start it at once. Tap a timer to name or delete it." else "That is ${GearTimers.MAX_TIMERS} timers. Delete one to start another.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

private val TIMER_KEY = 96.dp

private fun timerLengthWords(ms: Long): String = if (ms % 60_000 == 0L && ms < 3_600_000) "${ms / 60_000} min" else formatHms(ms / 1000)

@Composable
internal fun TimerLength(seconds: Long?, onChange: (Long?) -> Unit) {
    TypedValueField(
        seconds, onChange, { ExactInput.parseDurationSeconds(it, 'm') }, { formatHms(it) },
        placeholder = "Length: 90, 1h30, 1:30:00, 45s", takes = "A length such as 25, 1h30, 1:30:00 or 45s", allowEmpty = true, label = "Length",
        reject = { if (it * 1000 !in GearTimers.MIN_MS..GearTimers.MAX_MS) "Between ${formatHms(GearTimers.MIN_MS / 1000)} and ${formatHms(GearTimers.MAX_MS / 1000)}" else null },
    )
}

@Composable
private fun TimerEditor(t: GearTimer, onSave: (String, Long) -> Unit) {
    var name by remember(t.id) { mutableStateOf(t.label) }
    var seconds by remember(t.id) { mutableStateOf<Long?>(t.durationMs / 1000) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelField(name, { name = it.take(24) }, Modifier.fillMaxWidth(), singleLine = true, label = "Name")
        TimerLength(seconds, { seconds = it })
        PixelButton("Save", { seconds?.let { onSave(name, it * 1000) } }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = seconds != null, main = true)
    }
}

@Composable
internal fun StopwatchTool(model: AppModel, onUse: () -> Unit) {
    val store = model.store
    val watch = model.data.gear.stopwatch
    var now by remember { mutableLongStateOf(store.nowMillis) }
    val clipboard = LocalClipboardManager.current
    val foreground = rememberInForeground()
    LaunchedEffect(watch.running, foreground) { while (watch.running && foreground) { now = store.nowMillis; delay(50) }; now = store.nowMillis }
    val elapsed = watch.elapsedAt(now)
    val splits = GearTimers.splits(watch.laps)
    ToolBody {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(formatStopwatch(elapsed), Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineLarge, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                if (watch.running) PixelButton("Pause", { store.stopwatchPause(); onUse() }, Modifier.weight(1f), Pixel.Tone)
                else PixelButton(if (watch.accumulatedMs > 0) "Resume" else "Start", { store.stopwatchStart(); onUse() }, Modifier.weight(1f), Pixel.Tone)
                PixelButton("Lap", { store.stopwatchLap(); onUse() }, Modifier.weight(1f), Pixel.InkSoft, enabled = watch.running)
                PixelIconButton("reload", "Reset", { store.stopwatchReset() }, Pixel.InkSoft, enabled = !watch.running && (watch.accumulatedMs > 0 || watch.laps.isNotEmpty()))
            }
            if (splits.isNotEmpty()) {
                val fastest = splits.min()
                val slowest = splits.max()
                FieldLabel("Laps")
                splits.indices.reversed().forEach { i ->
                    val mark = if (splits.size > 1 && splits[i] == fastest) "  fastest" else if (splits.size > 1 && splits[i] == slowest) "  slowest" else ""
                    Text("${i + 1}.  ${formatStopwatch(splits[i])}   total ${formatStopwatch(watch.laps[i])}$mark", style = MaterialTheme.typography.bodyMedium)
                }
                PixelButton("Copy the laps", { clipboard.setText(AnnotatedString(splits.indices.joinToString("\n") { i -> "${i + 1}\t${formatStopwatch(splits[i])}\t${formatStopwatch(watch.laps[i])}" })); model.confirmFeel(Sfx.SELECT) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            }
        }
    }
}
