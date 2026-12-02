package app.pokeplan.world

import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.random.Random

/** WORLD 3.8: the Game Corner's optional minigames credit extra elapsed expedition time; nothing here pays anything. */
object GameCorner {
    const val MAX_POINTS = 5
    const val BASE_MINUTES = 3
    const val MINUTES_PER_POINT = 3
    const val FULL_PLAYS = 3
    const val EASE = 0.8
    const val EASE_FLOOR = 0.25
    const val WINDOW_MILLIS = 60L * 60 * 1000
    const val KEPT_ROUNDS = 30

    fun minutes(points: Int): Int = BASE_MINUTES + MINUTES_PER_POINT * points.coerceIn(0, MAX_POINTS)

    fun recentPlays(rounds: List<GameRound>, now: Long): Int = rounds.count { it.at in (now - WINDOW_MILLIS)..now }

    /** The first [FULL_PLAYS] rounds in an hour pay in full; each further one pays [EASE] of the one before, never below [EASE_FLOOR]. */
    fun multiplier(recent: Int): Double = if (recent < FULL_PLAYS) 1.0 else max(EASE_FLOOR, EASE.pow(recent - FULL_PLAYS + 1))

    fun creditMillis(points: Int, recent: Int): Long = (minutes(points) * 60_000L * multiplier(recent)).roundToLong()
}

/** Voltorb Flip: a 5×5 board of ×1, ×2, ×3 and Voltorb cards. A Voltorb ends the round and keeps what was banked. */
object VoltorbFlip {
    const val SIZE = 5
    const val VOLTORBS = 6
    const val TWOS = 4
    const val THREES = 3
    const val POINT_EVERY = 5

    data class Board(val cells: List<Int>, val start: Int) {
        fun at(row: Int, col: Int): Int = cells[row * SIZE + col]
        fun rowSum(row: Int): Int = (0 until SIZE).sumOf { at(row, it) }
        fun colSum(col: Int): Int = (0 until SIZE).sumOf { at(it, col) }
        fun rowVoltorbs(row: Int): Int = (0 until SIZE).count { at(row, it) == 0 }
        fun colVoltorbs(col: Int): Int = (0 until SIZE).count { at(it, col) == 0 }
        val big: Set<Int> get() = cells.indices.filter { cells[it] >= 2 }.toSet()
    }

    data class Round(val board: Board, val flipped: Set<Int> = setOf(board.start), val hitVoltorb: Boolean = false, val tookIt: Boolean = false) {
        val banked: Int get() = flipped.sumOf { board.cells[it] }
        val won: Boolean get() = flipped.containsAll(board.big)
        val over: Boolean get() = hitVoltorb || tookIt || won
        val points: Int get() = if (won) GameCorner.MAX_POINTS else (banked / POINT_EVERY).coerceAtMost(GameCorner.MAX_POINTS)

        fun flip(index: Int): Round {
            if (over || index !in board.cells.indices || index in flipped) return this
            val next = flipped + index
            return copy(flipped = next, hitVoltorb = board.cells[index] == 0)
        }

        fun takeIt(): Round = if (over) this else copy(tookIt = true)
    }

    /** The same seed always gives the same board. One ×1 card starts face up, so no round begins with a blind guess. */
    fun board(seed: Long): Board {
        val rng = Random(seed)
        val cells = (List(VOLTORBS) { 0 } + List(TWOS) { 2 } + List(THREES) { 3 } + List(SIZE * SIZE - VOLTORBS - TWOS - THREES) { 1 }).shuffled(rng)
        val start = cells.indices.filter { cells[it] == 1 }.random(rng)
        return Board(cells, start)
    }

    fun start(seed: Long): Round = Round(board(seed))
}

/** Who's That Pokémon?: five silhouettes, four choices each. Species are Dex numbers 1 to [LAST], the range of the bundled Showdown sprites. */
object SilhouetteQuiz {
    const val LAST = 649
    const val ROUNDS = 5
    const val CHOICES = 4

    data class Question(val answer: Int, val choices: List<Int>)

    /** [seen] are the species the player has met; answers come from them when there are enough, otherwise from any species. */
    fun questions(seed: Long, seen: Set<Int>): List<Question> {
        val rng = Random(seed)
        val all = (1..LAST).toList()
        val pool = seen.filter { it in 1..LAST }.sorted().let { if (it.size >= ROUNDS) it else all }
        val answers = pool.shuffled(rng).take(ROUNDS)
        return answers.map { a ->
            val others = all.filter { it != a }.shuffled(rng).take(CHOICES - 1)
            Question(a, (others + a).shuffled(rng))
        }
    }

    fun points(correct: Int): Int = correct.coerceIn(0, GameCorner.MAX_POINTS)
}
