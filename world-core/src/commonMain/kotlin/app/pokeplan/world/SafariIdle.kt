package app.pokeplan.world

import kotlin.random.Random
import kotlinx.serialization.Serializable

enum class SafariCourier(val stages: List<Int>, val stars: Int, val percents: Map<Int, Int>) {
    PIDGEY(listOf(16, 17, 18), 0, mapOf(1 to 5, 4 to 15, 8 to 25)),
    DRATINI(listOf(147, 148, 149), 3, mapOf(4 to 20, 8 to 35));

    val steps: List<Int> get() = SafariIdle.COURIER_STEPS
}

enum class SafariKeepsake(val item: String, val label: String, val post: Boolean) {
    GRASS("grass-mail", "Grass postcard", true),
    BLOOM("bloom-mail", "Blossom postcard", true),
    WAVE("wave-mail", "Sea postcard", true),
    TROPIC("tropic-mail", "Island postcard", true),
    AIR("air-mail", "Sky postcard", true),
    SNOW("snow-mail", "Snow postcard", true),
    FLAME("flame-mail", "Volcano postcard", true),
    SPACE("space-mail", "Starry postcard", true),
    PEARL("pearl", "Pearl", false),
    STARDUST("stardust", "Stardust", false),
    NUGGET("nugget", "Nugget", false),
    SCALE("heart-scale", "Heart Scale", false),
    WING("pretty-wing", "Pretty Wing", false),
    CANDY("rage-candy-bar", "RageCandyBar", false),
    SNOWBALL("snowball", "Snowball", false),
    PIECE("star-piece", "Star Piece", false);

    companion object {
        val posts = entries.filter { it.post }
        val gifts = entries.filterNot { it.post }
    }
}

@Serializable
data class SafariTrip(val hours: Int, val left: Long)

object SafariIdle {
    const val HOUR = 3_600_000L
    const val AWAY_MILLIS = 24 * HOUR
    const val AWAY_PERCENT = 30
    const val STALL_PERCENT = 35
    const val DAY_PERCENT = 50
    const val GIFT_MILLIS = 6 * HOUR
    const val GIFT_MOST = 3
    const val GIFT_PERCENT = 3
    val COURIER_STEPS = listOf(5, 15)
    private val GIVERS = listOf(35, 39, 43, 52, 60, 133)
    private const val RARE_POSTS = 4

    fun wake(park: SafariPark, now: Long): SafariPark {
        fun anchor(from: Long): Long = if (from == 0L || from > now) now else from
        return park.copy(
            takenFrom = anchor(park.takenFrom), giftsFrom = anchor(park.giftsFrom),
            trips = park.trips.mapValues { (_, trip) -> if (trip.left > now) trip.copy(left = now) else trip },
        )
    }

    fun share(park: SafariPark): Int =
        park.lastNet.coerceAtLeast(0) * (if (park.plots.values.any { it.place == SafariPlace.STALL }) STALL_PERCENT else AWAY_PERCENT) / 100

    fun room(park: SafariPark): Int = (park.lastNet * DAY_PERCENT / 100 - park.idled).coerceAtLeast(0)

    fun waiting(park: SafariPark, now: Long): Int {
        if (park.idleRetired) return 0
        val away = if (park.takenFrom == 0L) 0L else TimeAway.counted(park.takenFrom, now, AWAY_MILLIS)
        val share = share(park)
        return minOf(park.till + (share * away / AWAY_MILLIS).toInt(), maxOf(share, park.till))
    }

    fun takings(park: SafariPark, now: Long): Int = minOf(waiting(park, now), room(park))

    private fun paid(park: SafariPark, amount: Int): SafariPark = park.copy(money = park.money + amount, idled = park.idled + amount)

    fun collect(park: SafariPark, now: Long): SafariPark {
        val amount = takings(park, now)
        return if (amount <= 0) park else paid(park, amount).copy(till = waiting(park, now) - amount, takenFrom = now)
    }

    fun settle(park: SafariPark, now: Long): SafariPark = wake(park, now).let { it.copy(till = waiting(it, now), takenFrom = now) }

    fun reconcile(park: SafariPark, now: Long): Pair<SafariPark, Int> {
        val woken = wake(park, now)
        val pending = waiting(woken, now)
        val paid = (woken.money.toLong() + pending).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        return woken.copy(money = paid, till = 0, takenFrom = now, idleRetired = true) to pending
    }

    fun species(park: SafariPark, courier: SafariCourier): Int = courier.stages[courier.steps.count { (park.flights[courier] ?: 0) >= it }]

    fun canSend(park: SafariPark, courier: SafariCourier, hours: Int): Boolean =
        park.lastNet > 0 && park.stars >= courier.stars && courier !in park.trips && hours in courier.percents

    fun send(park: SafariPark, courier: SafariCourier, hours: Int, now: Long): SafariPark =
        if (!canSend(park, courier, hours)) park else park.copy(trips = park.trips + (courier to SafariTrip(hours, now)))

    fun left(park: SafariPark, courier: SafariCourier, now: Long): Long? =
        park.trips[courier]?.let { (it.left + it.hours * HOUR - now).coerceAtLeast(0) }

    fun parcelWaits(park: SafariPark, now: Long): Boolean = SafariCourier.entries.any { left(park, it, now) == 0L }

    fun reward(park: SafariPark, courier: SafariCourier): Int {
        val trip = park.trips[courier] ?: return 0
        return minOf(park.lastNet.coerceAtLeast(0) * (courier.percents[trip.hours] ?: 0) / 100, room(park))
    }

    fun postcard(park: SafariPark, courier: SafariCourier): SafariKeepsake {
        val random = Random(park.seed * 61 + courier.ordinal * 1_009 + (park.flights[courier] ?: 0) * 31L)
        val long = courier == SafariCourier.DRATINI || park.trips[courier]?.hours == courier.percents.keys.max()
        val pool = if (long) SafariKeepsake.posts else SafariKeepsake.posts.dropLast(RARE_POSTS)
        val fresh = pool.filter { it !in park.album }
        return (fresh.takeIf { it.isNotEmpty() && random.nextBoolean() } ?: pool).random(random)
    }

    fun receive(park: SafariPark, courier: SafariCourier, now: Long): SafariPark {
        if (left(park, courier, now) != 0L) return park
        val card = postcard(park, courier)
        return paid(park, reward(park, courier)).copy(
            album = park.album + (card to (park.album[card] ?: species(park, courier))),
            flights = park.flights + (courier to (park.flights[courier] ?: 0) + 1),
            trips = park.trips - courier,
        )
    }

    fun gifts(park: SafariPark, now: Long): Int =
        if (park.giftsFrom == 0L || (park.day <= 1 && park.lastNet <= 0)) 0 else ((now - park.giftsFrom) / GIFT_MILLIS).coerceIn(0, GIFT_MOST.toLong()).toInt()

    private fun giftRandom(park: SafariPark, ahead: Int): Random = Random(park.seed * 83 + (park.gifted + ahead) * 7_919L)

    fun giver(park: SafariPark, ahead: Int): Int = GIVERS.random(giftRandom(park, ahead))

    fun keepsake(park: SafariPark): SafariKeepsake = giftRandom(park, 0).let { random ->
        GIVERS.random(random)
        SafariKeepsake.gifts.random(random)
    }

    fun giftPays(park: SafariPark): Int = minOf(park.lastNet.coerceAtLeast(0) * GIFT_PERCENT / 100, room(park))

    fun take(park: SafariPark, now: Long): SafariPark {
        val waiting = gifts(park, now)
        if (waiting == 0) return park
        val gift = keepsake(park)
        return paid(park, giftPays(park)).copy(
            album = park.album + (gift to (park.album[gift] ?: giver(park, 0))),
            gifted = park.gifted + 1,
            giftsFrom = if (waiting == GIFT_MOST) now - (GIFT_MOST - 1) * GIFT_MILLIS else park.giftsFrom + GIFT_MILLIS,
        )
    }
}
