package app.pokeplan.world

import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.serialization.Serializable

enum class SafariAdmission { SIGHTSEEING, SAFARI, PREMIUM }

@Serializable
data class SafariReport(
    val millis: Long = 0,
    val guests: Int = 0,
    val passGuests: Int = 0,
    val earned: Int = 0,
    val capped: Boolean = false,
    val births: Int = 0,
    val caught: List<Int> = emptyList(),
    val discoveries: List<Int> = emptyList(),
) {
    val empty: Boolean get() = millis == 0L && guests == 0 && passGuests == 0 && earned == 0 && births == 0 && caught.isEmpty() && discoveries.isEmpty()
}

@Serializable
data class SafariLive(
    val open: Boolean = false,
    val admission: SafariAdmission = SafariAdmission.SIGHTSEEING,
    val arrivalMillis: Long = 0,
    val guests: Long = 0,
    val lastCatch: Int? = null,
    val lastPrize: String? = null,
    val lastMew: Boolean = false,
    val safariPass: Boolean = false,
    val passGuests: Long = 0,
    val settledAt: Long = 0,
    val lastReport: SafariReport? = null,
    val staffHundredths: Int = 0,
    val autoOffer: Boolean = false,
    val clockMillis: Long = 0,
    val wishDay: Int = 0,
    val prizeDay: Long = 0,
    val prizeGuests: Int = 0,
    val ask: SafariAsk? = null,
    val askMillis: Long = 0,
    val asks: Int = 0,
) {
    fun migrated(): SafariLive = if (admission != SafariAdmission.SIGHTSEEING) copy(safariPass = true, admission = SafariAdmission.SIGHTSEEING) else this
}

data class SafariProgress(
    val park: SafariPark,
    val families: Map<Int, SafariFamily>,
    val live: SafariLive,
    val prize: String? = null,
    val mew: Boolean = false,
    val births: Int = 0,
    val caught: List<Int> = emptyList(),
    val newDiscoveries: Set<Int> = emptySet(),
)

object SafariPass {
    const val CATCH_PERCENT = 50

    fun offered(families: Map<Int, SafariFamily>): Int =
        families.values.sumOf { family -> SafariFamilies.safeOffers(family).animals.count { it.available } }

    fun shows(park: SafariPark): Int = park.plots.values.count { it.place == SafariPlace.PHOTO || it.place == SafariPlace.LOOKOUT }

    fun price(park: SafariPark, families: Map<Int, SafariFamily>): Int =
        4 + minOf(park.stars, Safari.PAID_STARS) * 2 + minOf(offered(families), 5)

    fun demandPercent(park: SafariPark, families: Map<Int, SafariFamily>): Int {
        val offered = offered(families)
        if (offered == 0) return 0
        return (15 + minOf(offered, 5) * 10 + minOf(park.stars, Safari.STAR_FAME.size) * 5 + shows(park) * 5).coerceAtMost(85)
    }
}

object SafariContinuous {
    const val AWAY_SLOW = 144
    const val CLOCK_MILLIS = 3 * 60_000L
    const val GUESTS_PER_FAME = 15L
    const val PRIZE_GUESTS = 20
    const val INCOME_MINUTES = 10
    private const val GUESTS_BASE = 2.0
    private const val SHOW_PERCENT = 10
    private const val MEMBER_PERCENT = 10
    private const val LINE_PERCENT = 25
    private const val SHINIES_MOST = 3
    const val EGG_CARE_MILLIS = 10 * 60_000L

    private val PACE = listOf(Safari.MOOD_MOST to 60, Safari.HAPPY to 80, 0 to 100)

    private fun pace(park: SafariPark, plot: Int): Int = Safari.mood(park, plot).let { mood -> PACE.first { mood >= it.first }.second }

    fun birthMillis(park: SafariPark, plot: Int): Long = SafariFamilies.BREEDING_INTERVAL * pace(park, plot) / 100

    fun eggMillis(park: SafariPark, plot: Int): Long = EGG_CARE_MILLIS * pace(park, plot) / 100

    fun staffBonus(park: SafariPark): Int = SafariWorker.entries.sumOf { Safari.stage(park, it) } * 2

    fun familyPercent(family: SafariFamily): Int =
        MEMBER_PERCENT * (family.animals.size - 1).coerceAtLeast(0) + if (SafariFamilies.complete(family)) LINE_PERCENT else 0

    fun pull(park: SafariPark, families: Map<Int, SafariFamily>): Double = families.entries.sumOf { (plot, family) ->
        val home = park.plots[plot]
        val resident = home?.resident
        if (resident == null || family.animals.isEmpty()) return@sumOf 0.0
        Safari.draw(park, resident) * Safari.pull(park, plot) * (1.0 + 0.1 * park.level(home.place)) *
            (100 + familyPercent(family) + SafariComforts.THING_PERCENT * SafariComforts.liked(park, resident)) / 100
    }

    fun guestsPerMinute(park: SafariPark, families: Map<Int, SafariFamily>, events: Boolean = true): Double {
        val shows = SafariPass.shows(park) + minOf(Safari.shinies(park), SHINIES_MOST)
        val weather = when (if (events) Safari.event(park) else null) {
            ParkEvent.RAIN -> 0.9
            ParkEvent.FESTIVAL -> 1.5
            else -> 1.0
        }
        return (GUESTS_BASE + sqrt(pull(park, families))) * (100 + SHOW_PERCENT * shows) / 100 * weather *
            if (events && SafariComforts.picnicking(park)) 2 else 1
    }

    fun interval(park: SafariPark, families: Map<Int, SafariFamily>, active: Boolean): Long =
        (60_000 / guestsPerMinute(park, families, active)).toLong() * if (active) 1 else AWAY_SLOW

    fun lunches(park: SafariPark, events: Boolean = true): Int {
        val lunches = park.plots.values.count { it.place == SafariPlace.STALL } * 2
        return if (events && Safari.event(park) == ParkEvent.PICNIC) lunches * 3 / 2 else lunches
    }

    fun rides(park: SafariPark): Int = park.rides.count { Safari.offersRides(park, it) } * Safari.RIDE_FARE

    private fun spending(park: SafariPark, events: Boolean): Int = Safari.ticket(park) + lunches(park, events) + rides(park)

    fun incomePerMinute(park: SafariPark, families: Map<Int, SafariFamily>, live: SafariLive, events: Boolean = true): Int {
        val pass = if (live.safariPass) SafariPass.demandPercent(park, families) / 100.0 * SafariPass.price(park, families) else 0.0
        return (guestsPerMinute(park, families, events) * (spending(park, events) + pass) * (100 + staffBonus(park)) / 100).toInt()
    }

    fun wishWaits(progress: SafariProgress): Boolean = progress.park.day > progress.live.wishDay

    fun grant(progress: SafariProgress): SafariProgress {
        val park = progress.park
        if (!wishWaits(progress) || !Safari.met(park)) return progress
        val money = (park.money.toLong() + Safari.wishPays(park)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val paid = park.copy(money = money, fame = if (park.fame == Int.MAX_VALUE) park.fame else park.fame + 1)
        return progress.copy(park = paid.copy(wish = Safari.nextWish(paid)), live = progress.live.copy(wishDay = park.day))
    }

    private fun toBirth(park: SafariPark, families: Map<Int, SafariFamily>, active: Boolean): Long = families.entries.mapNotNull { (plot, family) ->
        val level = park.plots[plot]?.place?.let(park::level) ?: 0
        (birthMillis(park, plot) - family.breedingMillis).takeIf { SafariFamilies.breeds(family, level, active) && it > 0 }
    }.minOrNull() ?: Long.MAX_VALUE

    fun advance(progress: SafariProgress, millis: Long, active: Boolean, week: Long? = null, date: Long? = null): SafariProgress {
        if (millis <= 0) return progress
        var state = progress.copy(families = progress.families.mapValues { SafariFamilies.safeOffers(it.value) })
        var left = millis
        val automatic = SafariCare.entries.toSet()
        state = state.copy(park = SafariFamilies.record(state.park, state.families))
        while (left > 0) {
            if (active && week != null && date != null) state = leaveEgg(state, week, date)
            val toEgg = if (active && week != null && date != null && state.park.egg == null && Safari.eggsLeft(state.park, date) > 0) {
                state.families.entries.mapNotNull { (plot, family) ->
                    val ready = SafariFamilies.automate(family, automatic)
                    if (state.park.plots[plot]?.resident == null || ready.animals.isEmpty() ||
                        minOf(ready.fed, ready.clean, ready.cared, ready.enriched) < SafariFamilies.CARE_GOOD) return@mapNotNull null
                    val remaining = eggMillis(state.park, plot) - ready.animals.maxOf { SafariFamilies.eggProgress(it) }
                    minOf(remaining, SafariFamilies.CARE_INTERVAL - ready.careMillis).takeIf { it > 0 }
                }.minOrNull() ?: Long.MAX_VALUE
            } else Long.MAX_VALUE
            val interval = if (state.live.open) interval(state.park, state.families, active) else Long.MAX_VALUE
            val toGuest = if (state.live.open) (interval - state.live.arrivalMillis).coerceAtLeast(0) else Long.MAX_VALUE
            val toClock = if (active) CLOCK_MILLIS - state.live.clockMillis else Long.MAX_VALUE
            val step = minOf(minOf(left, toEgg, toGuest), toClock, if (state.live.open) toBirth(state.park, state.families, active) else Long.MAX_VALUE)
                .let { if (active) minOf(it, SafariComforts.nextChange(state)) else it }
            var born = 0
            val families = state.families.mapValues { (plot, family) ->
                val place = state.park.plots[plot]?.place
                val before = family.animals.size
                var next = SafariFamilies.advance(family, place?.let(state.park::level) ?: 0, step, active = true, automatic = automatic, countsForEgg = active, seed = state.park.seed, birthMillis = birthMillis(state.park, plot))
                if (state.live.autoOffer) {
                    for (i in before until next.animals.size) next = SafariFamilies.designate(next, i, true)
                }
                born += (next.animals.size - before).coerceAtLeast(0)
                next
            }
            state = state.copy(families = families, births = state.births + born)
            if (born > 0) state = state.copy(park = SafariFamilies.record(state.park, families))
            left -= step
            if (active) state = SafariComforts.tick(state, step)
            if (state.live.open) {
                state = state.copy(live = state.live.copy(arrivalMillis = state.live.arrivalMillis + step))
                if (state.live.arrivalMillis >= interval) state = arrive(state, date, active)
            }
            if (active) {
                val clock = state.live.clockMillis + step
                state = if (clock >= CLOCK_MILLIS) state.copy(park = state.park.copy(day = state.park.day + 1), live = state.live.copy(clockMillis = 0))
                else state.copy(live = state.live.copy(clockMillis = clock))
            }
        }
        if (active && week != null && date != null) state = leaveEgg(state, week, date)
        val park = if (state.mew) SafariFamilies.record(state.park, state.families) else state.park
        return state.copy(park = park, newDiscoveries = progress.newDiscoveries + (park.discovered - progress.park.discovered))
    }

    private fun leaveEgg(progress: SafariProgress, week: Long, date: Long): SafariProgress {
        val park = progress.park
        if (park.egg != null || Safari.eggsLeft(park, date) == 0) return progress
        val ready = progress.families.keys.sorted().filter { plot ->
            park.plots[plot]?.resident != null && progress.families.getValue(plot).animals.any { SafariFamilies.eggProgress(it) >= eggMillis(park, plot) }
        }
        val plot = ready.firstOrNull { it > park.eggPlot } ?: ready.firstOrNull() ?: return progress
        val resident = park.plots.getValue(plot).resident ?: return progress
        val family = progress.families.getValue(plot)
        val laid = if (date == park.eggDate) park.eggsToday + 1 else 1
        return progress.copy(
            park = park.copy(egg = SafariEgg(resident, plot, week), eggDate = date, eggsToday = laid, eggPlot = plot),
            families = progress.families + (plot to family.copy(animals = family.animals.map { it.copy(eggMillis = 0) })),
        )
    }

    fun welcome(progress: SafariProgress, plot: Int, form: String): SafariProgress {
        val park = progress.park
        val here = park.plots[plot]?.takeIf { it.resident != null } ?: return progress
        val family = progress.families[plot] ?: return progress
        val level = park.level(here.place)
        if (park.money < SafariFamilies.VISITOR_PRICE || !SafariFamilies.canWelcome(family, level, form)) return progress
        val families = progress.families + (plot to SafariFamilies.welcome(family, level, form))
        return progress.copy(park = SafariFamilies.record(park.copy(money = park.money - SafariFamilies.VISITOR_PRICE), families), families = families)
    }

    private fun arrive(progress: SafariProgress, date: Long?, rewards: Boolean): SafariProgress {
        val live = progress.live
        val guest = live.guests + 1
        val parkBefore = progress.park
        val demand = if (live.safariPass) SafariPass.demandPercent(parkBefore, progress.families) else 0
        val buysPass = demand > 0 && Random(parkBefore.seed * 41 + guest * 17).nextInt(100) < demand
        val baseGross = spending(parkBefore, rewards) + if (buysPass) SafariPass.price(parkBefore, progress.families) else 0
        val bonus = baseGross.toLong() * staffBonus(parkBefore) + live.staffHundredths
        val gross = baseGross + (bonus / 100).toInt()
        val money = (parkBefore.money.toLong() + gross).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val happy = progress.families.values.any { it.animals.isNotEmpty() && minOf(it.fed, it.clean, it.cared, it.enriched) >= SafariFamilies.CARE_GOOD }
        val fame = if (happy && guest % GUESTS_PER_FAME == 0L) (parkBefore.fame.toLong() + 1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt() else parkBefore.fame
        val goodHomes = progress.families.isNotEmpty() && progress.families.values.all {
            it.animals.isNotEmpty() && minOf(it.fed, it.clean, it.cared, it.enriched) >= SafariFamilies.CARE_GOOD
        }
        val served = if (!rewards || date == null) live.prizeGuests else if (live.prizeDay == date) minOf(live.prizeGuests + 1, PRIZE_GUESTS) else 1
        val prize = if (rewards && date != null && served >= PRIZE_GUESTS && date > parkBefore.prizeDate && parkBefore.plots.size >= 4 && goodHomes) Safari.prize(parkBefore, date) else null
        val mew = rewards && !parkBefore.mew && Safari.perfect(parkBefore.copy(fame = fame))
        var families = progress.families
        var caught: Int? = null
        val catches = buysPass && Random(parkBefore.seed * 31 + guest * 13).nextInt(100) < SafariPass.CATCH_PERCENT
        if (catches) {
            val available = families.keys.sorted().firstNotNullOfOrNull { plot ->
                val family = families.getValue(plot)
                family.animals.indexOfFirst { it.available && !it.founder && !it.shiny }.takeIf { it >= 0 }?.let { plot to it }
            }
            if (available != null) {
                val (plot, index) = available
                caught = families.getValue(plot).animals[index].species
                families = families + (plot to SafariFamilies.catch(families.getValue(plot), index))
            }
        }
        val park = parkBefore.copy(money = money, fame = fame, lastNet = incomePerMinute(parkBefore, progress.families, live, events = false) * INCOME_MINUTES, idled = 0,
            prizeDate = if (prize != null) date!! else parkBefore.prizeDate, mew = parkBefore.mew || mew)
        return progress.copy(
            park = park,
            families = families,
            live = live.copy(
                arrivalMillis = 0, guests = guest, passGuests = live.passGuests + if (buysPass) 1 else 0,
                staffHundredths = (bonus % 100).toInt(),
                lastCatch = caught ?: live.lastCatch,
                lastPrize = prize ?: live.lastPrize,
                lastMew = mew || live.lastMew,
                prizeDay = if (rewards && date != null) date else live.prizeDay,
                prizeGuests = served,
            ),
            prize = prize ?: progress.prize, mew = progress.mew || mew,
            caught = progress.caught + listOfNotNull(caught),
        )
    }

}
