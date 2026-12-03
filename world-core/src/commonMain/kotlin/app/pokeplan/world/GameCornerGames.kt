package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.PokemonType
import kotlin.random.Random

/** More Game Corner games (WORLD 3.8). Each one is seeded, has no failure state worse than a low score, and ends in 0 to 5 points. */
private fun pool(seen: Set<Int>, min: Int): List<Int> = seen.filter { it in 1..SilhouetteQuiz.LAST }.sorted().let { if (it.size >= min) it else (1..SilhouetteQuiz.LAST).toList() }

/** Sound Memory: four Pokémon pads; repeat the cries in order, one note longer each round. */
object SoundMemory {
    const val PADS = 4
    const val ROUNDS = 5

    fun pads(seed: Long, seen: Set<Int>): List<Int> = pool(seen, PADS).shuffled(Random(seed)).take(PADS)

    /** The pad numbers to repeat; round n (1 to 5) plays the first n + 1. */
    fun sequence(seed: Long): List<Int> { val rng = Random(seed + 1); return List(ROUNDS + 1) { rng.nextInt(PADS) } }

    fun length(round: Int): Int = round + 1

    enum class Check { WRONG, MORE, DONE }

    fun check(sequence: List<Int>, round: Int, tapped: List<Int>): Check = when {
        tapped.indices.any { tapped[it] != sequence[it] } -> Check.WRONG
        tapped.size >= length(round) -> Check.DONE
        else -> Check.MORE
    }

    /** One point per round repeated without a mistake. */
    fun points(roundsDone: Int): Int = roundsDone.coerceIn(0, GameCorner.MAX_POINTS)
}

/** Sprite Memory: six species, two cards each. A mismatch simply turns over again on the next flip. */
object SpriteMemory {
    const val PAIRS = 6

    fun deal(seed: Long, seen: Set<Int>): List<Int> { val rng = Random(seed); val s = pool(seen, PAIRS).shuffled(rng).take(PAIRS); return (s + s).shuffled(rng) }

    data class Board(val cards: List<Int>, val matched: Set<Int> = emptySet(), val open: List<Int> = emptyList(), val flips: Int = 0, val misses: Int = 0) {
        val cleared: Boolean get() = matched.size == cards.size

        fun flip(i: Int): Board {
            if (cleared || i !in cards.indices || i in matched || i in open) return this
            val base = if (open.size == 2) copy(open = emptyList()) else this
            val next = base.open + i
            return when {
                next.size < 2 -> base.copy(open = next, flips = base.flips + 1)
                cards[next[0]] == cards[next[1]] -> base.copy(matched = base.matched + next, open = emptyList(), flips = base.flips + 1)
                else -> base.copy(open = next, flips = base.flips + 1, misses = base.misses + 1)
            }
        }

        val points: Int get() = if (cleared) (GameCorner.MAX_POINTS - misses / 3).coerceAtLeast(1) else (matched.size / 4).coerceAtMost(GameCorner.MAX_POINTS - 1)
    }
}

/** Ball Merge: 2048 with Poké Balls. Slide the board; two balls of the same kind merge into the next. */
object BallMerge {
    const val SIZE = 4
    val tiers = listOf("poke-ball", "great-ball", "ultra-ball", "premier-ball", "luxury-ball", "timer-ball", "nest-ball", "net-ball", "dive-ball", "repeat-ball", "master-ball")

    enum class Dir { LEFT, RIGHT, UP, DOWN }

    /** [cells] hold a tier (1 to 11) or 0 for empty. */
    /** One ball's trip in a move: from square [from] to square [to]; [merged] when it joined an equal ball there (both balls of the pair have the same [to]). */
    data class Slide(val from: Int, val to: Int, val tier: Int, val merged: Boolean)

    /** [slides] and [spawned] describe the move that made this board, for animation only; they change no rule. */
    data class Board(val cells: List<Int>, val moves: Int = 0, val seed: Long = 0, val slides: List<Slide> = emptyList(), val spawned: Int = -1) {
        val best: Int get() = cells.max()
        val over: Boolean get() = 0 !in cells && Dir.entries.none { slide(cells, it) != cells }
        val points: Int get() = (best - 2).coerceIn(0, GameCorner.MAX_POINTS)

        fun move(dir: Dir): Board {
            val slid = slide(cells, dir)
            if (slid == cells) return this
            val next = spawn(slid, Random(seed * 31 + moves + 1))
            return Board(next, moves + 1, seed, trace(cells, dir), next.indices.firstOrNull { slid[it] != next[it] } ?: -1)
        }
    }

    fun start(seed: Long): Board {
        val rng = Random(seed)
        return Board(spawn(spawn(List(SIZE * SIZE) { 0 }, rng), rng), 0, seed)
    }

    private fun spawn(cells: List<Int>, rng: Random): List<Int> {
        val empty = cells.indices.filter { cells[it] == 0 }
        if (empty.isEmpty()) return cells
        val at = empty[rng.nextInt(empty.size)]
        return cells.toMutableList().also { it[at] = if (rng.nextInt(10) == 0) 2 else 1 }
    }

    /** Where every ball goes when the board slides [dir], in the order slide() resolves them. */
    fun trace(cells: List<Int>, dir: Dir): List<Slide> {
        val out = mutableListOf<Slide>()
        for (line in 0 until SIZE) {
            val index = { k: Int -> when (dir) { Dir.LEFT -> line * SIZE + k; Dir.RIGHT -> line * SIZE + (SIZE - 1 - k); Dir.UP -> k * SIZE + line; Dir.DOWN -> (SIZE - 1 - k) * SIZE + line } }
            val from = (0 until SIZE).map { index(it) }.filter { cells[it] != 0 }
            var i = 0
            var dest = 0
            while (i < from.size) {
                val pair = i + 1 < from.size && cells[from[i]] == cells[from[i + 1]] && cells[from[i]] < tiers.size
                out += Slide(from[i], index(dest), cells[from[i]], pair)
                if (pair) out += Slide(from[i + 1], index(dest), cells[from[i + 1]], true)
                i += if (pair) 2 else 1
                dest++
            }
        }
        return out
    }

    internal fun slide(cells: List<Int>, dir: Dir): List<Int> {
        val out = MutableList(SIZE * SIZE) { 0 }
        for (line in 0 until SIZE) {
            val index = { k: Int -> when (dir) { Dir.LEFT -> line * SIZE + k; Dir.RIGHT -> line * SIZE + (SIZE - 1 - k); Dir.UP -> k * SIZE + line; Dir.DOWN -> (SIZE - 1 - k) * SIZE + line } }
            val tiles = (0 until SIZE).map { cells[index(it)] }.filter { it != 0 }
            val merged = mutableListOf<Int>()
            var i = 0
            while (i < tiles.size) {
                if (i + 1 < tiles.size && tiles[i] == tiles[i + 1] && tiles[i] < tiers.size) { merged += tiles[i] + 1; i += 2 } else { merged += tiles[i]; i++ }
            }
            merged.forEachIndexed { k, t -> out[index(k)] = t }
        }
        return out
    }
}

/** Word Guess: a five-letter Pokémon name in six tries. Only Pokémon names are accepted as guesses. */
object WordGuess {
    const val LENGTH = 5
    const val TRIES = 6

    val words: List<Pair<Int, String>> by lazy {
        (1..SilhouetteQuiz.LAST).mapNotNull { id -> Dex.speciesOrNull(id)?.name?.lowercase()?.takeIf { n -> n.length == LENGTH && n.all { it in 'a'..'z' } }?.let { id to it } }
    }

    fun answer(seed: Long, seen: Set<Int>): String {
        val known = words.filter { it.first in seen }
        return (if (known.size >= 3) known else words).let { it[Random(seed).nextInt(it.size)].second }
    }

    /** Every five-letter Pokémon name of any generation is a fair guess; only the answers are limited to the pictured ones. */
    private val accepted: Set<String> by lazy {
        Dex.species.mapNotNull { sp -> sp.name.lowercase().takeIf { n -> n.length == LENGTH && n.all { it in 'a'..'z' } } }.toSet()
    }

    fun valid(guess: String): Boolean = guess.lowercase() in accepted

    /** 2 right place, 1 elsewhere in the word, 0 not in the word (repeated letters counted the usual way). */
    fun feedback(answer: String, guess: String): List<Int> {
        val out = MutableList(LENGTH) { 0 }
        val left = answer.toMutableList()
        for (i in 0 until LENGTH) if (guess[i] == answer[i]) { out[i] = 2; left[i] = ' ' }
        for (i in 0 until LENGTH) if (out[i] == 0) { val at = left.indexOf(guess[i]); if (at >= 0) { out[i] = 1; left[at] = ' ' } }
        return out
    }

    fun points(solvedIn: Int?): Int = if (solvedIn == null) 0 else (TRIES + 1 - solvedIn).coerceIn(1, GameCorner.MAX_POINTS)
}

/** Guess the Pokémon: sixteen candidates and one hidden. Each question greys out what it rules out. */
object GuessThePokemon {
    const val CANDIDATES = 16

    sealed interface Question {
        data class OfType(val type: PokemonType) : Question
        data object TwoTypes : Question
        data object CanEvolve : Question
    }

    fun answer(q: Question, species: Int): Boolean {
        val form = Dex.defaultForm(species)
        return when (q) {
            is Question.OfType -> q.type in form.types
            Question.TwoTypes -> form.types.size == 2
            Question.CanEvolve -> Dex.evolutionsFrom(species).isNotEmpty()
        }
    }

    data class Round(val candidates: List<Int>, val target: Int, val asked: List<Question> = emptyList(), val out: Set<Int> = emptySet(), val guessed: Int? = null) {
        val over: Boolean get() = guessed != null
        val won: Boolean get() = guessed == target
        val points: Int get() = if (won) (GameCorner.MAX_POINTS + 1 - asked.size).coerceIn(1, GameCorner.MAX_POINTS) else 0

        fun ask(q: Question): Round {
            if (over || q in asked) return this
            val yes = answer(q, target)
            return copy(asked = asked + q, out = out + candidates.filter { answer(q, it) != yes })
        }

        fun guess(species: Int): Round = if (over || species !in candidates) this else copy(guessed = species)

        /** The questions worth asking: the types some candidate has, plus the two yes-or-no ones. */
        val questions: List<Question> get() = candidates.flatMap { Dex.defaultForm(it).types }.distinct().sortedBy { it.ordinal }.map { Question.OfType(it) } + Question.TwoTypes + Question.CanEvolve
    }

    fun start(seed: Long, seen: Set<Int>): Round {
        val rng = Random(seed)
        val c = pool(seen, CANDIDATES).shuffled(rng).take(CANDIDATES).let { if (it.size == CANDIDATES) it else (1..SilhouetteQuiz.LAST).shuffled(rng).take(CANDIDATES) }
        return Round(c, c[rng.nextInt(c.size)])
    }
}

/** Slide Puzzle: eight tiles of a Pokémon picture and a gap, 3 by 3. */
object SlidePuzzle {
    const val SIZE = 3

    /** Tile numbers 1 to 8 and 0 for the gap; solved is 1..8 then 0. Shuffled by legal moves, so always solvable. */
    fun start(seed: Long): List<Int> {
        val rng = Random(seed)
        var cells = solved
        var last = -1
        repeat(60) {
            val gap = cells.indexOf(0)
            val options = neighbours(gap).filter { it != last }
            val pick = options[rng.nextInt(options.size)]
            cells = swap(cells, gap, pick)
            last = gap
        }
        return if (cells == solved) swap(cells, cells.indexOf(0), neighbours(cells.indexOf(0)).first()) else cells
    }

    val solved: List<Int> = (1 until SIZE * SIZE).toList() + 0

    fun neighbours(i: Int): List<Int> {
        val r = i / SIZE
        val c = i % SIZE
        return listOfNotNull(if (r > 0) i - SIZE else null, if (r < SIZE - 1) i + SIZE else null, if (c > 0) i - 1 else null, if (c < SIZE - 1) i + 1 else null)
    }

    private fun swap(cells: List<Int>, a: Int, b: Int) = cells.toMutableList().also { it[a] = cells[b]; it[b] = cells[a] }

    /** Slides the tile at [i] into the gap if they touch. */
    fun tap(cells: List<Int>, i: Int): List<Int> { val gap = cells.indexOf(0); return if (i in neighbours(gap)) swap(cells, gap, i) else cells }

    fun points(moves: Int): Int = when { moves <= 30 -> 5; moves <= 45 -> 4; moves <= 70 -> 3; moves <= 110 -> 2; else -> 1 }
}

/** Berry Sort: tubes of berries to sort by flavour; pour the top run of one tube onto the same flavour or an empty tube. */
object BerrySort {
    const val CAPACITY = 4
    const val FLAVOURS = 4
    val flavours = listOf("sweet", "dry", "sour", "spicy")

    /** Tubes bottom to top; four full tubes of mixed berries and two empty ones. */
    fun start(seed: Long): List<List<Int>> {
        val rng = Random(seed)
        val all = (0 until FLAVOURS).flatMap { f -> List(CAPACITY) { f } }.shuffled(rng)
        return all.chunked(CAPACITY) + listOf(emptyList(), emptyList())
    }

    fun pour(tubes: List<List<Int>>, from: Int, to: Int): List<List<Int>> {
        if (from == to || tubes[from].isEmpty() || tubes[to].size >= CAPACITY) return tubes
        val top = tubes[from].last()
        if (tubes[to].isNotEmpty() && tubes[to].last() != top) return tubes
        val run = tubes[from].takeLastWhile { it == top }
        val moved = run.take(CAPACITY - tubes[to].size)
        return tubes.mapIndexed { i, t -> when (i) { from -> t.dropLast(moved.size); to -> t + moved; else -> t } }
    }

    fun solved(tubes: List<List<Int>>): Boolean = tubes.all { it.isEmpty() || (it.size == CAPACITY && it.distinct().size == 1) }

    fun points(moves: Int): Int = when { moves <= 14 -> 5; moves <= 20 -> 4; moves <= 28 -> 3; moves <= 40 -> 2; else -> 1 }
}

/** Sudoku: the real 9 by 9 game with numbers. Three lives; a wrong number costs one and is not placed. */
object Sudoku {
    const val SIZE = 9
    const val LIVES = 3
    const val CELLS = SIZE * SIZE
    private const val KEEP = 34

    /** [solution] holds 1 to 9 for every cell; [given] are the cells shown from the start. The puzzle has exactly one solution. */
    data class Puzzle(val solution: List<Int>, val given: Set<Int>)

    fun peers(i: Int): List<Int> {
        val r = i / SIZE
        val c = i % SIZE
        return (0 until CELLS).filter { j -> j != i && (j / SIZE == r || j % SIZE == c || (j / SIZE / 3 == r / 3 && j % SIZE / 3 == c / 3)) }
    }

    private val peerTable: List<List<Int>> by lazy { (0 until CELLS).map { peers(it) } }

    fun start(seed: Long): Puzzle {
        val rng = Random(seed)
        val solution = fill(MutableList(CELLS) { 0 }, rng) ?: error("a Sudoku board always fills")
        var given = (0 until CELLS).toSet()
        for (cell in (0 until CELLS).shuffled(rng)) {
            if (given.size <= KEEP) break
            val trial = given - cell
            if (solutions(solution, trial, 2) == 1) given = trial
        }
        return Puzzle(solution, given)
    }

    private fun fill(grid: MutableList<Int>, rng: Random): List<Int>? {
        val at = grid.indexOf(0)
        if (at < 0) return grid.toList()
        for (v in (1..SIZE).shuffled(rng)) {
            if (peerTable[at].none { grid[it] == v }) {
                grid[at] = v
                fill(grid, rng)?.let { return it }
                grid[at] = 0
            }
        }
        return null
    }

    /** How many fillings of the blanks obey the rules, counted up to [limit]. */
    internal fun solutions(solution: List<Int>, given: Set<Int>, limit: Int): Int {
        val grid = MutableList(CELLS) { if (it in given) solution[it] else 0 }
        var count = 0
        fun go() {
            if (count >= limit) return
            var best = -1
            var bestOptions = emptyList<Int>()
            for (i in 0 until CELLS) if (grid[i] == 0) {
                val used = peerTable[i].map { grid[it] }.toSet()
                val options = (1..SIZE).filter { it !in used }
                if (best == -1 || options.size < bestOptions.size) { best = i; bestOptions = options }
                if (options.isEmpty()) return
            }
            if (best == -1) { count++; return }
            for (v in bestOptions) { grid[best] = v; go(); grid[best] = 0 }
        }
        go()
        return count
    }

    /** Solved: 5 less a point for each mistake and each hint, never under 1. Out of lives: 1 if over half the blanks were filled, else 0. */
    fun points(solved: Boolean, mistakes: Int, hints: Int, filled: Int, blanks: Int): Int =
        if (solved) (GameCorner.MAX_POINTS - mistakes - hints).coerceIn(1, GameCorner.MAX_POINTS) else if (blanks > 0 && filled * 2 > blanks) 1 else 0
}
