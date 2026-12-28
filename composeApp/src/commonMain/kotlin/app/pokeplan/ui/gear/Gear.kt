package app.pokeplan.ui.gear

import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.GlyphKey
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.theme.Sizes
import androidx.compose.foundation.layout.Spacer
import app.pokeplan.ui.theme.ModuleAccent
import androidx.compose.foundation.clickable
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.PageTabs
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.focusRing
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import app.pokeplan.core.pokemon.GearTool
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.ChoiceRow
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.delay
import app.pokeplan.ui.plan.clock
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short
import app.pokeplan.app.gear.assignGearHelper
import app.pokeplan.app.gear.clearGearHelper
import app.pokeplan.app.gear.gearCandidates
import app.pokeplan.app.gear.gearFavorite
import app.pokeplan.app.gear.gearRemove
import app.pokeplan.app.gear.gearHelper
import app.pokeplan.app.gear.gearKept
import app.pokeplan.app.gear.gearUsed
import app.pokeplan.app.placeOf

@Composable
fun GearScreen(model: AppModel, start: GearTool? = null, onClose: () -> Unit) = app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.GEAR) { GearBody(model, start, onClose) }

@Composable
private fun GearBody(model: AppModel, start: GearTool?, onClose: () -> Unit) {
    var open by remember { mutableStateOf(start) }
    var used by remember { mutableIntStateOf(0) }
    var tabbed by remember { mutableStateOf(false) }
    var alarm by remember { mutableStateOf<String?>(null) }
    val tool = open
    val store = model.store
    val gear = model.data.gear
    var history by remember(tool) { mutableStateOf(false) }
    var sheet by remember(tool) { mutableStateOf(false) }
    if (tool == null) {
        var query by remember { mutableStateOf("") }
        val gone = gear.removed.toSet()
        val recent = ToolCatalog.recents(gear.recents, gear.favorites).filter { it.tool.name !in gone }
        SectionScaffold("Gear", null, onClose, color = ModuleAccent.GEAR.header) {
            PixelField(query, { query = it.take(30) }, Modifier.fillMaxWidth(), singleLine = true, placeholder = "Search tools")
            if (query.isNotBlank()) {
                val found = ToolCatalog.search(query, gear.favorites, gear.recents).filter { it.tool.name !in gone }
                if (found.isEmpty()) {
                    Text("No tool by that name", style = MaterialTheme.typography.titleSmall)
                    PixelButton("Show every tool", { query = "" }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                }
                found.forEach { t -> PixelButton("${t.tool.label}: ${t.description}", { query = ""; open = t.tool }, Modifier.fillMaxWidth(), Pixel.InkSoft, maxLines = 3) }
            } else {
                val top = ToolCatalog.top(gear.favorites).filter { it.tool.name !in gone }
                ToolGrid("Favourites", top) { open = it }
                val latest = recent.filter { r -> top.none { it.tool == r.tool } }
                ToolGrid("Recent", latest) { open = it }
                val shown = (top + latest).map { it.tool }.toSet()
                ToolCatalog.groups().forEach { group ->
                    val tools = group.tools.filter { it.tool !in shown && it.tool.name !in gone }
                    ToolGrid(group.category.label, tools) { open = it }
                }
                RemovedTools(model, ToolCatalog.all.filter { it.tool.name in gone })
            }
        }
    } else {
        val clock = ClockTab.of(tool)
        LaunchedEffect(tool) {
            if (!tabbed) store.gearUsed(tool)
            store.gearKept(tool)
        }
        val editing = alarm
        if (tool == GearTool.ALARM && editing != null) return AlarmPage(model, editing) { alarm = null }
        if (tool == GearTool.COMPOSITION) {
            app.pokeplan.ui.BackHandler { open = null }
            CompositionCameraTool(model, { used++ }) { HelperBar(model, tool, used, offer = true) { sheet = true } }
            if (sheet) HelperSheet(model, tool, { sheet = false }) { open = null }
            return
        }
        SectionScaffold(
            if (clock != null) "Clock" else tool.label, null, { open = null; tabbed = false }, color = ModuleAccent.GEAR.header,
            trailing = {
                if (tool == GearTool.CALCULATOR) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        if (!history) GlyphKey("clock", "History", { history = true })
                        if (model.store.gearHelper(tool) !is GearHelper.Owned) GlyphKey("more-horizontal", "More", { sheet = true })
                    }
                } else GlyphKey("more-horizontal", "More", { sheet = true })
            },
        ) {
            val onUse: () -> Unit = { used++ }
            val helper: @Composable () -> Unit = { HelperBar(model, tool, used) { sheet = true } }
            if (clock != null) PageTabs(ClockTab.entries, clock, { it.label }) { tabbed = true; open = it.tool }
            when (tool) {
                GearTool.ALARM -> AlarmTool(model, onUse) { alarm = it }
                GearTool.FLASHLIGHT -> FlashlightTool(model, onUse)
                GearTool.CALCULATOR -> CalculatorTool(model, onUse, history, helper) { history = false }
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
                GearTool.PDF -> PdfTool(model, onUse)
                GearTool.COMPOSITION -> Unit
            }
            if (tool != GearTool.CALCULATOR) helper()
            if (sheet) HelperSheet(model, tool, { sheet = false }) { open = null }
        }
    }
}

@Composable
private fun ToolGrid(title: String, tools: List<ToolInfo>, onOpen: (GearTool) -> Unit) {
    if (tools.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelTitle(title, Modifier.semantics { heading() })
        tools.chunked(TOOLS_PER_ROW).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                row.forEach { t ->
                    Column(
                        Modifier.weight(1f).focusRing(DialogueShape).clickable(role = Role.Button) { onOpen(t.tool) }.clearAndSetSemantics { contentDescription = t.tool.label; role = Role.Button; onClick { onOpen(t.tool); true } },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
                    ) {
                        Portrait(t.face, false, t.tool.label, size = pagePortraitSize())
                        Text(t.short, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
                repeat(TOOLS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private const val TOOLS_PER_ROW = 4

@Composable
private fun RemovedTools(model: AppModel, tools: List<ToolInfo>) {
    if (tools.isEmpty()) return
    Column {
        PixelTitle("Removed tools", Modifier.semantics { heading() })
        tools.forEach { t ->
            app.pokeplan.ui.world.FactRow(
                t.tool.label, if (t.tool == GearTool.LOCKET) "Its screen reading permission is off" else "Removed by you",
                lead = { Portrait(t.face, false, t.tool.label, size = pagePortraitSize()) }, action = "Add",
                onClick = {
                    model.store.gearRemove(t.tool, false)
                    if (t.tool == GearTool.LOCKET) model.services.locket?.setAvailable(true)
                },
            )
        }
    }
}

@Composable
private fun HelperBar(model: AppModel, tool: GearTool, used: Int, offer: Boolean = false, onOpen: () -> Unit) {
    val helper = (model.store.gearHelper(tool) as? GearHelper.Owned)?.pokemon
    var reaction by remember(tool) { mutableStateOf(false) }
    LaunchedEffect(used) { if (used > 0) { reaction = true; delay(1400); reaction = false } }
    if (helper == null) {
        if (offer) PixelButton("Helper", onOpen, color = Pixel.InkSoft, compact = true)
        return
    }
    Row(
        Modifier.focusRing(DialogueShape).clickable(role = Role.Button, onClick = onOpen)
            .clearAndSetSemantics { contentDescription = "Helper: ${helper.nickname}"; role = Role.Button; onClick { onOpen(); true } },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        Box {
            Portrait(helper.shownForm.id, helper.isShiny, helper.nickname, size = pagePortraitSize(), cosmetic = CosmeticForms.artKey(helper))
            if (reaction) reactionFor(tool).let { (art, name) -> if (art) ItemIcon(name, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-4).dp), size = Sizes.Icon, description = null) else Glyph(name, Pixel.Tone, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-4).dp), size = Sizes.Icon) }
        }
        Text(helper.nickname, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1)
    }
}


@Composable
private fun HelperSheet(model: AppModel, tool: GearTool, onClose: () -> Unit, onRemoved: () -> Unit) {
    val store = model.store
    val helper = (store.gearHelper(tool) as? GearHelper.Owned)?.pokemon
    val starred = tool.name in model.data.gear.favorites
    NavSheet(tool.label, onClose) {
        PixelButton(if (starred) "Remove from favourites" else "Add to favourites", { store.gearFavorite(tool, !starred); onClose() }, Modifier.fillMaxWidth(), if (starred) Pixel.Tone else Pixel.InkSoft)
        PixelButton("Remove from Gear", {
            store.gearRemove(tool, true)
            if (tool == GearTool.LOCKET) model.services.locket?.let { it.turnOff(); it.setAvailable(false) }
            onClose()
            onRemoved()
        }, Modifier.fillMaxWidth(), Pixel.InkSoft)
        Text("Nothing is deleted. Add it back from Removed tools at the foot of Gear.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        val candidates = store.gearCandidates(tool)
        if (candidates.isNotEmpty()) Text("Helper", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
        candidates.forEach { p ->
            ChoiceRow(selected = helper?.id == p.id, onClick = { store.assignGearHelper(tool, p.id); onClose() }, lead = { Portrait(p.shownForm.id, p.isShiny, p.nickname, size = pagePortraitSize(), cosmetic = CosmeticForms.artKey(p)) }) {
                Column {
                    Text("${p.nickname}, level ${p.level}", style = MaterialTheme.typography.bodyLarge)
                    if (helper?.id != p.id && store.placeOf(p.id) != app.pokeplan.app.Place.Pc) {
                        Text(app.pokeplan.app.Places.label(model.data, p.id), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                }
            }
        }
        if (helper != null) PixelButton("No helper", { store.clearGearHelper(tool); onClose() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

private fun reactionFor(tool: GearTool): Pair<Boolean, String> = when (tool) {
    GearTool.FLASHLIGHT -> false to "zap"
    GearTool.CALCULATOR -> false to "check"
    GearTool.CURRENCY -> true to "amulet-coin"
    GearTool.PICKER -> true to "star-piece"
    GearTool.UNITS -> false to "sliders"
    GearTool.ALARM -> false to "bell"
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
    GearTool.PDF -> true to "oaks-letter"
}
