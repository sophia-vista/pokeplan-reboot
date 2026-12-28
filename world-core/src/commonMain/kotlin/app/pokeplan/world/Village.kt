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
enum class VillageFoe(
    val label: String, val species: Int, val hp: Int, val speed: Int, val supplies: Int, val harm: Int,
    val noble: Boolean = false, val flies: Boolean = false, val armour: Int = 0, val sureFooted: Boolean = false, val form: String? = null,
) {
    BIDOOF("Bidoof", 399, 30, 30, 5, 1),
    ZUBAT("Zubat", 41, 22, 48, 5, 1),
    GEODUDE("Geodude", 74, 90, 20, 10, 2),
    PONYTA("Ponyta", 77, 45, 55, 7, 1),
    BUIZEL("Buizel", 418, 32, 44, 5, 1),
    CROAGUNK("Croagunk", 453, 55, 34, 7, 1, sureFooted = true),
    HIPPOPOTAS("Hippopotas", 449, 130, 20, 12, 2),
    DRIFLOON("Drifloon", 425, 48, 24, 8, 1, flies = true),
    SPHEAL("Spheal", 363, 70, 32, 7, 1),
    BRONZOR("Bronzor", 436, 60, 24, 9, 2, armour = 3),
    CRANIDOS("Cranidos", 408, 85, 40, 10, 2),
    SWINUB("Swinub", 220, 46, 34, 6, 1, sureFooted = true),
    BERGMITE("Bergmite", 712, 80, 24, 9, 2, armour = 2),
    KLEAVOR("Noble Kleavor", 900, 1200, 20, 0, 20, noble = true),
    SNORLAX("Alpha Snorlax", 143, 2300, 22, 0, 20, noble = true),
    LILLIGANT("Noble Lilligant", 549, 1450, 22, 0, 20, noble = true, form = "lilligant-hisui"),
    ARCANINE("Noble Arcanine", 59, 900, 22, 0, 20, noble = true, form = "arcanine-hisui"),
    ELECTRODE("Noble Electrode", 101, 1500, 18, 0, 20, noble = true, form = "electrode-hisui"),
    AVALUGG("Noble Avalugg", 713, 1550, 19, 0, 20, noble = true, armour = 2, form = "avalugg-hisui"),
}

@Serializable
enum class VillageStyle(val label: String, val hit: Double, val every: Double) {
    EVEN("Even", 1.0, 1.0),
    STRONG("Strong", 1.7, 1.7),
    AGILE("Agile", 0.6, 0.55),
}

@Serializable
enum class VillageTrial(val label: String, val does: String) {
    LEAN("Lean night", "A third fewer supplies"),
    ALONE("No guest", "Your buddy stays home"),
    THIN("Thin gate", "The gate starts at 10"),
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
    val style: VillageStyle = VillageStyle.EVEN,
)

@Serializable
data class VillageWalker(val id: Int, val kind: VillageFoe, val hp: Double, val full: Double, val gone: Double = 0.0, val slowed: Double = 0.0, val road: Int = 0, val clock: Double = 0.0)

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
    val place: VillagePlace = VillagePlace.JUBILIFE,
    val night: Boolean = false,
    val trials: Set<VillageTrial> = emptySet(),
    val known: Int = 0,
    val turned: Map<VillageFoe, Int> = emptyMap(),
    val agile: Map<VillageFoe, Int> = emptyMap(),
    val guest: Map<VillageFoe, Int> = emptyMap(),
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
    val held: Map<VillagePlace, Int> = emptyMap(),
    val turned: Map<VillageFoe, Int> = emptyMap(),
    val agile: Map<VillageFoe, Int> = emptyMap(),
    val guest: Map<VillageFoe, Int> = emptyMap(),
    val nights: Map<Int, Int> = emptyMap(),
    val enamorus: Boolean = false,
) {
    fun starsOf(place: VillagePlace): Int = maxOf(held[place] ?: 0, if (place == VillagePlace.JUBILIFE && wins > 0) stars.coerceAtLeast(1) else 0)
    fun holds(place: VillagePlace): Boolean = starsOf(place) > 0
    fun open(place: VillagePlace): Boolean = place.before?.let(::holds) != false
    val nightOpen: Boolean get() = holds(VillagePlace.entries.last())
    val placesHeld: Int get() = VillagePlace.entries.count(::holds)
}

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
    const val MUD_PACE = 0.6
    const val MUD_STRIKES = 1.3
    const val SLIDE_PACE = 1.8
    const val SLIDE_FOR = 60.0
    const val EAT_EVERY = 10.0
    const val EAT_FOR = 3.0
    const val SPRINT_EVERY = 6.0
    const val SPRINT_FOR = 1.0
    const val SPRINT_PACE = 3.0
    const val HEAL_EVERY = 3.0
    const val HEAL_REACH = 90.0
    const val HEAL_PART = 0.15
    const val HEAL_SELF = 0.02
    const val SHIELD_REACH = 110.0
    const val GUARDED = 0.5
    const val LEAST_WOUND = 0.25
    const val BURST_REACH = 120.0
    const val BURST_HARM = 8
    const val THIN_GATE = 10
    const val NIGHT_SUPPLIES = 260
    const val NIGHT_CROWD = 16
    const val NIGHT_TOUGHER = 1.45

    fun wave(run: VillageRun): List<Pair<VillageFoe, Int>> = if (run.night) nightWave(run.wave) else run.place.waves[run.wave.coerceIn(1, WAVES) - 1]

    private val nobles = VillagePlace.entries.map { it.noble }
    private val crowd = VillageFoe.entries.filter { !it.noble && !it.flies }

    fun nightWave(number: Int): List<Pair<VillageFoe, Int>> {
        if (number % WAVES == 0) return listOf(nobles[(number / WAVES - 1) % nobles.size] to 1)
        val first = crowd[number % crowd.size]
        val second = crowd[(number * 5 + 3) % crowd.size]
        val many = (5 + number / 2).coerceAtMost(NIGHT_CROWD)
        return if (first == second) listOf(first to many + many / 2) else listOf(first to many, second to many / 2)
    }

    private fun queue(run: VillageRun): List<VillageFoe> {
        val groups = wave(run)
        return (0 until groups.maxOf { it.second }).flatMap { i -> groups.filter { i < it.second }.map { it.first } }
    }

    fun size(run: VillageRun): Int = wave(run).sumOf { it.second }

    fun spot(run: VillageRun, walker: VillageWalker, ahead: Double = 0.0): VillagePoint = run.place.map.path(walker.road).spot(walker.gone + ahead)

    private fun distance(a: VillagePoint, b: VillagePoint): Double = hypot(a.x - b.x, a.y - b.y)

    fun start(seed: Long, guestForm: Int = 0, guestShiny: Boolean = false, place: VillagePlace = VillagePlace.JUBILIFE, known: Int = 0): VillageRun =
        VillageRun(seed = seed, guestForm = guestForm, guestShiny = guestShiny, place = place, known = known, supplies = place.supplies)

    fun startNight(seed: Long, guestForm: Int, guestShiny: Boolean, trials: Set<VillageTrial>, known: Int): VillageRun {
        val alone = VillageTrial.ALONE in trials
        return VillageRun(
            seed = seed, guestForm = if (alone) 0 else guestForm, guestShiny = guestShiny && !alone, night = true, trials = trials, known = known,
            gate = if (VillageTrial.THIN in trials) THIN_GATE else GATE, supplies = lean(trials, NIGHT_SUPPLIES),
        )
    }

    private fun lean(trials: Set<VillageTrial>, supplies: Int): Int = if (VillageTrial.LEAN in trials) supplies * 2 / 3 else supplies

    fun gate(run: VillageRun): Int = if (VillageTrial.THIN in run.trials) THIN_GATE else GATE

    fun placeable(run: VillageRun): List<VillageDefender> =
        VillageDefender.entries.filter { kind -> run.stands.none { it.kind == kind } && (kind != VillageDefender.GUEST || run.guestForm != 0) }

    fun place(run: VillageRun, kind: VillageDefender, post: Int): VillageRun =
        if (run.over || post !in run.place.map.posts.indices || run.at(post) != null || kind !in placeable(run) || run.supplies < kind.cost) run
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

    fun styled(run: VillageRun): Boolean = run.night || run.place != VillagePlace.JUBILIFE

    fun style(run: VillageRun, post: Int, style: VillageStyle): VillageRun =
        if (run.phase != VillagePhase.PLAN || !styled(run)) run
        else run.copy(stands = run.stands.map { if (it.post == post) it.copy(style = style) else it })

    fun begin(run: VillageRun): VillageRun =
        if (run.phase != VillagePhase.PLAN) run
        else run.copy(phase = VillagePhase.FIGHT, sent = 0, steps = 0, walkers = emptyList(), stands = run.stands.map { it.copy(wait = 0.0) })

    fun hit(run: VillageRun, stand: VillageStand): Double =
        stand.kind.hit * stand.style.hit * (1 + LEVEL_HIT * (stand.level - 1)) * (1 + SHARPEN_HIT * run.boosts.count { it == VillageBoost.SHARPEN }) * (1 + run.known / 100.0)

    fun reach(run: VillageRun, kind: VillageDefender): Double =
        kind.reach * (1 + FARSIGHT_REACH * run.boosts.count { it == VillageBoost.FARSIGHT })

    private fun every(run: VillageRun, stand: VillageStand): Double {
        val mud = if (run.place.map.muddy(run.place.map.posts[stand.post])) MUD_STRIKES else 1.0
        return stand.kind.every * stand.style.every * mud / (1 + QUICKEN_PACE * run.boosts.count { it == VillageBoost.QUICKEN })
    }

    fun toughness(run: VillageRun, foe: VillageFoe): Double {
        val later = if (run.night) (run.wave - 1) / WAVES else 0
        val night = generateSequence(1.0) { it * NIGHT_TOUGHER }.elementAt(later)
        return if (foe.noble) foe.hp * night else foe.hp * run.place.tougher * night * (1 + WAVE_TOUGHER * (run.wave - 1))
    }

    private fun pace(run: VillageRun, walker: VillageWalker): Double {
        val foe = walker.kind
        if (eating(walker)) return 0.0
        val map = run.place.map
        val slowed = if (walker.slowed > 0) SLOWED_PACE else 1.0
        val mud = if (!foe.flies && !foe.sureFooted && map.muddy(spot(run, walker))) MUD_PACE else 1.0
        val slide = if (map.ice && !foe.flies && map.path(walker.road).bends.any { walker.gone in it..(it + SLIDE_FOR) }) SLIDE_PACE else 1.0
        val sprint = if (foe == VillageFoe.ARCANINE && walker.clock % SPRINT_EVERY >= SPRINT_EVERY - SPRINT_FOR) SPRINT_PACE else 1.0
        return slowed * mud * slide * sprint
    }

    fun eating(walker: VillageWalker): Boolean = walker.kind == VillageFoe.SNORLAX && walker.clock % EAT_EVERY >= EAT_EVERY - EAT_FOR

    private fun wound(run: VillageRun, all: List<VillageWalker>, walker: VillageWalker, hit: Double, style: VillageStyle): Double {
        if (style == VillageStyle.STRONG) return hit
        val here = spot(run, walker)
        val covered = walker.kind != VillageFoe.AVALUGG && all.any { it.kind == VillageFoe.AVALUGG && it.hp > 0 && it.gone >= walker.gone && distance(spot(run, it), here) <= SHIELD_REACH }
        val soft = (hit - walker.kind.armour).coerceAtLeast(hit * LEAST_WOUND)
        return soft * (if (covered || eating(walker)) GUARDED else 1.0)
    }

    fun tick(run: VillageRun): VillageRun {
        if (run.phase != VillagePhase.FIGHT) return run
        val queue = queue(run)
        val map = run.place.map
        var sent = run.sent
        var walkers = run.walkers
        if (sent < queue.size && run.steps % SEND_EVERY == 0) {
            val kind = queue[sent]
            val hp = toughness(run, kind)
            walkers = walkers + VillageWalker(sent, kind, hp, hp, road = if (kind.flies && map.air != null) -1 else sent % map.roads.size)
            sent += 1
        }
        var gate = run.gate
        val moved = walkers.map {
            it.copy(gone = it.gone + it.kind.speed * pace(run, it) * STEP, slowed = (it.slowed - STEP).coerceAtLeast(0.0), clock = it.clock + STEP)
        }.toMutableList()
        val through = moved.filter { it.gone >= map.path(it.road).length }
        through.forEach { gate -= it.kind.harm }
        moved.removeAll(through)
        moved.filter { it.kind == VillageFoe.LILLIGANT && it.clock % HEAL_EVERY < STEP }.forEach { healer ->
            val here = spot(run, healer)
            moved.indices.filter { distance(spot(run, moved[it]), here) <= HEAL_REACH }.forEach { i ->
                val walker = moved[i]
                moved[i] = walker.copy(hp = (walker.hp + walker.full * (if (walker.id == healer.id) HEAL_SELF else HEAL_PART)).coerceAtMost(walker.full))
            }
        }

        val fallen = mutableListOf<Pair<VillageWalker, VillageStand>>()
        val stands = run.stands.map { stand ->
            val wait = stand.wait - STEP
            if (wait > 0) return@map stand.copy(wait = wait)
            val here = map.posts[stand.post]
            val reach = reach(run, stand.kind)
            val target = moved.filter { it.hp > 0 && distance(spot(run, it), here) <= reach }.minByOrNull { map.path(it.road).length - it.gone }
                ?: return@map stand.copy(wait = 0.0)
            val aim = spot(run, target)
            val hit = hit(run, stand)
            val struck = if (stand.kind == VillageDefender.CYNDAQUIL) moved.indices.filter { distance(spot(run, moved[it]), aim) <= SPLASH }
            else listOf(moved.indexOfFirst { it.id == target.id })
            struck.forEach { i ->
                val walker = moved[i]
                val slows = stand.kind == VillageDefender.SHINX && !walker.kind.noble
                val left = walker.hp - wound(run, moved, walker, hit, stand.style)
                if (walker.hp > 0 && left <= 0) fallen += walker to stand
                moved[i] = walker.copy(hp = left, slowed = if (slows) SLOW_SECONDS else walker.slowed)
            }
            stand.copy(wait = every(run, stand), strikes = stand.strikes + 1, aimX = aim.x, aimY = aim.y)
        }
        fallen.filter { (w, _) -> w.kind == VillageFoe.ELECTRODE && map.path(w.road).length - w.gone <= BURST_REACH }.forEach { gate -= BURST_HARM }
        val found = lean(run.trials, fallen.sumOf { it.first.kind.supplies })
        moved.removeAll { it.hp <= 0 }
        val watched = run.stands.any { it.kind == VillageDefender.GUEST }

        val next = run.copy(
            sent = sent, steps = run.steps + 1, walkers = moved.toList(), stands = stands, gate = gate.coerceAtLeast(0), supplies = run.supplies + found,
            turned = counted(run.turned, fallen), agile = counted(run.agile, fallen.filter { it.second.style == VillageStyle.AGILE }),
            guest = if (watched) counted(run.guest, fallen) else run.guest,
        )
        return when {
            gate <= 0 -> next.copy(phase = VillagePhase.LOST, walkers = emptyList())
            sent < queue.size || moved.isNotEmpty() -> next
            !run.night && next.wave >= WAVES -> next.copy(phase = VillagePhase.WON)
            else -> next.copy(phase = VillagePhase.BOOST, supplies = next.supplies + lean(run.trials, WAVE_SUPPLIES))
        }
    }

    private fun counted(before: Map<VillageFoe, Int>, fallen: List<Pair<VillageWalker, VillageStand>>): Map<VillageFoe, Int> {
        if (fallen.isEmpty()) return before
        val next = before.toMutableMap()
        fallen.forEach { (walker, _) -> next[walker.kind] = (next[walker.kind] ?: 0) + 1 }
        return next
    }

    fun offers(run: VillageRun): List<VillageBoost> = VillageBoost.entries.shuffled(Random(run.seed * 31 + run.wave)).take(OFFERS)

    fun pick(run: VillageRun, boost: VillageBoost): VillageRun {
        if (run.phase != VillagePhase.BOOST || boost !in offers(run)) return run
        val next = run.copy(phase = VillagePhase.PLAN, wave = run.wave + 1, boosts = run.boosts + boost)
        return when (boost) {
            VillageBoost.SUPPLIES -> next.copy(supplies = next.supplies + lean(run.trials, BOOST_SUPPLIES))
            VillageBoost.MEND -> next.copy(gate = (next.gate + MEND).coerceAtMost(gate(run)))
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
        val old = state.run?.takeIf { it.seed == run.seed }
        val newWin = run.phase == VillagePhase.WON && old?.phase != VillagePhase.WON
        val stars = stars(run)
        val home = run.place == VillagePlace.JUBILIFE && !run.night
        return state.copy(
            run = run,
            best = if (home) maxOf(state.best, run.cleared) else state.best,
            stars = if (home) maxOf(state.stars, stars) else state.stars,
            wins = state.wins + if (newWin && home) 1 else 0,
            held = if (stars > state.starsOf(run.place)) state.held + (run.place to stars) else state.held,
            turned = added(state.turned, old?.turned, run.turned),
            agile = added(state.agile, old?.agile, run.agile),
            guest = added(state.guest, old?.guest, run.guest),
            nights = if (run.night && run.cleared > (state.nights[run.trials.size] ?: 0)) state.nights + (run.trials.size to run.cleared) else state.nights,
        )
    }

    private fun added(kept: Map<VillageFoe, Int>, before: Map<VillageFoe, Int>?, now: Map<VillageFoe, Int>): Map<VillageFoe, Int> {
        if (now == before.orEmpty()) return kept
        val next = kept.toMutableMap()
        now.forEach { (foe, n) -> next[foe] = (next[foe] ?: 0) + (n - (before?.get(foe) ?: 0)).coerceAtLeast(0) }
        return next
    }
}
