package app.pokeplan.app.world

import app.pokeplan.app.AppData
import app.pokeplan.world.NextStep
import app.pokeplan.world.WorldGuide
import app.pokeplan.world.WorldLayer

data class WorldDigest(
    val out: List<TeamAway>,
    val pursuits: List<PursuitLine> = emptyList(),
    val jobsReady: Int,
    val finds: Int,
    val choices: Int,
    val ready: Int,
    val slots: Int,
    val nextStep: NextStep?,
    val fresh: Boolean,
) {
    val idle: Boolean get() = out.none { it.job == app.pokeplan.world.Pursuit.EXPLORE } && jobsReady == 0 && finds == 0 && choices == 0
    val needsYou: Boolean get() = jobsReady > 0 || finds > 0 || choices > 0

    companion object {
    fun of(data: AppData, layer: WorldLayer = WorldLayer.RESCUE): WorldDigest {
        val world = data.world
        val out = world.teams.mapNotNull { team ->
            val trip = team.expedition ?: return@mapNotNull null
            val place = app.pokeplan.world.Pursuits.place(world, trip.dungeonId) ?: return@mapNotNull null
            val at = app.pokeplan.world.Pursuits.position(world, trip)?.first ?: 0
            TeamAway(team.id, team.title, place.id, (at + 1).coerceAtMost(place.floors), place.floors, trip.job, place.name)
        }
        val pursuits = app.pokeplan.world.Pursuit.entries.map { job ->
            val xp = if (job == app.pokeplan.world.Pursuit.GATHER) world.gatherXp else world.battleXp
            val slots = world.slots(job)
            PursuitLine(
                job,
                if (job == app.pokeplan.world.Pursuit.EXPLORE) "${world.rank.label} rank" else "Rank ${app.pokeplan.world.PursuitRank.level(xp)} of ${app.pokeplan.world.PursuitRank.MAX}",
                when (job) {
                    app.pokeplan.world.Pursuit.EXPLORE -> null
                    app.pokeplan.world.Pursuit.GATHER -> app.pokeplan.world.Pursuits.gatherLockReason(world)
                    app.pokeplan.world.Pursuit.BATTLE -> app.pokeplan.world.Pursuits.battleLockReason(world)
                },
                slots.count { it.expedition != null }, slots.count { it.expedition == null && it.members.isNotEmpty() },
            )
        }
        val ready = world.slots().count { it.expedition == null && it.members.isNotEmpty() }
        val jobs = if (app.pokeplan.world.Missions.boardOpen(world)) world.missions.count { it.done } else 0
        val finds = world.finds.size
        val choices = world.choices.count { it.choice != null }
        val idle = finds == 0 && jobs == 0 && choices == 0 && ready > 0
        return WorldDigest(
            out = out,
            pursuits = pursuits,
            jobsReady = jobs,
            finds = finds,
            choices = choices,
            ready = ready,
            slots = world.teamSlots,
            nextStep = if (idle) WorldGuide.nextStep(world, layer) else null,
            fresh = out.isEmpty() && ready == 0 && world.clears.isEmpty() && world.missions.isEmpty() && finds == 0,
        )
    }
    }
}

data class TeamAway(
    val id: Int, val title: String, val dungeonId: String, val floor: Int, val floors: Int,
    val job: app.pokeplan.world.Pursuit = app.pokeplan.world.Pursuit.EXPLORE, val placeName: String = "",
) {
    val progress: String get() = "${if (job == app.pokeplan.world.Pursuit.BATTLE) "fight" else "floor"} $floor of $floors"
}

data class PursuitLine(val job: app.pokeplan.world.Pursuit, val rank: String, val lock: String?, val out: Int, val ready: Int)
