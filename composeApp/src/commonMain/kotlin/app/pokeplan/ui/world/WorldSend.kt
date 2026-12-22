package app.pokeplan.ui.world

import androidx.compose.ui.graphics.Color
import app.pokeplan.ui.screens.NavSheet
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.pokeplan.app.world.worldAcceptMission
import app.pokeplan.app.world.worldApplyPreset
import app.pokeplan.app.world.worldAssign
import app.pokeplan.app.world.worldDeletePreset
import app.pokeplan.app.world.worldIdle
import app.pokeplan.app.world.worldRecommend
import app.pokeplan.app.world.worldRecolourTeam
import app.pokeplan.app.world.worldRenameTeam
import app.pokeplan.app.world.worldSavePreset
import app.pokeplan.app.world.worldStartPursuit
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.DungeonDef
import app.pokeplan.world.DungeonModifiers
import app.pokeplan.world.Dungeons
import app.pokeplan.world.MissionDef
import app.pokeplan.world.Missions
import app.pokeplan.world.Outcomes
import app.pokeplan.world.Pursuit
import app.pokeplan.world.PursuitRank
import app.pokeplan.world.Pursuits
import app.pokeplan.world.TeamAdvice
import app.pokeplan.world.WorldData
import app.pokeplan.world.WorldSim
import app.pokeplan.world.WorldTeam

/** Where the sending page is pointed: the slot, the picks not yet sent and which of its two faces is open. */
internal class SendState {
    var slot by mutableStateOf<Int?>(null)
    var picks by mutableStateOf<List<String>?>(null)
    var picking by mutableStateOf(false)
    var saved by mutableStateOf(false)
    var finds by mutableStateOf(false)
    var confirming by mutableStateOf<String?>(null)
}

/** The slot, its picks and the place, worked out once so the body and the foot never disagree. */
internal class Sending(val model: AppModel, val state: SendState, val place: DungeonDef) {
    val job: Pursuit = model.worldPursuit
    val world = model.data.world
    val roster = model.data.player.pokemon
    val free: List<WorldTeam> = world.slots(job).filter { it.expedition == null }
    val team: WorldTeam = free.firstOrNull { it.id == state.slot } ?: free.firstOrNull() ?: world.team(world.slotIds(job).first()) ?: WorldTeam(world.slotIds(job).first())

    /** A team with nobody on it starts from the best free Pokémon for the place, so Send is never a dead end. */
    val picks: List<String> = state.picks ?: team.members.ifEmpty { WorldSim.bestTeam(place, model.store.worldIdle()).map { it.id } }
    val members: List<OwnedPokemon> = picks.mapNotNull { id -> roster.firstOrNull { it.id == id } }

    fun send() {
        val saved = picks.toSet() == team.members.toSet() || model.store.worldAssign(team.id, picks)
        if (saved && model.store.worldStartPursuit(team.id, place.id)) {
            model.effect(Sfx.STAIRS_DOWN)
            model.worldSendPlace = null
            model.worldSection = null
        } else model.effect(Sfx.CONFIRM)
    }
}

/** WORLD.md, "Sending is one page": the team, how far it gets, how it suits, what it may find, a job there, Send. */
@Composable
internal fun SendPage(s: Sending) {
    if (s.state.picking) { TeamPicker(s); return }
    val model = s.model
    val place = s.place
    val world = s.world
    val explore = s.job == Pursuit.EXPLORE
    TileBox(if (s.job == Pursuit.BATTLE) "mt-steel" else place.id, s.members.map { TileWalker(it.form.id, it.isShiny, it.nickname) }, animate = !model.data.settings.reduceMotion, framed = false)
    if (s.free.isEmpty()) {
        Text("Every team is out. Recall one in Teams to send it here.", style = MaterialTheme.typography.bodyLarge) // copy-ok: game
        PixelButton("Open Teams", { model.worldSection = WorldSection.TEAMS }, Modifier.fillMaxWidth(), Module.WORLD.look.accent)
        return
    }
    TeamSlots(s, portraits = true) { s.state.picking = true }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton("Suggest", { model.store.worldRecommend(place.id, s.team.id)?.let { s.state.picks = it.ids } }, Modifier.weight(1f), Module.WORLD.look.accent, main = true)
        PixelButton("Saved teams", { s.state.saved = true }, Modifier.weight(1f), Pixel.InkSoft)
    }
    // Which team goes, its name and colour and the saved line-ups, out of the way of the page.
    if (s.state.saved) NavSheet(s.team.title, { s.state.saved = false }) {
        if (s.free.size > 1) PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            s.free.forEach { t -> TabButton(t.title, t.id == s.team.id, { s.state.slot = t.id; s.state.picks = null }) }
        }
        TeamLooks(s)
    }

    if (s.members.isEmpty()) Text("Tap a free place to pick who goes.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    else {
        val fit = WorldSim.suitability(place, s.members, world.guardianDone, world.legendFaster(place, s.roster))
        val power = WorldSim.power(s.members, place)
        val step = if (s.job == Pursuit.BATTLE) Pursuits.interval(Pursuits.BATTLE_BASE_SECONDS, Pursuits.power(s.members, emptySet())) else fit.floorMillis
        if (explore) {
            val reach = Outcomes.clearsUpTo(power, place)
            FactRow(if (reach >= place.floors) "Reaches the top" else "Clears up to floor $reach of ${place.floors}", if (reach >= place.floors) "All ${place.floors} floors clear, about ${duration(step * place.floors)}" else "${Outcomes.explain(power, place)} About ${duration(step * place.floors)}.")
        } else FactRow("About ${duration(step)} a ${if (s.job == Pursuit.BATTLE) "fight" else "floor"}", pursuitPreview(s.job, world, place, s.members, s.roster) ?: "")
        val good = s.members.filter { TeamAdvice.matching(place, it).isNotEmpty() }.map { it.nickname }
        FactRow(
            if (TeamAdvice.isPoorMatch(place, s.members)) "Few of this team suit the place" else "Suits the place",
            when {
                good.isEmpty() -> "None of them likes it here. It can still go; expect it to be slower."
                else -> "${if (good.size > 2) "${good.size} of them" else listed(good)} ${if (good.size == 1) "likes" else "like"} it here"
            },
        )
    }
    when (s.job) {
        Pursuit.EXPLORE -> {
            val finds = Dungeons.finds(place)
            FactRow("May find", "Berries, a treasure box, ${finds.size} Pokémon", chevron = true, onClick = { s.state.finds = !s.state.finds })
            if (s.state.finds) PlaceFinds(model, place)
            JobHere(model, place)
        }
        Pursuit.GATHER -> GatherFindings(place, PursuitRank.level(world.gatherXp))
        Pursuit.BATTLE -> Unit
    }
    if (explore) DungeonModifiers.at(place.id, model.worldNow.takeIf { it > 0 } ?: model.store.nowMillis)?.let { FactRow("Today here: ${it.title}", it.text.replaceFirstChar { c -> c.uppercase() } + ".") }
    if (s.members.isNotEmpty() && s.job != Pursuit.BATTLE) SpeedExplainer(s.members, place, world, s.roster)
}

/** The page's one main key, held at the foot; the team picker puts Save and Best team there. */
@Composable
internal fun RowScope.SendFoot(s: Sending) {
    if (s.state.picking) {
        PixelButton("Save", { if (s.model.store.worldAssign(s.team.id, s.picks)) { s.state.picks = null; s.state.picking = false } }, Modifier.weight(1f), Module.WORLD.look.accent, main = true, enabled = s.free.isNotEmpty())
        PixelButton("Best team", { s.model.store.worldRecommend(s.place.id, s.team.id)?.let { s.state.picks = it.ids } }, Modifier.weight(1f), Pixel.InkSoft)
    } else if (s.free.isNotEmpty()) {
        PixelButton("Send", { s.send() }, Modifier.weight(1f), Module.WORLD.look.accent, main = true, enabled = s.members.isNotEmpty())
    }
}

/** The team's four places. A free one says so; tapping any opens the picker (or, inside it, takes that one off). */
@Composable
private fun TeamSlots(s: Sending, portraits: Boolean, onTap: (OwnedPokemon?) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        repeat(WorldTeam.MAX_MEMBERS) { i ->
            val p = s.members.getOrNull(i)
            val label = when {
                p == null -> "Free place ${i + 1}"
                portraits -> "${p.nickname}, level ${p.level}"
                else -> "Take ${p.nickname} off the team"
            }
            Column(
                Modifier.weight(1f).clickable(role = Role.Button) { onTap(p) }.semantics(mergeDescendants = true) { contentDescription = label },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val side = minOf(maxWidth, 72.dp)
                    Box(Modifier.size(side).then(if (p == null) Modifier.border(Sizes.Line, Pixel.Border) else Modifier), contentAlignment = Alignment.Center) {
                        if (p == null) Glyph("plus", Pixel.InkSoft, size = 24.dp)
                        else if (portraits) Portrait(p.form.id, p.isShiny, p.nickname, size = side)
                        else AnimatedSprite(p.form.id, p.isShiny, p.nickname, size = side, animate = false, cosmetic = CosmeticForms.artKey(p))
                    }
                }
                Text(p?.nickname ?: "Free", style = MaterialTheme.typography.bodyMedium, color = if (portraits) Pixel.Ink else Pixel.PickInk, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                if (portraits && p != null) Text("Lv. ${p.level}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
    }
}

@Composable
private fun SavedTeams(s: Sending) {
    val store = s.model.store
    val world = s.world
    if (world.presets.isEmpty()) Text("No saved team yet.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    world.presets.forEach { pre ->
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("${pre.name} (${pre.members.size})", { if (store.worldApplyPreset(s.team.id, pre.name)) { s.state.picks = null; s.state.saved = false } }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelIconButton("trash", "Delete ${pre.name}", { s.state.confirming = "preset:${pre.name}" })
        }
        if (s.state.confirming == "preset:${pre.name}") Confirm("Delete ${pre.name}?", "Delete", "Keep it", { s.state.confirming = null; store.worldDeletePreset(pre.name) }, { s.state.confirming = null })
    }
    if (s.team.members.isNotEmpty() && world.presets.size < WorldData.MAX_PRESETS + 1) PixelButton("Save this team", { store.worldSavePreset(s.team.id, s.team.title) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
}

private enum class PickOrder { BEST, TYPE, SEARCH }

/** WORLD.md, "A team is picked from pictures": four places, how it suits and how far it may get, then the Pokémon. */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun TeamPicker(s: Sending) {
    UpTo { s.state.picking = false }
    val place = s.place
    var order by remember { mutableStateOf(PickOrder.BEST) }
    var search by remember { mutableStateOf("") }
    fun toggle(id: String) {
        s.state.picks = if (id in s.picks) s.picks - id else if (s.picks.size < WorldTeam.MAX_MEMBERS) s.picks + id else s.picks
    }
    Column(Modifier.fillMaxWidth().background(Pixel.PickBand).padding(vertical = Spacing.M)) {
        TeamSlots(s, portraits = false) { p -> if (p != null) toggle(p.id) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(place.name, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
        if (s.members.isNotEmpty()) {
            val poor = TeamAdvice.isPoorMatch(place, s.members)
            val all = s.members.all { TeamAdvice.matching(place, it).isNotEmpty() }
            Text(if (poor) "Few suit it" else if (all) "Suits it well" else "Suits it", style = MaterialTheme.typography.bodyMedium, color = if (poor) Pixel.Warning else Pixel.Green)
        }
    }
    if (s.job == Pursuit.EXPLORE && s.members.isNotEmpty()) {
        val reach = Outcomes.clearsUpTo(WorldSim.power(s.members, place), place)
        Text("Likely to reach floor $reach of ${place.floors}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        TabButton("Best first", order == PickOrder.BEST, { order = PickOrder.BEST })
        TabButton("Type", order == PickOrder.TYPE, { order = PickOrder.TYPE })
        TabButton("Search", order == PickOrder.SEARCH, { order = PickOrder.SEARCH })
    }
    if (order == PickOrder.SEARCH) PixelField(search, { search = it.take(30) }, Modifier.fillMaxWidth(), singleLine = true, label = "Search the PC")

    val idle = s.model.store.worldIdle()
    val ranked = TeamAdvice.recommend(place, idle, idle.size).picks.map { it.pokemon }
    val query = if (order == PickOrder.SEARCH) search.trim() else ""
    val pool = when {
        query.isNotEmpty() -> ranked.filter { it.nickname.contains(query, ignoreCase = true) || it.species.name.contains(query, ignoreCase = true) }
        order == PickOrder.TYPE -> ranked.filter { TeamAdvice.matching(place, it).isNotEmpty() }
        else -> ranked.take(PICKER_SHOWN)
    }
    // Who is already picked or on this team stays in the grid, so a choice can always be undone.
    val mine = s.members + s.roster.filter { it.id in s.team.members }
    val shown = (if (query.isEmpty()) mine + pool else pool).distinctBy { it.id }
    if (shown.isEmpty()) Text(if (order == PickOrder.TYPE) "No one free likes this place." else "No one found.", style = MaterialTheme.typography.bodyMedium)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth < 320.dp) 3 else 4
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            shown.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    row.forEach { p ->
                        val on = p.id in s.picks
                        Box(
                            Modifier.weight(1f).height(80.dp).background(Pixel.Panel).border(if (on) 3.dp else Sizes.Line, if (on) Module.WORLD.look.accent else Pixel.Border)
                                .clickable(role = Role.Checkbox) { toggle(p.id) }
                                .semantics(mergeDescendants = true) { contentDescription = "${p.nickname}, level ${p.level}, ${p.form.types.joinToString(" ") { it.name.lowercase() }}"; stateDescription = if (on) "Picked" else "Not picked" },
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedSprite(p.form.id, p.isShiny, p.nickname, size = 64.dp, animate = false, cosmetic = CosmeticForms.artKey(p))
                            if (on) Box(Modifier.align(Alignment.TopEnd).size(Spacing.XL).background(Module.WORLD.look.accent), contentAlignment = Alignment.Center) { Glyph("check", Color.White, size = 16.dp) }
                        }
                    }
                    repeat(columns - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** The team's own name, colour and saved teams. */
@Composable
private fun TeamLooks(s: Sending) {
    val store = s.model.store
    var name by remember(s.team.id, s.team.name) { mutableStateOf(s.team.name) }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
        PixelField(name, { name = it.take(WorldTeam.NAME_MAX) }, Modifier.weight(1f), singleLine = true, label = "Team name", placeholder = "Team ${s.team.id}")
        PixelIconButton("check", "Save the name", { store.worldRenameTeam(s.team.id, name) }, Pixel.Green, enabled = name.trim() != s.team.name)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        repeat(WorldTeam.ACCENTS) { i ->
            Box(
                Modifier.size(Spacing.Target).clickable(role = Role.Button, onClickLabel = "Colour ${i + 1}") { store.worldRecolourTeam(s.team.id, i) }
                    .semantics { contentDescription = "Colour ${i + 1}"; stateDescription = if (i == s.team.accent) "Selected" else "Not selected" }.padding(Spacing.S)
                    .background(teamAccent(i)).then(if (i == s.team.accent) Modifier.border(Sizes.Line, Pixel.Ink) else Modifier),
            )
        }
    }
    SavedTeams(s)
}

/** A taken or offered job that this place settles, with the one key that applies. */
@Composable
private fun JobHere(model: AppModel, place: DungeonDef) {
    val world = model.data.world
    if (!Missions.boardOpen(world)) return
    val held: MissionDef? = world.missions.mapNotNull { Missions.byId(it.id) }.firstOrNull { it.dungeonId == place.id }
    if (held != null) { FactRow("Your job here", "${held.title}, ${held.kind.label} on floor ${held.floor}"); return }
    val now = model.worldNow.takeIf { it > 0 } ?: model.store.nowMillis
    val offered = Missions.board(world, now, model.store.utcOffsetMillis).firstOrNull { it.state == Missions.BoardState.AVAILABLE && it.mission.dungeonId == place.id }?.mission ?: return
    FactRow(
        "A job waits here", "${offered.kind.label} on floor ${offered.floor}",
        action = if (world.missions.size < Missions.MAX_ACTIVE) "Take" else null,
    ) { model.store.worldAcceptMission(offered.id) }
}

/** "About 6 h 20 min", for a whole climb or one floor. */
internal fun duration(millis: Long): String {
    val minutes = (millis / 60_000).toInt().coerceAtLeast(1)
    return when {
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0 -> "${minutes / 60} h"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }
}

private fun listed(names: List<String>): String = if (names.size < 2) names.joinToString() else names.dropLast(1).joinToString(", ") + " and " + names.last()

private const val PICKER_SHOWN = 24
