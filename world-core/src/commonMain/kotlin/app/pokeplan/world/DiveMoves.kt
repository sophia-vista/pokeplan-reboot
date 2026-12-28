package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Effectiveness
import app.pokeplan.core.dex.MoveCategory
import app.pokeplan.core.dex.MoveInfo
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.dex.TypeChart
import app.pokeplan.world.grid.REGULAR

enum class DiveRange(val title: String, val reach: Int, val cutsCorners: Boolean = false) {
    FRONT("Front", 1), CORNER("Front", 1, true), NEAR("2 ahead", 2), LINE("Line", 10, true), AROUND("Around", 1), ROOM("Room", 1),
}

enum class DiveAilment(val title: String, val turns: Int) { BURN("Burn", 3), POISON("Poison", 3), PARALYSE("Paralysed", 4) }

class DiveAttack(val id: Int, val name: String, val type: PokemonType, val power: Int, val range: DiveRange, val uses: Int, val ailment: DiveAilment?)

object DiveMoves {
    const val MOST = 4
    private const val LEVEL_CAP = 36
    private const val TACKLE = "tackle"

    private val ranges: Map<Int, DiveRange> by lazy {
        DIVE_RANGE_TABLE.trim().lines().flatMap { line ->
            val words = line.split(' ')
            words.drop(1).map { it.toInt() to DiveRange.valueOf(words.first()) }
        }.toMap()
    }

    private val skipped = setOf("self-destruct", "explosion", "dream-eater", "focus-punch", "future-sight", "last-resort", "snore", "belch")
    private val burns = setOf("ember", "flame-wheel", "fire-fang", "flamethrower", "incinerate", "heat-wave", "lava-plume", "fire-punch")
    private val poisons = setOf("poison-sting", "acid", "sludge", "poison-fang", "smog", "poison-tail", "cross-poison", "poison-jab")
    private val numbs = setOf("thunder-shock", "spark", "discharge", "nuzzle", "lick", "body-slam", "force-palm", "thunder-punch", "thunder-fang")

    fun against(attack: PokemonType, defender: Int, sharp: Double = 1.4): Double =
        Dex.defaultForm(defender).types.fold(1.0) { so, type ->
            so * when (TypeChart.against(attack, type)) {
                Effectiveness.IMMUNE -> 0.5
                Effectiveness.SUPER -> sharp
                Effectiveness.NOT_VERY -> 0.7
                Effectiveness.NEUTRAL -> 1.0
            }
        }

    fun strength(move: Int, defender: Int): Double = if (move == REGULAR) 1.0 else Dex.move(move)?.let { against(it.type, defender) } ?: 1.0

    fun attack(id: Int): DiveAttack? = Dex.move(id)?.let { move ->
        val power = move.power ?: 40
        val range = ranges[id] ?: if (move.category == MoveCategory.SPECIAL) DiveRange.CORNER else DiveRange.FRONT
        val ailment = when (move.identifier) {
            in burns -> DiveAilment.BURN
            in poisons -> DiveAilment.POISON
            in numbs -> DiveAilment.PARALYSE
            else -> null
        }
        DiveAttack(move.id, move.name, move.type, power, range, if (power <= 50) 6 else if (power <= 70) 5 else 3, ailment)
    }

    fun known(species: Int): List<Int> {
        val types = Dex.defaultForm(species).types
        val ranked = Dex.learnset(species).levelUp.filter { it.second <= LEVEL_CAP }.mapNotNull { Dex.move(it.first) }.distinctBy { it.id }
            .filter { it.category != MoveCategory.STATUS && (it.power ?: 0) in 1..95 && it.identifier !in skipped }
            .sortedWith(compareByDescending<MoveInfo> { it.type in types }.thenByDescending { minOf(it.power ?: 0, 70) }.thenBy { it.id })
        val varied = ranked.distinctBy { it.type }.take(MOST)
        val filled = (varied + ranked.filter { it !in varied }).take(MOST)
        return filled.map { it.id }.ifEmpty { listOfNotNull(Dex.move(TACKLE)?.id) }
    }

    fun signature(species: Int): Int = known(species).first()
}
