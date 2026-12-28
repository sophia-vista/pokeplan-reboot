package app.pokeplan.world

import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon

data class RegionGrade(val lift: Double, val ask: Double, val pay: Double) {
    val climbs: Boolean get() = lift > 0

    fun strength(rank: ExplorerRank): Double = lifted(Outcomes.recommended(rank).toDouble(), Outcomes.recommended(ExplorerRank.DIAMOND).toDouble()) * ask

    fun rate(rank: ExplorerRank): Double = lifted(FloorPay.POKE_PER_HOUR[rank.ordinal], FloorPay.POKE_PER_HOUR.last()) * pay

    private fun lifted(own: Double, top: Double): Double = own + (top - own) * lift

    companion object {
        val EVEN = RegionGrade(0.0, 1.0, 1.0)
    }
}

data class RegionPrice(val poke: Int, val met: Int)

object WorldRegions {
    const val VERSION = 1

    val START: List<WorldLayer> = listOf(WorldLayer.RESCUE, WorldLayer.KANTO)

    const val CHOICES = 2
    const val POKE_STEP = 10_000
    const val MET_STEP = 15

    const val ASK_FIRST = 0.7
    const val ASK_STEP = 0.06
    const val PAY_FIRST = 0.75
    const val PAY_STEP = 0.025
    const val LIFT = 0.5

    val starting: List<String> get() = START.map { it.id }

    fun open(data: WorldData): List<WorldLayer> = data.regions?.mapNotNull { WorldLayer.byId(it) } ?: WorldLayer.entries

    fun isOpen(data: WorldData, layer: WorldLayer): Boolean = data.regions?.contains(layer.id) ?: true

    fun closed(data: WorldData): List<WorldLayer> = WorldLayer.entries.filterNot { isOpen(data, it) }

    fun opened(data: WorldData): Int = data.regions?.let { it.size - START.size } ?: 0

    fun rights(data: WorldData): Int = if (data.regions == null) 0 else open(data).count { data.layerDone(it) } - opened(data)

    fun price(data: WorldData): RegionPrice = (opened(data) + 1).let { RegionPrice(POKE_STEP * it, MET_STEP * it) }

    fun offers(data: WorldData, roster: List<OwnedPokemon>): List<WorldLayer> {
        val waiting = roster.filter { it.heldItem != Items.EVERSTONE }.flatMap { p -> EvolutionTrialSites.open(p, data.evolutionTrials) }.mapNotNull { (_, site) -> Dungeons.byId(site.dungeonId)?.layer }.groupingBy { it }.eachCount()
        return closed(data).sortedByDescending { waiting[it] ?: 0 }.take(CHOICES)
    }

    fun needs(data: WorldData, roster: List<OwnedPokemon>, layer: WorldLayer, balance: Int): List<String> {
        val price = price(data)
        val offers = offers(data, roster)
        return buildList {
            if (rights(data) <= 0) add("Face the Guardian of ${unfaced(data)}")
            if (layer !in offers) add("Open ${offers.joinToString(" or ") { it.label }} first")
            if (data.discovered.size < price.met) add("Meet ${price.met} species, now ${data.discovered.size}")
            if (balance < price.poke) add("Bring ${price.poke} Poké, now $balance")
        }
    }

    private fun unfaced(data: WorldData): String = open(data).filterNot { data.layerDone(it) }.joinToString(" or ") { it.label }

    fun mayOpen(data: WorldData, roster: List<OwnedPokemon>, layer: WorldLayer, balance: Int): Boolean =
        !isOpen(data, layer) && needs(data, roster, layer, balance).isEmpty()

    fun unlock(data: WorldData, roster: List<OwnedPokemon>, layer: WorldLayer, balance: Int): WorldData? =
        if (!mayOpen(data, roster, layer, balance)) null else data.copy(regions = data.regions.orEmpty() + layer.id)

    fun step(data: WorldData, layer: WorldLayer): Int = data.regions?.let { (it.indexOf(layer.id) - START.size + 1).coerceAtLeast(0) } ?: 0

    fun grade(data: WorldData, layer: WorldLayer): RegionGrade {
        if (data.regions == null) return RegionGrade.EVEN
        val step = step(data, layer)
        return RegionGrade(if (step == 0) 0.0 else LIFT, ASK_FIRST + ASK_STEP * step, PAY_FIRST + PAY_STEP * step)
    }

    fun restarted(data: WorldData): WorldData {
        val home = Choices.expire(data, Long.MAX_VALUE).copy(
            xp = 0, gatherXp = 0, battleXp = 0, clears = emptyMap(), deepest = emptyMap(), guardianDone = false, layersDone = emptySet(),
            ladderWins = emptyMap(), legendClears = emptyMap(), missions = data.missions.filter { it.done }, offers = emptyList(), offerDay = 0,
            storyChapter = 0, seenRank = 0, seenChapters = emptyMap(), regions = starting,
        )
        return housed(home.copy(teams = data.teams.map { it.copy(expedition = null, last = "") }))
    }

    fun housed(data: WorldData): WorldData {
        if (data.regions == null) return data
        val open = buildSet {
            addAll(data.slotIds(Pursuit.EXPLORE))
            if (Pursuits.gatherOpen(data)) addAll(data.slotIds(Pursuit.GATHER))
            if (Pursuits.battleOpen(data)) addAll(data.slotIds(Pursuit.BATTLE))
        }
        return data.copy(teams = data.teams.map { if (it.id in open || it.expedition != null || data.raiding(it.id)) it else it.copy(members = emptyList()) })
    }
}
