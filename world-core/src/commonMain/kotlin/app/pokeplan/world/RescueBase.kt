package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.PokemonType
import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.random.Random

@Serializable
enum class RescueJob { GATHER, BATTLE }

@Serializable
data class RescueHelper(val level: Int = 1, val job: RescueJob = RescueJob.GATHER)

enum class RescueSkill(val title: String, val does: String, val most: Int) {
    GREEN_THUMB("Green Thumb", "Gathering is 50% faster", 5),
    LONG_NAP("Long Nap", "Earns for 4 more hours while away", 4),
    NIGHT_WATCH("Night Watch", "Earns 10% more while away", 5),
    STRONG_TEAM("Strong Team", "Battling is 50% stronger", 5),
    HEAVY_TAP("Heavy Tap", "Taps are twice as strong", 3),
    AUTO_TAP("Auto Tap", "Taps twice a second by itself", 3),
}

@Serializable
data class RescueScout(val area: Int, val until: Long)

enum class RescueChallenge(val title: String, val does: String) {
    NO_TAP("Hands Off", "Taps do nothing"),
    SOLO("Lone Ranger", "One helper, six times stronger"),
    HUNGRY("Lean Season", "Gathering is halved"),
}

enum class RescueIq(val title: String, val iq: Int) {
    HARD_WORKER("Hard Worker", 3),
    DUNGEON_SENSE("Dungeon Sense", 6),
    LEADER("Leader", 10),
}

enum class RescueBuy(val label: String) { ONE("x1"), TEN("x10"), NEXT("Next"), MAX("Max") }

class RescueMilestone(val title: String, val reached: (RescueState) -> Boolean)

@Serializable
data class RescueState(
    val apples: Double = 0.0,
    val stones: Double = 0.0,
    val helpers: List<RescueHelper> = emptyList(),
    val stage: Int = 0,
    val floor: Int = 1,
    val damage: Double = 0.0,
    val lastAt: Long = 0,
    val points: Int = 0,
    val teams: Int = 0,
    val skills: Map<RescueSkill, Int> = emptyMap(),
    val recruited: Set<Int> = emptySet(),
    val lineup: Map<Int, Int> = emptyMap(),
    val arrivals: List<Int> = emptyList(),
    val rolls: Int = 0,
    val draws: Long = 0,
    val seed: Long = 0,
    val gummis: Int = 0,
    val iq: Map<Int, Int> = emptyMap(),
    val scout: RescueScout? = null,
    val areas: Int = 0,
    val challenge: RescueChallenge? = null,
    val won: Set<RescueChallenge> = emptySet(),
    val stars: Int = 0,
    val best: Int = 1,
    val forms: Map<Int, Int> = emptyMap(),
)

object RescueBase {
    data class Kind(val species: Int, val hire: Double, val rate: Double)

    val roster = listOf(
        Kind(25, 10.0, 0.6), Kind(1, 120.0, 3.0), Kind(4, 1_200.0, 14.0),
        Kind(7, 12_000.0, 70.0), Kind(133, 120_000.0, 340.0), Kind(66, 1_200_000.0, 1_700.0),
    )
    val starters = listOf(
        1, 4, 7, 152, 155, 158, 252, 255, 258, 387, 390, 393, 495, 498, 501, 650, 653, 656,
        722, 725, 728, 810, 813, 816, 906, 909, 912,
    )
    val partners = listOf(25, 133, 52, 54, 66, 104, 300, 231, 37, 403, 447)
    val recruits = starters + partners
    const val LUCK = 0.02
    const val ROLL_COST = 200.0
    const val ROLL_GROWTH = 1.5
    const val CHALLENGE_FLOOR = 30
    const val GUMMI_LUCK = 0.05
    const val BOSS_GUMMIS = 3
    const val EVOLVE_EVERY = 25
    const val EVOLVE_BONUS = 1.5
    const val FAVOURED_BONUS = 1.5
    const val SENSE_BONUS = 2.0
    const val AREA_BONUS = 0.03
    const val CHALLENGE_BONUS = 0.25
    const val STAR_BONUS = 0.5
    const val SOLO_BONUS = 6.0
    const val STAR_POINTS = 100
    const val MILESTONE_BONUS = 0.02
    const val SCOUT_COST = 500.0
    const val SCOUT_GROWTH = 1.35
    const val SCOUT_MINUTES = 5
    const val SCOUT_MOST = 60
    val areaNames = listOf(
        "SKY_BLUE_PLAINS", "WILD_PLAINS", "HEALING_FOREST", "BEAU_PLAINS",
        "ENERGETIC_FOREST", "SAFARI", "AGED_CHAMBER_AN", "AGED_CHAMBER_O_EXCLAIM",
        "ANCIENT_RELIC", "BOULDER_CAVE", "BOUNTIFUL_SEA", "CRATER",
        "CRYPTIC_CAVE", "DARKNESS_RIDGE", "DECREPIT_LAB", "DEEP_SEA_CURRENT",
        "DEEP_SEA_FLOOR", "DRAGON_CAVE", "ECHO_CAVE", "ENCLOSED_ISLAND",
        "FINAL_ISLAND", "FLYAWAY_FOREST", "FRIGID_CAVERN", "FURNACE_DESERT",
        "ICE_FLOE_BEACH", "JUNGLE", "LEGENDARY_ISLAND", "MAGNETIC_QUARRY",
        "MIST_RISE_FOREST", "MT_CLEFT", "MT_DEEPGREEN", "MT_DISCIPLINE",
        "MT_MOONVIEW", "MUSHROOM_FOREST", "MYSTIC_LAKE", "OVERGROWN_FOREST",
        "PEANUT_SWAMP", "POISON_SWAMP", "POWER_PLANT", "RAINBOW_PEAK",
        "RAVAGED_FIELD", "RUB_A_DUB_RIVER", "SACRED_FIELD", "SCORCHED_PLAINS",
        "SEAFLOOR_CAVE", "SECRETIVE_FOREST", "SERENE_SEA", "SHALLOW_BEACH",
        "SOUTHERN_ISLAND", "STRATOS_LOOKOUT", "TADPOLE_POND", "THUNDER_MEADOW",
        "TRANSFORM_FOREST", "TREASURE_SEA", "TURTLESHELL_POND", "VOLCANIC_PIT",
        "WATERFALL_LAKE",
    )
    val favoured = listOf(
        listOf(PokemonType.GRASS, PokemonType.NORMAL),
        listOf(PokemonType.WATER, PokemonType.ICE),
        listOf(PokemonType.FIRE, PokemonType.ROCK),
        listOf(PokemonType.ELECTRIC, PokemonType.PSYCHIC),
        listOf(PokemonType.FIGHTING, PokemonType.GROUND),
    )
    val milestones: List<RescueMilestone> = listOf(10, 20, 30, 50, 75, 100).map { floor -> RescueMilestone("Reach floor $floor") { maxOf(it.best, it.floor) > floor } } +
        listOf(10, 25, 57).map { n -> RescueMilestone("Open $n areas") { it.areas >= n } } +
        listOf(10, 38).map { n -> RescueMilestone("Recruit $n friends") { it.recruited.size >= n } } +
        listOf(1, 5).map { n -> RescueMilestone("Start $n new teams") { it.teams >= n } }
    const val BOSS_EVERY = 10
    const val STAGES = 3
    val stageCost = listOf(150.0, 700.0)
    const val LEVEL_GROWTH = 1.15
    const val DOUBLE_EVERY = 25
    const val FIGHT = 1.5
    const val FOE_HEALTH = 12.0
    const val FOE_GROWTH = 1.55
    const val BOSS_HEALTH = 8.0
    const val TAP_SHARE = 0.1
    const val AWAY_AFTER = 60_000L
    const val AWAY_MOST = 8L * 60 * 60 * 1000
    const val AWAY_RATE = 0.5
    const val RESTART_AFTER = 20
    const val POINT_FLOORS = 10.0
    const val POINT_BONUS = 0.2
    const val SKILL_BONUS = 0.5
    const val NAP_HOURS = 4
    const val WATCH_RATE = 0.1
    const val AUTO_TAPS = 2

    fun multiplier(stage: Int): Double = 1.5.pow(stage)
    fun multiplier(state: RescueState): Double = multiplier(state.stage) * (1 + state.points * POINT_BONUS) * (1 + state.areas * AREA_BONUS) *
        (1 + state.won.size * CHALLENGE_BONUS) * (1 + state.stars * STAR_BONUS) * (1 + milestones.count { it.reached(state) } * MILESTONE_BONUS)
    fun skill(state: RescueState, skill: RescueSkill): Int = state.skills[skill] ?: 0
    fun spent(state: RescueState): Int = state.skills.values.sumOf { it * (it + 1) / 2 }
    fun free(state: RescueState): Int = state.points - spent(state)
    fun skillCost(state: RescueState, skill: RescueSkill): Int? = skill(state, skill).let { if (it >= skill.most) null else it + 1 }

    fun learn(state: RescueState, skill: RescueSkill): RescueState {
        val cost = skillCost(state, skill) ?: return state
        return if (free(state) < cost) state else state.copy(skills = state.skills + (skill to skill(state, skill) + 1))
    }

    fun awayMost(state: RescueState): Long = AWAY_MOST + skill(state, RescueSkill.LONG_NAP) * NAP_HOURS * 60L * 60 * 1000
    fun awayRate(state: RescueState): Double = AWAY_RATE + skill(state, RescueSkill.NIGHT_WATCH) * WATCH_RATE

    fun output(index: Int, level: Int): Double = roster[index].rate * level * 2.0.pow(level / DOUBLE_EVERY)
    fun levelCost(index: Int, level: Int): Double = ceil(roster[index].hire * LEVEL_GROWTH.pow(level))
    fun hireCost(state: RescueState): Double? =
        if (state.challenge == RescueChallenge.NO_TAP && state.helpers.isEmpty()) 0.0 else if (state.challenge == RescueChallenge.SOLO && state.helpers.isNotEmpty()) null else roster.getOrNull(state.helpers.size)?.hire

    fun band(floor: Int): Int = (floor - 1) / BOSS_EVERY

    fun favouredNow(state: RescueState): List<PokemonType> = favoured[band(state.floor).mod(favoured.size)]

    private fun targets(species: Int): List<Int> = Dex.evolutionsFrom(species).map { it.to }.distinct()

    private fun path(species: Int, level: Int, picks: Map<Int, Int>): List<Int> {
        val seen = mutableListOf(species)
        repeat(level / EVOLVE_EVERY) {
            val open = targets(seen.last())
            seen += open.singleOrNull() ?: picks[seen.last()]?.takeIf { it in open } ?: return seen
        }
        return seen
    }

    fun evolved(species: Int, level: Int, picks: Map<Int, Int> = emptyMap()): Int = path(species, level, picks).last()

    private fun stages(state: RescueState, slot: Int, level: Int): Int = path(species(state, slot), level, state.forms).size - 1

    fun choices(state: RescueState, slot: Int): List<Int> {
        val level = state.helpers.getOrNull(slot)?.level ?: return emptyList()
        val line = path(species(state, slot), level, state.forms)
        return if (line.size - 1 < level / EVOLVE_EVERY) targets(line.last()).takeIf { it.size > 1 }.orEmpty() else emptyList()
    }

    fun evolve(state: RescueState, slot: Int, to: Int): RescueState {
        if (to !in choices(state, slot)) return state
        val from = look(state, slot)
        return state.copy(forms = state.forms + (from to to))
    }

    fun branched(state: RescueState, slot: Int): Int? =
        path(species(state, slot), state.helpers.getOrNull(slot)?.level ?: 1, state.forms).dropLast(1).lastOrNull { targets(it).size > 1 }

    fun unevolve(state: RescueState, slot: Int): RescueState = branched(state, slot)?.let { state.copy(forms = state.forms - it) } ?: state

    fun look(state: RescueState, slot: Int): Int = evolved(species(state, slot), state.helpers.getOrNull(slot)?.level ?: 1, state.forms)

    fun iq(state: RescueState, slot: Int): Int = state.iq[slot] ?: 0

    fun has(state: RescueState, slot: Int, skill: RescueIq): Boolean = iq(state, slot) >= skill.iq

    fun feed(state: RescueState, slot: Int): RescueState =
        if (state.gummis <= 0 || slot !in state.helpers.indices) state else state.copy(gummis = state.gummis - 1, iq = state.iq + (slot to iq(state, slot) + 1))

    private fun leaders(state: RescueState): Double = 1 + state.helpers.indices.count { has(state, it, RescueIq.LEADER) } * 0.05

    fun strength(state: RescueState, slot: Int, level: Int = state.helpers.getOrNull(slot)?.level ?: 1): Double {
        val helper = state.helpers.getOrNull(slot) ?: return 0.0
        var value = output(slot, level) * EVOLVE_BONUS.pow(stages(state, slot, level))
        if (has(state, slot, RescueIq.HARD_WORKER)) value *= 1.2
        if (helper.job == RescueJob.BATTLE && Dex.defaultForm(look(state, slot)).types.any { it in favouredNow(state) }) {
            value *= if (has(state, slot, RescueIq.DUNGEON_SENSE)) SENSE_BONUS else FAVOURED_BONUS
        }
        if (state.challenge == RescueChallenge.SOLO) value *= SOLO_BONUS
        return value * leaders(state)
    }

    private fun total(state: RescueState, job: RescueJob): Double =
        state.helpers.indices.filter { state.helpers[it].job == job }.sumOf { strength(state, it) } * multiplier(state)

    fun applesPerSecond(state: RescueState): Double = total(state, RescueJob.GATHER) * (1 + skill(state, RescueSkill.GREEN_THUMB) * SKILL_BONUS) *
        if (state.challenge == RescueChallenge.HUNGRY) 0.5 else 1.0
    fun damagePerSecond(state: RescueState): Double = total(state, RescueJob.BATTLE) * FIGHT * (1 + skill(state, RescueSkill.STRONG_TEAM) * SKILL_BONUS)
    fun applesPerTap(state: RescueState): Double =
        if (state.challenge == RescueChallenge.NO_TAP) 0.0 else max(1.0, applesPerSecond(state) * TAP_SHARE) * multiplier(state) * tapBoost(state)
    fun damagePerTap(state: RescueState): Double =
        if (state.challenge == RescueChallenge.NO_TAP) 0.0 else max(3.0, damagePerSecond(state) * TAP_SHARE) * multiplier(state) * tapBoost(state)
    private fun tapBoost(state: RescueState): Double = 2.0.pow(skill(state, RescueSkill.HEAVY_TAP))

    fun isBoss(floor: Int): Boolean = floor % BOSS_EVERY == 0
    fun health(floor: Int): Double = FOE_HEALTH * FOE_GROWTH.pow(floor - 1) * if (isBoss(floor)) BOSS_HEALTH else 1.0
    fun reward(floor: Int): Double = ceil(floor.toDouble().pow(1.2)) * if (isBoss(floor)) 10 else 1

    private fun chance(state: RescueState): Random = Random(state.seed * 31 + state.draws)

    private fun join(state: RescueState, species: Int): RescueState =
        state.copy(recruited = state.recruited + species, arrivals = state.arrivals + species)

    private fun climbed(state: RescueState, floorBeaten: Int): RescueState {
        val random = chance(state)
        val first = floorBeaten >= state.best
        var next = state.copy(draws = state.draws + 1, best = max(state.best, state.floor))
        if (first && isBoss(floorBeaten)) recruits.filter { it !in next.recruited }.takeIf { it.isNotEmpty() }?.let { next = join(next, it.random(random)) }
        if (first && random.nextDouble() < LUCK) next = join(next, recruits.random(random))
        val gummis = (if (isBoss(floorBeaten)) BOSS_GUMMIS else 0) + if (random.nextDouble() < GUMMI_LUCK) 1 else 0
        next = next.copy(gummis = next.gummis + gummis)
        val challenge = next.challenge
        return if (challenge != null && floorBeaten >= CHALLENGE_FLOOR) next.copy(challenge = null, won = next.won + challenge) else next
    }

    fun rollCost(state: RescueState): Double = ceil(ROLL_COST * (1 + state.stars * STAR_BONUS) * ROLL_GROWTH.pow(state.rolls))

    fun roll(state: RescueState): RescueState {
        val cost = rollCost(state)
        if (state.stones < cost) return state
        val paid = state.copy(stones = state.stones - cost, rolls = state.rolls + 1, draws = state.draws + 1)
        return join(paid, recruits.random(chance(state)))
    }

    fun species(state: RescueState, slot: Int): Int = state.lineup[slot] ?: roster[slot].species

    fun available(state: RescueState): List<Int> = (roster.map { it.species } + state.recruited).distinct()

    fun choose(state: RescueState, slot: Int, species: Int): RescueState {
        if (slot !in roster.indices || species !in available(state)) return state
        val places = roster.indices.associateWith { species(state, it) }.toMutableMap()
        val old = places.getValue(slot)
        places.entries.filter { it.value == species }.forEach { it.setValue(old) }
        places[slot] = species
        return state.copy(lineup = places)
    }

    fun tapTree(state: RescueState): RescueState = state.copy(apples = state.apples + applesPerTap(state))

    fun hit(state: RescueState, amount: Double = damagePerTap(state)): RescueState {
        var next = state
        var done = state.damage + amount
        while (done >= health(next.floor)) {
            val beaten = next.floor
            done -= health(beaten)
            next = climbed(next.copy(floor = beaten + 1, stones = next.stones + reward(beaten)), beaten)
        }
        return next.copy(damage = done)
    }

    fun toNext(level: Int): Int = EVOLVE_EVERY - level % EVOLVE_EVERY

    fun wanted(state: RescueState, index: Int, buy: RescueBuy): Int {
        val level = state.helpers.getOrNull(index)?.level ?: return 0
        return when (buy) {
            RescueBuy.ONE -> 1
            RescueBuy.TEN -> 10
            RescueBuy.NEXT -> toNext(level)
            RescueBuy.MAX -> {
                var left = state.apples
                var count = 0
                while (left >= levelCost(index, level + count)) left -= levelCost(index, level + count++)
                count.coerceAtLeast(1)
            }
        }
    }

    fun totalCost(state: RescueState, index: Int, levels: Int): Double {
        val level = state.helpers.getOrNull(index)?.level ?: return 0.0
        return (0 until levels).sumOf { levelCost(index, level + it) }
    }

    fun levelMany(state: RescueState, index: Int, most: Int): RescueState {
        var now = state
        repeat(most) { now = level(now, index).takeIf { it != now } ?: return now }
        return now
    }

    fun levelAll(state: RescueState): RescueState {
        var now = state
        while (true) {
            val cheapest = now.helpers.indices.minByOrNull { levelCost(it, now.helpers[it].level) } ?: return now
            now = level(now, cheapest).takeIf { it != now } ?: return now
        }
    }

    fun scoutCost(state: RescueState): Double? = if (state.areas >= areaNames.size) null else ceil(SCOUT_COST * SCOUT_GROWTH.pow(state.areas))

    fun scoutMinutes(state: RescueState): Int = (SCOUT_MINUTES + state.areas).coerceAtMost(SCOUT_MOST)

    fun scout(state: RescueState, now: Long): RescueState {
        val cost = scoutCost(state) ?: return state
        if (state.scout != null || state.apples < cost) return state
        return state.copy(apples = state.apples - cost, scout = RescueScout(state.areas, now + scoutMinutes(state) * 60_000L))
    }

    private fun returned(state: RescueState, now: Long): RescueState =
        state.scout?.takeIf { now >= it.until }?.let { state.copy(scout = null, areas = state.areas + 1) } ?: state

    private fun newRun(state: RescueState): RescueState = RescueState(
        lastAt = state.lastAt, points = state.points, teams = state.teams, skills = state.skills, recruited = state.recruited,
        lineup = state.lineup, arrivals = state.arrivals, draws = state.draws, seed = state.seed, gummis = state.gummis, iq = state.iq,
        scout = state.scout, areas = state.areas, won = state.won, stars = state.stars, best = max(state.best, state.floor), rolls = state.rolls, forms = state.forms,
    )

    fun canChallenge(state: RescueState, challenge: RescueChallenge): Boolean = state.teams > 0 && challenge !in state.won && state.challenge != challenge

    fun take(state: RescueState, challenge: RescueChallenge): RescueState =
        if (!canChallenge(state, challenge)) state else newRun(state).copy(challenge = challenge)

    fun quit(state: RescueState): RescueState = if (state.challenge == null) state else newRun(state)

    fun starGain(state: RescueState): Int = state.points / STAR_POINTS

    fun ascend(state: RescueState): RescueState {
        val gain = starGain(state)
        return if (gain == 0) state else newRun(state).copy(stars = state.stars + gain, points = 0, skills = emptyMap(), rolls = 0)
    }

    fun hire(state: RescueState): RescueState {
        val cost = hireCost(state) ?: return state
        return if (state.apples < cost) state else state.copy(apples = state.apples - cost, helpers = state.helpers + RescueHelper())
    }

    fun level(state: RescueState, index: Int): RescueState {
        val helper = state.helpers.getOrNull(index) ?: return state
        val cost = levelCost(index, helper.level)
        if (state.apples < cost) return state
        return state.copy(apples = state.apples - cost, helpers = state.helpers.mapIndexed { i, h -> if (i == index) h.copy(level = h.level + 1) else h })
    }

    fun assign(state: RescueState, index: Int, job: RescueJob): RescueState =
        state.copy(helpers = state.helpers.mapIndexed { i, h -> if (i == index) h.copy(job = job) else h }, damage = state.damage)

    fun buildCost(state: RescueState): Double? = stageCost.getOrNull(state.stage)
    fun canBuild(state: RescueState): Boolean = buildCost(state)?.let { state.stones >= it && state.floor > (state.stage + 1) * BOSS_EVERY } == true
    fun build(state: RescueState): RescueState =
        if (!canBuild(state)) state else state.copy(stones = state.stones - stageCost[state.stage], stage = state.stage + 1)

    fun restartGain(state: RescueState): Int =
        if (state.floor <= RESTART_AFTER) 0 else ((state.floor - 1) / POINT_FLOORS).pow(2).toInt()

    fun restart(state: RescueState): RescueState {
        val gain = restartGain(state)
        return if (gain == 0) state else newRun(state).copy(points = state.points + gain, teams = state.teams + 1)
    }

    fun tick(state: RescueState, now: Long): RescueState {
        val home = returned(state, now)
        if (home != state) return tick(home, now)
        if (state.lastAt == 0L) return state.copy(lastAt = now, seed = if (state.seed == 0L) now else state.seed)
        val elapsed = now - state.lastAt
        if (elapsed <= 0) return state
        if (elapsed < AWAY_AFTER) {
            val seconds = elapsed / 1000.0
            val taps = skill(state, RescueSkill.AUTO_TAP) * AUTO_TAPS * seconds
            val apples = applesPerSecond(state) * seconds + applesPerTap(state) * taps
            return hit(state.copy(apples = state.apples + apples, lastAt = now), damagePerSecond(state) * seconds + damagePerTap(state) * taps)
        }
        val seconds = elapsed.coerceAtMost(awayMost(state)) / 1000.0 * awayRate(state)
        val farmed = if (isBoss(state.floor)) state.floor - 1 else state.floor
        val kills = floor(damagePerSecond(state) * seconds / health(farmed))
        return state.copy(apples = state.apples + applesPerSecond(state) * seconds, stones = state.stones + kills * reward(farmed), lastAt = now)
    }
}
