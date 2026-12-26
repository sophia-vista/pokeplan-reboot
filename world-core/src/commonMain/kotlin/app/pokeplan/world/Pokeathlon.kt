package app.pokeplan.world

import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random
import kotlinx.serialization.Serializable

enum class Course(val label: String, val event: String, val stat: String, val help: String) {
    SPEED("Speed", "Hurdle Dash", "Speed", "Tap Jump just before each hurdle. A trip costs time."),
    POWER("Power", "Block Smash", "Attack", "Tap fast to break blocks. Swap in a teammate when one tires."),
    SKILL("Skill", "Snow Throw", "Sp. Atk", "Tap a target to throw. The middle counts most."),
    STAMINA("Stamina", "Relay Run", "HP", "Swap before a runner tires."),
    JUMP("Jump", "Lamp Jump", "Sp. Def", "Tap as soon as the lamp lights.");

    fun base(p: OwnedPokemon): Int = p.form.stats.let {
        when (this) {
            SPEED -> it.speed
            POWER -> it.attack
            SKILL -> it.spAttack
            STAMINA -> it.hp
            JUMP -> it.spDefense
        }
    }
}

enum class AthlonEvent(val label: String) {
    HURDLE_DASH("Hurdle Dash"),
    PENNANT_CAPTURE("Pennant Capture"),
    RELAY_RUN("Relay Run"),
    BLOCK_SMASH("Block Smash"),
    CIRCLE_PUSH("Circle Push"),
    GOAL_ROLL("Goal Roll"),
    SNOW_THROW("Snow Throw"),
    RING_DROP("Ring Drop"),
    LAMP_JUMP("Lamp Jump"),
    DISC_CATCH("Disc Catch"),
}

@Serializable
data class AthlonHeat(val event: AthlonEvent, val scores: List<Int>, val rivals: List<Int>) {
    val total: Int get() = scores.sum()
}

@Serializable
data class AthlonRun(
    val course: Course,
    val events: List<AthlonEvent>,
    val entrants: List<String>,
    val rivals: List<String>,
    val seed: Long,
    val fed: Set<String> = emptySet(),
    val energy: List<Double> = List(Pokeathlon.ENTRANTS) { 1.0 },
    val heats: List<AthlonHeat> = emptyList(),
) {
    val next: AthlonEvent? get() = events.getOrNull(heats.size)
}

@Serializable
data class AthlonProgress(
    val lastTeam: List<String> = emptyList(),
    val bestCourse: Map<Course, Int> = emptyMap(),
    val bestEvent: Map<AthlonEvent, Int> = emptyMap(),
)

data class AthlonRival(val name: String, val species: List<Int>, val strength: Map<Course, Int>)

data class AthlonFinish(val result: CourseResult, val rivalNames: List<String>, val prize: Int, val record: Boolean)

data class CourseResult(val scores: List<Int>, val total: Int, val rivals: List<Int>, val medals: List<Int>) {
    val place: Int get() = 1 + rivals.count { it > total }
}

object Pokeathlon {
    const val ENTRANTS = 3
    const val ON_THEIR_OWN = 0.5
    const val MAX_STARS = 5
    val MEDALS = listOf("Bronze", "Silver", "Gold")
    val MARKS = listOf(200, 300, 380)
    val TEAM_MARKS = listOf(600, 900, 1_140)
    private val PRIZES = listOf(400, 800, 1_600)
    const val RIVALS = 3
    const val REST = 0.25
    private const val SWING = 40

    private fun rival(name: String, speed: Int, power: Int, skill: Int, stamina: Int, jump: Int, vararg species: Int) = AthlonRival(
        name, species.toList(),
        mapOf(Course.SPEED to speed, Course.POWER to power, Course.SKILL to skill, Course.STAMINA to stamina, Course.JUMP to jump),
    )

    val rivals: List<AthlonRival> = listOf(
        rival("Team Persian", 860, 640, 760, 580, 720, 53, 301, 432),
        rival("Team Pidgeot", 780, 600, 660, 700, 880, 18, 22, 398),
        rival("Team Azumarill", 560, 870, 620, 800, 640, 184, 62, 297),
        rival("Team Ledian", 660, 560, 850, 620, 780, 166, 168, 269),
        rival("Team Furret", 740, 700, 720, 720, 700, 162, 264, 400),
        rival("Team Raticate", 700, 780, 560, 860, 580, 20, 262, 435),
    )

    fun rivalNames(seed: Long): List<String> = rivals.map { it.name }.shuffled(Random(seed)).take(RIVALS)

    private val standIns: Map<Course, List<AthlonEvent>> = mapOf(
        Course.SPEED to listOf(AthlonEvent.HURDLE_DASH, AthlonEvent.LAMP_JUMP, AthlonEvent.RELAY_RUN),
        Course.POWER to listOf(AthlonEvent.BLOCK_SMASH, AthlonEvent.RELAY_RUN, AthlonEvent.HURDLE_DASH),
        Course.SKILL to listOf(AthlonEvent.SNOW_THROW, AthlonEvent.LAMP_JUMP, AthlonEvent.HURDLE_DASH),
        Course.STAMINA to listOf(AthlonEvent.SNOW_THROW, AthlonEvent.RELAY_RUN, AthlonEvent.BLOCK_SMASH),
        Course.JUMP to listOf(AthlonEvent.LAMP_JUMP, AthlonEvent.SNOW_THROW, AthlonEvent.HURDLE_DASH),
    )

    val fullLineups: Map<Course, List<AthlonEvent>> = mapOf(
        Course.SPEED to listOf(AthlonEvent.HURDLE_DASH, AthlonEvent.PENNANT_CAPTURE, AthlonEvent.RELAY_RUN),
        Course.POWER to listOf(AthlonEvent.BLOCK_SMASH, AthlonEvent.CIRCLE_PUSH, AthlonEvent.GOAL_ROLL),
        Course.SKILL to listOf(AthlonEvent.SNOW_THROW, AthlonEvent.GOAL_ROLL, AthlonEvent.PENNANT_CAPTURE),
        Course.STAMINA to listOf(AthlonEvent.RING_DROP, AthlonEvent.RELAY_RUN, AthlonEvent.BLOCK_SMASH),
        Course.JUMP to listOf(AthlonEvent.LAMP_JUMP, AthlonEvent.DISC_CATCH, AthlonEvent.HURDLE_DASH),
    )

    private val first = setOf(AthlonEvent.HURDLE_DASH, AthlonEvent.RELAY_RUN, AthlonEvent.BLOCK_SMASH, AthlonEvent.SNOW_THROW, AthlonEvent.LAMP_JUMP)

    fun lineup(course: Course, opened: Set<AthlonEvent> = emptySet()): List<AthlonEvent> =
        fullLineups.getValue(course).mapIndexed { i, event -> if (event in first || event in opened) event else standIns.getValue(course)[i] }

    fun suggest(course: Course, roster: List<OwnedPokemon>): List<OwnedPokemon> =
        roster.sortedWith(compareByDescending<OwnedPokemon> { stars(course, it) }.thenByDescending { it.level }.thenByDescending { course.base(it) }).take(ENTRANTS)

    fun team(run: AthlonRun, roster: List<OwnedPokemon>): List<OwnedPokemon>? =
        run.entrants.mapNotNull { id -> roster.firstOrNull { it.id == id } }.takeIf { it.size == ENTRANTS }

    fun start(data: WorldData, roster: List<OwnedPokemon>, course: Course, entrants: List<String>, seed: Long, fed: Set<String> = emptySet()): WorldData? {
        val ids = entrants.distinct()
        if (data.athlon != null || ids.size != ENTRANTS || ids.any { id -> roster.none { it.id == id } }) return null
        val run = AthlonRun(course, lineup(course), ids, rivalNames(seed * 31 + course.ordinal), seed, fed)
        return data.copy(athlon = run, athlonProgress = data.athlonProgress.copy(lastTeam = ids))
    }

    fun leave(data: WorldData): WorldData = data.copy(athlon = null)

    private fun rivalHeat(run: AthlonRun): List<Int> {
        val random = Random(run.seed * 17 + run.heats.size)
        return run.rivals.map { name -> rivals.first { it.name == name }.strength.getValue(run.course) + random.nextInt(-SWING, SWING + 1) }
    }

    fun heat(data: WorldData, roster: List<OwnedPokemon>, performance: Double, energy: List<Double>? = null): Pair<WorldData, AthlonFinish?> {
        val run = data.athlon ?: return data to null
        val event = run.next ?: return leave(data) to null
        val team = team(run, roster) ?: return leave(data) to null
        val played = AthlonHeat(event, team.map { score(run.course, it, performance, it.id in run.fed) }, rivalHeat(run))
        val left = energy?.takeIf { it.size == ENTRANTS } ?: run.energy
        val after = run.copy(heats = run.heats + played, energy = left.map { (it + REST).coerceIn(0.0, 1.0) })
        val best = data.athlonProgress.bestEvent
        val progress = data.athlonProgress.copy(bestEvent = best + (event to maxOf(played.total, best[event] ?: 0)))
        val next = data.copy(athlon = after, athlonProgress = progress)
        return if (after.next != null) next to null else finish(next, after, team)
    }

    private fun finish(data: WorldData, run: AthlonRun, team: List<OwnedPokemon>): Pair<WorldData, AthlonFinish> {
        val scores = List(ENTRANTS) { i -> run.heats.sumOf { it.scores[i] } / run.heats.size }
        val total = run.heats.sumOf { it.total } / run.heats.size
        val others = List(run.rivals.size) { i -> run.heats.sumOf { it.rivals[i] } / run.heats.size }
        val result = CourseResult(scores, total, others, scores.map { s -> MARKS.count { s >= it } })
        val prize = prize(data, run.course, total)
        val old = data.athlonProgress.bestCourse[run.course] ?: 0
        val paid = awarded(data, run.course, team, result)
        val next = paid.copy(athlon = null, athlonProgress = paid.athlonProgress.copy(bestCourse = paid.athlonProgress.bestCourse + (run.course to maxOf(old, total))))
        return next to AthlonFinish(result, run.rivals, prize, total > old)
    }

    fun stars(course: Course, p: OwnedPokemon, fed: Boolean = false): Int = (course.base(p) / 30 + if (fed) 1 else 0).coerceIn(1, MAX_STARS)

    fun score(course: Course, p: OwnedPokemon, performance: Double, fed: Boolean = false): Int =
        ((stars(course, p, fed) * 50 + p.level / 2) * (0.5 + performance.coerceIn(0.0, 1.0))).toInt()

    fun run(course: Course, team: List<OwnedPokemon>, performance: Double, seed: Long, fed: Set<String> = emptySet()): CourseResult {
        val scores = team.map { score(course, it, performance, it.id in fed) }
        val random = Random(seed * 17 + course.ordinal)
        val rivals = List(3) { 450 + random.nextInt(500) }
        return CourseResult(scores, scores.sum(), rivals, scores.map { s -> MARKS.count { s >= it } })
    }

    fun best(data: WorldData, course: Course): Int = data.courseMedals[course.name] ?: 0

    private fun reached(total: Int): Int = TEAM_MARKS.count { total >= it }

    fun prize(data: WorldData, course: Course, total: Int): Int = (best(data, course) until reached(total)).sumOf { PRIZES[it] }

    fun awarded(data: WorldData, course: Course, team: List<OwnedPokemon>, result: CourseResult): WorldData {
        var out = data
        team.forEachIndexed { i, p -> out = out.honour(listOf(p.id)) { it.copy(medals = it.medals + (course.name to maxOf(result.medals[i], it.medals[course.name] ?: 0))) } }
        val level = reached(result.total)
        return out.copy(
            courseMedals = if (level > best(data, course)) data.courseMedals + (course.name to level) else data.courseMedals,
            pokeEarned = data.pokeEarned + prize(data, course, result.total),
        )
    }
}
