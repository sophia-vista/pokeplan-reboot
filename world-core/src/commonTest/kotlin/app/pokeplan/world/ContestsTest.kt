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
    fun normalIsOpenToAYoungPokemonAndMasterAsksForLevels() {
        repeat(5) { seed ->
            assertTrue(winnable(mon("y", 4, 10), 0, seed.toLong()), "Normal, seed $seed")
            assertTrue(!winnable(mon("y", 4, 10), 3, seed.toLong()), "Master at level 10, seed $seed")
            assertTrue(winnable(star, 3, seed.toLong()), "Master at level 50, seed $seed")
        }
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
    }

    @Test
    fun theBlenderHitsOnlyAtItsArrow() {
        val there = (Blender.TURN_MILLIS * Blender.TARGET / 360f).toLong()
        assertTrue(Blender.hit(there))
        assertTrue(Blender.hit(there + Blender.TURN_MILLIS * 3))
        assertFalse(Blender.hit(0))
        assertFalse(Blender.hit(there + Blender.TURN_MILLIS / 2))
    }
}
