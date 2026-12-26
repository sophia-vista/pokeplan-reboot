package app.pokeplan.app

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.Region
import app.pokeplan.world.Dungeons
import app.pokeplan.world.DungeonDef
import app.pokeplan.world.Legends
import app.pokeplan.world.Missions

object DexLocations {
    data class Spot(val place: String, val how: String)

    fun of(speciesId: Int): List<Spot> = eggSpots(speciesId) + questSpots(speciesId) + rescueSpots(speciesId) + wildSpots(speciesId)

    fun moduleRegion(speciesId: Int): Region? = Region.entries.firstOrNull { it.isModule && Dex.regionDex(it).any { s -> s.id == speciesId } }

    fun method(region: Region): String = when (region) {
        Region.PLAN -> "hatches from a Focus Egg or Task Egg"
        Region.CARE -> "arrives through Care"
        Region.HEAL -> "is found with the Poké Radar"
        Region.MINT -> "is drawn by Gimmighoul coins"
        Region.BASE -> "visits your Secret Base"
        Region.LINK -> "is brought by Delibird mail or found in a Friend Safari"
        else -> "arrives in its own region"
    }

    private fun eggSpots(speciesId: Int): List<Spot> {
        val region = moduleRegion(speciesId) ?: return emptyList()
        val species = Dex.species(speciesId)
        if (species.isSpecial) return listOf(Spot(region.label, app.pokeplan.core.special.SpecialWays.wayOf(species.id)?.label ?: "A way of its own"))
        val rarity = HatchRules.rarity(speciesId)?.let { " (${it.label})" }.orEmpty()
        val root = Dex.lineRoot(speciesId)
        val method = method(region)
        val found = method.replaceFirstChar { it.uppercase() } + rarity
        val how = if (root == speciesId) found else "$found, or evolves from ${Dex.species(root).name}"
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
            .entries.sortedBy { it.key.ordinal }
            .map { (layer, places) -> Spot(layer.label, places.joinToString("\n")) }

    private fun floorsIn(dungeon: DungeonDef, speciesId: Int): String? {
        val entries = dungeon.wild.filter { it.speciesId == speciesId }
        if (entries.isEmpty()) return null
        val from = entries.minOf { it.fromFloor }
        val to = entries.maxOf { minOf(it.toFloor, dungeon.floors) }
        return if (from >= to) "floor $from" else "floors $from to $to"
    }
}
