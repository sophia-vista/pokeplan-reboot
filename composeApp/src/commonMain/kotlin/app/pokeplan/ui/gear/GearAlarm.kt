package app.pokeplan.ui.gear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.pokeplan.app.gear.WakeAlarm
import app.pokeplan.app.gear.WakeAlarms
import app.pokeplan.app.gear.WakeSound
import app.pokeplan.app.gear.WakeTune
import app.pokeplan.app.gear.alarmKeepNext
import app.pokeplan.app.gear.alarmNew
import app.pokeplan.app.gear.alarmPutBack
import app.pokeplan.app.gear.alarmRemove
import app.pokeplan.app.gear.alarmSet
import app.pokeplan.app.gear.alarmSkipNext
import app.pokeplan.app.gear.alarmTurn
import app.pokeplan.app.gear.alarmsSettle
import app.pokeplan.app.gear.clockZone
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.screens.BlockedLine
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.screens.formDraft
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.theme.ChoiceRow
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelToggle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.ToggleRow
import app.pokeplan.ui.theme.pixelFrame
import app.pokeplan.ui.titleCased
import app.pokeplan.ui.world.FactRow
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalTime

internal const val NEW_ALARM = "new"
private const val FOUND_SHOWN = 30
private val FIRST_TIME = LocalTime(7, 0)
private val TIME_BOX = 96.dp

@Composable
private fun rememberNow(model: AppModel, each: Long = 1_000): Long {
    val store = model.store
    var now by remember { mutableLongStateOf(store.nowMillis) }
    val foreground = rememberInForeground()
    LaunchedEffect(foreground) {
        while (foreground) {
            now = store.nowMillis
            store.alarmsSettle()
            delay(each)
        }
    }
    return now
}

@Composable
internal fun AlarmTool(model: AppModel, onUse: () -> Unit, onOpen: (String) -> Unit) {
    val store = model.store
    val now = rememberNow(model)
    val alarms = model.data.gear.alarms
    val today = now.toLocalDateTime(store.clockZone).date
    val snoozed = remember(now) { model.phone?.snoozedAlarms.orEmpty() }
    AlarmsBlocked(model, alarms.any { it.on })
    val next = alarms.mapNotNull { WakeAlarms.next(it, now, store.clockZone) }.minOrNull()
    Text(
        if (next != null) AlarmWords.ringsIn(next - now) else if (alarms.isEmpty()) "No alarm yet" else "No alarm is on",
        style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
    )
    if (alarms.isNotEmpty()) Column {
        Rule()
        alarms.forEach { alarm ->
            AlarmRow(
                model, alarm,
                AlarmWords.whenIt(alarm, today, snoozed[alarm.id]?.toLocalDateTime(store.clockZone)?.time, WakeAlarms.skipping(alarm, now, store.clockZone)),
                { onOpen(alarm.id) },
            ) { store.alarmTurn(alarm.id, it); onUse() }
        }
    }
    val room = alarms.size < WakeAlarms.MAX_ALARMS
    PixelButton("Add alarm", { onOpen(NEW_ALARM) }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = room, main = true)
    if (!room) Text("That is ${WakeAlarms.MAX_ALARMS} alarms, the most", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
}

@Composable
private fun AlarmRow(model: AppModel, alarm: WakeAlarm, detail: String, onOpen: () -> Unit, onTurn: (Boolean) -> Unit) {
    val time = AppFormats.time(alarm.time)
    val ink = if (alarm.on) Pixel.Ink else Pixel.InkSoft
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).rowTap("Change this alarm", onClick = onOpen).padding(vertical = Spacing.M),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            WakerFace(waker(model, alarm.pokemonId))
            Column {
                Text(time, style = MaterialTheme.typography.headlineSmall, color = ink)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
        Box(
            Modifier.defaultMinSize(minWidth = Spacing.Target, minHeight = Spacing.Target)
                .toggleable(value = alarm.on, role = Role.Switch, onValueChange = { model.effect(Sfx.SELECT); onTurn(it) })
                .semantics { contentDescription = "Alarm at $time" },
            contentAlignment = Alignment.CenterEnd,
        ) { PixelToggle(alarm.on) }
    }
    Rule()
}

private fun waker(model: AppModel, id: String?): OwnedPokemon? =
    id?.let { chosen -> model.data.player.pokemon.firstOrNull { it.id == chosen } } ?: model.data.player.buddy

@Composable
private fun WakerFace(p: OwnedPokemon?) {
    if (p != null) Portrait(p.shownForm.id, p.isShiny, p.nickname, size = pagePortraitSize(), cosmetic = CosmeticForms.artKey(p))
}

@Composable
private fun AlarmsBlocked(model: AppModel, on: Boolean) {
    val phone = model.phone ?: return
    var looks by remember { mutableStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { looks++ }
    if (!on) return
    val blocks = remember(looks) {
        listOfNotNull(
            if (!phone.exactAlarms) Block("Your phone may ring late.") { phone.allowExactAlarms() } else null,
            if (!phone.notificationsAllowed) Block("Your phone blocks notifications.") { phone.openNotificationSettings() } else null,
            if (!phone.fullScreenAlarms) Block("Alarms can't fill a locked screen.") { phone.allowFullScreenAlarms() } else null,
        )
    }
    blocks.forEach { b -> BlockedLine(b.text, b.allow) }
    if (phone.alarmVolumeOff) Text("Your phone's alarm volume is off.", style = MaterialTheme.typography.bodyLarge, color = Pixel.Danger)
}

private class Block(val text: String, val allow: () -> Unit)

private enum class AlarmPart { WAKER, SOUND, LOUDER, SNOOZE }

@Composable
internal fun AlarmPage(model: AppModel, id: String, onClose: () -> Unit) {
    val store = model.store
    val now = rememberNow(model)
    val zone = store.clockZone
    val saved = model.data.gear.alarms.firstOrNull { it.id == id }
    val draft = model.formDraft("gear:alarm:$id")
    val leave = draft.then(onClose)
    var alarm by draft.kept("alarm") { mutableStateOf(saved ?: store.alarmNew(FIRST_TIME)) }
    var part by remember { mutableStateOf<AlarmPart?>(null) }
    var typed by remember { mutableStateOf<LocalTime?>(alarm.time) }
    SectionScaffold("Alarm", null, leave, color = ModuleAccent.GEAR.header) {
        TimeBoxes(alarm.time, { t -> typed = t; if (t != null) alarm = alarm.copy(time = t) })
        if (typed == null) Text("That is no time of day", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            AppFormats.display.week().forEach { d ->
                TabButton(
                    dayNames[d.ordinal].take(1), d in alarm.days, { alarm = alarm.copy(days = if (d in alarm.days) alarm.days - d else alarm.days + d) },
                    Modifier.weight(1f).semantics { contentDescription = d.titleCased }, key = Pixel.Tone, role = Role.Checkbox, horizontal = 0.dp,
                )
            }
        }
        Text(
            AlarmWords.rings(WakeAlarms.turned(alarm, on = true, now, zone), now.toLocalDateTime(zone).date),
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        Column {
            Rule()
            val wakes = waker(model, alarm.pokemonId)
            FactRow("Wakes you", value = wakes?.nickname.orEmpty(), trail = { WakerFace(wakes) }, chevron = true, onClick = { part = AlarmPart.WAKER })
            Column(Modifier.padding(vertical = Spacing.S)) {
                PixelField(
                    alarm.name, { alarm = alarm.copy(name = it.take(WakeAlarms.MAX_NAME)) }, Modifier.fillMaxWidth(), singleLine = true, label = "Name",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
            Rule()
            FactRow("Sound", value = AlarmWords.sound(alarm), chevron = true, onClick = { part = AlarmPart.SOUND })
            FactRow("Gets louder", value = AlarmWords.louder(alarm.growSeconds), chevron = true, onClick = { part = AlarmPart.LOUDER })
            FactRow("Snooze", value = AlarmWords.snooze(alarm.snoozeMinutes, alarm.snoozeTimes), chevron = true, onClick = { part = AlarmPart.SNOOZE })
            ToggleRow("Vibrate", alarm.vibrate) { alarm = alarm.copy(vibrate = it) }
            Rule()
        }
        PixelButton("Save", {
            if (store.alarmSet(alarm.copy(skip = null))) {
                val at = model.data.gear.alarms.firstOrNull { it.id == alarm.id }?.let { WakeAlarms.next(it, store.nowMillis, zone) }
                model.saved(if (at != null) "${AlarmWords.ringsIn(at - store.nowMillis)}." else "Saved.")
                leave()
            }
        }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = typed != null, main = true)
        if (saved != null) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (saved.on && !saved.once) {
                val skips = WakeAlarms.skipping(saved, now, zone)
                PixelButton(if (skips) "Ring next time" else "Skip next", {
                    if (skips) store.alarmKeepNext(id) else store.alarmSkipNext(id)
                    model.saved(if (skips) "It rings again." else "It skips one time.")
                    leave()
                }, Modifier.weight(1f), Pixel.InkSoft)
            }
            PixelButton("Delete", {
                store.alarmRemove(id)
                model.done("Deleted the alarm") { store.alarmPutBack(saved) }
                leave()
            }, Modifier.weight(1f), Pixel.InkSoft)
        }
    }
    val close = { part = null }
    when (part) {
        AlarmPart.WAKER -> WakerSheet(model, alarm.pokemonId, close) { alarm = alarm.copy(pokemonId = it); close() }
        AlarmPart.SOUND -> SoundSheet(model, alarm, close) { alarm = it }
        AlarmPart.LOUDER -> ChoiceSheet("Gets louder", WakeAlarms.GROW_SECONDS, alarm.growSeconds, { AlarmWords.louder(it) }, close) { alarm = alarm.copy(growSeconds = it); close() }
        AlarmPart.SNOOZE -> SnoozeSheet(alarm, close) { alarm = it }
        null -> Unit
    }
}

@Composable
private fun TimeBoxes(time: LocalTime, onChange: (LocalTime?) -> Unit) {
    val hour12 = AppFormats.hour12
    val start = remember(hour12) { TypedTime(time, hour12) }
    var hours by remember(hour12) { mutableStateOf(TextFieldValue(start.hours)) }
    var minutes by remember(hour12) { mutableStateOf(TextFieldValue(start.minutes)) }
    var pm by remember(hour12) { mutableStateOf(start.pm) }
    val toMinutes = remember { FocusRequester() }
    fun read() = onChange(TypedTime.read(hours.text, minutes.text, pm, hour12))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Spacing.S, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        TimeBox(hours, "Hour", Modifier) { next ->
            val filled = next.text.length == 2 && next.text != hours.text
            hours = next
            read()
            if (filled) toMinutes.requestFocus()
        }
        Text(":", style = MaterialTheme.typography.displaySmall)
        TimeBox(minutes, "Minute", Modifier.focusRequester(toMinutes)) { minutes = it; read() }
        if (hour12) Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            TabButton("AM", !pm, { pm = false; read() }, key = Pixel.Tone)
            TabButton("PM", pm, { pm = true; read() }, key = Pixel.Tone)
        }
    }
}

@Composable
private fun TimeBox(value: TextFieldValue, label: String, modifier: Modifier, onChange: (TextFieldValue) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    LaunchedEffect(focused) { if (focused) onChange(value.copy(selection = TextRange(0, value.text.length))) }
    BasicTextField(
        value, { next -> onChange(next.copy(text = next.text.filter(Char::isDigit).take(2))) },
        modifier.width(TIME_BOX).pixelFrame(Pixel.Panel, if (focused) Pixel.Blue else Pixel.InkSoft).padding(vertical = Spacing.M).semantics { contentDescription = label },
        textStyle = MaterialTheme.typography.displaySmall.copy(color = Pixel.Ink, textAlign = TextAlign.Center), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), cursorBrush = SolidColor(Pixel.Blue), interactionSource = interaction,
    )
}

@Composable
private fun <T> ChoiceSheet(title: String, options: List<T>, selected: T, label: (T) -> String, onClose: () -> Unit, onPick: (T) -> Unit) = NavSheet(title, onClose) {
    options.forEach { o -> ChoiceRow(selected = o == selected, onClick = { onPick(o) }) { Text(label(o), style = MaterialTheme.typography.bodyLarge) } }
}

@Composable
private fun SnoozeSheet(alarm: WakeAlarm, onClose: () -> Unit, onPick: (WakeAlarm) -> Unit) = NavSheet("Snooze", onClose) {
    WakeAlarms.SNOOZE_MINUTES.forEach { m ->
        ChoiceRow(selected = m == alarm.snoozeMinutes, onClick = { onPick(alarm.copy(snoozeMinutes = m)) }) { Text(if (m == 0) "Off" else "$m min", style = MaterialTheme.typography.bodyLarge) }
    }
    if (alarm.snoozeMinutes > 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        WakeAlarms.SNOOZE_TIMES.forEach { n -> TabButton(AlarmWords.times(n), n == alarm.snoozeTimes, { onPick(alarm.copy(snoozeTimes = n)) }, Modifier.weight(1f), key = Pixel.Tone, horizontal = 0.dp) }
    }
    PixelButton("Done", onClose, Modifier.fillMaxWidth(), Pixel.Tone, main = true)
}

@Composable
private fun SoundSheet(model: AppModel, alarm: WakeAlarm, onClose: () -> Unit, onPick: (WakeAlarm) -> Unit) = NavSheet("Sound", onClose) {
    ChoiceRow(selected = alarm.sound == WakeSound.CRY, onClick = { waker(model, alarm.pokemonId)?.let { model.cry(it) }; onPick(alarm.copy(sound = WakeSound.CRY)) }) {
        Text("Its cry", style = MaterialTheme.typography.bodyLarge)
    }
    WakeTune.entries.forEach { tune ->
        ChoiceRow(selected = alarm.sound == WakeSound.TUNE && alarm.tune == tune, onClick = {
            Sfx.entries.firstOrNull { it.file == tune.file }?.let(model::effect)
            onPick(alarm.copy(sound = WakeSound.TUNE, tune = tune))
        }) { Text(tune.label, style = MaterialTheme.typography.bodyLarge) }
    }
    ChoiceRow(selected = alarm.sound == WakeSound.PHONE, onClick = { onPick(alarm.copy(sound = WakeSound.PHONE)) }) { Text("The phone's own", style = MaterialTheme.typography.bodyLarge) }
    PixelButton("Done", onClose, Modifier.fillMaxWidth(), Pixel.Tone, main = true)
}

@Composable
private fun WakerSheet(model: AppModel, selected: String?, onClose: () -> Unit, onPick: (String?) -> Unit) = NavSheet("Wakes you", onClose) {
    val player = model.data.player
    var query by remember { mutableStateOf("") }
    val named = query.trim()
    val chosen = player.pokemon.firstOrNull { it.id == selected }
    val shown = if (named.isEmpty()) (listOfNotNull(chosen) + player.party).distinctBy { it.id } else player.pokemon.filter { it.nickname.contains(named, ignoreCase = true) || it.species.name.contains(named, ignoreCase = true) }.take(FOUND_SHOWN)
    PixelField(query, { query = it.take(24) }, Modifier.fillMaxWidth(), singleLine = true, placeholder = "Search your Pokémon")
    if (named.isEmpty()) ChoiceRow(selected = chosen == null, onClick = { onPick(null) }, lead = { WakerFace(player.buddy) }) {
        Column {
            Text("Your buddy", style = MaterialTheme.typography.bodyLarge)
            Text("Changes when your buddy does", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    shown.forEach { p ->
        ChoiceRow(selected = p.id == selected, onClick = { onPick(p.id) }, lead = { WakerFace(p) }) { Text("${p.nickname}, level ${p.level}", style = MaterialTheme.typography.bodyLarge) }
    }
    if (named.isNotEmpty() && shown.isEmpty()) Text("No Pokémon by that name", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
}
