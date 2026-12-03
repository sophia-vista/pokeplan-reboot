package app.pokeplan.ui.world

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.app.world.worldAssign
import app.pokeplan.app.world.worldRecall
import app.pokeplan.app.world.worldStartBattle
import app.pokeplan.app.world.worldStartGather
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.world.Battling
import app.pokeplan.world.Gathering
import app.pokeplan.world.Ladders
import app.pokeplan.world.Pursuit
import app.pokeplan.world.PursuitRank
import app.pokeplan.world.Pursuits
import app.pokeplan.world.WorldData
import app.pokeplan.world.WorldTeam

private fun rankLine(label: String, xp: Int): String {
    val next = PursuitRank.nextAt(xp)
    return "$label Rank ${PursuitRank.level(xp)} of ${PursuitRank.MAX}, $xp XP" + (next?.let { ", next at $it" } ?: ", the top")
}

/** WORLD 3.9.1: send a ready team to gather at a site it has cleared. */
@Composable
internal fun WorldGatherView(model: AppModel) {
    val world = model.data.world
    PursuitCard(model, Pursuit.GATHER, "Gathering", rankLine("Gathering", world.gatherXp), Pursuits.gatherLockReason(world),
        targets = Gathering.sites(world).map { Triple(it.id, it.name, "${it.region.label}, ${Gathering.table(it, PursuitRank.level(world.gatherXp)).size} kinds of item") },
        empty = "Clear a dungeon on the Explore pill first. A place you have cleared becomes a gathering site.",
        activeText = { trip -> "Gathering at ${app.pokeplan.world.Dungeons.byId(trip.dungeonId)?.name.orEmpty()}: ${trip.floorsClimbed} hauls so far" },
        preview = { _, _ -> null },
        start = { team, id -> model.store.worldStartGather(team, id) },
    )
}

/** WORLD 3.9.2: send a ready team up a trainer ladder; fights settle on their own and a loss only brings the team home. */
@Composable
internal fun WorldBattleView(model: AppModel) {
    val world = model.data.world
    val roster = model.data.player.pokemon
    PursuitCard(model, Pursuit.BATTLE, "Battling", rankLine("Battle", world.battleXp), Pursuits.battleLockReason(world),
        targets = Ladders.all.filter { !Battling.done(world, it) }.map { l ->
            val t = Battling.next(world, l)
            Triple(l.id, l.name, "next: ${t?.name}, ${world.ladderWins[l.id] ?: 0} of ${l.trainers.size} beaten")
        },
        empty = "Every trainer on every ladder is beaten. More ladders are planned.",
        activeText = { trip -> "Battling the ${Ladders.byId(trip.dungeonId)?.name.orEmpty()}: ${Battling.next(world, Ladders.byId(trip.dungeonId) ?: Ladders.kanto)?.let { "next ${it.name}" } ?: "done"}" },
        preview = { team, id ->
            val trainer = Ladders.byId(id)?.let { Battling.next(world, it) } ?: return@PursuitCard null
            val members = world.team(team)?.members.orEmpty().mapNotNull { m -> roster.firstOrNull { it.id == m } }
            val power = Pursuits.power(members, trainer.favoured)
            "${trainer.name}: your team ${power.toInt()} against ${trainer.strength.toInt()}. " + if (Battling.win(power, trainer)) "Looks winnable." else "Not strong enough yet; a loss just brings the team home."
        },
        start = { team, id -> model.store.worldStartBattle(team, id) },
    )
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun PursuitCard(
    model: AppModel, pursuit: Pursuit, title: String, rank: String, lock: String?, targets: List<Triple<String, String, String>>, empty: String,
    activeText: (app.pokeplan.world.Expedition) -> String, preview: (Int, String) -> String?, start: (Int, String) -> Boolean,
) {
    val world: WorldData = model.data.world
    val roster = model.data.player.pokemon
    var target by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Int?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(rank, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                Text("${title} has its own teams: ${world.slotIds(pursuit).size} now, more at higher ranks.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                if (lock != null) Text("Locked. $lock.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
            }
        }
        if (lock != null) return@Column
        TextBox {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text("Where to", style = MaterialTheme.typography.titleSmall)
                if (targets.isEmpty()) Text(empty, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                targets.forEach { (id, name, detail) ->
                    Column(
                        Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Choose $name") { target = id }.padding(vertical = Spacing.XS)
                            .semantics(mergeDescendants = true) { contentDescription = "$name, $detail" + if (target == id) ", chosen" else "" },
                    ) {
                        Text(if (target == id) "▶ $name" else name, style = MaterialTheme.typography.bodyLarge)
                        Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                }
            }
        }
        world.slots(pursuit).forEach { t ->
            val trip = t.expedition
            val members = t.members.mapNotNull { id -> roster.firstOrNull { it.id == id } }
            TextBox {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(t.title, style = MaterialTheme.typography.titleSmall)
                    Text(if (members.isEmpty()) "No Pokémon yet" else members.joinToString(", ") { "${it.nickname} L${it.level}" }, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    if (trip != null) {
                        Text(activeText(trip), style = MaterialTheme.typography.bodyMedium)
                        PixelButton("Recall", { model.store.worldRecall(t.id) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    } else {
                        val open = editing == t.id
                        PixelButton(if (open) "Done picking" else if (members.isEmpty()) "Pick Pokémon" else "Change Pokémon", { editing = if (open) null else t.id }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                        if (open) {
                            val others = world.teams.filter { it.id != t.id }.flatMap { it.members }.toSet()
                            val free = roster.filter { it.id !in others }.sortedByDescending { it.level }
                            PixelButton("Pick my strongest ${WorldTeam.MAX_MEMBERS}", { model.store.worldAssign(t.id, free.take(WorldTeam.MAX_MEMBERS).map { it.id }) }, Modifier.fillMaxWidth(), compact = true)
                            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                                free.take(24).forEach { p ->
                                    val on = p.id in t.members
                                    app.pokeplan.ui.screens.TabButton("${p.nickname} L${p.level}", on, {
                                        val next = if (on) t.members - p.id else if (t.members.size < WorldTeam.MAX_MEMBERS) t.members + p.id else t.members
                                        model.store.worldAssign(t.id, next)
                                    })
                                }
                            }
                        }
                        val d = target ?: targets.firstOrNull()?.first
                        if (members.isNotEmpty() && d != null) {
                            preview(t.id, d)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                            PixelButton("Start", { if (start(t.id, d)) editing = null }, Modifier.fillMaxWidth(), compact = true)
                        }
                    }
                }
            }
        }
    }
}
