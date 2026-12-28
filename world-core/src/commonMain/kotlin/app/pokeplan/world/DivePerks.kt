package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.PokemonType
import kotlin.random.Random

enum class DivePerk(val title: String, val does: String, val most: Int) {
    VIGOR("Vigor", "10 more health", 5),
    POWER("Power", "2 more damage", 5),
    FOCUS("Focus", "Your own type hits harder", 2),
    DEEP_PP("Deep PP", "2 more uses for each move", 2),
    REACH("Reach", "Front moves go further", 2),
    LEECH("Leech", "Heal 4 when a foe faints", 3),
    THORNS("Thorns", "Foes that hit you take 3", 3),
    SNACK("Snack", "Your belly falls slower", 2),
    MEND("Mend", "Health comes back faster", 1),
    PACK("Pack", "1 more bag space", 2),
    KINDLE("Kindle", "Your ailments last longer", 3),
    SPREAD("Spread", "Ailments jump to foes nearby", 2),
    PRESS_ON("Press On", "Foes with an ailment take more", 3),
    PIERCE("Pierce", "Line moves go through foes", 1),
    FIRST_STRIKE("First Strike", "The first hit on a foe is harder", 2),
    LAST_STAND("Last Stand", "Hit harder at low health", 2),
    SWIM("Swim", "Cross water. Foes can't follow", 1),
    SPLASH("Splash", "Hit harder beside water", 2),
    LEADER("Leader", "Allies hit harder", 3),
    WELCOME("Welcome", "Foes ask to join more often", 1),
    COVER("Cover", "An ally may take a hit for you", 2),
}

object DivePerks {
    const val VIGOR_HP = 10
    const val POWER_DAMAGE = 2
    const val FOCUS_SHARE = 0.25
    const val DEEP_USES = 2
    const val LEECH_HP = 4
    const val THORN_DAMAGE = 3
    const val KINDLE_TURNS = 2
    const val PRESS_SHARE = 0.25
    const val FIRST_SHARE = 0.35
    const val LAST_SHARE = 0.35
    const val SPLASH_SHARE = 0.25
    const val LEADER_SHARE = 0.35
    const val COVER_ODDS = 4
    const val KINDS = 8
    private const val CHOICES = 3

    private val families = listOf(
        listOf(DivePerk.KINDLE, DivePerk.SPREAD, DivePerk.PRESS_ON),
        listOf(DivePerk.REACH, DivePerk.PIERCE, DivePerk.FIRST_STRIKE),
        listOf(DivePerk.THORNS, DivePerk.LEECH, DivePerk.VIGOR, DivePerk.LAST_STAND),
        listOf(DivePerk.SWIM, DivePerk.SPLASH),
        listOf(DivePerk.LEADER, DivePerk.WELCOME, DivePerk.COVER),
        listOf(DivePerk.POWER, DivePerk.FOCUS, DivePerk.DEEP_PP),
    )
    private val swimmers = setOf(PokemonType.WATER, PokemonType.FLYING)

    fun rank(state: DiveState, perk: DivePerk): Int = state.perks.count { it == perk }

    fun held(state: DiveState): List<DivePerk> = state.perks.distinct()

    fun waiting(state: DiveState): Boolean = choices(state).isNotEmpty()

    fun choices(state: DiveState): List<DivePerk> =
        if (state.picks <= 0 || state.status != DiveStatus.PLAYING) emptyList()
        else DivePerk.entries.filter { offered(state, it) }.shuffled(Random(state.seed * 71 + state.perks.size)).take(CHOICES)

    private fun offered(state: DiveState, perk: DivePerk): Boolean {
        val rank = rank(state, perk)
        if (rank >= perk.most) return false
        return rank > 0 || (held(state).size < KINDS && fits(state, perk))
    }

    private fun fits(state: DiveState, perk: DivePerk): Boolean = when (perk) {
        DivePerk.KINDLE, DivePerk.SPREAD, DivePerk.PRESS_ON -> state.has { it.ailment != null }
        DivePerk.PIERCE -> state.has { it.range == DiveRange.LINE }
        DivePerk.REACH -> state.has(::near)
        DivePerk.SWIM, DivePerk.SPLASH -> Dex.defaultForm(state.hero.species).types.any { it in swimmers }
        DivePerk.LEADER, DivePerk.COVER -> state.allies.isNotEmpty()
        else -> true
    }

    private fun near(move: DiveAttack) = move.range == DiveRange.FRONT || move.range == DiveRange.CORNER || move.range == DiveRange.NEAR

    private fun DiveState.has(test: (DiveAttack) -> Boolean) = DeepDive.attacks(this).any(test)

    fun says(perk: DivePerk, rank: Int): String = when (perk) {
        DivePerk.THORNS -> "Foes that hit you take ${THORN_DAMAGE * rank}"
        DivePerk.LEECH -> "Heal ${LEECH_HP * rank} when a foe faints"
        else -> perk.does
    }

    fun partner(state: DiveState, perk: DivePerk): String? {
        families.filter { perk in it }.flatten().firstOrNull { it != perk && rank(state, it) > 0 }?.let { return it.title }
        val moves = DeepDive.attacks(state)
        return when (perk) {
            DivePerk.KINDLE, DivePerk.SPREAD, DivePerk.PRESS_ON -> moves.firstOrNull { it.ailment != null }
            DivePerk.PIERCE -> moves.firstOrNull { it.range == DiveRange.LINE }
            DivePerk.REACH -> moves.firstOrNull(::near)
            else -> null
        }?.name
    }

    fun swims(state: DiveState): Boolean = rank(state, DivePerk.SWIM) > 0

    fun pick(state: DiveState, perk: DivePerk): DiveState {
        if (perk !in choices(state)) return state
        val now = state.copy(perks = state.perks + perk, picks = state.picks - 1)
        return when (perk) {
            DivePerk.VIGOR -> now.copy(hero = now.hero.copy(hp = now.hero.hp + VIGOR_HP, maxHp = now.hero.maxHp + VIGOR_HP))
            DivePerk.PACK -> now.copy(bagSize = now.bagSize + 1)
            DivePerk.DEEP_PP -> now.copy(pp = now.pp.map { it + DEEP_USES })
            else -> now
        }
    }
}
