package app.pokeplan.world

import app.pokeplan.core.dex.Dex

object DiveStats {
    private const val LOW = 40
    private const val HIGH = 100
    private const val MOST_LEVEL = 100

    private fun stats(species: Int) = Dex.defaultForm(species).stats

    private fun grown(base: Int, level: Int) = 6 + base.coerceIn(LOW, HIGH) / 10 + (level - 1) * base.coerceIn(LOW, HIGH) / 60

    fun attack(species: Int, level: Int): Int = stats(species).let { grown(maxOf(it.attack, it.spAttack), level) }

    fun defense(species: Int, level: Int): Int = stats(species).let { grown((it.defense + it.spDefense) / 2, level) }

    fun heroHp(species: Int, level: Int): Int = stats(species).hp.coerceIn(LOW, HIGH).let { 24 + it / 4 + (level - 1) * (2 + it / 40) }

    fun foeHp(species: Int, level: Int): Int = 2 + stats(species).hp.coerceIn(LOW, HIGH) / 8 + 2 * level

    fun foeExp(level: Int): Int = 4 + 2 * level

    private fun needed(level: Int): Int = (level - 1) * (10 + 3 * level)

    fun level(exp: Int): Int = (2..MOST_LEVEL).firstOrNull { exp < needed(it) }?.minus(1) ?: MOST_LEVEL

    fun damage(attack: Int, power: Int, defense: Int, level: Double): Double {
        val base = (attack + power - defense) / 8.0 + level
        return (0.05 * base * base + 2 * base - defense + 10).coerceAtLeast(1.0)
    }
}
