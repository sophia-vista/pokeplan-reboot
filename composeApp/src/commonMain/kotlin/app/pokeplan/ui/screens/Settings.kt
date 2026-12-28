package app.pokeplan.ui.screens

import app.pokeplan.app.ModulesInUse
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.heal.HealKinds
import app.pokeplan.mint.MintKinds
import app.pokeplan.link.LinkKinds
import app.pokeplan.ui.care.openInMe
import androidx.compose.runtime.key
import app.pokeplan.base.BaseKinds
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.titleCased
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.HoldToConfirm
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.PixelSlider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalTime
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import kotlinx.datetime.toLocalDateTime
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import app.pokeplan.app.ThemeMode
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.padding
import kotlinx.datetime.DayOfWeek
import app.pokeplan.ui.theme.Spacing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.ui.unit.DpSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.input.PasswordVisualTransformation
import app.pokeplan.app.world.worldRestart
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.semantics.Role
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.PixelToggle
import app.pokeplan.ui.theme.focusRing
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.core.reward.Feature
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.plan.DeviceCalendar
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.AppVersion
import app.pokeplan.ui.display
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.LoadingOverlay
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Notice
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.updates.UpdateRelease
import app.pokeplan.ui.updates.updateSize

@Composable
internal fun SettingsSection(title: String = "", caption: String = "", glyph: String? = null, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    TextBox(modifier) {
        Column(Modifier.fillMaxWidth()) {
            if (title.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (glyph != null) app.pokeplan.ui.Glyph(glyph, Pixel.Ink, description = null)
                PixelTitle(title, Modifier.semantics { heading() })
            }
            if (caption.isNotEmpty()) {
                if (title.isNotEmpty()) Spacer(Modifier.height(Spacing.XS))
                Text(caption, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            if (title.isNotEmpty() || caption.isNotEmpty()) Spacer(Modifier.height(Spacing.S))
            BoxRows(content)
        }
    }
}

@Composable
internal fun BoxRows(content: @Composable () -> Unit) {
    val line = Pixel.Border.copy(alpha = 0.6f)
    val lines = remember { mutableListOf<Int>() }
    Layout(
        content,
        Modifier.fillMaxWidth().drawBehind {
            lines.forEach { y -> drawRect(line, Offset(0f, y.toFloat()), Size(size.width, Sizes.Hairline.roundToPx().toFloat())) }
        },
    ) { measurables, constraints ->
        val rows = measurables.map { it.measure(constraints.copy(minHeight = 0)) }.filter { it.height > 0 }
        val gap = Sizes.Hairline.roundToPx()
        layout(constraints.maxWidth, rows.sumOf { it.height } + gap * (rows.size - 1).coerceAtLeast(0)) {
            lines.clear()
            var y = 0
            rows.forEachIndexed { i, row ->
                if (i > 0) {
                    lines.add(y)
                    y += gap
                }
                row.place(0, y)
                y += row.height
            }
        }
    }
}

@Composable
internal fun SettingBlock(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { content() }
}

@Composable
internal fun SettingSwitch(label: String, on: Boolean, detail: String? = null, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).focusRing(DialogueShape)
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = Spacing.S),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        PixelToggle(on)
    }
}

@Composable
private fun <T> PickLine(label: String, choices: List<T>, chosen: T, words: (T) -> String, accent: Color = Pixel.Tone, value: String = words(chosen), guard: (() -> Unit) -> Unit = { it() }, onPick: (T) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        MeLine(label, value) { if (choosing) choosing = false else guard { choosing = true } }
        if (choosing) SettingBlock { PixelChoice(choices, chosen, { c -> c?.let(words) ?: "" }, { c -> if (c != null) { onPick(c); choosing = false } }, label = label, key = accent) }
    }
}

@Composable
private fun OpenLine(label: String, value: String, guard: (() -> Unit) -> Unit = { it() }, content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        MeLine(label, value) { if (open) open = false else guard { open = true } }
        if (open) SettingBlock(content)
    }
}

private fun unlockFirst(model: AppModel, locked: Boolean): (() -> Unit) -> Unit = { action ->
    val gate = model.gate
    if (!locked || gate == null || !gate.available()) action() else gate.authenticate { ok -> if (ok) action() }
}

private fun healLocked(model: AppModel) = Module.HEAL.name in model.data.settings.lockedModules

private fun mintLocked(model: AppModel) = model.mintData.settings.gate || Module.MINT.name in model.data.settings.lockedModules

@Composable
internal fun LookSettings(model: AppModel) {
    val store = model.store
    val settings = model.data.settings
    SettingsSection("Look") {
        PickLine("Theme", ThemeMode.entries.toList(), settings.theme, { it.label }) { mode -> store.changeSettings { s -> s.copy(theme = mode) } }
        val background = app.pokeplan.ui.AppBackgrounds.firstOrNull { it.first == settings.appBackground }?.second ?: "Day"
        OpenLine("Background", background) {
            app.pokeplan.ui.BackgroundChoices(settings.appBackground, store.now.hour, store.now.minute, Pixel.dark) { name -> store.changeSettings { s -> s.copy(appBackground = name) } }
        }
        PickLine("Long text", listOf(false, true), settings.plainLongText, { if (it) "Plain letters" else "Pixel letters" }) { plain -> store.changeSettings { s -> s.copy(plainLongText = plain) } }
        SettingSwitch("Reduce motion", settings.reduceMotion, "Also stops the moving floors") { store.changeSettings { s -> s.copy(reduceMotion = it) } }
        SettingSwitch("Stop animations on battery saver", settings.stillOnBatterySaver, "Turn off to keep them moving") { store.changeSettings { s -> s.copy(stillOnBatterySaver = it) } }
        TrainerNameLine(model)
    }
    SettingsSection("Sound") {
        SettingSwitch("Sound", settings.sound, "Always silent in calls and on vibrate") { store.changeSettings { s -> s.copy(sound = it) } }
        VolumeRow("Sound effects", settings.effectsVolume) { v -> store.changeSettings { s -> s.copy(effectsVolume = v, sound = true) } }
        VolumeRow("Pokémon cries", if (settings.criesVolume < 0) settings.effectsVolume else settings.criesVolume) { v -> store.changeSettings { s -> s.copy(criesVolume = v, sound = true) } }
        SettingSwitch("Town calls", settings.townCalls, "Pokémon calling out on Home") { store.changeSettings { s -> s.copy(townCalls = it) } }
        SettingSwitch("Vibration", settings.haptics) { store.changeSettings { s -> s.copy(haptics = it) } }
    }
}

@Composable
private fun TrainerNameLine(model: AppModel) {
    val store = model.store
    OpenLine("Trainer name", model.data.trainerName) {
        var name by remember { mutableStateOf(model.data.trainerName) }
        val saveName by rememberUpdatedState { if (name.isNotBlank() && name.trim() != model.data.trainerName) store.rename(name) }
        DisposableEffect(Unit) { onDispose { saveName() } }
        PixelField(
            name, { name = it.take(24) }, Modifier.fillMaxWidth(), label = "Name", singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { saveName() }),
        )
    }
}

@Composable
internal fun UnitSettings(model: AppModel) {
    val store = model.store
    val settings = model.data.settings
    SettingsSection("Date and time") {
        PickLine("Week starts on", weekStartChoices, settings.weekStart, { it.titleCased }) { day -> store.changeSettings { s -> s.withWeekStart(day) } }
        PickLine("Clock", listOf(false, true), settings.clock12Hour, { if (it) "12 hours" else "24 hours" }) { twelve -> store.changeSettings { s -> s.copy(clock12Hour = twelve) } }
        val pattern = app.pokeplan.kit.DatePattern.resolve(settings.dateFormat)
        OpenLine("Date style", app.pokeplan.kit.DatePattern.format(store.today, pattern)) { DateFormatField(model) }
    }
    SettingsSection("Units") {
        PickLine("Weight", listOf("kg", "lb"), model.healData.settings.weightUnit, { it }, ModuleAccent.HEAL.accent, guard = unlockFirst(model, healLocked(model))) { model.heal.setWeightUnit(it) }
        model.launcher?.let { launcher ->
            var prefs by remember { mutableStateOf(launcher.prefs()) }
            androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { prefs = launcher.prefs() }
            PickLine("Temperature", listOf(false, true), prefs.fahrenheit, { if (it) "°F" else "°C" }) { f ->
                prefs = launcher.prefs().withFahrenheit(f)
                app.pokeplan.ui.AppFormats.fahrenheit = f
                launcher.save(prefs)
            }
        }
        OpenLine("Currency", model.mintData.settings.currency, guard = unlockFirst(model, mintLocked(model))) {
            PixelDropdown(app.pokeplan.mint.Money.common, model.mintData.settings.currency, { it ?: "" }, { c -> if (c != null) model.mint.setCurrency(c) }, Modifier.fillMaxWidth(), key = ModuleAccent.MINT.accent, label = "Currency")
        }
    }
}

/** The date format, typed (`dd/MM/yyyy`) and used by every module; a few common ones are one tap away. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun DateFormatField(model: AppModel) {
    val store = model.store
    val pattern = app.pokeplan.kit.DatePattern.resolve(model.data.settings.dateFormat)
    TypedValueField(
        pattern, { p -> if (p != null) store.changeSettings { s -> s.copy(dateFormat = p) } },
        { text -> text.trim().ifEmpty { null } }, { it },
        placeholder = "dd/MM/yyyy", takes = "Type a format such as dd/MM/yyyy",
        modifier = Modifier.fillMaxWidth(), label = "Date format",
        reject = { app.pokeplan.kit.DatePattern.check(it) },
    )
    Text(
        "Today: ${app.pokeplan.kit.DatePattern.format(store.today, pattern)}",
        style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        app.pokeplan.kit.DatePattern.examples.forEach { example ->
            TabButton(app.pokeplan.kit.DatePattern.format(store.today, example), example == pattern, { store.changeSettings { s -> s.copy(dateFormat = example) } })
        }
    }
}

private val weekStartChoices = listOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.SATURDAY)

@Composable
internal fun ModulesSettings(model: AppModel) {
    val store = model.store
    val settings = model.data.settings
    val gate = model.gate
    val canLock = gate != null && (gate.available() || settings.lockedModules.isNotEmpty() || model.mintData.settings.gate)
    var refused by remember { mutableStateOf(false) }
    SettingsSection {
        hideableModules.forEach { m ->
            val used = m.name !in ModulesInUse.hidden(settings.hiddenModules)
            val locked = if (m == Module.MINT) model.mintData.settings.gate else m.name in settings.lockedModules
            SettingBlock {
                Accordion(m.label, summary = listOfNotNull(if (used) null else "Off", if (locked) "Locked" else null).joinToString(", ").ifEmpty { null }) {
                    BoxRows {
                        SettingSwitch("Use ${m.label}", used) { use ->
                            val next = hiddenAfter(settings.hiddenModules, m, use)
                            refused = !use && m.name !in next
                            store.changeSettings { s -> s.copy(hiddenModules = next) }
                        }
                        if (!used && app.pokeplan.app.reminders.ReminderModule.entries.any { it.name == m.name }) SettingSwitch("Mute ${m.label} reminders", m.name in settings.mutedModules) { mute ->
                            store.changeSettings { s -> s.copy(mutedModules = if (mute) s.mutedModules + m.name else s.mutedModules - m.name) }
                        }
                        rewardModules(model).firstOrNull { it.name == m.name }?.let { life ->
                            SettingSwitch("${m.label} rewards", app.pokeplan.ui.pokemon.rewardsOn(model, life)) { setRewards(model, life, it) }
                        }
                        if (canLock) ModuleLock(model, m)
                    }
                }
            }
        }
        PrivacySettings(model)
    }
    if (refused) Text("Keep at least one module.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    if (!canLock) Text("No screen lock on this phone", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    SettingsSection("Home shows") {
        HomeBlock.entries.forEach { block ->
            SettingSwitch(block.label, block.name !in settings.hiddenHomeBlocks) { show ->
                store.changeSettings { s -> s.copy(hiddenHomeBlocks = if (show) s.hiddenHomeBlocks - block.name else s.hiddenHomeBlocks + block.name) }
            }
        }
    }
}

@Composable
private fun ModuleLock(model: AppModel, m: Module) {
    val gate = model.gate ?: return
    if (m == Module.MINT) {
        SettingSwitch("Lock ${m.label}", model.mintData.settings.gate) { want ->
            if (!want) model.mint.setGate(false)
            else gate.authenticate { ok -> if (ok) { model.mint.setGate(true); model.moduleUnlockedAt[Module.MINT.name] = model.store.nowMillis } }
        }
    } else if (m in gateableModules) {
        SettingSwitch("Lock ${m.label}", m.name in model.data.settings.lockedModules) { want ->
            fun set(value: Boolean) = model.store.changeSettings { s -> s.copy(lockedModules = if (value) s.lockedModules + m.name else s.lockedModules - m.name) }
            if (!want) set(false)
            else gate.authenticate { ok -> if (ok) { set(true); model.moduleUnlockedAt[m.name] = model.store.nowMillis } }
        }
    }
}

private fun rewardModules(model: AppModel) = app.pokeplan.core.life.LifeModule.entries.filter { rewardsReady(model, it) }

internal fun notificationsOn(model: AppModel): Int = listOf(
    model.data.settings.reminders,
    model.data.settings.worldJobAlerts || model.data.settings.worldNewsAlerts,
    model.careData.settings.reminders,
    model.healData.settings.reminders,
    model.mintData.settings.billReminders,
    model.baseData.settings.reminders,
    model.linkData.settings.reminders,
).count { it }

internal fun namingModules(model: AppModel): List<Module> = listOfNotNull(
    Module.MINT.takeIf { model.mintData.settings.billReminderNames },
    Module.BASE.takeIf { model.baseData.settings.reminderNames },
    Module.LINK.takeIf { model.linkData.settings.reminderNames },
)

internal fun setNotificationNames(model: AppModel, on: Boolean) {
    model.mint.setBillReminderNames(on)
    model.base.setReminderNames(on)
    model.link.setReminderNames(on)
}

@Composable
internal fun NotificationSettings(model: AppModel) {
    val store = model.store
    val settings = model.data.settings
    val phone = model.phone
    phone?.let {
        var notify by remember { mutableStateOf(it.notificationsAllowed) }
        var exact by remember { mutableStateOf(it.exactAlarms) }
        androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { notify = it.notificationsAllowed; exact = it.exactAlarms }
        if (!notify) BlockedLine("Your phone blocks notifications.") { it.openNotificationSettings() }
        if (!exact) BlockedLine("Your phone blocks exact alarms.") { it.allowExactAlarms() }
    }
    SettingsSection("All modules") {
        val naming = namingModules(model)
        SettingSwitch(
            "Names in notifications", naming.isNotEmpty(),
            if (naming.size in 1..2) "On for ${naming.joinToString(" and ") { it.label }} only" else null,
        ) { setNotificationNames(model, it) }
        OpenLine("Quiet hours", "${app.pokeplan.ui.AppFormats.time(settings.quietHours.start)} to ${app.pokeplan.ui.AppFormats.time(settings.quietHours.end)}") {
            PixelTimeField(
                settings.quietHours.start, { t -> t?.let { store.changeSettings { s -> s.copy(quietHours = s.quietHours.copy(start = it)) } } },
                Pixel.Tone, label = "Quiet from",
            )
            PixelTimeField(
                settings.quietHours.end, { t -> t?.let { store.changeSettings { s -> s.copy(quietHours = s.quietHours.copy(end = it)) } } },
                Pixel.Tone, label = "Quiet until",
            )
        }
        SettingSwitch("Evening reminder", settings.streakReminder) { store.changeSettings { s -> s.copy(streakReminder = it) } }
        if (settings.streakReminder) PickLine("Evening reminder at", (0..23).toList(), settings.streakReminderHour, { hourText(it) }) { h -> store.changeSettings { s -> s.copy(streakReminderHour = h) } }
        SettingSwitch("Weekly recap", settings.weeklyRecap) { store.changeSettings { s -> s.copy(weeklyRecap = it) } }
    }
    SettingsSection("Modules") {
        NotifyRow("Plan", settings.reminders, { on -> store.changeSettings { s -> s.copy(reminders = on) } }) {
            if (settings.reminders) SettingSwitch("Repeat until answered", settings.repeatReminders) { store.changeSettings { s -> s.copy(repeatReminders = it) } }
            SettingSwitch("Focus halfway alert", settings.focusHalfway) { store.changeSettings { s -> s.copy(focusHalfway = it) } }
            SettingSwitch("Focus end alert", settings.focusEnd) { store.changeSettings { s -> s.copy(focusEnd = it) } }
            if (phone?.canSilence == true) {
                SettingSwitch("Do Not Disturb during Focus", settings.focusSilence) { on ->
                    if (on && !phone.silenceAllowed) phone.allowSilence()
                    store.changeSettings { s -> s.copy(focusSilence = on) }
                }
                var allowed by remember { mutableStateOf(phone.silenceAllowed) }
                androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { allowed = phone.silenceAllowed }
                if (settings.focusSilence && !allowed) BlockedLine("Your phone has not allowed it yet.") { phone.allowSilence() }
            }
        }
        NotifyRow("Care", model.careData.settings.reminders, { on -> model.care.changeSettings { it.copy(reminders = on) } }) {
            val checkIn = model.careData.settings.checkInAt
            SettingSwitch("Care daily check-in", checkIn != null) { on -> model.care.changeSettings { it.copy(checkInAt = if (on) LocalTime(20, 0) else null) } }
            if (checkIn != null) OpenLine("Check-in time", app.pokeplan.ui.AppFormats.time(checkIn)) {
                PixelTimeField(checkIn, { at -> at?.let { t -> model.care.changeSettings { s -> s.copy(checkInAt = t) } } }, ModuleAccent.CARE.accent, label = "Check-in time")
            }
        }
        NotifyRow(
            "Heal", model.healData.settings.reminders, { model.heal.setReminders(it) },
            if (model.healData.settings.reminders) ({
                val times = model.healData.settings.hydrationReminders
                val locked = healLocked(model)
                OpenLine("Water reminder times", if (locked) "Locked" else if (times.isEmpty()) "None" else "${times.size}", unlockFirst(model, locked)) {
                    app.pokeplan.ui.heal.WaterReminderTimes(model)
                }
            }) else null,
        )
        NotifyRow(
            "Mint", model.mintData.settings.billReminders, { model.mint.setBillReminders(it) },
            if (model.mintData.settings.billReminders) ({
                val early = listOf(0 to "On the day", 1 to "1 day before", 2 to "2 days before", 3 to "3 days before", 7 to "A week before")
                PickLine("How early for bills", early.map { it.first }, model.mintData.settings.billReminderDays, { d -> early.firstOrNull { it.first == d }?.second ?: "$d days before" }, ModuleAccent.MINT.accent) { model.mint.setBillReminderDays(it) }
                PickLine("Mint reminder time", reminderHours, model.mintData.settings.billReminderHour, { hourText(it) }, ModuleAccent.MINT.accent) { model.mint.setBillReminderHour(it) }
            }) else null,
        )
        NotifyRow(
            "Base", model.baseData.settings.reminders, { model.base.setReminders(it) },
            if (model.baseData.settings.reminders) ({
                PickLine("Base reminder time", reminderHours, model.baseData.settings.reminderHour, { hourText(it) }, ModuleAccent.BASE.accent) { model.base.setReminderHour(it) }
            }) else null,
        )
        NotifyRow(
            "Link", model.linkData.settings.reminders, { model.link.setReminders(it) },
            if (model.linkData.settings.reminders) ({
                PickLine("Link reminder time", reminderHours, model.linkData.settings.reminderHour, { hourText(it) }, ModuleAccent.LINK.accent) { model.link.setReminderHour(it) }
            }) else null,
        )
        NotifyRow("World", settings.worldJobAlerts || settings.worldNewsAlerts, { on -> store.changeSettings { s -> s.copy(worldJobAlerts = on, worldNewsAlerts = on) } }) {
            SettingSwitch("World job alert", settings.worldJobAlerts) { store.changeSettings { s -> s.copy(worldJobAlerts = it) } }
            SettingSwitch("World news", settings.worldNewsAlerts) { store.changeSettings { s -> s.copy(worldNewsAlerts = it) } }
        }
    }
}

@Composable
private fun NotifyRow(label: String, on: Boolean, onChange: (Boolean) -> Unit, times: (@Composable () -> Unit)?) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.S), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Row(
            Modifier.weight(1f).defaultMinSize(minHeight = Spacing.Target).focusRing(DialogueShape)
                .then(if (times == null) Modifier else Modifier.rowTap(if (open) "Hide $label times" else "Show $label times") { open = !open }),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (times != null) app.pokeplan.ui.Glyph(if (open) "chevron-down" else "chevron-right", Pixel.InkSoft, size = Spacing.L)
        }
        Box(
            Modifier.defaultMinSize(minWidth = Spacing.Target, minHeight = Spacing.Target).focusRing(DialogueShape)
                .toggleable(value = on, role = Role.Switch, onValueChange = onChange)
                .semantics { contentDescription = "$label notifications" },
            contentAlignment = Alignment.Center,
        ) { PixelToggle(on) }
    }
    if (open && times != null) Column(Modifier.fillMaxWidth().padding(start = Spacing.L)) { BoxRows(times) }
    }
}

private val reminderHours = listOf(8, 9, 12, 18, 20)

@Composable
internal fun InMe(model: AppModel, notifications: String, rewards: Boolean?, locked: Boolean?) {
    SettingsSection("In Me", "These are set for all modules together.") {
        MeLine("Notifications", notifications) { openInMe(model, "NOTIFICATIONS") }
        if (rewards != null) {
            MeLine("Pokémon rewards", if (rewards) "On" else "Off") { openInMe(model, "REWARDS") }
        }
        if (locked != null && model.gate != null) {
            MeLine("Lock", if (locked) "On" else "Off") { openInMe(model, "PRIVACY") }
        }
    }
}

@Composable
private fun BlockedLine(text: String, allow: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = Pixel.Danger)
        PixelButton("Allow", allow, color = Pixel.Tone, compact = true)
    }
}

@Composable
private fun PrivacySettings(model: AppModel) {
    SettingSwitch("Hide amounts", model.mintData.settings.hideValues) { hide ->
        if (hide) model.mint.setHideValues(true)
        else unlockFirst(model, mintLocked(model))({ model.mint.setHideValues(false) })
    }
}

@Composable
internal fun CalendarsCard(model: AppModel) {
    val source = model.calendars ?: return
    var permitted by remember { mutableStateOf(source.permitted()) }
    var calendars by remember { mutableStateOf<List<DeviceCalendar>?>(null) }
    LaunchedEffect(permitted) { if (permitted) calendars = withContext(Dispatchers.Default) { source.calendars() } }
    val shown = model.data.shownCalendars

    SettingsSection("Calendars", glyph = "calendar") {
        val list = calendars
        when {
            !permitted -> SettingBlock { PixelButton("Choose calendars", { source.requestPermission { permitted = it } }, Modifier.fillMaxWidth(), Pixel.Tone, compact = true) }
            list == null -> Unit
            list.isEmpty() -> SettingBlock { Text("No calendars on this phone yet.", style = MaterialTheme.typography.bodyMedium) }
            else -> list.forEach { c ->
                val label = if (c.account.isBlank() || c.account == c.name) c.name else "${c.name}, ${c.account}"
                SettingSwitch(label, c.id in shown) { on -> model.store.setShownCalendars(if (on) shown + c.id else shown - c.id) }
            }
        }
    }
}

@Composable
internal fun OffPhoneSection(backups: app.pokeplan.app.platform.BackupAccess, nowMillis: Long, onNote: (String) -> Unit, onStaged: (app.pokeplan.app.platform.StagedBackup?, String?) -> Unit, startSetting: Boolean = false) {
    var state by remember { mutableStateOf(backups.offPhone()) }
    var setting by remember { mutableStateOf(startSetting) }
    var pass by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var shown by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var stopping by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    fun done(text: String) { busy = false; state = backups.offPhone(); onNote(text) }
    val current = state
    if (current == null || setting) {
        PixelButton(if (setting) "Not now" else "Back up off this phone", { setting = !setting; pass = ""; again = ""; shown = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (setting) {
            PassphraseField(pass, "Passphrase (at least ${backups.minPassphrase} characters)", shown) { pass = it }
            PassphraseField(again, "Passphrase again", shown, if (again.isNotEmpty() && again != pass) "The two do not match." else null) { again = it }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                PixelButton("Choose the folder", { busy = true; backups.setUpOffPhone(pass) { setting = false; pass = ""; again = ""; done(it) } }, Modifier.weight(1f), Pixel.Tone,
                    enabled = !busy && pass.length >= backups.minPassphrase && pass == again, loading = busy, compact = true)
                PixelButton(if (shown) "Hide" else "Show", { shown = !shown }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
    } else {
        val last = current.lastCopyMillis
        Text(
            "Copies go to ${current.folderName}" + (last?.let { ", last one ${backupLabel(it)}" } ?: ", none yet"),
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        val stale = last == null || nowMillis - last > 3 * 24 * 60 * 60 * 1000L
        current.problem?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) } // copy-ok: warning or legal
            ?: if (stale && last != null) Text("No copy for ${((nowMillis - last) / (24 * 60 * 60 * 1000L))} days.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning) else Unit
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("Copy now", { busy = true; backups.backUpOffPhoneNow(::done) }, Modifier.weight(1f), Pixel.Tone, enabled = !busy, loading = busy, compact = true)
            PixelButton("Restore copy", { picking = true; backups.chooseOffPhoneCopy { staged, why -> picking = false; onStaged(staged, why) } }, Modifier.weight(1f), Pixel.Warning, enabled = !busy && !picking, loading = picking, compact = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("Change folder", { setting = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton(if (stopping) "Keep copying" else "Stop", { stopping = !stopping }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        if (stopping) {
            Text("Stop copying to ${current.folderName}? The copies already there stay.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) // copy-ok: warning or legal
            PixelButton("Stop copying", { stopping = false; onNote(backups.stopOffPhone()); state = backups.offPhone() }, Modifier.fillMaxWidth(), Pixel.Warning, compact = true)
        }
    }
}

@Composable
internal fun PassphraseField(value: String, label: String, shown: Boolean, error: String? = null, onChange: (String) -> Unit) {
    PixelField(
        value, { onChange(it.take(128)) }, Modifier.fillMaxWidth(), label = label, singleLine = true, error = error,
        visualTransformation = if (shown) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    )
}

internal fun backupLabel(millis: Long): String {
    val t = kotlinx.datetime.Instant.fromEpochMilliseconds(millis).toLocalDateTime(kotlinx.datetime.TimeZone.currentSystemDefault())
    return t.date.long() + " " + app.pokeplan.ui.AppFormats.time(t.time)
}

/** The settings pages that read every module's store wait here until all five are open (13.4A). */
@Composable
internal fun AllModulesOpen(model: AppModel, content: @Composable () -> Unit) {
    LaunchedEffect(Unit) { model.openAllModules() }
    if (model.careReady && model.healReady && model.mintReady && model.baseReady && model.linkReady) content()
    else app.pokeplan.ui.theme.LoadingScreen("Settings", status = "Opening your modules…")
}

@Composable
internal fun ModuleExportsCard(model: AppModel) {
    val files = model.files ?: return
    var note by remember { mutableStateOf<String?>(null) }
    var picked by remember { mutableStateOf<Module?>(null) }
    val scope = rememberCoroutineScope()
    val today = model.store.today
    SettingsSection(modifier = Modifier.padding(top = Spacing.S)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Accordion("Export one module", summary = "6") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelButton("Plan and Pokémon", { scope.launch { val text = withContext(Dispatchers.Default) { model.store.exportJson() }; note = files.save("pokeplan-export-$today.json", text) } }, color = Pixel.InkSoft, compact = true)
                PixelButton("Care", { note = files.save("pokeplan-care-$today.json", model.care.exportJson()) }, color = Pixel.InkSoft, compact = true)
                RecordsKey(Module.HEAL, picked) { picked = it; note = null }
                RecordsKey(Module.MINT, picked) { picked = it; note = null }
                RecordsKey(Module.BASE, picked) { picked = it; note = null }
                RecordsKey(Module.LINK, picked) { picked = it; note = null }
            }
            picked?.let { m -> key(m) { ExportChoice(recordsOf(model, m), files) { note = it } } }
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            }
            }
        }
    }
}

@Composable
private fun RecordsKey(module: Module, picked: Module?, onPick: (Module?) -> Unit) {
    val on = picked == module
    PixelButton(module.label, { onPick(if (on) null else module) }, color = if (on) ModuleAccent.valueOf(module.name).accent else Pixel.InkSoft, compact = true, main = on)
}

private class Records(
    val name: String,
    val accent: Color,
    val file: String,
    val kinds: List<Pair<String, String>>,
    val export: (Int?) -> String,
    val question: (Int?) -> String,
    val erase: (Int?) -> Unit,
)

private fun recordsOf(model: AppModel, module: Module, captureErased: () -> Unit = {}): Records {
    val accent = ModuleAccent.valueOf(module.name).accent
    fun every(name: String) = "Erase every $name record? This cannot be undone."
    return when (module) {
        Module.HEAL -> HealKinds.entries.let { all ->
            Records(module.label, accent, "pokelife-heal", all.map { it.label to it.name.lowercase() },
                { i -> model.heal.export(if (i == null) all.toSet() else setOf(all[i])) },
                { i -> if (i == null) every(module.label) else "Erase all ${all[i].label.lowercase()} records? This cannot be undone." },
                { i -> if (i == null) model.heal.eraseAll() else model.heal.erase(all[i]) })
        }
        Module.MINT -> MintKinds.entries.let { all ->
            Records(module.label, accent, "pokelife-mint", all.map { it.label to it.name.lowercase() },
                { i -> model.mint.export(if (i == null) all.toSet() else setOf(all[i])) },
                { i -> when { i == null -> every(module.label); all[i] == MintKinds.ACCOUNTS -> "Erase all accounts and the records that belong to them? This cannot be undone."; else -> "Erase all ${all[i].label.lowercase()}? This cannot be undone." } },
                { i ->
                    if (i == null) model.mint.eraseAll() else model.mint.erase(all[i])
                    if (i == null || all[i] == MintKinds.ACCOUNTS || all[i] == MintKinds.TRANSACTIONS) captureErased()
                })
        }
        Module.LINK -> LinkKinds.entries.let { all ->
            Records(module.label, accent, "pokelife-link", all.map { it.label to it.name.lowercase() },
                { i -> model.link.export(if (i == null) all.toSet() else setOf(all[i])) },
                { i -> when { i == null -> every(module.label); all[i] == LinkKinds.PEOPLE -> "Erase all people, their notes, groups and connections? Dates, to dos and memories stay, with no person on them. This cannot be undone."; else -> "Erase all ${all[i].label.lowercase()}? This cannot be undone." } },
                { i -> if (i == null) model.link.eraseAll() else model.link.erase(all[i]) })
        }
        else -> BaseKinds.entries.let { all ->
            Records(module.label, accent, "pokelife-base", all.map { it.label to it.name.lowercase() },
                { i -> model.base.export(if (i == null) all.toSet() else setOf(all[i])) },
                { i -> when { i == null -> every(module.label); all[i] == BaseKinds.ASSETS -> "Erase all belongings with their maintenance and warranties? This cannot be undone."; else -> "Erase all ${all[i].label.lowercase()}? This cannot be undone." } },
                { i -> if (i == null) model.base.eraseAll() else model.base.erase(all[i]) })
        }
    }
}

@Composable
private fun KindLine(records: Records, label: String, kind: Int?, onPick: (Int?) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    val words: (Int) -> String = { i -> records.kinds.getOrNull(i)?.first ?: "Everything" }
    SettingLine(label, words(kind ?: -1), { choosing = !choosing })
    if (choosing) PixelChoice(listOf(-1) + records.kinds.indices, kind ?: -1, { words(it ?: -1) }, { i -> onPick(i?.takeIf { it >= 0 }); choosing = false }, label = label, key = records.accent)
}

@Composable
private fun ExportChoice(records: Records, files: app.pokeplan.app.platform.FileSaver, onSaved: (String) -> Unit) {
    var kind by remember { mutableStateOf<Int?>(null) }
    KindLine(records, "Which ${records.name} records", kind) { kind = it }
    PixelButton("Export ${records.name}", {
        val suffix = kind?.let { "-" + records.kinds[it].second }.orEmpty()
        onSaved(files.save("${records.file}$suffix.json", records.export(kind)))
    }, Modifier.fillMaxWidth(), records.accent, compact = true, main = true)
}

@Composable
private fun EraseChoice(records: Records, onErased: () -> Unit) {
    var kind by remember { mutableStateOf<Int?>(null) }
    var asking by remember { mutableStateOf(false) }
    KindLine(records, "${records.name} records", kind) { kind = it; asking = false }
    val one = kind
    if (!asking) PixelButton(if (one == null) "Erase all ${records.name} records" else "Erase ${records.name} ${records.kinds[one].first.lowercase()}", { asking = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    else {
        Text(records.question(one), style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            PixelIconButton("trash", "Erase", { records.erase(one); asking = false; onErased() }, Pixel.Danger)
            PixelButton("Keep them", { asking = false }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
internal fun ResetCard(model: AppModel) {
    val store = model.store
    var note by remember { mutableStateOf<String?>(null) }
    var asking by remember { mutableStateOf<String?>(null) }
    var picked by remember { mutableStateOf<Module?>(null) }
    val scope = rememberCoroutineScope()
    SettingsSection(modifier = Modifier.padding(top = Spacing.S)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Accordion("Erase data") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            when (asking) {
                "care" -> {
                    Text(
                        "Erase Care's data on this device? Every routine, calm break, diary card, skill practised and journal entry is removed. What they earned stays. This cannot be undone.",
                        style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        PixelIconButton("trash", "Erase", { model.care.erase(); note = "Care's data was erased."; asking = null }, Pixel.Danger)
                        PixelButton("Keep it", { asking = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
                "device" -> {
                    Text("Erase this device? Everything here is removed and the app starts over: tasks, Pokémon, every module's records and settings, the launcher's layout, reminders, and the backups on this phone and the off-phone copy setup. A copy you saved as a file is not touched. This cannot be undone.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        HoldToConfirm("Hold to erase", {
                            store.eraseDevice(); model.care.erase(); model.heal.resetAll(); model.mint.resetAll(); model.base.resetAll(); model.link.resetAll(); model.integrations.resetAll(); model.openNotes()?.erase(); model.noteMedia?.eraseAll(); model.changePlaces { app.pokeplan.plan.PlacesData() }
                            note = model.backups?.eraseLeftovers(model.lockedModules.map { it.name.lowercase() })?.ifBlank { null }; asking = null
                        }, Modifier.weight(1f))
                        PixelButton("Keep it", { asking = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
                else -> {
                    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        listOf(Module.HEAL, Module.MINT, Module.BASE, Module.LINK).forEach { m -> RecordsKey(m, picked) { picked = it; note = null } }
                    }
                    picked?.let { m -> key(m) { EraseChoice(recordsOf(model, m) { scope.launch { model.capture?.erase() } }) { note = "${m.label} records were erased." } } }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    PixelButton("Erase this device", { asking = "device"; note = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    PixelButton("Erase Care data", { asking = "care"; note = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
            }
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VolumeRow(label: String, value: Int, onChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, Modifier.alignByBaseline(), style = MaterialTheme.typography.bodyLarge)
            Text("$value%", Modifier.alignByBaseline(), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        PixelSlider(
            value = value / 100f, onChange = { onChange((it * 10).roundToInt() * 10) }, steps = 9,
            modifier = Modifier.semantics { contentDescription = "$label volume $value percent" },
        )
    }
}

@Composable
internal fun AboutCard(model: AppModel) {
    SettingsSection("About", glyph = "info-box") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text("PokéLife ${AppVersion.display}", style = MaterialTheme.typography.bodyLarge)
            Text(
                "A private fan project. Pokémon names, sprites and sounds belong to Nintendo, Game Freak and The Pokémon Company.", // copy-ok: warning or legal
                style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
            )
            var credits by remember { mutableStateOf(false) }
            PixelButton(if (credits) "Hide credits" else "Credits", { credits = !credits }, Modifier.fillMaxWidth())
            if (credits) CreditsList()
            var changes by remember { mutableStateOf(false) }
            PixelButton(if (changes) "Hide changes" else "What's new", { changes = !changes }, Modifier.fillMaxWidth())
            if (changes) ChangelogList()
        }
    }
    UpdatesCard(model)
}

/** The states the Updates box is in while it reads GitHub, downloads the APK and hands it to the installer. */
private sealed interface UpdateUi {
    data object Idle : UpdateUi
    data object Checking : UpdateUi
    data object Latest : UpdateUi
    data class Available(val release: UpdateRelease) : UpdateUi
    data class Downloading(val release: UpdateRelease, val percent: Int) : UpdateUi
    data class Ready(val release: UpdateRelease) : UpdateUi
    data object Installing : UpdateUi
    data class Problem(val text: String) : UpdateUi
}

private fun updateStateFor(model: AppModel): UpdateUi {
    model.updateAvailable?.let { release ->
        val updates = model.updates
        return if (updates != null && updates.downloaded(release)) UpdateUi.Ready(release) else UpdateUi.Available(release)
    }
    model.updateProblem?.let { return UpdateUi.Problem(it) }
    return UpdateUi.Latest
}

/** In-app updates from the rolling "latest" GitHub release: one box in Me → Settings → About. */
@Composable
private fun UpdatesCard(model: AppModel) {
    val updates = model.updates ?: return
    var ui by remember { mutableStateOf<UpdateUi>(UpdateUi.Idle) }
    // "Install unknown apps" is granted outside the app; coming back to the screen picks it up.
    var allowed by remember { mutableStateOf(updates.canInstall()) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { allowed = updates.canInstall() }
    val scope = rememberCoroutineScope()

    fun checkAgain() {
        scope.launch {
            ui = UpdateUi.Checking
            model.checkForUpdate()
            ui = updateStateFor(model)
        }
    }

    LaunchedEffect(Unit) {
        if (model.updateChecked) {
            ui = updateStateFor(model)
        } else {
            ui = UpdateUi.Checking
            model.checkForUpdate()
            ui = updateStateFor(model)
        }
    }

    SettingsSection("Updates", glyph = "download") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            when (val state = ui) {
                UpdateUi.Idle, UpdateUi.Checking -> Text("Checking for updates…", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                UpdateUi.Latest -> {
                    Text("Up to date.", style = MaterialTheme.typography.bodyLarge)
                    PixelButton("Check again", { checkAgain() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
                is UpdateUi.Available -> {
                    val patch = state.release.patchFor(AppVersion.NAME, AppVersion.BUILD.toLong())
                    val size = updateSize(patch?.sizeBytes ?: state.release.sizeBytes)
                    Text(if (size.isEmpty()) "PokéLife ${state.release.version} is out." else "PokéLife ${state.release.version} is out, $size.", style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelButton("Download", {
                            scope.launch {
                                ui = UpdateUi.Downloading(state.release, 0)
                                val ok = updates.download(state.release) { percent -> ui = UpdateUi.Downloading(state.release, percent) }
                                ui = if (ok) UpdateUi.Ready(state.release) else UpdateUi.Problem(updates.problem ?: "The download stopped.")
                            }
                        }, Modifier.weight(1f), Pixel.Tone, compact = true)
                        PixelButton("Release notes", { updates.openReleasePage(state.release) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
                is UpdateUi.Downloading -> {
                    Text("Downloading ${state.percent}%", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    PixelBar(state.percent / 100f, label = "Downloading ${state.percent}%")
                }
                UpdateUi.Installing -> Text("Installing…", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                is UpdateUi.Ready -> {
                    Text("PokéLife ${state.release.version} is downloaded.", style = MaterialTheme.typography.bodyLarge)
                    if (allowed) {
                        PixelButton("Install update", {
                            scope.launch {
                                ui = UpdateUi.Installing
                                if (!updates.install(state.release)) {
                                    // The permission can be revoked between screens; then the box shows the settings key instead.
                                    allowed = updates.canInstall()
                                    ui = if (allowed) UpdateUi.Problem(updates.problem ?: "The installer did not open.") else UpdateUi.Ready(state.release)
                                }
                            }
                        }, Modifier.fillMaxWidth(), Pixel.Tone)
                    } else {
                        Text("Allow app installs first.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning)
                        PixelButton("Open settings", { updates.openInstallSettings() }, Modifier.fillMaxWidth(), Pixel.Tone)
                    }
                }
                is UpdateUi.Problem -> {
                    Text(state.text, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
                    PixelButton("Try again", { checkAgain() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
            }
        }
    }
}

@Composable
internal fun SettingsGroup(title: String, glyph: String? = null, content: @Composable () -> Unit) {
    SettingsSection(title, glyph = glyph) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { content() }
    }
}

private fun hourText(hour: Int) = app.pokeplan.ui.AppFormats.hour(hour)

/** A module whose sealed records are still closed is left out: its choice lives with them. */
private fun rewardsReady(model: AppModel, m: app.pokeplan.core.life.LifeModule): Boolean = when (m) {
    app.pokeplan.core.life.LifeModule.HEAL -> model.healReady && Module.HEAL.name !in model.closedModules
    app.pokeplan.core.life.LifeModule.MINT -> model.mintReady && Module.MINT.name !in model.closedModules
    app.pokeplan.core.life.LifeModule.BASE -> model.baseReady
    app.pokeplan.core.life.LifeModule.LINK -> model.linkReady && Module.LINK.name !in model.closedModules
    else -> true
}

private fun setRewards(model: AppModel, m: app.pokeplan.core.life.LifeModule, on: Boolean) {
    when (m) {
        app.pokeplan.core.life.LifeModule.HEAL -> model.heal.setFieldResearch(on)
        app.pokeplan.core.life.LifeModule.MINT -> model.mint.setProgression(on)
        app.pokeplan.core.life.LifeModule.BASE -> model.base.setProgression(on)
        app.pokeplan.core.life.LifeModule.LINK -> model.link.setPostcardTrail(on)
        else -> model.store.setRewards(m, on)
    }
}

private enum class PlanPrefs(val label: String) { TASKS("Tasks"), CALENDAR("Calendar"), NOTES("Notes and quizzes") }

@Composable
internal fun PlanSettings(model: AppModel) {
    val store = model.store
    val settings = model.data.settings
    var page by rememberSaveable { mutableStateOf<PlanPrefs?>(null) }
    val open = page
    if (open == null) {
        SettingsSection {
            PlanPrefs.entries.forEach { p -> MeLine(p.label, "") { page = p } }
        }
        InMe(model, if (settings.reminders) "On" else "Off", model.store.earns(app.pokeplan.core.life.LifeModule.PLAN), null)
        return
    }
    UpTo { page = null }
    PixelTitle(open.label, Modifier.semantics { heading() })
    when (open) {
        PlanPrefs.TASKS -> {
            SettingsSection { SettingBlock { ListsSettings(model) } }
            SettingsSection("Rewards", glyph = "zap") {
                PickLine("Finished tasks pay most in", app.pokeplan.core.reward.RewardFocus.entries.toList(), settings.defaultReward, { it.label }) { r -> store.changeSettings { s -> s.copy(defaultReward = r) } }
            }
            app.pokeplan.ui.plan.AiSettingsGroup(model)
        }
        PlanPrefs.CALENDAR -> {
            CalendarsCard(model)
            app.pokeplan.ui.integrations.CalendarSyncCard(model)
            app.pokeplan.ui.integrations.LinkInCalendarCard(model)
            app.pokeplan.ui.integrations.AgendaInCalendarCard(model)
        }
        PlanPrefs.NOTES -> app.pokeplan.ui.plan.notes.NotesSettingsGroups(model)
    }
}

@Composable
internal fun WorldSettings(model: AppModel) {
    val settings = model.data.settings
    InMe(model, if (settings.worldJobAlerts || settings.worldNewsAlerts) "On" else "Off", null, null)
    WorldRestart(model)
}

@Composable
private fun WorldRestart(model: AppModel) {
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    SettingsSection("Restart WORLD") {
        SettingBlock {
            Text("You keep every Pokémon, all Poké and items, skills, Town, and your progress in region games.", style = MaterialTheme.typography.bodyMedium) // copy-ok: warning or legal
            Text("Ranks, cleared places, stories and Guardian bonuses start again. Two regions are open, and each Guardian you face opens the next, with its game.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: warning or legal
            if (asking) Confirm("Restart WORLD? Teams come home, and jobs not done yet are dropped. A backup is made first.", "Restart", "Keep it", { // copy-ok: warning or legal
                asking = false; busy = true
                scope.launch {
                    val saved = model.backups?.let { b -> withContext(Dispatchers.Default) { b.backupNow() } } ?: "No backup folder."
                    note = if (saved.startsWith("Backed up")) { model.store.worldRestart(); "WORLD has started again. $saved" } else "Nothing was changed. $saved"
                    busy = false
                }
            }, { asking = false })
            else PixelButton("Restart WORLD", { asking = true; note = null }, Modifier.fillMaxWidth(), Pixel.InkSoft, loading = busy, enabled = !busy)
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
        }
    }
}

@Composable
internal fun GlyphTitle(text: String, glyph: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        app.pokeplan.ui.Glyph(glyph, Pixel.Ink, description = null)
        PixelTitle(text)
    }
}

@Composable
private fun ListsSettings(model: AppModel) {
    var editing by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        app.pokeplan.ui.plan.ListsSection(model, model.data.tasks, onMade = { editing = null }) { id -> editing = if (editing == id) null else id }
        model.data.lists.firstOrNull { it.id == editing }?.let { l -> app.pokeplan.ui.plan.ListEditor(model, l) { editing = null } }
    }
}
