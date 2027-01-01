package app.pokeplan.ui.world

import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.SceneStage
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.app.world.worldReport
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.pokeplan.app.world.WorldDigest
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.screens.ModuleLeadStage
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.Dungeons
import app.pokeplan.world.Pursuit
import app.pokeplan.world.Pursuits
import app.pokeplan.world.WorldSim

@Composable
internal fun WorldTodayView(model: AppModel, openPokemon: (String) -> Unit) {
    val world = model.data.world
    val roster = model.data.player.pokemon
    val digest = remember(model.data.world, roster, model.worldLayer) { WorldDigest.of(model.data, model.worldLayer) }
    fun go(section: WorldSection) { model.worldSection = section }
    fun teams(job: Pursuit) { model.worldPursuit = job; go(WorldSection.TEAMS) }

    fun freeTeams(job: Pursuit) = world.slots(job).count { it.expedition == null && !world.raiding(it.id) }

    val away = digest.out.firstOrNull()
    val awayTeam = away?.let { world.team(it.id) }
    val trip = awayTeam?.expedition
    if (away != null && trip != null) {
        val members = awayTeam.members.mapNotNull { id -> roster.firstOrNull { it.id == id } }
        val place = Pursuits.place(world, away.dungeonId)
        val floorMillis = place?.let {
            if (away.job == Pursuit.EXPLORE) WorldSim.floorMillis(it, WorldSim.power(members, it), world.guardianDone, world.legendFaster(it, roster))
            else Pursuits.unitMillis(trip, members, world, roster)
        }
        val left = floorMillis?.let { each -> app.pokeplan.world.Pursuits.position(world, trip)?.let { (_, of) -> (each * (of - trip.floorsClimbed) - (model.store.nowMillis - trip.settledTo) - trip.creditMillis).coerceAtLeast(0L) } }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val change = if (away.job == Pursuit.BATTLE) Pursuits.place(world, away.dungeonId)?.let { app.pokeplan.world.BattleIdentity.transformation(members, it.favored, world.transforms[app.pokeplan.world.WorldData.teamKey(awayTeam.id)]) } else null
            TileBox(if (away.job == Pursuit.BATTLE) "mt-steel" else away.dungeonId, members.map { TileWalker(change?.takeIf { c -> c.member.id == it.id }?.formId ?: it.shownForm.id, it.isShiny, it.nickname, cosmetic = CosmeticForms.artKey(it).takeIf { _ -> change?.takeIf { c -> c.member.id == it.id }?.formId == null }) }, animate = !model.stillMotion(), framed = false, cropped = true)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(away.placeName, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.bodyLarge)
                Text(away.progress.replaceFirstChar { it.uppercase() } + (left?.let { ", ${duration(it)}" } ?: ""), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            PixelBar((away.floor - 1).toFloat() / away.floors, Modifier.fillMaxWidth(), Module.WORLD.look.accent, label = "${away.title}, ${away.progress}")
            change?.takeIf { it.formId != null }?.let { FactRow(it.title, "${it.detail}, this fight", lead = { Portrait(it.formId ?: it.member.shownForm.id, it.member.isShiny, it.member.nickname, size = pagePortraitSize(), cosmetic = if (it.formId == null) CosmeticForms.artKey(it.member) else null) }) }
        }
    } else {
        val lead = world.teams.firstOrNull { it.members.isNotEmpty() }?.members?.firstNotNullOfOrNull { id -> roster.firstOrNull { it.id == id } }
        if ((lead ?: model.data.player.buddy) == null) SceneStage(Module.WORLD.look.scene, Sizes.TodayScene) {}
        else ModuleLeadStage(model, Module.WORLD, lead ?: model.data.player.buddy, null, openPokemon = openPokemon)
    }
    var report by remember(model.data.world) { mutableStateOf(model.store.worldReport()) }
    if (digest.needsYou || report != null) GroupBox("Waiting for you") {
        report?.let { WorldReportRow(model, it) { report = null } }
        if (digest.choices > 0) FactRow(if (digest.choices == 1) "A fork in the path" else "${digest.choices} forks in the path", "A team waits for your choice.", action = "Choose") { teams(Pursuit.EXPLORE) } // copy-ok: game
        if (digest.finds > 0) FactRow(if (digest.finds == 1) "1 Pokémon found" else "${digest.finds} Pokémon found", world.finds.take(3).joinToString { it.name }, action = "Meet") { go(WorldSection.BAG) }
        if (digest.jobsReady > 0) FactRow(if (digest.jobsReady == 1) "A job is done" else "${digest.jobsReady} jobs are done", "Ready to report", action = "Collect") { model.worldExploreGuild = true; go(WorldSection.EXPLORE) }
    }

    app.pokeplan.ui.theme.LeadBox {
        SectionLabel("Today")
        world.raid?.let { run ->
            val layer = app.pokeplan.world.WorldLayer.entries.firstOrNull { it.id == run.layer }
            if (layer != null) FactRow("Raid, ${layer.label}", "${run.teams.size} ${if (run.teams.size == 1) "team" else "teams"} fighting", chevron = true) {
                model.worldRaidLayer = layer.id
                go(WorldSection.RAID)
            }
        }
        digest.pursuits.filter { it.lock == null }.forEach { line ->
            val free = freeTeams(line.job)
            val send = {
                model.worldPursuit = line.job
                go(if (line.job == Pursuit.EXPLORE) WorldSection.EXPLORE else WorldSection.TEAMS)
                model.worldExploreGuild = false
            }
            val summary = "${line.job.label}, ${line.out} out"
            when {
                line.out > 0 && free > 0 -> FactRow(summary, "$free free, ${line.rank}", action = "Send", open = { teams(line.job) }, onClick = send)
                line.out > 0 -> FactRow(summary, chevron = true) { teams(line.job) }
                free > 0 -> FactRow("${line.job.label} team", "Free, ${line.rank}", chevron = true, onClick = send)
            }
        }
        digest.nextStep?.let { step ->
            val id = step.dungeonId
            FactRow(step.title, step.reason, action = if (id != null) "Send" else null, chevron = step.region) {
                if (id != null) { model.worldPursuit = Pursuit.EXPLORE; model.openSend(id, null) }
                else if (step.region) { model.worldExploreGuild = false; go(WorldSection.EXPLORE) }
            }
        }
        RankLine(model)
    }
    val sendable = digest.pursuits.firstOrNull { it.lock == null && freeTeams(it.job) > 0 }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton("Open map", { model.worldExploreGuild = false; go(WorldSection.EXPLORE) }, Modifier.weight(1f), Pixel.InkSoft)
        if (sendable != null) PixelButton("Send team", {
            model.worldPursuit = sendable.job
            model.worldExploreGuild = false
            val place = digest.nextStep?.dungeonId
            when {
                sendable.job != Pursuit.EXPLORE -> go(WorldSection.TEAMS)
                place != null -> model.openSend(place, null)
                else -> go(WorldSection.EXPLORE)
            }
        }, Modifier.weight(1f), Module.WORLD.look.accent, main = true)
    }
}

@Composable
private fun RankLine(model: AppModel) {
    val world = model.data.world
    val rank = world.rank
    val next = rank.next()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
        ItemIcon(rank.badge, size = Sizes.IconL, description = "${rank.label} rank badge")
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(if (next != null) "${rank.label} rank, ${world.xp} of ${next.points} to ${next.label}" else "${rank.label} rank, the top", style = MaterialTheme.typography.bodyMedium)
            if (next != null) PixelBar(((world.xp - rank.points).toFloat() / (next.points - rank.points)).coerceIn(0f, 1f), Modifier.fillMaxWidth(), Module.WORLD.look.accent, label = "${world.xp} of ${next.points} to ${next.label}")
        }
        ItemIcon(app.pokeplan.world.PmdArt.POKE_COIN, size = Sizes.IconS, description = "Poké")
        Text("${model.data.player.coins}", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun Heading(text: String) {
    PixelTitle(text, Modifier.semantics { heading() })
}

internal fun AppModel.openSend(dungeonId: String, from: WorldSection?) {
    worldSendPlace = dungeonId
    worldSendFrom = from
    worldSection = WorldSection.SEND
}
