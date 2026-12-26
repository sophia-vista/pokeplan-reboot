package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.MoveCategory
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.dex.MoveInfo
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.special.SpecialWays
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

object Picnic {
    const val BERRIES = 4
}

object Cooking {
    const val BERRIES = 3
    const val MEAL_FLOORS = 30
    const val XP_BONUS_PERCENT = 10
    const val BIG_BERRIES = 6
    const val BIG_MEAL_FLOORS = 60

    fun berries(big: Boolean): Int = if (big) BIG_BERRIES else BERRIES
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

    fun free(data: WorldData): List<WorldTeam> = if (data.raid != null) emptyList() else data.teams.filter { it.expedition == null && it.members.isNotEmpty() && !data.raiding(it.id) }

    fun power(data: WorldData, roster: List<OwnedPokemon>, den: RaidDen): Int {
        val ids = free(data).flatMap { it.members }
        val there = ids.mapNotNull { id -> roster.firstOrNull { it.id == id } }
        return (Pursuits.power(there, den.favoured, data.transforms[WorldData.RAID_KEY]) * data.boost(there)).toInt()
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

object MaxLair {
    const val MILLIS = 24L * 60 * 60 * 1000

    fun free(data: WorldData): List<WorldTeam> = if (data.lair != null) emptyList() else data.teams.filter { it.expedition == null && it.members.isNotEmpty() && !data.raiding(it.id) }

    fun power(data: WorldData, roster: List<OwnedPokemon>): Int {
        val there = free(data).flatMap { it.members }.mapNotNull { id -> roster.firstOrNull { it.id == id } }
        return (Pursuits.power(there, emptySet()) * data.boost(there)).toInt()
    }

    fun returnsAt(data: WorldData): Long = if (data.lairAt == 0L) 0 else data.lairAt + SpecialWays.LAIR_RETURN_DAYS * MILLIS

    fun start(data: WorldData, roster: List<OwnedPokemon>, now: Long): WorldData? {
        if (data.lair != null || now < returnsAt(data) || free(data).isEmpty() || power(data, roster) < SpecialWays.LAIR_POWER) return null
        return data.copy(lair = RaidRun("max-lair", now, free(data).map { it.id }))
    }

    fun claim(data: WorldData, now: Long): WorldData? {
        val run = data.lair ?: return null
        return if (now - run.startedAt < MILLIS) null else data.copy(lair = null, lairAt = now)
    }
}

enum class ContestKind(val label: String, val types: Set<PokemonType>) {
    COOL("Cool", setOf(PokemonType.FIRE, PokemonType.ELECTRIC, PokemonType.DRAGON, PokemonType.FLYING, PokemonType.DARK)),
    BEAUTY("Beauty", setOf(PokemonType.WATER, PokemonType.ICE, PokemonType.GRASS)),
    CUTE("Cute", setOf(PokemonType.NORMAL, PokemonType.FAIRY)),
    SMART("Smart", setOf(PokemonType.PSYCHIC, PokemonType.GHOST, PokemonType.POISON, PokemonType.BUG)),
    TOUGH("Tough", setOf(PokemonType.FIGHTING, PokemonType.ROCK, PokemonType.GROUND, PokemonType.STEEL)),
}

data class ContestTurn(val move: String, val hearts: List<Int>, val fitting: Boolean = false, val combo: Boolean = false, val jammed: Boolean = false)

data class ContestShow(val rank: Int, val rivals: List<Int>, val turns: List<ContestTurn>, val seed: Long = 0) {
    val totals: List<Int> get() = (0..rivals.size).map { i -> turns.sumOf { it.hearts[i] } }
    val over: Boolean get() = turns.size >= Contests.TURNS
    val won: Boolean get() = over && totals.first() >= totals.drop(1).max()
}

data class ContestPrize(val poke: Int, val first: Boolean, val candy: Boolean)

object Contests {
    val RANKS = listOf("Normal", "Great", "Ultra", "Master")
    private val FIRSTS = listOf(200, 400, 600, 1_000)
    const val TURNS = 5
    private val rivalPool = listOf(25, 35, 39, 52, 113, 133, 172, 175, 300, 311, 312, 351, 417, 427, 572)

    fun rank(data: WorldData, kind: ContestKind): Int = data.ribbons[kind.name] ?: 0

    fun rank(data: WorldData, kind: ContestKind, entrantId: String): Int = data.honours[entrantId]?.ribbons?.get(kind.name) ?: 0

    fun start(data: WorldData, kind: ContestKind, entrantId: String, seed: Long, species: Int = 0): ContestShow {
        val rank = rank(data, kind, entrantId).coerceAtMost(RANKS.lastIndex)
        return ContestShow(rank, rivalPool.filter { it != species }.shuffled(Random(seed * 31 + kind.ordinal)).take(3), emptyList(), seed)
    }

    fun fits(kind: ContestKind, move: MoveInfo): Boolean = move.type in kind.types

    fun combo(show: ContestShow, kind: ContestKind, move: MoveInfo): Boolean =
        fits(kind, move) && show.turns.lastOrNull()?.let { it.fitting && it.move != move.name } == true

    fun repeats(show: ContestShow, move: MoveInfo): Boolean = show.turns.lastOrNull()?.move == move.name

    fun steady(move: MoveInfo): Boolean = move.category == MoveCategory.STATUS

    fun play(show: ContestShow, kind: ContestKind, entrant: OwnedPokemon, choice: Int): ContestShow {
        if (show.over) return show
        val move = entrant.activeMoves.getOrNull(choice)
        val random = Random(show.seed * 131 + show.turns.size)
        val fitting = move != null && fits(kind, move)
        val combo = move != null && combo(show, kind, move)
        val repeated = move != null && repeats(show, move)
        val jammed = random.nextInt(4) == 0 && !(move != null && steady(move))
        val mine = (1 + (if (fitting) 2 else 0) + entrant.level / 25 + (if (combo) 1 else 0) - (if (repeated) 2 else 0) - (if (jammed) 2 else 0)).coerceAtLeast(0)
        val others = List(show.rivals.size) { show.rank + 1 + random.nextInt(3) }
        return show.copy(turns = show.turns + ContestTurn(move?.name ?: "Struggle", listOf(mine) + others, fitting, combo, jammed))
    }

    fun prize(data: WorldData, kind: ContestKind, entrantId: String, show: ContestShow): ContestPrize? {
        if (!show.won || rank(data, kind, entrantId) != show.rank) return null
        val first = rank(data, kind) == show.rank
        return ContestPrize(100 * (show.rank + 1) + if (first) FIRSTS[show.rank] else 0, first, first && show.rank == RANKS.lastIndex)
    }

    fun awarded(data: WorldData, kind: ContestKind, entrantId: String, show: ContestShow): WorldData {
        val prize = prize(data, kind, entrantId, show) ?: return data
        return data.honour(listOf(entrantId)) { it.copy(ribbons = it.ribbons + (kind.name to show.rank + 1)) }.copy(
            ribbons = data.ribbons + (kind.name to maxOf(rank(data, kind), show.rank + 1)),
            items = if (prize.candy) data.items + (Items.RARE_CANDY to (data.items[Items.RARE_CANDY] ?: 0) + 1) else data.items,
            pokeEarned = data.pokeEarned + prize.poke,
        )
    }
}

enum class Course(val label: String, val event: String, val stat: String, val help: String) {
    SPEED("Speed", "Hurdle Dash", "Speed", "Tap Jump just before each hurdle. A trip costs time."),
    POWER("Power", "Block Smash", "Attack", "Tap fast to break blocks. Swap in a teammate when one tires."),
    SKILL("Skill", "Snow Throw", "Sp. Atk", "Tap a target to throw. The middle counts most."),
    STAMINA("Stamina", "Relay Run", "HP", "Swap before a runner tires."),
    JUMP("Jump", "Lamp Jump", "Sp. Def", "Tap as soon as the lamp lights.");

    fun base(p: OwnedPokemon): Int = p.form.stats.let {
        when (this) {
            SPEED -> it.speed
            POWER -> it.attack
            SKILL -> it.spAttack
            STAMINA -> it.hp
            JUMP -> it.spDefense
        }
    }
}

data class CourseResult(val scores: List<Int>, val total: Int, val rivals: List<Int>, val medals: List<Int>) {
    val place: Int get() = 1 + rivals.count { it > total }
}

object Pokeathlon {
    const val ENTRANTS = 3
    const val ON_THEIR_OWN = 0.5
    const val MAX_STARS = 5
    val MEDALS = listOf("Bronze", "Silver", "Gold")
    val MARKS = listOf(200, 300, 380)
    val TEAM_MARKS = listOf(600, 900, 1_140)
    private val PRIZES = listOf(400, 800, 1_600)
    private val rivalTeams = listOf("Team Persian", "Team Pidgeot", "Team Azumarill", "Team Ledian", "Team Furret", "Team Raticate")

    fun rivalNames(seed: Long): List<String> = rivalTeams.shuffled(Random(seed)).take(3)

    fun stars(course: Course, p: OwnedPokemon, fed: Boolean = false): Int = (course.base(p) / 30 + if (fed) 1 else 0).coerceIn(1, MAX_STARS)

    fun score(course: Course, p: OwnedPokemon, performance: Double, fed: Boolean = false): Int =
        ((stars(course, p, fed) * 50 + p.level / 2) * (0.5 + performance.coerceIn(0.0, 1.0))).toInt()

    fun run(course: Course, team: List<OwnedPokemon>, performance: Double, seed: Long, fed: Set<String> = emptySet()): CourseResult {
        val scores = team.map { score(course, it, performance, it.id in fed) }
        val random = Random(seed * 17 + course.ordinal)
        val rivals = List(3) { 450 + random.nextInt(500) }
        return CourseResult(scores, scores.sum(), rivals, scores.map { s -> MARKS.count { s >= it } })
    }

    fun best(data: WorldData, course: Course): Int = data.courseMedals[course.name] ?: 0

    private fun reached(total: Int): Int = TEAM_MARKS.count { total >= it }

    fun prize(data: WorldData, course: Course, total: Int): Int = (best(data, course) until reached(total)).sumOf { PRIZES[it] }

    fun awarded(data: WorldData, course: Course, team: List<OwnedPokemon>, result: CourseResult): WorldData {
        var out = data
        team.forEachIndexed { i, p -> out = out.honour(listOf(p.id)) { it.copy(medals = it.medals + (course.name to maxOf(result.medals[i], it.medals[course.name] ?: 0))) } }
        val level = reached(result.total)
        return out.copy(
            courseMedals = if (level > best(data, course)) data.courseMedals + (course.name to level) else data.courseMedals,
            pokeEarned = data.pokeEarned + prize(data, course, result.total),
        )
    }
}
