package app.pokeplan.ui.screens

import app.pokeplan.ui.overlayRoom
import app.pokeplan.kit.plural
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.plan.TaskState
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.AppVersion
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.focusRing
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.remember
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.pokemon.label

// Order is kept, so a section saved by number still names the same page.
private enum class MeSection(val label: String, val icon: String) {
    ABOUT_HELP("Help and about", "town-map"), HELP("Help", "town-map"), PROGRESS("Plan progress", "exp-share"), TRENDS("Care trends", "heart-scale"),
    STATS("Stats", "exp-share"),

    GENERAL("Look, sound and time", "gb-sounds"), PRIVACY("Locks and privacy", "storage-key"), NOTIFICATIONS("Notifications", "soothe-bell"), BACKUPS("Backups", "journal"), DIAGNOSTICS("Diagnostics", "zoom-lens"), ABOUT("About", "member-card"),
}

private val helpPages = listOf(MeSection.HELP, MeSection.ABOUT, MeSection.DIAGNOSTICS)

private fun parentOf(s: MeSection): MeSection? = when (s) {
    MeSection.PROGRESS, MeSection.TRENDS -> MeSection.STATS
    in helpPages -> MeSection.ABOUT_HELP
    else -> null
}

@Composable
fun MeScreen(model: AppModel, startSection: Int = -1, resetSignal: Int = 0) {
    // Saved, so the section you were in is still open after a tab switch (or the app being put away).
    var section by rememberSaveable { mutableStateOf(MeSection.entries.getOrNull(startSection)) }
    // A second tap on the Me tab returns to the menu (the shell counts the taps so a restored place is not reset).
    var handledReset by rememberSaveable { mutableStateOf(resetSignal) }
    LaunchedEffect(resetSignal) { if (resetSignal != handledReset) { handledReset = resetSignal; section = null } }
    // Once per app start, when Me is opened: a newer GitHub release is then shown beside About without a tap.
    LaunchedEffect(Unit) { if (model.updates != null && !model.updateChecked) model.checkForUpdate() }
    val data = model.data
    // Frame timings are filed under where the player is, so the diagnostics report can say which screen is slow.
    SideEffect { app.pokeplan.app.diag.Diagnostics.screen(section?.let { "Me > ${it.label}" } ?: "Me") }
    ScreenSwitch(section, depth = { if (it == null) 0 else if (parentOf(it) != null) 2 else 1 }) { current ->
        if (current == null) {
            Column(Modifier.fillMaxSize()) {
                ScreenHeader("Me", icon = "member-card")
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame().overlayRoom()) {
                    TrainerCard(model)
                    MeLines(model) { section = it }
                }
            }
            return@ScreenSwitch
        }
        SectionScaffold(current.label, null, onBack = { section = parentOf(current) }, icon = current.icon) {
            when (current) {
                MeSection.STATS -> StatsView(model) { section = it }
                MeSection.ABOUT_HELP -> Column {
                    helpPages.forEachIndexed { i, page ->
                        if (i > 0) Rule()
                        MeLine(page.label, if (page == MeSection.ABOUT) updateOrVersion(model) else "") { section = page }
                    }
                }
                MeSection.GENERAL -> GeneralSettings(model)
                MeSection.PRIVACY -> AllModulesOpen(model) { PrivacySettings(model) }
                MeSection.NOTIFICATIONS -> AllModulesOpen(model) { NotificationSettings(model) }
                MeSection.BACKUPS -> AllModulesOpen(model) { BackupsCard(model); ModuleExportsCard(model); ResetCard(model) }
                MeSection.DIAGNOSTICS -> DiagnosticsSettings(model)
                MeSection.ABOUT -> AboutCard(model)
                MeSection.HELP -> HelpView()
                MeSection.PROGRESS -> app.pokeplan.ui.plan.ProgressView(model)
                MeSection.TRENDS -> { LaunchedEffect(Unit) { model.openModule(Module.CARE) }; ModuleOpening(model, Module.CARE) { app.pokeplan.ui.care.CareTrendsView(model) } }
            }
        }
    }
}

/** The buddy's portrait, the trainer's name and rank, and three numbers. No frame: the page is one list (DESIGN_SYSTEM, "Me and first run"). */
@Composable
private fun TrainerCard(model: AppModel) {
    val data = model.data
    val buddy = data.player.buddy
    val rank = TrainerRank.nameFor(data.player.trainerPoints)
    Column(Modifier.fillMaxWidth().padding(bottom = Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            if (buddy != null) Portrait(buddy.form.id, buddy.isShiny, buddy.nickname, size = Sizes.SpriteL)
            Column {
                Text(data.trainerName, style = MaterialTheme.typography.titleMedium)
                Text(rank + (buddy?.let { ", buddy ${it.nickname}" } ?: ""), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            val numbers = listOf(
                data.activeDays.size to "active days",
                data.player.pokemon.size to "Pokémon",
                data.focusHistory.filter { it.completed }.sumOf { it.minutes } to "min focused",
            )
            numbers.forEach { (n, what) ->
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$n", style = MaterialTheme.typography.titleMedium)
                    Text(what, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** One line a group, each naming what is set. */
@Composable
private fun MeLines(model: AppModel, open: (MeSection) -> Unit) {
    val settings = model.data.settings
    val phone = model.phone
    val locks = settings.lockedModules.size + if (model.mintData.settings.gate) 1 else 0
    val latest = model.backups?.let { b -> remember(b) { b.automatic().maxOfOrNull { it.millis } } }
    val values = listOf(
        MeSection.GENERAL to "${settings.theme.label}, ${settings.appBackground.replaceFirstChar { it.uppercase() }}",
        MeSection.NOTIFICATIONS to if (phone != null && !phone.notificationsAllowed) "Off on this phone" else "",
        MeSection.PRIVACY to if (locks == 0) "None locked" else "$locks locked",
        MeSection.BACKUPS to (latest?.let { AppFormats.date(model.store.dayOf(it)) } ?: ""),
        MeSection.STATS to "",
        MeSection.ABOUT_HELP to updateOrVersion(model),
    )
    Column {
        values.forEach { (page, value) ->
            Rule()
            MeLine(page.label, value) { open(page) }
        }
    }
}

private fun updateOrVersion(model: AppModel) = if (model.updateAvailable != null) "Update" else AppVersion.NAME

/** A setting is one line: its name, what is set, and a tap to open it. The two stack when the text is very large. */
@Composable
private fun MeLine(label: String, value: String, onClick: () -> Unit) {
    val stacked = LocalDensity.current.fontScale > 1.3f
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).focusRing(DialogueShape)
            .clickable(role = Role.Button, onClickLabel = "Open $label", onClick = onClick)
            .semantics(mergeDescendants = true) {}.padding(vertical = Spacing.M),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (stacked && value.isNotEmpty()) Text(value, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        if (!stacked && value.isNotEmpty()) Text(value, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L)
    }
}

@Composable
private fun StatsView(model: AppModel, open: (MeSection) -> Unit) {
    val data = model.data
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            StatLine("Trainer points", "${data.player.trainerPoints}")
            StatLine("Tasks finished", "${data.tasks.count { it.state == TaskState.DONE }}")
            StatLine("Minutes focused", "${data.focusHistory.filter { it.completed }.sumOf { it.minutes }}")
            StatLine("Active days", plural(data.activeDays.size, "day"))
    }
    Column {
        listOf(MeSection.PROGRESS, MeSection.TRENDS).forEach { page ->
            Rule()
            MeLine(page.label, "") { open(page) }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Text(label, Modifier.weight(1f).alignByBaseline(), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Text(value, Modifier.alignByBaseline(), style = MaterialTheme.typography.bodyLarge)
    }
}

