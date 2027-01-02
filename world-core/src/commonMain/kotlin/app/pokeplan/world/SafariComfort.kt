package app.pokeplan.world

import app.pokeplan.world.SafariPlace.MEADOW
import app.pokeplan.world.SafariPlace.POND
import app.pokeplan.world.SafariPlace.ROCKS
import app.pokeplan.world.SafariPlace.TALL_GRASS
import app.pokeplan.world.SafariPlace.WOODS
import kotlin.random.Random
import kotlinx.serialization.Serializable

enum class SafariTaste(val label: String) { SPICY("Spicy"), SWEET("Sweet"), DRY("Dry"), BITTER("Bitter"), SOUR("Sour") }

enum class SafariThing(val label: String, val price: Int, val toy: Boolean = false, val suits: Set<SafariPlace> = emptySet()) {
    PRETTY_FLOWERS("Flowers", 150, suits = setOf(MEADOW)),
    RED_PLANT("Red plant", 150, suits = setOf(TALL_GRASS, ROCKS)),
    BIG_PLANT("Big bush", 200, suits = setOf(WOODS)),
    TROPICAL_PLANT("Palm", 200, suits = setOf(POND)),
    SAND_ORNAMENT("Sand castle", 600, suits = setOf(ROCKS)),
    COLORFUL_PLANT("Bright bush", 1_200, suits = setOf(TALL_GRASS, WOODS)),
    BLUE_TENT("Shade tent", 2_000, suits = setOf(TALL_GRASS, POND)),
    RED_TENT("Sun tent", 2_000, suits = setOf(WOODS, MEADOW)),
    GORGEOUS_PLANT("Rose bush", 3_000, suits = setOf(MEADOW)),
    GLASS_ORNAMENT("Glass charm", 5_000, suits = setOf(POND, ROCKS)),
    TIRE("Tyre", 0, toy = true),
    SLIDE("Slide", 200, toy = true),
    WAILMER_DOLL("Wailmer doll", 1_000, toy = true),
    SNORLAX_DOLL("Snorlax doll", 2_500, toy = true);

    val art: String get() = "safari/thing_${name.lowercase()}"

    companion object {
        val decor = entries.filter { !it.toy }
        val toys = entries.filter { it.toy }
    }
}

enum class SafariNeed { MEALS, HOME, FRIENDS, PLAY }

@Serializable
data class SafariComfort(
    val meal: SafariTaste? = null,
    val mealMillis: Long = 0,
    val tried: Set<SafariTaste> = emptySet(),
    val things: Set<SafariThing> = emptySet(),
    val toy: SafariThing? = null,
    val toyMillis: Long = 0,
)

enum class SafariAskKind(val worker: SafariWorker) { FENCE(SafariWorker.MACHOP), LUNCH(SafariWorker.CHANSEY), TOY(SafariWorker.GROWLITHE) }

@Serializable
data class SafariAsk(val kind: SafariAskKind, val resident: SafariResident, val left: Int? = null)

object SafariComforts {
    const val MEAL_PRICE = 10
    const val MEAL_MILLIS = 10 * 60_000L
    const val TOY_MILLIS = 15 * 60_000L
    const val PICNIC_MILLIS = 2 * 60_000L
    const val PICNIC_REST = 10 * 60_000L
    const val ASK_EVERY = 2 * 60_000L
    const val ASK_STAYS = 2 * 60_000L
    const val ASK_TAPS = 3
    const val ASK_TRAINS = 5
    const val THING_PERCENT = 5
    private const val TIP_TICKETS = 5
    private const val FAMILY_LEAST = 3

    fun of(park: SafariPark, resident: SafariResident): SafariComfort = park.care[resident] ?: SafariComfort()

    fun favourite(park: SafariPark, resident: SafariResident): SafariTaste =
        SafariTaste.entries[Random(park.seed * 59 + resident.line.ordinal).nextInt(SafariTaste.entries.size)]

    fun likes(resident: SafariResident, thing: SafariThing): Boolean = resident.home in thing.suits

    fun slots(park: SafariPark, resident: SafariResident): Int = 1 + park.level(resident.home)

    fun liked(park: SafariPark, resident: SafariResident): Int = of(park, resident).things.count { likes(resident, it) }

    fun whole(family: SafariFamily): Boolean = family.animals.size >= FAMILY_LEAST && SafariFamilies.complete(family)

    fun great(park: SafariPark, plot: Int): Set<SafariNeed> {
        val resident = park.plots[plot]?.resident ?: return emptySet()
        val comfort = of(park, resident)
        return buildSet {
            if (comfort.mealMillis > 0 && comfort.meal == favourite(park, resident)) add(SafariNeed.MEALS)
            if (liked(park, resident) > 0) add(SafariNeed.HOME)
            if (Safari.hasFriend(park, plot) || resident in park.whole) add(SafariNeed.FRIENDS)
            if (comfort.toyMillis > 0) add(SafariNeed.PLAY)
        }
    }

    private fun with(park: SafariPark, resident: SafariResident, comfort: SafariComfort) = park.copy(care = park.care + (resident to comfort))

    private fun train(park: SafariPark, worker: SafariWorker, jobs: Int): SafariPark =
        park.copy(jobs = park.jobs + (worker to ((park.jobs[worker] ?: 0).toLong() + jobs).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()))

    fun canServe(park: SafariPark, resident: SafariResident, taste: SafariTaste): Boolean {
        val comfort = of(park, resident)
        return resident in park.team && park.money >= MEAL_PRICE && (comfort.meal != taste || comfort.mealMillis < MEAL_MILLIS)
    }

    fun serve(park: SafariPark, resident: SafariResident, taste: SafariTaste): SafariPark {
        if (!canServe(park, resident, taste)) return park
        val comfort = of(park, resident)
        val served = with(park.copy(money = park.money - MEAL_PRICE), resident, comfort.copy(meal = taste, mealMillis = MEAL_MILLIS, tried = comfort.tried + taste))
        return train(served, SafariWorker.CHANSEY, 1)
    }

    fun buy(park: SafariPark, thing: SafariThing): SafariPark =
        if (thing in park.things || park.money < thing.price) park else park.copy(money = park.money - thing.price, things = park.things + thing)

    fun canPlace(park: SafariPark, resident: SafariResident, thing: SafariThing): Boolean =
        !thing.toy && resident in park.team && thing in park.things && thing !in of(park, resident).things && of(park, resident).things.size < slots(park, resident)

    fun place(park: SafariPark, resident: SafariResident, thing: SafariThing): SafariPark =
        if (!canPlace(park, resident, thing)) park else of(park, resident).let { with(park, resident, it.copy(things = it.things + thing)) }

    fun putAway(park: SafariPark, resident: SafariResident, thing: SafariThing): SafariPark =
        of(park, resident).let { if (thing in it.things) with(park, resident, it.copy(things = it.things - thing)) else park }

    fun canPlay(park: SafariPark, resident: SafariResident, toy: SafariThing): Boolean =
        toy.toy && resident in park.team && toy in park.things && of(park, resident).toy != toy

    fun play(park: SafariPark, resident: SafariResident, toy: SafariThing): SafariPark {
        if (!canPlay(park, resident, toy)) return park
        val comfort = of(park, resident)
        val played = with(park, resident, comfort.copy(toy = toy, toyMillis = TOY_MILLIS))
        return if (comfort.toyMillis > 0) played else train(played, SafariWorker.GROWLITHE, 1)
    }

    fun picnicking(park: SafariPark): Boolean = park.picnicMillis > PICNIC_REST

    fun canPicnic(park: SafariPark, plot: Int): Boolean = park.picnicMillis == 0L && Safari.mood(park, plot) >= Safari.HAPPY

    fun picnic(park: SafariPark, plot: Int): SafariPark =
        if (canPicnic(park, plot)) park.copy(picnic = park.plots[plot]?.resident, picnicMillis = PICNIC_MILLIS + PICNIC_REST) else park

    fun tip(park: SafariPark): Int = TIP_TICKETS * Safari.ticket(park)

    private fun settled(progress: SafariProgress, ask: SafariAsk, tip: Int): SafariProgress {
        val money = (progress.park.money.toLong() + tip).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        return progress.copy(park = train(progress.park.copy(money = money), ask.kind.worker, ASK_TRAINS), live = progress.live.copy(ask = null, askMillis = 0))
    }

    fun send(progress: SafariProgress): SafariProgress = progress.live.ask?.takeIf { it.left == null }?.let { settled(progress, it, 0) } ?: progress

    fun join(progress: SafariProgress): SafariProgress {
        val ask = progress.live.ask?.takeIf { it.left == null } ?: return progress
        return progress.copy(live = progress.live.copy(ask = ask.copy(left = ASK_TAPS), askMillis = 0))
    }

    fun help(progress: SafariProgress): SafariProgress {
        val ask = progress.live.ask ?: return progress
        val left = ask.left ?: return progress
        return if (left > 1) progress.copy(live = progress.live.copy(ask = ask.copy(left = left - 1))) else settled(progress, ask, tip(progress.park))
    }

    internal fun nextChange(progress: SafariProgress): Long {
        val park = progress.park
        val care = park.care.values.flatMap { listOf(it.mealMillis, it.toyMillis) }.filter { it > 0 }.minOrNull() ?: Long.MAX_VALUE
        val picnic = if (picnicking(park)) park.picnicMillis - PICNIC_REST else park.picnicMillis.takeIf { it > 0 } ?: Long.MAX_VALUE
        val ask = ((if (progress.live.ask == null) ASK_EVERY else ASK_STAYS) - progress.live.askMillis).coerceAtLeast(1)
        return minOf(care, picnic, ask)
    }

    internal fun tick(progress: SafariProgress, millis: Long): SafariProgress {
        val before = progress.park
        val busy = before.care.values.any { it.mealMillis > 0 || it.toyMillis > 0 }
        val park = if (!busy && before.picnicMillis == 0L) before else before.copy(
            care = if (!busy) before.care else before.care.mapValues { (_, it) -> it.copy(mealMillis = (it.mealMillis - millis).coerceAtLeast(0), toyMillis = (it.toyMillis - millis).coerceAtLeast(0)) },
            picnicMillis = (before.picnicMillis - millis).coerceAtLeast(0),
        )
        val live = progress.live
        val waited = live.askMillis + millis
        val next = when {
            live.ask != null && (waited >= ASK_STAYS || park.plots.values.none { it.resident == live.ask.resident }) -> live.copy(ask = null, askMillis = 0)
            live.ask == null && waited >= ASK_EVERY -> live.copy(ask = ask(park, live.asks), asks = live.asks + 1, askMillis = 0)
            else -> live.copy(askMillis = waited)
        }
        return progress.copy(park = park, live = next)
    }

    private fun ask(park: SafariPark, count: Int): SafariAsk? {
        val residents = Safari.homes(park).mapNotNull { park.plots.getValue(it).resident }
        if (residents.isEmpty()) return null
        val random = Random(park.seed * 61 + count)
        return SafariAsk(SafariAskKind.entries.random(random), residents.random(random))
    }
}
