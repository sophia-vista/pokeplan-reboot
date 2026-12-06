package app.pokeplan.app.world

import app.pokeplan.app.AppData
import app.pokeplan.world.NextStep
import app.pokeplan.world.WorldGuide
import app.pokeplan.world.WorldLayer

/**
 * The one overview the WORLD menu shows: what is happening now, each fact once. The menu draws it, the section rows
 * keep only their own local detail, and nothing here repeats a count that another row already states.
 */
data class WorldDigest(
    /** Teams out right now on any pursuit (Exploring, Gathering, Battling), with the floor or fight they are on. */
    val out: List<TeamAway>,
    /** One line per pursuit: its rank, what unlocks it while it is locked, and how many of its teams are out or ready (WORLD 3.9). */
    val pursuits: List<PursuitLine> = emptyList(),
    /** Jobs finished and waiting to be reported (only when the board is open). */
    val jobsReady: Int,
    /** Finds waiting to be met; they stay until the player decides. */
    val finds: Int,
    /** Expeditions waiting on a floor event choice. */
    val choices: Int,
    /** Teams with members resting at camp, able to go out. */
    val ready: Int,
    val slots: Int,
    /** The next place worth exploring; only offered when there is nothing else waiting to be done first. */
    val nextStep: NextStep?,
    /** A save that has not sent a team or cleared a dungeon yet: the menu may point at the first adventure. */
    val fresh: Boolean,
) {
    val idle: Boolean get() = out.none { it.job == app.pokeplan.world.Pursuit.EXPLORE } && jobsReady == 0 && finds == 0 && choices == 0
    /** Whether anything on the menu needs the player: used for the block's title. */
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
    /** Where the team is, in the words of its pursuit: a floor, or a fight on a ladder. */
    val progress: String get() = "${if (job == app.pokeplan.world.Pursuit.BATTLE) "fight" else "floor"} $floor of $floors"
}

data class PursuitLine(val job: app.pokeplan.world.Pursuit, val rank: String, val lock: String?, val out: Int, val ready: Int)
