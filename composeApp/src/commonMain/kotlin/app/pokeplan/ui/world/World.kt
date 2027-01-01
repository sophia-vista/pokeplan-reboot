package app.pokeplan.ui.world

import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.overlayRoom
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.pokeplan.ui.theme.GlyphKey
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.world.ownsShiny
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.ModuleAccent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import app.pokeplan.ui.TypePlate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.pokeplan.ui.Glyph
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.ui.BackHandler
import androidx.compose.ui.unit.dp
import app.pokeplan.app.Origin
import app.pokeplan.app.worldMissing
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.Items
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.describe
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Emotion
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.ChoiceRow
import app.pokeplan.ui.theme.FieldLabel
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.world.WorldData
import app.pokeplan.world.JournalLine
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.world.Dungeons
import app.pokeplan.world.FloorEvents
import app.pokeplan.world.AbilityPerks
import app.pokeplan.world.Facility
import app.pokeplan.world.Research
import app.pokeplan.world.WorldSkill
import app.pokeplan.world.MissionKind
import app.pokeplan.world.Missions
import app.pokeplan.world.ExplorerRank
import app.pokeplan.world.Story
import app.pokeplan.world.Legends
import app.pokeplan.world.bonusText
import app.pokeplan.world.displayName
import app.pokeplan.world.levelIn
import app.pokeplan.world.grantedForm
import app.pokeplan.world.WorldLayer
import app.pokeplan.world.WorldEvent
import app.pokeplan.world.WorldSim
import app.pokeplan.world.WorldTeam
import app.pokeplan.world.ContestKind
import app.pokeplan.world.Contests
import app.pokeplan.world.Pokeathlon
import app.pokeplan.world.Raids
import kotlinx.coroutines.delay
import app.pokeplan.ui.plan.clock
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.Cutscene
import app.pokeplan.ui.screens.MenuEntry
import app.pokeplan.ui.screens.MenuGrid
import app.pokeplan.ui.screens.ModuleMenuKey
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.MenuList
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.ModuleLeadStage
import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.WorldSettings
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.screens.short
import app.pokeplan.app.world.shopDay
import app.pokeplan.app.world.worldAbandonMission
import app.pokeplan.app.world.worldAcceptMission
import app.pokeplan.app.world.worldRedrawOffer
import app.pokeplan.app.world.worldRefillOffers
import app.pokeplan.app.world.worldApplyPreset
import app.pokeplan.app.world.worldAssign
import app.pokeplan.app.world.worldBrew
import app.pokeplan.app.world.worldBuy
import app.pokeplan.app.world.worldChoose
import app.pokeplan.app.world.worldClaimAll
import app.pokeplan.app.world.worldClaimMission
import app.pokeplan.app.world.worldClaimResearch
import app.pokeplan.app.world.worldDeletePreset
import app.pokeplan.app.world.worldIdle
import app.pokeplan.app.world.worldOpenTreasure
import app.pokeplan.app.world.worldQuickSend
import app.pokeplan.app.world.worldRecommend
import app.pokeplan.app.world.worldReplaceTeam
import app.pokeplan.app.world.worldRecall
import app.pokeplan.app.world.worldRecolourTeam
import app.pokeplan.app.world.worldRecruit
import app.pokeplan.app.world.worldRenameTeam
import app.pokeplan.app.world.worldSavePreset
import app.pokeplan.app.world.worldSettle
import app.pokeplan.app.world.worldStart
import app.pokeplan.app.world.worldStartPursuit
import app.pokeplan.app.world.worldSwap
import app.pokeplan.app.world.worldTrain
import app.pokeplan.app.world.worldUpgrade
import app.pokeplan.app.world.WorldDigest

/** The green of a dungeon's daily bonus line, on the picker, the confirmation and a running team's card. */
private val ModifierGreen = Color(0xFFA8E6C1)

enum class WorldSection(val label: String, val icon: String) {
    EXPLORE("Map", "town-map"), TEAMS("Teams", "exp-share"), TOWN("Town", "scope-lens"), ARCHIVE("Journal", "oaks-letter"),
    SKILLS("Skills", "ability-capsule"), BAG("Finds", "seal-bag"), GAMES("Game Corner", "poke-ball"), SETTINGS("Settings", "storage-key"),
    SEND("Send a team", "exp-share"),
    SHOP("Kecleon", "rare-candy"),
    RAID("Raid den", "exp-share"),
    ALL_TEAMS("All teams", "exp-share"),
    RESCUE("Rescue Base", "pmd2-021"),
    DIVE("Guild Expedition", "town-map"),
    UNDERGROUND("Underground", "skull-fossil"),
    SAFARI("Safari Zone", "safari-ball"),
    AVENUE("Join Avenue", "amulet-coin"),
    MAISON("Battle Maison", "power-bracer"),
    PELAGO("Poké Pelago", "berry-sweet"),
    STADIUM("Stadium League", "dynamax-band"),
    VILLAGE("Village Defence", "timer-ball"),
    ACE("Ace Tournament", "tera-orb"),
    CONTESTS("Contests", "pokeblock-case"),
    ATHLON("Pokéathlon", "medal-box");

    val isRegionGame: Boolean get() = this == UNDERGROUND || this == SAFARI || this == AVENUE || this == MAISON || this == PELAGO || this == VILLAGE || this == ACE || this == STADIUM || this == CONTESTS || this == ATHLON
}

@Composable
internal fun WorldScreen(model: AppModel, openPokemon: (String) -> Unit = {}) = app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.WORLD) { WorldBody(model, openPokemon) }

@Composable
private fun WorldBody(model: AppModel, openPokemon: (String) -> Unit) {
    // Opening World settles from elapsed time; no poll. While the screen is in front, one timer waits for the next
    // floor the save predicts (the same instant the AppAlerts floor alarm is set for) and settles once, then re-arms.
    LaunchedEffect(Unit) { model.store.worldSettle(); model.worldNow = model.store.nowMillis }
    val roster = model.data.player.pokemon
    val due = remember(model.data.world, roster) { WorldSim.nextFloorAt(model.data.world, roster, model.store.nowMillis) }
    val foreground = rememberInForeground()
    LaunchedEffect(due, foreground) {
        if (due == null || !foreground) return@LaunchedEffect
        delay((due - model.store.nowMillis).coerceAtLeast(1L))
        model.store.worldSettle()
        model.worldNow = model.store.nowMillis
    }
    ScreenSwitch(model.worldSection, depth = { if (it == null) 0 else 1 }) { section -> WorldPage(model, section, openPokemon) }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun WorldPage(model: AppModel, section: WorldSection?, openPokemon: (String) -> Unit) {
    val toToday = { model.worldSection = null }
    val toMap = { model.worldSection = WorldSection.EXPLORE }
    val color = Module.WORLD.look.header
    when (section) {
        null -> {
            val toModules = { model.module = null }
            BackHandler(enabled = true, onBack = toModules)
            Column(Modifier.fillMaxSize()) {
                ScreenHeader(Module.WORLD.label, mark = { app.pokeplan.ui.screens.ModuleMark(Module.WORLD) }, onBack = toModules, color = color, trailing = { WorldMenuKey(model) })
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame().overlayRoom(), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                    WorldTodayView(model, openPokemon)
                }
            }
        }
        WorldSection.EXPLORE -> if (model.worldExploreGuild) {
            SectionScaffold("Jobs", "${model.data.world.missions.size} of ${Missions.MAX_ACTIVE} held", onBack = { model.worldExploreGuild = false }, color = color, region = true, trailing = { WorldMenuKey(model) }) { WorldMissionsView(model) }
        } else {
            val world = model.data.world
            SectionScaffold("Map", "${world.rank.label} rank", onBack = toToday, color = color, region = true, trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                if (Missions.boardOpen(world)) {
                    val n = world.missions.count { it.done }
                    Box {
                        GlyphKey("clipboard", if (n > 0) "Jobs $n" else "Jobs", { model.worldExploreGuild = true })
                        if (n > 0) Text(
                            "$n", Modifier.align(Alignment.TopEnd).background(Pixel.Panel).padding(horizontal = Spacing.XS).clearAndSetSemantics {},
                            style = MaterialTheme.typography.labelSmall, color = Pixel.Ink,
                        )
                    }
                }
                WorldMenuKey(model)
                }
            }) { WorldMapView(model) }
        }
        WorldSection.SEND -> {
            val place = model.worldSendPlace?.let { app.pokeplan.world.Pursuits.place(model.data.world, it) }
            val back = { model.worldSection = model.worldSendFrom }
            if (place == null) {
                SectionScaffold(section.label, null, onBack = back, color = color, region = true) {
                    Text("Pick a place on the Map first.", style = MaterialTheme.typography.bodyLarge)
                    PixelButton("Open the Map", { model.worldSection = WorldSection.EXPLORE }, Modifier.fillMaxWidth(), Module.WORLD.look.accent)
                }
            } else {
                val state = remember(place.id, model.worldPursuit) { SendState().also { it.slot = sendSlotToOpen; sendSlotToOpen = null } }
                val sending = Sending(model, state, place)
                SectionScaffold(if (state.picking) sending.team.title else place.name, if (state.picking) "${sending.members.size} of ${WorldTeam.MAX_MEMBERS} picked" else sending.team.title, onBack = back, color = color, region = true, trailing = { WorldMenuKey(model) }, foot = { SendFoot(sending) }) { SendPage(sending) }
            }
        }
        WorldSection.SHOP -> {
            val state = remember { ShopState() }
            val new = app.pokeplan.world.KecleonShop.shelf(model.store.shopDay).size
            SectionScaffold(section.label, "$new new today", onBack = { model.worldSection = WorldSection.TOWN }, color = color, region = true, trailing = {
                when (state.tab) {
                    ShopTab.BATTLE -> Purse("${model.data.world.battlePoints} BP", "to spend")
                    ShopTab.PRIZES -> Purse("${model.data.world.prizes.values.sum()} left", "to claim")
                    else -> Purse("${model.data.player.coins} Poké", "to spend")
                }
            }, foot = { KecleonFoot(model, state) }) { KecleonPage(model, state) }
        }
        WorldSection.RAID -> {
            val layer = app.pokeplan.world.WorldLayer.entries.firstOrNull { it.id == model.worldRaidLayer } ?: app.pokeplan.world.WorldLayer.RESCUE
            SectionScaffold(section.label, layer.label, onBack = { model.worldSection = WorldSection.EXPLORE }, color = color, region = true, trailing = { WorldMenuKey(model) }) { WorldRaidView(model, layer) }
        }
        WorldSection.ALL_TEAMS -> SectionScaffold(section.label, teamsOut(model), onBack = { model.worldSection = WorldSection.TEAMS }, color = color, region = true, trailing = { WorldMenuKey(model) }) { WorldAllTeamsView(model) }
        WorldSection.RESCUE -> RescueBaseView(model, onBack = toMap)
        WorldSection.DIVE -> DeepDiveView(model, onBack = toMap)
        WorldSection.UNDERGROUND -> UndergroundView(model, onBack = toMap)
        WorldSection.SAFARI -> SafariView(model, onBack = toMap)
        WorldSection.AVENUE -> AvenueView(model, onBack = toMap)
        WorldSection.MAISON -> MaisonView(model, onBack = toMap)
        WorldSection.PELAGO -> PelagoView(model, onBack = toMap)
        WorldSection.STADIUM -> StadiumView(model, onBack = toMap)
        WorldSection.VILLAGE -> VillageView(model, onBack = toMap)
        WorldSection.ACE -> AceTournamentView(model, onBack = toMap)
        WorldSection.CONTESTS -> SectionScaffold(section.label, "Ribbons ${Contests.ribbons(model.data.world)} of ${Contests.RIBBONS}", onBack = toMap, color = color, region = true) { WorldContestView(model) }
        WorldSection.ATHLON -> SectionScaffold(section.label, "Medals ${Pokeathlon.medals(model.data.world)} of ${Pokeathlon.ALL_MEDALS}", onBack = toMap, color = color, region = true) { WorldAthlonView(model) }
        WorldSection.GAMES -> WorldGameCornerView(model, onBack = toToday)
        else -> SectionScaffold(model.worldTownTitle?.takeIf { section == WorldSection.TOWN } ?: section.label, pageFact(model, section), onBack = toToday, color = color, region = true, trailing = { WorldMenuKey(model) }) {
            when (section) {
                WorldSection.SKILLS -> WorldSkillsView(model)
                WorldSection.TOWN -> WorldTownView(model)
                WorldSection.ARCHIVE -> WorldJournalView(model)
                WorldSection.TEAMS -> WorldTeamsView(model)
                WorldSection.BAG -> WorldBagView(model, openPokemon)
                WorldSection.SETTINGS -> app.pokeplan.ui.screens.SettingsFrame(model, app.pokeplan.ui.screens.Module.WORLD) { WorldSettings(model) }
                else -> Unit
            }
        }
    }
}

private fun teamsOut(model: AppModel): String {
    val teams = model.data.world.teams.filter { it.members.isNotEmpty() }
    return "${teams.count { it.expedition != null }} of ${teams.size} out"
}

private fun pageFact(model: AppModel, section: WorldSection): String? {
    val world = model.data.world
    return when (section) {
        WorldSection.TOWN -> when (model.worldTownTitle) {
            TownPage.CAFE.title -> {
                val left = world.brewUntil - (model.worldNow.takeIf { it > 0 } ?: model.store.nowMillis)
                if (left > 0) "Brew, ${duration(left)} left" else "No brew running"
            }
            TownPage.LAB.title -> facilityFact(world, Facility.LAB)
            TownPage.CAMP.title -> facilityFact(world, Facility.CAMP)
            TownPage.SWAP.title -> "${app.pokeplan.world.SwapShop.GIVE} berries for one"
            else -> "${model.data.player.coins} Poké"
        }
        WorldSection.TEAMS -> teamsOut(model)
        WorldSection.ARCHIVE -> world.episodesDone.size.let { if (it == 1) "1 story read" else "$it stories read" }
        WorldSection.SKILLS -> "${WorldSkill.entries.sumOf { world.skillLevel(it) }} levels"
        WorldSection.BAG -> "${world.finds.size} Pokémon to meet"
        else -> null
    }
}

private fun facilityFact(world: WorldData, facility: Facility): String = "Level ${world.facilityLevel(facility)} of ${Facility.MAX_LEVEL}"

@Composable
private fun WorldMenuKey(model: AppModel) {
    fun entry(s: WorldSection, tint: Color = ModuleAccent.WORLD.accent) = MenuEntry(s.name, s.icon, s.label, tint = tint)
    val sections = listOf(
        entry(WorldSection.EXPLORE), entry(WorldSection.TEAMS), entry(WorldSection.TOWN),
        entry(WorldSection.ARCHIVE), entry(WorldSection.GAMES), entry(WorldSection.SETTINGS, Pixel.InkSoft),
    )
    val here = model.worldSection
    val extras: (@Composable (close: () -> Unit) -> Unit)? = when (here) {
        WorldSection.TOWN -> { close ->
            listOf(WorldSection.BAG, WorldSection.SKILLS).forEach { s -> PixelButton(s.label, { close(); model.worldSection = s }, Modifier.fillMaxWidth(), Pixel.InkSoft) }
        }
        WorldSection.ARCHIVE -> { close ->
            PixelButton("Research notebook", { close(); journalPageToOpen = JournalPage.RESEARCH }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            if (model.data.world.journal.isNotEmpty()) PixelButton("All events", { close(); journalPageToOpen = JournalPage.LOG }, Modifier.fillMaxWidth(), Pixel.InkSoft)
        }
        else -> null
    }
    ModuleMenuKey(model, Module.WORLD, sections, here?.name, page = extras) { key -> model.worldSection = key?.let(WorldSection::valueOf) }
}

@Composable
internal fun LegendsCard(model: AppModel, layer: WorldLayer) {
    val quests = Legends.of(layer)
    if (quests.isEmpty()) return
    val world = model.data.world
    GroupBox("Legendary quests") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            quests.forEach { q ->
                val done = world.hasLegend(q.id)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    AnimatedSprite(q.grantedForm().id, model.data.player.ownsShiny(q), q.displayName(), size = Spacing.Target, animate = false)
                    Column(Modifier.weight(1f)) {
                        Text(q.displayName(), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            when {
                                done -> "Joined you"
                                q.afterGuardian && !world.layerDone(layer) -> "Face the Guardian of ${layer.label} first"
                                else -> "${Legends.progress(world, q)} of ${q.clears}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (done) Text("Gives: ${q.bonusText(q.levelIn(model.data.player.pokemon))}", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
                    }
                }
            }
        }
    }
}

internal fun missionGoal(model: AppModel, m: app.pokeplan.world.MissionDef, p: app.pokeplan.world.MissionProgress): String {
    val world = model.data.world
    val where = m.dungeonId?.let { "floor ${m.floor} of ${Dungeons.byId(it)?.name}" }
    return when (m.kind) {
        MissionKind.COLLECT -> "Find ${m.count} berries: ${minOf(p.progress, m.count)} so far."
        MissionKind.RESCUE -> "Reach $where to bring the lost Pokémon home." // copy-ok: game
        MissionKind.EXPLORE -> "Reach $where."
        MissionKind.PHOTO -> "Reach $where to photograph ${m.subject?.let { Dex.species(it).name }}."
        MissionKind.ESCORT -> "Reach $where with a team of at least ${m.count} Pokémon." // copy-ok: game
        MissionKind.DEFEAT -> {
            val here = m.dungeonId?.let { Dungeons.byId(it) }
            val best = here?.let { d -> world.teams.maxOfOrNull { t -> WorldSim.power(t.members.mapNotNull { id -> model.data.player.pokemon.firstOrNull { it.id == id } }, d) } } ?: 0.0
            "Reach $where with a team of power ${m.count} or more (your best team: ${best.toInt()})." // copy-ok: game
        }
        MissionKind.INVESTIGATION -> "Open ${m.count} side paths in ${m.dungeonId?.let { Dungeons.byId(it)?.name }}: ${minOf(p.progress, m.count)} so far." // copy-ok: game
        MissionKind.CHALLENGE -> "Reach $where with a team of at most ${m.count} ${if (m.count == 1) "Pokémon" else "Pokémon"}." // copy-ok: game
        MissionKind.STORY -> "Open chapter ${m.count} of the ${Missions.layerOf(m).label} story."
        MissionKind.DELIVER -> "Reach $where, then hand over ${m.giveCount} x ${Items.name(m.give ?: "")} from your Bag." // copy-ok: game
    }
}

@Composable
private fun JobCard(title: String, icon: (@Composable () -> Unit)?, reward: app.pokeplan.world.MissionDef, value: String, about: @Composable () -> Unit, actions: @Composable () -> Unit) {
    GroupBox {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                icon?.invoke()
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                if (value.isNotEmpty()) Text(value, style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
            }
            about()
            MissionReward(reward)
            actions()
        }
    }
}

@Composable
private fun DailyOffers(model: AppModel) {
    val store = model.store
    val world = model.data.world
    val day = (store.nowMillis + store.utcOffsetMillis).floorDiv(86_400_000L)
    val room = world.missions.size < Missions.MAX_ACTIVE
    WorldHead("Today's board")
    val offers = world.offers.mapNotNull { id -> Missions.byId(id)?.let { id to it } }
    offers.forEach { (id, m) -> OfferRow(m, room) { store.worldAcceptMission(id) } }
    if (world.offers.isEmpty()) Text("Every offer is taken. New ones come tomorrow.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    else PixelButton("New offer for one", { store.worldRedrawOffer() }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = day > world.redrawDay)
    val chains = app.pokeplan.world.Chains.next(world)
    if (chains.isNotEmpty()) {
        WorldHead("Chains")
        chains.forEach { m -> OfferRow(m, room) { store.worldAcceptMission(m.id) } }
    }
    Text("${world.missions.size} of ${Missions.MAX_ACTIVE} jobs held", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
}

@Composable
private fun OfferRow(m: app.pokeplan.world.MissionDef, room: Boolean, take: () -> Unit) {
    val asker = m.asker?.let { app.pokeplan.core.dex.Dex.species(it) }
    val reward = listOfNotNull(
        "${m.poke} Poké", m.itemId?.let { Items.name(it) }, "a gold box".takeIf { m.box > 0 }, m.pokemon?.let { app.pokeplan.core.dex.Dex.species(it).name },
    ).joinToString(", ")
    val where = m.dungeonId?.let { id -> Dungeons.byId(id)?.let { "${it.name}, floor ${m.floor}" } } ?: "Find ${m.count} berries"
    val wants = m.wants?.let { " A ${it.name.lowercase().replaceFirstChar(Char::uppercase)} type pays half as much again." }.orEmpty()
    JobCard(
        m.title, asker?.let { s -> @Composable { app.pokeplan.ui.Portrait(app.pokeplan.core.dex.Dex.defaultForm(s.id).id, false, s.name, size = app.pokeplan.ui.pagePortraitSize()) } },
        m, "",
        about = { Text("${asker?.let { "${it.name} asks. " }.orEmpty()}$where. $reward.$wants", style = MaterialTheme.typography.bodyMedium) },
        actions = { if (room) PixelButton("Take", take, Modifier.fillMaxWidth(), Module.WORLD.look.accent, compact = true) },
    )
}

@Composable
private fun MissionReward(m: app.pokeplan.world.MissionDef) {
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), itemVerticalAlignment = Alignment.CenterVertically) {
        ItemIcon(app.pokeplan.world.PmdArt.POKE_COIN, size = Sizes.IconS, description = "Poké")
        Text("${m.poke}", style = MaterialTheme.typography.bodyMedium)
        Text("${m.xp} XP", style = MaterialTheme.typography.bodyMedium)
        m.itemId?.let { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) { ItemIcon(it, size = Sizes.IconS, description = Items.name(it)); Text("x${m.itemCount}", style = MaterialTheme.typography.bodyMedium) } }
        if (m.box > 0) Text("Gold box", style = MaterialTheme.typography.bodyMedium)
        m.pokemon?.let { Text(app.pokeplan.core.dex.Dex.species(it).name, style = MaterialTheme.typography.bodyMedium) }
    }
}

private fun missionIcon(kind: MissionKind): String = when (kind) {
    MissionKind.EXPLORE -> "town-map"
    MissionKind.COLLECT -> "seal-bag"
    MissionKind.RESCUE -> "friend-ball"
    MissionKind.DELIVER -> "journal"
    MissionKind.ESCORT -> "exp-share"
    MissionKind.DEFEAT -> "scope-lens"
    MissionKind.INVESTIGATION -> "scope-lens"
    MissionKind.CHALLENGE -> "exp-share"
    MissionKind.STORY -> "oaks-letter"
    MissionKind.PHOTO -> "photo-album"
}


private val BOARD_BANNER = 96.dp

private enum class BoardTab(val label: String) { MINE("Mine"), TODAY("Today"), GUILD("Guild") }

@Composable
private fun WorldMissionsView(model: AppModel) {
    val store = model.store
    var givingUp by remember { mutableStateOf<String?>(null) }
    val world = model.data.world
    if (!Missions.boardOpen(world)) {
        WorldBanner("map:sky-g01p02a", "The mission board", "Opens at Bronze rank", sky = Color(0xFF101038), height = BOARD_BANNER, top = true)
        return
    }
    val day = (store.nowMillis + store.utcOffsetMillis).floorDiv(86_400_000L)
    LaunchedEffect(day, world.offerDay) { store.worldRefillOffers() }
    var tab by rememberSaveable { mutableStateOf(if (world.missions.isEmpty()) BoardTab.TODAY else BoardTab.MINE) }
    WorldBanner("map:sky-g01p02a", "The mission board", "${world.missions.count { it.done }} ready to report, ${world.missions.size} of ${Missions.MAX_ACTIVE} taken", sky = Color(0xFF101038), height = BOARD_BANNER, top = true)
    app.pokeplan.ui.screens.PageTabs(BoardTab.entries, tab, { it.label }) { tab = it }
    if (tab == BoardTab.MINE) SectionGroup {
        val ready = world.missions.count { it.done }
        if (ready > 0) PixelButton(if (ready == 1) "Claim 1 finished" else "Claim all $ready finished", { if (store.worldClaimAll() > 0) model.confirmFeel(Sfx.CONFIRM) }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
        if (world.missions.isEmpty()) Text("No job taken.", style = MaterialTheme.typography.bodyMedium)
        world.missions.mapNotNull { p -> Missions.byId(p.id)?.let { p to it } }.forEach { (p, m) ->
            JobCard(
                m.title, { ItemIcon(missionIcon(m.kind), size = Sizes.Icon, description = null) }, m, if (p.done) "Done" else "",
                about = {
                Text(
                    missionGoal(model, m, p),
                    style = MaterialTheme.typography.bodyLarge,
                )
                },
                actions = {
                val needed = m.give?.let { it to m.giveCount }
                val haveIt = needed == null || model.data.player.inventory.has(needed.first, needed.second)
                if (p.done && !haveIt) Text("Needs ${needed!!.second} x ${Items.name(needed.first)} in your Bag.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Red)
                if (p.done) PixelButton("Report back", { if (store.worldClaimMission(p.id)) model.confirmFeel(Sfx.MISSION_SUCCESS) }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, enabled = haveIt, compact = true)
                else if (givingUp == p.id) Confirm("Give up ${m.title}?", "Give up", "Keep it", { givingUp = null; store.worldAbandonMission(p.id) }, { givingUp = null })
                else PixelButton("Give up", { givingUp = p.id }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                },
            )
        }
    }
    if (tab == BoardTab.TODAY) SectionGroup { DailyOffers(model) }
    if (tab == BoardTab.GUILD) SectionGroup {
    val board = Missions.board(world, model.worldNow.takeIf { it > 0 } ?: store.nowMillis, store.utcOffsetMillis)
    val available = board.filter { it.state == Missions.BoardState.AVAILABLE }
    var region by remember { mutableStateOf<app.pokeplan.world.WorldLayer?>(null) }
    val regions = available.map { Missions.layerOf(it.mission) }.distinct()
    if (regions.size > 1) PixelDropdown(listOf<app.pokeplan.world.WorldLayer?>(null) + regions, region, { it?.label ?: "All" }, { region = it }, Modifier.fillMaxWidth())
    val offered = available.filter { region == null || Missions.layerOf(it.mission) == region }
    if (offered.isEmpty()) Text("Nothing new for your rank right now.", style = MaterialTheme.typography.bodyMedium)
    offered.forEach { entry ->
        val m = entry.mission
        JobCard(
            "${m.kind.label}: ${m.title}", { ItemIcon(missionIcon(m.kind), size = Sizes.Icon, description = null) }, m, "",
            about = {
                if (m.kind == MissionKind.RESCUE && m.rescued != null) RescueCall(m) else Text(m.story, style = MaterialTheme.typography.bodyMedium)
                val place = m.dungeonId?.let { id -> Dungeons.byId(id)?.let { "${it.name}, ${it.layer.label}, floor ${m.floor}" } } ?: "Any dungeon"
                Text("$place, ${entry.repeats}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            },
            actions = {
                if (world.missions.size >= Missions.MAX_ACTIVE) Text("You hold ${Missions.MAX_ACTIVE} jobs: finish or give one up first.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Red) // copy-ok: game
                PixelButton("Take the job", { store.worldAcceptMission(m.id) }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, compact = true, enabled = world.missions.size < Missions.MAX_ACTIVE)
            },
        )
    }
    val others = board.filter { it.state == Missions.BoardState.UNAVAILABLE }
    var showOthers by remember { mutableStateOf(false) }
    if (others.isNotEmpty()) {
        PixelButton(if (showOthers) "Hide the others" else "Not available now (${others.size})", { showOthers = !showOthers }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (showOthers) others.forEach { Text("${it.mission.kind.label}: ${it.mission.title}. ${it.reason} ${it.repeats}.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
    }
    }
}

@Composable
private fun WorldSkillsView(model: AppModel) {
    val world = model.data.world
    GroupBox {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            WorldSkill.entries.forEachIndexed { i, skill ->
                if (i > 0) Rule()
                val xp = world.skillXp[skill.name] ?: 0
                val level = world.skillLevel(skill)
                Text("${skill.label}, level $level", style = MaterialTheme.typography.titleSmall)
                Text("${skill.blurb}: ${skill.bonus}.", style = MaterialTheme.typography.bodyMedium)
                val helpers = world.teams.flatMap { t -> t.members.mapNotNull { id -> model.data.player.pokemon.firstOrNull { it.id == id } } }
                    .filter { it.ability in AbilityPerks.bySkill.getValue(skill) }
                if (helpers.isNotEmpty()) Text("Helped by ${helpers.joinToString { "${it.nickname} (${it.ability})" }}: +${minOf(helpers.size, AbilityPerks.MAX_BONUS)} levels while they explore.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
                if (level < WorldSkill.MAX_LEVEL) {
                    val from = WorldSkill.xpFor(level)
                    val to = WorldSkill.xpFor(level + 1)
                    PixelBar(((xp - from).toFloat() / (to - from)).coerceIn(0f, 1f), Modifier.fillMaxWidth(), Module.WORLD.look.accent, label = "$xp of $to")
                }
            }
        }
    }
}

internal var townPageToOpen: String? = null

internal var sendSlotToOpen: Int? = null

private var journalPageToOpen by mutableStateOf<JournalPage?>(null)

private enum class TownPage(val title: String? = null) { CAMP("Camp"), LAB("Research Lab"), CAFE("Café"), SWAP("Swap Shop"), DOJO("Dojo") }

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun WorldTownView(model: AppModel) {
    var page by rememberSaveable { mutableStateOf(townPageToOpen?.let { TownPage.valueOf(it) }) }
    val world = model.data.world
    val open = page
    SideEffect { model.worldTownTitle = open?.title }
    if (open == null) {
        val clock = model.worldNow.takeIf { it > 0 } ?: model.store.nowMillis
        val shop = { model.worldSection = WorldSection.SHOP }
        TownSquare(
            listOf(
                SquareSpot("Kecleon", 0.31f, 0.35f, shop),
                SquareSpot("Swap Shop", 0.72f, 0.37f) { page = TownPage.SWAP },
                SquareSpot("Dojo", 0.69f, 0.69f) { page = TownPage.DOJO },
            ),
        )
        fun next(f: Facility) = world.facilityLevel(f).let { level -> "Level $level of ${Facility.MAX_LEVEL}" + if (level < Facility.MAX_LEVEL) ", next ${f.cost(level)} Poké" else "" }
        @Composable
        fun place(title: String, detail: String, icon: String, onClick: () -> Unit) = FactRow(title, detail, lead = { ItemIcon(icon, size = Sizes.Icon, description = null) }, chevron = true, onClick = onClick)
        GroupBox {
            FactRow("Kecleon", "${app.pokeplan.world.KecleonShop.shelf(model.store.shopDay).size} new things today", lead = { Portrait(Dex.defaultForm(Keepers.KECLEON).id, false, "", size = pagePortraitSize()) }, chevron = true, onClick = shop)
            place("Café", if (world.brewUntil > clock) "A brew is running, ${duration(world.brewUntil - clock)} left" else "A brew for the road", "soothe-bell") { page = TownPage.CAFE }
            place("Swap Shop", "Three berries for one", "amulet-coin") { page = TownPage.SWAP }
            place("Dojo", "Poké for skill XP", "scope-lens") { page = TownPage.DOJO }
            val bag = model.data.player.inventory
            val fossils = app.pokeplan.core.pokemon.Items.fossils.keys.sumOf { bag[it] } +
                app.pokeplan.core.pokemon.Items.fossilPairs.keys.count { bag[it.first] > 0 && bag[it.second] > 0 }
            place("Research Lab", if (fossils > 0) "$fossils ${if (fossils == 1) "fossil" else "fossils"} to revive" else next(Facility.LAB), "heart-scale") { page = TownPage.LAB }
            place("Camp", next(Facility.CAMP), "leftovers") { page = TownPage.CAMP }
        }
        return
    }
    UpTo { page = null }
    val store = model.store
    val play = !model.stillMotion()
    when (open) {
        TownPage.CAMP -> WorldCampView(model)
        TownPage.LAB -> WorldLabView(model)
        TownPage.CAFE -> SectionGroup {
    WorldBanner("map:sky-p01p04a", "Spinda's Café", null, sky = Color(0xFF29180F), top = true, height = 150.dp)
    var steam by remember { mutableStateOf(0) }
    var cafeMessage by remember { mutableStateOf(ShopLines.SPINDA_WELCOME) }
    ShopVoice(Keepers.SPINDA, "Spinda", cafeMessage)
    val clock = model.worldNow.takeIf { it > 0 } ?: model.store.nowMillis
    val brewing = world.brewUntil > clock
    GroupBox {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("A brew for the road", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                FxBurst("steam", steam, 56.dp, play = play)
            }
            Text("${app.pokeplan.world.Cafe.BERRIES} berries, ${app.pokeplan.world.Cafe.HOURS} hours", style = MaterialTheme.typography.bodyMedium)
            PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                listOf("XP" to "+30%", "Treasure" to "+5%", "Finds" to "+${app.pokeplan.world.FindPace.BREW_PERCENT}%").forEach { (what, more) ->
                    Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                        Text(what, style = MaterialTheme.typography.bodyMedium)
                        Text(more, style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
                    }
                }
            }
            if (brewing) Text("${duration(world.brewUntil - clock)} left", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green)
            PixelButton("Brew", { cafeMessage = if (brewing) "A brew is still working." else if (store.worldBrew()) { steam++; model.effect(Sfx.EATING); ShopLines.SPINDA_BREWED } else ShopLines.SPINDA_NO_FOOD }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
        }
    }
        }
        TownPage.SWAP -> SectionGroup {
            WorldBanner("map:sky-t01p02a", "Croagunk Swap Shop", "Berry for berry", top = true, height = 150.dp)
    var swapFrom by remember { mutableStateOf(app.pokeplan.world.SwapShop.flavors[0]) }
    var swapTo by remember { mutableStateOf(app.pokeplan.world.SwapShop.flavors[1]) }
    var swapMessage by remember { mutableStateOf(ShopLines.SWAP_WELCOME) }
    ShopVoice(Keepers.CROAGUNK, "Croagunk", swapMessage)
    GroupBox("Berry swap") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val flavors = app.pokeplan.world.SwapShop.flavors
            val need = app.pokeplan.world.SwapShop.GIVE
            val held: (String) -> Int = { f -> model.data.player.inventory[Items.berry(f)] ?: 0 }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                ItemIcon(app.pokeplan.world.PmdArt.town(Items.berry(swapFrom)), Modifier.padding(bottom = Spacing.M), size = Sizes.IconS, description = null)
                PixelDropdown(flavors, swapFrom, { f -> if (f == null) "" else "$f x${held(f)}" }, { f -> if (f != null) { if (f == swapTo) swapTo = swapFrom; swapFrom = f } }, Modifier.weight(1f), label = "Give")
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                ItemIcon(app.pokeplan.world.PmdArt.town(Items.berry(swapTo)), Modifier.padding(bottom = Spacing.M), size = Sizes.IconS, description = null)
                PixelDropdown(flavors.filter { it != swapFrom }, swapTo, { it.orEmpty() }, { f -> if (f != null) swapTo = f }, Modifier.weight(1f), label = "Get")
            }
            PixelButton("Swap $need for 1", { swapMessage = if (store.worldSwap(swapFrom, swapTo)) { model.effect(Sfx.CONFIRM); ShopLines.SWAP_DONE } else ShopLines.SWAP_SHORT }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, enabled = held(swapFrom) >= need)
        }
    }
        }
        TownPage.DOJO -> SectionGroup {
            WorldBanner("makuhita-dojo", "Makuhita's Dojo", "${model.data.player.coins} Poké to spend", height = 150.dp)
    GroupBox {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            var hit by remember { mutableStateOf(0) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Training", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                FxBurst("hit", hit, 64.dp, play = play)
            }
            Text("A lesson costs ${app.pokeplan.world.Dojo.COST} Poké and gives ${app.pokeplan.world.Dojo.SKILL_XP} skill XP in the skill you pick.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            WorldSkill.entries.forEach { skill ->
                PixelButton("Train ${skill.label}", { if (store.worldTrain(skill)) { hit++; model.effect(Sfx.LEARN) } }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = store.data.player.coins >= app.pokeplan.world.Dojo.COST && world.skillLevel(skill) < WorldSkill.MAX_LEVEL, compact = true)
            }
        }
    }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorldTeamsView(model: AppModel) {
    val store = model.store
    val world = model.data.world
    val roster = model.data.player.pokemon
    val job = model.worldPursuit
    val explore = job == app.pokeplan.world.Pursuit.EXPLORE
    app.pokeplan.ui.screens.PageTabs(app.pokeplan.world.Pursuit.entries, job, { it.pill }) { model.worldPursuit = it }
    if (!explore) PursuitRankCard(job, world)
    TeamsLinks(model)
    if (pursuitLock(job, world) != null) return
    if (explore) ChoicesCard(model)

    val outTeams = world.slots(job).filter { it.expedition != null }
    if (outTeams.isNotEmpty()) GroupBox {
        outTeams.forEach { team ->
            val trip = team.expedition ?: return@forEach
            val dungeon = app.pokeplan.world.Pursuits.place(world, trip.dungeonId) ?: return@forEach
            key(team.id) {
                val (floor, total) = app.pokeplan.world.Pursuits.position(world, trip) ?: (0 to dungeon.floors)
                val lead = team.members.firstNotNullOfOrNull { id -> roster.firstOrNull { it.id == id } }
                TripRow(
                    model, team, team.title,
                    when (job) {
                        app.pokeplan.world.Pursuit.EXPLORE -> "Exploring ${dungeon.name}: floor ${floor + 1} of $total"
                        app.pokeplan.world.Pursuit.GATHER -> "Gathering at ${dungeon.name}: floor ${floor + 1} of $total"
                        app.pokeplan.world.Pursuit.BATTLE -> battleLine(world, trip.dungeonId)
                    },
                    lead?.let { p -> @Composable { Portrait(p.shownForm.id, p.isShiny, p.nickname, size = pagePortraitSize(), cosmetic = CosmeticForms.artKey(p)) } },
                )
            }
        }
    }

    SendList(model)
}

private fun sendLayers(world: WorldData, battle: Boolean): List<WorldLayer> =
    (if (battle) app.pokeplan.world.Ladders.layers else WorldLayer.entries).filter { app.pokeplan.world.WorldRegions.isOpen(world, it) }

@Composable
private fun TeamsLinks(model: AppModel) {
    val world = model.data.world
    val job = model.worldPursuit
    val battle = job == app.pokeplan.world.Pursuit.BATTLE
    val layers = sendLayers(world, battle)
    val selected = model.worldLayer.takeIf { it in layers } ?: layers.first()
    val choosable = pursuitLock(job, world) == null && world.slots(job).any { it.expedition == null } &&
        (job != app.pokeplan.world.Pursuit.GATHER || app.pokeplan.world.Gathering.sites(world).isNotEmpty())
    var regions by remember { mutableStateOf(false) }
    GroupBox {
        if (choosable) FactRow("Region", value = selected.label, chevron = true) { regions = true }
        FactRow("All teams", chevron = true) { model.worldSection = WorldSection.ALL_TEAMS }
    }
    if (regions) app.pokeplan.ui.screens.NavSheet("Region", { regions = false }) {
        layers.forEach { l -> PixelButton(l.label, { model.worldLayer = l; regions = false }, Modifier.fillMaxWidth(), if (l == selected) Module.WORLD.look.accent else Pixel.InkSoft) }
    }
}

@Composable
internal fun TripRow(model: AppModel, team: WorldTeam, title: String, detail: String, lead: (@Composable () -> Unit)?) {
    val store = model.store
    val world = model.data.world
    val roster = model.data.player.pokemon
    val job = team.pursuit
    val explore = job == app.pokeplan.world.Pursuit.EXPLORE
    var open by rememberSaveable(team.id) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FactRow(title, detail, lead = lead, chevron = true) { open = !open }
        val trip = team.expedition
        val dungeon = trip?.let { app.pokeplan.world.Pursuits.place(world, it.dungeonId) }
        if (open && trip != null && dungeon != null) {
            val members = team.members.mapNotNull { id -> roster.firstOrNull { it.id == id } }
            val (floor, total) = app.pokeplan.world.Pursuits.position(world, trip) ?: (0 to dungeon.floors)
            val per = if (explore) WorldSim.floorMillis(dungeon, WorldSim.power(members, dungeon), world.guardianDone, world.legendFaster(dungeon, roster)) else app.pokeplan.world.Pursuits.unitMillis(trip, members, world, roster) ?: 0L
            val unit = if (job == app.pokeplan.world.Pursuit.BATTLE) "fight" else "floor"
            val body: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    TeamHeading(team, dungeon, members)
                    if (job != app.pokeplan.world.Pursuit.BATTLE) {
                        TripMap(dungeon.id, trip.startedAt + team.id, floor, total, walked(model.worldNow.takeIf { it > 0 } ?: store.nowMillis, trip.settledTo, per))
                    }
                    if (explore) app.pokeplan.world.DungeonModifiers.at(dungeon.id, model.worldNow.takeIf { it > 0 } ?: store.nowMillis)?.let { m ->
                        Text("Today here: ${m.title}, ${m.text}.", style = MaterialTheme.typography.bodyMedium, color = ModifierGreen)
                    }
                    if (job == app.pokeplan.world.Pursuit.GATHER) {
                        val sofar = remember(trip.floorsClimbed, trip.startedAt, team.id) { app.pokeplan.world.Gathering.hauledSoFar(team.id, trip, dungeon) }
                        if (sofar.isEmpty()) Text("Nothing hauled yet. The first haul comes with floor 1.", style = MaterialTheme.typography.bodyMedium) // copy-ok: game
                        else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            Text("Hauled so far", style = MaterialTheme.typography.bodyMedium)
                            sofar.entries.sortedByDescending { it.value }.forEach { (id, n) ->
                                app.pokeplan.ui.ItemIcon(id, size = 24.dp)
                                Text("x$n", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    PixelBar(floor.toFloat() / total, Modifier.fillMaxWidth(), Module.WORLD.look.accent, label = "$unit ${floor + 1} of $total")
                    Text("A $unit takes about ${per / 1000 / 60} min ${per / 1000 % 60} s", style = MaterialTheme.typography.bodyMedium) // copy-ok: game
                    if (trip.creditMillis > 0) Text("${trip.creditMillis / 60_000} min of Game Corner time is waiting to be used.", style = MaterialTheme.typography.bodyMedium) // copy-ok: game
                    if (job != app.pokeplan.world.Pursuit.BATTLE) SpeedExplainer(members, dungeon, world, roster)
                    PixelButton("Recall", { store.worldRecall(team.id); model.confirmFeel(Sfx.TEAM_RECALLED) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                }
            }
            TileBox(if (job == app.pokeplan.world.Pursuit.BATTLE) "mt-steel" else dungeon.id, members.map { TileWalker(it.shownForm.id, it.isShiny, it.nickname, cosmetic = CosmeticForms.artKey(it)) }, animate = !model.stillMotion(), content = body)
        }
    }
}

@Composable
private fun SendList(model: AppModel) {
    val world = model.data.world
    val job = model.worldPursuit
    val explore = job == app.pokeplan.world.Pursuit.EXPLORE
    val layer = sendLayers(world, job == app.pokeplan.world.Pursuit.BATTLE).let { all -> model.worldLayer.takeIf { it in all } ?: all.first() }
    Heading("Send a team")
    if (job == app.pokeplan.world.Pursuit.BATTLE) GroupBox {
        val tower = app.pokeplan.world.Tower
        val floor = app.pokeplan.world.Battling.wins(world, tower.ladder) + 1
        val prizeAt = ((maxOf(world.ladderBest[tower.ID] ?: 0, floor - 1) / tower.PRIZE_EVERY) + 1) * tower.PRIZE_EVERY
        FactRow("Battle Tower, floor $floor", "Best floor ${world.ladderBest[tower.ID] ?: 0}. Next prize at floor $prizeAt: ${tower.prizeName(prizeAt)}", chevron = true,
            onClick = { model.openSend(tower.ID, WorldSection.TEAMS) })
    }
    if (world.slots(job).none { it.expedition == null }) {
        Text(if (world.slotIds(job).size == 1) "The team is out. Recall it above to send it again." else "Every team is out. Recall one above to send another.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning) // copy-ok: game
        if (explore) PixelButton("Send from the Map", { model.worldExploreGuild = false; model.worldSection = WorldSection.EXPLORE }, Modifier.fillMaxWidth(), Module.WORLD.look.accent)
        return
    }
    val open = { id: String -> model.openSend(id, WorldSection.TEAMS) }
    if (explore) {
        val trials = model.data.player.pokemon.filter { it.heldItem != app.pokeplan.core.pokemon.Items.EVERSTONE }
            .flatMap { p -> app.pokeplan.world.EvolutionTrialSites.open(p, world.evolutionTrials).map { (_, site) -> site.dungeonId to p.nickname } }
            .groupBy({ it.first }, { it.second })
        val (openPlaces, locked) = Dungeons.of(layer).partition { app.pokeplan.world.WorldGuide.lockReasons(world, it).isEmpty() }
        val missing = remember(model.data.player, world.finds) { model.data.worldMissing() }
        if (openPlaces.isNotEmpty()) GroupBox {
            openPlaces.forEach { d ->
                val trial = trials[d.id]?.let { names -> ", Evolution Trial: ${names.distinct().take(3).joinToString(", ")}" }.orEmpty()
                FactRow(d.name, "${d.floors} floors, ${d.needs.label} rank$trial", value = missing.at(d).size.let { if (it == 0) "" else "$it missing" }, chevron = true, onClick = { open(d.id) })
            }
        }
        if (locked.isNotEmpty()) GroupBox("Opens later", footer = "You have ${world.xp} Exploration XP.") {
            locked.forEach { d ->
                val ranked = world.rank < d.needs
                FactRow(
                    d.name, if (ranked) "" else app.pokeplan.world.WorldGuide.lockReasons(world, d).first(),
                    lead = { app.pokeplan.ui.Glyph("lock", Pixel.InkSoft, size = Sizes.IconS) },
                    value = if (ranked) "${d.needs.label}, ${d.needs.points} XP" else "",
                )
            }
        }
        return
    }
    val places = app.pokeplan.world.Pursuits.places(world, job).filter {
        if (job == app.pokeplan.world.Pursuit.GATHER) it.def.layer == layer else it.def.id != app.pokeplan.world.Tower.ID && app.pokeplan.world.Ladders.byId(it.def.id)?.layer == layer
    }
    if (places.isNotEmpty()) GroupBox {
        places.forEach { pl ->
            val beaten = if (job == app.pokeplan.world.Pursuit.BATTLE) ", ${pl.done} of ${pl.total} beaten" else if (pl.done > 0) ", deepest ${pl.done}" else ""
            FactRow(pl.def.name, pl.lock ?: (pl.note + beaten), chevron = pl.lock == null, onClick = if (pl.lock == null) ({ open(pl.def.id) }) else null)
        }
    }
    if (places.isEmpty()) {
        val sites = app.pokeplan.world.Gathering.sites(world)
        app.pokeplan.ui.screens.EmptyState(
            when {
                job != app.pokeplan.world.Pursuit.GATHER -> "No ladder is open yet."
                sites.isEmpty() -> "Clear a dungeon first. It then becomes a gathering site."
                else -> "No dungeon in ${layer.label} is cleared yet. Cleared in: ${sites.map { it.layer.label }.distinct().joinToString(", ")}."
            },
            icon = "explorer-kit",
            action = if (job == app.pokeplan.world.Pursuit.GATHER && sites.isEmpty()) "Go to Explore" to { model.worldPursuit = app.pokeplan.world.Pursuit.EXPLORE } else null,
        )
    }
}

private fun battleLine(world: WorldData, id: String): String {
    val ladder = app.pokeplan.world.Ladders.byId(id) ?: return "Battling"
    val (at, size) = app.pokeplan.world.Battling.position(world, ladder)
    return if (id == app.pokeplan.world.Tower.ID) "Battle Tower: floor ${app.pokeplan.world.Battling.wins(world, ladder) + 1}, best ${world.ladderBest[id] ?: 0}"
    else "Battling the ${ladder.name}: tier ${app.pokeplan.world.Battling.tier(world, ladder) + 1}, team ${at + 1} of $size"
}

@Composable
private fun TeamHeading(team: WorldTeam, dungeon: app.pokeplan.world.DungeonDef, members: List<app.pokeplan.core.pokemon.OwnedPokemon>) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Box(Modifier.size(14.dp).background(teamAccent(team.accent)))
        Text(team.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        if (app.pokeplan.world.TeamAdvice.isPoorMatch(dungeon, members)) {
            Box(Modifier.semantics { contentDescription = "Few of this team suit ${dungeon.name}" }) { app.pokeplan.ui.StatusIcon(app.pokeplan.ui.StatusKind.ALERT, pixel = 2, animate = false) }
        }
    }
}

@Composable
internal fun RecruitCard(find: app.pokeplan.world.Find?, newcomer: app.pokeplan.core.pokemon.OwnedPokemon?, onRecruit: () -> Unit, onLater: () -> Unit, onOk: () -> Unit) {
    if (newcomer != null) {
        TextBox {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                Box {
                    Portrait(newcomer.shownForm.id, newcomer.isShiny, newcomer.nickname, emotion = Emotion.JOYOUS, size = pagePortraitSize(), cosmetic = CosmeticForms.artKey(newcomer))
                    FxBurst("welcome", newcomer.id.hashCode().let { if (it == 0) 1 else it }, 88.dp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text("${newcomer.nickname} joined your team!", style = MaterialTheme.typography.titleSmall)
                    Text(SkyBarks.healthy(newcomer.speciesId), style = MaterialTheme.typography.bodyLarge)
                    Text("Level ${newcomer.level}", style = MaterialTheme.typography.bodyMedium)
                    PixelButton("OK", onOk, Modifier.fillMaxWidth(), Module.WORLD.look.accent, compact = true)
                }
            }
        }
    } else if (find != null) {
        val name = find.name
        val form = find.formIdentifier?.let { Dex.form(it) } ?: Dex.defaultForm(find.speciesId)
        TextBox {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                Portrait(form.id, find.shiny, name, emotion = Emotion.NORMAL, size = pagePortraitSize())
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(name, style = MaterialTheme.typography.titleSmall)
                    Text("A wild $name, met on floor ${find.floor} of ${Dungeons.byId(find.dungeonId)?.name}, wants to join your team. Recruit it?", style = MaterialTheme.typography.bodyLarge) // copy-ok: game
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        PixelButton("Recruit", onRecruit, Modifier.weight(1f), Module.WORLD.look.accent, compact = true)
                        PixelButton("Not now", onLater, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldBagView(model: AppModel, openPokemon: (String) -> Unit) {
    val store = model.store
    val world = model.data.world
    var message by remember { mutableStateOf("") }
    var sparkle by remember { mutableStateOf(0) }
    var meeting by remember { mutableStateOf<Int?>(null) }
    var joined by remember { mutableStateOf<app.pokeplan.core.pokemon.OwnedPokemon?>(null) }
    val meetFind = meeting?.let { world.finds.getOrNull(it) }
    if (joined != null || meetFind != null) {
        RecruitCard(
            meetFind, joined,
            onRecruit = {
                val index = meeting ?: return@RecruitCard
                store.worldRecruit(index)?.let { p -> joined = p; model.cry(p); model.confirmFeel(Sfx.RECRUIT) }
                meeting = null
            },
            onLater = { meeting = null }, onOk = { joined = null },
        )
    }
    val worldLog = model.data.rewardLog.filter { it.source.startsWith("World") }.takeLast(4).reversed()
    if (world.finds.isEmpty() && world.treasure.isEmpty() && worldLog.isEmpty()) app.pokeplan.ui.screens.EmptyState("Nothing waiting", icon = "explorer-kit", action = "Open map" to { model.worldSection = WorldSection.EXPLORE })
    if (world.finds.isNotEmpty()) GroupBox {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            world.finds.forEachIndexed { i, f ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    val form = f.formIdentifier?.let { Dex.form(it) } ?: Dex.defaultForm(f.speciesId)
                    Sprite(form.id, f.shiny, f.name, size = Spacing.Target)
                    Column(Modifier.weight(1f)) {
                        Text(f.name, style = MaterialTheme.typography.bodyLarge)
                        Text("Floor ${f.floor}, ${Dungeons.byId(f.dungeonId)?.name}", style = MaterialTheme.typography.bodyMedium)
                    }
                    PixelButton("Meet", { joined = null; meeting = i }, color = Module.WORLD.look.accent, compact = true)
                }
            }
        }
    }
    if (world.treasure.isNotEmpty()) GroupBox {
        world.treasure.entries.sortedBy { it.key }.forEach { (tier, n) ->
            val box = tier.coerceIn(1, 3)
            FactRow(
                "${listOf("", "Plain", "Silver", "Gold")[box]} treasure box x$n",
                lead = { ItemIcon(app.pokeplan.world.PmdArt.treasureBox(box), size = Sizes.Icon, description = null) },
                action = "Open",
                onClick = {
                    val found = store.worldOpenTreasure(tier)
                    if (found.isNotEmpty()) model.confirmFeel(Sfx.ITEM_GET)
                    message = "Inside: " + found.entries.joinToString { (id, c) -> "${Items.name(id)} x$c" }
                    sparkle++
                },
            )
        }
    }
    WorldGains(model, worldLog, openPokemon)
    if (message.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(message, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = Pixel.Green)
        FxBurst("sparkle", sparkle, 40.dp, play = !model.stillMotion())
    }
}

@Composable
private fun WorldGains(model: AppModel, log: List<app.pokeplan.app.RewardEntry>, openPokemon: (String) -> Unit) {
    val groups = log.groupBy { it.source.removePrefix("World").removePrefix(":").trim().replaceFirstChar { c -> c.uppercase() } }
    Column {
        groups.forEach { (tag, entries) ->
            entries.forEach { entry ->
                entry.rewards.filterIsInstance<app.pokeplan.core.reward.Reward.Hatched>().forEach { r ->
                    val p = model.data.player.pokemon.firstOrNull { it.id == r.pokemon.id }
                    FactRow(
                        r.describe(entry.source, model.data.origins).removeSuffix("!"), tag,
                        lead = { Sprite(r.pokemon.shownForm.id, r.pokemon.isShiny, r.pokemon.nickname, size = Spacing.Target, cosmetic = CosmeticForms.artKey(r.pokemon)) },
                        chevron = p != null, onClick = p?.let { { openPokemon(it.id) } },
                    )
                }
            }
        }
    }
    groups.forEach { (tag, entries) ->
        val rewards = entries.flatMap { e -> e.rewards.map { it to e.source } }.filter { it.first !is app.pokeplan.core.reward.Reward.Hatched }
        if (rewards.isEmpty()) return@forEach
        GroupBox(tag.ifEmpty { "Rewards" }) {
            val coins = rewards.sumOf { (r, _) -> when (r) { is app.pokeplan.core.reward.Reward.Coins -> r.amount; is app.pokeplan.core.reward.Reward.Poke -> r.amount; else -> 0 } }
            if (coins > 0) GainRow("Poké", app.pokeplan.world.PmdArt.POKE_COIN, coins)
            rewards.mapNotNull { it.first as? app.pokeplan.core.reward.Reward.ItemDrop }.groupBy { it.itemId }
                .map { (id, drops) -> id to drops.sumOf { it.amount } }.sortedByDescending { it.second }
                .forEach { (id, n) -> GainRow(Items.name(id), id, n) }
            rewards.mapNotNull { it.first as? app.pokeplan.core.reward.Reward.Candies }.groupBy { it.type }.forEach { (type, drops) ->
                val superCandy = type == app.pokeplan.core.reward.CandyType.SUPER
                GainRow(if (superCandy) "Super Candy" else "Exp. Candy", if (superCandy) "super-candy" else "rare-candy", drops.sumOf { it.amount })
            }
            rewards.filter { (r, _) -> r !is app.pokeplan.core.reward.Reward.Coins && r !is app.pokeplan.core.reward.Reward.Poke && r !is app.pokeplan.core.reward.Reward.ItemDrop && r !is app.pokeplan.core.reward.Reward.Candies }
                .forEach { (r, source) -> FactRow(r.describe(source)) }
        }
    }
}

@Composable
private fun GainRow(name: String, icon: String, count: Int) {
    FactRow(name, value = "$count", lead = { ItemIcon(icon, size = Sizes.Icon, description = null) })
}

internal fun teamAccent(i: Int): androidx.compose.ui.graphics.Color = when (i) {
    1 -> Pixel.Green
    2 -> Pixel.Red
    3 -> Pixel.Yellow
    4 -> Pixel.Pink
    5 -> Pixel.Teal
    else -> Pixel.Blue
}

private fun journalKindLabel(kind: String) = when (kind) {
    JournalLine.KIND_FIND -> "Finds"
    JournalLine.KIND_CLEAR -> "Clears"
    JournalLine.KIND_MILESTONE -> "Milestones"
    JournalLine.KIND_EVENT -> "Events"
    JournalLine.KIND_JOB -> "Jobs"
    JournalLine.KIND_GUARDIAN -> "Guardians"
    JournalLine.KIND_SETBACK -> "Setbacks"
    else -> "Notes"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotebookCard(model: AppModel) {
    val world = model.data.world
    val owned = remember(model.data.player.pokemon) { model.data.player.pokemon.map { it.speciesId }.toSet() }
    val layers = app.pokeplan.world.WorldLayer.entries.filter { app.pokeplan.world.Notebook.species(it).isNotEmpty() }
    var layer by remember { mutableStateOf(layers.first()) }
    GroupBox("Notebook") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelDropdown(
                layers, layer,
                { l -> if (l == null) "" else app.pokeplan.world.Notebook.progress(l, world).let { (met, all) -> "${l.label} $met/$all" } },
                { l -> if (l != null) layer = l }, Modifier.fillMaxWidth(),
            )
            val entries = app.pokeplan.world.Notebook.of(layer, world, owned)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                entries.forEach { e ->
                    Box(Modifier.size(Spacing.Target)) {
                        val name = app.pokeplan.core.dex.Dex.species(e.speciesId).name
                        AnimatedSprite(Dex.defaultForm(e.speciesId).id, false, if (e.met) name else "Not met yet", size = Spacing.Target, animate = false)
                        if (!e.met) Box(Modifier.size(Spacing.Target).background(Pixel.Panel.copy(alpha = 0.85f)))
                        if (e.owned) app.pokeplan.ui.Glyph("check", Pixel.Green, Modifier.align(Alignment.BottomEnd), size = 16.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoicesCard(model: AppModel) {
    val world = model.data.world
    if (world.choices.isEmpty()) return
    val now = model.worldNow.takeIf { it > 0 } ?: model.store.nowMillis
    val waiting = world.choices.filter { it.choice != null }.sortedBy { it.expiresAt }
    var picked by remember { mutableStateOf<String?>(null) }
    val shown = waiting.firstOrNull { it.id == picked } ?: waiting.firstOrNull() ?: return
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Your team is waiting for you", style = MaterialTheme.typography.titleSmall)
            waiting.forEachIndexed { i, p ->
                val kind = p.choice ?: return@forEachIndexed
                val place = Dungeons.byId(p.dungeonId)?.name ?: p.dungeonId
                val left = ((p.expiresAt - now) / 60_000).coerceAtLeast(0)
                val time = "${left / 60} h ${left % 60} min"
                if (i > 0) Rule()
                if (p.id != shown.id) {
                    Column(Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).rowTap("Show floor ${p.floor} of $place") { picked = p.id }, verticalArrangement = Arrangement.Center) {
                        Text("Floor ${p.floor} of $place", style = MaterialTheme.typography.bodyLarge)
                        Text("$time left", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                } else Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                        Text("${kind.title}, floor ${p.floor} of $place", style = MaterialTheme.typography.bodyLarge)
                        Text("${kind.story} The first way is taken in $time.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: game
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PixelButton("${kind.first.label}: ${rewardText(kind.first.reward)}", { model.store.worldChoose(p.id, 0); model.haptic() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true, maxLines = 2)
                        PixelButton("${kind.second.label}: ${rewardText(kind.second.reward)}", { model.store.worldChoose(p.id, 1); model.haptic() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true, maxLines = 2)
                    }
                }
            }
        }
    }
}

private fun rewardText(r: app.pokeplan.world.EventReward): String = when (r) {
    app.pokeplan.world.EventReward.BERRIES -> "berries"
    app.pokeplan.world.EventReward.POKE -> "Poké"
    app.pokeplan.world.EventReward.XP -> "Exploration XP"
    app.pokeplan.world.EventReward.TREASURE -> "a treasure box"
    app.pokeplan.world.EventReward.APRICORN -> "an apricorn"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResearchPage(model: AppModel) {
    val world = model.data.world
    val store = model.store
    SectionGroup {
    GroupBox("Research: ${world.discovered.size} species discovered") { Research.steps.forEachIndexed { i, step ->
        if (i > 0) Rule()
        val reached = world.discovered.size >= step.species
        val claimed = step.species in world.researchClaimed
        Box {
            Row(Modifier.fillMaxWidth().padding(vertical = Spacing.S), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Column(Modifier.weight(1f)) {
                    Text("${step.species} species", style = MaterialTheme.typography.bodyLarge)
                    Text(buildString { append("${step.poke} Poké"); step.itemId?.let { append(", ${Items.name(it)} x${step.count}") } }, style = MaterialTheme.typography.bodyMedium)
                }
                if (claimed) Text("Done", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
                else PixelButton("Collect", { if (store.worldClaimResearch(step.species)) model.confirmFeel(Sfx.RESEARCH_DONE) }, color = Module.WORLD.look.accent, enabled = reached, compact = true)
            }
        }
    } }
    }
    NotebookCard(model)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpeditionLogPage(world: WorldData) {
    if (world.journal.isEmpty()) { Text("Nothing yet.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft); return }
    var kind by remember { mutableStateOf<String?>(null) }
    GroupBox {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelDropdown(
                listOf<String?>(null) + JournalLine.KINDS.filter { k -> world.journal.any { it.kind == k } }, kind,
                { k -> if (k == null) "All" else journalKindLabel(k) }, { kind = it }, Modifier.fillMaxWidth(),
            )
            val lines = world.journal.filter { kind == null || it.kind == kind }
            if (lines.isEmpty()) Text("Nothing of that kind yet.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            lines.takeLast(if (kind == null) 20 else 40).reversed().forEach { line ->
                Text(if (line.place.isNotEmpty() && kind != null) "${line.text} (${line.place})" else line.text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private val GUARDIAN_FACES = mapOf("sky-tower" to 384, "temporal-tower" to 483)

@Composable
private fun RecordsPage(model: AppModel) {
    val world = model.data.world
    fun times(n: Int) = if (n == 1) "1 time" else "$n times"
    GroupBox("Guardians") {
        Dungeons.all.filter { it.guardian }.forEach { d ->
            val cleared = world.clears[d.id] ?: 0
            FactRow(
                d.name, "${d.layer.label}, " + if (world.layerDone(d.layer)) "tower cleared ${times(maxOf(1, cleared))}" else "not beaten yet",
                lead = { (Legends.of(d.layer).firstOrNull { it.dungeonId == d.id }?.speciesId ?: GUARDIAN_FACES[d.id])?.let { Portrait(app.pokeplan.core.dex.Dex.defaultForm(it).id, false, d.name, size = pagePortraitSize()) } },
            )
        }
    }
    GroupBox("Raids") {
        val raided = WorldLayer.entries.filter { it.id in world.raidsWon }
        if (raided.isEmpty()) FactRow("No raid won yet", "Raid dens are in Town.")
        raided.forEach { layer ->
            val den = Raids.of(layer)
            val name = app.pokeplan.core.dex.Dex.species(den.speciesId).name
            val wins = world.raidWins[layer.id] ?: 1
            FactRow(name, "${layer.label} den", value = if (wins == 1) "1 win" else "$wins wins", lead = { Portrait(app.pokeplan.core.dex.Dex.defaultForm(den.speciesId).id, false, name, size = pagePortraitSize()) })
        }
    }
    GroupBox("Shows and games") {
        val ribbons = ContestKind.entries.filter { Contests.rank(world, it) > 0 }
        FactRow(
            "Contest ribbons", if (ribbons.isEmpty()) "None yet" else ribbons.joinToString(". ") { "${it.label}: ${Contests.RANKS[Contests.rank(world, it) - 1]}" },
            value = "${ContestKind.entries.sumOf { Contests.rank(world, it) }} of ${ContestKind.entries.size * Contests.RANKS.size}",
        )
        FactRow("Pokéathlon", "Courses with a medal", value = "${world.courseMedals.size} of ${app.pokeplan.world.Course.entries.size}")
    }
    if (world.photos.isNotEmpty()) {
        GroupBox("Photos") {
            world.photos.sorted().forEach { id ->
                val name = app.pokeplan.core.dex.Dex.species(id).name
                FactRow(name, "Taken on a photo job", lead = { Portrait(app.pokeplan.core.dex.Dex.defaultForm(id).id, false, name, size = pagePortraitSize()) })
            }
        }
    }
    GroupBox("Jobs and dungeons") {
        FactRow("Jobs done", "Claimed on the mission board", value = "${maxOf(world.jobsDone, world.missionsDone.size)}")
        val entered = Dungeons.all.filter { (world.deepest[it.id] ?: 0) > 0 || (world.clears[it.id] ?: 0) > 0 }
        FactRow("Dungeons cleared", if (entered.isEmpty()) "No dungeon entered yet" else "Times each one was cleared", value = "${world.clears.values.sum()}")
        entered.forEach { d -> FactRow(d.name, "Floor ${world.deepest[d.id] ?: 0} of ${d.floors}", value = "${world.clears[d.id] ?: 0}") }
    }
}


internal enum class JournalPage { LOG, RESEARCH, STORY, RECORDS }

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun WorldJournalView(model: AppModel) {
    var page by rememberSaveable { mutableStateOf<JournalPage?>(null) }
    journalPageToOpen?.let { LaunchedEffect(it) { page = it; journalPageToOpen = null } }
    val world = model.data.world
    val open = page
    if (open != null) {
        UpTo { page = null }
        when (open) {
            JournalPage.LOG -> ExpeditionLogPage(world)
            JournalPage.RESEARCH -> ResearchPage(model)
            JournalPage.STORY -> WorldArchiveView(model)
            JournalPage.RECORDS -> RecordsPage(model)
        }
        return
    }
    val recruited = model.data.player.pokemon.count { model.data.origins[it.id]?.how == Origin.How.WORLD }
    Row(Modifier.fillMaxWidth()) {
        listOf("species" to world.discovered.size, "clears" to world.clears.values.sum(), "joined" to recruited).forEach { (label, n) ->
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text("$n", style = MaterialTheme.typography.headlineMedium)
                Text(label, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
    }
    val ready = world.researchReady()
    val next = ready.firstOrNull() ?: Research.steps.firstOrNull { it.species !in world.researchClaimed }
    if (next != null) Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        val reward = "${next.species} species, ${next.poke} Poké" + (next.itemId?.let { ", ${Items.name(it)} x${next.count}" } ?: "")
        if (ready.isEmpty()) Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Next reward", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(reward, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        } else FactRow("Reward ready", reward, action = "Collect") { if (model.store.worldClaimResearch(next.species)) model.confirmFeel(Sfx.RESEARCH_DONE) }
        PixelBar((world.discovered.size.toFloat() / next.species).coerceIn(0f, 1f), Modifier.fillMaxWidth(), Module.WORLD.look.accent, label = "${world.discovered.size} of ${next.species} species")
    }
    Diary(model)
    GroupBox("Look back") {
        val moments = app.pokeplan.world.WorldMoments.reached(world).size
        FactRow("Story", "$moments ${if (moments == 1) "scene" else "scenes"} to watch again", chevron = true) { page = JournalPage.STORY }
        FactRow("Records", "Guardians, raids, ribbons and dungeons", chevron = true) { page = JournalPage.RECORDS }
    }
}

@Composable
private fun Diary(model: AppModel) {
    val journal = model.data.world.journal
    if (journal.isEmpty()) {
        Text("Nothing yet. A first expedition starts the diary.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: game
        return
    }
    val offset = model.store.utcOffsetMillis
    val today = (model.store.nowMillis + offset).floorDiv(DAY_MILLIS)
    journal.takeLast(DIARY_SHOWN).reversed().groupBy { (it.at + offset).floorDiv(DAY_MILLIS) }.forEach { (day, lines) ->
        GroupBox(when (today - day) { 0L -> "Today"; 1L -> "Yesterday"; else -> "${today - day} days ago" }) {
            lines.forEach { line -> FactRow(line.text, line.place, lead = { ItemIcon(journalIcon(line.kind), size = Sizes.Icon, description = null) }) }
        }
    }
}

private fun journalIcon(kind: String) = when (kind) {
    JournalLine.KIND_FIND -> "poke-ball"
    JournalLine.KIND_CLEAR -> "town-map"
    JournalLine.KIND_MILESTONE -> "rare-candy"
    JournalLine.KIND_JOB -> "journal"
    JournalLine.KIND_GUARDIAN -> "scope-lens"
    else -> "oaks-letter"
}

private const val DAY_MILLIS = 86_400_000L
private const val DIARY_SHOWN = 12

@Composable
private fun WorldArchiveView(model: AppModel) {
    val world = model.data.world
    val moments = app.pokeplan.world.WorldMoments.reached(world)
    SectionGroup {
    WorldBanner("guild-room", "Story archive", "${moments.size} moments to watch again", sky = Color(0xFF101038), top = true)
    if (moments.any { it == app.pokeplan.world.WorldMoment.Welcome }) GroupBox("The opening") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                ArchiveRow("Mew's Unofficial Welcome", "How the team began", app.pokeplan.world.WorldMoment.Welcome, model, icon = "town-map")
        }
    }
    val ranks = moments.filterIsInstance<app.pokeplan.world.WorldMoment.RankUp>()
    if (ranks.isNotEmpty()) GroupBox("Ranks") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            ranks.forEach { m ->
                ArchiveRow("Rank: ${m.rank.label}", "Exploration rank", m, model, icon = m.rank.badge)
            }
        }
    }
    val people = app.pokeplan.world.story.StoryCatalog.peopleMet(world.scenesDone)
    if (people.isNotEmpty()) GroupBox("People you have met") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                people.forEach { c ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AnimatedSprite(Dex.defaultForm(c.speciesId!!).id, false, c.displayName, size = Spacing.Target, animate = false)
                        Text(c.displayName, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
    }
    SectionGroup {
    WorldLayer.entries.forEach { layer ->
        val here = moments.filter { (it is app.pokeplan.world.WorldMoment.ChapterOpened && it.layer == layer) || (it is app.pokeplan.world.WorldMoment.LegendJoined && it.quest.layer == layer) }
        if (here.isEmpty()) return@forEach
        GroupBox(layer.label) {
            Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                here.forEach { m ->
                    when (m) {
                        is app.pokeplan.world.WorldMoment.ChapterOpened -> ArchiveRow("Chapter ${m.chapter.number}: ${m.chapter.title}", m.chapter.summary, m, model, icon = "town-map")
                        is app.pokeplan.world.WorldMoment.LegendJoined -> ArchiveRow(m.quest.displayName(), "Joined as a Guardian: ${m.quest.bonusText(m.quest.levelIn(model.data.player.pokemon))}.", m, model, icon = null, spriteId = m.quest.grantedForm().id, shiny = model.data.player.ownsShiny(m.quest))
                        else -> {}
                    }
                }
            }
        }
    }
    WorldLayer.entries.forEach { layer ->
        val specials = app.pokeplan.world.story.StoryCatalog.specialsOf(layer).filter { world.layerDone(layer) || it.key in world.episodesDone }
        if (specials.isEmpty()) return@forEach
        GroupBox("${layer.label}: after the story") {
            Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                specials.forEach { e -> ArchiveRow(e.title, e.summary, app.pokeplan.world.WorldMoment.SpecialEpisode(layer, e.chapter), model, icon = "town-map") }
            }
        }
    }
    val invitations = app.pokeplan.world.story.StoryCatalog.mythicalEpisodes()
    if (invitations.isNotEmpty()) GroupBox("Mythical invitations") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            invitations.forEach { episode ->
                val recruit = app.pokeplan.world.story.MythicalChapters.recruitFor(episode.key)
                val watched = episode.key in world.episodesDone
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    if (recruit != null) AnimatedSprite(Dex.defaultForm(recruit.speciesId).id, false, recruit.name, size = Sizes.IconL, animate = false)
                    Column(Modifier.weight(1f)) {
                        Text(episode.title, style = MaterialTheme.typography.bodyLarge)
                        Text(if (watched) "Watched. ${recruit?.name ?: "It"} can be watched again; nothing is granted twice." else "Not watched yet. Optional: ${episode.summary}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: game
                    }
                    PixelIconButton(if (watched) "repeat" else "play", if (watched) "Watch ${episode.title} again" else "Watch ${episode.title}", { model.cutscene = Cutscene.Mythical(episode.chapter) })
                }
            }
        }
    }
    }
    if (moments.isEmpty()) Text("Nothing yet.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
}

@Composable
private fun ArchiveRow(title: String, detail: String, moment: app.pokeplan.world.WorldMoment, model: AppModel, icon: String?, spriteId: Int? = null, shiny: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (spriteId != null) AnimatedSprite(spriteId, shiny, title, size = Sizes.IconL, animate = false)
        else if (icon != null) ItemIcon(icon, size = Sizes.IconL, description = null)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        PixelIconButton("play", "Watch $title again", { model.cutscene = Cutscene.World(moment) })
    }
}
