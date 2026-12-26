package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.PokemonType
import kotlin.random.Random

private fun pool(seen: Set<Int>, min: Int): List<Int> = seen.filter { it in 1..SilhouetteQuiz.LAST }.sorted().let { if (it.size >= min) it else (1..SilhouetteQuiz.LAST).toList() }

object SoundMemory {
    const val PADS = 4
    const val ROUNDS = 5

    fun pads(seed: Long, seen: Set<Int>): List<Int> = pool(seen, PADS).shuffled(Random(seed)).take(PADS)

    fun sequence(seed: Long): List<Int> { val rng = Random(seed + 1); return List(ROUNDS + 1) { rng.nextInt(PADS) } }

    fun length(round: Int): Int = round + 1

    enum class Check { WRONG, MORE, DONE }

    fun check(sequence: List<Int>, round: Int, tapped: List<Int>): Check = when {
        tapped.indices.any { tapped[it] != sequence[it] } -> Check.WRONG
        tapped.size >= length(round) -> Check.DONE
        else -> Check.MORE
    }

    fun points(roundsDone: Int): Int = roundsDone.coerceIn(0, GameCorner.MAX_POINTS)
}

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

object BallMerge {
    const val SIZE = 4
    val tiers = listOf("poke-ball", "great-ball", "ultra-ball", "premier-ball", "luxury-ball", "timer-ball", "nest-ball", "net-ball", "dive-ball", "repeat-ball", "master-ball")

    enum class Dir { LEFT, RIGHT, UP, DOWN }

    data class Slide(val from: Int, val to: Int, val tier: Int, val merged: Boolean)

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

    private val accepted: Set<String> by lazy {
        Dex.species.mapNotNull { sp -> sp.name.lowercase().takeIf { n -> n.length == LENGTH && n.all { it in 'a'..'z' } } }.toSet()
    }

    fun valid(guess: String): Boolean = guess.lowercase() in accepted

    fun feedback(answer: String, guess: String): List<Int> {
        val out = MutableList(LENGTH) { 0 }
        val left = answer.toMutableList()
        for (i in 0 until LENGTH) if (guess[i] == answer[i]) { out[i] = 2; left[i] = ' ' }
        for (i in 0 until LENGTH) if (out[i] == 0) { val at = left.indexOf(guess[i]); if (at >= 0) { out[i] = 1; left[at] = ' ' } }
        return out
    }

    fun points(solvedIn: Int?): Int = if (solvedIn == null) 0 else (TRIES + 1 - solvedIn).coerceIn(1, GameCorner.MAX_POINTS)
}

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

        val questions: List<Question> get() = candidates.flatMap { Dex.defaultForm(it).types }.distinct().sortedBy { it.ordinal }.map { Question.OfType(it) } + Question.TwoTypes + Question.CanEvolve
    }

    fun start(seed: Long, seen: Set<Int>): Round {
        val rng = Random(seed)
        val c = pool(seen, CANDIDATES).shuffled(rng).take(CANDIDATES).let { if (it.size == CANDIDATES) it else (1..SilhouetteQuiz.LAST).shuffled(rng).take(CANDIDATES) }
        return Round(c, c[rng.nextInt(c.size)])
    }
}

object SlidePuzzle {
    const val SIZE = 3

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

    fun tap(cells: List<Int>, i: Int): List<Int> { val gap = cells.indexOf(0); return if (i in neighbours(gap)) swap(cells, gap, i) else cells }

    fun points(moves: Int): Int = when { moves <= 30 -> 5; moves <= 45 -> 4; moves <= 70 -> 3; moves <= 110 -> 2; else -> 1 }
}

object BerrySort {
    const val CAPACITY = 4
    const val FLAVOURS = 4
    val flavours = listOf("sweet", "dry", "sour", "spicy")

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

object Sudoku {
    const val SIZE = 9
    const val LIVES = 3
    const val CELLS = SIZE * SIZE
    private const val KEEP = 34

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

    fun points(solved: Boolean, mistakes: Int, hints: Int, filled: Int, blanks: Int): Int =
        if (solved) (GameCorner.MAX_POINTS - mistakes - hints).coerceIn(1, GameCorner.MAX_POINTS) else if (blanks > 0 && filled * 2 > blanks) 1 else 0
}

object LevelTower {
    const val START = 5
    const val TOWERS = 3

    sealed interface Room {
        data class Foe(val level: Int) : Room
        data object Double : Room
        data class Drain(val by: Int) : Room
    }

    data class Tower(val rooms: List<Room>, val boss: Int?)

    data class Run(val towers: List<Tower>, val tower: Int = 0, val cleared: Set<Int> = emptySet(), val level: Int = START, val lost: Boolean = false) {
        val won: Boolean get() = tower >= towers.size
        val over: Boolean get() = lost || won
        val points: Int get() = when { won -> GameCorner.MAX_POINTS; tower == 2 -> 3; tower == 1 -> 1; else -> 0 }

        fun enter(room: Int): Run {
            if (over || room in cleared || room !in towers[tower].rooms.indices) return this
            val after = after(level, towers[tower].rooms[room]) ?: return copy(lost = true)
            return advance(copy(level = after, cleared = cleared + room))
        }

        fun fightBoss(): Run {
            val boss = towers.getOrNull(tower)?.boss ?: return this
            if (over || cleared.size < towers[tower].rooms.size) return this
            return if (level > boss) copy(level = level + boss, tower = tower + 1, cleared = emptySet()) else copy(lost = true)
        }

        private fun advance(run: Run): Run =
            if (run.cleared.size == towers[run.tower].rooms.size && towers[run.tower].boss == null) run.copy(tower = run.tower + 1, cleared = emptySet()) else run
    }

    fun after(level: Int, room: Room): Int? = when (room) {
        is Room.Foe -> if (level > room.level) level + room.level else null
        Room.Double -> level * 2
        is Room.Drain -> (level - room.by).coerceAtLeast(1)
    }

    fun best(level: Int, rooms: List<Room>): Int? =
        if (rooms.isEmpty()) level
        else rooms.indices.mapNotNull { i -> after(level, rooms[i])?.let { best(it, rooms.filterIndexed { j, _ -> j != i }) } }.maxOrNull()

    fun start(seed: Long): Run {
        val rng = Random(seed)
        var level = START
        val towers = (0 until TOWERS).map { t ->
            val rooms = mutableListOf<Room>()
            var at = level
            fun foe(from: Int, until: Int) {
                val l = rng.nextInt(from, until)
                rooms += Room.Foe(l)
                at += l
            }
            repeat(2) { foe(at / 2, at) }
            val before = at
            rooms += Room.Double
            at *= 2
            foe(before, at)
            if (t > 0) foe(at / 2, at)
            if (t > 0) {
                val by = rng.nextInt(2, START + 1)
                rooms += Room.Drain(by)
            }
            val top = checkNotNull(best(level, rooms))
            val boss = if (t == TOWERS - 1) top - 1 else null
            level = top
            Tower(rooms.shuffled(rng), boss)
        }
        return Run(towers)
    }
}

object GateRun {
    const val ROWS = 8
    const val LANES = 3
    const val START = 10

    sealed interface Gate {
        data class Add(val n: Int) : Gate
        data class Times(val n: Int) : Gate
        data class Take(val n: Int) : Gate
    }

    fun through(count: Int, gate: Gate): Int = when (gate) {
        is Gate.Add -> count + gate.n
        is Gate.Times -> count * gate.n
        is Gate.Take -> (count - gate.n).coerceAtLeast(1)
    }

    data class Run(val rows: List<List<Gate>>, val path: List<Int> = emptyList(), val count: Int = START) {
        val lane: Int get() = path.lastOrNull() ?: LANES / 2
        val over: Boolean get() = path.size == rows.size
        val open: List<Int> get() = if (over) emptyList() else (0 until LANES).filter { kotlin.math.abs(it - lane) <= 1 }

        fun step(to: Int): Run = if (to !in open) this else copy(path = path + to, count = through(count, rows[path.size][to]))
    }

    fun best(rows: List<List<Gate>>): Int {
        var at = List(LANES) { if (it == LANES / 2) START else null }
        rows.forEach { row ->
            at = (0 until LANES).map { to ->
                (to - 1..to + 1).mapNotNull { at.getOrNull(it) }.maxOfOrNull { through(it, row[to]) }
            }
        }
        return at.filterNotNull().max()
    }

    fun points(count: Int, best: Int): Int = (count.toLong() * GameCorner.MAX_POINTS / best).toInt().coerceIn(0, GameCorner.MAX_POINTS)

    fun start(seed: Long): Run {
        val rng = Random(seed)
        val rows = List(ROWS) { row ->
            val times = if (row % 3 == 2) rng.nextInt(LANES) else -1
            List(LANES) { lane ->
                when {
                    lane == times -> Gate.Times(2 + rng.nextInt(2))
                    rng.nextInt(4) == 0 -> Gate.Take(5 * rng.nextInt(1, 7))
                    else -> Gate.Add(5 * rng.nextInt(1, 9))
                }
            }
        }
        return Run(rows)
    }
}

object FlowShooter {
    const val QUEUES = 3
    const val SLOTS = 5
    const val AMMO = 10
    const val EMPTY = -1

    data class Picture(val width: Int, val cells: List<Int>) {
        val height: Int get() = cells.size / width
        val blocks: Int get() = cells.count { it != EMPTY }
    }

    data class Shooter(val colour: Int, val ammo: Int)

    data class Shot(val picture: Picture, val left: Int, val hits: List<Int>)

    fun lanes(picture: Picture): List<IntProgression> {
        val w = picture.width
        val h = picture.height
        val bottom = (0 until w).map { x -> (h - 1) * w + x downTo x step w }
        val right = (h - 1 downTo 0).map { y -> y * w + w - 1 downTo y * w }
        val top = (w - 1 downTo 0).map { x -> x..(h - 1) * w + x step w }
        val left = (0 until h).map { y -> y * w..y * w + w - 1 }
        return bottom + right + top + left
    }

    fun lap(picture: Picture, shooter: Shooter): Shot {
        val cells = picture.cells.toMutableList()
        var left = shooter.ammo
        val hits = mutableListOf<Int>()
        for (lane in lanes(picture)) {
            if (left == 0) break
            val first = lane.firstOrNull { cells[it] != EMPTY } ?: continue
            if (cells[first] == shooter.colour) {
                cells[first] = EMPTY
                hits += first
                left--
            }
        }
        return Shot(picture.copy(cells = cells), left, hits)
    }

    data class Round(val picture: Picture, val queues: List<List<Shooter>>, val slots: List<Shooter> = emptyList(), val total: Int = picture.blocks) {
        val cleared: Boolean get() = picture.blocks == 0
        val jammed: Boolean get() = slots.size > SLOTS
        val stuck: Boolean get() = !cleared && queues.all { it.isEmpty() } && slots.none { lap(picture, it).hits.isNotEmpty() }
        val over: Boolean get() = cleared || jammed || stuck
        val points: Int get() = if (cleared) GameCorner.MAX_POINTS else (total - picture.blocks) * GameCorner.MAX_POINTS / total

        fun fromQueue(q: Int): Round {
            val shooter = queues.getOrNull(q)?.firstOrNull()
            if (over || shooter == null) return this
            return send(shooter, queues.mapIndexed { i, list -> if (i == q) list.drop(1) else list }, slots)
        }

        fun fromSlot(s: Int): Round {
            val shooter = slots.getOrNull(s)
            if (over || shooter == null) return this
            return send(shooter, queues, slots.filterIndexed { i, _ -> i != s })
        }

        private fun send(shooter: Shooter, queues: List<List<Shooter>>, slots: List<Shooter>): Round {
            val shot = lap(picture, shooter)
            val rest = if (shot.left > 0 && shot.picture.cells.any { it == shooter.colour }) slots + Shooter(shooter.colour, shot.left) else slots
            return copy(picture = shot.picture, queues = queues, slots = rest)
        }
    }

    fun solution(picture: Picture, rng: Random): List<Shooter> {
        var left = picture
        val order = mutableListOf<Shooter>()
        while (left.blocks > 0) {
            val open = lanes(left).mapNotNull { lane -> lane.firstOrNull { left.cells[it] != EMPTY }?.let { left.cells[it] } }.distinct()
            val colour = open[rng.nextInt(open.size)]
            val shot = lap(left, Shooter(colour, AMMO))
            order += Shooter(colour, shot.hits.size)
            left = shot.picture
        }
        return order
    }

    fun start(picture: Picture, seed: Long): Round {
        val rng = Random(seed)
        val queues = List(QUEUES) { mutableListOf<Shooter>() }
        solution(picture, rng).forEach { queues[rng.nextInt(QUEUES)] += it }
        return Round(picture, queues)
    }
}
