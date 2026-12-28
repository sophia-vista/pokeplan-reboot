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

    private fun show(p: OwnedPokemon, rank: Int, seed: Long, moves: List<String>, rivals: List<Int>) =
        ContestShow(ContestKind.COOL, p.id, rank, seed, moves, rivals)

    private val noJam = listOf(25, 35, 39)
    private val star = mon("a", 6, 50)

    private fun lines(p: OwnedPokemon, start: ContestShow): List<ContestShow> =
        (0 until Contests.TURNS).fold(listOf(start)) { at, _ -> at.flatMap { s -> s.moves.indices.map { Contests.play(s, p, it) } } }

    private fun winnable(p: OwnedPokemon, rank: Int, seed: Long): Boolean {
        val data = WorldData()
        val moves = Contests.bestSet(ContestKind.COOL, p).map { it.identifier }
        val start = Contests.start(data, ContestKind.COOL, p, seed).copy(rank = rank, moves = moves)
        return lines(p, start).any { it.won }
    }

    @Test
    fun habitsGiveEachRivalItsShape() {
        assertEquals(RivalHabit.entries, listOf(25, 35, 39, 52).map { RivalHabit.of(it) })
        repeat(30) { seed ->
            val rivals = Contests.start(WorldData(), ContestKind.COOL, star, seed.toLong()).rivals
            assertEquals(Contests.RIVALS, rivals.map { RivalHabit.of(it) }.distinct().size)
        }
    }

    @Test
    fun aRepeatedMoveLosesHeartsAndStirsNothing() {
        val start = show(star, 0, 1, listOf("flamethrower"), noJam)
        val first = Contests.play(start, star, 0)
        val again = Contests.forecast(first, star, 0)
        assertTrue(again.repeated && !again.combo)
        assertEquals(first.crowd, again.crowd)
        assertEquals(first.turns[0].hearts[0] - 2, again.hearts)
    }

    @Test
    fun theCrowdBurstsAtFiveAndEmpties() {
        var s = show(star, 0, 1, listOf("flamethrower", "air-slash"), noJam)
        repeat(4) { s = Contests.play(s, star, it % 2) }
        assertEquals(4, s.crowd)
        val last = Contests.forecast(s, star, 0)
        assertTrue(last.burst)
        assertEquals(0, last.crowd)
        assertEquals(1 + 2 + 2 + 1 + Contests.BURST, last.hearts)
    }

    @Test
    fun effectsComeFromTheMove() {
        fun of(id: String) = Contests.effect(Dex.move(id)!!)
        assertEquals(ContestEffect.STEADY, of("swords-dance"))
        assertEquals(ContestEffect.QUICK, of("quick-attack"))
        assertEquals(ContestEffect.SHOWSTOPPER, of("fire-blast"))
        assertEquals(ContestEffect.ROUSER, of("ember"))
        assertNull(of("flamethrower"))
    }

    @Test
    fun theJamIsAnnouncedAndSteadyMovesShrugItOff() {
        val start = show(star, 0, 4, listOf("flamethrower", "swords-dance"), listOf(25, 35, 52))
        var s = start
        repeat(start.jamTurn!!) { s = Contests.play(s, star, it % 2) }
        assertTrue(s.jamComing)
        assertTrue(Contests.forecast(s, star, 0).jammed)
        assertTrue(!Contests.forecast(s, star, 1).jammed)
        assertNull(show(star, 0, 4, listOf("flamethrower"), noJam).jamTurn)
    }

    @Test
    fun aSavedShowResumesTheSame() {
        val start = show(star, 1, 9, listOf("flamethrower", "air-slash"), listOf(25, 35, 52))
        val half = Contests.play(Contests.play(start, star, 0), star, 1)
        val data = Json.decodeFromString(WorldData.serializer(), Json.encodeToString(WorldData.serializer(), WorldData(contest = half)))
        assertEquals(Contests.play(half, star, 0), Contests.play(data.contest!!, star, 0))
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
    fun everyRankCanBeWonAtAnyLevel() {
        repeat(5) { seed ->
            assertTrue(winnable(mon("y", 4, 10), 0, seed.toLong()), "Normal, seed $seed")
            assertTrue(winnable(star, 3, seed.toLong()), "Master, seed $seed")
        }
    }

    @Test
    fun theSameMovesEarnTheSameHeartsAtEveryLevel() {
        val moves = Contests.bestSet(ContestKind.COOL, star).map { it.identifier }
        fun run(level: Int) = lines(star.copy(level = level), show(star, 3, 4, moves, Contests.rivalPool.take(3))).map { it.totals }
        assertEquals(run(50), run(5))
        assertEquals(run(50), run(100))
    }

    @Test
    fun choicesDecideMasterAndLevelDoesNot() {
        val young = mon("y", 4, 20)
        val rounds = 0L until 200L
        fun wins(pick: (ContestShow, Random) -> Int) = rounds.count { seed ->
            val random = Random(seed)
            val moves = Contests.bestSet(ContestKind.COOL, young).map { it.identifier }
            var s = Contests.start(WorldData(honours = mapOf("y" to Honours(ribbons = mapOf("COOL" to 3))), contestSets = mapOf(Contests.setKey(ContestKind.COOL, "y") to moves)), ContestKind.COOL, young, seed)
            assertEquals(3, s.rank)
            while (!s.over) s = Contests.play(s, young, pick(s, random))
            s.won
        }
        val careful = wins { s, _ -> s.moves.indices.maxBy { i -> Contests.forecast(s, young, i).let { it.hearts * 10 + it.crowd } } }
        val careless = wins { s, random -> random.nextInt(s.moves.size) }
        println("Master at level 20: careful $careful of 200, random $careless of 200")
        assertTrue(careful >= 150, "careful play won $careful of 200")
        assertTrue(careless <= 100, "random play won $careless of 200")
        assertTrue(careful >= careless * 2)
    }

    @Test
    fun aRibbonBelongsToThePokemonAndEachRankPaysOnce() {
        val champion = mon("a", 6, 100)
        var data = WorldData()
        for (seed in 0L until 40L) {
            val moves = Contests.bestSet(ContestKind.COOL, champion).map { it.identifier }
            val start = Contests.start(data, ContestKind.COOL, champion, seed).copy(moves = moves)
            data = Contests.awarded(data, lines(champion, start).maxBy { it.totals.first() })
        }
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
        assertEquals(Contests.APPEAL + Contests.CONDITION_MAX, Contests.start(data, ContestKind.COOL, star, 3L).appeal)
        assertEquals(Contests.APPEAL, Contests.start(data, ContestKind.BEAUTY, star, 3L).appeal)
        val start = Contests.start(data, ContestKind.COOL, star, 3L)
        assertEquals(listOf(Contests.APPEAL + Contests.CONDITION_MAX) + List(Contests.RIVALS) { Contests.APPEAL }, start.totals)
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

    private fun played(data: WorldData, p: OwnedPokemon, start: ContestShow): ContestShow {
        var show = start
        while (true) {
            while (!show.over) show = Contests.play(show, p, show.turns.size % show.moves.size)
            if (!show.between) return show
            show = Contests.nextShow(data, show, p)
        }
    }

    @Test
    fun theFestivalOpensAtThreeMastersAndSumsThreeShows() {
        assertNull(Contests.festival(WorldData(), star, 1L))
        val start = assertNotNull(Contests.festival(masters, star, 1L))
        assertEquals(start.rivals.toSet(), start.seasoned)
        val end = played(masters, star, start)
        assertEquals(Contests.FESTIVAL_SHOWS - 1, end.stage)
        assertEquals(end.banked.first() + end.totals.first(), end.grand.first())
    }

    @Test
    fun aFestivalSeasonPaysItsFirstWinOnly() {
        val champion = mon("a", 6, 100)
        val show = assertNotNull(Contests.festival(masters, champion, 1L)).copy(
            stage = Contests.FESTIVAL_SHOWS - 1, banked = listOf(999, 0, 0, 0),
            turns = List(Contests.TURNS) { ContestTurn("Tackle", listOf(1, 0, 0, 0)) },
        )
        assertEquals(Contests.FESTIVAL_PRIZES.first(), Contests.prize(masters, show)?.poke)
        val after = Contests.recorded(Contests.awarded(masters, show), show, champion)
        assertEquals(2, Contests.season(after))
        assertNull(Contests.prize(after, show))
        assertEquals(1, after.winners.size)
        assertEquals(1, after.winners.first().season)
    }

    @Test
    fun rivalsYouHaveMetReturnStrongerAtHighRanks() {
        val met = masters.copy(rivalsMet = setOf(25, 35, 39, 52), ribbons = mapOf(), honours = mapOf("a" to Honours(ribbons = mapOf(ContestKind.COOL.name to Contests.SEASONED_RANK))))
        val champion = mon("a", 6, 100)
        val show = Contests.start(met, ContestKind.COOL, champion, 4L)
        assertEquals(show.rivals.toSet(), show.seasoned)
        assertTrue(show.rivals.all { show.habits(it).size == 2 && show.habits(it).distinct().size == 2 })
        assertTrue(Contests.start(met, ContestKind.COOL, mon("b", 6, 100), 4L).seasoned.isEmpty())
    }

    @Test
    fun theFirstFestivalCanBeWonByAStrongPokemon() {
        val champion = mon("a", 6, 100)
        val data = masters.copy(condition = ContestKind.entries.associate { Contests.setKey(it, "a") to Contests.CONDITION_MAX },
            contestSets = ContestKind.entries.associate { Contests.setKey(it, "a") to Contests.bestSet(it, champion).map { m -> m.identifier } })
        val wins = (0L until 20L).count { seed ->
            var show = assertNotNull(Contests.festival(data, champion, seed))
            while (true) {
                while (!show.over) show = (0 until show.moves.size).map { Contests.play(show, champion, it) }.maxBy { it.turns.last().hearts.first() * 10 + it.crowd }
                if (!show.between) break
                show = Contests.nextShow(data, show, champion)
            }
            show.won
        }
        println("festival wins $wins of 20")
        assertTrue(wins > 0)
    }
}
