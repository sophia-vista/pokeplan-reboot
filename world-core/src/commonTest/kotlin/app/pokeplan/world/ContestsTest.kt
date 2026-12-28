package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContestsTest {
    private fun mon(id: String, species: Int, level: Int): OwnedPokemon =
        Hatching.create(id, HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(1)).copy(level = level)

    private val star = mon("a", 6, 50)

    private fun sets(p: OwnedPokemon) = ContestKind.entries.associate { Contests.setKey(it, p.id) to Contests.bestSet(it, p).map { m -> m.identifier } }

    private fun thoughtful(show: ContestShow): Int {
        if (show.resting) return 0
        val moves = show.contestMoves()
        val left = Contests.TURNS - 1 - show.turns.size
        return moves.indices.maxBy { i ->
            val seen = Contests.forecast(show, i)
            val effect = moves[i].effect
            val next = moves.filter { it.comboAfter(moves[i]) }.maxOfOrNull { it.effect.hearts } ?: 0
            seen.hearts + seen.jam * show.place * 0.4 + (if (left > 0 && seen.starts) next * 0.8 else 0.0) -
                (if (effect == ContestEffect.GREAT_APPEAL_BUT_NO_MORE_MOVES) left * 5 else 0) - (if (effect == ContestEffect.JAMS_OTHERS_BUT_MISS_ONE_TURN && left > 0) 5 else 0) +
                (if (effect == ContestEffect.IMPROVE_CONDITION_PREVENT_NERVOUSNESS) left - 1 else 0)
        }
    }

    private fun careful(start: ContestShow): ContestShow = play(start, ::thoughtful)

    private fun play(start: ContestShow, pick: (ContestShow) -> Int): ContestShow {
        var show = start
        while (!show.over) show = Contests.play(show, pick(show))
        return show
    }

    @Test
    fun aSetNeverChangesTheBattleMoves() {
        val best = Contests.bestSet(ContestKind.COOL, star).map { it.identifier }
        assertEquals(4, best.size)
        val data = Contests.withSet(WorldData(), ContestKind.COOL, star, best)!!
        assertEquals(best, Contests.moves(data, ContestKind.COOL, star).map { it.identifier })
        assertEquals(star.activeMoves, Contests.moves(data, ContestKind.CUTE, star))
        assertTrue(star.moves.isEmpty())
        assertNull(Contests.withSet(data, ContestKind.COOL, star, listOf("surf", "nothing-at-all")))
        assertTrue(Contests.withSet(data, ContestKind.COOL, star, emptyList())!!.contestSets.isEmpty())
    }

    @Test
    fun theBestSetStartsAComboWhenThePokemonKnowsOne() {
        val withCombo = Dex.species.filter { it.id <= 386 }.count { species ->
            val moves = Contests.bestSet(ContestKind.COOL, mon("s", species.id, 50)).map { ContestMoves.of(it) }
            moves.any { a -> moves.any { b -> b.comboAfter(a) } }
        }
        assertTrue(withCombo >= 200, "$withCombo of 386 sets hold a combo")
    }

    @Test
    fun aShowHasThreeDifferentRivalsOfItsRank() {
        repeat(30) { seed ->
            val show = Contests.start(WorldData(), ContestKind.entries[seed % 5], star, seed.toLong())
            assertEquals(Contests.RIVALS, show.rivals.map { it.speciesId }.distinct().size)
            assertTrue(show.rivals.all { it.rank == 0 && show.kind.ordinal in it.kinds })
            assertEquals(listOf(0, 1, 2, 3), show.order.sorted())
        }
    }

    @Test
    fun aSavedShowResumesTheSame() {
        val start = Contests.start(WorldData(contestSets = sets(star)), ContestKind.COOL, star, 9L)
        val half = Contests.play(Contests.play(start, 0), 1)
        val data = Json.decodeFromString(WorldData.serializer(), Json.encodeToString(WorldData.serializer(), WorldData(contest = half)))
        assertEquals(Contests.play(half, 0), Contests.play(data.contest!!, 0))
    }

    @Test
    fun aShowSavedUnderTheOldRulesOpensAndIsLeftBehind() {
        val old = """{"contest":{"kind":"COOL","entrantId":"a","rank":2,"seed":4,"moves":["flamethrower","swords-dance"],"rivals":[25,35,52],
            "turns":[{"move":"Flamethrower","hearts":[5,3,2,4],"fitting":true,"combo":false,"jammed":false,"burst":false,"effect":"STEADY"}],
            "crowd":1,"condition":2,"seasoned":[25]},"rivalsMet":[25,35],"ribbons":{"COOL":2},"condition":{"a:COOL":2}}"""
        val data = Json { ignoreUnknownKeys = true }.decodeFromString(WorldData.serializer(), old)
        val show = assertNotNull(data.contest)
        assertFalse(show.current)
        assertEquals(show, Contests.play(show, 0))
        assertEquals(2, Contests.rank(data, ContestKind.COOL))
        assertEquals(2, Contests.condition(data, ContestKind.COOL, "a"))
    }

    @Test
    fun theSameMovesEarnTheSameHeartsAtEveryLevel() {
        val data = WorldData(contestSets = mapOf(Contests.setKey(ContestKind.COOL, "a") to listOf("flamethrower", "scratch")))
        fun run(level: Int) = play(Contests.start(data, ContestKind.COOL, star.copy(level = level), 4L).copy(moves = listOf("flamethrower", "scratch"))) { it.turns.size % 2 }.totals
        assertEquals(run(50), run(5))
        assertEquals(run(50), run(100))
    }

    @Test
    fun choicesDecideEveryRankAndNoneIsOutOfReach() {
        val crew = Dex.species.filter { !it.isLegendary && !it.isMythical }.shuffled(Random(5)).take(150)
        Contests.RANKS.indices.forEach { rank ->
            fun wins(pokeblocks: Int, pick: (ContestShow, Random) -> Int) = crew.withIndex().count { (i, species) ->
                val p = mon("p", species.id, 20)
                val kind = ContestKind.entries[i % 5]
                val random = Random(i)
                val data = WorldData(
                    honours = mapOf("p" to Honours(ribbons = mapOf(kind.name to rank))), contestSets = sets(p), condition = mapOf(Contests.setKey(kind, "p") to pokeblocks),
                )
                play(Contests.start(data, kind, p, i * 7L)) { pick(it, random) }.won
            } * 100 / crew.size
            val careful = wins(0) { show, _ -> thoughtful(show) }
            val fed = wins(Contests.CONDITION_MAX) { show, _ -> thoughtful(show) }
            val careless = wins(0) { show, random -> random.nextInt(show.moves.size.coerceAtLeast(1)) }
            println("${Contests.RANKS[rank]} at level 20: careful $careful%, careful with full condition $fed%, random $careless%")
            assertTrue(careful >= 35, "careful play won $careful% at rank $rank")
            assertTrue(fed > careful, "Pokeblocks did not help at rank $rank")
            assertTrue(careful >= careless + 15, "careful $careful%, random $careless% at rank $rank")
        }
    }

    @Test
    fun aRibbonBelongsToThePokemonAndEachRankPaysOnce() {
        val champion = mon("a", 6, 100)
        var data = WorldData(contestSets = sets(champion))
        for (seed in 0L until 60L) data = Contests.awarded(data, careful(Contests.start(data, ContestKind.COOL, champion, seed)))
        assertEquals(Contests.RANKS.size, Contests.rank(data, ContestKind.COOL, champion.id))
        assertEquals(1_000 + 2_200, data.pokeEarned)
        assertEquals(1, data.items[Items.RARE_CANDY])
        assertEquals(0, Contests.rank(data, ContestKind.COOL, "another"))
        assertEquals(Honours.SET_BONUS, data.honours[champion.id]!!.bonus)
        assertNotNull(data.pickTitle(champion.id, "Cool Master"))
        assertNull(data.pickTitle(champion.id, "Tower 50"))
    }

    @Test
    fun conditionGrowsToFiveAndLiftsOnlyItsOwnAppeal() {
        val star = mon("a", 6, 50)
        var data = WorldData()
        data = assertNotNull(Contests.blended(data, ContestKind.COOL, star.id, perfect = false))
        assertEquals(1, Contests.condition(data, ContestKind.COOL, star.id))
        repeat(2) { data = assertNotNull(Contests.blended(data, ContestKind.COOL, star.id, perfect = true)) }
        assertEquals(Contests.CONDITION_MAX, Contests.condition(data, ContestKind.COOL, star.id))
        assertNull(Contests.blended(data, ContestKind.COOL, star.id, perfect = true))
        assertEquals(0, Contests.condition(data, ContestKind.BEAUTY, star.id))
        assertEquals(Contests.APPEAL + Contests.CONDITION_MAX, Contests.start(data, ContestKind.COOL, star, 3L).appeals.first())
        assertEquals(Contests.APPEAL, Contests.start(data, ContestKind.BEAUTY, star, 3L).appeals.first())
        val start = Contests.start(data, ContestKind.COOL, star, 3L)
        assertEquals(start.appeals, start.totals)
    }

    @Test
    fun theBlenderHitsOnlyAtItsArrow() {
        val there = (Blender.TURN_MILLIS * Blender.TARGET / 360f).toLong()
        assertTrue(Blender.hit(there))
        assertTrue(Blender.hit(there + Blender.TURN_MILLIS * 3))
        assertFalse(Blender.hit(0))
        assertFalse(Blender.hit(there + Blender.TURN_MILLIS / 2))
    }

    private val masters = WorldData(ribbons = ContestKind.entries.take(Contests.FESTIVAL_OPENS).associate { it.name to Contests.RANKS.size })

    private fun festival(data: WorldData, p: OwnedPokemon, start: ContestShow): ContestShow {
        var show = careful(start)
        while (show.between) show = careful(Contests.nextShow(data, show, p))
        return show
    }

    @Test
    fun theFestivalOpensAtThreeMastersAndSumsThreeShows() {
        assertNull(Contests.festival(WorldData(), star, 1L))
        val start = assertNotNull(Contests.festival(masters, star, 1L))
        assertTrue(start.rivals.all { it.rank == Contests.RANKS.lastIndex })
        val end = festival(masters, star, start)
        assertEquals(Contests.FESTIVAL_SHOWS - 1, end.stage)
        assertEquals(end.banked.first() + end.totals.first(), end.grand.first())
        assertEquals(start.cast, end.cast)
    }

    @Test
    fun rivalsStartWithMoreHeartsEachSeason() {
        val show = assertNotNull(Contests.festival(masters, star, 1L))
        fun season(number: Int) = show.copy(season = number).appeals.drop(1)
        assertEquals(season(1).map { it + 4 }, season(3))
        assertEquals(season(6), season(9))
    }

    @Test
    fun aFestivalSeasonPaysItsFirstWinOnly() {
        val champion = mon("a", 6, 100)
        val show = assertNotNull(Contests.festival(masters, champion, 1L)).copy(
            stage = Contests.FESTIVAL_SHOWS - 1, banked = listOf(999, 0, 0, 0),
            turns = List(Contests.TURNS) { ContestTurn(listOf(ContestAct(0, "tackle", 1))) },
        )
        assertEquals(Contests.FESTIVAL_PRIZES.first(), Contests.prize(masters, show)?.poke)
        val after = Contests.recorded(Contests.awarded(masters, show), show, champion)
        assertEquals(2, Contests.season(after))
        assertNull(Contests.prize(after, show))
        assertEquals(1, after.winners.size)
        assertEquals(1, after.winners.first().season)
    }

    @Test
    fun aFestivalCanBeWonByACarefulPlayer() {
        val champion = mon("a", 6, 100)
        val data = masters.copy(condition = ContestKind.entries.associate { Contests.setKey(it, "a") to Contests.CONDITION_MAX }, contestSets = sets(champion))
        fun wins(season: Int) = (0L until 40L).count { seed -> data.copy(festivalWins = season - 1).let { festival(it, champion, assertNotNull(Contests.festival(it, champion, seed))).won } }
        val first = wins(1)
        val sixth = wins(6)
        println("festival, careful with full condition: season 1 $first of 40, season 6 $sixth of 40")
        assertTrue(first >= 20)
        assertTrue(sixth in 1 until first)
    }
}
