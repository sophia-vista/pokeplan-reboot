package app.pokeplan.world

import kotlin.random.Random

enum class DivePerk(val title: String, val does: String, val most: Int) {
    VIGOR("Vigor", "10 more health", 5),
    POWER("Power", "2 more damage", 5),
    FOCUS("Focus", "Your own type hits harder", 2),
    DEEP_PP("Deep PP", "2 more uses for each move", 2),
    REACH("Reach", "Line and Room moves go further", 2),
    LEECH("Leech", "Heal 4 when a foe faints", 3),
    THORNS("Thorns", "Foes that hit you take 3", 3),
    SNACK("Snack", "Your belly falls slower", 2),
    MEND("Mend", "Health comes back faster", 1),
    PACK("Pack", "1 more bag space", 2),
}

object DivePerks {
    const val VIGOR_HP = 10
    const val POWER_DAMAGE = 2
    const val FOCUS_SHARE = 0.25
    const val DEEP_USES = 2
    const val LEECH_HP = 4
    const val THORN_DAMAGE = 3
    private const val CHOICES = 3

    fun rank(state: DiveState, perk: DivePerk): Int = state.perks.count { it == perk }

    fun waiting(state: DiveState): Boolean = choices(state).isNotEmpty()

    fun choices(state: DiveState): List<DivePerk> =
        if (state.picks <= 0 || state.status != DiveStatus.PLAYING) emptyList()
        else DivePerk.entries.filter { rank(state, it) < it.most }.shuffled(Random(state.seed * 71 + state.perks.size)).take(CHOICES)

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
