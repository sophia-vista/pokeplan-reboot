package app.pokeplan.ui.world

import androidx.compose.foundation.layout.padding
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.screens.rowTap
import app.pokeplan.ui.screens.Rule
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.Glyph
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.app.Places
import app.pokeplan.app.worldMissing
import app.pokeplan.app.world.worldBuildLookout
import app.pokeplan.app.world.worldCanJoin
import app.pokeplan.app.world.worldIdle
import app.pokeplan.app.world.worldQuickSend
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.world.DungeonDef
import app.pokeplan.world.Dungeons
import app.pokeplan.world.EvolutionTrialSites
import app.pokeplan.world.Lookouts
import app.pokeplan.world.Missing
import app.pokeplan.world.MissionDef
import app.pokeplan.world.MissionProgress
import app.pokeplan.world.Missions
import app.pokeplan.world.TrialSite
import app.pokeplan.world.Pursuit
import app.pokeplan.world.Story
import app.pokeplan.world.WorldGuide
import app.pokeplan.world.WorldLayer
import app.pokeplan.world.WorldRegions
import app.pokeplan.app.world.worldOpenRegion
import app.pokeplan.world.WorldSim

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorldMapView(model: AppModel) {
    val world = model.data.world
    val layer = model.worldLayer
    val dungeons = Dungeons.of(layer)
    var selected by remember(layer) { mutableStateOf<String?>(null) }
    val clearedCount = dungeons.count { (world.clears[it.id] ?: 0) > 0 }
    val chosen = dungeons.firstOrNull { it.id == selected }
        ?: dungeons.firstOrNull { WorldGuide.lockReasons(world, it).isEmpty() && (world.clears[it.id] ?: 0) == 0 }
        ?: dungeons.first()

    val jobs = heldJobs(model)
    val trials = openTrials(model)
    val missing = remember(model.data.player, world.finds) { model.data.worldMissing() }
    val lacking = { n: Int -> if (n == 0) "" else "$n missing" }

    if (!WorldRegions.isOpen(world, layer)) {
        RegionRow(model, layer, missing)
        ClosedRegion(model, layer)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
    RegionRow(model, layer, missing)
    val spots = when (layer) { WorldLayer.RESCUE, WorldLayer.EXPLORERS -> mapSpots; WorldLayer.KANTO -> kantoSpots; WorldLayer.JOHTO -> johtoSpots; WorldLayer.HOENN -> hoennSpots; WorldLayer.SINNOH -> sinnohSpots; else -> emptyMap() }
    if (layer.hasMap) WorldMapPicture(
        stage = 1 + clearedCount * 7 / dungeons.size.coerceAtLeast(1),
        markers = dungeons.mapNotNull { d ->
            spots[d.id]?.let { (x, y) ->
                val open = world.opens(d)
                val exploring = world.teams.any { it.expedition?.dungeonId == d.id && it.expedition?.job == Pursuit.EXPLORE }
                MapMarker(d.id, x, y, if (exploring) MarkerState.EXPLORING else if ((world.clears[d.id] ?: 0) > 0) MarkerState.CLEARED else if (open) MarkerState.OPEN else MarkerState.LOCKED, guardian = d.guardian, forYou = d.id in jobs || d.id in trials)
            }
        },
        selected = chosen.id, onSelect = { selected = it },
        mapName = layer.mapName, pictureW = layer.mapWidth.toFloat(), pictureH = layer.mapHeight.toFloat(),
    )
    GroupBox(modifier = Modifier.padding(top = Spacing.S)) {
        RegionDoor(model, layer)
        LookoutLine(model, layer)
    }
    StoryLine(model, layer, "$clearedCount of ${dungeons.size} cleared")
    }
    ChosenPlace(model, chosen, missing)
    var picked by remember { mutableStateOf(MapTab.PLACES) }
    val tabs = MapTab.entries.filter { it != MapTab.LEGENDS || app.pokeplan.world.Legends.of(layer).isNotEmpty() }
    val tab = picked.takeIf { it in tabs } ?: MapTab.PLACES
    app.pokeplan.ui.screens.PageTabs(tabs, tab, { it.label }) { picked = it }
    when (tab) {
        MapTab.PLACES -> GroupBox {
            dungeons.forEach { d ->
                val lock = WorldGuide.lockReasons(world, d)
                val job = d.id in jobs
                val trial = d.id in trials
                val mine = if (job && trial) "job and trial" else if (job) "job" else if (trial) "trial" else ""
                val plain = when {
                    world.rank < d.needs -> "${d.floors} floors, opens at ${d.needs.label}"
                    lock.isNotEmpty() -> lock.first()
                    (world.clears[d.id] ?: 0) > 0 -> "${d.floors} floors, cleared"
                    mine.isNotEmpty() -> "${d.floors} floors"
                    else -> "${d.floors} floors, ${d.needs.label} rank"
                }
                val state = if (mine.isEmpty()) plain else "$plain, $mine"
                Box((if (d.id == chosen.id) Modifier.clip(PixelShape).background(Module.WORLD.look.accent.copy(alpha = 0.18f)) else Modifier).padding(horizontal = Spacing.S)) {
                    FactRow(d.name, state, chevron = true, value = lacking(missing.at(d).size), trail = if (mine.isEmpty()) null else ({
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                            if (job) ItemIcon("town-map", size = Sizes.Icon, description = null)
                            if (trial) ItemIcon("rare-candy", size = Sizes.Icon, description = null)
                        }
                    })) { selected = d.id }
                }
            }
        }
        MapTab.RAID -> GroupBox {
            val den = app.pokeplan.world.Raids.of(layer)
            FactRow("Raid den", app.pokeplan.core.dex.Dex.species(den.speciesId).name + if (layer.id in world.raidsWon) ", beaten" else "", chevron = true) {
                model.worldRaidLayer = layer.id
                model.worldSection = WorldSection.RAID
            }
        }
        MapTab.LEGENDS -> LegendsCard(model, layer)
    }
}

@Composable
private fun RegionRow(model: AppModel, layer: WorldLayer, missing: Missing) {
    val world = model.data.world
    val closed = WorldRegions.closed(world)
    val ready = closed.isNotEmpty() && WorldRegions.rights(world) > 0
    val offers = if (ready) WorldRegions.offers(world, model.data.player.pokemon) else emptyList()
    var regions by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).rowTap(null) { regions = true }.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Text(layer.label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Text(if (ready) "Open a new region" else "Other regions", style = MaterialTheme.typography.bodyMedium, color = if (ready) Pixel.Green else Pixel.InkSoft)
        Glyph("chevron-right", Pixel.InkSoft, size = 16.dp)
    }
    if (regions) NavSheet("Region", { regions = false }) {
        (offers + (WorldRegions.open(world) + closed).filterNot { it in offers }).forEach { l -> Box((if (l == layer) Modifier.clip(PixelShape).background(Module.WORLD.look.accent.copy(alpha = 0.18f)) else Modifier).padding(horizontal = Spacing.S)) {
                val lacks = missing.inRegion(l)
                FactRow(
                    l.label, if (l in offers) "Ready to open" else if (l in closed) "Not open yet" else regionGame(l)?.label.orEmpty(), lead = { RegionFace(l) },
                    value = if (lacks == 0) "" else "$lacks missing",
                    trail = if (l in closed && l !in offers) ({ Glyph("lock", Pixel.InkSoft, size = Sizes.IconS) }) else regionGame(l)?.let { game -> { ItemIcon(game.icon, size = Sizes.Icon, description = null) } },
                ) { model.worldLayer = l; regions = false }
            } }
    }
}

@Composable
private fun ClosedRegion(model: AppModel, layer: WorldLayer) {
    val world = model.data.world
    val roster = model.data.player.pokemon
    val needs = WorldRegions.needs(world, roster, layer, model.data.player.coins)
    val waiting = Dungeons.of(layer).flatMap { openTrials(model)[it.id].orEmpty() }.map { it.first.nickname }.distinct()
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("${layer.label} is not open yet", style = MaterialTheme.typography.titleSmall)
            Text(layer.blurb, style = MaterialTheme.typography.bodyMedium)
            if (waiting.isNotEmpty()) Text("Evolution Trial here: ${waiting.take(3).joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
            needs.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            PixelButton("Open for ${WorldRegions.price(world).poke} Poké", { if (model.store.worldOpenRegion(layer)) model.confirmFeel(Sfx.REGION_OPEN) }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true, enabled = needs.isEmpty())
        }
    }
}

private fun heldJobs(model: AppModel): Map<String, List<Pair<MissionDef, MissionProgress>>> =
    model.data.world.missions.filter { !it.done }
        .mapNotNull { p -> Missions.byId(p.id)?.let { it to p } }
        .mapNotNull { job -> job.first.dungeonId?.let { it to job } }
        .groupBy({ it.first }, { it.second })

private fun openTrials(model: AppModel): Map<String, List<Pair<OwnedPokemon, TrialSite>>> =
    model.data.player.pokemon.filter { it.heldItem != Items.EVERSTONE }
        .flatMap { p -> EvolutionTrialSites.open(p, model.data.world.evolutionTrials).map { (_, site) -> p to site } }
        .distinct()
        .groupBy { it.second.dungeonId }

private fun regionGame(layer: WorldLayer): WorldSection? = when (layer) {
    WorldLayer.RESCUE -> WorldSection.RESCUE
    WorldLayer.EXPLORERS -> WorldSection.DIVE
    WorldLayer.KANTO -> WorldSection.SAFARI
    WorldLayer.UNOVA -> WorldSection.AVENUE
    WorldLayer.KALOS -> WorldSection.MAISON
    WorldLayer.ALOLA -> WorldSection.PELAGO
    WorldLayer.GALAR -> WorldSection.STADIUM
    WorldLayer.JOHTO -> WorldSection.ATHLON
    WorldLayer.HOENN -> WorldSection.CONTESTS
    WorldLayer.SINNOH -> WorldSection.UNDERGROUND
    WorldLayer.HISUI -> WorldSection.VILLAGE
    WorldLayer.PALDEA -> WorldSection.ACE
    else -> null
}

private val regionHosts = mapOf(
    WorldLayer.RESCUE to 25, WorldLayer.EXPLORERS to 393, WorldLayer.KANTO to 113, WorldLayer.JOHTO to 155, WorldLayer.HOENN to 350, WorldLayer.SINNOH to 408,
    WorldLayer.UNOVA to 572, WorldLayer.KALOS to 676, WorldLayer.ALOLA to 722, WorldLayer.GALAR to 831, WorldLayer.PALDEA to 906, WorldLayer.HISUI to 501,
)

@Composable
private fun RegionFace(layer: WorldLayer) {
    regionHosts[layer]?.let { Portrait(Dex.defaultForm(it).id, false, "", size = pagePortraitSize()) }
}

@Composable
private fun RegionDoor(model: AppModel, layer: WorldLayer) {
    val game = regionGame(layer) ?: return
    val world = model.data.world
    val state = when (game) {
        WorldSection.RESCUE -> "Floor ${world.rescue.floor}"
        WorldSection.DIVE -> if (world.diveProgress.deepest > 0) "Deepest floor B${world.diveProgress.deepest}F" else "No expedition yet"
        WorldSection.UNDERGROUND -> if (world.digProgress.best == 0) "No wall cleared yet" else "Best: wall ${world.digProgress.best}"
        WorldSection.SAFARI -> "Day ${world.safari.day}, ${world.safari.stars} of ${app.pokeplan.world.Safari.STAR_FAME.size} stars"
        WorldSection.AVENUE -> "Day ${world.avenue.day}, rank ${world.avenue.rank}"
        WorldSection.MAISON -> "Rank ${app.pokeplan.world.Maison.rank(world.maison)}, ${world.maison.bp} BP"
        WorldSection.PELAGO -> "${world.pelago.beans} Poké Beans"
        WorldSection.STADIUM -> world.stadium.career?.let { "Turn ${it.turn}, ${it.badges} badges" } ?: "Best: ${world.stadium.bestBadges} badges"
        WorldSection.VILLAGE -> world.village.run?.takeIf { !it.over }?.let { "Wave ${it.wave} of ${app.pokeplan.world.Village.WAVES}" }
            ?: if (world.village.best == 0) "No wave held yet" else "Best: wave ${world.village.best}"
        WorldSection.CONTESTS -> "${world.ribbons.values.sum()} of 20 ribbons"
        WorldSection.ACE -> if (world.ace.titles == 0) "No title yet" else "Titles won: ${world.ace.titles}"
        else -> "${world.courseMedals.size} of ${app.pokeplan.world.Course.entries.size} medals"
    }
    FactRow(game.label, state, lead = { RegionFace(layer) }, chevron = true, trail = { ItemIcon(game.icon, size = Sizes.Icon, description = null) }) { model.worldSection = game }
}

@Composable
private fun LookoutLine(model: AppModel, layer: WorldLayer) {
    val world = model.data.world
    val level = Lookouts.level(world, layer)
    val cost = Lookouts.cost(world, layer)
    var open by remember(layer) { mutableStateOf(false) }
    FactRow("Lookout", if (level == 0) "Not built" else "Level $level of ${Lookouts.MAX_LEVEL}", lead = { ItemIcon("scope-lens", size = Sizes.Icon, description = null) }, chevron = true) { open = true }
    if (open) NavSheet("${layer.label} Lookout", { open = false }) {
        Text("Missing Pokémon are ${Lookouts.weight(level)} times likelier here.", style = MaterialTheme.typography.bodyLarge)
        if (cost == null) Text("The Lookout is complete.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
        else {
            Text("Level ${level + 1} makes them ${Lookouts.weight(level + 1)} times likelier.", style = MaterialTheme.typography.bodyMedium)
            Text("It costs $cost Poké. You have ${model.data.player.coins}.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: game
            PixelButton(if (level == 0) "Build" else "Upgrade", { if (model.store.worldBuildLookout(layer)) model.confirmFeel(Sfx.CONFIRM) }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true, enabled = model.data.player.coins >= cost)
        }
    }
}

private enum class MapTab(val label: String) { PLACES("Places"), RAID("Raid"), LEGENDS("Legends") }

@Composable
private fun StoryLine(model: AppModel, layer: WorldLayer, cleared: String) {
    val world = model.data.world
    val opened = Story.opened(world, layer)
    val title = Story.chaptersOf(layer)[opened - 1].title
    var open by remember(layer) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).rowTap(null) { open = true }.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Chapter $opened", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(cleared, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
    if (open) NavSheet("Chapter $opened: $title", { open = false }) {
        if (Story.complete(world, layer)) Text("The ${layer.label} story is complete. ${Story.guardianBonus(layer)}.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
        Story.next(world, layer)?.let {
            Text("Next chapter: ${it.title} (${it.needsRank.label} rank, ${it.needsDungeons} ${layer.label} dungeons cleared: ${Story.dungeonsCleared(world, layer)})", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: game
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChosenPlace(model: AppModel, d: DungeonDef, missing: Missing) {
    val world = model.data.world
    val roster = model.data.player.pokemon
    val locks = WorldGuide.lockReasons(world, d)
    var showFinds by remember(d.id) { mutableStateOf(false) }
    val idle = model.store.worldIdle()
    val best = remember(d.id, roster, world.teams) { WorldSim.bestTeam(d, idle) }
    val clears = world.clears[d.id] ?: 0
    val deepest = world.deepest[d.id] ?: 0
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(d.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text(if (clears > 0) "Cleared" else if (locks.isNotEmpty()) "Locked" else "New", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            val time = if (best.isNotEmpty()) ", about ${duration(WorldSim.suitability(d, best, world.guardianDone, world.legendFaster(d, roster)).floorMillis * d.floors)}" else ""
            val named = d.favored.map { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }
            val types = if (named.size < 2) named.joinToString() else named.dropLast(1).joinToString(", ") + " and " + named.last()
            val reached = if (deepest > 0 && clears == 0) " Deepest floor $deepest." else ""
            Text("${d.floors} floors$time.${if (types.isEmpty()) "" else " Good for $types."}$reached", style = MaterialTheme.typography.bodyMedium)
            val finds = Dungeons.finds(d)
            if (finds.isNotEmpty()) {
                val lacks = missing.at(d)
                val caught = finds.size - lacks.size
                Row(Modifier.fillMaxWidth().rowTap("All Pokémon found here") { showFinds = !showFinds }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    (lacks + finds).distinct().take(4).forEach { Portrait(Dex.defaultForm(it).id, false, Dex.species(it).name, size = pagePortraitSize()) }
                }
                Text("$caught of ${finds.size} caught", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                if (showFinds) PlaceFinds(d, missing)
            }
            val free = world.slots().any { it.expedition == null }
            val canSend = locks.isEmpty() && free
            val sent = { ok: Boolean -> if (ok) { model.confirmFeel(Sfx.STAIRS_DOWN); model.worldSection = null } else model.effect(Sfx.CONFIRM) }
            val jobs = heldJobs(model)[d.id].orEmpty()
            val trials = openTrials(model)[d.id].orEmpty()
            if (jobs.isNotEmpty() || trials.isNotEmpty()) {
                Rule()
                Text("For you here", style = MaterialTheme.typography.titleSmall)
                jobs.forEach { (job, progress) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        ItemIcon("town-map", size = Sizes.Icon, description = null)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                            Text("Job: ${job.title}", style = MaterialTheme.typography.bodyLarge)
                            Text(missionGoal(model, job, progress), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        }
                    }
                    PixelButton("Send best team", { sent(model.store.worldQuickSend(d.id)) }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, compact = true, enabled = canSend && best.isNotEmpty())
                }
                trials.forEach { (p, site) ->
                    val available = model.store.worldCanJoin(p.id)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        Portrait(p.shownForm.id, p.isShiny, p.nickname, size = pagePortraitSize(), cosmetic = CosmeticForms.artKey(p))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                            Text("Trial: ${site.title}", style = MaterialTheme.typography.bodyLarge)
                            Text("${p.nickname} must reach floor ${site.floor}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        }
                    }
                    PixelButton("Send best team with ${p.nickname}", { sent(model.store.worldQuickSend(d.id, required = p.id)) }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, compact = true, enabled = canSend && available)
                    if (!available) Text(
                        if (Places.movable(model.data, p.id)) "${p.nickname} is busy: ${Places.label(model.data, p.id)}." else "${p.nickname} is out on a trip.",
                        style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                    )
                }
                Rule()
            }
            if (locks.isNotEmpty()) locks.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
            else {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton("Pick team", { model.worldPursuit = Pursuit.EXPLORE; model.openSend(d.id, WorldSection.EXPLORE) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    PixelButton("Send best", {
                        sent(model.store.worldQuickSend(d.id))
                    }, Modifier.weight(1f), Module.WORLD.look.accent, compact = true, main = true, enabled = free && best.isNotEmpty())
                }
                if (!free) Text("Every team is out. Recall one in Teams.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: game
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaceFinds(d: DungeonDef, missing: Missing) {
    val finds = Dungeons.finds(d)
    if (finds.isEmpty()) return
    val caught = finds.map { !missing.lacks(d.layer, it) }
    Text("Pokémon found here: ${caught.count { it }} of ${finds.size} caught", style = MaterialTheme.typography.bodyMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        finds.forEachIndexed { i, id ->
            val name = Dex.species(id).name
            Box(Modifier.size(Spacing.Target).semantics(mergeDescendants = true) { contentDescription = if (caught[i]) "$name, caught" else "$name, not caught yet" }) {
                Sprite(Dex.defaultForm(id).id, false, "", Modifier.alpha(if (caught[i]) 1f else 0.6f), size = Spacing.Target)
                if (caught[i]) ItemIcon("poke-ball", Modifier.align(Alignment.BottomEnd), size = 18.dp, description = null)
            }
        }
    }
}

private val mapSpots = mapOf(
    "tiny-woods" to (235 to 123), "thunderwave-cave" to (179 to 107), "mt-steel" to (347 to 139), "waterfall-cave" to (299 to 67),
    "glacier-palace" to (107 to 291), "ancient-ruins" to (411 to 227), "sky-tower" to (459 to 43), "temporal-tower" to (59 to 179),
    "distortion-rift" to (83 to 75), "beach-cave" to (205 to 172), "drenched-bluff" to (156 to 130), "crystal-cave" to (393 to 100),
    "frosty-forest" to (72 to 270), "hidden-land" to (346 to 288),
)

private val kantoSpots = mapOf(
    "viridian-forest" to (44 to 68), "mt-moon" to (82 to 44), "rock-tunnel" to (153 to 52), "pokemon-tower" to (156 to 67),
    "power-plant" to (150 to 80), "seafoam-islands" to (72 to 121), "mt-ember" to (40 to 122), "victory-road" to (28 to 62),
    "cerulean-cave" to (136 to 40),
)

private val johtoSpots = mapOf(
    "sprout-tower" to (76 to 52), "ilex-forest" to (44 to 52), "union-cave" to (20 to 84), "ruins-of-alph" to (68 to 68),
    "slowpoke-well" to (44 to 84), "mt-mortar" to (76 to 36), "burned-tower" to (60 to 36), "whirl-islands" to (20 to 108),
    "tin-tower" to (70 to 24),
)

private val sinnohSpots = mapOf(
    "eterna-forest" to (42 to 118), "oreburgh-mine" to (75 to 143), "wayward-cave" to (97 to 120), "old-chateau" to (75 to 100),
    "iron-island" to (26 to 82), "mt-coronet" to (97 to 95), "victory-road-sinnoh" to (210 to 127), "spear-pillar" to (97 to 70),
    "distortion-world" to (187 to 23),
)

private val hoennSpots = mapOf(
    "petalburg-woods" to (16 to 77), "granite-cave" to (27 to 128), "meteor-falls" to (50 to 26), "mt-chimney" to (66 to 31),
    "shoal-cave" to (168 to 44), "seafloor-cavern" to (195 to 48), "cave-of-origin" to (180 to 75), "victory-road-hoenn" to (228 to 80),
    "sky-pillar" to (160 to 100),
)
