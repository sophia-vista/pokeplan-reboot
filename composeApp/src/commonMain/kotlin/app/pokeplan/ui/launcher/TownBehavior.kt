package app.pokeplan.ui.launcher

import androidx.compose.ui.geometry.Offset
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.SpriteAction
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

internal sealed interface Beat {
    data class Stand(val millis: Long) : Beat
    data class Turn(val left: Boolean, val millis: Long) : Beat
    data object Graze : Beat
    data object Hop : Beat
    data class Roam(val legs: Int, val short: Boolean = false) : Beat
}

/** How a tapped Pokémon answers. The last five come from its own nature: a timid one is startled, a fast one plays, a slow one is puzzled, a rooted one grumbles, the buddy is fond. */
internal enum class TapReaction { HOP, HAPPY, TURN, FLUSTERED, STARTLED, PLAYFUL, PUZZLED, GRUMPY, FOND }

internal enum class Feeling { ENJOYS, DISLIKES }

internal object TownBehavior {
    private const val TAN_22_5 = 0.4142f

    /**
     * The ground engine's pace. Its scripts give every walk a speed in 8.8 fixed point, pixels a frame: 0.5 a slow shuffle, 0.7969 (204/256) an ordinary
     * walking NPC, 1.0 and 1.2 a brisker walk, 2.0 a run (`rip/sky/scripts`: `Move2PositionMark(2.0, ...)`; the waits that follow the long moves fit 1 pixel a frame
     * at speed 1.0). A town square is 24 sprite pixels and the Nintendo DS ground engine runs at 59.83 frames a second.
     */
    const val ENGINE_FPS = 59.83f
    const val WALK_SPEED = 0.7969f
    const val SQUARE_PX = 24f

    /** [n] frames of the Game Boy Advance dungeon engine (59.7275 a second), in milliseconds. */
    fun frames(n: Int): Int = (n * 1000f / 59.7275f).toInt()

    /** One game turn on the town floor: one square's walk at the ordinary pace (503 ms). The status counters of the games are in turns. */
    val TURN_MILLIS: Long = stepMillis(1f, 1f).toLong()

    /** A Slumber Trap's sleep: `gSleepTurnRange` {3, 7} turns (Red Rescue Team and Explorers of Sky alike). */
    fun sleepMillis(random: Random): Long = random.nextInt(3, 8) * TURN_MILLIS

    /** A Slow Trap's slowdown: `gSpeedLowerTurnRange` {6, 8} turns, plus the one the game adds. */
    fun slowedMillis(random: Random): Long = (random.nextInt(6, 9) + 1) * TURN_MILLIS

    /** How long a walk over [squares] town squares takes at [speed], a multiple of an ordinary walk (1 = the engine's 0.7969 pixels a frame): 503 ms a square. */
    fun stepMillis(squares: Float, speed: Float): Int = (squares * SQUARE_PX * 1000f / (ENGINE_FPS * WALK_SPEED * speed)).toInt()

    /**
     * How many sprite pixels above the bottom of a Pokémon's sprite box a bubble's bottom edge sits. With the form's head [headUp] pixels above the bottom of its idle sheet
     * the bubble floats [gap] above the head, as the game anchors its status marks; a form without one keeps the old guess from the frame's height.
     */
    fun bubbleRise(frameHeight: Int, headUp: Int?, gap: Int, cell: Int): Int =
        if (headUp != null) (headUp + gap).coerceIn(-8, 96)
        else ((frameHeight * 0.8f).toInt()).coerceIn(16, 52) - (cell - 16) / 2

    /** Which of the five walk rows (the left ones mirror the right) a step of ([dx], [dy]) plays: the game's eight facings, cut every 45 degrees. */
    fun walkFor(dx: Float, dy: Float): SpriteAction {
        val ax = kotlin.math.abs(dx)
        val ay = kotlin.math.abs(dy)
        return when {
            ay <= ax * TAN_22_5 -> SpriteAction.WALK_SIDE
            ax <= ay * TAN_22_5 -> if (dy < 0) SpriteAction.WALK_UP else SpriteAction.WALK_DOWN
            dy < 0 -> SpriteAction.WALK_DIAG_UP
            else -> SpriteAction.WALK_DIAG_DOWN
        }
    }

    /** The standing row a Pokémon settles into after a walk: a diagonal walk stands on the straight row of its up or down half. */
    fun idleAfter(walk: SpriteAction?): SpriteAction = when (walk) {
        SpriteAction.WALK_SIDE -> SpriteAction.IDLE_SIDE
        SpriteAction.WALK_UP, SpriteAction.WALK_DIAG_UP -> SpriteAction.IDLE_UP
        else -> SpriteAction.IDLE
    }

    const val ACTIVITY_DEFAULT = 4

    fun liveliness(level: Int): Float = (level.coerceIn(1, 10) - 1) / 9f

    fun activityLabel(level: Int): String = when (level.coerceIn(1, 10)) { 1, 2 -> "Sleepy"; 3, 4 -> "Calm"; 5, 6 -> "Easy"; 7, 8 -> "Lively"; else -> "Restless" }

    fun temper(id: String): Float = 0.7f + spread(id, 0x2468ACE) * 0.6f

    fun spell(random: Random, restless: Boolean, lively: Float, temper: Float = 1f, guardian: Boolean = false): Boolean {
        val start = (0.06f + 0.30f * lively) * temper * (if (guardian) 0.5f else 1f)
        val stop = 0.38f - 0.22f * lively
        return if (restless) random.nextFloat() >= stop else random.nextFloat() < start
    }

    fun next(random: Random, guardian: Boolean, facingLeft: Boolean, restless: Boolean = false, lively: Float = liveliness(ACTIVITY_DEFAULT)): Beat {
        val roll = random.nextInt(100)
        val slow = 1.5f - lively
        fun ms(base: Int, more: Int) = ((base + random.nextInt(more)) * slow).toLong()
        return if (guardian) when {
            roll < 50 -> Beat.Stand(((7_000 + random.nextLong(9_000)) * (1.3f - 0.5f * lively)).toLong())
            roll < 75 -> Beat.Turn(!facingLeft, 3_000 + random.nextLong(4_000))
            roll < 85 -> Beat.Graze
            else -> Beat.Roam(1, short = !restless)
        } else if (restless) when {
            roll < 12 -> Beat.Stand(800 + random.nextLong(1_800))
            roll < 24 -> Beat.Turn(!facingLeft, 600 + random.nextLong(1_100))
            roll < 30 -> Beat.Graze
            roll < 34 -> Beat.Hop
            else -> Beat.Roam(2 + random.nextInt(3))
        } else when {
            roll < 40 -> Beat.Stand(ms(2_500, 5_000))
            roll < 63 -> Beat.Turn(!facingLeft, ms(1_400, 2_200))
            roll < 77 -> Beat.Graze
            roll < 81 -> Beat.Hop
            else -> Beat.Roam(1, short = true)
        }
    }

    private fun spread(id: String, salt: Int): Float = (((id.hashCode() xor salt) * -1640531535) ushr 24) / 255f

    fun pace(id: String): Float = 0.8f + spread(id, 0x1234567) * 0.45f

    fun anchor(id: String, screens: Int, home: Int, buddy: Boolean): Offset {
        val random = Random(id.hashCode())
        return if (buddy) Offset(home + 0.35f + random.nextFloat() * 0.3f, 0.55f + random.nextFloat() * 0.3f)
        else Offset(random.nextFloat() * screens, random.nextFloat())
    }

    const val DEPTH = 0.4f

    data class Leg(val to: Offset, val heading: Float)

    fun leg(random: Random, from: Offset, heading: Float, anchor: Offset, screens: Int, guardian: Boolean, short: Boolean = false, lively: Float = liveliness(ACTIVITY_DEFAULT)): Leg {
        if (!guardian && !short && random.nextInt(100) < (2 + 6 * lively).toInt()) {
            val to = Offset(-0.2f + random.nextFloat() * (screens + 0.4f), 0.05f + random.nextFloat() * 0.9f)
            return Leg(to, atan2((to.y - from.y) * DEPTH, to.x - from.x))
        }
        val range = if (guardian) 0.08f else 0.4f
        var h = heading + (random.nextFloat() + random.nextFloat() - 1f) * 0.9f
        val ax = anchor.x - from.x
        val ay = (anchor.y - from.y) * DEPTH
        val strayed = hypot(ax, ay)
        if (strayed > 0.001f) h = blend(h, atan2(ay, ax), ((strayed / range) * (strayed / range)).coerceAtMost(1f) * if (guardian) 0.85f else 0.5f)
        val edge = ((0.25f - minOf(from.y, 1f - from.y)) / 0.25f).coerceIn(0f, 1f)
        if (edge > 0f) h = blend(h, if (cos(h) >= 0f) 0f else PI.toFloat(), edge * 0.8f)
        val length = (if (guardian) 0.04f + random.nextFloat() * 0.05f else 0.09f + random.nextFloat() * 0.14f) * (if (short) 0.4f else 1f)
        var y = from.y + sin(h) * length / DEPTH
        if (y < 0.03f || y > 0.97f) { h = -h; y = from.y + sin(h) * length / DEPTH }
        var x = from.x + cos(h) * length
        if (guardian) x = x.coerceIn(anchor.x - 0.12f, anchor.x + 0.12f)
        x = x.coerceIn(-0.2f, screens + 0.2f)
        return Leg(Offset(x, y.coerceIn(0.02f, 0.98f)), h)
    }

    private fun blend(from: Float, to: Float, share: Float): Float {
        var d = (to - from) % (2f * PI.toFloat())
        if (d > PI) d -= 2f * PI.toFloat() else if (d < -PI) d += 2f * PI.toFloat()
        return from + d * share
    }

    fun crowded(at: Offset, others: List<Offset>, room: Float = 0.08f): Boolean = others.any { hypot(it.x - at.x, (it.y - at.y) * DEPTH) < room }

    fun settle(random: Random, at: Offset, others: List<Offset>, room: Float, screens: Int): Offset {
        if (!crowded(at, others, room)) return at
        repeat(16) { i ->
            val r = room * (1f + i / 4f)
            val a = random.nextFloat() * 2f * PI.toFloat()
            val t = Offset((at.x + cos(a) * r).coerceIn(-0.2f, screens + 0.2f), (at.y + sin(a) * r / DEPTH).coerceIn(0.02f, 0.98f))
            if (!crowded(t, others, room)) return t
        }
        return at
    }

    fun clear(at: Offset, still: List<Offset>, room: Float): Offset {
        var p = at
        for (s in still) {
            val dx = p.x - s.x
            val dy = (p.y - s.y) * DEPTH
            val d = hypot(dx, dy)
            if (d >= room) continue
            val ux = if (d < 0.001f) 0f else dx / d
            val uy = if (d < 0.001f) 1f else dy / d
            p = Offset(p.x + ux * (room * 1.05f - d), (p.y + uy * (room * 1.05f - d) / DEPTH).coerceIn(0.02f, 0.98f))
        }
        return p
    }

    fun path(random: Random, from: Offset, to: Offset, steps: Int = 8): List<Offset> {
        val mx = to.x - from.x
        val my = (to.y - from.y) * DEPTH
        val bend = (random.nextFloat() * 2f - 1f) * 0.17f
        val cx = (from.x + to.x) / 2f - my * bend
        val cy = (from.y + to.y) / 2f + mx * bend / DEPTH
        return List(steps) { i ->
            val u = (i + 1f) / steps
            val t = u * 0.45f + (u * u * (3f - 2f * u)) * 0.55f
            if (i == steps - 1) to else {
                val a = (1 - t) * (1 - t)
                val b = 2 * (1 - t) * t
                val c = t * t
                Offset(a * from.x + b * cx + c * to.x, (a * from.y + b * cy + c * to.y).coerceIn(0f, 1f))
            }
        }
    }

    fun entrance(random: Random, home: Int): Offset = Offset(if (random.nextBoolean()) home - 0.18f else home + 1.18f, 0.2f + random.nextFloat() * 0.6f)

    fun exit(from: Offset, home: Int): Offset = Offset(if (from.x < home + 0.5f) home - 0.25f else home + 1.25f, from.y)

    /** Tapped over and over, any Pokémon is flustered; otherwise its [quirk] (or being the [buddy]) colours about half its answers. */
    fun tapReaction(random: Random, recentTaps: Int, quirk: Quirk? = null, buddy: Boolean = false): TapReaction {
        if (recentTaps >= 3) return TapReaction.FLUSTERED
        val own = if (buddy) TapReaction.FOND else when (quirk) {
            Quirk.TIMID -> TapReaction.STARTLED
            Quirk.FAST -> TapReaction.PLAYFUL
            Quirk.SLOW -> TapReaction.PUZZLED
            Quirk.ROOTED -> TapReaction.GRUMPY
            else -> null
        }
        if (own != null && random.nextBoolean()) return own
        val roll = random.nextInt(100)
        return if (roll < 45) TapReaction.HOP else if (roll < 75) TapReaction.HAPPY else TapReaction.TURN
    }

    fun bedtime(id: String): Float = 0.4f + spread(id, 0x7654321) * 0.25f

    fun asleep(mon: OwnedPokemon, darkness: Float): Boolean = TownQuirks.of(mon) == Quirk.ASLEEP || (sleepsAtNight(mon) && darkness >= bedtime(mon.id))

    fun feeling(types: List<PokemonType>, weather: Weather): Feeling? {
        val (likes, dislikes) = when (weather) {
            Weather.RAIN -> setOf(PokemonType.WATER, PokemonType.GRASS) to setOf(PokemonType.FIRE, PokemonType.GROUND)
            Weather.SNOW, Weather.BLIZZARD -> setOf(PokemonType.ICE) to setOf(PokemonType.FIRE, PokemonType.GRASS, PokemonType.BUG)
            Weather.SANDSTORM -> setOf(PokemonType.GROUND, PokemonType.ROCK, PokemonType.STEEL) to setOf(PokemonType.WATER, PokemonType.GRASS, PokemonType.ICE)
            Weather.CLOUDS -> setOf(PokemonType.FLYING, PokemonType.DRAGON) to emptySet()
            else -> return null
        }
        return if (types.any { it in likes }) Feeling.ENJOYS else if (types.any { it in dislikes }) Feeling.DISLIKES else null
    }

    fun rotation(epochDay: Long): Int = (epochDay % 1_000_000L).toInt()
}
