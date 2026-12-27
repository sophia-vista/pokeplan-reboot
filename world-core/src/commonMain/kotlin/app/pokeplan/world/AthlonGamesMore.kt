package app.pokeplan.world

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class Spot(val x: Double, val y: Double)

private fun near(a: Spot, b: Spot, reach: Double): Boolean = hypot(a.x - b.x, a.y - b.y) <= reach

private fun toward(from: Spot, to: Spot, step: Double): Spot {
    val far = hypot(to.x - from.x, to.y - from.y)
    return if (far <= step) to else Spot(from.x + (to.x - from.x) / far * step, from.y + (to.y - from.y) / far * step)
}

class PennantGame(stars: List<Int>, energy: List<Double>, seed: Long) : AthlonGame(34.0, stars, energy, seed) {
    var runner = BASE
        private set
    var target = BASE
        private set
    var flags: List<Spot> = List(FLAGS) { flag() }
        private set
    var carried = 0
        private set
    var banked = 0
        private set
    val rivals = MutableList(RIVALS) { flag() }
    private val goals = MutableList(RIVALS) { 0 }

    val home: Boolean get() = near(runner, BASE, REACH)
    override val performance: Double get() = (banked / TARGET).coerceIn(0.0, 1.0)

    fun tap(x: Double, y: Double) {
        if (!done) target = Spot(x.coerceIn(0.0, 1.0), y.coerceIn(0.0, 1.0))
    }

    private fun flag(): Spot = Spot(0.1 + random.nextDouble() * 0.8, 0.1 + random.nextDouble() * 0.55)

    override fun advance(seconds: Double) {
        val speed = (0.42 + 0.03 * stars[active]) * (1.0 - 0.15 * carried) * (if (tired) 0.65 else 1.0)
        val before = runner
        runner = toward(runner, target, speed * seconds)
        if (before != runner) spend(active, seconds * 0.03)
        if (carried < MOST) flags.firstOrNull { near(it, runner, REACH) }?.let { got ->
            flags = flags - got + flag()
            carried++
        }
        if (home && carried > 0) {
            banked += if (carried == MOST) MOST + 1 else carried
            carried = 0
        }
        rivals.indices.forEach { i ->
            val goal = flags[(goals[i] + i) % flags.size]
            rivals[i] = toward(rivals[i], goal, (0.12 + 0.03 * i + 0.08 * progress) * seconds)
            if (rivals[i] == goal) {
                flags = flags - goal + flag()
                goals[i] = random.nextInt(FLAGS)
            }
        }
    }

    companion object {
        val BASE = Spot(0.5, 0.9)
        const val FLAGS = 4
        const val MOST = 3
        const val RIVALS = 3
        const val REACH = 0.08
        private const val TARGET = 20.0
    }
}

class CircleGame(stars: List<Int>, energy: List<Double>, seed: Long) : AthlonGame(30.0, stars, energy, seed) {
    var points = 0
        private set
    var value = VALUES.first()
        private set
    var hold = 0.5
        private set
    var wait = 0.0
        private set
    var won = false
        private set

    val open: Boolean get() = wait <= 0.0
    override val performance: Double get() = (points / TARGET).coerceIn(0.0, 1.0)

    fun push() {
        if (done || !open) return
        hold += (0.075 + 0.012 * stars[active]) * (if (tired) 0.4 else 1.0)
        spend(active, 0.016)
        if (hold >= 1.0) {
            points += value
            won = true
            next()
        }
    }

    fun skip() {
        if (done || !open) return
        won = false
        next()
        wait = 0.4
    }

    private fun next() {
        wait = 0.9
        hold = 0.5
        value = VALUES[random.nextInt(VALUES.size)]
    }

    override fun advance(seconds: Double) {
        if (wait > 0.0) {
            wait -= seconds
            return
        }
        hold -= seconds * (0.12 + 0.06 * value) * (0.8 + 0.5 * progress)
        if (hold <= 0.0) {
            won = false
            next()
        }
    }

    companion object {
        val VALUES = listOf(1, 2, 3, 5)
        private const val TARGET = 34.0
    }
}

data class Shot(val goal: Int, val flight: Double)

class GoalGame(stars: List<Int>, energy: List<Double>, seed: Long) : AthlonGame(30.0, stars, energy, seed) {
    var points = 0
        private set
    var gold = 0
        private set
    var shot: Shot? = null
        private set
    var last = -1
        private set
    var scored = false
        private set
    private var landed = 0.0
    private var turn = 4.0

    val age: Double get() = time - landed
    val keeper: Double get() = (time * (1.6 + 1.4 * progress) + 0.6 * sin(time * 2.3)) % (2 * PI)
    override val performance: Double get() = (points / TARGET).coerceIn(0.0, 1.0)

    fun tap(x: Double, y: Double) {
        if (done || shot != null) return
        val goal = GOALS.indices.minByOrNull { hypot(GOALS[it].x - x, GOALS[it].y - y) } ?: return
        shot = Shot(goal, FLIGHT)
        spend(active, 0.025)
    }

    fun angle(goal: Int): Double = (atan2(GOALS[goal].y - 0.5, GOALS[goal].x - 0.5) + 2 * PI) % (2 * PI)

    fun blocked(goal: Int): Boolean {
        val apart = abs(keeper - angle(goal))
        return minOf(apart, 2 * PI - apart) < GUARD - 0.05 * stars[active]
    }

    override fun advance(seconds: Double) {
        turn -= seconds
        if (turn <= 0.0 && shot == null) {
            gold = (gold + 1 + random.nextInt(GOALS.size - 1)) % GOALS.size
            turn = 3.5 - progress
        }
        shot?.let { flying ->
            val flight = flying.flight - seconds * (if (tired) 0.6 else 1.0)
            shot = if (flight > 0.0) flying.copy(flight = flight) else {
                scored = !blocked(flying.goal)
                if (scored) points += if (flying.goal == gold) 3 else 1
                last = flying.goal
                landed = time
                null
            }
        }
    }

    companion object {
        val GOALS = listOf(Spot(0.1, 0.14), Spot(0.9, 0.14), Spot(0.9, 0.86), Spot(0.1, 0.86))
        const val FLIGHT = 0.45
        const val GUARD = 1.1
        private const val TARGET = 34.0
    }
}

data class Disc(val x: Double, val y: Double, val speed: Double)

class DiscGame(stars: List<Int>, energy: List<Double>, seed: Long) : AthlonGame(30.0, stars, energy, seed) {
    var points = 0
        private set
    var spot = Spot(0.5, 0.7)
        private set
    var target = Spot(0.5, 0.7)
        private set
    var discs: List<Disc> = emptyList()
        private set
    var caught: Spot? = null
        private set
    private var caughtWhen = 0.0
    private var wait = 0.4

    val caughtAge: Double get() = time - caughtWhen
    val reach: Double get() = 0.08 + 0.012 * stars[active]
    override val performance: Double get() = (points / TARGET).coerceIn(0.0, 1.0)

    fun tap(x: Double, y: Double) {
        if (!done) target = Spot(x.coerceIn(0.08, 0.92), y.coerceIn(0.12, 0.92))
    }

    fun worth(y: Double): Int = when {
        y < 0.45 -> 1
        y < 0.66 -> 2
        y < 0.86 -> 3
        else -> 5
    }

    override fun advance(seconds: Double) {
        val before = spot
        spot = toward(spot, target, (0.55 + 0.04 * stars[active]) * (if (tired) 0.6 else 1.0) * seconds)
        if (before != spot) spend(active, seconds * 0.035)
        wait -= seconds
        if (wait <= 0.0) {
            discs = discs + Disc(0.1 + random.nextDouble() * 0.8, 0.0, 0.34 + 0.2 * progress + random.nextDouble() * 0.08)
            wait = 1.25 - 0.45 * progress
        }
        val moved = discs.map { it.copy(y = it.y + it.speed * seconds) }
        val got = moved.filter { abs(it.x - spot.x) <= reach && abs(it.y - spot.y) <= 0.05 }
        if (got.isNotEmpty()) {
            points += got.size * worth(spot.y)
            caught = spot
            caughtWhen = time
        }
        discs = moved.filter { it !in got && it.y < 1.0 }
    }

    companion object {
        private const val TARGET = 44.0
    }
}

class RingGame(stars: List<Int>, energy: List<Double>, seed: Long) : AthlonGame(30.0, stars, energy, seed) {
    var drops = 0
        private set
    var stuck = 0.0
        private set
    var splash = -1
        private set
    private var splashed = 0.0
    val away = MutableList(RIVALS) { 0.0 }
    private val pace = List(RIVALS) { 1.3 + random.nextDouble() * 0.9 }

    val splashAge: Double get() = time - splashed
    val reach: Double get() = 0.24 + 0.025 * stars[active] - if (tired) 0.12 else 0.0
    override val performance: Double get() = (drops / TARGET).coerceIn(0.0, 1.0)

    fun side(rival: Int): Double = sin(time * pace[rival] * (1.0 + 0.6 * progress) + rival * 2.0)
    fun open(rival: Int): Boolean = away[rival] == 0.0 && abs(side(rival)) >= 1.0 - reach
    fun at(rival: Int): Spot = Spot(0.5 + 0.34 * side(rival), 0.28 + 0.16 * rival)

    fun tackle(rival: Int) {
        if (done || stuck > 0.0 || rival !in away.indices || away[rival] > 0.0) return
        spend(active, 0.025)
        if (open(rival)) {
            drops++
            away[rival] = 1.4
            splash = rival
            splashed = time
        } else stuck = 0.9
    }

    fun tap(x: Double, y: Double) {
        val rival = (0 until RIVALS).minByOrNull { hypot(at(it).x - x, at(it).y - y) } ?: return
        tackle(rival)
    }

    override fun advance(seconds: Double) {
        stuck = (stuck - seconds).coerceAtLeast(0.0)
        away.indices.forEach { away[it] = (away[it] - seconds).coerceAtLeast(0.0) }
    }

    companion object {
        const val RIVALS = 3
        private const val TARGET = 18.0
    }
}
