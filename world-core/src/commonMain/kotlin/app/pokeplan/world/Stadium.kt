package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Effectiveness
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.dex.TypeChart
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
enum class StadiumSkill(val label: String) { ATTACK("Attack"), DEFENCE("Defence"), SPEED("Speed"), SPECIAL("Special"), FOCUS("Focus") }

@Serializable
enum class StadiumTactic(val label: String, val does: String, val dealt: Double, val taken: Double) {
    STEADY("Steady", "No change either way.", 1.0, 1.0),
    ALL_OUT("All out", "Hit harder, get hit harder.", 1.25, 1.25),
    GUARD("Guard", "Hit softer, stay up longer.", 0.8, 0.75),
}

@Serializable
enum class StadiumKnack(val label: String, val type: PokemonType? = null, val tactic: StadiumTactic? = null, val does: String = "") {
    BRICK_BREAK("Brick Break", PokemonType.FIGHTING),
    ROCK_TOMB("Rock Tomb", PokemonType.ROCK),
    FIRE_FANG("Fire Fang", PokemonType.FIRE),
    ICE_FANG("Ice Fang", PokemonType.ICE),
    THUNDER_FANG("Thunder Fang", PokemonType.ELECTRIC),
    SHADOW_CLAW("Shadow Claw", PokemonType.GHOST),
    IRON_HEAD("Iron Head", PokemonType.STEEL),
    AERIAL_ACE("Aerial Ace", PokemonType.FLYING),
    BULLDOZE("Bulldoze", PokemonType.GROUND),
    POISON_JAB("Poison Jab", PokemonType.POISON),
    STURDY("Sturdy", does = "Once a battle, stays up on 1 HP."),
    MOXIE("Moxie", does = "Each knockout adds 15% damage."),
    REGENERATOR("Regenerator", does = "Each knockout heals a quarter."),
    SNIPER("Sniper", does = "Critical hits hit twice as hard."),
    ALL_OUT("All out tactic", tactic = StadiumTactic.ALL_OUT),
    GUARD("Guard tactic", tactic = StadiumTactic.GUARD),
}

@Serializable
enum class StadiumTrainee(val stages: List<Int>, val best: StadiumSkill) {
    GROOKEY(listOf(810, 811, 812), StadiumSkill.ATTACK),
    SCORBUNNY(listOf(813, 814, 815), StadiumSkill.SPEED),
    SOBBLE(listOf(816, 817, 818), StadiumSkill.SPECIAL),
    TOXEL(listOf(848, 849, 849), StadiumSkill.FOCUS);

    fun species(badges: Int): Int = stages[(badges / Stadium.BADGES_A_STAGE).coerceAtMost(stages.lastIndex)]
}

@Serializable
enum class StadiumSupporter(val species: Int, val favourite: StadiumSkill, val knack: StadiumKnack, val badges: Int = 0) {
    WOOLOO(831, StadiumSkill.DEFENCE, StadiumKnack.GUARD),
    ROOKIDEE(821, StadiumSkill.ATTACK, StadiumKnack.AERIAL_ACE),
    YAMPER(835, StadiumSkill.SPEED, StadiumKnack.THUNDER_FANG),
    BLIPBUG(824, StadiumSkill.SPECIAL, StadiumKnack.STURDY),
    NICKIT(827, StadiumSkill.FOCUS, StadiumKnack.SNIPER),
    SKWOVET(819, StadiumSkill.DEFENCE, StadiumKnack.ALL_OUT),
    ROLYCOLY(837, StadiumSkill.ATTACK, StadiumKnack.ROCK_TOMB, 2),
    SIZZLIPEDE(850, StadiumSkill.SPECIAL, StadiumKnack.FIRE_FANG, 4),
    DREEPY(885, StadiumSkill.SPEED, StadiumKnack.SHADOW_CLAW, 6),
    HATENNA(856, StadiumSkill.FOCUS, StadiumKnack.REGENERATOR, 8),
}

enum class StadiumGym(val type: PokemonType?, val team: List<Int>) {
    GRASS(PokemonType.GRASS, listOf(829, 830)),
    WATER(PokemonType.WATER, listOf(833, 834)),
    FIRE(PokemonType.FIRE, listOf(38, 851)),
    FIGHTING(PokemonType.FIGHTING, listOf(852, 865, 68)),
    FAIRY(PokemonType.FAIRY, listOf(303, 468, 869)),
    ROCK(PokemonType.ROCK, listOf(689, 874, 839)),
    DARK(PokemonType.DARK, listOf(828, 862, 861)),
    DRAGON(PokemonType.DRAGON, listOf(330, 844, 884)),
    CHAMPION(null, listOf(823, 887, 6)),
}

@Serializable
enum class StadiumGrade(val needs: Int, val mentor: Int) { C(0, 4), B(600, 7), A(900, 10), S(1150, 14) }

data class StadiumEffect(val stamina: Int = 0, val mood: Int = 0, val skill: StadiumSkill? = null, val gain: Int = 0, val bond: Int = 0, val knack: StadiumKnack? = null)

data class StadiumChoice(val label: String, val effect: StadiumEffect)

@Serializable
enum class StadiumEvent(val title: String, val text: String, val first: StadiumChoice, val second: StadiumChoice) {
    PATH(
        "A Wooloo on the path", "It has rolled right across the road.",
        StadiumChoice("Help push it", StadiumEffect(stamina = -10, skill = StadiumSkill.DEFENCE, gain = 12)),
        StadiumChoice("Go around", StadiumEffect(mood = 1)),
    ),
    CURRY(
        "Curry night", "Everyone has brought a Berry.",
        StadiumChoice("Cook it hot", StadiumEffect(mood = 2)),
        StadiumChoice("Cook it mild", StadiumEffect(stamina = 30)),
    ),
    VETERAN(
        "An old fighter", "A scarred Machoke offers one lesson.",
        StadiumChoice("Learn Brick Break", StadiumEffect(knack = StadiumKnack.BRICK_BREAK)),
        StadiumChoice("Learn Iron Head", StadiumEffect(knack = StadiumKnack.IRON_HEAD)),
    ),
    RAIN(
        "Rain in the Wild Area", "The sky opens over the field.",
        StadiumChoice("Keep running", StadiumEffect(stamina = -15, skill = StadiumSkill.SPEED, gain = 14)),
        StadiumChoice("Take shelter", StadiumEffect(stamina = 15)),
    ),
    COLD(
        "Snow at Circhester", "The cold makes every breath show.",
        StadiumChoice("Learn Ice Fang", StadiumEffect(stamina = -10, knack = StadiumKnack.ICE_FANG)),
        StadiumChoice("Play in the snow", StadiumEffect(mood = 1, bond = 10)),
    ),
    DIG(
        "A buried path", "The ground sounds hollow here.",
        StadiumChoice("Learn Bulldoze", StadiumEffect(stamina = -10, knack = StadiumKnack.BULLDOZE)),
        StadiumChoice("Learn Poison Jab", StadiumEffect(stamina = -10, knack = StadiumKnack.POISON_JAB)),
    ),
    GLOW(
        "A red glow", "Energy seeps out of an old den.",
        StadiumChoice("Look closer", StadiumEffect(mood = -1, skill = StadiumSkill.SPECIAL, gain = 16)),
        StadiumChoice("Leave it be", StadiumEffect(skill = StadiumSkill.FOCUS, gain = 8)),
    ),
}

@Serializable
data class StadiumBattle(val cup: Boolean = false, val tactic: StadiumTactic = StadiumTactic.STEADY, val shown: Int = 0, val dynamaxAt: Int? = null)

@Serializable
data class StadiumCareer(
    val seed: Long = 0,
    val trainee: StadiumTrainee = StadiumTrainee.GROOKEY,
    val supporters: List<StadiumSupporter> = emptyList(),
    val turn: Int = 0,
    val stats: Map<StadiumSkill, Int> = emptyMap(),
    val stamina: Int = Stadium.STAMINA,
    val mood: Int = Stadium.MOOD_START,
    val bonds: Map<StadiumSupporter, Int> = emptyMap(),
    val knacks: List<StadiumKnack> = emptyList(),
    val badges: Int = 0,
    val champion: Boolean = false,
    val over: Boolean = false,
    val event: StadiumEvent? = null,
    val battle: StadiumBattle? = null,
    val note: String = "",
) {
    fun stat(skill: StadiumSkill): Int = stats[skill] ?: Stadium.START
    fun bond(supporter: StadiumSupporter): Int = bonds[supporter] ?: 0
    val species: Int get() = trainee.species(badges)
}

@Serializable
data class StadiumGraduate(
    val id: Int = 0,
    val species: Int = 810,
    val best: StadiumSkill = StadiumSkill.ATTACK,
    val grade: StadiumGrade = StadiumGrade.C,
    val badges: Int = 0,
    val champion: Boolean = false,
    val move: StadiumKnack? = null,
)

@Serializable
data class StadiumState(
    val career: StadiumCareer? = null,
    val graduates: List<StadiumGraduate> = emptyList(),
    val careers: Int = 0,
    val bestBadges: Int = 0,
    val champions: Int = 0,
)

data class StadiumRound(
    val foe: Int,
    val hp: Int,
    val hpMax: Int,
    val foeHp: Int,
    val foeMax: Int,
    val words: String,
    val dynamaxed: Boolean,
    val strength: Double = 1.0,
)

data class StadiumFight(val team: List<Int>, val rounds: List<StadiumRound>, val won: Boolean)

object Stadium {
    const val TURNS = 36
    const val TURNS_A_GOAL = 4
    const val GYMS = 8
    const val SUPPORTERS = 6
    const val MENTORS = 2
    const val CLUB = 20
    const val BADGES_A_STAGE = 3
    const val START = 30
    const val OWN_BONUS = 10
    const val STAMINA = 100
    const val MOOD_START = 2
    const val MOOD_MOST = 4
    const val REST = 45
    const val OUTING = 10
    const val TRAIN_COST = 20
    const val CUP_COST = 15
    const val CUP_GAIN = 4
    const val SAFE_STAMINA = 50
    const val BOND_STEP = 20
    const val BOND_CLOSE = 60
    const val BOND_MOST = 100
    const val GAIN = 8
    const val GAIN_EACH = 3
    const val GAIN_CLOSE = 10
    const val EVENT_ONE_IN = 5
    const val KNACK_ONE_IN = 4
    const val AWAY_ONE_IN = 6
    const val DYNAMAX_ROUNDS = 3
    const val ROUNDS_MOST = 60
    const val BADGE_SCORE = 40
    const val CHAMPION_SCORE = 200

    val moods = listOf("Glum", "Flat", "Fine", "Keen", "Fired up")

    fun unlocked(state: StadiumState): List<StadiumSupporter> = StadiumSupporter.entries.filter { it.badges <= state.bestBadges }

    fun start(state: StadiumState, seed: Long, trainee: StadiumTrainee, supporters: List<StadiumSupporter>, mentors: List<Int>): StadiumState {
        val picked = supporters.distinct().filter { it in unlocked(state) }
        if (state.career != null || picked.size != SUPPORTERS) return state
        val guides = state.graduates.filter { it.id in mentors }.take(MENTORS)
        val stats = StadiumSkill.entries.associateWith { skill ->
            START + (if (skill == trainee.best) OWN_BONUS else 0) + guides.filter { it.best == skill }.sumOf { it.grade.mentor }
        }
        val career = StadiumCareer(
            seed = seed, trainee = trainee, supporters = picked, stats = stats,
            knacks = guides.mapNotNull { it.move }.distinct(),
        )
        return state.copy(career = career)
    }

    fun goalDue(career: StadiumCareer): Boolean = !career.over && career.turn >= TURNS_A_GOAL * (career.badges + 1)

    fun gym(career: StadiumCareer): StadiumGym = StadiumGym.entries[career.badges.coerceAtMost(GYMS)]

    fun turnsToGoal(career: StadiumCareer): Int = (TURNS_A_GOAL * (career.badges + 1) - career.turn).coerceAtLeast(0)

    fun free(career: StadiumCareer): Boolean = !career.over && career.event == null && career.battle == null && !goalDue(career)

    private fun roll(career: StadiumCareer, salt: Int): Random = Random(career.seed * 1_000_003 + career.turn * 8_191L + salt * 131L)

    fun spots(career: StadiumCareer): Map<StadiumSkill, List<StadiumSupporter>> {
        val random = roll(career, 1)
        val at = career.supporters.mapNotNull { supporter ->
            val away = random.nextInt(AWAY_ONE_IN) == 0
            val own = random.nextBoolean()
            val other = StadiumSkill.entries[random.nextInt(StadiumSkill.entries.size)]
            if (away) null else (if (own) supporter.favourite else other) to supporter
        }
        return StadiumSkill.entries.associateWith { skill -> at.filter { it.first == skill }.map { it.second } }
    }

    fun close(career: StadiumCareer, supporter: StadiumSupporter): Boolean = career.bond(supporter) >= BOND_CLOSE

    fun gain(career: StadiumCareer, skill: StadiumSkill): Int {
        val there = spots(career).getValue(skill)
        val sum = GAIN + there.sumOf { if (it.favourite == skill && close(career, it)) GAIN_CLOSE else GAIN_EACH }
        return (sum * (0.8 + 0.1 * career.mood)).roundToInt()
    }

    fun failPercent(career: StadiumCareer): Int = ((SAFE_STAMINA - career.stamina) * 2).coerceIn(0, 100)

    fun train(state: StadiumState, skill: StadiumSkill): StadiumState = turn(state) { career ->
        val random = roll(career, 2 + skill.ordinal)
        val tired = career.copy(stamina = (career.stamina - TRAIN_COST).coerceAtLeast(0))
        if (random.nextInt(100) < failPercent(career)) {
            tired.copy(mood = (career.mood - 1).coerceAtLeast(0), note = "${skill.label} training went wrong")
        } else {
            val add = gain(career, skill)
            val there = spots(career).getValue(skill)
            val taught = there.filter { close(career, it) && it.knack !in career.knacks && random.nextInt(KNACK_ONE_IN) == 0 }.map { it.knack }.distinct()
            tired.copy(
                stats = career.stats + (skill to career.stat(skill) + add),
                bonds = career.bonds + there.associateWith { (career.bond(it) + BOND_STEP).coerceAtMost(BOND_MOST) },
                knacks = career.knacks + taught,
                note = "${skill.label} +$add" + taught.joinToString("") { ", learned ${it.label}" },
            )
        }
    }

    fun rest(state: StadiumState): StadiumState = turn(state) {
        it.copy(stamina = (it.stamina + REST).coerceAtMost(STAMINA), note = "A good rest")
    }

    fun outing(state: StadiumState): StadiumState = turn(state) {
        it.copy(stamina = (it.stamina + OUTING).coerceAtMost(STAMINA), mood = (it.mood + 1).coerceAtMost(MOOD_MOST), note = "A day out lifts the mood")
    }

    private fun turn(state: StadiumState, act: (StadiumCareer) -> StadiumCareer): StadiumState {
        val career = state.career?.takeIf { free(it) } ?: return state
        val random = roll(career, 11)
        val event = if (random.nextInt(EVENT_ONE_IN) == 0) StadiumEvent.entries[random.nextInt(StadiumEvent.entries.size)] else null
        return state.copy(career = act(career).copy(turn = career.turn + 1, event = event))
    }

    fun choose(state: StadiumState, second: Boolean): StadiumState {
        val career = state.career ?: return state
        val event = career.event ?: return state
        val choice = if (second) event.second else event.first
        val effect = choice.effect
        val knack = effect.knack?.takeIf { it !in career.knacks }
        return state.copy(
            career = career.copy(
                event = null,
                stamina = (career.stamina + effect.stamina).coerceIn(0, STAMINA),
                mood = (career.mood + effect.mood).coerceIn(0, MOOD_MOST),
                stats = effect.skill?.let { career.stats + (it to career.stat(it) + effect.gain) } ?: career.stats,
                bonds = if (effect.bond == 0) career.bonds else career.supporters.associateWith { (career.bond(it) + effect.bond).coerceAtMost(BOND_MOST) },
                knacks = career.knacks + listOfNotNull(knack),
                note = choice.label,
            ),
        )
    }

    fun tactics(career: StadiumCareer): List<StadiumTactic> = listOf(StadiumTactic.STEADY) + career.knacks.mapNotNull { it.tactic }

    fun enter(state: StadiumState, cup: Boolean, tactic: StadiumTactic): StadiumState {
        val career = state.career ?: return state
        val open = if (cup) free(career) && career.stamina >= CUP_COST else goalDue(career) && career.event == null && career.battle == null
        if (!open || tactic !in tactics(career)) return state
        return state.copy(career = career.copy(battle = StadiumBattle(cup, tactic)))
    }

    fun team(career: StadiumCareer, cup: Boolean): List<Int> {
        if (!cup) return gym(career).team
        val pool = StadiumGym.entries.filter { it != StadiumGym.CHAMPION }.flatMap { it.team.take(1) }
        return listOf(pool[roll(career, 23).nextInt(pool.size)])
    }

    private fun level(career: StadiumCareer, cup: Boolean): Int =
        if (cup) (career.turn / TURNS_A_GOAL).coerceIn(1, GYMS) else career.badges + 1

    fun types(species: Int): List<PokemonType> = Dex.defaultForm(species).types

    fun matchup(move: PokemonType, defender: List<PokemonType>): Double = defender.fold(1.0) { total, type ->
        total * when (TypeChart.against(move, type)) {
            Effectiveness.SUPER -> 2.0
            Effectiveness.NOT_VERY -> 0.6
            Effectiveness.IMMUNE -> 0.3
            Effectiveness.NEUTRAL -> 1.0
        }
    }

    fun fight(career: StadiumCareer): StadiumFight? {
        val battle = career.battle ?: return null
        val team = team(career, battle.cup)
        val level = level(career, battle.cup)
        val foePower = 16 + 14 * level
        val own = types(career.species)
        val moves = listOf(PokemonType.NORMAL) + career.knacks.mapNotNull { it.type }
        val attack = career.stat(StadiumSkill.ATTACK)
        val special = career.stat(StadiumSkill.SPECIAL)
        val defence = career.stat(StadiumSkill.DEFENCE)
        val speed = career.stat(StadiumSkill.SPEED)
        val critPercent = (career.stat(StadiumSkill.FOCUS) / 4).coerceAtMost(40)
        val dodgePercent = ((speed - foePower) / 3).coerceIn(0, 25)
        var max = 120 + 2 * defence
        var hp = max
        var boosted = 0
        var sturdy = StadiumKnack.STURDY in career.knacks
        var moxie = 1.0
        var at = 0
        fun foeMax(index: Int): Int {
            val base = 45 + 15 * level
            return if (!battle.cup && index == team.lastIndex) base * 7 / 5 else base
        }
        var foeHp = foeMax(0)
        val rounds = mutableListOf<StadiumRound>()
        while (rounds.size < ROUNDS_MOST && hp > 0 && at < team.size) {
            val index = rounds.size
            val random = Random(career.seed * 7_368_787 + career.turn * 8_191L + career.badges * 131L + (if (battle.cup) 17 else 0) + index * 7_919L)
            val said = mutableListOf<String>()
            if (battle.dynamaxAt == index) {
                boosted = DYNAMAX_ROUNDS
                max = max * 3 / 2
                hp = hp * 3 / 2
                said += "Dynamax!"
            }
            val foe = team[at]
            val foeTypes = types(foe)
            val name = Dex.species(foe).name
            val move = moves.maxBy { matchup(it, foeTypes) }
            val kind = own.maxBy { matchup(it, foeTypes) }
            val physical = attack * matchup(move, foeTypes)
            val specially = special * matchup(kind, foeTypes)
            val foeMaxNow = foeMax(at)
            val rollMine = 0.85 + random.nextDouble() * 0.15
            val crit = random.nextInt(100) < critPercent
            val rollTheirs = 0.85 + random.nextDouble() * 0.15
            val dodged = random.nextInt(100) < dodgePercent
            fun strike() {
                var damage = maxOf(physical, specially) * 100 / (100 + foePower) * rollMine * battle.tactic.dealt * moxie
                if (crit) damage *= if (StadiumKnack.SNIPER in career.knacks) 2.0 else 1.5
                if (boosted > 0) damage *= 1.5
                val dealt = damage.roundToInt().coerceAtLeast(1)
                foeHp = (foeHp - dealt).coerceAtLeast(0)
                val with = if (physical >= specially) career.knacks.firstOrNull { it.type == move }?.label ?: "Tackle" else "${kind.label} attack"
                said += "$with, $dealt damage${if (crit) ", critical" else ""}"
            }
            fun struck() {
                if (dodged) {
                    said += "$name misses"
                    return
                }
                val hit = foeTypes.maxOf { matchup(it, own) }
                val taken = (foePower * hit * 100 / (100 + defence) * rollTheirs * battle.tactic.taken).roundToInt().coerceAtLeast(1)
                hp -= taken
                if (hp <= 0 && sturdy) {
                    hp = 1
                    sturdy = false
                    said += "Sturdy holds"
                }
                hp = hp.coerceAtLeast(0)
                said += "$name, $taken damage"
            }
            if (speed >= foePower) {
                strike()
                if (foeHp > 0) struck()
            } else {
                struck()
                if (hp > 0) strike()
            }
            val fell = foeHp == 0
            val shownFoe = at
            val shownFoeHp = foeHp
            if (fell) {
                said += "$name is down"
                if (StadiumKnack.MOXIE in career.knacks) moxie += 0.15
                if (StadiumKnack.REGENERATOR in career.knacks && hp > 0) hp = (hp + max / 4).coerceAtMost(max)
                at++
                if (at < team.size) foeHp = foeMax(at)
            }
            rounds += StadiumRound(shownFoe, hp, max, shownFoeHp, foeMaxNow, said.joinToString(". "), boosted > 0, matchup(if (physical >= specially) move else kind, foeTypes))
            if (boosted > 0) {
                boosted--
                if (boosted == 0) {
                    max = max * 2 / 3
                    if (hp > 0) hp = (hp * 2 / 3).coerceAtLeast(1)
                }
            }
        }
        return StadiumFight(team, rounds, at >= team.size && hp > 0)
    }

    fun step(state: StadiumState): StadiumState {
        val career = state.career ?: return state
        val battle = career.battle ?: return state
        val fight = fight(career) ?: return state
        if (battle.shown >= fight.rounds.size) return state
        return state.copy(career = career.copy(battle = battle.copy(shown = battle.shown + 1)))
    }

    fun dynamax(state: StadiumState): StadiumState {
        val career = state.career ?: return state
        val battle = career.battle ?: return state
        val fight = fight(career) ?: return state
        if (battle.dynamaxAt != null || battle.shown >= fight.rounds.size) return state
        return state.copy(career = career.copy(battle = battle.copy(dynamaxAt = battle.shown)))
    }

    fun finish(state: StadiumState): StadiumState {
        val career = state.career ?: return state
        val battle = career.battle ?: return state
        val fight = fight(career) ?: return state
        if (battle.shown < fight.rounds.size) return state
        if (battle.cup) return state.copy(career = cupEnd(career, fight.won))
        if (!fight.won) return state.copy(career = career.copy(battle = null, over = true, note = "The season ends here"))
        val champion = gym(career) == StadiumGym.CHAMPION
        val badges = if (champion) career.badges else career.badges + 1
        return state.copy(
            career = career.copy(battle = null, badges = badges, champion = champion, over = champion, note = if (champion) "Champion Cup won" else "Badge $badges won"),
            bestBadges = maxOf(state.bestBadges, badges),
            champions = state.champions + if (champion) 1 else 0,
        )
    }

    private fun cupEnd(career: StadiumCareer, won: Boolean): StadiumCareer {
        val random = roll(career, 29)
        val spent = career.copy(battle = null, turn = career.turn + 1, stamina = (career.stamina - CUP_COST).coerceAtLeast(0))
        if (!won) return spent.copy(mood = (career.mood - 1).coerceAtLeast(0), note = "The cup is lost")
        val fresh = StadiumKnack.entries.filter { it !in career.knacks }
        val knack = if (fresh.isEmpty()) null else fresh[random.nextInt(fresh.size)]
        return spent.copy(
            stats = StadiumSkill.entries.associateWith { career.stat(it) + CUP_GAIN },
            knacks = career.knacks + listOfNotNull(knack),
            note = "Cup won, every skill +$CUP_GAIN" + (knack?.let { ", learned ${it.label}" } ?: ""),
        )
    }

    fun score(career: StadiumCareer): Int =
        StadiumSkill.entries.sumOf { career.stat(it) } + career.badges * BADGE_SCORE + if (career.champion) CHAMPION_SCORE else 0

    fun grade(career: StadiumCareer): StadiumGrade = StadiumGrade.entries.last { score(career) >= it.needs }

    fun graduate(state: StadiumState): StadiumState {
        val career = state.career?.takeIf { it.over } ?: return state
        val graduate = StadiumGraduate(
            id = state.careers + 1,
            species = career.species,
            best = StadiumSkill.entries.maxBy { career.stat(it) },
            grade = grade(career),
            badges = career.badges,
            champion = career.champion,
            move = career.knacks.firstOrNull { it.type != null },
        )
        return state.copy(career = null, careers = state.careers + 1, graduates = (state.graduates + graduate).takeLast(CLUB))
    }
}
