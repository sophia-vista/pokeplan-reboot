package app.pokeplan.app

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.Region
import app.pokeplan.world.Dungeons
import app.pokeplan.world.DungeonDef
import app.pokeplan.world.Legends
import app.pokeplan.world.Missions
import app.pokeplan.world.WorldLayer

/**
 * Where a species can be found, for the Pokédex entry (the "Area" box of the games' Pokédexes).
 * A view over rules that already exist: the module regions' egg lists, WORLD's wild lists, rescue missions and legend quests.
 * It never reads the player's save, so it can say where to look for a species that is only seen.
 */
object DexLocations {
    /** One line of the box: [place] is the heading (a region or a WORLD layer), [how] says what to do there. */
    data class Spot(val place: String, val how: String)

    fun of(speciesId: Int): List<Spot> = eggSpots(speciesId) + questSpots(speciesId) + rescueSpots(speciesId) + wildSpots(speciesId)

    /** The module region whose list holds this species: every species is in exactly one, and no line is split. */
    fun moduleRegion(speciesId: Int): Region? = Region.entries.firstOrNull { it.isModule && Dex.regionDex(it).any { s -> s.id == speciesId } }

    private fun eggSpots(speciesId: Int): List<Spot> {
        val region = moduleRegion(speciesId) ?: return emptyList()
        val species = Dex.species(speciesId)
        if (species.isSpecial) return listOf(Spot(region.label, "Earned by quest"))
        val rarity = HatchRules.rarity(speciesId)?.let { " (${it.label})" }.orEmpty()
        val root = Dex.lineRoot(speciesId)
        val how = if (root == speciesId) "Hatches from an egg$rarity" else "Evolves from ${Dex.species(root).name}, which hatches from an egg$rarity"
        return listOf(Spot(region.label, how))
    }

    private fun questSpots(speciesId: Int): List<Spot> =
        Legends.all.filter { it.speciesId == speciesId }.map { q ->
            val place = Dungeons.byId(q.dungeonId)?.name ?: q.name
            val times = if (q.clears == 1) "once" else "${q.clears} times"
            Spot(q.layer.label, "Legend quest: clear $place $times" + if (q.afterGuardian) " after the story" else "")
        }

    private fun rescueSpots(speciesId: Int): List<Spot> =
        Missions.all.filter { it.rescued == speciesId }.map { m ->
            val layer = Missions.layerOf(m)
            Spot(layer.label, "Rescue mission: ${m.title}")
        }

    private fun wildSpots(speciesId: Int): List<Spot> =
        Dungeons.all
            .mapNotNull { d -> floorsIn(d, speciesId)?.let { d to it } }
            .groupBy({ it.first.layer }, { (d, floors) -> "${d.name}, $floors" })
            .toSortedMap(compareBy { it.ordinal })
            .map { (layer: WorldLayer, places) -> Spot(layer.label, places.joinToString("\n")) }

    /** The floors of [dungeon] where the species appears, as "floor 3" or "floors 3 to 9"; null when it never does. */
    private fun floorsIn(dungeon: DungeonDef, speciesId: Int): String? {
        val entries = dungeon.wild.filter { it.speciesId == speciesId }
        if (entries.isEmpty()) return null
        val from = entries.minOf { it.fromFloor }
        val to = entries.maxOf { minOf(it.toFloor, dungeon.floors) }
        return if (from >= to) "floor $from" else "floors $from to $to"
    }
}
