package app.pokeplan.world

import app.pokeplan.core.pokemon.Items

data class DigExhibit(val species: Int, val fossils: List<DigFind>)

object Museum {
    const val PIECES = 3
    const val REWARD = 50

    val exhibits: List<DigExhibit> by lazy {
        fun find(item: String) = DigFind.entries.first { it.item == item }
        Items.fossils.map { (item, species) -> DigExhibit(species, listOf(find(item))) } +
            Items.fossilPairs.map { (halves, species) -> DigExhibit(species, listOf(find(halves.first), find(halves.second))) }
    }

    fun pieces(progress: DigProgress, exhibit: DigExhibit): Int =
        exhibit.fossils.sumOf { (progress.finds[it] ?: 0).coerceAtMost(PIECES) }

    fun needed(exhibit: DigExhibit): Int = exhibit.fossils.size * PIECES

    fun complete(progress: DigProgress, exhibit: DigExhibit): Boolean = pieces(progress, exhibit) == needed(exhibit)

    fun reward(progress: DigProgress): DigProgress {
        val fresh = exhibits.filter { it.species !in progress.shown && complete(progress, it) }
        return if (fresh.isEmpty()) progress
        else progress.copy(spheres = progress.spheres + fresh.size * REWARD, shown = progress.shown + fresh.map { it.species })
    }
}

enum class DigMod(val label: String, val detail: String, val bonus: Int) {
    THIN("Thin walls", "Walls hold less", 50),
    ALONE("No helpers", "Go down by yourself", 50),
    ROCKY("Heavy rock", "Much more solid rock", 25),
}

object DeepSeam {
    const val OPENS_AT = 10
    const val DEPTH = 9
    const val GIANT_WALL = 3
    const val GIANT = 486

    fun open(progress: DigProgress): Boolean = progress.best >= OPENS_AT

    fun plates(progress: DigProgress): Pair<Int, Int> {
        val all = DigFind.entries.filter { it.sort == DigSort.PLATE }
        return all.count { it in progress.finds } to all.size
    }

    fun giantStirs(progress: DigProgress): Boolean = !progress.giant && plates(progress).let { it.first == it.second }

    fun wakes(progress: DigProgress, state: DigState): Boolean =
        state.deep && state.status == DigStatus.CLEARED && state.wall >= GIANT_WALL && giantStirs(progress)
}

object SecretBase {
    const val COLUMNS = 4
    const val ROWS = 3
    const val SPOTS = COLUMNS * ROWS

    fun place(progress: DigProgress, spot: Int, find: DigFind?): DigProgress = when {
        spot !in 0 until SPOTS -> progress
        find == null -> progress.copy(base = progress.base - spot)
        find !in progress.finds -> progress
        else -> progress.copy(base = progress.base.filterValues { it != find } + (spot to find))
    }
}
