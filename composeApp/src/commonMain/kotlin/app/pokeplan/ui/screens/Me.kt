package app.pokeplan.ui.screens

import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.core.pokemon.CosmeticForms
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
import app.pokeplan.ui.Place
import app.pokeplan.ui.integrations.jump
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.focusRing
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.remember
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.MainText
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.pokemon.label

private enum class MeSection(val label: String, val icon: String) {
    ABOUT_HELP("Help and about", "town-map"), HELP("Help", "town-map"), PROGRESS("Plan progress", "exp-share"), TRENDS("Care trends", "heart-scale"),
    STATS("Stats", "exp-share"),

    GENERAL("Look and sound", "gb-sounds"), PRIVACY("Modules", "member-card"), NOTIFICATIONS("Notifications", "soothe-bell"), BACKUPS("Backups", "journal"), DIAGNOSTICS("Diagnostics", "zoom-lens"), ABOUT("About", "member-card"), AI("AI prompt", "journal"),
    UNITS("Date, time and units", "town-map"), HOME("Modules", "member-card"), REWARDS("Modules", "member-card"), LOOK_BACK("Look back", "exp-share"), CREDITS("Credits", "member-card"), CHANGES("What's new", "journal"),
}

private val helpPages = listOf(MeSection.HELP, MeSection.ABOUT, MeSection.DIAGNOSTICS)

private fun parentOf(s: MeSection): MeSection? = when (s) {
    MeSection.PROGRESS, MeSection.TRENDS, MeSection.LOOK_BACK -> MeSection.STATS
    in helpPages -> MeSection.ABOUT_HELP
    MeSection.CREDITS, MeSection.CHANGES -> MeSection.ABOUT
    else -> null
}

@Composable
fun MeScreen(model: AppModel, startSection: Int = -1, resetSignal: Int = 0) {
    var section by rememberSaveable { mutableStateOf(MeSection.entries.getOrNull(startSection)) }
    var handledReset by rememberSaveable { mutableStateOf(resetSignal) }
    LaunchedEffect(resetSignal) { if (resetSignal != handledReset) { handledReset = resetSignal; section = null } }
    LaunchedEffect(Unit) { if (model.updates != null && !model.updateChecked) model.checkForUpdate() }
    LaunchedEffect(model.meRequest) { model.meRequest?.let { section = MeSection.valueOf(it); model.meRequest = null } }
    val data = model.data
    SideEffect { app.pokeplan.app.diag.Diagnostics.screen(section?.let { "Me > ${it.label}" } ?: "Me") }
    ScreenSwitch(section, depth = { generateSequence(it, ::parentOf).count() }) { current ->
        if (current == null) {
            Column(Modifier.fillMaxSize()) {
                ScreenHeader("Me")
                MainText {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame().overlayRoom(), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                        TrainerCard(model) { section = MeSection.STATS }
                        MeLines(model) { section = it }
                    }
                }
            }
            return@ScreenSwitch
        }
        if (current == MeSection.AI) {
            AllModulesOpen(model) { AiPromptPage(model) { section = null } }
            return@ScreenSwitch
        }
        SectionScaffold(current.label, null, onBack = { section = parentOf(current) }, icon = current.icon, color = if (current == MeSection.TRENDS) Module.CARE.look.header else Pixel.Chrome) {
            when (current) {
                MeSection.STATS -> StatsView(model) { section = it }
                MeSection.ABOUT_HELP -> SettingsSection {
                    helpPages.forEach { page ->
                        MeLine(page.label, if (page == MeSection.ABOUT) updateOrVersion(model) else "") { section = page }
                    }
                }
                MeSection.AI -> Unit
                MeSection.GENERAL -> LookSettings(model)
                MeSection.UNITS -> AllModulesOpen(model) { UnitSettings(model) }
                MeSection.HOME, MeSection.REWARDS, MeSection.PRIVACY -> AllModulesOpen(model) { ModulesSettings(model) }
                MeSection.NOTIFICATIONS -> AllModulesOpen(model) { NotificationSettings(model) }
                MeSection.BACKUPS -> AllModulesOpen(model) { BackupsPage(model) }
                MeSection.DIAGNOSTICS -> DiagnosticsSettings(model)
                MeSection.ABOUT -> AboutCard(model, { section = MeSection.CREDITS }, { section = MeSection.CHANGES })
                MeSection.CREDITS -> app.pokeplan.ui.theme.ContentGroup { CreditsList() }
                MeSection.CHANGES -> app.pokeplan.ui.theme.GroupBox { ChangelogList() }
                MeSection.HELP -> HelpView()
                MeSection.PROGRESS -> app.pokeplan.ui.plan.ProgressView(model)
                MeSection.TRENDS -> { LaunchedEffect(Unit) { model.openModule(Module.CARE) }; ModuleGate(model, Module.CARE, inPage = true) { app.pokeplan.ui.care.CareTrendsView(model) } }
                MeSection.LOOK_BACK -> LookBackPage(model, { section = MeSection.PROGRESS }, { section = MeSection.TRENDS })
            }
        }
    }
}

@Composable
private fun TrainerCard(model: AppModel, openStats: () -> Unit) {
    val data = model.data
    val buddy = data.player.buddy
    val rank = TrainerRank.nameFor(data.player.trainerPoints)
    TextBox { Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            if (buddy != null) Portrait(buddy.shownForm.id, buddy.isShiny, buddy.nickname, size = Sizes.SpriteL, cosmetic = CosmeticForms.artKey(buddy))
            Column {
                Text(data.trainerName, style = MaterialTheme.typography.titleMedium)
                Text(rank + (buddy?.let { ", buddy ${it.nickname}" } ?: ""), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
        val numbers = listOf(
            data.activeDays.size to "active days",
            data.player.pokemon.size to "Pokémon",
            data.player.trainerPoints to "trainer points",
        )
        val stats = Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).focusRing(DialogueShape)
            .rowTap("Open Stats", onClick = openStats).padding(vertical = Spacing.S)
        if (LocalDensity.current.fontScale > 1.5f) Column(stats) { numbers.forEach { (n, what) -> StatLine(what.replaceFirstChar { it.uppercase() }, "$n") } }
        else Row(stats) {
            numbers.forEach { (n, what) ->
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$n", style = MaterialTheme.typography.titleMedium)
                    Text(what, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.Center)
                }
            }
        }
    } }
}

@Composable
private fun MeLines(model: AppModel, open: (MeSection) -> Unit) {
    val settings = model.data.settings
    val phone = model.phone
    val locks = settings.lockedModules.size + if (model.mintData.settings.gate) 1 else 0
    val latest = model.backups?.let { b -> remember(b) { b.automatic().maxOfOrNull { it.millis } } }
    LaunchedEffect(Unit) { model.openAllModules() }
    val ready = model.careReady && model.healReady && model.mintReady && model.baseReady && model.linkReady
    val scene = model.launcher?.let { launcher ->
        var prefs by remember { mutableStateOf(launcher.prefs()) }
        androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { prefs = launcher.prefs() }
        sceneName(prefs.sceneAt(model.store.now.hour))
    }
    val units = listOfNotNull(
        if (settings.clock12Hour) "12 h" else "24 h",
        model.healData.settings.weightUnit.takeIf { model.healReady },
        model.launcher?.let { if (it.prefs().fahrenheit) "°F" else "°C" },
    ).joinToString(", ")
    fun line(page: MeSection, value: String) = Triple(page.label, value) { open(page) }
    val inUse = "${hideableModules.count { model.uses(it) }} in use"
    val groups = listOf(
        ("You" to listOf(
            line(MeSection.GENERAL, "${settings.theme.label}, ${settings.appBackground.replaceFirstChar { it.uppercase() }}"),
            line(MeSection.UNITS, units),
            line(MeSection.STATS, ""),
        )),
        ("App" to listOfNotNull(
            line(MeSection.HOME, if (locks == 0) inUse else "$inUse, $locks locked"),
            line(MeSection.NOTIFICATIONS, if (phone != null && !phone.notificationsAllowed) "Off on this phone" else if (ready) "${notificationsOn(model)} on" else ""),
            scene?.let { Triple("Launcher", it) { model.launcher?.openSettings(); Unit } },
            line(MeSection.ABOUT_HELP, updateOrVersion(model)),
        )),
        ("Data" to listOf(
            line(MeSection.BACKUPS, latest?.let { AppFormats.date(model.store.dayOf(it)) } ?: ""),
            line(MeSection.AI, ""),
        )),
    )
    groups.forEach { (title, lines) ->
        SettingsSection(title) {
            lines.forEach { (label, value, onClick) -> MeLine(label, value, onClick = onClick) }
        }
    }
}

private fun sceneName(scene: String) =
    ((app.pokeplan.ui.launcher.TownScenes.all + app.pokeplan.ui.launcher.TownMaps.all).firstOrNull { it.first == scene } ?: app.pokeplan.ui.launcher.TownScenes.all.first()).second

private fun updateOrVersion(model: AppModel) = if (model.updateAvailable != null) "Update" else AppVersion.NAME

@Composable
internal fun MeLine(label: String, value: String, detail: String = "", onClick: () -> Unit) {
    val stacked = LocalDensity.current.fontScale > 1.3f
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).focusRing(DialogueShape)
            .rowTap("Open $label", onClick = onClick)
            .semantics(mergeDescendants = true) {}.padding(vertical = Spacing.S),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (stacked && value.isNotEmpty()) Text(value, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        if (!stacked && value.isNotEmpty()) Text(value, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L)
    }
}

@Composable
private fun StatsView(model: AppModel, open: (MeSection) -> Unit) {
    val data = model.data
    GroupBox { Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            StatLine("Trainer points", "${data.player.trainerPoints}")
            StatLine("Tasks finished", "${data.tasks.count { it.state == TaskState.DONE }}")
            StatLine("Minutes focused", "${data.focusHistory.filter { it.completed }.sumOf { it.minutes }}")
            StatLine("Active days", plural(data.activeDays.size, "day"))
            StatLine("Pokémon transferred", data.transfers.run { since?.let { "$total since ${AppFormats.date(it)}" } ?: "$total" })
    } }
    MarksBox(model)
    GroupBox {
        listOf(MeSection.LOOK_BACK, MeSection.PROGRESS, MeSection.TRENDS).forEach { page ->
            Rule()
            MeLine(page.label, "") { open(page) }
        }
        if (model.uses(Module.MINT)) {
            Rule()
            MeLine("Mint reports", "") { jump(model, null) { model.open(Place.MINT, false); model.openReports() } }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f, fill = false).padding(end = Spacing.M).alignByBaseline(), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Text(value, Modifier.weight(1f, fill = false).alignByBaseline(), style = MaterialTheme.typography.bodyLarge, textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

