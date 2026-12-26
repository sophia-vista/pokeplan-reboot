package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameCornerGamesTest {
    private val seen = (1..60).toSet()

    @Test
    fun soundMemoryChecksTheSequenceAndScoresRoundsDone() {
        val seq = SoundMemory.sequence(3)
        assertEquals(6, seq.size)
        assertEquals(seq, SoundMemory.sequence(3))
        assertEquals(4, SoundMemory.pads(3, seen).toSet().size)
        assertEquals(SoundMemory.Check.MORE, SoundMemory.check(seq, 1, seq.take(1)))
        assertEquals(SoundMemory.Check.DONE, SoundMemory.check(seq, 1, seq.take(2)))
        assertEquals(SoundMemory.Check.WRONG, SoundMemory.check(seq, 3, listOf((seq[0] + 1) % 4)))
        assertEquals(5, SoundMemory.points(9))
        assertEquals(0, SoundMemory.points(0))
    }

    @Test
    fun spriteMemoryMatchesPairsAndScoresFewMisses() {
        val cards = SpriteMemory.deal(5, seen)
        assertEquals(12, cards.size)
        assertEquals(6, cards.toSet().size)
        var b = SpriteMemory.Board(cards)
        for (species in cards.toSet()) {
            val at = cards.indices.filter { cards[it] == species }
            b = b.flip(at[0]).flip(at[1])
        }
        assertTrue(b.cleared)
        assertEquals(0, b.misses)
        assertEquals(5, b.points)
        val wrong = SpriteMemory.Board(cards).flip(0).flip(cards.indices.first { cards[it] != cards[0] })
        assertEquals(1, wrong.misses)
        assertEquals(wrong, wrong.flip(0), "an open card does not flip again")
        assertTrue(wrong.flip(11).open.size == 1, "the next flip turns the mismatch back over")
    }

    @Test
    fun ballMergeSlidesMergesAndNeverLosesBalls() {
        val b = BallMerge.Board(listOf(1, 1, 2, 0) + List(12) { 0 })
        val left = BallMerge.slide(b.cells, BallMerge.Dir.LEFT)
        assertEquals(listOf(2, 2, 0, 0), left.take(4), "1+1 makes a 2, the existing 2 slides beside it")
        assertEquals(listOf(3, 0, 0, 0), BallMerge.slide(left, BallMerge.Dir.LEFT).take(4))
        val full = BallMerge.start(9)
        assertEquals(2, full.cells.count { it != 0 })
        assertEquals(full, BallMerge.start(9))
        var cur = full
        repeat(30) { i -> cur = cur.move(BallMerge.Dir.entries[i % 4]) }
        assertTrue(cur.cells.count { it != 0 } >= 2)
        assertEquals(0, BallMerge.Board(List(16) { 1 }.mapIndexed { i, _ -> if (i == 0) 1 else 0 }).points)
        assertEquals(5, BallMerge.Board(List(16) { 0 }.toMutableList().also { it[0] = 7 }).points)
        assertEquals(11, BallMerge.tiers.size)
    }

    @Test
    fun wordGuessScoresLikeWordleAndOnlyAcceptsPokemonNames() {
        assertTrue(WordGuess.words.size > 30)
        assertTrue(WordGuess.valid("eevee"))
        assertFalse(WordGuess.valid("zzzzz"))
        assertEquals(listOf(2, 2, 2, 2, 2), WordGuess.feedback("eevee", "eevee"))
        assertEquals(listOf(1, 1, 0, 0, 0), WordGuess.feedback("xaxxx", "axbbb"), "a letter in the word but the wrong place scores 1")
        assertEquals(listOf(2, 0, 0, 0, 0), WordGuess.feedback("aabbb", "acccc"), "a repeated letter is not counted twice")
        assertEquals(5, WordGuess.points(2))
        assertEquals(1, WordGuess.points(6))
        assertEquals(0, WordGuess.points(null))
        assertEquals(WordGuess.answer(4, seen), WordGuess.answer(4, seen))
        assertTrue(WordGuess.valid(WordGuess.answer(4, seen)))
    }

    @Test
    fun guessThePokemonEliminatesByTheTargetsAnswers() {
        val r = GuessThePokemon.start(11, seen)
        assertEquals(16, r.candidates.size)
        assertTrue(r.target in r.candidates)
        val q = r.questions.first()
        val asked = r.ask(q)
        assertTrue(r.target !in asked.out, "the target is never ruled out")
        assertEquals(asked, asked.ask(q), "a question is asked once")
        assertEquals(5, asked.guess(r.target).points, "one question then the right guess")
        assertEquals(0, r.guess(r.candidates.first { it != r.target }).points)
        assertTrue(r.guess(r.target).won)
    }

    @Test
    fun slidePuzzleIsSolvableByReversingAndScoresByMoves() {
        repeat(20) { seed ->
            val p = SlidePuzzle.start(seed.toLong())
            assertEquals(SlidePuzzle.solved.toSet(), p.toSet())
            assertTrue(p != SlidePuzzle.solved)
        }
        val gap = SlidePuzzle.solved.indexOf(0)
        val one = SlidePuzzle.tap(SlidePuzzle.solved, gap - 1)
        assertEquals(SlidePuzzle.solved, SlidePuzzle.tap(one, gap), "sliding back undoes it")
        assertEquals(SlidePuzzle.solved, SlidePuzzle.tap(SlidePuzzle.solved, 0), "a tile that does not touch the gap stays")
        assertEquals(5, SlidePuzzle.points(20))
        assertEquals(1, SlidePuzzle.points(500))
    }

    @Test
    fun berrySortPoursOnlyOntoTheSameFlavourOrAnEmptyTube() {
        val t = BerrySort.start(2)
        assertEquals(6, t.size)
        assertEquals(16, t.sumOf { it.size })
        val a = listOf(listOf(0, 1, 1), listOf(1), listOf(0), emptyList())
        assertEquals(listOf(listOf(0), listOf(1, 1, 1), listOf(0), emptyList()), BerrySort.pour(a, 0, 1), "the run of 1s moves together")
        assertEquals(a, BerrySort.pour(a, 0, 2), "a different flavour on top blocks it")
        assertTrue(BerrySort.pour(a, 0, 3)[3].isNotEmpty())
        assertTrue(BerrySort.solved(listOf(listOf(2, 2, 2, 2), emptyList())))
        assertFalse(BerrySort.solved(t))
        assertEquals(5, BerrySort.points(10))
    }

    @Test
    fun sudokuIsValidHasOneSolutionAndKeepsAFairNumberOfGivens() {
        repeat(3) { seed ->
            val p = Sudoku.start(seed.toLong())
            assertEquals(81, p.solution.size)
            for (r in 0 until 9) assertEquals(9, (0 until 9).map { p.solution[r * 9 + it] }.toSet().size)
            for (c in 0 until 9) assertEquals(9, (0 until 9).map { p.solution[it * 9 + c] }.toSet().size)
            for (b in 0 until 9) assertEquals(9, (0 until 9).map { p.solution[(b / 3 * 3 + it / 3) * 9 + b % 3 * 3 + it % 3] }.toSet().size)
            assertEquals(1, Sudoku.solutions(p.solution, p.given, 2))
            assertTrue(p.given.size in 28..40, "givens ${p.given.size}")
        }
        assertEquals(Sudoku.start(7), Sudoku.start(7))
        assertEquals(20, Sudoku.peers(0).size)
    }

    @Test
    fun sudokuPointsFallWithMistakesAndHintsButNeverUnderOneWhenSolved() {
        assertEquals(5, Sudoku.points(true, 0, 0, 47, 47))
        assertEquals(3, Sudoku.points(true, 1, 1, 47, 47))
        assertEquals(1, Sudoku.points(true, 2, 3, 47, 47))
        assertEquals(1, Sudoku.points(false, 3, 0, 30, 47))
        assertEquals(0, Sudoku.points(false, 3, 0, 10, 47))
    }

    @Test
    fun wordGuessAcceptsAnyGenerationsFiveLetterNameButOnlyPicturedOnesAreAnswers() {
        assertTrue(WordGuess.valid("goomy"))
        assertTrue(WordGuess.valid("Budew"))
        assertTrue(WordGuess.words.none { it.first > SilhouetteQuiz.LAST })
    }

    @Test
    fun ballMergeTraceMatchesTheSlideAndNamesTheMergedPairs() {
        val cells = List(16) { 0 }.toMutableList().also { it[0] = 1; it[1] = 1; it[3] = 2 }
        val t = BallMerge.trace(cells, BallMerge.Dir.LEFT)
        assertEquals(listOf(BallMerge.Slide(0, 0, 1, true), BallMerge.Slide(1, 0, 1, true), BallMerge.Slide(3, 1, 2, false)), t)
        repeat(20) { seed ->
            var b = BallMerge.start(seed.toLong())
            repeat(30) { n ->
                val dir = BallMerge.Dir.entries[(n + seed) % 4]
                val slid = BallMerge.slide(b.cells, dir)
                val next = b.move(dir)
                if (next !== b) {
                    for (s in next.slides) assertEquals(if (s.merged) s.tier + 1 else s.tier, slid[s.to])
                    assertTrue(next.spawned >= 0 && slid[next.spawned] == 0)
                }
                b = next
            }
        }
    }

    @Test
    fun levelTowerIsSeededAndEveryTowerCanBeBeaten() {
        for (seed in 1L..200L) {
            var run = LevelTower.start(seed)
            assertEquals(run, LevelTower.start(seed))
            while (!run.over) {
                val tower = run.towers[run.tower]
                if (run.cleared.size == tower.rooms.size) {
                    run = run.fightBoss()
                    continue
                }
                val left = tower.rooms.indices.filter { it !in run.cleared }
                val pick = left.maxBy { i -> LevelTower.after(run.level, tower.rooms[i])?.let { LevelTower.best(it, left.filter { j -> j != i }.map { j -> tower.rooms[j] }) } ?: -1 }
                run = run.enter(pick)
            }
            assertTrue(run.won, "seed $seed")
            assertEquals(5, run.points)
        }
    }

    @Test
    fun levelTowerLosesToAStrongerFoeAndDoublingTooSoonCostsTheBoss() {
        val rooms = listOf(LevelTower.Room.Foe(9), LevelTower.Room.Double, LevelTower.Room.Foe(4))
        val start = LevelTower.Run(listOf(LevelTower.Tower(rooms, 22)))
        assertTrue(start.enter(0).lost)
        assertEquals(0, start.enter(0).points)
        assertTrue(start.enter(2).enter(1).enter(0).fightBoss().won)
        assertTrue(start.enter(1).enter(2).enter(0).fightBoss().won)
        val early = LevelTower.Run(listOf(LevelTower.Tower(rooms, 24)))
        assertTrue(early.enter(1).enter(2).enter(0).fightBoss().lost)
    }

    @Test
    fun gateRunBestRouteMatchesEveryRouteAndScoresAgainstIt() {
        for (seed in 1L..40L) {
            val start = GateRun.start(seed)
            assertEquals(start, GateRun.start(seed))
            fun all(run: GateRun.Run): Int = if (run.over) run.count else run.open.maxOf { all(run.step(it)) }
            assertEquals(all(start), GateRun.best(start.rows))
        }
        assertEquals(5, GateRun.points(200, 200))
        assertEquals(4, GateRun.points(199, 200))
        assertEquals(0, GateRun.points(39, 200))
        val start = GateRun.start(1)
        assertEquals(start, start.step(3))
        assertEquals(listOf(0, 1), start.step(0).open)
    }

    @Test
    fun flowShooterCanAlwaysBeClearedInTheBuiltOrder() {
        val picture = FlowShooter.Picture(8, List(64) { if (it % 7 == 0) FlowShooter.EMPTY else (it / 8 + it % 3) % 4 })
        for (seed in 1L..100L) {
            val order = FlowShooter.solution(picture, kotlin.random.Random(seed))
            assertEquals(picture.blocks, order.sumOf { it.ammo })
            var round = FlowShooter.Round(picture, listOf(order))
            repeat(order.size) { round = round.fromQueue(0) }
            assertTrue(round.cleared, "seed $seed")
            assertEquals(5, round.points)
            assertTrue(round.slots.isEmpty())
        }
    }

    @Test
    fun flowShooterKeepsLeftoverAmmoAndJamsPastFiveSlots() {
        val picture = FlowShooter.Picture(3, listOf(1, 1, 1, 1, 0, 1, 1, 1, 1))
        val blocked = FlowShooter.Round(picture, listOf(List(6) { FlowShooter.Shooter(0, 1) }))
        var round = blocked
        repeat(5) { round = round.fromQueue(0) }
        assertEquals(5, round.slots.size)
        assertFalse(round.over)
        round = round.fromQueue(0)
        assertTrue(round.jammed)
        assertEquals(0, round.points)
        val shot = FlowShooter.lap(picture, FlowShooter.Shooter(1, 20))
        assertEquals(8, shot.hits.size)
        assertEquals(12, shot.left)
    }
}
