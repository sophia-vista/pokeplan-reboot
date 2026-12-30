package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.Items
import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
enum class Isle(val label: String, val short: String, val does: String) {
    BEANS("Isle Abeens", "Beans", "Poké Beans wash up here. Residents gather one more each an hour."),
    BERRIES("Isle Aplenny", "Berries", "Each resident picks a Berry every 4 hours."),
    CAVE("Isle Aphun", "Cave", "Residents dig up one find every 8 hours."),
    TRAINING("Isle Evelup", "Training", "An Exp. Candy every 8 hours, with anyone there."),
    SPRING("Isle Avue", "Spring", "A newcomer arrives every 8 hours, with anyone there."),
}

@Serializable
data class PelagoHaul(
    val hours: Int = 0,
    val beans: Int = 0,
    val items: Map<String, Int> = emptyMap(),
    val newcomers: List<Int> = emptyList(),
) {
    val empty: Boolean get() = beans == 0 && items.isEmpty() && newcomers.isEmpty()
}

@Serializable
data class PelagoState(
    val seed: Long = 0,
    val at: Long = 0,
    val clock: Int = 0,
    val beans: Int = 0,
    val cast: Map<Isle, List<Int>> = emptyMap(),
    val arrived: List<Int> = emptyList(),
    val grown: Set<Isle> = emptySet(),
    val used: Map<Isle, Int> = emptyMap(),
    val turnsAt: Long = 0,
    val taken: Int = 0,
    val waiting: PelagoHaul = PelagoHaul(),
) {
    fun on(isle: Isle): List<Int> = cast[isle].orEmpty()

    val met: List<Int> get() = Pelago.FIRST + arrived
}

object Pelago {
    const val HOUR = 3_600_000L
    const val STORE_HOURS = 8
    const val TURNS = 3
    const val TURN_MILLIS = 8 * HOUR
    const val SEATS = 4
    const val GROWN_SEATS = 8
    const val GROW_BEANS = 200
    const val BEANS_AN_HOUR = 3
    const val PICKED_BEANS = 6
    const val CANDY_HOURS = 8
    const val CHEER_BEANS = 2
    const val ARRIVE_HOURS = 8
    const val BERRY_HOURS = 4
    const val FIND_HOURS = 8
    const val DIG_ODDS = 3

    val FIRST = listOf(722, 725, 728, 731, 734, 736, 742, 744)
    private val beasts = (793..799) + (803..806)
    val natives: List<Int> get() = (722..809).filter { it !in beasts && !Dex.species(it).isSpecial }

    private val finds = listOf("pearl" to 45, "stardust" to 35, "big-pearl" to 15, "nugget" to 5)

    fun start(seed: Long, now: Long): PelagoState = PelagoState(seed = seed, at = now, turnsAt = now)

    fun seats(state: PelagoState, isle: Isle): Int = if (isle in state.grown) GROWN_SEATS else SEATS

    fun turns(state: PelagoState, isle: Isle): Int = TURNS - (state.used[isle] ?: 0)

    fun settle(state: PelagoState, now: Long, berry: (Random) -> String): PelagoState {
        if (state.seed == 0L) return state
        if (now < state.at) return if (TimeAway.tooFarAhead(state.at, now, TURN_MILLIS) == 0L) state else state.copy(at = now + TURN_MILLIS, turnsAt = now)
        var out = if (now - state.turnsAt >= TURN_MILLIS) state.copy(used = emptyMap(), turnsAt = now) else state
        val passed = (now - out.at) / HOUR
        if (passed <= 0) return out
        val counted = passed.coerceAtMost((STORE_HOURS - out.waiting.hours).toLong()).toInt().coerceAtLeast(0)
        repeat(counted) { out = hour(out, berry) }
        return out.copy(at = out.at + passed * HOUR)
    }

    private fun hour(state: PelagoState, berry: (Random) -> String): PelagoState {
        val clock = state.clock + 1
        val random = Random(state.seed * 1_000_003 + clock * 8_191L)
        var haul = state.waiting.copy(
            hours = state.waiting.hours + 1,
            beans = state.waiting.beans + BEANS_AN_HOUR + state.on(Isle.BEANS).size,
        )
        if (clock % CANDY_HOURS == 0 && state.on(Isle.TRAINING).isNotEmpty()) haul = haul.copy(items = haul.items.plus(Items.RARE_CANDY, 1))
        if (clock % BERRY_HOURS == 0) state.on(Isle.BERRIES).forEach { haul = haul.copy(items = haul.items.plus(berry(random), 1)) }
        if (clock % FIND_HOURS == 0 && state.on(Isle.CAVE).isNotEmpty()) {
            haul = haul.copy(items = haul.items.plus(find(random), 1))
            if (clock % (3 * FIND_HOURS) == 0) {
                val stone = Items.evolutionItems[(clock / (3 * FIND_HOURS) - 1) % Items.evolutionItems.size]
                haul = haul.copy(items = haul.items.plus(stone, 1))
            }
        }
        val out = state.copy(clock = clock, waiting = haul)
        return if (clock % ARRIVE_HOURS == 0 && state.on(Isle.SPRING).isNotEmpty()) arrive(out, random) else out
    }

    private fun arrive(state: PelagoState, random: Random): PelagoState {
        val left = natives - state.met.toSet()
        if (left.isEmpty()) return state
        val species = left[random.nextInt(left.size)]
        return state.copy(arrived = state.arrived + species, waiting = state.waiting.copy(newcomers = state.waiting.newcomers + species))
    }

    private fun Map<String, Int>.plus(key: String, amount: Int): Map<String, Int> = this + (key to (this[key] ?: 0) + amount)

    fun find(random: Random): String {
        var at = random.nextInt(finds.sumOf { it.second })
        return finds.first { at -= it.second; at < 0 }.first
    }

    fun canPlay(state: PelagoState, isle: Isle): Boolean =
        turns(state, isle) > 0 && (isle == Isle.BEANS || isle == Isle.BERRIES || state.on(isle).isNotEmpty())

    fun play(state: PelagoState, isle: Isle, berry: (Random) -> String): Pair<PelagoState, PelagoHaul> {
        if (!canPlay(state, isle)) return state to PelagoHaul()
        val random = Random(state.seed * 7_368_787 + state.taken * 131L)
        val gift = when (isle) {
            Isle.BEANS -> PelagoHaul(beans = PICKED_BEANS)
            Isle.BERRIES -> PelagoHaul(items = mapOf(berry(random) to 1))
            Isle.CAVE -> if (random.nextInt(DIG_ODDS) == 0) PelagoHaul(items = mapOf(find(random) to 1)) else PelagoHaul()
            Isle.TRAINING -> PelagoHaul(beans = CHEER_BEANS * state.on(isle).size)
            Isle.SPRING -> PelagoHaul()
        }
        val used = state.copy(used = state.used + (isle to (state.used[isle] ?: 0) + 1), taken = state.taken + 1)
        if (isle != Isle.SPRING || random.nextInt(DIG_ODDS) != 0) return used to gift
        val met = arrive(used.copy(waiting = PelagoHaul()), random)
        return met.copy(waiting = used.waiting) to met.waiting
    }

    fun place(state: PelagoState, isle: Isle, species: Int): PelagoState {
        if (species !in state.met || species in state.on(isle) || state.on(isle).size >= seats(state, isle)) return state
        val cleared = state.cast.mapValues { (_, all) -> all - species }
        return state.copy(cast = cleared + (isle to cleared[isle].orEmpty() + species))
    }

    fun remove(state: PelagoState, isle: Isle, species: Int): PelagoState =
        if (species !in state.on(isle)) state else state.copy(cast = state.cast + (isle to state.on(isle) - species))

    fun canGrow(state: PelagoState, isle: Isle): Boolean = isle !in state.grown && state.beans >= GROW_BEANS

    fun grow(state: PelagoState, isle: Isle): PelagoState =
        if (!canGrow(state, isle)) state else state.copy(beans = state.beans - GROW_BEANS, grown = state.grown + isle)
}
