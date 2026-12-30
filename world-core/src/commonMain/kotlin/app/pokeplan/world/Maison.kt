package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.dex.FormKind
import app.pokeplan.core.dex.PokemonType
import kotlin.random.Random
import kotlinx.serialization.Serializable

enum class MaisonLine(val label: String, val size: Int, val active: Int, val pay: Int) {
    SINGLES("Singles", 3, 1, 8),
    DOUBLES("Doubles", 4, 2, 9),
    TRIPLES("Triples", 6, 3, 10),
    ROTATION("Rotation", 4, 1, 9),
}

enum class MaisonStyle(val label: String, val percent: Int) {
    ONE_TYPE("One type", 30),
    ONE_REGION("One region", 10),
    NEVER_EVOLVE("All never evolve", 20),
}

enum class MaisonUpgrade(val label: String, val effect: String, val prices: List<Int>) {
    TRAINING("Training room", "Your leaders hit 3% harder per level", listOf(400, 1_200, 3_000, 7_000, 14_000)),
    RECOVERY("Recovery corner", "Your leaders have 3% more HP per level", listOf(400, 1_200, 3_000, 7_000, 14_000)),
    SEATS("Spectator seats", "Wins pay 6% more BP per level", listOf(600, 1_600, 3_500, 8_000, 15_000)),
    CORRIDOR("Long corridor", "Challengers arrive 1 minute sooner per level", listOf(1_000, 3_000, 8_000, 16_000)),
    RULE("Entry rule", "Challengers toughen more slowly on a run", listOf(1_000, 4_000, 10_000)),
}

@Serializable
data class MaisonAway(val millis: Long = 0, val challengers: Int = 0, val turnedBack: Int = 0, val broke: Int = 0, val bp: Int = 0)

@Serializable
data class MaisonState(
    val seed: Long = 0,
    val at: Long = 0,
    val next: Long = 0,
    val fought: Int = 0,
    val defencesWon: Long = 0,
    val bp: Int = 0,
    val teams: Map<MaisonLine, List<MaisonMon>> = emptyMap(),
    val streaks: Map<MaisonLine, Int> = emptyMap(),
    val best: Map<MaisonLine, Int> = emptyMap(),
    val superBest: Map<MaisonLine, Int> = emptyMap(),
    val styleBest: Map<MaisonStyle, Int> = emptyMap(),
    val superOn: Set<MaisonLine> = emptySet(),
    val upgrades: Map<MaisonUpgrade, Int> = emptyMap(),
    val cheers: Int = Maison.CHEERS,
    val cheerAt: Long = 0,
    val charge: Int = 0,
    val mega: MaisonLine? = null,
    val away: MaisonAway? = null,
    val diancie: Boolean = false,
    val passes: Int = 0,
    val passAt: Long = 0,
    val duels: Int = 0,
    val duelWins: Int = 0,
    val duel: MaisonDuel? = null,
) {
    fun team(line: MaisonLine): List<MaisonMon> = teams[line].orEmpty()
    fun streak(line: MaisonLine): Int = streaks[line] ?: 0
    fun best(line: MaisonLine): Int = best[line] ?: 0
    fun superBest(line: MaisonLine): Int = superBest[line] ?: 0
    fun styleBest(style: MaisonStyle): Int = styleBest[style] ?: 0
    fun level(upgrade: MaisonUpgrade): Int = upgrades[upgrade] ?: 0
}

object Maison {
    const val AWAY_MILLIS = 8 * 3_600_000L
    const val ARRIVAL_MILLIS = 10 * 60_000L
    const val SOONER_MILLIS = 60_000L
    const val OPEN_STREAK = 7
    const val SUPER_STREAK = 20
    const val LINE_TROPHY = 15
    const val STYLE_TROPHY = 20
    const val CHEERS = 5
    const val CHEER_REFILL = 20 * 60_000L
    const val CHARGE = 10
    const val DIANCIE = 719
    const val THEME_PERCENT = 20
    const val REGULAR_PERCENT = 50
    const val REGULAR_EVERY = 4
    const val LOSS_PAY = 3
    const val SUPER_PAY_PERCENT = 150
    private const val MILESTONE = 7
    private const val MILESTONE_PAY = 1
    private const val MILESTONES_MOST = 4
    private const val EASY = 0.84
    private const val SUPER_EASY = 0.96
    private const val RAMP = 0.018
    private const val RAMP_SLOWER = 0.001
    private const val HARDEST = 1.6
    private const val TRAINING_STEP = 0.03
    private const val RECOVERY_STEP = 0.03
    private const val SEATS_STEP = 6
    private const val MEGA_BOOST = 1.3
    private const val DAY_MILLIS = 86_400_000L

    val RENTALS = listOf(
        162, 18, 55, 24, 28, 57, 85, 101, 105, 178, 210, 217, 219, 224, 262, 277,
        297, 164, 195, 22, 53, 87, 99, 110, 119, 47, 20, 264,
    )

    fun start(seed: Long, now: Long): MaisonState = MaisonState(seed = seed, at = now, next = now + ARRIVAL_MILLIS, cheerAt = now, passes = 1, passAt = now)

    fun interval(state: MaisonState): Long = ARRIVAL_MILLIS - SOONER_MILLIS * state.level(MaisonUpgrade.CORRIDOR)

    fun open(state: MaisonState, line: MaisonLine): Boolean =
        line.ordinal == 0 || state.best(MaisonLine.entries[line.ordinal - 1]) >= OPEN_STREAK

    fun superOpen(state: MaisonState, line: MaisonLine): Boolean = state.best(line) >= SUPER_STREAK

    fun running(state: MaisonState, line: MaisonLine): Boolean = line in state.superOn && superOpen(state, line)

    fun goal(state: MaisonState, line: MaisonLine): Int = when {
        running(state, line) -> LINE_TROPHY
        !superOpen(state, line) && line.ordinal + 1 < MaisonLine.entries.size && !open(state, MaisonLine.entries[line.ordinal + 1]) -> OPEN_STREAK
        else -> SUPER_STREAK
    }

    fun week(at: Long): Long = (at.floorDiv(DAY_MILLIS) + 3).floorDiv(7)

    fun theme(at: Long): PokemonType = PokemonType.entries[Random(week(at) * 7_919 + 11).nextInt(PokemonType.entries.size)]

    fun regular(seed: Long, index: Int): PokemonType? =
        if (index % REGULAR_EVERY != REGULAR_EVERY - 1) null else PokemonType.entries[Random(seed * 31 + index * 1_009L).nextInt(PokemonType.entries.size)]

    fun nextRegular(state: MaisonState): Pair<PokemonType, Int> {
        val index = state.fought + (REGULAR_EVERY - 1 - state.fought % REGULAR_EVERY)
        return regular(state.seed, index)!! to index - state.fought
    }

    fun trophies(state: MaisonState): Int = MaisonLine.entries.count { state.superBest(it) >= LINE_TROPHY } + MaisonStyle.entries.count { state.styleBest(it) >= STYLE_TROPHY }

    val TROPHIES: Int get() = MaisonLine.entries.size + MaisonStyle.entries.size

    fun rank(state: MaisonState): Int = 1 + trophies(state) + MaisonLine.entries.count { superOpen(state, it) }

    fun diancieDue(state: MaisonState): Boolean = !state.diancie && trophies(state) == TROPHIES

    private val pool: List<FormInfo> by lazy {
        Dex.forms.filter { it.kind == FormKind.DEFAULT && Dex.evolutionsFrom(it.speciesId).isEmpty() && !Dex.species(it.speciesId).isSpecial }.sortedBy { it.id }
    }

    fun challengers(state: MaisonState, line: MaisonLine, index: Int): List<FormInfo> {
        val random = Random(state.seed * 1_000_003 + index * 8_191L)
        val streak = state.streak(line)
        val most = when {
            running(state, line) || streak >= SUPER_STREAK -> Int.MAX_VALUE
            streak >= LINE_TROPHY -> 540
            else -> 500
        }
        val regular = regular(state.seed, index)
        val suited = pool.filter { MaisonTeams.total(it) <= most && (regular == null || regular in it.types) }
        return List(line.size) { suited[random.nextInt(suited.size)] }
    }

    fun toughness(state: MaisonState, line: MaisonLine): Double {
        val ramp = RAMP - RAMP_SLOWER * state.level(MaisonUpgrade.RULE)
        return ((if (running(state, line)) SUPER_EASY else EASY) + ramp * state.streak(line)).coerceAtMost(HARDEST)
    }

    fun won(state: MaisonState, line: MaisonLine, index: Int): Boolean {
        val team = MaisonTeams.filled(state, line)
        val harder = toughness(state, line)
        val power = 1 + TRAINING_STEP * state.level(MaisonUpgrade.TRAINING)
        val bulk = 1 + RECOVERY_STEP * state.level(MaisonUpgrade.RECOVERY)
        val mine = team.mapIndexed { i, mon ->
            val mega = if (i == 0 && state.mega == line) mega(mon) else null
            val boost = if (i == 0 && state.mega == line && mega == null) MEGA_BOOST else 1.0
            MaisonBattle.Side(mega ?: mon.info, power * boost, bulk * boost)
        }
        val theirs = challengers(state, line, index).map { MaisonBattle.Side(it, harder, harder) }
        return MaisonBattle.won(line.active, line == MaisonLine.ROTATION, mine, theirs, Random(state.seed * 7_368_787 + index * 131L))
    }

    fun mega(mon: MaisonMon): FormInfo? = Dex.formsOf(mon.species).firstOrNull(app.pokeplan.core.pokemon.FormRoutes::supportedMega)

    fun percent(state: MaisonState, line: MaisonLine, team: List<MaisonMon>, index: Int, at: Long): Int {
        var out = 100 + SEATS_STEP * state.level(MaisonUpgrade.SEATS)
        out += MaisonTeams.styles(line, team).sumOf { it.percent }
        out += THEME_PERCENT * MaisonTeams.themeMatches(team, theme(at)) / line.size
        val regular = regular(state.seed, index)
        if (regular != null && team.count { MaisonTeams.counters(it, regular) } * 2 >= team.size) out += REGULAR_PERCENT
        return out
    }

    fun pay(state: MaisonState, line: MaisonLine, streak: Int, percent: Int): Int {
        val base = line.pay * (if (running(state, line)) SUPER_PAY_PERCENT else 100) / 100 + MILESTONE_PAY * (streak / MILESTONE).coerceAtMost(MILESTONES_MOST)
        return base * percent / 100
    }

    private fun battle(state: MaisonState, line: MaisonLine, at: Long, away: Boolean): MaisonState {
        val index = state.fought
        val team = MaisonTeams.filled(state, line)
        val won = won(state, line, index)
        val streak = if (won) state.streak(line) + 1 else 0
        val earned = if (won) pay(state, line, streak, percent(state, line, team, index, at)) else LOSS_PAY
        var out = state.copy(
            fought = index + 1, streaks = state.streaks + (line to streak), mega = state.mega.takeIf { it != line },
            defencesWon = state.defencesWon + if (won) 1 else 0,
            charge = if (won) (state.charge + 1).coerceAtMost(CHARGE) else state.charge,
        )
        if (won) {
            out = if (running(state, line)) out.copy(superBest = out.superBest + (line to maxOf(out.superBest(line), streak)))
            else out.copy(best = out.best + (line to maxOf(out.best(line), streak)))
            val styles = MaisonTeams.styles(line, team)
            if (styles.isNotEmpty()) out = out.copy(styleBest = out.styleBest + styles.associateWith { maxOf(out.styleBest(it), streak) })
        }
        if (!away) return out.copy(bp = out.bp + earned)
        val report = out.away ?: MaisonAway()
        return out.copy(
            away = report.copy(
                challengers = report.challengers + 1, turnedBack = report.turnedBack + if (won) 1 else 0,
                broke = report.broke + if (won) 0 else 1, bp = report.bp + earned,
            ),
        )
    }

    private fun arrival(state: MaisonState, at: Long, away: Boolean): MaisonState {
        val open = MaisonLine.entries.filter { open(state, it) }
        val line = open[Random(state.seed * 104_729 + state.fought * 97L).nextInt(open.size)]
        return battle(state, line, at, away)
    }

    private fun refilled(state: MaisonState, now: Long): MaisonState {
        if (state.cheers >= CHEERS) return state.copy(cheerAt = maxOf(now, state.cheerAt))
        val gained = ((now - state.cheerAt) / CHEER_REFILL).coerceIn(0, CHEERS.toLong()).toInt()
        if (gained == 0) return state
        val cheers = (state.cheers + gained).coerceAtMost(CHEERS)
        return state.copy(cheers = cheers, cheerAt = if (cheers == CHEERS) now else state.cheerAt + gained * CHEER_REFILL)
    }

    private fun passed(state: MaisonState, now: Long): MaisonState {
        if (state.passes >= MaisonChallenge.PASSES) return state.copy(passAt = maxOf(now, state.passAt))
        val gained = ((now - state.passAt) / MaisonChallenge.PASS_MILLIS).coerceIn(0, MaisonChallenge.PASSES.toLong()).toInt()
        if (gained == 0) return state
        val passes = (state.passes + gained).coerceAtMost(MaisonChallenge.PASSES)
        return state.copy(passes = passes, passAt = if (passes == MaisonChallenge.PASSES) now else state.passAt + gained * MaisonChallenge.PASS_MILLIS)
    }

    private fun setBack(state: MaisonState, now: Long): MaisonState {
        val ahead = TimeAway.tooFarAhead(state.at, now, AWAY_MILLIS)
        return if (ahead == 0L) state else state.copy(at = state.at - ahead, next = state.next - ahead, cheerAt = state.cheerAt - ahead, passAt = state.passAt - ahead)
    }

    fun settle(state: MaisonState, now: Long, away: Boolean = false): MaisonState {
        if (state.seed == 0L) return state
        if (now <= state.at) return setBack(state, now)
        val horizon = state.at + TimeAway.counted(state.at, now, AWAY_MILLIS)
        var out = state
        while (out.next <= horizon) {
            val at = out.next
            out = arrival(out, at, away).copy(next = at + interval(out))
        }
        if (now > horizon) out = out.copy(next = now + (out.next - horizon))
        if (away) out.away?.let { out = out.copy(away = it.copy(millis = it.millis + horizon - state.at)) }
        return passed(refilled(out, now), now).copy(at = now)
    }

    fun cheer(state: MaisonState): MaisonState =
        if (state.cheers <= 0) state else arrival(state, state.at, false).copy(cheers = state.cheers - 1)

    fun mega(state: MaisonState, line: MaisonLine): MaisonState =
        if (state.charge < CHARGE || state.mega != null || !open(state, line)) state else state.copy(charge = 0, mega = line)

    fun collect(state: MaisonState): MaisonState = state.away?.let { state.copy(bp = state.bp + it.bp, away = null) } ?: state

    fun price(state: MaisonState, upgrade: MaisonUpgrade): Int? = upgrade.prices.getOrNull(state.level(upgrade))

    fun buy(state: MaisonState, upgrade: MaisonUpgrade): MaisonState {
        val price = price(state, upgrade) ?: return state
        if (state.bp < price) return state
        return state.copy(bp = state.bp - price, upgrades = state.upgrades + (upgrade to state.level(upgrade) + 1))
    }

    fun setTeam(state: MaisonState, line: MaisonLine, team: List<MaisonMon>): MaisonState {
        val species = team.map { it.species }
        if (team.size > line.size || species.distinct().size != species.size || species.any { it in MaisonTeams.species(state, line) }) return state
        if (team == state.team(line)) return state
        return state.copy(teams = state.teams + (line to team), streaks = state.streaks + (line to 0))
    }

    fun setSuper(state: MaisonState, line: MaisonLine, on: Boolean): MaisonState {
        if (!superOpen(state, line) || on == (line in state.superOn)) return state
        return state.copy(superOn = if (on) state.superOn + line else state.superOn - line, streaks = state.streaks + (line to 0))
    }
}
