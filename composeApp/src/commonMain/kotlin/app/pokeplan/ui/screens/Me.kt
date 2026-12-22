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
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.plan.TaskState
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.pokemon.label

private enum class MeSection(val label: String, val icon: String) {
    SETTINGS("Settings", "gb-sounds"), HELP("Help", "town-map"), PROGRESS("Plan progress", "exp-share"), TRENDS("Care trends", "heart-scale"),
    STATS("Stats", "exp-share"),

    GENERAL("General", "gb-sounds"), PRIVACY("Privacy and access", "storage-key"), NOTIFICATIONS("Notifications", "soothe-bell"), BACKUPS("Backups", "journal"), DIAGNOSTICS("Diagnostics", "zoom-lens"), ABOUT("About", "member-card"),
}

private val settingsPages = listOf(MeSection.GENERAL, MeSection.PRIVACY, MeSection.NOTIFICATIONS, MeSection.DIAGNOSTICS, MeSection.ABOUT)

private fun parentOf(s: MeSection): MeSection? = when (s) {
    MeSection.PROGRESS, MeSection.TRENDS -> MeSection.STATS
    in settingsPages -> MeSection.SETTINGS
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
    // A module's Settings links here for what all modules share.
    LaunchedEffect(model.meRequest) { model.meRequest?.let { section = MeSection.valueOf(it); model.meRequest = null } }
    val data = model.data
    // Frame timings are filed under where the player is, so the diagnostics report can say which screen is slow.
    SideEffect { app.pokeplan.app.diag.Diagnostics.screen(section?.let { "Me > ${it.label}" } ?: "Me") }
    ScreenSwitch(section, depth = { if (it == null) 0 else if (parentOf(it) != null) 2 else 1 }) { current ->
        if (current == null) {
            Column(Modifier.fillMaxSize()) {
                ScreenHeader("Me", icon = "member-card")
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame().overlayRoom(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.L),
                ) {
                    TrainerCard(model)
                    MenuList(
                        listOf(
                            MenuEntry("STATS", MeSection.STATS.icon, MeSection.STATS.label),
                            MenuEntry("SETTINGS", "gb-sounds", "Settings", count = if (model.updateAvailable != null) "Update" else ""),
                            MenuEntry("BACKUPS", MeSection.BACKUPS.icon, MeSection.BACKUPS.label),
                            MenuEntry("HELP", "town-map", "Help"),
                        ),
                    ) { key -> section = MeSection.valueOf(key) }
                }
            }
            return@ScreenSwitch
        }
        SectionScaffold(current.label, null, onBack = { section = parentOf(current) }, icon = current.icon) {
            when (current) {
                MeSection.STATS -> StatsView(model) { section = it }
                MeSection.SETTINGS -> MenuList(settingsPages.map {
                    MenuEntry(it.name, it.icon, it.label, count = if (it == MeSection.ABOUT && model.updateAvailable != null) "Update" else "")
                }) { key -> section = MeSection.valueOf(key) }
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

@Composable
private fun TrainerCard(model: AppModel) {
    val data = model.data
    val buddy = data.player.buddy
    val rank = TrainerRank.rankFor(data.player.trainerPoints)
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                if (buddy != null) Sprite(buddy.form.id, buddy.isShiny, buddy.nickname, size = Sizes.SpriteL, cosmetic = CosmeticForms.artKey(buddy))
                Text(data.trainerName, style = MaterialTheme.typography.titleMedium)
            }
            StatLine("Rank", TrainerRank.names[rank.coerceIn(0, TrainerRank.names.lastIndex)])
            if (buddy != null) StatLine("Buddy", "${buddy.nickname}, Lv. ${buddy.level}")
        }
    }
}

@Composable
private fun StatsView(model: AppModel, open: (MeSection) -> Unit) {
    val data = model.data
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            StatLine("Trainer points", "${data.player.trainerPoints}")
            StatLine("Tasks finished", "${data.tasks.count { it.state == TaskState.DONE }}")
            StatLine("Minutes focused", "${data.focusHistory.filter { it.completed }.sumOf { it.minutes }}")
            StatLine("Active days", plural(data.activeDays.size, "day"))
        }
    }
    MenuList(
        listOf(
            MenuEntry("PROGRESS", MeSection.PROGRESS.icon, MeSection.PROGRESS.label),
            MenuEntry("TRENDS", MeSection.TRENDS.icon, MeSection.TRENDS.label),
        ),
    ) { key -> open(MeSection.valueOf(key)) }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Text(label, Modifier.weight(1f).alignByBaseline(), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Text(value, Modifier.alignByBaseline(), style = MaterialTheme.typography.bodyLarge)
    }
}

