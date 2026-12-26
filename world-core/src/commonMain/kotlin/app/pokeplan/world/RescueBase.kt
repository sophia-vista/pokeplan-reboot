package app.pokeplan.world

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
    const val FLOORS = 30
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
    fun multiplier(state: RescueState): Double = multiplier(state.stage) * (1 + state.points * POINT_BONUS)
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
    fun hireCost(state: RescueState): Double? = roster.getOrNull(state.helpers.size)?.hire

    private fun total(state: RescueState, job: RescueJob): Double =
        state.helpers.indices.filter { state.helpers[it].job == job }.sumOf { output(it, state.helpers[it].level) } * multiplier(state)

    fun applesPerSecond(state: RescueState): Double = total(state, RescueJob.GATHER) * (1 + skill(state, RescueSkill.GREEN_THUMB) * SKILL_BONUS)
    fun damagePerSecond(state: RescueState): Double = total(state, RescueJob.BATTLE) * FIGHT * (1 + skill(state, RescueSkill.STRONG_TEAM) * SKILL_BONUS)
    fun applesPerTap(state: RescueState): Double = max(1.0, applesPerSecond(state) * TAP_SHARE) * multiplier(state) * tapBoost(state)
    fun damagePerTap(state: RescueState): Double = max(3.0, damagePerSecond(state) * TAP_SHARE) * multiplier(state) * tapBoost(state)
    private fun tapBoost(state: RescueState): Double = 2.0.pow(skill(state, RescueSkill.HEAVY_TAP))

    fun cleared(state: RescueState): Boolean = state.floor > FLOORS
    fun isBoss(floor: Int): Boolean = floor % BOSS_EVERY == 0
    private fun fought(floor: Int): Int = if (floor > FLOORS) FLOORS - 1 else floor
    fun health(floor: Int): Double = FOE_HEALTH * FOE_GROWTH.pow(fought(floor) - 1) * if (isBoss(fought(floor))) BOSS_HEALTH else 1.0
    fun reward(floor: Int): Double = ceil(fought(floor).toDouble().pow(1.2)) * if (isBoss(fought(floor))) 10 else 1

    private fun chance(state: RescueState): Random = Random(state.seed * 31 + state.draws)

    private fun join(state: RescueState, species: Int): RescueState =
        state.copy(recruited = state.recruited + species, arrivals = state.arrivals + species)

    private fun climbed(state: RescueState, floorBeaten: Int): RescueState {
        val random = chance(state)
        var next = state.copy(draws = state.draws + 1)
        if (isBoss(floorBeaten)) recruits.filter { it !in next.recruited }.takeIf { it.isNotEmpty() }?.let { next = join(next, it.random(random)) }
        if (random.nextDouble() < LUCK) next = join(next, recruits.random(random))
        return next
    }

    fun rollCost(state: RescueState): Double = ceil(ROLL_COST * ROLL_GROWTH.pow(state.rolls))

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
        while (next.floor <= FLOORS && done >= health(next.floor)) {
            val beaten = next.floor
            done -= health(beaten)
            next = climbed(next.copy(floor = beaten + 1, stones = next.stones + reward(beaten)), beaten)
        }
        if (next.floor > FLOORS) {
            val kills = floor(done / health(next.floor))
            next = next.copy(stones = next.stones + kills * reward(next.floor))
            done -= kills * health(next.floor)
        }
        return next.copy(damage = done)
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
        return if (gain == 0) state else RescueState(
            lastAt = state.lastAt, points = state.points + gain, teams = state.teams + 1, skills = state.skills,
            recruited = state.recruited, lineup = state.lineup, arrivals = state.arrivals, draws = state.draws, seed = state.seed,
        )
    }

    fun tick(state: RescueState, now: Long): RescueState {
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
        val farmed = if (isBoss(fought(state.floor))) state.floor - 1 else state.floor
        val kills = floor(damagePerSecond(state) * seconds / health(farmed))
        return state.copy(apples = state.apples + applesPerSecond(state) * seconds, stones = state.stones + kills * reward(farmed), lastAt = now)
    }
}
