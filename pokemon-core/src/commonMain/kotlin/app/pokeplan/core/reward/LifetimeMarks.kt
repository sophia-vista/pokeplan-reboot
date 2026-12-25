package app.pokeplan.core.reward

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.Items

enum class MarkKind { ACTIVE_DAYS, SPECIES, REGION }

data class LifetimeMark(val id: String, val kind: MarkKind, val label: String, val ribbon: String, val itemId: String, val target: Int = 0, val region: Region? = null) {
    fun progress(activeDays: Int, caught: Set<Int>): Pair<Int, Int> = when (kind) {
        MarkKind.ACTIVE_DAYS -> minOf(activeDays, target) to target
        MarkKind.SPECIES -> minOf(caught.size, target) to target
        MarkKind.REGION -> Dex.regionDex(region!!).let { dex -> dex.count { it.id in caught } to dex.size }
    }

    fun met(activeDays: Int, caught: Set<Int>): Boolean = progress(activeDays, caught).let { (done, needed) -> needed > 0 && done >= needed }
}

object LifetimeMarks {
    const val SPECIES_STEP = 100

    val days: List<LifetimeMark> = listOf(
        day(30, "effort", Items.LEVEL_CANDY),
        day(100, "best-friends", "lucky-egg"),
        day(250, "footprint", Items.NATURE_MINT),
        day(500, "legend", Items.ABILITY_CAPSULE),
        day(1000, "world", Items.BOTTLE_CAP),
    )

    val species: List<LifetimeMark> by lazy {
        (SPECIES_STEP..Dex.species.size step SPECIES_STEP).map {
            LifetimeMark("species-$it", MarkKind.SPECIES, "$it species caught", "national", Items.LEVEL_CANDY, it)
        }
    }

    val regions: List<LifetimeMark> = listOf(
        region(Region.PLAN, "champion"),
        region(Region.CARE, "sinnoh-champion"),
        region(Region.HEAL, "hoenn-champion"),
        region(Region.MINT, "royal"),
        region(Region.BASE, "country"),
        region(Region.LINK, "alola-champion"),
    )

    val all: List<LifetimeMark> by lazy { days + species + regions }

    private fun day(days: Int, ribbon: String, item: String) = LifetimeMark("days-$days", MarkKind.ACTIVE_DAYS, "$days active days", ribbon, item, days)

    private fun region(region: Region, ribbon: String) =
        LifetimeMark("region-${region.name.lowercase()}", MarkKind.REGION, "${region.label} complete", ribbon, Items.NATURE_MINT, region = region)
}

fun RewardEngine.lifetimeMark(state: PlayerState, mark: LifetimeMark): Outcome {
    val (inventory, overflow) = state.inventory.addCapped(mark.itemId, 1)
    return Outcome(state.copy(inventory = inventory, coins = state.coins + overflow), listOf(Reward.ItemDrop(mark.itemId, 1)))
}
