package app.pokeplan.world

import app.pokeplan.core.pokemon.OwnedPokemon

class Missing(private val caught: Set<Int>, val forms: Set<String>) {
    fun form(layer: WorldLayer, speciesId: Int): Boolean = RegionalForms.missing(speciesId, layer, forms).isNotEmpty()

    fun lacks(layer: WorldLayer, speciesId: Int): Boolean = speciesId !in caught || form(layer, speciesId)

    fun at(dungeon: DungeonDef): List<Int> = Dungeons.finds(dungeon).filter { lacks(dungeon.layer, it) }

    fun inRegion(layer: WorldLayer): Int = Dungeons.of(layer).flatMap { at(it) }.distinct().size

    companion object {
        fun of(roster: List<OwnedPokemon>, finds: List<Find>, caught: Set<Int>): Missing = Missing(
            caught + finds.map { it.speciesId },
            (roster.filterNot { it.isShiny }.map { it.formIdentifier } + finds.mapNotNull { it.formIdentifier }).toSet(),
        )
    }
}
