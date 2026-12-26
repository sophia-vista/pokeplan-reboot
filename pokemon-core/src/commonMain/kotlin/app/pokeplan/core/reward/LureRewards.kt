package app.pokeplan.core.reward

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.Lures

private val MARKS = listOf(50 to listOf(Lures.SHINY), 100 to listOf(Lures.SHINY, Lures.SPECIAL))

private val regionSpecies: Map<Region, List<Int>> by lazy {
    Lures.regions.associateWith { r -> Dex.regionDex(r).filter { !it.isSpecial }.map { it.id } }
}

fun RewardEngine.lureMilestones(state: PlayerState): Outcome {
    val caught = state.caught + state.pokemon.map { it.speciesId }
    var next = state
    val rewards = mutableListOf<Reward>()
    for ((region, species) in regionSpecies) {
        if (species.isEmpty()) continue
        val have = species.count { it in caught }
        for ((percent, items) in MARKS) {
            val mark = "${region.name}:$percent"
            if (mark in next.lureMarks || have * 100 < species.size * percent) continue
            next = next.copy(lureMarks = next.lureMarks + mark)
            for (item in items) {
                val (bag, extra) = next.inventory.addCapped(item, 1)
                next = next.copy(inventory = bag, coins = next.coins + extra)
                rewards += Reward.ItemDrop(item, 1)
            }
        }
    }
    return Outcome(next, rewards)
}
