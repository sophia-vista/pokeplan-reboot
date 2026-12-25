package app.pokeplan.world

object Cloaks {
    const val BURMY = 412

    private val buildings = setOf(
        "pokemon-tower", "sprout-tower", "burned-tower", "tin-tower", "sky-tower", "sky-pillar", "hallowed-tower", "temporal-tower",
        "dragonspiral-tower", "old-chateau", "relic-castle", "n-castle", "power-plant", "lysandre-labs", "zero-lab", "energy-plant",
        "aether-paradise", "ancient-ruins", "ruins-of-alph", "celestica-ruins", "temple-of-sinnoh", "ultra-megalopolis",
    )

    private val sandy = setOf(
        "asado-desert", "dusty-bowl", "cave-of-origin", "spear-pillar", "cerulean-cave", "terminus-cave", "beach-cave",
        "waterfall-cave", "seafloor-cavern", "glacier-palace",
    )

    fun of(placeId: String): String? {
        if (Ladders.byId(placeId) != null || placeId in buildings) return "trash"
        val region = Dungeons.byId(placeId)?.region
        return if (placeId in sandy || region == WorldRegion.MOUNTAINS || region == WorldRegion.UNDERGROUND) "sandy" else null
    }
}
