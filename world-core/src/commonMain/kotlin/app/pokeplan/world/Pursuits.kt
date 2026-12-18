package app.pokeplan.world

import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.math.max
import kotlin.random.Random

/** WORLD 3.9: what a team's trip is for. Exploring is 3.1 to 3.8; Gathering and Battling have their own rank and place. */
enum class Pursuit(val label: String, val base: Int, val pill: String) {
    EXPLORE("Exploring", 0, "Explore"), GATHER("Gathering", 100, "Gather"), BATTLE("Battling", 200, "Battle");

    companion object { fun ofTeam(id: Int): Pursuit = entries.lastOrNull { id > it.base } ?: EXPLORE }
}

/** Gathering and Battling ranks: five levels each, from that pursuit's own XP (tune). */
object PursuitRank {
    val thresholds = listOf(0, 30, 120, 400, 1200)
    const val MAX = 5
    fun level(xp: Int): Int = thresholds.indexOfLast { xp >= it } + 1
    fun nextAt(xp: Int): Int? = thresholds.getOrNull(level(xp))
}

/** What a settled pursuit changed: the new data, how many hauls or fights ran, and each member's work (for their XP). */
data class PursuitResult(val data: WorldData, val units: Int, val wins: Int = 0, val events: List<WorldEvent> = emptyList())

object Pursuits {
    const val GATHER_BASE_SECONDS = 1800
    /** A fight takes as long as a floor of an average dungeon (the economy report, 18 December 2026: at 900 a strong team cleared a whole ladder in an hour). */
    const val BATTLE_BASE_SECONDS = 1800
    /** A team beaten again pays a sixth of its Poké and only the base Battle XP, with no bonus item (3.9.2 rematches). */
    const val REMATCH_DIVISOR = 6
    const val GATHER_XP = 3
    const val BATTLE_XP_BASE = 10
    const val BATTLE_XP_STEP = 5

    /** The seconds per haul or fight shrink with the team's power the way floors do (3.2), to a quarter at most. */
    fun interval(baseSeconds: Int, power: Double): Long {
        val base = baseSeconds * 1000L
        return max(base / 4, (base / (1.0 + power / 100.0)).toLong())
    }

    /**
     * How long one floor takes a trip: a haul (Gathering floors are the site's floors) or a fight (Battling floors are the ladder's teams).
     * Gathering uses the dungeon's own floor time with the same mastery and legend speed-ups Exploring gets (3.2), so an hour of it is paced
     * like an hour of Exploring; Battling keeps its own base. [roster] is every owned Pokémon, for the legends' levels.
     */
    fun unitMillis(trip: Expedition, members: List<OwnedPokemon>, world: WorldData? = null, roster: List<OwnedPokemon> = members): Long? = when (trip.job) {
        Pursuit.GATHER -> Dungeons.byId(trip.dungeonId)?.let {
            WorldSim.floorMillis(it, WorldSim.power(members, it), world?.guardianDone ?: false, world?.legendFaster(it, roster) ?: 0)
        }
        Pursuit.BATTLE -> Ladders.byId(trip.dungeonId)?.let { interval(BATTLE_BASE_SECONDS, power(members, emptySet())) }
        Pursuit.EXPLORE -> null
    }

    /** A place to send a team, drawn like a dungeon so the team editor, advice and speed text work unchanged. */
    fun place(data: WorldData, id: String): DungeonDef? = Dungeons.byId(id) ?: Ladders.byId(id)?.let { Ladders.def(data, it) }

    /** Where a trip is on its place: the floor it is on (Gathering loops its floors; a ladder runs once) and the number of floors. */
    fun position(data: WorldData, trip: Expedition): Pair<Int, Int>? = when (trip.job) {
        Pursuit.GATHER -> Dungeons.byId(trip.dungeonId)?.let { trip.floorsClimbed % it.floors to it.floors }
        Pursuit.BATTLE -> Ladders.byId(trip.dungeonId)?.let { (data.ladderWins[it.id] ?: 0) to it.teams.size }
        Pursuit.EXPLORE -> Dungeons.byId(trip.dungeonId)?.let { trip.floorsClimbed % it.floors to it.floors }
    }

    /** The places of a pursuit the player can pick from, each with a line saying where they stand there. */
    fun places(data: WorldData, job: Pursuit): List<PursuitPlace> = when (job) {
        Pursuit.GATHER -> Gathering.sites(data).map { d ->
            val clears = data.clears[d.id] ?: 0
            PursuitPlace(d, "${d.region.label}, ${d.floors} floors, cleared $clears ${if (clears == 1) "time" else "times"}", data.deepest[d.id] ?: 0, d.floors, null)
        }
        Pursuit.BATTLE -> Ladders.all.map { l ->
            val wins = data.ladderWins[l.id] ?: 0
            val next = Battling.next(data, l)
            PursuitPlace(
                Ladders.def(data, l), if (next == null) "Every team beaten. Fight them again for Poké" else "Next: ${next.name}, ${next.title}", wins, l.teams.size,
                Battling.lockReason(data, l),
            )
        }
        Pursuit.EXPLORE -> emptyList()
    }

    /** A dungeon with only its favoured types changed: how the identity power (3.2) is read for a site or an opposing team. */
    fun favouring(types: Set<PokemonType>): DungeonDef = Dungeons.all.first().copy(favored = types)

    fun power(members: List<OwnedPokemon>, favoured: Set<PokemonType>): Double = WorldSim.power(members, favouring(favoured))

    /** Gathering and Battling teams: one at ranks 1 and 2, two at 3 and 4, three at 5 (tune). Exploring teams follow Exploration Rank (3.3). */
    fun teamSlots(xp: Int): Int = 1 + (PursuitRank.level(xp) - 1) / 2

    /** Gathering opens at Bronze Exploration Rank; Battling at Gathering Rank 2. */
    fun gatherOpen(data: WorldData): Boolean = data.rank >= ExplorerRank.BRONZE

    fun battleOpen(data: WorldData): Boolean = PursuitRank.level(data.gatherXp) >= 2

    /** What unlocks Gathering and how far along the player is, so a locked pursuit points at its next step. */
    fun gatherLockReason(data: WorldData): String? =
        if (gatherOpen(data)) null
        else "Opens at ${ExplorerRank.BRONZE.label} Exploration Rank. You are at ${data.rank.label}, ${data.xp} of ${ExplorerRank.BRONZE.points} Exploration XP; explore dungeons to earn it."

    fun battleLockReason(data: WorldData): String? =
        if (battleOpen(data)) null
        else "Opens at Gathering Rank 2. Gathering is at Rank ${PursuitRank.level(data.gatherXp)}, ${data.gatherXp} of ${PursuitRank.thresholds[1]} XP; gather to earn it."
}

/** One pick in a pursuit's place list: [def] is how the editor sees it, [done] of [total] floors shown as a bar, [lock] why it cannot be sent to. */
data class PursuitPlace(val def: DungeonDef, val note: String, val done: Int, val total: Int, val lock: String?)

object Gathering {
    private val stones: Map<PokemonType, String> = mapOf(
        PokemonType.FIRE to "fire-stone", PokemonType.WATER to "water-stone", PokemonType.ELECTRIC to "thunder-stone", PokemonType.GRASS to "leaf-stone",
        PokemonType.ICE to "ice-stone", PokemonType.DARK to "dusk-stone", PokemonType.FAIRY to "moon-stone", PokemonType.NORMAL to "shiny-stone",
        PokemonType.PSYCHIC to "dawn-stone", PokemonType.GROUND to "sun-stone",
    )

    /** Sites are places the team has cleared at least once (3.9.1). */
    fun sites(data: WorldData): List<DungeonDef> = Dungeons.all.filter { (data.clears[it.id] ?: 0) > 0 }

    private val berries: List<String> by lazy { listOf("sweet", "dry", "sour", "spicy", "bitter").map { Items.berry(it) } }

    /** The evolution stones that suit the site's types; they join the table from Gathering Rank 2 and are rare (one draw in [STONE_ONE_IN]). */
    private fun stonesOf(site: DungeonDef, level: Int): List<String> {
        if (level < WIDEN_RANK) return emptyList()
        val have = Items.evolutionItems.toSet()
        return site.favored.mapNotNull { stones[it] }.filter { it in have }
    }

    /** Berries always; from Gathering Rank 2 also the evolution stones that suit the site's types. */
    fun table(site: DungeonDef, level: Int): List<String> = berries + stonesOf(site, level)

    /** A stone is a rare draw, not one of six equals: the Kecleon Shop sells one for 400 Poké, so common ones would out-earn Exploring (economy report, 18 December 2026, tune). */
    const val STONE_ONE_IN = 24

    /** The rank at which [Gathering.table] first widens (the stones join the berries). */
    const val WIDEN_RANK = 2

    /** What a site can yield at [level], and what only a higher rank adds, so the player can see what a site is worth before sending a team. */
    data class Findable(val now: List<String>, val later: List<String>, val laterRank: Int)

    fun findable(site: DungeonDef, level: Int): Findable {
        val now = table(site, level)
        val top = table(site, PursuitRank.MAX)
        return Findable(now, top.filter { it !in now }, WIDEN_RANK)
    }

    fun haulSize(level: Int): Int = 1 + (level - 1) / 2

    /** A deeper site (needing Silver or Gold, then Platinum or Diamond) brings one or two more items a haul, so the hardest places are not the worst to work (tune). */
    fun depthBonus(site: DungeonDef): Int = site.needs.ordinal / 2

    /** The items of haul number [index]: the same team, trip and index always give the same haul. */
    fun haul(teamId: Int, trip: Expedition, index: Int, site: DungeonDef, level: Int): List<String> {
        val stones = stonesOf(site, level)
        val rng = Random(teamId * 1_000_003L + trip.startedAt * 31 + index)
        // The top floor of a pass is the milestone: one more item, as Exploring pays a milestone there (14.1).
        val top = if (index % site.floors == site.floors - 1) 1 else 0
        return List(haulSize(level) + depthBonus(site) + top) {
            if (stones.isNotEmpty() && rng.nextInt(STONE_ONE_IN) == 0) stones[rng.nextInt(stones.size)] else berries[rng.nextInt(berries.size)]
        }
    }

    /** Every item the trip has hauled so far, counted by id: hauls are deterministic, so they are recomputed rather than stored. */
    fun hauledSoFar(teamId: Int, trip: Expedition, site: DungeonDef): Map<String, Int> {
        val out = mutableMapOf<String, Int>()
        for (n in 0 until trip.floorsClimbed) haul(teamId, trip, n, site, trip.rank).forEach { out[it] = (out[it] ?: 0) + 1 }
        return out
    }

    fun settle(data: WorldData, teamId: Int, members: List<OwnedPokemon>, now: Long, roster: List<OwnedPokemon> = members): PursuitResult? {
        val team = data.team(teamId) ?: return null
        val trip = team.expedition?.takeIf { it.job == Pursuit.GATHER } ?: return null
        val site = Dungeons.byId(trip.dungeonId) ?: return null
        if (trip.settledTo > now) return PursuitResult(data.withTeam(team.copy(expedition = trip.copy(settledTo = now))), 0)
        val per = Pursuits.unitMillis(trip, members, data, roster) ?: return null
        val level = trip.rank
        val real = minOf(now - trip.settledTo, WorldSim.MAX_AWAY_MILLIS)
        val hauls = (minOf(real + trip.creditMillis, WorldSim.MAX_AWAY_MILLIS) / per).toInt()
        if (hauls <= 0) return null
        val items = data.items.toMutableMap()
        var taken = 0
        val events = mutableListOf<WorldEvent>()
        for (n in 0 until hauls) {
            val got = Gathering.haul(teamId, trip, trip.floorsClimbed + n, site, level)
            got.forEach { items[it] = (items[it] ?: 0) + 1; taken++ }
            events += WorldEvent.Hauled(site.id, got)
        }
        val line = JournalLine(now, "${team.title} gathered $taken items at ${site.name} ($hauls ${if (hauls == 1) "haul" else "hauls"}).", JournalLine.KIND_NOTE, site.name)
        val next = data.withTeam(team.copy(expedition = WorldSim.advanced(trip, now, hauls * per).copy(floorsClimbed = trip.floorsClimbed + hauls)))
            .copy(items = items, gatherXp = data.gatherXp + hauls * Pursuits.GATHER_XP, journal = (data.journal + line).takeLast(WorldData.JOURNAL_SIZE))
        return PursuitResult(next, hauls, events = events)
    }
}

/** An opposing team on a ladder: Pokémon only, a fixed team from the games, named after its strongest member (3.9.2). Strength is the sum of its levels (tune). */
data class Opponent(val name: String, val title: String, val species: List<Pair<Int, Int>>, val favoured: Set<PokemonType>) {
    val strength: Double get() = species.sumOf { it.second }.toDouble()
}

/** A region's ladder: [layer] is the WORLD region it belongs to and [needsRank] the Battle Rank that opens it (3.9.2, tune). */
data class Ladder(val id: String, val name: String, val teams: List<Opponent>, val layer: WorldLayer = WorldLayer.KANTO, val needsRank: Int = 1)

object Ladders {
    private fun t(name: String, title: String, favoured: Set<PokemonType>, vararg team: Pair<Int, Int>) = Opponent(name, title, team.toList(), favoured)

    private val rock = setOf(PokemonType.WATER, PokemonType.GRASS, PokemonType.FIGHTING, PokemonType.GROUND)
    private val water = setOf(PokemonType.GRASS, PokemonType.ELECTRIC)
    private val electric = setOf(PokemonType.GROUND)
    private val grass = setOf(PokemonType.FIRE, PokemonType.ICE, PokemonType.POISON, PokemonType.FLYING, PokemonType.BUG)
    private val psychic = setOf(PokemonType.BUG, PokemonType.GHOST, PokemonType.DARK)
    private val fire = setOf(PokemonType.WATER, PokemonType.GROUND, PokemonType.ROCK)
    private val flying = setOf(PokemonType.ELECTRIC, PokemonType.ICE, PokemonType.ROCK)
    private val normal = setOf(PokemonType.FIGHTING)
    private val bug = setOf(PokemonType.FIRE, PokemonType.FLYING, PokemonType.ROCK)
    private val ghost = setOf(PokemonType.GHOST, PokemonType.DARK)
    private val steel = setOf(PokemonType.FIRE, PokemonType.FIGHTING, PokemonType.GROUND)
    private val ice = setOf(PokemonType.FIRE, PokemonType.FIGHTING, PokemonType.ROCK, PokemonType.STEEL)
    private val fighting = setOf(PokemonType.FLYING, PokemonType.PSYCHIC, PokemonType.FAIRY)
    private val dragon = setOf(PokemonType.ICE, PokemonType.DRAGON, PokemonType.FAIRY)
    private val dark = setOf(PokemonType.FIGHTING, PokemonType.BUG, PokemonType.FAIRY)
    private val fairy = setOf(PokemonType.POISON, PokemonType.STEEL)
    private val ground = setOf(PokemonType.WATER, PokemonType.GRASS, PokemonType.ICE)
    private val poison = setOf(PokemonType.GROUND, PokemonType.PSYCHIC)

    /** Kanto keeps its order (saved progress counts teams from the first); every other ladder is put in order of strength (3.9.2: rising). */
    private fun rising(teams: List<Opponent>) = teams.sortedBy { it.strength }

    val kanto = Ladder(
        "kanto-gyms", "Kanto battle teams",
        listOf(
            t("Team Onix", "the rock team of Pewter City", rock, 74 to 12, 95 to 14),
            t("Team Starmie", "the water team of Cerulean City", water, 120 to 18, 121 to 21),
            t("Team Raichu", "the electric team of Vermilion City", electric, 100 to 21, 25 to 18, 26 to 24),
            t("Team Vileplume", "the grass team of Celadon City", grass, 71 to 29, 114 to 24, 45 to 29),
            t("Team Weezing", "the poison team of Fuchsia City", poison, 109 to 37, 89 to 39, 109 to 37, 110 to 43),
            t("Team Alakazam", "the psychic team of Saffron City", psychic, 64 to 38, 122 to 37, 49 to 38, 65 to 43),
            t("Team Arcanine", "the fire team of Cinnabar Island", fire, 58 to 42, 77 to 40, 78 to 42, 59 to 47),
            t("Team Rhydon", "the ground team of Viridian City", ground, 111 to 45, 51 to 42, 31 to 44, 34 to 45, 112 to 50),
        ),
        WorldLayer.KANTO, 1,
    )

    val johto = Ladder(
        "johto-gyms", "Johto battle teams",
        rising(listOf(
            t("Team Pidgeotto", "the flying team of Violet City", flying, 16 to 9, 17 to 13),
            t("Team Scyther", "the bug team of Azalea Town", bug, 11 to 14, 14 to 14, 123 to 16),
            t("Team Miltank", "the normal team of Goldenrod City", normal, 35 to 17, 241 to 19),
            t("Team Gengar", "the ghost team of Ecruteak City", ghost, 92 to 21, 93 to 21, 93 to 23, 94 to 25),
            t("Team Poliwrath", "the fighting team of Cianwood City", fighting, 57 to 27, 62 to 30),
            t("Team Steelix", "the steel team of Olivine City", steel, 81 to 30, 81 to 30, 208 to 35),
            t("Team Piloswine", "the ice team of Mahogany Town", ice, 86 to 27, 87 to 29, 221 to 31),
            t("Team Kingdra", "the dragon team of Blackthorn City", dragon, 148 to 37, 148 to 37, 148 to 37, 230 to 40),
        )),
        WorldLayer.JOHTO, 1,
    )

    val hoenn = Ladder(
        "hoenn-gyms", "Hoenn battle teams",
        rising(listOf(
            t("Team Nosepass", "the rock team of Rustboro City", rock, 74 to 14, 299 to 15),
            t("Team Meditite", "the fighting team of Dewford Town", fighting, 66 to 16, 296 to 16, 307 to 19),
            t("Team Manectric", "the electric team of Mauville City", electric, 100 to 20, 309 to 20, 82 to 22, 310 to 24),
            t("Team Torkoal", "the fire team of Lavaridge Town", fire, 218 to 26, 218 to 26, 324 to 28),
            t("Team Slaking", "the normal team of Petalburg City", normal, 327 to 27, 288 to 27, 264 to 29, 289 to 31),
            t("Team Altaria", "the flying team of Fortree City", flying, 277 to 31, 279 to 30, 227 to 32, 334 to 33),
            t("Team Xatu", "the psychic team of Mossdeep City", psychic, 344 to 41, 178 to 41),
            t("Team Crawdaunt", "the water team of Sootopolis City", water, 370 to 41, 340 to 41, 364 to 43, 342 to 43, 230 to 46),
        )),
        WorldLayer.HOENN, 2,
    )

    val sinnoh = Ladder(
        "sinnoh-gyms", "Sinnoh battle teams",
        rising(listOf(
            t("Team Cranidos", "the rock team of Oreburgh City", rock, 74 to 12, 95 to 12, 408 to 14),
            t("Team Roserade", "the grass team of Eterna City", grass, 420 to 19, 387 to 19, 407 to 22),
            t("Team Lucario", "the fighting team of Veilstone City", fighting, 307 to 27, 67 to 28, 448 to 30),
            t("Team Floatzel", "the water team of Pastoria City", water, 130 to 33, 195 to 34, 419 to 37),
            t("Team Mismagius", "the ghost team of Hearthome City", ghost, 355 to 24, 93 to 24, 429 to 26),
            t("Team Bastiodon", "the steel team of Canalave City", steel, 436 to 37, 208 to 38, 411 to 41),
            t("Team Froslass", "the ice team of Snowpoint City", ice, 215 to 38, 221 to 38, 460 to 40, 478 to 42),
            t("Team Luxray", "the electric team of Sunyshore City", electric, 26 to 46, 424 to 47, 224 to 46, 405 to 49),
        )),
        WorldLayer.SINNOH, 2,
    )

    val unova = Ladder(
        "unova-gyms", "Unova battle teams",
        rising(listOf(
            t("Team Pansage", "the grass team of Striaton City", grass, 506 to 12, 511 to 14),
            t("Team Watchog", "the normal team of Nacrene City", normal, 507 to 18, 505 to 20),
            t("Team Leavanny", "the bug team of Castelia City", bug, 544 to 21, 557 to 21, 542 to 23),
            t("Team Zebstrika", "the electric team of Nimbasa City", electric, 587 to 25, 587 to 25, 523 to 27),
            t("Team Excadrill", "the ground team of Driftveil City", ground, 552 to 29, 535 to 29, 530 to 31),
            t("Team Swanna", "the flying team of Mistralton City", flying, 528 to 33, 561 to 33, 581 to 35),
            t("Team Beartic", "the ice team of Icirrus City", ice, 583 to 37, 615 to 37, 614 to 39),
            t("Team Haxorus", "the dragon team of Opelucid City", dragon, 611 to 41, 621 to 41, 612 to 43),
        )),
        WorldLayer.UNOVA, 3,
    )

    val kalos = Ladder(
        "kalos-gyms", "Kalos battle teams",
        rising(listOf(
            t("Team Vivillon", "the bug team of Santalune City", bug, 283 to 10, 666 to 12),
            t("Team Tyrunt", "the rock team of Cyllage City", rock, 698 to 25, 696 to 25),
            t("Team Hawlucha", "the fighting team of Shalour City", fighting, 619 to 29, 67 to 28, 701 to 32),
            t("Team Gogoat", "the grass team of Coumarine City", grass, 189 to 30, 70 to 31, 673 to 34),
            t("Team Heliolisk", "the electric team of Lumiose City", electric, 587 to 35, 82 to 35, 695 to 37),
            t("Team Sylveon", "the fairy team of Laverre City", fairy, 303 to 38, 122 to 39, 700 to 42),
            t("Team Meowstic", "the psychic team of Anistar City", psychic, 561 to 44, 199 to 45, 678 to 48),
            t("Team Avalugg", "the ice team of Snowbelle City", ice, 460 to 56, 615 to 55, 713 to 59),
        )),
        WorldLayer.KALOS, 3,
    )

    val alola = Ladder(
        "alola-kahunas", "Alola battle teams",
        rising(listOf(
            t("Team Crabrawler", "the fighting team of Melemele Island", fighting, 296 to 16, 739 to 16),
            t("Team Lycanroc", "the rock team of Akala Island", rock, 299 to 26, 525 to 26, 745 to 27),
            t("Team Sableye", "the dark team of Ula'ula Island", dark, 53 to 38, 552 to 38, 302 to 38),
            t("Team Mudsdale", "the ground team of Poni Island", ground, 51 to 47, 423 to 47, 330 to 47, 750 to 48),
            t("Team Incineroar", "the strongest team in Alola", fire, 727 to 57, 745 to 56, 628 to 56, 462 to 56, 143 to 56, 38 to 56),
        )),
        WorldLayer.ALOLA, 4,
    )

    val galar = Ladder(
        "galar-gyms", "Galar battle teams",
        rising(listOf(
            t("Team Eldegoss", "the grass team of Turffield", grass, 829 to 19, 830 to 20),
            t("Team Drednaw", "the water team of Hulbury", water, 118 to 22, 846 to 23, 834 to 24),
            t("Team Centiskorch", "the fire team of Motostoke", fire, 38 to 25, 59 to 25, 851 to 27),
            t("Team Machamp", "the fighting team of Stow-on-Side", fighting, 237 to 34, 675 to 34, 865 to 35, 68 to 36),
            t("Team Alcremie", "the fairy team of Ballonlea", fairy, 110 to 36, 303 to 36, 468 to 37, 869 to 38),
            t("Team Coalossal", "the rock team of Circhester", rock, 689 to 40, 213 to 40, 874 to 41, 839 to 42),
            t("Team Lapras", "the ice team of Circhester", ice, 873 to 42, 555 to 42, 875 to 43, 131 to 44),
            t("Team Duraludon", "the dragon team of Hammerlocke", dragon, 526 to 46, 330 to 47, 844 to 46, 884 to 48),
        )),
        WorldLayer.GALAR, 4,
    )

    val paldea = Ladder(
        "paldea-gyms", "Paldea battle teams",
        rising(listOf(
            t("Team Teddiursa", "the bug team of Cortondo", bug, 919 to 14, 917 to 14, 216 to 15),
            t("Team Sudowoodo", "the grass team of Artazon", grass, 548 to 16, 928 to 16, 185 to 17),
            t("Team Luxio", "the electric team of Levincia", electric, 940 to 23, 939 to 23, 404 to 23, 429 to 24),
            t("Team Crabominable", "the water team of Cascarrafa", water, 976 to 29, 961 to 29, 740 to 30),
            t("Team Staraptor", "the normal team of Medali", normal, 775 to 35, 982 to 35, 398 to 36),
            t("Team Mimikyu", "the ghost team of Montenevera", ghost, 972 to 41, 849 to 41, 778 to 42),
            t("Team Florges", "the psychic team of Alfornada", psychic, 981 to 44, 282 to 44, 956 to 44, 671 to 45),
            t("Team Cetoddle", "the ice team of Glaseado", ice, 873 to 47, 614 to 47, 974 to 47, 334 to 47),
        )),
        WorldLayer.PALDEA, 5,
    )

    val all: List<Ladder> = listOf(kanto, johto, hoenn, sinnoh, unova, kalos, alola, galar, paldea)

    /** The regions that have a ladder, in the order of [all]. Rescue Team, Explorers and Hisui have no teams to fight. */
    val layers: List<WorldLayer> = all.map { it.layer }

    fun of(layer: WorldLayer): List<Ladder> = all.filter { it.layer == layer }

    /** A ladder drawn as a place: its teams are its floors, and the next team's types are what the team should suit. */
    fun def(data: WorldData, ladder: Ladder): DungeonDef =
        Dungeons.all.first().copy(id = ladder.id, name = ladder.name, floors = ladder.teams.size, favored = (Battling.next(data, ladder) ?: ladder.teams.first()).favoured, baseFloorSeconds = Pursuits.BATTLE_BASE_SECONDS)

    fun byId(id: String): Ladder? = all.firstOrNull { it.id == id }
}

object Battling {
    fun next(data: WorldData, ladder: Ladder): Opponent? = ladder.teams.getOrNull(data.ladderWins[ladder.id] ?: 0)

    fun done(data: WorldData, ladder: Ladder): Boolean = next(data, ladder) == null

    /** A region's ladder opens at its Battle Rank (3.9.2); null when it is open. */
    fun lockReason(data: WorldData, ladder: Ladder): String? {
        val rank = PursuitRank.level(data.battleXp)
        return if (rank >= ladder.needsRank) null
        else "${ladder.layer.label} opens at Battle Rank ${ladder.needsRank}. Battling is at Rank $rank, ${data.battleXp} of ${PursuitRank.thresholds[rank]} XP; win fights in the other regions first."
    }

    fun win(power: Double, foe: Opponent): Boolean = power >= foe.strength

    fun settle(data: WorldData, teamId: Int, members: List<OwnedPokemon>, now: Long): PursuitResult? {
        val team = data.team(teamId) ?: return null
        val trip = team.expedition?.takeIf { it.job == Pursuit.BATTLE } ?: return null
        val ladder = Ladders.byId(trip.dungeonId) ?: return null
        if (trip.settledTo > now) return PursuitResult(data.withTeam(team.copy(expedition = trip.copy(settledTo = now))), 0)
        val per = Pursuits.unitMillis(trip, members) ?: return null
        val real = minOf(now - trip.settledTo, WorldSim.MAX_AWAY_MILLIS)
        val fights = (minOf(real + trip.creditMillis, WorldSim.MAX_AWAY_MILLIS) / per).toInt()
        if (fights <= 0) return null
        var out = data
        var wins = 0
        var fought = 0
        var home = false
        val lines = mutableListOf<JournalLine>()
        val events = mutableListOf<WorldEvent>()
        for (n in 0 until fights) {
            val foe = next(out, ladder)
            if (foe == null) { home = true; break }
            val index = out.ladderWins[ladder.id] ?: 0
            fought++
            if (win(Pursuits.power(members, foe.favoured), foe)) {
                wins++
                val first = index >= (data.ladderBest[ladder.id] ?: 0)
                val poke = if (first) foe.strength.toInt() else maxOf(1, foe.strength.toInt() / Pursuits.REMATCH_DIVISOR)
                val items = if (first) out.items + (bonus(index) to ((out.items[bonus(index)] ?: 0) + 1)) else out.items
                events += WorldEvent.Fought(ladder.id, foe.name, foe.title, true, poke, if (first) bonus(index) else null)
                out = out.copy(
                    ladderWins = out.ladderWins + (ladder.id to index + 1), ladderBest = out.ladderBest + (ladder.id to maxOf(index + 1, out.ladderBest[ladder.id] ?: 0)),
                    battleXp = out.battleXp + Pursuits.BATTLE_XP_BASE + if (first) Pursuits.BATTLE_XP_STEP * index else 0,
                    pokeEarned = out.pokeEarned + poke, items = items,
                )
                lines += JournalLine(now, "${team.title} beat ${foe.name}, ${foe.title}.", JournalLine.KIND_NOTE, ladder.name)
            } else {
                events += WorldEvent.Fought(ladder.id, foe.name, foe.title, false, 0, null)
                lines += JournalLine(now, "${team.title} lost to ${foe.name} and went home safely.", JournalLine.KIND_NOTE, ladder.name)
                home = true
                break
            }
            if (done(out, ladder)) { home = true; break }
        }
        val cur = out.team(teamId) ?: team
        out = out.withTeam(cur.copy(expedition = if (home) null else WorldSim.advanced(trip, now, fought * per).copy(floorsClimbed = trip.floorsClimbed + fought)))
            .copy(journal = (out.journal + lines).takeLast(WorldData.JOURNAL_SIZE))
        return PursuitResult(out, fought, wins, events)
    }

    /** The first win over a team also brings one existing evolution stone, by its place on the ladder. */
    fun bonus(index: Int): String = Items.evolutionItems.let { it[index % it.size] }
}
