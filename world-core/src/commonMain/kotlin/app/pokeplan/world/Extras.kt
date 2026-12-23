package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.MoveCategory
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlinx.serialization.Serializable
import kotlin.random.Random

object Fossils {
    const val REVIVE_COST = 500
    private const val SILVER_PERCENT = 6
    private const val GOLD_PERCENT = 12
    private const val Z_SILVER_PERCENT = 5
    private const val Z_GOLD_PERCENT = 10

    fun fromBox(tier: Int, owned: (String) -> Int, random: Random): List<String> {
        if (tier < 2) return emptyList()
        fun drop(all: Collection<String>, silver: Int, gold: Int): String? =
            if (random.nextInt(100) >= (if (tier >= 3) gold else silver)) null else all.filter { owned(it) == 0 }.ifEmpty { all.toList() }.random(random)
        return listOfNotNull(drop(Items.fossils.keys, SILVER_PERCENT, GOLD_PERCENT), drop(Items.zCrystals.keys, Z_SILVER_PERCENT, Z_GOLD_PERCENT))
    }
}

object Cooking {
    const val BERRIES = 3
    const val MEAL_FLOORS = 30
    const val XP_BONUS_PERCENT = 10
}

@Serializable
data class RaidRun(val layer: String, val startedAt: Long, val teams: List<Int>)

data class RaidDen(val layer: WorldLayer, val speciesId: Int, val strength: Int, val favoured: Set<PokemonType>)

data class RaidSpoils(val firstWin: Boolean, val speciesId: Int, val poke: Int, val boxTier: Int)

object Raids {
    const val MILLIS = 60L * 60 * 1000
    const val FIRST_POKE = 400
    const val LATER_POKE = 150

    private fun den(layer: WorldLayer, species: Int, strength: Int, vararg favoured: PokemonType) = RaidDen(layer, species, strength, favoured.toSet())

    val dens: List<RaidDen> = listOf(
        den(WorldLayer.RESCUE, 248, 150, PokemonType.FIGHTING, PokemonType.GROUND, PokemonType.WATER, PokemonType.GRASS),
        den(WorldLayer.EXPLORERS, 376, 200, PokemonType.FIRE, PokemonType.GROUND, PokemonType.GHOST, PokemonType.DARK),
        den(WorldLayer.KANTO, 143, 250, PokemonType.FIGHTING),
        den(WorldLayer.JOHTO, 208, 290, PokemonType.FIRE, PokemonType.WATER, PokemonType.FIGHTING, PokemonType.GROUND),
        den(WorldLayer.HOENN, 373, 330, PokemonType.ICE, PokemonType.DRAGON, PokemonType.FAIRY, PokemonType.ROCK),
        den(WorldLayer.SINNOH, 464, 370, PokemonType.WATER, PokemonType.GRASS, PokemonType.ICE, PokemonType.FIGHTING),
        den(WorldLayer.UNOVA, 635, 410, PokemonType.FAIRY, PokemonType.FIGHTING, PokemonType.ICE, PokemonType.BUG),
        den(WorldLayer.KALOS, 706, 440, PokemonType.ICE, PokemonType.DRAGON, PokemonType.FAIRY),
        den(WorldLayer.ALOLA, 784, 470, PokemonType.FAIRY, PokemonType.FLYING, PokemonType.PSYCHIC, PokemonType.ICE),
        den(WorldLayer.GALAR, 887, 500, PokemonType.ICE, PokemonType.GHOST, PokemonType.DARK, PokemonType.FAIRY),
        den(WorldLayer.PALDEA, 998, 530, PokemonType.FIGHTING, PokemonType.FIRE, PokemonType.ROCK, PokemonType.STEEL),
        den(WorldLayer.HISUI, 901, 560, PokemonType.WATER, PokemonType.GRASS, PokemonType.FIGHTING, PokemonType.ICE),
    )

    fun of(layer: WorldLayer): RaidDen = dens.first { it.layer == layer }

    fun free(data: WorldData): List<WorldTeam> = if (data.raid != null) emptyList() else data.teams.filter { it.expedition == null && it.members.isNotEmpty() }

    fun power(data: WorldData, roster: List<OwnedPokemon>, den: RaidDen): Int {
        val ids = free(data).flatMap { it.members }
        return Pursuits.power(ids.mapNotNull { id -> roster.firstOrNull { it.id == id } }, den.favoured).toInt()
    }

    fun start(data: WorldData, roster: List<OwnedPokemon>, layer: WorldLayer, now: Long): WorldData? {
        val den = of(layer)
        if (data.raid != null || free(data).isEmpty() || power(data, roster, den) < den.strength) return null
        return data.copy(raid = RaidRun(layer.id, now, free(data).map { it.id }))
    }

    fun claim(data: WorldData, now: Long): Pair<WorldData, RaidSpoils>? {
        val run = data.raid ?: return null
        if (now - run.startedAt < MILLIS) return null
        val den = dens.firstOrNull { it.layer.id == run.layer } ?: return data.copy(raid = null) to RaidSpoils(false, 0, 0, 0)
        val first = den.layer.id !in data.raidsWon
        val spoils = RaidSpoils(first, den.speciesId, if (first) FIRST_POKE else LATER_POKE, if (first) 3 else 2)
        val finds = if (first) data.finds + Find(den.speciesId, "tiny-woods", 1, now) else data.finds
        val next = data.copy(
            raid = null, raidsWon = data.raidsWon + den.layer.id, raidWins = data.raidWins + (den.layer.id to maxOf(data.raidWins[den.layer.id] ?: 0, if (first) 0 else 1) + 1), finds = finds, pokeEarned = data.pokeEarned + spoils.poke,
            discovered = data.discovered + den.speciesId, treasure = data.treasure + (spoils.boxTier to (data.treasure[spoils.boxTier] ?: 0) + 1),
        )
        return next to spoils
    }
}

enum class ContestKind(val label: String, val types: Set<PokemonType>) {
    COOL("Cool", setOf(PokemonType.FIRE, PokemonType.ELECTRIC, PokemonType.DRAGON, PokemonType.FLYING, PokemonType.DARK)),
    BEAUTY("Beauty", setOf(PokemonType.WATER, PokemonType.ICE, PokemonType.GRASS)),
    CUTE("Cute", setOf(PokemonType.NORMAL, PokemonType.FAIRY)),
    SMART("Smart", setOf(PokemonType.PSYCHIC, PokemonType.GHOST, PokemonType.POISON, PokemonType.BUG)),
    TOUGH("Tough", setOf(PokemonType.FIGHTING, PokemonType.ROCK, PokemonType.GROUND, PokemonType.STEEL)),
}

data class ContestTurn(val move: String, val hearts: List<Int>)

data class ContestShow(val rank: Int, val rivals: List<Int>, val turns: List<ContestTurn>) {
    val totals: List<Int> get() = (0..rivals.size).map { i -> turns.sumOf { it.hearts[i] } }
    val won: Boolean get() = totals.first() >= totals.drop(1).max()
}

object Contests {
    val RANKS = listOf("Normal", "Great", "Ultra", "Master")
    private val PRIZES = listOf(100, 200, 300, 500)
    const val TURNS = 5
    private val rivalPool = listOf(25, 35, 39, 52, 113, 133, 172, 175, 300, 311, 312, 351, 417, 427, 572)

    fun rank(data: WorldData, kind: ContestKind): Int = data.ribbons[kind.name] ?: 0

    fun show(data: WorldData, kind: ContestKind, entrant: OwnedPokemon, seed: Long): ContestShow {
        val rank = rank(data, kind).coerceAtMost(RANKS.lastIndex)
        val random = Random(seed * 31 + kind.ordinal)
        val moves = entrant.activeMoves
        val best = moves.sortedByDescending { it.type in kind.types }
        var last = ""
        val turns = (0 until TURNS).map { turn ->
            val move = best.getOrNull(turn % best.size.coerceAtLeast(1))
            val name = move?.name ?: "Struggle"
            val fits = move != null && move.type in kind.types
            val mine = (1 + (if (fits) 2 else 0) + entrant.level / 25 + random.nextInt(2) - (if (name == last) 1 else 0)).coerceAtLeast(1)
            last = name
            ContestTurn(name, listOf(mine) + List(3) { rank + 1 + random.nextInt(3) })
        }
        return ContestShow(rank, rivalPool.shuffled(random).take(3), turns)
    }

    fun prize(data: WorldData, kind: ContestKind, show: ContestShow): Int =
        if (show.won && rank(data, kind) == show.rank && rank(data, kind) < RANKS.size) PRIZES[show.rank] else 0

    fun awarded(data: WorldData, kind: ContestKind, show: ContestShow): WorldData {
        val poke = prize(data, kind, show)
        return if (poke == 0) data else data.copy(ribbons = data.ribbons + (kind.name to show.rank + 1), pokeEarned = data.pokeEarned + poke)
    }
}

data class AthlonEvent(val name: String, val stat: String, val scores: List<Int>) {
    val total: Int get() = scores.sum()
}

object Pokeathlon {
    const val ENTRANTS = 3
    val MEDALS = listOf("Bronze", "Silver", "Gold")
    val MARKS = listOf(700, 950, 1200)
    private val PRIZES = listOf(200, 400, 800)

    fun events(team: List<OwnedPokemon>): List<AthlonEvent> = listOf(
        AthlonEvent("Hurdle Dash", "Speed", team.map { it.form.stats.speed + it.level }),
        AthlonEvent("Block Smash", "Attack", team.map { it.form.stats.attack + it.level }),
        AthlonEvent("Snow Throw", "Special Attack", team.map { it.form.stats.spAttack + it.level }),
    )

    fun medalFor(total: Int): Int = MARKS.count { total >= it }

    fun prize(data: WorldData, total: Int): Int = (data.medal until medalFor(total)).sumOf { PRIZES[it] }

    fun awarded(data: WorldData, total: Int): WorldData =
        if (medalFor(total) <= data.medal) data else data.copy(medal = medalFor(total), pokeEarned = data.pokeEarned + prize(data, total))
}
