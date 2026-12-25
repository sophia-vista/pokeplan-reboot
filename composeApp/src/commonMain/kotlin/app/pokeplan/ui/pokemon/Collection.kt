package app.pokeplan.ui.pokemon

import androidx.compose.foundation.layout.wrapContentHeight
import app.pokeplan.ui.PixelBackground
import app.pokeplan.app.PcBox
import app.pokeplan.ui.screens.focusAction
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import app.pokeplan.ui.overlayRoom
import app.pokeplan.ui.Place
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.theme.TextBox
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import app.pokeplan.app.PcPlace
import app.pokeplan.app.PcSort
import app.pokeplan.app.Places
import app.pokeplan.app.PcView
import app.pokeplan.app.PcHighlight
import app.pokeplan.app.PcSpares
import app.pokeplan.core.pokemon.Transfer
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.HoldToConfirm
import app.pokeplan.app.quest.Quests
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.Guardians
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.reward.Feature
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Tab
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.TypePlate
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.ToggleRow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.quietClickable
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.GlyphKey
import app.pokeplan.ui.theme.RegionLook
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.screens.MenuEntry
import app.pokeplan.ui.screens.MenuList
import app.pokeplan.ui.screens.QuestsView
import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.screens.short

private enum class Section(val title: String, val icon: String) {
    PARTY("Party", "poke-ball"), PC("PC boxes", "storage-key"), DEX("Pokédex", "great-ball"), BAG("Bag", "seal-bag"),
    MART("Poké Mart", "amulet-coin"), QUESTS("Quests", "oaks-letter"),
}

private data class CollectionPage(val section: Section?, val dexEntry: Int?, val pokemon: String?) {
    val depth get() = listOfNotNull(section, dexEntry, pokemon).size
}

@Composable
fun CollectionScreen(
    model: AppModel, startSection: Int = -1, startOpen: String? = null, startParty: Boolean = false, startPcEveryone: Boolean = false,
    onReturnToTab: (Tab) -> Unit = {},
    resetSignal: Int = 0,
) {
    var section by rememberSaveable { mutableStateOf(if (startParty) Section.PARTY else Section.entries.getOrNull(startSection)) }
    var selected by rememberSaveable { mutableStateOf(startOpen) }
    var pcView by remember { mutableStateOf(PcView(everyone = startPcEveryone)) }
    var picking by remember { mutableStateOf<Set<String>?>(null) }
    LaunchedEffect(section, selected) { if (section != Section.PC || selected != null) picking = null }
    var dexView by remember { mutableStateOf(DexView()) }
    var dexEntry by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(model.openPokemonId) { model.openPokemonId?.let { selected = it; model.openPokemonId = null } }
    LaunchedEffect(model.openParty) { if (model.openParty) { section = Section.PARTY; model.openParty = false } }
    var handledReset by rememberSaveable { mutableStateOf(resetSignal) }
    LaunchedEffect(resetSignal) { if (resetSignal != handledReset) { handledReset = resetSignal; section = null; selected = null; dexEntry = null } }
    val player = model.data.player
    val store = model.store

    ScreenSwitch(CollectionPage(section, dexEntry, selected), depth = { it.depth }) { page ->
        val open = page.pokemon?.let { id -> player.pokemon.firstOrNull { it.id == id } }
        if (open != null) {
            PokemonDetail(model, open) {
                selected = null
                model.pokemonReturnTab?.let { tab -> model.pokemonReturnTab = null; onReturnToTab(tab) }
            }
            return@ScreenSwitch
        }

        page.dexEntry?.let { id ->
            DexEntryScreen(model, remember(dexView) { dexView.rows() }, id, open = { dexEntry = it }) { dexEntry = null }
            return@ScreenSwitch
        }

        val current = page.section
        if (current == null) {
            Column(Modifier.fillMaxSize()) {
                ScreenHeader("Pokémon", icon = "poke-ball")
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame().overlayRoom()) {
                    val ready = store.activeQuests.count { store.questReady(it) }
                    MenuList(
                        listOfNotNull(
                            MenuEntry("DEX", "great-ball", "Pokédex", count = "${player.caught.size} caught"),
                            MenuEntry("PARTY", "premier-ball", "Party", count = "${player.party.size} of 6"),
                            MenuEntry("PC", "storage-key", "PC boxes", count = "${player.pokemon.count { inPc(store, it) }}"),
                            if (store.sees(Feature.BAG)) MenuEntry("BAG", "seal-bag", "Bag", count = "${player.inventory.counts.count { it.value > 0 }}") else null,
                            if (store.sees(Feature.COINS)) MenuEntry("MART", "amulet-coin", "Poké Mart", count = "${player.coins} Poké") else null,
                            if (!store.sees(Feature.LEGENDARY_QUESTS)) null else MenuEntry("QUESTS", "oaks-letter", "Quests", count = if (store.activeQuests.isEmpty()) "" else "${store.activeQuests.size}", badge = ready),
                        ),
                    ) { key -> section = Section.valueOf(key) }
                }
            }
            return@ScreenSwitch
        }

        val largeText = LocalDensity.current.fontScale > LARGE_TEXT
        var pcSearch by remember { mutableStateOf(pcView.search.isNotBlank()) }
        var pcFilters by remember { mutableStateOf(false) }
        SectionScaffold(
            current.title, if (current == Section.MART) "${player.coins} Poké" else null, onBack = { section = null }, icon = current.icon, scroll = current != Section.DEX,
            trailing = if (current == Section.DEX && !largeText) ({ DexRegionKey(model, dexView, icon = "globe") { dexView = it } })
            else if (current == Section.PC && player.pokemon.isNotEmpty()) ({
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    GlyphKey("search", "Search", { if (pcSearch) pcView = pcView.copy(search = "", box = 0); pcSearch = !pcSearch })
                    GlyphKey("sliders", "Sort and filters", { pcFilters = !pcFilters })
                }
            }) else null,
        ) {
            when (current) {
                Section.PARTY -> {
                    val regions = listOf(Region.PLAN, Region.CARE, Region.HEAL, Region.MINT, Region.BASE, Region.LINK)
                    var shown by remember { mutableStateOf(Region.PLAN) }
                    val current = shown.takeIf { it in regions } ?: Region.PLAN
                    val at = regions.indexOf(current)
                    PartySwitcher(model, regions, current, { r -> partyOf(player, r) }, { r -> leadOf(player, r) }, ::accentOf) { shown = it }
                    Column(Modifier.fillMaxWidth().swipeBetween(current, { shown = regions[(at - 1 + regions.size) % regions.size] }, { shown = regions[(at + 1) % regions.size] }), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PartyGroup(model, current, partyOf(player, current), leadOf(player, current)?.id, "Lead", { PerksOf(model, current) }) { selected = it }
                        GuardianSlot(model, current, accentOf(current))
                    }
                }
                Section.PC -> {
                    val places = remember(model.data) { PcPlace.all(store.data) }
                    val placeOf = { id: String -> places[id] ?: PcPlace.PC }
                    val inBox = remember(player.pokemon, places) { player.pokemon.count { placeOf(it.id) == PcPlace.PC } }
                    if (player.pokemon.isEmpty()) EmptyState("The PC is empty", icon = "storage-key", action = model.focusAction())
                    else {
                        val total = if (pcView.everyone) player.pokemon.size else inBox
                        val favorites = store.data.favorites
                        val shown = remember(player.pokemon, places, favorites, pcView.copy(box = 0)) { pcView.apply(player.pokemon, placeOf) { it in favorites } }
                        val boxes = pcView.boxCount(shown.size)
                        val at = pcView.box.coerceIn(0, boxes - 1)
                        val highlight = model.data.settings.pcHighlight
                        val spares = remember(model.data, highlight) {
                            if (highlight == PcHighlight.OFF) emptySet() else PcSpares.of(store.data, highlight == PcHighlight.FULL_LINES, store::canTransfer)
                        }
                        val shownSpares = shown.filter { it.id in spares }.map { it.id }
                        val pick = picking
                        if (pick != null) PcPickBar(model, pick, shownSpares) { picking = it }
                        else {
                            PcControls(pcView, { pcView = it }, shown.size, total, pcSearch, pcFilters) {
                                PcHighlightRow(highlight, store::setPcHighlight) { picking = emptySet() }
                            }
                            PcSparesRow(highlight, shownSpares.size) { picking = shownSpares.toSet() }
                        }
                        if (!pcView.everyone && inBox == 0) EmptyState("The PC is empty", icon = "storage-key", action = "Show all Pokémon" to { pcView = pcView.copy(everyone = true, box = 0) })
                        else if (shown.isEmpty()) EmptyState("Nothing matches", action = "Clear filters" to { pcView = pcView.cleared() })
                        else {
                            val style = model.data.pcBoxes[at] ?: PcBox()
                            var styling by remember(at) { mutableStateOf(false) }
                            PcBoxBar(at, boxes, style.name, { styling = !styling }) { pcView = pcView.copy(box = it) }
                            if (styling) PcBoxStyle(style) { store.setPcBox(at, it) }
                            PcBoxFrame(style.wallpaper) { FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                pcView.page(shown).forEach { p ->
                                    val where = if (pcView.everyone) Places.short(store.data, p.id, placeOf(p.id) == PcPlace.LEAD) else null
                                    val choosable = pick != null && store.canTransfer(p.id)
                                    val toggle = { if (choosable && pick != null) picking = if (p.id in pick) pick - p.id else pick + p.id }
                                    PcTile(
                                        p, store.isFavorite(p.id), where, tall = pcView.everyone, spare = p.id in spares,
                                        picked = pick?.let { p.id in it }, choosable = pick == null || choosable,
                                        onLongClick = {
                                            model.haptic()
                                            when {
                                                pick != null -> toggle()
                                                store.canTransfer(p.id) -> picking = setOf(p.id)
                                                else -> model.say(transferRefusal(model, p.id))
                                            }
                                        },
                                    ) { if (pick != null) toggle() else selected = p.id }
                                }
                            } }
                            if (boxes > 1) PcBoxBar(at, boxes, style.name, { styling = !styling }) { pcView = pcView.copy(box = it) }
                        }
                    }
                }
                Section.DEX -> PokedexView(model, dexView, { dexView = it }) { dexEntry = it }
                Section.BAG -> BagView(model) { selected = it }
                Section.MART -> MartView(model)
                Section.QUESTS -> QuestsView(model)
            }
        }
    }
}

private fun partyOf(player: app.pokeplan.core.reward.PlayerState, region: Region): List<OwnedPokemon> = when (region) {
    Region.CARE -> player.partyOf(PartyIds.CARE); Region.HEAL -> player.partyOf(PartyIds.HEAL); Region.MINT -> player.partyOf(PartyIds.MINT); Region.BASE -> player.partyOf(PartyIds.BASE); Region.LINK -> player.partyOf(PartyIds.LINK); else -> player.party
}

private fun leadOf(player: app.pokeplan.core.reward.PlayerState, region: Region): OwnedPokemon? = when (region) {
    Region.CARE -> player.careLead; Region.HEAL -> player.healLead; Region.MINT -> player.mintLead; Region.BASE -> player.baseLead; Region.LINK -> player.linkLead; else -> player.planLead
}

private fun accentOf(region: Region) = when (region) { Region.CARE -> RegionLook.CARE; Region.HEAL -> RegionLook.HEAL; Region.MINT -> RegionLook.MINT; Region.BASE -> RegionLook.BASE; Region.LINK -> RegionLook.LINK; else -> RegionLook.PLAN }.accent

@Composable
private fun PerksOf(model: AppModel, region: Region) = when (region) {
    Region.CARE -> CarePerksCard(model); Region.HEAL -> HealPerksCard(model); Region.MINT -> MintPerksCard(model); Region.BASE -> BasePerksCard(model); Region.LINK -> LinkPerksCard(model); else -> PartyPerksCard(model)
}

@Composable
private fun PartyGroup(
    model: AppModel, region: Region, party: List<OwnedPokemon>, leadId: String?, leadLabel: String,
    perks: @Composable () -> Unit, open: (String) -> Unit,
) {
    var showPerks by remember(region) { mutableStateOf(false) }
    if (party.isEmpty()) {
        EmptyState("No one here yet", icon = "poke-ball", sleeper = true, action = model.focusAction())
        return
    }
    PartyGrid(model, party, leadId, leadLabel, open, tapOpens = true)
    PixelButton(if (showPerks) "Hide perks" else "Perks", { showPerks = !showPerks }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    if (showPerks) perks()
}

@Composable
private fun PcControls(view: PcView, onChange: (PcView) -> Unit, shown: Int, total: Int, searching: Boolean, filtering: Boolean, highlight: @Composable () -> Unit) {
    val change = { v: PcView -> onChange(v.copy(box = 0)) }
    if (searching) PixelField(
        view.search, { change(view.copy(search = it.take(20))) }, Modifier.fillMaxWidth(), singleLine = true,
        label = "Search by name",
    )
    if (filtering) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ToggleRow("Show all Pokémon", view.everyone) { change(view.copy(everyone = it, where = null)) }
        PixelDropdown(PcSort.entries, view.sort, { it?.label ?: "" }, { s -> if (s != null) change(view.copy(sort = s)) }, Modifier.fillMaxWidth(), label = "Sort by")
        if (view.everyone) {
            PixelDropdown(listOf<PcPlace?>(null) + PcPlace.entries, view.where, { it?.label ?: "All" }, { change(view.copy(where = it)) }, Modifier.fillMaxWidth(), label = "Where")
        }
        FormLabel("Show")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            TabButton("Shiny", view.shinyOnly, { change(view.copy(shinyOnly = !view.shinyOnly)) })
            TabButton("Starred", view.starredOnly, { change(view.copy(starredOnly = !view.starredOnly)) })
            TabButton("Duplicates", view.duplicatesOnly, { change(view.copy(duplicatesOnly = !view.duplicatesOnly)) })
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            PokemonType.entries.forEach { t ->
                val on = view.type == t
                Box(
                    Modifier.clip(PixelShape).alpha(if (on || view.type == null) 1f else 0.35f)
                        .clickable(role = Role.Button, onClickLabel = "Show only ${t.label}") { change(view.copy(type = if (on) null else t)) }
                        .semantics { this.selected = on }
                        .then(if (on) Modifier.border(2.dp, Pixel.Ink, PixelShape) else Modifier)
                        .defaultMinSize(minHeight = Spacing.Target)
                        .padding(Spacing.Tight),
                    contentAlignment = Alignment.Center,
                ) { TypePlate(t, width = 56.dp) }
            }
        }
        highlight()
    }
    if (view.filtering) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("$shown of $total", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
        PixelButton("Clear", { onChange(view.cleared()) }, color = Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun PcBoxBar(at: Int, boxes: Int, name: String, style: () -> Unit, go: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        PixelIconButton("arrow-left", "Previous", { go(at - 1) }, Pixel.InkSoft, enabled = at > 0)
        Text(
            name.ifBlank { "Box ${at + 1} of $boxes" },
            Modifier.weight(1f).heightIn(min = Spacing.Target).quietClickable(onClickLabel = "Name and wallpaper", onClick = style).wrapContentHeight(),
            style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
        )
        PixelIconButton("arrow-right", "Next", { go(at + 1) }, Pixel.InkSoft, enabled = at < boxes - 1)
    }
}

@Composable
private fun PcBoxStyle(box: PcBox, change: (PcBox) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelField(box.name, { change(box.copy(name = it.take(PcBox.NAME_LENGTH))) }, Modifier.fillMaxWidth(), singleLine = true, label = "Box name")
        FormLabel("Wallpaper")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            (listOf<String?>(null) + PcBox.WALLPAPERS).forEachIndexed { i, id ->
                if (id == null) TabButton("None", box.wallpaper == null, { change(box.copy(wallpaper = null)) })
                else PixelBackground(
                    id,
                    Modifier.size(Spacing.Target).clip(PixelShape)
                        .then(if (box.wallpaper == id) Modifier.border(2.dp, Pixel.Ink, PixelShape) else Modifier)
                        .clickable(role = Role.Button, onClickLabel = "Wallpaper $i") { change(box.copy(wallpaper = id)) }
                        .semantics { selected = box.wallpaper == id; contentDescription = "Wallpaper $i" },
                    scale = 1,
                ) {}
            }
        }
    }
}

@Composable
private fun PcBoxFrame(wallpaper: String?, content: @Composable () -> Unit) {
    if (wallpaper == null) content() else PixelBackground(wallpaper, Modifier.fillMaxWidth().clip(PixelShape)) {
        Box(Modifier.fillMaxWidth().padding(Spacing.M)) { content() }
    }
}

private fun transferRefusal(model: AppModel, id: String): String = model.store.transferBlock(id)?.reason
    ?: if (model.store.isFavorite(id)) "Starred Pokémon cannot be transferred. Unstar it first." else "It is out on an expedition, so it cannot be transferred now."

@Composable
private fun PcHighlightRow(highlight: PcHighlight, onHighlight: (PcHighlight) -> Unit, choose: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
        PixelDropdown(PcHighlight.entries, highlight, { it?.label ?: "" }, { h -> if (h != null) onHighlight(h) }, Modifier.weight(1f), label = "Highlight duplicates")
        PixelButton("Choose", choose, color = Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun PcSparesRow(highlight: PcHighlight, spares: Int, chooseSpares: () -> Unit) {
    if (highlight != PcHighlight.OFF) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        Text(if (spares == 0) "No spares here." else if (spares == 1) "1 spare: every copy but your best." else "$spares spares: every copy but your best.", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
        if (spares > 0) PixelButton("Choose them", chooseSpares, color = Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun PcPickBar(model: AppModel, picked: Set<String>, highlighted: List<String>, onChange: (Set<String>?) -> Unit) {
    UpTo { onChange(null) }
    val player = model.data.player
    val chosen = player.pokemon.filter { it.id in picked }
    val quotes = chosen.map { Transfer.quote(it) }
    val candies = quotes.sumOf { it.rareCandies }
    val candyRoom = (app.pokeplan.core.pokemon.Inventory.MAX_CANDIES - player.inventory[app.pokeplan.core.pokemon.Items.RARE_CANDY]).coerceAtLeast(0)
    val kept = minOf(candies, candyRoom)
    val poke = quotes.sumOf { it.coins } + (candies - kept)
    val items = quotes.count { it.returnedItem != null }
    val warnings = quotes.flatMap { it.warnings }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(
                if (chosen.isEmpty()) "Tap the Pokémon to transfer." else "${chosen.size} chosen: $kept Exp. Candies and $poke Poké" +
                    (if (kept < candies) " (the candy stack is full)" else "") + (if (items > 0) ", and ${if (items == 1) "1 held item comes" else "$items held items come"} back." else "."),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyLarge,
            )
            if (chosen.isNotEmpty()) Text(
                chosen.take(8).joinToString(", ") { "${it.nickname} (Lv. ${it.level})" } + if (chosen.size > 8) " and ${chosen.size - 8} more" else "",
                style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
            )
            warnings.take(3).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
            if (warnings.size > 3) Text("And ${warnings.size - 3} more warnings.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                val more = highlighted.filter { it !in picked }
                if (more.isNotEmpty()) PixelButton("Select highlighted (${more.size})", { onChange(picked + more) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Cancel", { onChange(null) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
            if (chosen.isNotEmpty()) HoldToConfirm("Hold to transfer ${chosen.size}", {
                val sent = model.store.transferMany(chosen.map { it.id })
                if (sent > 0) model.effect(Sfx.ESCAPE)
                model.say(
                    (if (sent == 1) "Transferred 1" else "Transferred $sent") + ": $kept Exp. Candies and $poke Poké." +
                        if (sent < chosen.size) " ${chosen.size - sent} could not be sent." else "",
                    if (sent < chosen.size) app.pokeplan.ui.FeedbackKind.ERROR else app.pokeplan.ui.FeedbackKind.REWARD,
                )
                onChange(null)
            }, Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PcTile(
    p: OwnedPokemon, favorite: Boolean, where: String?, tall: Boolean, spare: Boolean = false,
    picked: Boolean? = null, choosable: Boolean = true, onLongClick: () -> Unit = {}, onClick: () -> Unit,
) {
    val edge = when { picked == true -> Pixel.Blue; spare -> Pixel.InkSoft; else -> null }
    Column(
        Modifier.width(92.dp).heightIn(min = if (tall) 152.dp else 112.dp).clip(PixelShape)
            .background(if (spare && picked != true) Pixel.Shade else Pixel.Panel)
            .then(if (edge != null) Modifier.border(if (picked == true) 3.dp else 2.dp, edge, PixelShape) else Modifier)
            .alpha(if (choosable) 1f else 0.4f)
            .combinedClickable(
                interactionSource = null, indication = null, role = Role.Button,
                onClickLabel = when (picked) { null -> "Open ${p.nickname}"; true -> "Unchoose ${p.nickname}"; false -> "Choose ${p.nickname}" },
                onLongClickLabel = if (picked == null) "Choose several to transfer" else null,
                onLongClick = onLongClick, onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "${p.nickname}, level ${p.level}" + (if (p.isShiny) ", shiny" else "") + (if (favorite) ", starred" else "") +
                    (if (spare) ", spare" else "") + (where?.let { ", $it" } ?: "") +
                    when { picked == true -> ", chosen"; picked == false && !choosable -> ", cannot be transferred"; else -> "" }
                if (picked != null) selected = picked
            }
            .padding(horizontal = Spacing.XS, vertical = Spacing.S),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Sprite(p.form.id, p.isShiny, "", size = 64.dp, cosmetic = CosmeticForms.artKey(p))
        Text(p.nickname, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            "Lv. ${p.level}" + (if (p.isShiny) ", Shiny" else "") + (if (favorite) ", Starred" else ""),
            style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        when {
            picked == true -> Text("Chosen", style = MaterialTheme.typography.labelMedium, color = Pixel.Blue, maxLines = 1)
            spare -> Text("Spare", style = MaterialTheme.typography.labelMedium, color = Pixel.Ink, maxLines = 1)
        }
        if (where != null) Text(where, style = MaterialTheme.typography.labelMedium, color = Pixel.Blue, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

internal val statNames = listOf("HP", "Attack", "Defense", "Sp. Atk", "Sp. Def", "Speed")

private fun inPc(store: app.pokeplan.app.GameStore, p: OwnedPokemon) = app.pokeplan.app.Places.of(store.data, p.id) == app.pokeplan.app.Place.Pc
