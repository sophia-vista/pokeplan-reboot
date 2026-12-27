package app.pokeplan.world

import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

sealed class AthlonGame(val length: Double, val stars: List<Int>, start: List<Double>, seed: Long) {
    protected val random = Random(seed)
    var time = 0.0
        private set
    var active = start.indices.maxByOrNull { start[it] } ?: 0
        protected set
    val energy: MutableList<Double> = start.toMutableList()

    val done: Boolean get() = time >= length
    val progress: Double get() = (time / length).coerceIn(0.0, 1.0)
    val left: Int get() = (length - time).toInt().coerceAtLeast(0)
    abstract val performance: Double

    fun step(seconds: Double) {
        if (done) return
        val passed = seconds.coerceIn(0.0, MAX_STEP)
        time += passed
        energy.indices.filter { it != active }.forEach { spend(it, -passed * BENCH) }
        advance(passed)
    }

    open fun swap(to: Int) {
        if (!done && to in energy.indices) active = to
    }

    protected abstract fun advance(seconds: Double)

    protected fun spend(who: Int, amount: Double) {
        energy[who] = (energy[who] - amount).coerceIn(0.0, 1.0)
    }

    protected val tired: Boolean get() = energy[active] <= 0.0

    companion object {
        const val MAX_STEP = 0.1
        private const val BENCH = 0.025

        fun of(event: AthlonEvent, stars: List<Int>, energy: List<Double>, seed: Long): AthlonGame = when (event) {
            AthlonEvent.HURDLE_DASH -> HurdleGame(stars, energy, seed)
            AthlonEvent.RELAY_RUN -> RelayGame(stars, energy, seed)
            AthlonEvent.BLOCK_SMASH -> SmashGame(stars, energy, seed)
            AthlonEvent.SNOW_THROW -> SnowGame(stars, energy, seed)
            AthlonEvent.LAMP_JUMP -> LampGame(stars, energy, seed)
            AthlonEvent.PENNANT_CAPTURE -> PennantGame(stars, energy, seed)
            AthlonEvent.CIRCLE_PUSH -> CircleGame(stars, energy, seed)
            AthlonEvent.GOAL_ROLL -> GoalGame(stars, energy, seed)
            AthlonEvent.DISC_CATCH -> DiscGame(stars, energy, seed)
            AthlonEvent.RING_DROP -> RingGame(stars, energy, seed)
        }
    }
}

class HurdleGame(stars: List<Int>, energy: List<Double>, seed: Long) : AthlonGame(32.0, stars, energy, seed) {
    var distance = 0.0
        private set
    var cleared = 0
        private set
    var passed = 0
        private set
    var sprinting = false
        private set
    var stumble = 0.0
        private set
    var air = 0.0
        private set
    private var jumped = false

    val gap: Double get() = passed + 1.0 - distance
    val window: Double get() = 0.16 + 0.03 * stars[active]
    override val performance: Double get() = (cleared.toDouble() / CLEARS).coerceIn(0.0, 1.0)

    fun sprint() {
        sprinting = !sprinting
    }

    fun jump() {
        if (done || air > 0.0) return
        air = AIR
        if (gap <= window) jumped = true
    }

    override fun swap(to: Int) {
        if (to == active) return
        super.swap(to)
        stumble = maxOf(stumble, 0.4)
    }

    override fun advance(seconds: Double) {
        val hurry = sprinting && !tired
        if (hurry) spend(active, seconds * 0.035)
        val pace = (0.65 + 0.3 * progress) * (if (hurry) 1.35 else 1.0) * (if (stumble > 0.0) 0.5 else 1.0) * (if (tired) 0.8 else 1.0)
        distance += pace * seconds
        stumble = (stumble - seconds).coerceAtLeast(0.0)
        air = (air - seconds).coerceAtLeast(0.0)
        if (distance >= passed + 1.0) {
            if (jumped) cleared++ else stumble = 0.8
            jumped = false
            passed++
        }
    }

    companion object {
        const val CLEARS = 24
        const val AIR = 0.45
    }
}

class RelayGame(stars: List<Int>, energy: List<Double>, seed: Long) : AthlonGame(36.0, stars, energy, seed) {
    var distance = 0.0
        private set
    var burst = 0.0
        private set
    var stumble = 0.0
        private set
    var next = (active + 1) % stars.size
        private set
    private var passedLap = -1

    val lap: Int get() = (distance / LAP).toInt() + 1
    val around: Double get() = distance % LAP / LAP
    val inZone: Boolean get() = around >= 1.0 - ZONE
    override val performance: Double get() = (distance / TARGET).coerceIn(0.0, 1.0)

    fun choose(who: Int) {
        if (who != active && who in energy.indices) next = who
    }

    fun pass() {
        if (done) return
        if (inZone && passedLap != lap) burst = 1.5 else stumble = 0.8
        passedLap = lap
        val from = active
        super.swap(next)
        next = from
    }

    override fun swap(to: Int) = choose(to)

    override fun advance(seconds: Double) {
        spend(active, seconds / (8.0 + 2.0 * stars[active]))
        val pace = (0.55 + 0.45 * energy[active]) * (0.9 + 0.04 * stars[active]) * (if (burst > 0.0) 1.35 else 1.0) * (if (stumble > 0.0) 0.5 else 1.0)
        distance += pace * seconds
        burst = (burst - seconds).coerceAtLeast(0.0)
        stumble = (stumble - seconds).coerceAtLeast(0.0)
    }

    companion object {
        const val LAP = 6.0
        const val ZONE = 0.18
        const val LAPS = 6
        private const val TARGET = LAPS * LAP
    }
}

class SmashGame(stars: List<Int>, energy: List<Double>, seed: Long) : AthlonGame(30.0, stars, energy, seed) {
    var blocks = 0.0
        private set
    var rhythm = 1
        private set
    var hits = 0
        private set
    private var last = -1.0
    private var beat = 0.0
    private var steady = 0

    val gold: Boolean get() = hits % GOLD_EVERY == GOLD_EVERY - 1
    val sinceHit: Double get() = if (last < 0.0) Double.MAX_VALUE else time - last
    override val performance: Double get() = (blocks / TARGET).coerceIn(0.0, 1.0)

    fun smash() {
        if (done) return
        val since = time - last
        if (since < 0.15 && last >= 0.0) return
        val even = last >= 0.0 && since <= 0.9 && beat > 0.0 && abs(since - beat) <= beat * 0.25
        steady = if (even) steady + 1 else 0
        rhythm = 1 + (steady / 5).coerceAtMost(2)
        beat = since
        last = time
        val strength = (0.7 + 0.1 * stars[active]) * (if (tired) 0.4 else 1.0)
        blocks += strength * rhythm * (if (gold) 2 else 1)
        hits++
        spend(active, 0.018)
    }

    override fun advance(seconds: Double) = Unit

    companion object {
        const val GOLD_EVERY = 8
        private const val TARGET = 150.0
    }
}

data class Snowball(val x: Double, val y: Double, val flight: Double)

class SnowGame(stars: List<Int>, energy: List<Double>, seed: Long) : AthlonGame(32.0, stars, energy, seed) {
    var hits = 0
        private set
    var lane = 0
        private set
    var dazed = 0.0
        private set
    var ball: Snowball? = null
        private set
    var incoming: Int? = null
        private set
    var warning = 0.0
        private set
    private var wait = 2.5
    var splash: Snowball? = null
        private set
    var splashHit = false
        private set
    private var splashed = 0.0
    val splashAge: Double get() = time - splashed
    val stunned = MutableList(RIVALS) { 0.0 }

    val reach: Double get() = 0.07 + 0.02 * stars[active]
    override val performance: Double get() = (hits / TARGET).coerceIn(0.0, 1.0)

    fun rivalAt(rival: Int): Double = 0.5 + 0.36 * sin(time * (0.9 + 0.35 * rival) * (1.0 + 0.5 * progress) + rival * 2.1)
    fun rivalDepth(rival: Int): Double = 0.40 + 0.09 * rival

    fun throwAt(x: Double, y: Double) {
        if (done || dazed > 0.0 || ball != null) return
        ball = Snowball(x.coerceIn(0.0, 1.0), y.coerceIn(0.0, 1.0), FLIGHT)
        spend(active, 0.02)
    }

    fun dodge(by: Int) {
        if (!done) lane = (lane + by).coerceIn(-1, 1)
    }

    override fun advance(seconds: Double) {
        dazed = (dazed - seconds).coerceAtLeast(0.0)
        stunned.indices.forEach { stunned[it] = (stunned[it] - seconds).coerceAtLeast(0.0) }
        ball?.let { flying ->
            val flight = flying.flight - seconds * (if (tired) 0.6 else 1.0)
            ball = if (flight > 0.0) flying.copy(flight = flight) else {
                val struck = (0 until RIVALS).firstOrNull { stunned[it] == 0.0 && abs(flying.x - rivalAt(it)) <= reach && abs(flying.y - rivalDepth(it)) <= 0.08 }
                if (struck != null) {
                    stunned[struck] = 1.0
                    hits++
                }
                splash = flying
                splashHit = struck != null
                splashed = time
                null
            }
        }
        val at = incoming
        if (at == null) {
            wait -= seconds
            if (wait <= 0.0) {
                incoming = if (random.nextBoolean()) lane else random.nextInt(-1, 2)
                warning = 1.1 - 0.35 * progress
            }
        } else {
            warning -= seconds
            if (warning <= 0.0) {
                if (at == lane) {
                    dazed = 1.5
                    hits = (hits - 1).coerceAtLeast(0)
                }
                incoming = null
                wait = 2.2 - progress
            }
        }
    }

    companion object {
        const val RIVALS = 3
        const val FLIGHT = 0.35
        private const val TARGET = 22.0
    }
}

data class Lamp(val at: Double, val level: Int, val ends: Double)

class LampGame(stars: List<Int>, energy: List<Double>, seed: Long) : AthlonGame(30.0, stars, energy, seed) {
    var lamps: List<Lamp> = emptyList()
        private set
    var points = 0
        private set
    var air = 0.0
        private set
    var height = 0
        private set
    var held: Double? = null
        private set
    private var wait = 0.3
    var caught: List<Lamp> = emptyList()
        private set
    private var caughtWhen = 0.0
    val caughtAge: Double get() = time - caughtWhen

    val charge: Int get() = held?.let { level(time - it) } ?: 0
    override val performance: Double get() = (points / TARGET).coerceIn(0.0, 1.0)

    fun press() {
        if (!done && air == 0.0 && held == null) held = time
    }

    fun release() {
        val from = held ?: return
        held = null
        if (done) return
        height = level(time - from)
        air = AIR
        val hit = lamps.filter { it.level == height }
        points += hit.size * hit.size
        lamps = lamps - hit.toSet()
        caught = hit
        caughtWhen = time
        spend(active, 0.04)
    }

    private fun level(held: Double): Int {
        val quick = 1.0 + 0.08 * stars[active] + (if (tired) -0.3 else 0.0)
        return when {
            held * quick < 0.3 -> 1
            held * quick < 0.7 -> 2
            else -> 3
        }
    }

    override fun advance(seconds: Double) {
        air = (air - seconds).coerceAtLeast(0.0)
        lamps = lamps.filter { it.ends > time }
        wait -= seconds
        if (wait <= 0.0 && lamps.size < MOST) {
            val level = 1 + random.nextInt(3)
            val count = if (random.nextInt(3) == 0) 2 else 1
            val first = random.nextInt(SPOTS)
            lamps = lamps + List(count) { Lamp((first + it * 2) % SPOTS / (SPOTS - 1.0), level, time + 3.2 - progress) }
            wait = 1.3 - 0.5 * progress
        }
    }

    companion object {
        const val AIR = 0.5
        const val SPOTS = 5
        const val MOST = 5
        private const val TARGET = 38.0
    }
}
