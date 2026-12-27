package app.pokeplan.world

import kotlin.math.hypot
import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
enum class VillageDefender(val label: String, val species: Int, val cost: Int, val hit: Int, val every: Double, val reach: Int, val knack: String) {
    STARLY("Starly", 396, 50, 4, 0.45, 85, "Fast"),
    ROWLET("Rowlet", 722, 60, 9, 1.0, 115, "Long reach"),
    OSHAWOTT("Oshawott", 501, 60, 15, 1.2, 75, "Hardest hit"),
    SHINX("Shinx", 403, 70, 4, 1.0, 90, "Slows"),
    CYNDAQUIL("Cyndaquil", 155, 80, 7, 1.4, 85, "Hits a group"),
    GUEST("Your buddy", 0, 0, 9, 1.0, 90, "A guest"),
}

@Serializable
enum class VillageFoe(val label: String, val species: Int, val hp: Int, val speed: Int, val supplies: Int, val harm: Int) {
    BIDOOF("Bidoof", 399, 30, 30, 5, 1),
    ZUBAT("Zubat", 41, 22, 48, 5, 1),
    GEODUDE("Geodude", 74, 90, 20, 10, 2),
    PONYTA("Ponyta", 77, 45, 55, 7, 1),
    KLEAVOR("Noble Kleavor", 900, 1200, 20, 0, 20),
}

@Serializable
enum class VillageBoost(val label: String, val does: String) {
    SHARPEN("Sharpen", "Everyone hits 15% harder"),
    QUICKEN("Quicken", "Everyone strikes 12% faster"),
    FARSIGHT("Farsight", "Everyone reaches 10% further"),
    SUPPLIES("Supplies", "60 supplies"),
    MEND("Mend the gate", "4 of the gate back"),
}

@Serializable
enum class VillagePhase { PLAN, FIGHT, BOOST, WON, LOST }

@Serializable
data class VillageStand(
    val kind: VillageDefender,
    val post: Int,
    val level: Int = 1,
    val wait: Double = 0.0,
    val strikes: Int = 0,
    val aimX: Double = 0.0,
    val aimY: Double = 0.0,
)

@Serializable
data class VillageWalker(val id: Int, val kind: VillageFoe, val hp: Double, val full: Double, val gone: Double = 0.0, val slowed: Double = 0.0)

@Serializable
data class VillageRun(
    val seed: Long = 0,
    val wave: Int = 1,
    val phase: VillagePhase = VillagePhase.PLAN,
    val supplies: Int = Village.START_SUPPLIES,
    val gate: Int = Village.GATE,
    val stands: List<VillageStand> = emptyList(),
    val walkers: List<VillageWalker> = emptyList(),
    val sent: Int = 0,
    val steps: Int = 0,
    val boosts: List<VillageBoost> = emptyList(),
    val guestForm: Int = 0,
    val guestShiny: Boolean = false,
) {
    val over: Boolean get() = phase == VillagePhase.WON || phase == VillagePhase.LOST
    val cleared: Int get() = when (phase) {
        VillagePhase.WON -> Village.WAVES
        VillagePhase.BOOST -> wave
        else -> wave - 1
    }
    fun at(post: Int): VillageStand? = stands.firstOrNull { it.post == post }
}

@Serializable
data class VillageState(
    val run: VillageRun? = null,
    val best: Int = 0,
    val stars: Int = 0,
    val wins: Int = 0,
)

data class VillagePoint(val x: Double, val y: Double)

object Village {
    const val MAP = 480
    const val GATE = 20
    const val START_SUPPLIES = 120
    const val WAVES = 10
    const val LEVELS = 3
    const val STEP = 0.1
    const val SEND_EVERY = 12
    const val WAVE_SUPPLIES = 20
    const val BOOST_SUPPLIES = 60
    const val MEND = 4
    const val GUEST_TRAINING = 60
    const val OFFERS = 3
    const val SPLASH = 40
    const val SLOW_SECONDS = 1.5
    const val SLOWED_PACE = 0.5
    const val LEVEL_HIT = 0.6
    const val SHARPEN_HIT = 0.15
    const val QUICKEN_PACE = 0.12
    const val FARSIGHT_REACH = 0.10
    const val WAVE_TOUGHER = 0.28
    const val THREE_STARS = 18
    const val TWO_STARS = 10

    val road: List<VillagePoint> = listOf(
        22 to 426, 105 to 388, 160 to 366, 192 to 375, 222 to 403, 260 to 405, 305 to 378, 350 to 350,
        382 to 322, 382 to 292, 355 to 268, 318 to 242, 292 to 210, 277 to 165, 276 to 130, 282 to 95,
    ).map { (x, y) -> VillagePoint(x.toDouble(), y.toDouble()) }

    val posts: List<VillagePoint> = listOf(
        105 to 432, 145 to 325, 240 to 365, 280 to 438, 425 to 305, 330 to 300, 350 to 200, 230 to 180,
    ).map { (x, y) -> VillagePoint(x.toDouble(), y.toDouble()) }

    private val legs = road.zipWithNext { a, b -> distance(a, b) }
    val length: Double = legs.sum()

    private val waves: List<List<Pair<VillageFoe, Int>>> = listOf(
        listOf(VillageFoe.BIDOOF to 6),
        listOf(VillageFoe.BIDOOF to 8),
        listOf(VillageFoe.BIDOOF to 6, VillageFoe.ZUBAT to 4),
        listOf(VillageFoe.ZUBAT to 10),
        listOf(VillageFoe.GEODUDE to 4, VillageFoe.BIDOOF to 6),
        listOf(VillageFoe.PONYTA to 8),
        listOf(VillageFoe.GEODUDE to 6, VillageFoe.ZUBAT to 6),
        listOf(VillageFoe.PONYTA to 8, VillageFoe.BIDOOF to 8),
        listOf(VillageFoe.GEODUDE to 8, VillageFoe.PONYTA to 8),
        listOf(VillageFoe.KLEAVOR to 1),
    )

    fun wave(number: Int): List<Pair<VillageFoe, Int>> = waves[number.coerceIn(1, WAVES) - 1]

    private fun queue(number: Int): List<VillageFoe> {
        val groups = wave(number)
        return (0 until groups.maxOf { it.second }).flatMap { i -> groups.filter { i < it.second }.map { it.first } }
    }

    fun size(number: Int): Int = wave(number).sumOf { it.second }

    fun spot(gone: Double): VillagePoint {
        var left = gone.coerceAtLeast(0.0)
        for ((i, leg) in legs.withIndex()) {
            if (left <= leg) {
                val a = road[i]
                val b = road[i + 1]
                val part = left / leg
                return VillagePoint(a.x + (b.x - a.x) * part, a.y + (b.y - a.y) * part)
            }
            left -= leg
        }
        return road.last()
    }

    private fun distance(a: VillagePoint, b: VillagePoint): Double = hypot(a.x - b.x, a.y - b.y)

    fun start(seed: Long, guestForm: Int = 0, guestShiny: Boolean = false): VillageRun =
        VillageRun(seed = seed, guestForm = guestForm, guestShiny = guestShiny)

    fun placeable(run: VillageRun): List<VillageDefender> =
        VillageDefender.entries.filter { kind -> run.stands.none { it.kind == kind } && (kind != VillageDefender.GUEST || run.guestForm != 0) }

    fun place(run: VillageRun, kind: VillageDefender, post: Int): VillageRun =
        if (run.over || post !in posts.indices || run.at(post) != null || kind !in placeable(run) || run.supplies < kind.cost) run
        else run.copy(supplies = run.supplies - kind.cost, stands = run.stands + VillageStand(kind, post))

    private fun step(kind: VillageDefender): Int = if (kind == VillageDefender.GUEST) GUEST_TRAINING else kind.cost

    fun trainingCost(stand: VillageStand): Int = step(stand.kind) * stand.level

    fun spent(stand: VillageStand): Int = stand.kind.cost + (1 until stand.level).sumOf { step(stand.kind) * it }

    fun train(run: VillageRun, post: Int): VillageRun {
        val stand = run.at(post) ?: return run
        val cost = trainingCost(stand)
        if (run.over || stand.level >= LEVELS || run.supplies < cost) return run
        return run.copy(supplies = run.supplies - cost, stands = run.stands.map { if (it.post == post) it.copy(level = it.level + 1) else it })
    }

    fun canSendBack(run: VillageRun): Boolean = run.phase == VillagePhase.PLAN

    fun sendBack(run: VillageRun, post: Int): VillageRun {
        val stand = run.at(post) ?: return run
        if (!canSendBack(run)) return run
        return run.copy(supplies = run.supplies + spent(stand), stands = run.stands - stand)
    }

    fun begin(run: VillageRun): VillageRun =
        if (run.phase != VillagePhase.PLAN) run
        else run.copy(phase = VillagePhase.FIGHT, sent = 0, steps = 0, walkers = emptyList(), stands = run.stands.map { it.copy(wait = 0.0) })

    fun hit(run: VillageRun, stand: VillageStand): Double =
        stand.kind.hit * (1 + LEVEL_HIT * (stand.level - 1)) * (1 + SHARPEN_HIT * run.boosts.count { it == VillageBoost.SHARPEN })

    fun reach(run: VillageRun, kind: VillageDefender): Double =
        kind.reach * (1 + FARSIGHT_REACH * run.boosts.count { it == VillageBoost.FARSIGHT })

    private fun every(run: VillageRun, kind: VillageDefender): Double =
        kind.every / (1 + QUICKEN_PACE * run.boosts.count { it == VillageBoost.QUICKEN })

    fun toughness(foe: VillageFoe, wave: Int): Double =
        if (foe == VillageFoe.KLEAVOR) foe.hp.toDouble() else foe.hp * (1 + WAVE_TOUGHER * (wave - 1))

    fun tick(run: VillageRun): VillageRun {
        if (run.phase != VillagePhase.FIGHT) return run
        val queue = queue(run.wave)
        var sent = run.sent
        var walkers = run.walkers
        if (sent < queue.size && run.steps % SEND_EVERY == 0) {
            val kind = queue[sent]
            val hp = toughness(kind, run.wave)
            walkers = walkers + VillageWalker(sent, kind, hp, hp)
            sent += 1
        }
        var gate = run.gate
        val moved = walkers.map {
            val pace = if (it.slowed > 0) SLOWED_PACE else 1.0
            it.copy(gone = it.gone + it.kind.speed * pace * STEP, slowed = (it.slowed - STEP).coerceAtLeast(0.0))
        }.toMutableList()
        moved.filter { it.gone >= length }.forEach { gate -= it.kind.harm }
        moved.removeAll { it.gone >= length }

        val stands = run.stands.map { stand ->
            val wait = stand.wait - STEP
            if (wait > 0) return@map stand.copy(wait = wait)
            val here = posts[stand.post]
            val reach = reach(run, stand.kind)
            val target = moved.filter { it.hp > 0 && distance(spot(it.gone), here) <= reach }.maxByOrNull { it.gone }
                ?: return@map stand.copy(wait = 0.0)
            val aim = spot(target.gone)
            val hit = hit(run, stand)
            val struck = if (stand.kind == VillageDefender.CYNDAQUIL) moved.indices.filter { distance(spot(moved[it].gone), aim) <= SPLASH }
            else listOf(moved.indexOfFirst { it.id == target.id })
            struck.forEach { i ->
                val walker = moved[i]
                val slows = stand.kind == VillageDefender.SHINX && walker.kind != VillageFoe.KLEAVOR
                moved[i] = walker.copy(hp = walker.hp - hit, slowed = if (slows) SLOW_SECONDS else walker.slowed)
            }
            stand.copy(wait = every(run, stand.kind), strikes = stand.strikes + 1, aimX = aim.x, aimY = aim.y)
        }
        val supplies = run.supplies + moved.filter { it.hp <= 0 }.sumOf { it.kind.supplies }
        moved.removeAll { it.hp <= 0 }

        val next = run.copy(sent = sent, steps = run.steps + 1, walkers = moved.toList(), stands = stands, gate = gate.coerceAtLeast(0), supplies = supplies)
        return when {
            gate <= 0 -> next.copy(phase = VillagePhase.LOST, walkers = emptyList())
            sent < queue.size || moved.isNotEmpty() -> next
            next.wave >= WAVES -> next.copy(phase = VillagePhase.WON)
            else -> next.copy(phase = VillagePhase.BOOST, supplies = supplies + WAVE_SUPPLIES)
        }
    }

    fun offers(run: VillageRun): List<VillageBoost> = VillageBoost.entries.shuffled(Random(run.seed * 31 + run.wave)).take(OFFERS)

    fun pick(run: VillageRun, boost: VillageBoost): VillageRun {
        if (run.phase != VillagePhase.BOOST || boost !in offers(run)) return run
        val next = run.copy(phase = VillagePhase.PLAN, wave = run.wave + 1, boosts = run.boosts + boost)
        return when (boost) {
            VillageBoost.SUPPLIES -> next.copy(supplies = next.supplies + BOOST_SUPPLIES)
            VillageBoost.MEND -> next.copy(gate = (next.gate + MEND).coerceAtMost(GATE))
            else -> next
        }
    }

    fun stars(run: VillageRun): Int = when {
        run.phase != VillagePhase.WON -> 0
        run.gate >= THREE_STARS -> 3
        run.gate >= TWO_STARS -> 2
        else -> 1
    }

    fun record(state: VillageState, run: VillageRun): VillageState {
        val newWin = run.phase == VillagePhase.WON && state.run?.phase != VillagePhase.WON
        return state.copy(
            run = run,
            best = maxOf(state.best, run.cleared),
            stars = maxOf(state.stars, stars(run)),
            wins = state.wins + if (newWin) 1 else 0,
        )
    }
}
