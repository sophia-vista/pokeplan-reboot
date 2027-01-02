package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.dex.FormKind
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.dex.TypeChart
import app.pokeplan.core.dex.TypeStrength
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

enum class RescueSkill(val title: String, val does: String, val most: Int, val tier: Int = 1) {
    GREEN_THUMB("Green Thumb", "Gathering is 50% faster", 5),
    LONG_NAP("Long Nap", "Earns for 4 more hours while away", 4),
    NIGHT_WATCH("Night Watch", "Earns 10% more while away", 5),
    STRONG_TEAM("Strong Team", "Battling is 50% stronger", 5),
    HEAVY_TAP("Heavy Tap", "Taps are twice as strong", 3),
    AUTO_TAP("Auto Tap", "Taps twice a second by itself", 3),
    GUMMI_NOSE("Gummi Nose", "Gummis drop more", 5, 2),
    FAST_SCOUTS("Fast Scouts", "Scouts are 10% quicker", 5, 2),
    LONG_BOOST("Long Boost", "Power-ups last 5 s longer", 6, 2),
    TEAM_SPIRIT("Team Spirit", "Everything is 5% faster", Int.MAX_VALUE, 3),
    DEEP_POCKETS("Deep Pockets", "10% more Stones", Int.MAX_VALUE, 3),
    BOSS_HUNTER("Boss Hunter", "25% stronger against bosses", 10, 3),
}

@Serializable
data class RescueScout(val area: Int, val until: Long)

enum class RescueChallenge(val title: String, val does: String) {
    NO_TAP("Hands Off", "Taps do nothing"),
    SOLO("Lone Ranger", "One helper, six times stronger"),
    HUNGRY("Lean Season", "Gathering is halved"),
    ROOKIES("Rookies", "Evolving adds no strength"),
    CAMP("Camp Out", "No base, no building"),
    BARE("Bare Paws", "IQ does nothing"),
}

enum class RescueIq(val title: String, val does: String, val iq: Int, val second: Boolean = false) {
    HARD_WORKER("Hard Worker", "20% stronger", 3),
    ALL_ROUNDER("All-Rounder", "20% stronger without advantage", 3, true),
    DUNGEON_SENSE("Dungeon Sense", "Advantage hits harder", 6),
    LONE_WOLF("Lone Wolf", "25% stronger", 6, true),
    LEADER("Leader", "Team 5% stronger", 10),
    GATHERER("Gatherer", "Gathers 50% more", 10, true),
    BRAWLER("Brawler", "Battles 50% harder", 20),
    GOURMET("Gourmet", "Favourite Gummi gives 5", 20, true),
    LUCKY_FIND("Lucky Find", "More Gummi drops", 35),
    BOSS_BREAKER("Boss Breaker", "50% stronger against bosses", 35, true),
    LONG_POWER("Long Power", "Power-up lasts 15 s longer", 50),
    QUICK_CHARGE("Quick Charge", "Power-up recharges faster", 50, true),
    MENTOR("Mentor", "Team 3% stronger", 75),
    STAR_PUPIL("Star Pupil", "50% stronger", 75, true),
    LEGEND("Legend", "50% stronger", 100),
    CAPTAIN("Captain", "Team 5% stronger", 100, true),
}

enum class RescueMatch { STRONG, EVEN, WEAK }

@Serializable
data class RescueBoost(val form: Int, val until: Long, val ready: Long)

@Serializable
enum class RescueRequestKind { FLOOR, BOSS, FOES }

@Serializable
data class RescueRequest(val kind: RescueRequestKind, val target: Int, val apples: Double, val stones: Double, val gummis: Int)

data class GummiFeed(val state: RescueState, val consumed: Map<PokemonType?, Int> = emptyMap(), val iq: Map<Int, Int> = emptyMap())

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
    val jobs: Map<Int, RescueJob> = emptyMap(),
    val boosts: Map<Int, RescueBoost> = emptyMap(),
    val treats: Map<PokemonType, Int> = emptyMap(),
    val picks: Map<Int, Set<RescueIq>> = emptyMap(),
    val levels: Map<RescueChallenge, Int> = emptyMap(),
    val veterans: Set<Int> = emptySet(),
    val request: RescueRequest? = null,
    val mail: Int = 0,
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
    val partners = listOf(25, 133, 52, 54, 66, 104, 300, 231, 37, 403, 447, 570, 607, 610, 674, 677, 704, 744, 835, 840, 848, 921, 935, 957)
    val recruits = starters + partners
    const val LUCK = 0.01
    const val ROLL_COST = 200.0
    const val ROLL_GROWTH = 1.5
    const val CHALLENGE_FLOOR = 30
    const val GUMMI_LUCK = 0.05
    const val BOSS_GUMMIS = 3
    const val EVOLVE_EVERY = 25
    const val EVOLVE_BONUS = 1.5
    const val STRONG_HIT = 1.5
    const val BOSS_STRONG_HIT = 3.0
    const val WEAK_HIT = 0.75
    const val BOSS_WEAK_HIT = 0.5
    const val SENSE_EXTRA = 4.0 / 3
    const val MIXED_BONUS = 0.04
    const val FRESH_BONUS = 1.25
    const val IQ_STEP = 0.003
    const val GUMMI_MATCH = 3
    const val GOURMET_MATCH = 5
    const val GUMMI_THEMED = 0.75
    const val DEPTH_GUMMI_EVERY = 50
    const val CHALLENGE_MOST = 5
    const val AREA_BONUS = 0.03
    const val CHALLENGE_BONUS = 0.25
    const val STAR_POWER = 3.0
    const val SOLO_BONUS = 6.0
    const val BOOST_MILLIS = 30_000L
    const val MEGA_BOOST = 2.0
    const val GMAX_BOOST = 3.0
    const val MEGA_WAIT = 5L * 60_000
    const val GMAX_WAIT = 10L * 60_000
    const val STAR_POINTS = 100
    const val MILESTONE_BONUS = 0.02
    const val SCOUT_COST = 500.0
    const val SCOUT_GROWTH = 1.35
    const val SCOUT_MINUTES = 5
    const val SCOUT_MOST = 480
    const val SCOUT_STEP = 30
    const val RECRUIT_EVERY = 30
    const val HOUSE_LUCK = 0.1
    const val HOUSE_HEALTH = 2.0
    const val HOUSE_REWARD = 3.0
    const val HOUSE_APPLES = 2.0
    const val MAIL_FLOOR_AHEAD = 3
    const val MAIL_FOES_AHEAD = 3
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
    private val areaByType = mapOf(
        PokemonType.NORMAL to "BEAU_PLAINS", PokemonType.GRASS to "HEALING_FOREST", PokemonType.FIRE to "SCORCHED_PLAINS",
        PokemonType.WATER to "TADPOLE_POND", PokemonType.ELECTRIC to "THUNDER_MEADOW", PokemonType.ICE to "FRIGID_CAVERN",
        PokemonType.FIGHTING to "MT_DISCIPLINE", PokemonType.POISON to "POISON_SWAMP", PokemonType.GROUND to "CRATER",
        PokemonType.FLYING to "FLYAWAY_FOREST", PokemonType.PSYCHIC to "MYSTIC_LAKE", PokemonType.BUG to "MUSHROOM_FOREST",
        PokemonType.ROCK to "BOULDER_CAVE", PokemonType.GHOST to "CRYPTIC_CAVE", PokemonType.DRAGON to "DRAGON_CAVE",
        PokemonType.DARK to "DARKNESS_RIDGE", PokemonType.STEEL to "MAGNETIC_QUARRY", PokemonType.FAIRY to "RAINBOW_PEAK",
    )
    private val residentLines = listOf(
        "It is glad the area is open. Come back whenever you like.",
        "It has been exploring every corner of this place.",
        "It is resting after a long rescue. It smiles at you.",
        "It hopes the next team finds lots of Gummis.",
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
    const val LATE_FLOOR = 31
    const val LATE_GROWTH = 1.29
    const val BOSS_HEALTH = 8.0
    const val TAP_SHARE = 0.1
    const val AWAY_AFTER = 60_000L
    const val AWAY_MOST = 8L * 60 * 60 * 1000
    const val AWAY_RATE = 0.5
    const val RESTART_AFTER = 20
    const val POINT_FLOORS = 10.0
    const val POINT_BONUS = 0.1
    const val SKILL_BONUS = 0.5
    const val NAP_HOURS = 4
    const val WATCH_RATE = 0.1
    const val AUTO_TAPS = 2

    fun multiplier(stage: Int): Double = 1.5.pow(stage)
    fun multiplier(state: RescueState): Double = multiplier(if (state.challenge == RescueChallenge.CAMP) 0 else state.stage) * (1 + state.points * POINT_BONUS) * (1 + state.areas * AREA_BONUS) *
        (1 + RescueChallenge.entries.sumOf { won(state, it) } * CHALLENGE_BONUS) * (1 + mixed(state) * MIXED_BONUS) * (1 + skill(state, RescueSkill.TEAM_SPIRIT) * 0.05) * STAR_POWER.pow(state.stars) * (1 + milestones.count { it.reached(state) } * MILESTONE_BONUS)
    fun skill(state: RescueState, skill: RescueSkill): Int = state.skills[skill] ?: 0
    private fun factor(skill: RescueSkill): Int = when (skill.tier) { 1 -> 1; 2 -> 3; else -> 10 }
    fun starsFor(skill: RescueSkill): Int = when (skill.tier) { 1 -> 0; 2 -> 1; else -> 3 }
    fun spent(state: RescueState): Int = state.skills.entries.sumOf { (skill, level) -> factor(skill) * level * (level + 1) / 2 }
    fun free(state: RescueState): Int = state.points - spent(state)
    fun skillCost(state: RescueState, skill: RescueSkill): Int? = skill(state, skill).let { if (it >= skill.most) null else (it + 1) * factor(skill) }

    fun learn(state: RescueState, skill: RescueSkill): RescueState {
        val cost = skillCost(state, skill) ?: return state
        return if (state.stars < starsFor(skill) || free(state) < cost) state else state.copy(skills = state.skills + (skill to skill(state, skill) + 1))
    }

    private fun nextLearn(state: RescueState): RescueSkill? = RescueSkill.entries.filter { skill ->
        val cost = skillCost(state, skill)
        cost != null && state.stars >= starsFor(skill) && free(state) >= cost
    }.minWithOrNull(compareBy<RescueSkill> { skillCost(state, it)!! }.thenBy { it.ordinal })

    fun learnAll(state: RescueState): RescueState {
        var now = state
        while (true) {
            val skill = nextLearn(now) ?: return now
            now = learn(now, skill)
        }
    }

    fun awayMost(state: RescueState): Long = AWAY_MOST + skill(state, RescueSkill.LONG_NAP) * NAP_HOURS * 60L * 60 * 1000
    fun awayRate(state: RescueState): Double = AWAY_RATE + skill(state, RescueSkill.NIGHT_WATCH) * WATCH_RATE

    fun output(index: Int, level: Int): Double = roster[index].rate * level * 2.0.pow(level / DOUBLE_EVERY)
    fun levelCost(index: Int, level: Int): Double = ceil(roster[index].hire * LEVEL_GROWTH.pow(level))
    fun hireCost(state: RescueState): Double? =
        if (state.challenge == RescueChallenge.NO_TAP && state.helpers.isEmpty()) 0.0 else if (state.challenge == RescueChallenge.SOLO && state.helpers.isNotEmpty()) null else roster.getOrNull(state.helpers.size)?.hire

    fun band(floor: Int): Int = (floor - 1) / BOSS_EVERY

    fun theme(state: RescueState, floor: Int = state.floor): RescueTheme = RescueFoes.theme(state.seed, state.teams, band(floor))
    fun foe(state: RescueState, floor: Int = state.floor): Int = RescueFoes.foe(state.seed, state.teams, floor)
    fun foeTypes(state: RescueState): List<PokemonType> = Dex.defaultForm(foe(state)).types

    fun match(state: RescueState, form: Int): RescueMatch {
        val foe = foeTypes(state)
        val best = form(form).types.maxOf { TypeStrength.RESCUE_BASE.of(it, foe) }
        return if (best > 1.0) RescueMatch.STRONG else if (best < 1.0) RescueMatch.WEAK else RescueMatch.EVEN
    }

    fun mixed(state: RescueState): Int = (state.helpers.indices.map { form(shown(state, it)).types.first() }.distinct().size - 1).coerceAtLeast(0)

    fun fresh(state: RescueState, slot: Int): Boolean = state.veterans.isNotEmpty() && species(state, slot) !in state.veterans

    fun won(state: RescueState, challenge: RescueChallenge): Int = state.levels[challenge] ?: if (challenge in state.won) 1 else 0

    fun goal(state: RescueState, challenge: RescueChallenge): Int = CHALLENGE_FLOOR * (won(state, challenge) + 1).coerceAtMost(CHALLENGE_MOST)

    fun residentArea(species: Int): Int = areaNames.indexOf(areaByType[Dex.defaultForm(species).types.firstOrNull()] ?: "BEAU_PLAINS")

    fun residents(state: RescueState, area: Int): List<Int> =
        state.recruited.filter { it in recruits && residentArea(it) == area }.sorted()

    fun residentNote(species: Int): String =
        residentLines[(species * 7 + Dex.defaultForm(species).types.first().ordinal) % residentLines.size]

    private val formsById: Map<Int, FormInfo> by lazy { Dex.forms.associateBy { it.id } }

    fun form(id: Int): FormInfo = formsById.getValue(id)

    private fun targets(from: Int): List<Int> {
        val now = form(from)
        val all = Dex.evolutionsFrom(now.speciesId).map { e -> form(e.evolvedForm?.let { Dex.form(it)?.id } ?: Dex.defaultForm(e.to).id) }.distinctBy { it.id }
        val regionalMiddle = Dex.species(now.speciesId).evolvesFrom != null && Dex.formsOf(now.speciesId).any { it.kind == FormKind.REGIONAL }
        return when {
            now.kind == FormKind.REGIONAL -> all.filter { it.identifier.substringAfterLast('-') == now.identifier.substringAfterLast('-') }
            regionalMiddle -> all.filter { it.kind != FormKind.REGIONAL }
            else -> all
        }.map { it.id }
    }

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

    fun powers(state: RescueState, slot: Int): List<Int> {
        if (slot !in state.helpers.indices) return emptyList()
        val now = form(look(state, slot))
        if (now.kind == FormKind.REGIONAL) return emptyList()
        return Dex.formsOf(now.speciesId).filter {
            (app.pokeplan.core.pokemon.FormRoutes.supportedMega(it) && now.kind == FormKind.DEFAULT) || (it.kind == FormKind.GMAX && it.identifier == "${now.identifier}-gmax")
        }.map { it.id }
    }

    fun boost(state: RescueState, slot: Int): RescueBoost? = state.boosts[slot]?.takeIf { it.until > state.lastAt && it.form in powers(state, slot) }

    fun waiting(state: RescueState, slot: Int): Long = ((state.boosts[slot]?.ready ?: 0) - state.lastAt).coerceAtLeast(0)

    fun power(state: RescueState, slot: Int, to: Int): RescueState {
        if (to !in powers(state, slot) || waiting(state, slot) > 0) return state
        val until = state.lastAt + BOOST_MILLIS + skill(state, RescueSkill.LONG_BOOST) * 5_000L + if (has(state, slot, RescueIq.LONG_POWER)) 15_000L else 0L
        val full = if (form(to).kind == FormKind.GMAX) GMAX_WAIT else MEGA_WAIT
        val wait = if (has(state, slot, RescueIq.QUICK_CHARGE)) full * 7 / 10 else full
        return state.copy(boosts = state.boosts + (slot to RescueBoost(to, until, until + wait)))
    }

    fun shown(state: RescueState, slot: Int): Int = boost(state, slot)?.form ?: look(state, slot)

    fun iq(state: RescueState, slot: Int): Int = state.iq[slot] ?: 0

    fun has(state: RescueState, slot: Int, skill: RescueIq): Boolean {
        if (state.challenge == RescueChallenge.BARE || iq(state, slot) < skill.iq) return false
        val chosen = state.picks[slot].orEmpty()
        return if (skill.second) skill in chosen else chosen.none { it.iq == skill.iq }
    }

    fun pick(state: RescueState, slot: Int, skill: RescueIq): RescueState {
        if (slot !in state.helpers.indices || iq(state, slot) < skill.iq) return state
        val others = state.picks[slot].orEmpty().filter { it.iq != skill.iq }.toSet()
        return state.copy(picks = state.picks + (slot to if (skill.second) others + skill else others))
    }

    fun gummiType(type: PokemonType): PokemonType = if (type == PokemonType.FAIRY) PokemonType.NORMAL else type

    fun gummiTotal(state: RescueState): Int = state.gummis + state.treats.values.sum()

    fun favourite(state: RescueState, slot: Int, type: PokemonType): Boolean = form(look(state, slot)).types.any { gummiType(it) == type }

    fun gummiGain(state: RescueState, slot: Int, type: PokemonType?): Int =
        if (type == null || !favourite(state, slot, type)) 1 else if (has(state, slot, RescueIq.GOURMET)) GOURMET_MATCH else GUMMI_MATCH

    fun gummiOrder(state: RescueState, slot: Int): List<PokemonType?> {
        val typed = state.treats.filterValues { it > 0 }.keys
        val plain = if (state.gummis > 0) listOf<PokemonType?>(null) else emptyList()
        return (plain + typed).sortedWith(
            compareByDescending<PokemonType?> { gummiGain(state, slot, it) }
                .thenBy { type -> type != null && state.helpers.indices.any { it != slot && favourite(state, it, type) } }
                .thenBy { it != null }
                .thenByDescending { type -> if (type == null) state.gummis else state.treats[type] ?: 0 },
        )
    }

    fun feed(state: RescueState, slot: Int, type: PokemonType? = null): RescueState {
        val held = if (type == null) state.gummis else state.treats[type] ?: 0
        if (held <= 0 || slot !in state.helpers.indices) return state
        val fed = state.copy(iq = state.iq + (slot to iq(state, slot) + gummiGain(state, slot, type)))
        return if (type == null) fed.copy(gummis = held - 1) else fed.copy(treats = state.treats + (type to held - 1))
    }

    fun feedAll(state: RescueState): GummiFeed {
        val slots = state.helpers.indices.toList()
        if (slots.isEmpty() || gummiTotal(state) == 0) return GummiFeed(state)
        val fav = slots.associateWith { slot -> form(look(state, slot)).types.map { gummiType(it) }.toSet() }
        val iqMap = state.iq.toMutableMap()
        val treats = state.treats.toMutableMap()
        var plain = state.gummis
        val consumed = mutableMapOf<PokemonType?, Int>()
        val gained = mutableMapOf<Int, Int>()
        var turn = 0
        fun gain(slot: Int, type: PokemonType?): Int {
            if (type == null || type !in fav.getValue(slot)) return 1
            val gourmet = state.challenge != RescueChallenge.BARE && (iqMap[slot] ?: 0) >= RescueIq.GOURMET.iq && RescueIq.GOURMET in state.picks[slot].orEmpty()
            return if (gourmet) GOURMET_MATCH else GUMMI_MATCH
        }
        fun order(slot: Int): List<PokemonType?> {
            val typed = treats.filterValues { it > 0 }.keys
            val types = if (plain > 0) listOf<PokemonType?>(null) + typed else typed.toList()
            return types.sortedWith(
                compareByDescending<PokemonType?> { gain(slot, it) }
                    .thenBy { type -> type != null && slots.any { it != slot && type in fav.getValue(it) } }
                    .thenBy { it != null }
                    .thenByDescending { type -> if (type == null) plain else treats[type] ?: 0 },
            )
        }
        fun give(slot: Int, type: PokemonType?): Boolean {
            val held = if (type == null) plain else treats[type] ?: 0
            if (held <= 0) return false
            val add = gain(slot, type)
            if (type == null) plain-- else treats[type] = held - 1
            iqMap[slot] = (iqMap[slot] ?: 0) + add
            consumed[type] = (consumed[type] ?: 0) + 1
            gained[slot] = (gained[slot] ?: 0) + add
            return true
        }
        fun nextTurn(): Int = slots[turn++ % slots.size]
        while (true) {
            var gave = false
            repeat(slots.size) {
                val slot = nextTurn()
                val type = order(slot).firstOrNull { it != null && it in fav.getValue(slot) }
                if (type != null && give(slot, type)) gave = true
            }
            if (!gave) break
        }
        while (plain > 0) give(nextTurn(), null)
        while (true) {
            var gave = false
            repeat(slots.size) {
                val slot = nextTurn()
                val type = order(slot).firstOrNull { it != null && it !in fav.getValue(slot) }
                if (type != null && give(slot, type)) gave = true
            }
            if (!gave) break
        }
        return GummiFeed(state.copy(gummis = plain, treats = treats, iq = iqMap), consumed, gained)
    }

    private fun leaders(state: RescueState): Double = 1 + state.helpers.indices.sumOf {
        (if (has(state, it, RescueIq.LEADER)) 0.05 else 0.0) + (if (has(state, it, RescueIq.MENTOR)) 0.03 else 0.0) + (if (has(state, it, RescueIq.CAPTAIN)) 0.05 else 0.0)
    }

    private fun hitBonus(state: RescueState, slot: Int): Double {
        val boss = isBoss(state.floor)
        return when (match(state, shown(state, slot))) {
            RescueMatch.STRONG -> (if (boss) BOSS_STRONG_HIT else STRONG_HIT) * if (has(state, slot, RescueIq.DUNGEON_SENSE)) SENSE_EXTRA else 1.0
            RescueMatch.WEAK -> if (boss) BOSS_WEAK_HIT else WEAK_HIT
            RescueMatch.EVEN -> 1.0
        }
    }

    fun strength(state: RescueState, slot: Int, level: Int = state.helpers.getOrNull(slot)?.level ?: 1): Double {
        val helper = state.helpers.getOrNull(slot) ?: return 0.0
        val battling = helper.job == RescueJob.BATTLE
        var value = output(slot, level)
        if (state.challenge != RescueChallenge.ROOKIES) value *= EVOLVE_BONUS.pow(stages(state, slot, level))
        if (state.challenge != RescueChallenge.BARE) value *= 1 + iq(state, slot) * IQ_STEP
        if (has(state, slot, RescueIq.HARD_WORKER)) value *= 1.2
        if (has(state, slot, RescueIq.ALL_ROUNDER) && !(battling && match(state, shown(state, slot)) == RescueMatch.STRONG)) value *= 1.2
        if (has(state, slot, RescueIq.LONE_WOLF)) value *= 1.25
        if (has(state, slot, RescueIq.STAR_PUPIL)) value *= 1.5
        if (has(state, slot, RescueIq.LEGEND)) value *= 1.5
        if (!battling && has(state, slot, RescueIq.GATHERER)) value *= 1.5
        boost(state, slot)?.let { value *= if (form(it.form).kind == FormKind.GMAX) GMAX_BOOST else MEGA_BOOST }
        if (battling) {
            value *= hitBonus(state, slot)
            if (has(state, slot, RescueIq.BRAWLER)) value *= 1.5
            if (isBoss(state.floor) && has(state, slot, RescueIq.BOSS_BREAKER)) value *= 1.5
        }
        if (fresh(state, slot)) value *= FRESH_BONUS
        if (state.challenge == RescueChallenge.SOLO) value *= SOLO_BONUS
        return value * leaders(state)
    }

    private fun total(state: RescueState, job: RescueJob): Double =
        state.helpers.indices.filter { state.helpers[it].job == job }.sumOf { strength(state, it) } * multiplier(state)

    fun applesPerSecond(state: RescueState): Double = total(state, RescueJob.GATHER) * (1 + skill(state, RescueSkill.GREEN_THUMB) * SKILL_BONUS) *
        if (state.challenge == RescueChallenge.HUNGRY) 0.5 else 1.0
    fun damagePerSecond(state: RescueState): Double = total(state, RescueJob.BATTLE) * FIGHT * (1 + skill(state, RescueSkill.STRONG_TEAM) * SKILL_BONUS) *
        if (isBoss(state.floor)) 1 + skill(state, RescueSkill.BOSS_HUNTER) * 0.25 else 1.0
    fun applesPerTap(state: RescueState): Double =
        if (state.challenge == RescueChallenge.NO_TAP) 0.0 else max(multiplier(state), applesPerSecond(state) * TAP_SHARE) * tapBoost(state)
    fun damagePerTap(state: RescueState): Double =
        if (state.challenge == RescueChallenge.NO_TAP) 0.0 else max(3.0 * multiplier(state), damagePerSecond(state) * TAP_SHARE) * tapBoost(state)
    private fun tapBoost(state: RescueState): Double = 2.0.pow(skill(state, RescueSkill.HEAVY_TAP))

    fun isBoss(floor: Int): Boolean = floor % BOSS_EVERY == 0
    fun health(floor: Int): Double = FOE_HEALTH * FOE_GROWTH.pow(minOf(floor, LATE_FLOOR) - 1) * LATE_GROWTH.pow(maxOf(floor - LATE_FLOOR, 0)) * if (isBoss(floor)) BOSS_HEALTH else 1.0
    fun reward(floor: Int): Double = ceil(floor.toDouble().pow(1.2)) * if (isBoss(floor)) 10 else 1

    fun monsterHouse(state: RescueState, floor: Int = state.floor): Boolean =
        !isBoss(floor) && floor > 1 && Random(state.seed * 7919 + state.teams * 131 + floor * 17).nextDouble() < HOUSE_LUCK

    fun health(state: RescueState, floor: Int = state.floor): Double = health(floor) * if (monsterHouse(state, floor)) HOUSE_HEALTH else 1.0

    fun houseFoes(state: RescueState, floor: Int = state.floor): List<Int> = RescueFoes.houseFoes(state.seed, state.teams, floor)

    private fun requestRoll(state: RescueState): Random = Random(state.seed * 101 + state.teams * 17 + state.mail * 31)

    fun newRequest(state: RescueState): RescueRequest {
        val kind = RescueRequestKind.entries[requestRoll(state).nextInt(RescueRequestKind.entries.size)]
        val floor = max(1, state.floor)
        val target = when (kind) {
            RescueRequestKind.FLOOR -> floor + MAIL_FLOOR_AHEAD
            RescueRequestKind.BOSS -> ((floor - 1) / BOSS_EVERY + 1) * BOSS_EVERY
            RescueRequestKind.FOES -> floor - 1 + MAIL_FOES_AHEAD
        }
        val base = reward(max(floor, target))
        val apples = ceil(max(base * 30.0, applesPerSecond(state) * 180.0) * if (kind == RescueRequestKind.BOSS) 2.0 else 1.0)
        val stones = ceil(base * if (kind == RescueRequestKind.BOSS) 5.0 else 2.0)
        val gummis = (if (kind == RescueRequestKind.BOSS) 4 else 2) + target / 50
        return RescueRequest(kind, target, apples, stones, gummis)
    }

    fun takeRequest(state: RescueState): RescueState =
        if (state.request != null) state else state.copy(request = newRequest(state), mail = state.mail + 1)

    fun replaceRequest(state: RescueState): RescueState = state.copy(request = newRequest(state), mail = state.mail + 1)

    fun requestDone(state: RescueState, request: RescueRequest? = state.request): Boolean {
        if (request == null) return false
        return when (request.kind) {
            RescueRequestKind.FLOOR -> state.floor >= request.target
            RescueRequestKind.BOSS -> state.floor > request.target
            RescueRequestKind.FOES -> state.floor - 1 >= request.target
        }
    }

    fun claimRequest(state: RescueState): RescueState {
        val request = state.request ?: return state
        if (!requestDone(state, request)) return state
        return state.copy(
            apples = state.apples + request.apples,
            stones = state.stones + request.stones,
            gummis = state.gummis + request.gummis,
            request = null,
        )
    }

    private fun chance(state: RescueState): Random = Random(state.seed * 31 + state.draws)

    private fun join(state: RescueState, species: Int): RescueState =
        state.copy(recruited = state.recruited + species, arrivals = state.arrivals + species)

    private fun climbed(state: RescueState, floorBeaten: Int): RescueState {
        val random = chance(state)
        val first = floorBeaten >= state.best
        var next = state.copy(draws = state.draws + 1, best = max(state.best, state.floor))
        if (first && floorBeaten % RECRUIT_EVERY == 0) recruits.filter { it !in next.recruited }.takeIf { it.isNotEmpty() }?.let { next = join(next, it.random(random)) }
        if (first && random.nextDouble() < LUCK) next = join(next, recruits.random(random))
        val luck = GUMMI_LUCK + skill(next, RescueSkill.GUMMI_NOSE) * 0.01 + next.helpers.indices.count { has(next, it, RescueIq.LUCKY_FIND) } * 0.02
        val drops = (if (isBoss(floorBeaten)) BOSS_GUMMIS + floorBeaten / DEPTH_GUMMI_EVERY else if (monsterHouse(next, floorBeaten)) 1 else 0) + if (random.nextDouble() < luck) 1 else 0
        repeat(drops) {
            val type = gummiType(if (random.nextDouble() < GUMMI_THEMED) theme(next, floorBeaten).types.random(random) else PokemonType.entries.random(random))
            next = next.copy(treats = next.treats + (type to (next.treats[type] ?: 0) + 1))
        }
        val challenge = next.challenge
        return if (challenge != null && floorBeaten >= goal(next, challenge)) next.copy(challenge = null, won = next.won + challenge, levels = next.levels + (challenge to won(next, challenge) + 1)) else next
    }

    fun rollCost(state: RescueState): Double = ceil(ROLL_COST * (1 + state.stars) * ROLL_GROWTH.pow(state.rolls))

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
        val known = remembered(state)
        val places = roster.indices.associateWith { species(state, it) }.toMutableMap()
        val old = places.getValue(slot)
        places.entries.filter { it.value == species }.forEach { it.setValue(old) }
        places[slot] = species
        val helpers = state.helpers.mapIndexed { i, h -> h.copy(job = known[places.getValue(i)] ?: h.job) }
        return state.copy(lineup = places, helpers = helpers, jobs = known)
    }

    fun swapOrder(state: RescueState, slot: Int): List<Int> {
        val mine = species(state, slot)
        val team = state.helpers.indices.map { species(state, it) }.toSet()
        val battling = state.helpers.getOrNull(slot)?.job == RescueJob.BATTLE
        val others = available(state) - mine
        val scores = if (battling) others.associateWith { damage(assign(choose(state, slot, it), slot, RescueJob.BATTLE)) } else emptyMap()
        return others.sortedWith(compareBy<Int> { it in team }.thenByDescending { scores[it] ?: 0.0 })
    }

    fun wouldBe(state: RescueState, slot: Int, species: Int): Int = evolved(species, state.helpers.getOrNull(slot)?.level ?: 1, state.forms)

    fun strongIn(form: Int, theme: RescueTheme): Boolean = form(form).types.any { own -> theme.types.any { TypeChart.strongAgainst(own, it) } }

    fun nextTheme(state: RescueState): RescueTheme = theme(state, ((state.floor - 1) / BOSS_EVERY + 1) * BOSS_EVERY + 1)

    fun bestTeam(state: RescueState): RescueState =
        state.helpers.indices.filter { state.helpers[it].job == RescueJob.BATTLE && boost(state, it) == null }.fold(state) { now, slot ->
            val team = now.helpers.indices.map { species(now, it) }.toSet()
            val best = (available(now) - team).map { assign(choose(now, slot, it), slot, RescueJob.BATTLE) }.maxByOrNull(::damage)
            if (best != null && damage(best) > damage(now)) best else now
        }

    private fun damage(state: RescueState): Double = state.helpers.indices.filter { state.helpers[it].job == RescueJob.BATTLE }.sumOf { strength(state, it) }

    private fun remembered(state: RescueState): Map<Int, RescueJob> =
        state.jobs + state.helpers.indices.associate { species(state, it) to state.helpers[it].job }

    fun tapTree(state: RescueState): RescueState = state.copy(apples = state.apples + applesPerTap(state))

    fun hit(state: RescueState, amount: Double = damagePerTap(state)): RescueState {
        var next = state
        var done = state.damage + amount
        while (done >= health(next, next.floor)) {
            val beaten = next.floor
            done -= health(next, beaten)
            val house = monsterHouse(next, beaten)
            next = climbed(
                next.copy(
                    floor = beaten + 1,
                    apples = next.apples + if (house) reward(beaten) * HOUSE_APPLES else 0.0,
                    stones = next.stones + reward(beaten) * pockets(next) * if (house) HOUSE_REWARD else 1.0,
                ),
                beaten,
            )
        }
        return next.copy(damage = done)
    }

    private fun pockets(state: RescueState): Double = 1 + skill(state, RescueSkill.DEEP_POCKETS) * 0.1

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

    fun scoutCost(state: RescueState): Double = ceil(SCOUT_COST * SCOUT_GROWTH.pow(state.areas))

    fun scoutMinutes(state: RescueState): Int = (SCOUT_MINUTES + state.areas * SCOUT_STEP).coerceAtMost(SCOUT_MOST) * (10 - skill(state, RescueSkill.FAST_SCOUTS)) / 10

    fun scout(state: RescueState, now: Long): RescueState {
        val cost = scoutCost(state)
        if (state.scout != null || state.apples < cost) return state
        return state.copy(apples = state.apples - cost, scout = RescueScout(state.areas, now + scoutMinutes(state) * 60_000L))
    }

    private fun returned(state: RescueState, now: Long): RescueState =
        state.scout?.takeIf { now >= it.until }?.let {
            val home = state.copy(scout = null, areas = (state.areas + 1).coerceAtMost(areaNames.size), draws = state.draws + 1)
            join(home, recruits.random(chance(home)))
        } ?: state

    private fun newRun(state: RescueState): RescueState = RescueState(
        lastAt = state.lastAt, points = state.points, teams = state.teams, skills = state.skills, recruited = state.recruited,
        lineup = state.lineup, arrivals = state.arrivals, draws = state.draws, seed = state.seed, gummis = state.gummis, iq = state.iq,
        scout = state.scout, areas = state.areas, won = state.won, stars = state.stars, best = max(state.best, state.floor), rolls = state.rolls, forms = state.forms, jobs = remembered(state),
        treats = state.treats, picks = state.picks, levels = state.levels,
        veterans = if (state.helpers.isEmpty()) state.veterans else state.helpers.indices.map { species(state, it) }.toSet(),
        request = state.request, mail = state.mail,
    )

    fun canChallenge(state: RescueState, challenge: RescueChallenge): Boolean = state.teams > 0 && won(state, challenge) < CHALLENGE_MOST && state.challenge != challenge

    fun take(state: RescueState, challenge: RescueChallenge): RescueState =
        if (!canChallenge(state, challenge)) state else newRun(state).copy(challenge = challenge)

    fun quit(state: RescueState): RescueState = if (state.challenge == null) state else newRun(state)

    fun starCost(stars: Int): Int = STAR_POINTS * (stars + 1)

    fun starGain(state: RescueState): Int {
        var left = state.points
        var gain = 0
        while (left >= starCost(state.stars + gain)) left -= starCost(state.stars + gain++)
        return gain
    }

    fun ascend(state: RescueState): RescueState {
        val gain = starGain(state)
        return if (gain == 0) state else newRun(state).copy(stars = state.stars + gain, points = 0, skills = emptyMap(), rolls = 0)
    }

    fun hire(state: RescueState): RescueState {
        val cost = hireCost(state) ?: return state
        return if (state.apples < cost) state else state.copy(apples = state.apples - cost, helpers = state.helpers + RescueHelper(job = state.jobs[species(state, state.helpers.size)] ?: RescueJob.GATHER))
    }

    fun hireAll(state: RescueState): RescueState {
        var next = state
        while (true) {
            val hired = hire(next)
            if (hired == next) return next
            next = hired
        }
    }

    fun hireAllCost(state: RescueState): Double {
        var count = state.helpers.size
        var total = 0.0
        while (true) {
            val cost = hireCost(state.copy(helpers = List(count) { RescueHelper() })) ?: return total
            total += cost
            count++
        }
    }

    fun level(state: RescueState, index: Int): RescueState {
        val helper = state.helpers.getOrNull(index) ?: return state
        val cost = levelCost(index, helper.level)
        if (state.apples < cost) return state
        return state.copy(apples = state.apples - cost, helpers = state.helpers.mapIndexed { i, h -> if (i == index) h.copy(level = h.level + 1) else h })
    }

    fun assign(state: RescueState, index: Int, job: RescueJob): RescueState =
        if (index !in state.helpers.indices) state
        else state.copy(helpers = state.helpers.mapIndexed { i, h -> if (i == index) h.copy(job = job) else h }, jobs = state.jobs + (species(state, index) to job))

    fun buildCost(state: RescueState): Double? = stageCost.getOrNull(state.stage)
    fun canBuild(state: RescueState): Boolean = state.challenge != RescueChallenge.CAMP && buildCost(state)?.let { state.stones >= it && state.floor > (state.stage + 1) * BOSS_EVERY } == true
    fun build(state: RescueState): RescueState =
        if (!canBuild(state)) state else state.copy(stones = state.stones - stageCost[state.stage], stage = state.stage + 1)

    fun restartGain(state: RescueState): Int =
        if (state.floor <= RESTART_AFTER) 0 else ((state.floor - 1) / POINT_FLOORS).pow(2).toInt()

    fun restart(state: RescueState): RescueState {
        val gain = restartGain(state)
        return if (gain == 0) state else newRun(state).copy(points = state.points + gain, teams = state.teams + 1)
    }

    private fun setBack(state: RescueState, now: Long): RescueState {
        val ahead = TimeAway.tooFarAhead(state.lastAt, now, awayMost(state))
        return if (ahead == 0L) state else state.copy(
            lastAt = state.lastAt - ahead,
            boosts = state.boosts.mapValues { (_, boost) -> boost.copy(until = boost.until - ahead, ready = boost.ready - ahead) },
            scout = state.scout?.let { it.copy(until = it.until - ahead) },
        )
    }

    fun tick(state: RescueState, now: Long): RescueState {
        val home = returned(state, now)
        if (home != state) return tick(home, now)
        if (state.lastAt == 0L) return state.copy(lastAt = now, seed = if (state.seed == 0L) now else state.seed)
        val elapsed = now - state.lastAt
        if (elapsed <= 0) return setBack(state, now)
        val ends = state.boosts.values.map { it.until }.filter { it > state.lastAt && it < now }.minOrNull()
        if (ends != null && elapsed < AWAY_AFTER) return tick(tick(state, ends), now)
        if (elapsed < AWAY_AFTER) {
            val seconds = elapsed / 1000.0
            val taps = skill(state, RescueSkill.AUTO_TAP) * AUTO_TAPS * seconds
            val apples = applesPerSecond(state) * seconds + applesPerTap(state) * taps
            return hit(state.copy(apples = state.apples + apples, lastAt = now), damagePerSecond(state) * seconds + damagePerTap(state) * taps)
        }
        val seconds = TimeAway.counted(state.lastAt, now, awayMost(state)) / 1000.0 * awayRate(state)
        val farmed = if (isBoss(state.floor)) state.floor - 1 else state.floor
        val calm = state.copy(boosts = emptyMap(), floor = farmed)
        val kills = floor(damagePerSecond(calm) * seconds / health(farmed))
        return state.copy(apples = state.apples + applesPerSecond(calm) * seconds, stones = state.stones + kills * reward(farmed) * pockets(state), lastAt = now)
    }
}
