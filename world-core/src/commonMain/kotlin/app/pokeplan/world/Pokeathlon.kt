package app.pokeplan.world

import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.ApricornBall
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random
import kotlinx.serialization.Serializable

enum class Course(val label: String, val stat: String) {
    SPEED("Speed", "Speed"),
    POWER("Power", "Attack"),
    SKILL("Skill", "Sp. Atk"),
    STAMINA("Stamina", "HP"),
    JUMP("Jump", "Sp. Def");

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

enum class AthlonEvent(val label: String, val help: String = "") {
    HURDLE_DASH("Hurdle Dash", "Jump just before each hurdle. Sprint to reach more of them, at the cost of energy."),
    PENNANT_CAPTURE("Pennant Capture", "Tap to run. Bring flags home; three at once score extra."),
    RELAY_RUN("Relay Run", "Pass inside the marked stretch for a burst. Tap a face to choose who runs next."),
    BLOCK_SMASH("Block Smash", "A steady beat builds the multiplier. Gold blocks count double."),
    CIRCLE_PUSH("Circle Push", "Push fast to hold the circle. Let poor circles go."),
    GOAL_ROLL("Goal Roll", "Tap a goal the keeper is away from. Gold counts three."),
    SNOW_THROW("Snow Throw", "Tap a rival to throw. Step aside when a snowball is coming your way."),
    RING_DROP("Ring Drop", "Tap a rival near the edge to tackle them in."),
    LAMP_JUMP("Lamp Jump", "Hold to crouch, let go to jump. Hold longer to reach higher lamps. Two at once score more."),
    DISC_CATCH("Disc Catch", "Tap to move under discs. Lower rows score more."),
}

@Serializable
enum class AthlonWeather(val label: String, val note: String, val rest: Double) {
    CLEAR("Clear skies", "", 0.25),
    HEAT("Heat wave", "Teams rest less.", 0.1),
    BREEZE("Cool breeze", "Teams rest more.", 0.4),
    CROWD("Cheering crowd", "scores a tenth more.", 0.25),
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
    val weather: AthlonWeather = AthlonWeather.CLEAR,
    val favoured: PokemonType? = null,
    val champion: Boolean = false,
) {
    val next: AthlonEvent? get() = events.getOrNull(heats.size)
}

@Serializable
data class AthlonProgress(
    val lastTeam: List<String> = emptyList(),
    val bestCourse: Map<Course, Int> = emptyMap(),
    val bestEvent: Map<AthlonEvent, Int> = emptyMap(),
    val juice: Map<String, Int> = emptyMap(),
    val medalSpecies: Set<Int> = emptySet(),
    val bookPaid: Int = 0,
    val champion: Boolean = false,
)

data class AthlonRival(val name: String, val species: List<Int>, val strength: Map<Course, Int>)

data class AthlonFinish(val result: CourseResult, val rivalNames: List<String>, val prize: Int, val record: Boolean, val book: Int = 0, val celebi: Boolean = false)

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
    const val JUICE_COST = 4
    const val JUICE_MOST = 2
    const val CHAMPION = "The Champion"
    const val CHAMPION_STRENGTH = 1_050
    val CHAMPION_EVENTS = listOf(AthlonEvent.RELAY_RUN, AthlonEvent.HURDLE_DASH, AthlonEvent.BLOCK_SMASH)
    val BOOK = listOf(10 to 300, 25 to 800, 50 to 2_000)
    val OPENS = listOf(
        AthlonEvent.PENNANT_CAPTURE to 1,
        AthlonEvent.GOAL_ROLL to 3,
        AthlonEvent.DISC_CATCH to 5,
        AthlonEvent.CIRCLE_PUSH to 7,
        AthlonEvent.RING_DROP to 9,
    )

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

    fun rivalsFor(course: Course, seed: Long): List<AthlonRival> = rivalNames(seed * 31 + course.ordinal).map { name -> rivals.first { it.name == name } }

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

    val ALL_MEDALS: Int get() = Course.entries.size * MEDALS.size

    fun medals(data: WorldData): Int = data.courseMedals.values.sum()

    fun opened(data: WorldData): Set<AthlonEvent> = OPENS.filter { medals(data) >= it.second }.map { it.first }.toSet()

    fun playable(data: WorldData): List<AthlonEvent> = AthlonEvent.entries.filter { it in first || it in opened(data) }

    private fun juiceKey(course: Course, id: String) = "$id:${course.name}"

    fun juiced(data: WorldData, course: Course, id: String): Int = data.athlonProgress.juice[juiceKey(course, id)] ?: 0

    fun apricorns(data: WorldData): Int = ApricornBall.apricorns.sumOf { data.items[it] ?: 0 }

    fun juice(data: WorldData, course: Course, id: String): WorldData? {
        val had = juiced(data, course, id)
        if (had >= JUICE_MOST || apricorns(data) < JUICE_COST) return null
        var bag = data.items
        repeat(JUICE_COST) {
            val most = ApricornBall.apricorns.maxBy { bag[it] ?: 0 }
            bag = bag + (most to (bag[most] ?: 0) - 1)
        }
        return data.copy(items = bag, athlonProgress = data.athlonProgress.copy(juice = data.athlonProgress.juice + (juiceKey(course, id) to had + 1)))
    }

    fun forecast(seed: Long): Pair<AthlonWeather, PokemonType?> {
        val random = Random(seed * 13 + 5)
        val weather = AthlonWeather.entries[random.nextInt(AthlonWeather.entries.size)]
        return weather to if (weather == AthlonWeather.CROWD) PokemonType.entries[random.nextInt(PokemonType.entries.size)] else null
    }

    fun championOpen(data: WorldData): Boolean = Course.entries.all { best(data, it) == MEDALS.size }

    fun suggest(course: Course, roster: List<OwnedPokemon>, data: WorldData? = null): List<OwnedPokemon> =
        roster.sortedWith(compareByDescending<OwnedPokemon> { stars(course, it, juice = data?.let { d -> juiced(d, course, it.id) } ?: 0) }.thenByDescending { it.level }.thenByDescending { course.base(it) }).take(ENTRANTS)

    fun team(run: AthlonRun, roster: List<OwnedPokemon>): List<OwnedPokemon>? =
        run.entrants.mapNotNull { id -> roster.firstOrNull { it.id == id } }.takeIf { it.size == ENTRANTS }

    fun start(data: WorldData, roster: List<OwnedPokemon>, course: Course, entrants: List<String>, seed: Long, fed: Set<String> = emptySet()): WorldData? {
        val ids = entrants.distinct()
        if (data.athlon != null || ids.size != ENTRANTS || ids.any { id -> roster.none { it.id == id } }) return null
        val (weather, favoured) = forecast(seed)
        val run = AthlonRun(course, lineup(course, opened(data)), ids, rivalsFor(course, seed).map { it.name }, seed, fed, weather = weather, favoured = favoured)
        return data.copy(athlon = run, athlonProgress = data.athlonProgress.copy(lastTeam = ids))
    }

    fun startChampion(data: WorldData, roster: List<OwnedPokemon>, entrants: List<String>, seed: Long): WorldData? {
        val ids = entrants.distinct()
        if (!championOpen(data) || data.athlon != null || ids.size != ENTRANTS || ids.any { id -> roster.none { it.id == id } }) return null
        return data.copy(athlon = AthlonRun(Course.STAMINA, CHAMPION_EVENTS, ids, listOf(CHAMPION), seed, champion = true))
    }

    fun leave(data: WorldData): WorldData = data.copy(athlon = null)

    fun rivalHeat(run: AthlonRun): List<Int> {
        val random = Random(run.seed * 17 + run.heats.size)
        return run.rivals.map { name -> (rivals.firstOrNull { it.name == name }?.strength?.getValue(run.course) ?: CHAMPION_STRENGTH) + random.nextInt(-SWING, SWING + 1) }
    }

    fun heat(data: WorldData, roster: List<OwnedPokemon>, performance: Double, energy: List<Double>? = null): Pair<WorldData, AthlonFinish?> {
        val run = data.athlon ?: return data to null
        val event = run.next ?: return leave(data) to null
        val team = team(run, roster) ?: return leave(data) to null
        val played = AthlonHeat(event, team.map { entrantScore(data, run, it, performance) }, rivalHeat(run))
        val left = energy?.takeIf { it.size == ENTRANTS } ?: run.energy
        val after = run.copy(heats = run.heats + played, energy = left.map { (it + run.weather.rest).coerceIn(0.0, 1.0) })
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
        if (run.champion) {
            val celebi = result.place == 1 && !data.athlonProgress.champion
            val won = data.copy(athlon = null, athlonProgress = data.athlonProgress.copy(champion = data.athlonProgress.champion || result.place == 1))
            return won to AthlonFinish(result.copy(medals = List(ENTRANTS) { 0 }), run.rivals, 0, false, celebi = celebi)
        }
        val prize = prize(data, run.course, total)
        val old = data.athlonProgress.bestCourse[run.course] ?: 0
        val paid = awarded(data, run.course, team, result)
        val species = paid.athlonProgress.medalSpecies + team.filterIndexed { i, _ -> result.medals[i] > 0 }.map { it.speciesId }
        val reached = BOOK.count { species.size >= it.first }
        val book = (paid.athlonProgress.bookPaid until reached).sumOf { BOOK[it].second }
        val progress = paid.athlonProgress.copy(bestCourse = paid.athlonProgress.bestCourse + (run.course to maxOf(old, total)), medalSpecies = species, bookPaid = maxOf(reached, paid.athlonProgress.bookPaid))
        val next = paid.copy(athlon = null, athlonProgress = progress, pokeEarned = paid.pokeEarned + book)
        return next to AthlonFinish(result, run.rivals, prize, total > old, book)
    }

    fun stars(course: Course, p: OwnedPokemon, fed: Boolean = false, juice: Int = 0): Int = (course.base(p) / 30 + juice + if (fed) 1 else 0).coerceIn(1, MAX_STARS)

    fun score(course: Course, p: OwnedPokemon, performance: Double, fed: Boolean = false, juice: Int = 0): Int =
        ((stars(course, p, fed, juice) * 50 + p.level / 2) * (0.5 + performance.coerceIn(0.0, 1.0))).toInt()

    fun entrantScore(data: WorldData, run: AthlonRun, p: OwnedPokemon, performance: Double): Int {
        val base = score(run.course, p, performance, p.id in run.fed, juiced(data, run.course, p.id))
        return if (run.favoured != null && run.favoured in p.form.types) base + base / 10 else base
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
