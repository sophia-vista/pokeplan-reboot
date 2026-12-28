package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class GameCornerTest {
    private fun mon(id: String, species: Int, level: Int = 10): OwnedPokemon =
        Hatching.create(id, HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(1)).copy(level = level)

    private val roster = listOf(mon("a", 1, 15), mon("b", 25, 12))
    private val start = 1_700_000_000_000L

    private fun out() = WorldData().assign(1, listOf("a", "b"))!!.start(1, "tiny-woods", start)!!

    @Test
    fun creditIsThreeToEighteenMinutesAndAZeroScoreStillPays() {
        assertEquals(3, GameCorner.minutes(0))
        assertEquals(18, GameCorner.minutes(5))
        assertEquals(18, GameCorner.minutes(99), "points are clamped")
        assertEquals(3, GameCorner.minutes(-4))
        assertEquals(3 * 60_000L, GameCorner.creditMillis(0, 0))
    }

    @Test
    fun heavyPlayEasesTheCreditSoftlyAndNeverLocksIt() {
        assertEquals(1.0, GameCorner.multiplier(0))
        assertEquals(1.0, GameCorner.multiplier(2))
        assertEquals(0.8, GameCorner.multiplier(3), 1e-9)
        assertEquals(0.64, GameCorner.multiplier(4), 1e-9)
        assertEquals(GameCorner.EASE_FLOOR, GameCorner.multiplier(500), "the floor is a quarter, never zero")
        assertTrue(GameCorner.creditMillis(0, 500) > 0)
        val rounds = listOf(GameRound("old", start - 2 * GameCorner.WINDOW_MILLIS), GameRound("new", start - 1000))
        assertEquals(1, GameCorner.recentPlays(rounds, start), "a rest brings it back: only the last hour counts")
    }

    @Test
    fun creditIsSpentAsExtraElapsedTimeAndNoMoreThanTheCap() {
        val dungeon = Dungeons.byId("tiny-woods")!!
        val per = WorldSim.floorMillis(dungeon, WorldSim.power(roster.take(2), dungeon), false, 0)
        val with = out().let { d -> d.withTeam(d.team(1)!!.copy(expedition = d.team(1)!!.expedition!!.copy(creditMillis = per * 3))) }
        val plain = out()
        val now = start
        val a = WorldSim.settle(plain, roster, now).data.team(1)!!.expedition!!
        val b = WorldSim.settle(with, roster, now).data.team(1)!!.expedition!!
        assertEquals(0, a.floorsClimbed, "no real time has passed")
        assertEquals(3, b.floorsClimbed, "the credit alone is three floors of elapsed time")
        assertEquals(0, b.creditMillis)
        assertEquals(start, b.settledTo, "credit is spent before real time, so real time stays")
        val c = WorldSim.settle(with, roster, start + per).data.team(1)!!.expedition!!
        assertEquals(4, c.floorsClimbed, "real time and credit add up")
        assertEquals(start + per, c.settledTo)
        val big = out().let { d -> d.withTeam(d.team(1)!!.copy(expedition = d.team(1)!!.expedition!!.copy(creditMillis = WorldSim.MAX_AWAY_MILLIS * 3))) }
        val capped = WorldSim.settle(big, roster, start + per).data.team(1)!!.expedition!!
        assertEquals((WorldSim.MAX_AWAY_MILLIS / per).toInt(), capped.floorsClimbed, "the 12-hour cap governs credited time too")
        assertEquals(0, capped.creditMillis)
    }

    @Test
    fun partOfTheCreditCarriesOverAndSettlingTwiceCreditsNothingMore() {
        val dungeon = Dungeons.byId("tiny-woods")!!
        val per = WorldSim.floorMillis(dungeon, WorldSim.power(roster.take(2), dungeon), false, 0)
        val d0 = out().let { d -> d.withTeam(d.team(1)!!.copy(expedition = d.team(1)!!.expedition!!.copy(creditMillis = per + per / 2))) }
        val one = WorldSim.settle(d0, roster, start).data
        assertEquals(1, one.team(1)!!.expedition!!.floorsClimbed)
        assertEquals(per / 2, one.team(1)!!.expedition!!.creditMillis, "the half floor of credit waits")
        val again = WorldSim.settle(one, roster, start).data
        assertEquals(one.team(1), again.team(1))
    }

    @Test
    fun addingCreditIsOncePerRoundAndOnlyOnAnActiveExpedition() {
        val d = out()
        val one = d.withCredit(1, 60_000, "r1", start)!!
        assertEquals(60_000, one.team(1)!!.expedition!!.creditMillis)
        assertEquals(null, one.withCredit(1, 60_000, "r1", start), "the same round id credits once")
        assertEquals(null, d.withCredit(2, 60_000, "r2", start), "no such team")
        assertEquals(null, WorldData().withCredit(1, 60_000, "r3", start), "no expedition")
        val many = (1..40).fold(d) { acc, i -> acc.withCredit(1, 1, "x$i", start + i)!! }
        assertEquals(GameCorner.KEPT_ROUNDS, many.gameRounds.size)
    }

    @Test
    fun anOldSaveWithoutCreditLoadsWithNone() {
        val e = kotlinx.serialization.json.Json.decodeFromString(Expedition.serializer(), """{"dungeonId":"tiny-woods","startedAt":1,"settledTo":2}""")
        assertEquals(0, e.creditMillis)
    }

    @Test
    fun voltorbFlipBoardsAreSeededAndStartSafe() {
        assertEquals(VoltorbFlip.board(7), VoltorbFlip.board(7))
        assertNotEquals(VoltorbFlip.board(7), VoltorbFlip.board(8))
        repeat(50) { seed ->
            val b = VoltorbFlip.board(seed.toLong())
            assertEquals(25, b.cells.size)
            assertEquals(6, b.cells.count { it == 0 })
            assertEquals(4, b.cells.count { it == 2 })
            assertEquals(3, b.cells.count { it == 3 })
            assertEquals(1, b.cells[b.start], "the face-up start card is a one")
            assertEquals(b.cells.sum(), (0 until 5).sumOf { b.rowSum(it) })
            assertEquals(6, (0 until 5).sumOf { b.colVoltorbs(it) })
        }
    }

    @Test
    fun aVoltorbEndsTheRoundButKeepsWhatWasBanked() {
        val b = VoltorbFlip.board(3)
        var r = VoltorbFlip.start(3)
        assertEquals(1, r.banked)
        val safe = b.cells.indices.filter { b.cells[it] == 1 && it != b.start }.take(5)
        safe.forEach { r = r.flip(it) }
        assertEquals(6, r.banked)
        assertEquals(1, r.points)
        val volt = b.cells.indexOf(0)
        r = r.flip(volt)
        assertTrue(r.over && r.hitVoltorb)
        assertEquals(6, r.banked, "nothing is lost")
        assertEquals(1, r.points)
        assertEquals(r, r.flip(b.cells.indexOf(3)), "a finished round ignores more flips")
    }

    @Test
    fun takingItEndsTheRoundAndClearingTheBigCardsWinsFivePoints() {
        val taken = VoltorbFlip.start(4).takeIt()
        assertTrue(taken.over)
        assertEquals(0, taken.points)
        val b = VoltorbFlip.board(4)
        var r = VoltorbFlip.start(4)
        b.big.forEach { r = r.flip(it) }
        assertTrue(r.won && r.over && !r.hitVoltorb)
        assertEquals(5, r.points)
        assertFalse(VoltorbFlip.start(4).won)
    }

    @Test
    fun theQuizAsksFiveFromWhatTheDexHasSeenWithFourChoicesEach() {
        val seen = (1..40).toSet()
        val q = SilhouetteQuiz.questions(9, seen)
        assertEquals(5, q.size)
        assertEquals(q, SilhouetteQuiz.questions(9, seen))
        assertEquals(5, q.map { it.answer }.toSet().size)
        q.forEach {
            assertTrue(it.answer in seen)
            assertEquals(4, it.choices.toSet().size)
            assertTrue(it.answer in it.choices)
            assertTrue(it.choices.all { c -> c in 1..SilhouetteQuiz.LAST })
        }
        val few = SilhouetteQuiz.questions(9, setOf(1, 4))
        assertEquals(5, few.size, "too few seen species falls back to any species")
        assertEquals(setOf(700, 800, 900, 1000, 1025), SilhouetteQuiz.questions(9, setOf(700, 800, 900, 1000, 1025)).map { it.answer }.toSet())
    }
}
