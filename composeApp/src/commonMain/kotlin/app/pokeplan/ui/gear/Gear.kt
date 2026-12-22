package app.pokeplan.ui.gear

import app.pokeplan.ui.screens.MenuList
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Sizes
import androidx.compose.foundation.layout.Spacer
import app.pokeplan.ui.theme.ModuleAccent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import app.pokeplan.ui.gear.ToolCatalog
import app.pokeplan.ui.gear.ToolCategory
import app.pokeplan.ui.gear.ToolInfo
import app.pokeplan.ui.theme.PixelField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.app.GearHelper
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.GearTool
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.ChoiceRow
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlinx.coroutines.delay
import app.pokeplan.ui.plan.clock
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.MenuEntry
import app.pokeplan.ui.screens.MenuGrid
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.PullRevealSlot
import app.pokeplan.ui.screens.pullReveal
import app.pokeplan.ui.screens.rememberPullReveal
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short
import app.pokeplan.app.gear.assignGearHelper
import app.pokeplan.app.gear.clearGearHelper
import app.pokeplan.app.gear.gearCandidates
import app.pokeplan.app.gear.gearFavorite
import app.pokeplan.app.gear.gearHelper
import app.pokeplan.app.gear.gearKept
import app.pokeplan.app.gear.gearUsed

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GearScreen(model: AppModel, start: GearTool? = null, onClose: () -> Unit) = app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.GEAR) { GearBody(model, start, onClose) }

@Composable
private fun GearBody(model: AppModel, start: GearTool?, onClose: () -> Unit) {
    var open by remember { mutableStateOf(start) }
    var used by remember { mutableIntStateOf(0) }
    val tool = open
    val store = model.store
    val gear = model.data.gear
    if (tool == null) {
        var query by remember { mutableStateOf("") }
        var category by remember { mutableStateOf<ToolCategory?>(null) }
        val scroll = androidx.compose.foundation.rememberScrollState()
        val reveal = rememberPullReveal(scroll, keepOpen = { query.isNotBlank() || category != null }, onClose = { query = ""; category = null })
        SectionScaffold("Gear", null, onClose, icon = "explorer-kit", color = ModuleAccent.GEAR.header, scrollState = scroll, bodyModifier = Modifier.pullReveal(reveal)) {
            PullRevealSlot(reveal, model.data.settings.reduceMotion) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelField(query, { query = it.take(30) }, Modifier.weight(1f), singleLine = true, label = "Search", placeholder = "Try \"timer\" or \"units\"")
                    PixelIconButton("close", "Close search", { reveal.close() }, Pixel.InkSoft)
                }
                PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    TabButton("All", category == null, { category = null }, key = Pixel.Tone)
                    ToolCategory.entries.forEach { c ->
                        TabButton(c.label, category == c, { category = c }, key = Pixel.Tone)
                    }
                }
            }
            if (!reveal.open) PixelButton("Search tools", reveal::show, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            fun entry(t: ToolInfo) = MenuEntry(t.tool.name, t.tool.icon, t.tool.label)
            if (query.isBlank()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton(GearTool.UNITS.label, { open = GearTool.UNITS }, Modifier.weight(1f), Pixel.Tone)
                    PixelButton(GearTool.CURRENCY.label, { open = GearTool.CURRENCY }, Modifier.weight(1f), Pixel.InkSoft)
                }
            }
            if (query.isNotBlank()) {
                val found = ToolCatalog.search(query, gear.favorites, gear.recents)
                if (found.isEmpty()) {
                    Text("No tool by that name", style = MaterialTheme.typography.titleSmall)
                    PixelButton("Show every tool", { query = "" }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
                found.forEach { t -> PixelButton("${t.tool.label}: ${t.description}", { query = ""; open = t.tool }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true) }
            } else {
                if (category == null) {
                    val starred = ToolCatalog.favorites(gear.favorites)
                    if (starred.isNotEmpty()) {
                        SectionLabel("Favourites", icon = "star-piece")
                        MenuGrid(starred.map { entry(it) }) { key -> open = GearTool.valueOf(key) }
                    }
                    val recent = ToolCatalog.recents(gear.recents, gear.favorites)
                    if (recent.isNotEmpty()) {
                        SectionLabel("Recent", icon = "timer-ball")
                        MenuGrid(recent.map { entry(it) }) { key -> open = GearTool.valueOf(key) }
                    }
                }
                ToolCatalog.groups(category).forEach { group ->
                    SectionLabel(group.category.label)
                    MenuList(group.tools.map { entry(it) }, rowTint = true) { key -> open = GearTool.valueOf(key) }
                }
                if (category != null) PixelButton("Show every tool", { category = null }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
        }
    } else {
        LaunchedEffect(tool) { store.gearUsed(tool); store.gearKept(tool) }
        SectionScaffold(tool.label, null, { open = null }, icon = tool.icon, color = ModuleAccent.GEAR.header) {
            HelperBar(model, tool, used)
            val onUse: () -> Unit = { used++ }
            when (tool) {
                GearTool.FLASHLIGHT -> FlashlightTool(model, onUse)
                GearTool.CALCULATOR -> CalculatorTool(model, onUse)
                GearTool.CURRENCY -> CurrencyTool(model, onUse)
                GearTool.PICKER -> PickerTool(model, onUse)
                GearTool.UNITS -> UnitsTool(model, onUse)
                GearTool.TIMER -> TimerTool(model, onUse)
                GearTool.STOPWATCH -> StopwatchTool(model, onUse)
                GearTool.EVERYDAY -> EverydayTool(model, onUse)
                GearTool.WORLD_CLOCK -> WorldClockTool(model, onUse)
                GearTool.COMPASS -> CompassTool(model, onUse)
                GearTool.LEVEL -> LevelTool(model, onUse)
                GearTool.WAYPOINTS -> WaypointsTool(model, onUse)
                GearTool.SOUND -> SoundTool(model, onUse)
                GearTool.QR -> QrTool(model, onUse)
                GearTool.NETWORK -> NetworkTool(model, onUse)
                GearTool.IMAGES -> ImageConverterTool(model, onUse)
                GearTool.GIF -> GifMakerTool(model, onUse)
                GearTool.MEDIA -> MediaConverterTool(model, onUse)
                GearTool.EXIF -> ExifTool(model, onUse)
                GearTool.LOCKET -> LocketTool(model, onUse)
                GearTool.COMPOSITION -> CompositionCameraTool(model, onUse)
            }
        }
    }
}

@Composable
private fun HelperBar(model: AppModel, tool: GearTool, used: Int) {
    val store = model.store
    val helper = (store.gearHelper(tool) as? GearHelper.Owned)?.pokemon
    val candidates = store.gearCandidates(tool)
    var choosing by remember(tool) { mutableStateOf(false) }
    var reaction by remember(tool) { mutableStateOf(false) }
    LaunchedEffect(used) { if (used > 0) { reaction = true; delay(1400); reaction = false } }
    val starred = tool.name in model.data.gear.favorites
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (helper != null) {
            Box(Modifier.size(Sizes.IconL)) {
                AnimatedSprite(helper.form.id, helper.isShiny, helper.nickname, size = Sizes.IconL, animate = false, cosmetic = CosmeticForms.artKey(helper))
                if (reaction) reactionFor(tool).let { (art, name) -> if (art) ItemIcon(name, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-4).dp), size = Sizes.Icon, description = null) else Glyph(name, Pixel.Tone, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-4).dp), size = Sizes.Icon) }
            }
            Text(helper.nickname, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1)
        } else Spacer(Modifier.weight(1f))
        if (candidates.isNotEmpty()) PixelButton(if (choosing) "Done" else "Helper", { choosing = !choosing }, color = Pixel.InkSoft, compact = true)
        PixelIconButton("star", if (starred) "Starred" else "Star", { store.gearFavorite(tool, !starred) }, if (starred) Pixel.Tone else Pixel.InkSoft)
    }
    if (choosing) TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            candidates.forEach { p ->
                ChoiceRow(selected = helper?.id == p.id, onClick = { store.assignGearHelper(tool, p.id); choosing = false }, lead = { AnimatedSprite(p.form.id, p.isShiny, p.nickname, size = Sizes.IconL, animate = false, cosmetic = CosmeticForms.artKey(p)) }) {
                    Column {
                        Text("${p.nickname}, level ${p.level}", style = MaterialTheme.typography.bodyLarge)
                        if (helper?.id != p.id && store.placeOf(p.id) != app.pokeplan.app.Place.Pc) {
                            Text(app.pokeplan.app.Places.label(model.data, p.id), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        }
                    }
                }
            }
            if (helper != null) PixelButton("No helper", { store.clearGearHelper(tool); choosing = false }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
}

private fun reactionFor(tool: GearTool): Pair<Boolean, String> = when (tool) {
    GearTool.FLASHLIGHT -> false to "zap"
    GearTool.CALCULATOR -> false to "check"
    GearTool.CURRENCY -> true to "amulet-coin"
    GearTool.PICKER -> true to "star-piece"
    GearTool.UNITS -> false to "sliders"
    GearTool.TIMER -> false to "clock"
    GearTool.STOPWATCH -> false to "clock"
    GearTool.EVERYDAY -> false to "clipboard"
    GearTool.WORLD_CLOCK -> false to "globe"
    GearTool.COMPASS -> true to "town-map"
    GearTool.LEVEL -> false to "sliders"
    GearTool.WAYPOINTS -> false to "map-pin"
    GearTool.SOUND -> false to "volume-2"
    GearTool.QR -> false to "grid-2x2-2"
    GearTool.NETWORK -> false to "info-box"
    GearTool.IMAGES -> false to "sliders"
    GearTool.GIF -> false to "reload"
    GearTool.MEDIA -> false to "sliders"
    GearTool.EXIF -> false to "sliders"
    GearTool.LOCKET -> false to "sliders"
    GearTool.COMPOSITION -> false to "heart"
}
