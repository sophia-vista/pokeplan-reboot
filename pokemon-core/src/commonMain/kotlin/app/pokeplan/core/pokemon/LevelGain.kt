package app.pokeplan.core.pokemon

import app.pokeplan.core.dex.MoveInfo

data class StatChange(val stat: Stat, val before: Int, val after: Int)

data class LevelGain(val levels: Int, val stats: List<StatChange>, val learned: List<MoveInfo>, val learnable: List<MoveInfo>) {
    companion object {
        fun between(before: OwnedPokemon, after: OwnedPokemon): LevelGain {
            val old = before.stats.values
            val new = after.stats.values
            val natural = after.moves.isEmpty()
            val had = (if (natural) before.activeMoves else Moveset.learnable(before)).map { it.id }.toSet()
            val has = if (natural) after.activeMoves else Moveset.learnable(after)
            val fresh = has.filter { it.id !in had }
            return LevelGain(
                levels = after.level - before.level,
                stats = Stat.entries.mapIndexedNotNull { i, stat -> StatChange(stat, old[i], new[i]).takeIf { old[i] != new[i] } },
                learned = if (natural) fresh else emptyList(),
                learnable = if (natural) emptyList() else fresh,
            )
        }
    }
}
