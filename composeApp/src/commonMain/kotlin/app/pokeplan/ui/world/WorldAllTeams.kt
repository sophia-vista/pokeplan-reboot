package app.pokeplan.ui.world

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.pokeplan.app.world.worldFillTeams
import app.pokeplan.app.world.worldRecallAll
import app.pokeplan.app.world.worldSendAgain
import app.pokeplan.app.world.worldSendIdle
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.Pursuit
import app.pokeplan.world.Pursuits
import app.pokeplan.world.WorldSim
import app.pokeplan.world.WorldTeam

@Composable
internal fun WorldAllTeamsView(model: AppModel) {
    val store = model.store
    val world = model.data.world
    val roster = model.data.player.pokemon
    val now = model.worldNow.takeIf { it > 0 } ?: store.nowMillis
    val jobs = Pursuit.entries.filter { pursuitLock(it, world) == null }
    val teams = jobs.flatMap { world.slots(it) }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton("Send all idle", { if (store.worldSendIdle() > 0) model.effect(Sfx.STAIRS_DOWN) }, Modifier.weight(1f), Module.WORLD.look.accent, enabled = teams.any { it.expedition == null }, main = true)
        PixelButton("Recall all", { if (store.worldRecallAll() > 0) model.effect(Sfx.TEAM_RECALLED) }, Modifier.weight(1f), Pixel.InkSoft, enabled = teams.any { it.expedition != null })
    }
    PixelButton("Fill empty teams", { store.worldFillTeams() }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = teams.any { it.expedition == null && it.members.isEmpty() })
    jobs.forEach { job ->
        val slots = world.slots(job)
        Text("${job.pill}, ${slots.count { it.expedition != null }} of ${slots.size} out", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
        Column {
            slots.forEach { team -> TeamRow(model, team, team.members.mapNotNull { id -> roster.firstOrNull { it.id == id } }, now) }
        }
    }
}

@Composable
private fun TeamRow(model: AppModel, team: WorldTeam, members: List<app.pokeplan.core.pokemon.OwnedPokemon>, now: Long) {
    val store = model.store
    val world = model.data.world
    val roster = model.data.player.pokemon
    val trip = team.expedition
    val place = Pursuits.place(world, trip?.dungeonId ?: team.last)
    val lead: (@Composable () -> Unit)? = members.firstOrNull()?.let { p -> @Composable { Portrait(p.form.id, p.isShiny, Dex.species(p.speciesId).name, size = pagePortraitSize(), cosmetic = CosmeticForms.artKey(p)) } }
    val name = team.name.ifBlank { "${if (team.pursuit == Pursuit.EXPLORE) "Team" else team.pursuit.pill} ${team.id - team.pursuit.base}" }
    val open = { model.worldPursuit = team.pursuit; model.worldSection = WorldSection.TEAMS }
    if (trip == null) {
        val state = if (members.isEmpty()) "empty" else "idle"
        FactRow("$name, $state", place?.let { "Last: ${it.name}" }.orEmpty(), lead = lead,
            action = if (team.last.isEmpty()) "Send" else "Send again",
            onClick = { if (store.worldSendAgain(team.id)) model.effect(Sfx.STAIRS_DOWN) })
        return
    }
    val unit = if (team.pursuit == Pursuit.EXPLORE) place?.let { WorldSim.floorMillis(it, WorldSim.power(members, it), world.guardianDone, world.legendFaster(it, roster)) }
    else Pursuits.unitMillis(trip, members, world, roster)
    val next = unit?.takeIf { it > 0 }?.let { "next in ${duration(it - (now - trip.settledTo).coerceAtLeast(0) % it)}" }
    val where = if (team.pursuit == Pursuit.BATTLE) "Battling" else place?.name.orEmpty()
    val progress = Pursuits.position(world, trip)?.let { (at, total) -> if (trip.dungeonId == app.pokeplan.world.Tower.ID) "Floor ${(world.ladderWins[trip.dungeonId] ?: 0) + 1}" else "${if (team.pursuit == Pursuit.BATTLE) "Team" else "Floor"} ${at + 1} of $total" }
    FactRow("$name, ${place?.name ?: where}", listOfNotNull(progress, next).joinToString(", "), lead = lead, chevron = true, onClick = open)
}
