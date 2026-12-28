package app.pokeplan.core.pokemon

object PartyBest {
    private fun counts(p: OwnedPokemon): Boolean = p.inParty && !PartyIds.isPerson(p.partyId)

    fun level(pokemon: Collection<OwnedPokemon>): Int? = pokemon.filter(::counts).maxOfOrNull { it.level }

    internal val first: Comparator<OwnedPokemon> =
        compareByDescending<OwnedPokemon> { counts(it) }.thenByDescending { it.level }.thenBy { it.id }

    internal fun after(best: Int?, raised: OwnedPokemon): Int? = if (counts(raised)) maxOf(best ?: 0, raised.level) else best
}

data class LevelRaise(val before: OwnedPokemon, val after: OwnedPokemon) {
    val candies: Int get() = after.totalCandies - before.totalCandies
}

class LevelPlan private constructor(val level: Int, val raises: List<LevelRaise>, val already: List<OwnedPokemon>) {
    val candies: Int = raises.sumOf { it.candies }

    fun sameAs(other: LevelPlan): Boolean =
        level == other.level && candies == other.candies && raises.map { it.before.id to it.before.level } == other.raises.map { it.before.id to it.before.level }

    companion object {
        const val LOWEST = 2

        fun of(pokemon: List<OwnedPokemon>, chosen: Set<String>, level: Int): LevelPlan {
            val (rising, already) = pokemon.filter { it.id in chosen }.partition { it.level < level }
            var best = PartyBest.level(pokemon)
            val raises = rising.sortedWith(PartyBest.first).map { p ->
                LevelRaise(p, p.raisedTo(level, best ?: p.level)).also { best = PartyBest.after(best, it.after) }
            }
            return LevelPlan(level, raises, already)
        }

        fun highest(pokemon: List<OwnedPokemon>, chosen: Set<String>, candies: Int): Int? {
            val lowest = pokemon.filter { it.id in chosen }.minOfOrNull { it.level } ?: return null
            var low = lowest
            var high = CandyRules.MAX_LEVEL
            while (low < high) {
                val middle = (low + high + 1) / 2
                if (of(pokemon, chosen, middle).candies <= candies) low = middle else high = middle - 1
            }
            return low.takeIf { it > lowest }
        }
    }
}
