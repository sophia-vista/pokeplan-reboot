package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.MoveCategory
import app.pokeplan.core.dex.MoveInfo
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.dex.PokemonType.BUG
import app.pokeplan.core.dex.PokemonType.DARK
import app.pokeplan.core.dex.PokemonType.DRAGON
import app.pokeplan.core.dex.PokemonType.ELECTRIC
import app.pokeplan.core.dex.PokemonType.FAIRY
import app.pokeplan.core.dex.PokemonType.FIGHTING
import app.pokeplan.core.dex.PokemonType.FIRE
import app.pokeplan.core.dex.PokemonType.FLYING
import app.pokeplan.core.dex.PokemonType.GHOST
import app.pokeplan.core.dex.PokemonType.GRASS
import app.pokeplan.core.dex.PokemonType.GROUND
import app.pokeplan.core.dex.PokemonType.ICE
import app.pokeplan.core.dex.PokemonType.NORMAL
import app.pokeplan.core.dex.PokemonType.POISON
import app.pokeplan.core.dex.PokemonType.PSYCHIC
import app.pokeplan.core.dex.PokemonType.ROCK
import app.pokeplan.core.dex.PokemonType.STEEL
import app.pokeplan.core.dex.PokemonType.WATER

enum class DiveRange(val title: String, val reach: Int) {
    FRONT("Front", 1), LUNGE("Lunge", 2), LINE("Line", 4), AROUND("Around", 1), ROOM("Room", 3),
}

enum class DiveAilment(val title: String, val turns: Int) { BURN("Burn", 3), POISON("Poison", 3), PARALYSE("Paralysed", 4) }

class DiveAttack(val id: Int, val name: String, val type: PokemonType, val power: Int, val range: DiveRange, val uses: Int, val ailment: DiveAilment?)

object DiveMoves {
    const val MOST = 4
    private const val LEVEL_CAP = 36
    private const val TACKLE = "tackle"

    private val room = setOf("swift", "heat-wave", "blizzard", "dazzling-gleam", "icy-wind", "disarming-voice")
    private val around = setOf("surf", "discharge", "earthquake", "magnitude", "bulldoze", "lava-plume", "sludge-wave", "struggle-bug")
    private val lunge = setOf("quick-attack", "aqua-jet", "mach-punch", "bullet-punch", "shadow-sneak", "ice-shard", "accelerock", "take-down", "pounce")
    private val skipped = setOf("self-destruct", "explosion", "dream-eater", "focus-punch", "future-sight", "last-resort", "snore", "belch")
    private val burns = setOf("ember", "flame-wheel", "fire-fang", "flamethrower", "incinerate", "heat-wave", "lava-plume", "fire-punch")
    private val poisons = setOf("poison-sting", "acid", "sludge", "poison-fang", "smog", "poison-tail", "cross-poison", "poison-jab")
    private val numbs = setOf("thunder-shock", "spark", "discharge", "nuzzle", "lick", "body-slam", "force-palm", "thunder-punch", "thunder-fang")

    private val strong: Map<PokemonType, Set<PokemonType>> = mapOf(
        FIRE to setOf(GRASS, ICE, BUG, STEEL),
        WATER to setOf(FIRE, GROUND, ROCK),
        ELECTRIC to setOf(WATER, FLYING),
        GRASS to setOf(WATER, GROUND, ROCK),
        ICE to setOf(GRASS, GROUND, FLYING, DRAGON),
        FIGHTING to setOf(NORMAL, ICE, ROCK, DARK, STEEL),
        POISON to setOf(GRASS, FAIRY),
        GROUND to setOf(FIRE, ELECTRIC, POISON, ROCK, STEEL),
        FLYING to setOf(GRASS, FIGHTING, BUG),
        PSYCHIC to setOf(FIGHTING, POISON),
        BUG to setOf(GRASS, PSYCHIC, DARK),
        ROCK to setOf(FIRE, ICE, FLYING, BUG),
        GHOST to setOf(PSYCHIC, GHOST),
        DRAGON to setOf(DRAGON),
        DARK to setOf(PSYCHIC, GHOST),
        STEEL to setOf(ICE, ROCK, FAIRY),
        FAIRY to setOf(FIGHTING, DRAGON, DARK),
    )

    private val weak: Map<PokemonType, Set<PokemonType>> = mapOf(
        NORMAL to setOf(ROCK, STEEL),
        FIRE to setOf(FIRE, WATER, ROCK, DRAGON),
        WATER to setOf(WATER, GRASS, DRAGON),
        ELECTRIC to setOf(ELECTRIC, GRASS, DRAGON),
        GRASS to setOf(FIRE, GRASS, POISON, FLYING, BUG, DRAGON, STEEL),
        ICE to setOf(FIRE, WATER, ICE, STEEL),
        FIGHTING to setOf(POISON, FLYING, PSYCHIC, BUG, FAIRY),
        POISON to setOf(POISON, GROUND, ROCK, GHOST),
        GROUND to setOf(GRASS, BUG),
        FLYING to setOf(ELECTRIC, ROCK, STEEL),
        PSYCHIC to setOf(PSYCHIC, STEEL),
        BUG to setOf(FIRE, FIGHTING, POISON, FLYING, GHOST, STEEL, FAIRY),
        ROCK to setOf(FIGHTING, GROUND, STEEL),
        GHOST to setOf(DARK),
        DRAGON to setOf(STEEL),
        DARK to setOf(FIGHTING, DARK, FAIRY),
        STEEL to setOf(FIRE, WATER, ELECTRIC, STEEL),
        FAIRY to setOf(FIRE, POISON, STEEL),
    )

    private val none: Map<PokemonType, PokemonType> = mapOf(
        NORMAL to GHOST, ELECTRIC to GROUND, FIGHTING to GHOST, POISON to STEEL, GROUND to FLYING, PSYCHIC to DARK, GHOST to NORMAL, DRAGON to FAIRY,
    )

    fun against(attack: PokemonType, defender: Int, sharp: Double = 1.4): Double =
        Dex.defaultForm(defender).types.fold(1.0) { so, type ->
            so * when {
                none[attack] == type -> 0.5
                type in strong[attack].orEmpty() -> sharp
                type in weak[attack].orEmpty() -> 0.7
                else -> 1.0
            }
        }

    fun attack(id: Int): DiveAttack? = Dex.move(id)?.let { move ->
        val power = move.power ?: 40
        val range = when (move.identifier) {
            in room -> DiveRange.ROOM
            in around -> DiveRange.AROUND
            in lunge -> DiveRange.LUNGE
            else -> if (move.category == MoveCategory.SPECIAL) DiveRange.LINE else DiveRange.FRONT
        }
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
