package app.pokeplan.ui.heal

import app.pokeplan.app.platform.HuaweiReader
import app.pokeplan.ui.screens.StatRow
import app.pokeplan.kit.plural
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import app.pokeplan.integrations.huawei.HuaweiControls
import app.pokeplan.integrations.huawei.HuaweiOutcome
import app.pokeplan.integrations.huawei.HuaweiRecords
import app.pokeplan.integrations.huawei.HuaweiSources
import app.pokeplan.integrations.huawei.HuaweiSourceReport
import app.pokeplan.integrations.huawei.HuaweiWalk
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.AppVersion
import app.pokeplan.ui.Report
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlinx.coroutines.delay
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.PixelTimeField
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.label

@Composable
internal fun HuaweiProbeBox(model: AppModel, reader: HuaweiReader, startShowing: Boolean = false) {
    var state by remember { mutableStateOf(reader.state()) }
    var seen by remember { mutableStateOf(reader.seen()) }
    var note by remember { mutableStateOf<String?>(null) }
    var showing by remember { mutableStateOf(startShowing) }
    var scanAll by remember { mutableStateOf(false) }
    var browse by remember { mutableStateOf(false) } // the third read (owner, 1 December 2026): the player opens the pages, the reader only captures
    var browseTarget by remember { mutableStateOf<String?>(null) } // REP-129: the source id a "Can't open" row sent the player to browse by hand
    var askingClear by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val heal = model.heal
    val settings = model.healData.settings
    var dismissed by remember { mutableStateOf(0) } // the number of pages seen when the player said Not now
    // Rechecked every second while the page is open: both readers are switched in Android's settings, and pages arrive while Huawei Health is in front.
    val foreground = rememberInForeground()
    LaunchedEffect(reader, foreground) {
        if (!foreground) return@LaunchedEffect
        while (true) { state = reader.state(); seen = reader.seen(); delay(if (state.walking || state.browsing) 1_000 else 3_000) }
    }

    // The preview below leads while it shows ("Add them"); otherwise the read key leads.
    val preview = remember(seen, state.walking, state.browsing, model.healData) { if (state.walking || state.browsing) null else heal.previewHuawei(seen) }
    val read = preview?.read ?: app.pokeplan.heal.ProviderRead(emptyList(), 0, 0)
    val plan = preview?.plan ?: app.pokeplan.heal.HealImportPlan(emptyList(), 0, 0)
    val previewShowing = !plan.isEmpty && dismissed != seen.screens.size
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PixelTitle("Huawei Health")
            if (!state.installed) Text("Huawei Health is not installed", style = MaterialTheme.typography.bodyLarge)
            else {
                StatRow("Screen reading", if (state.screenReading) "On" else "Off")
                StatRow("Notification reading", if (state.notificationReading) "On" else "Off")
                val home = remember(seen) { seen.home }
                val steps = seen.latestSteps ?: home.steps
                if (steps != null || home.sleepMinutes != null || home.getUpMinute != null || home.weight != null || home.heartRate != null || home.exerciseKm != null ||
                    home.restingHeartRate != null || home.spo2 != null || home.skinTemperature != null || home.stress != null || home.sleepScore != null) {
                    Accordion("Latest readings", summary = steps?.let { "$it steps" }) {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            steps?.let { StatRow("Steps", it.toString()) }
                            home.sleepMinutes?.let { StatRow("Sleep", "${it / 60} h ${it % 60} min") }
                            home.getUpMinute?.let { StatRow("Got up", "${it / 60}:${(it % 60).toString().padStart(2, '0')}") }
                            home.weight?.let { StatRow("Weight", "${app.pokeplan.heal.HealRules.format(it)} ${home.weightUnit}") }
                            home.heartRate?.let { StatRow("Heart rate", "$it bpm") }
                            home.exerciseKm?.let { StatRow("Exercise", "${app.pokeplan.heal.HealRules.format(it)} km") }
                            home.restingHeartRate?.let { StatRow("Resting heart rate", "$it bpm") }
                            home.spo2?.let { StatRow("SpO2", "$it%") }
                            home.skinTemperature?.let { StatRow("Skin temperature", "${app.pokeplan.heal.HealRules.format(it)} °C") }
                            home.stress?.let { StatRow("Stress", it.toString()) }
                            home.sleepScore?.let { StatRow("Sleep score", it.toString()) }
                        }
                    }
                }
                if (!state.screenReading && !state.canSwitchItself) {
                    PixelButton("Turn on screen reading", { reader.openScreenReadingSettings() }, Modifier.fillMaxWidth(), Pixel.Tone, compact = true)
                    Text("Greyed out? App info → ⋮ → Allow restricted settings", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    PixelButton("Open App info", { reader.openAppInfo() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
                if (!state.notificationReading) PixelButton("Turn on notification reading", { reader.openNotificationSettings() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                if (state.screenReading || state.canSwitchItself) {
                    // Three reads: only what is new, every page and its All data again (owner, 22 November 2026), or browse yourself (owner, 1 December 2026): you open the pages, it only captures.
                    val busy = state.walking || state.browsing
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        TabButton("New only", !scanAll && !browse, { scanAll = false; browse = false; browseTarget = null }, Modifier.weight(1f), enabled = !busy)
                        TabButton("Everything", scanAll && !browse, { scanAll = true; browse = false; browseTarget = null }, Modifier.weight(1f), enabled = !busy)
                        TabButton("Browse", browse, { browse = true }, Modifier.weight(1f), enabled = !busy)
                    }
                    if (browse && state.browsing) {
                        val counts = remember(seen.screens.size) { HuaweiRecords.sourceRecords(seen, model.store.nowMillis, kotlinx.datetime.TimeZone.currentSystemDefault()).mapValues { it.value.size } }
                        val target = browseTarget?.let { HuaweiSources.byId(it) }
                        Text(browseTarget?.let { HuaweiSources.browseHint(it) } ?: "Huawei Health is open. Go to a page, open its menu and All data, and scroll; then the next page. Nothing is tapped for you.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        StatRow("Pages seen", seen.screens.size.toString())
                        if (target != null) StatRow(target.name, counts[target.id]?.takeIf { it > 0 }?.let { "$it ${if (it == 1) "record" else "records"}" } ?: "Nothing captured yet")
                        counts.filterValues { it > 0 }.forEach { (id, n) -> StatRow(HuaweiSources.byId(id)?.name ?: id, "$n ${if (n == 1) "record" else "records"}") }
                        PixelButton("Done", {
                            reader.finishBrowsing()
                            browseTarget = null
                            seen = reader.seen(); state = reader.state()
                            heal.markHuaweiRead()
                            note = "Browsed; ${seen.screens.size} ${if (seen.screens.size == 1) "page" else "pages"} kept" // copy-ok: result
                        }, Modifier.fillMaxWidth(), Pixel.Tone, compact = true)
                    } else if (browse) {
                        browseTarget?.let { HuaweiSources.browseHint(it) }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                        PixelButton("Start browsing", {
                            note = null
                            reader.startBrowsing { problem -> state = reader.state(); if (problem != null) note = problem }
                        }, Modifier.fillMaxWidth(), if (previewShowing) Pixel.InkSoft else Pixel.Tone, enabled = !busy, compact = true)
                        Text("You open the pages; screen reading only captures them, and turns off after 20 minutes or on Done.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    } else PixelButton(if (scanAll) "Read everything" else "Read new", {
                        note = null
                        val before = reader.seen().screens.size
                        val scan = if (scanAll) HuaweiWalk.Scan.ALL else HuaweiWalk.Scan.NEW
                        state = state.copy(walking = true)
                        reader.walk(heal.huaweiKnown(), { problem ->
                            seen = reader.seen(); state = reader.state()
                            heal.markHuaweiRead()
                            val added = (seen.screens.size - before).coerceAtLeast(0)
                            note = problem ?: when {
                                added == 0 && scan == HuaweiWalk.Scan.ALL -> "Read everything; no new pages" // copy-ok: result
                                added == 0 -> "No new pages" // copy-ok: result
                                scan == HuaweiWalk.Scan.ALL -> "Read everything; $added new ${if (added == 1) "page" else "pages"}" // copy-ok: result
                                else -> "$added new ${if (added == 1) "page" else "pages"}" // copy-ok: result
                            }
                        }, scan)
                    }, Modifier.fillMaxWidth(), if (previewShowing) Pixel.InkSoft else Pixel.Tone, enabled = !state.walking, compact = true, loading = state.walking)
                }
                if (state.screenReading && !state.walking && !state.browsing) PixelButton("Turn off screen reading", { reader.turnOff() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                Text("Off after each read, for banking apps", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            // What the pages hold as Heal records, previewed before anything is saved (HEAL.md 10.3); Huawei sessions pay like ones logged by hand.
            // Not while a read is running: pages arrive every second then, and parsing every captured page each time froze the screen (21 November 2026).
            // Which pages gave records, and which are simply not read (HEAL.md 22B): read-only and memory-only, like everything above.
            // A "Can't open" row can be reached by hand instead (REP-129): the same Browse read, told which page to go to.
            // Shown whenever Huawei Health is installed: screen reading is off after every read and this phone may not be able to switch it on itself, so the button then opens Android's Accessibility settings.
            val canBrowse = state.installed && !state.walking && !state.browsing
            preview?.let {
                WhatWasRead(it.report, walked = seen.visits.isNotEmpty() || seen.log.isNotEmpty(), onBrowse = if (canBrowse) { id ->
                    note = null; browse = true; browseTarget = id
                    if (state.screenReading || state.canSwitchItself) {
                        reader.startBrowsing { problem -> state = reader.state(); if (problem != null) { note = problem; browseTarget = null } }
                    } else {
                        reader.openScreenReadingSettings()
                        note = "Turn on PokéLife's screen reading, come back here, then tap Start browsing" // copy-ok: result
                    }
                } else null)
            }
            if (previewShowing) ImportPreview(plan,
                onAdd = { val p = heal.importFromProvider(read); note = "Added ${plural(p.candidates.size, "record")}" }, // copy-ok: result
                onCancel = { dismissed = seen.screens.size })
            if (state.installed) {
                PixelTitle("Remind me to read", Modifier.padding(top = Spacing.S))
                val every = settings.huaweiEveryDays
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    TabButton("Off", every == null, { heal.setHuaweiReminder(null, settings.huaweiRemindAt) }, Modifier.weight(1f))
                    TabButton("Nightly", every == 1, { heal.setHuaweiReminder(1, settings.huaweiRemindAt) }, Modifier.weight(1f))
                    TabButton("Weekly", every == 7, { heal.setHuaweiReminder(7, settings.huaweiRemindAt) }, Modifier.weight(1f))
                }
                if (every != null) PixelTimeField(settings.huaweiRemindAt, { t -> t?.let { heal.setHuaweiReminder(every, it) } }, ModuleAccent.HEAL.accent, label = "At")
            }
            if (!seen.isEmpty) Accordion("Seen", summary = "${plural(seen.screens.size, "page")}, ${plural(seen.notifications.size, "notification")}") {
              Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                if (showing) {
                    ListRow {
                        Text("Controls", style = MaterialTheme.typography.bodyLarge)
                        Text(HuaweiControls.lines(seen).joinToString("\n"), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = Pixel.InkSoft)
                    }
                    if (seen.log.isNotEmpty()) ListRow {
                        Text("Walk log", style = MaterialTheme.typography.bodyLarge)
                        Text(seen.log.joinToString("\n"), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = Pixel.InkSoft)
                    }
                }
                // Only the newest pages are drawn: a long read keeps up to 150, and laying out all their text made this page unresponsive. Save, numbers hidden has them all.
                if (showing && seen.screens.size > SHOWN_PAGES) Text("The newest $SHOWN_PAGES of ${seen.screens.size} pages; Save, numbers hidden has all of them", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                if (showing) seen.screens.takeLast(SHOWN_PAGES).forEach { s ->
                    ListRow {
                        Text(s.title.ifBlank { "Page" }, style = MaterialTheme.typography.bodyLarge)
                        Text(s.nodes.joinToString("\n") { it.line() }, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = Pixel.InkSoft)
                    }
                }
                if (showing) seen.notifications.forEach { n ->
                    ListRow {
                        Text(if (n.customLayout) "Notification (no text)" else "Notification", style = MaterialTheme.typography.bodyLarge)
                        Text(listOf(n.title, n.text, n.subText, n.bigText).filter { it.isNotBlank() }.joinToString("\n"), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                    }
                }
                PixelButton(if (showing) "Hide controls and pages" else "Show controls and pages", { showing = !showing }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                PixelButton("Save, numbers hidden", {
                    val text = seen.sample(AppVersion.NAME)
                    note = model.files?.save("pokelife-huawei-probe.txt", text) ?: run { clipboard.setText(AnnotatedString(text)); "Copied with every number hidden" } // copy-ok: result
                }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                if (askingClear) Confirm("Clear everything seen? This cannot be undone.", "Clear", onConfirm = { reader.clear(); seen = reader.seen(); showing = false; note = null; askingClear = false }, onKeep = { askingClear = false })
                else PixelButton("Clear", { askingClear = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
              }
            }
            note?.let { Report(model, it) }
        }
    }
}

/** What each page of the last read gave (HEAL.md 22B): read, with how many records are new, or why it was not read. Never Huawei's own text. */
@Composable
private fun WhatWasRead(report: List<HuaweiSourceReport>, walked: Boolean, onBrowse: ((String) -> Unit)? = null) {
    if (report.isEmpty()) return
    val read = report.count { it.outcome == HuaweiOutcome.READ }
    Accordion("What was read", summary = "$read read, ${report.size - read} not read", startOpen = walked) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            report.forEach { row ->
                ListRow {
                    StatRow(row.name, when {
                        row.outcome != HuaweiOutcome.READ -> row.outcome.label
                        walked && row.newRecords > 0 -> "${row.outcome.label} (${row.newRecords} new)"
                        else -> row.outcome.label
                    })
                    if (row.outcome != HuaweiOutcome.READ && row.reason.isNotBlank()) {
                        Text(row.reason, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                    if (row.browse && onBrowse != null && HuaweiSources.browseHint(row.id) != null) {
                        PixelButton("Browse to ${row.name}", { onBrowse(row.id) }, Modifier.fillMaxWidth(), Pixel.Tone, compact = true)
                    }
                }
            }
        }
    }
}

private const val SHOWN_PAGES = 6

