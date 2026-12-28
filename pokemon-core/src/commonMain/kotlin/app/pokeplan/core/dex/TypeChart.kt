package app.pokeplan.core.dex

import app.pokeplan.core.dex.PokemonType.*

enum class Effectiveness { IMMUNE, NOT_VERY, NEUTRAL, SUPER }

enum class TypeStrength(val superEffective: Double, val notVery: Double, val noEffect: Double) {
    RESCUE_BASE(1.5, 0.9, 0.5),
    GUILD_EXPEDITION(1.4, 0.7, 0.5),
    STADIUM_LEAGUE(2.0, 0.6, 0.3),
    BATTLE_MAISON(2.0, 0.5, 0.25);

    fun of(move: PokemonType, defenders: List<PokemonType>): Double = defenders.fold(1.0) { total, type ->
        total * when (TypeChart.against(move, type)) {
            Effectiveness.SUPER -> superEffective
            Effectiveness.NOT_VERY -> notVery
            Effectiveness.IMMUNE -> noEffect
            Effectiveness.NEUTRAL -> 1.0
        }
    }
}

object TypeChart {
    private class Row(val strong: Set<PokemonType> = emptySet(), val weak: Set<PokemonType> = emptySet(), val none: Set<PokemonType> = emptySet())

    private val rows: Map<PokemonType, Row> = mapOf(
        NORMAL to Row(weak = setOf(ROCK, STEEL), none = setOf(GHOST)),
        FIRE to Row(strong = setOf(GRASS, ICE, BUG, STEEL), weak = setOf(FIRE, WATER, ROCK, DRAGON)),
        WATER to Row(strong = setOf(FIRE, GROUND, ROCK), weak = setOf(WATER, GRASS, DRAGON)),
        GRASS to Row(strong = setOf(WATER, GROUND, ROCK), weak = setOf(FIRE, GRASS, POISON, FLYING, BUG, DRAGON, STEEL)),
        ELECTRIC to Row(strong = setOf(WATER, FLYING), weak = setOf(GRASS, ELECTRIC, DRAGON), none = setOf(GROUND)),
        ICE to Row(strong = setOf(GRASS, GROUND, FLYING, DRAGON), weak = setOf(FIRE, WATER, ICE, STEEL)),
        FIGHTING to Row(strong = setOf(NORMAL, ICE, ROCK, DARK, STEEL), weak = setOf(POISON, FLYING, PSYCHIC, BUG, FAIRY), none = setOf(GHOST)),
        POISON to Row(strong = setOf(GRASS, FAIRY), weak = setOf(POISON, GROUND, ROCK, GHOST), none = setOf(STEEL)),
        GROUND to Row(strong = setOf(FIRE, ELECTRIC, POISON, ROCK, STEEL), weak = setOf(GRASS, BUG), none = setOf(FLYING)),
        FLYING to Row(strong = setOf(GRASS, FIGHTING, BUG), weak = setOf(ELECTRIC, ROCK, STEEL)),
        PSYCHIC to Row(strong = setOf(FIGHTING, POISON), weak = setOf(PSYCHIC, STEEL), none = setOf(DARK)),
        BUG to Row(strong = setOf(GRASS, PSYCHIC, DARK), weak = setOf(FIRE, FIGHTING, POISON, FLYING, GHOST, STEEL, FAIRY)),
        ROCK to Row(strong = setOf(FIRE, ICE, FLYING, BUG), weak = setOf(FIGHTING, GROUND, STEEL)),
        GHOST to Row(strong = setOf(PSYCHIC, GHOST), weak = setOf(DARK), none = setOf(NORMAL)),
        DRAGON to Row(strong = setOf(DRAGON), weak = setOf(STEEL), none = setOf(FAIRY)),
        DARK to Row(strong = setOf(PSYCHIC, GHOST), weak = setOf(FIGHTING, DARK, FAIRY)),
        STEEL to Row(strong = setOf(ICE, ROCK, FAIRY), weak = setOf(FIRE, WATER, ELECTRIC, STEEL)),
        FAIRY to Row(strong = setOf(FIGHTING, DRAGON, DARK), weak = setOf(FIRE, POISON, STEEL)),
    )

    fun against(move: PokemonType, defender: PokemonType): Effectiveness {
        val row = rows.getValue(move)
        return when (defender) {
            in row.strong -> Effectiveness.SUPER
            in row.weak -> Effectiveness.NOT_VERY
            in row.none -> Effectiveness.IMMUNE
            else -> Effectiveness.NEUTRAL
        }
    }

    fun strongAgainst(move: PokemonType, defender: PokemonType): Boolean = against(move, defender) == Effectiveness.SUPER
}
