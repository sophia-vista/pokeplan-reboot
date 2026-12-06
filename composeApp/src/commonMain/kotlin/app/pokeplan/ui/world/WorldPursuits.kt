package app.pokeplan.ui.world

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.world.Battling
import app.pokeplan.world.DungeonDef
import app.pokeplan.world.Ladders
import app.pokeplan.world.Pursuit
import app.pokeplan.world.PursuitRank
import app.pokeplan.world.Pursuits
import app.pokeplan.world.WorldData

/**
 * WORLD 3.9: Gathering and Battling are sent exactly like Exploring (the staged Place, Team, Start flow in the Expeditions place);
 * what is here is only what is specific to them: the rank card, the lock and the preview line.
 */
internal fun pursuitXp(job: Pursuit, world: WorldData): Int = if (job == Pursuit.GATHER) world.gatherXp else world.battleXp

internal fun pursuitLock(job: Pursuit, world: WorldData): String? = when (job) {
    Pursuit.EXPLORE -> null
    Pursuit.GATHER -> Pursuits.gatherLockReason(world)
    Pursuit.BATTLE -> Pursuits.battleLockReason(world)
}

internal fun pursuitRankLine(job: Pursuit, world: WorldData): String {
    val xp = pursuitXp(job, world)
    val next = PursuitRank.nextAt(xp)
    return "${if (job == Pursuit.GATHER) "Gathering" else "Battle"} Rank ${PursuitRank.level(xp)} of ${PursuitRank.MAX}, $xp XP" + (next?.let { ", next at $it" } ?: ", the top")
}

@Composable
internal fun PursuitRankCard(job: Pursuit, world: WorldData) {
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(job.label, style = MaterialTheme.typography.titleSmall)
            Text(pursuitLock(job, world) ?: pursuitRankLine(job, world), style = MaterialTheme.typography.bodyMedium)
            val slots = Pursuits.teamSlots(pursuitXp(job, world))
            if (pursuitLock(job, world) == null) Text("$slots ${if (slots == 1) "team" else "teams"} of up to 4 at this rank.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text(
                if (job == Pursuit.GATHER) "A team works a place you have cleared: one haul of berries and stones a floor, a bigger one on the top floor. It never fails."
                else "A team fights a ladder of trainers, one a floor. A loss only brings the team home safely.",
                style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
            )
        }
    }
}

/** One line before sending: the next trainer against the team, or what a haul is. Null for Exploring (which has its own outcome text). */
internal fun pursuitPreview(job: Pursuit, world: WorldData, place: DungeonDef, members: List<OwnedPokemon>, roster: List<OwnedPokemon> = members): String? = when (job) {
    Pursuit.EXPLORE -> null
    Pursuit.GATHER -> "A haul every ${WorldSimFloor.minutes(world, place, members, roster)} min, ${app.pokeplan.world.Gathering.haulSize(PursuitRank.level(world.gatherXp))} items, one more on the top floor."
    Pursuit.BATTLE -> Ladders.byId(place.id)?.let { Battling.next(world, it) }?.let { trainer ->
        val power = Pursuits.power(members, trainer.favoured)
        "${trainer.name}: your team ${power.toInt()} against ${trainer.strength.toInt()}. " + if (Battling.win(power, trainer)) "Looks winnable." else "Not strong enough yet; a loss just brings the team home."
    }
}

private object WorldSimFloor {
    fun minutes(world: WorldData, place: DungeonDef, members: List<OwnedPokemon>, roster: List<OwnedPokemon>): Long =
        app.pokeplan.world.WorldSim.floorMillis(place, app.pokeplan.world.WorldSim.power(members, place), world.guardianDone, world.legendFaster(place, roster)) / 60_000
}
