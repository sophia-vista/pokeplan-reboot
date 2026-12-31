package app.pokeplan.world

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
        families.values.sumOf { family -> family.animals.count { it.available && !it.founder && !it.shiny } }

    fun shows(park: SafariPark): Int = park.plots.values.count { it.place == SafariPlace.PHOTO || it.place == SafariPlace.LOOKOUT }

    fun appeal(park: SafariPark): Int =
        minOf(park.stars, Safari.STAR_FAME.size) * 2 + shows(park) + park.rides.count { Safari.offersRides(park, it) }

    fun price(park: SafariPark, families: Map<Int, SafariFamily>): Int =
        4 + minOf(park.stars, Safari.PAID_STARS) * 2 + minOf(offered(families), 5)

    fun demandPercent(park: SafariPark, families: Map<Int, SafariFamily>): Int {
        val offered = offered(families)
        if (offered == 0) return 0
        return (15 + minOf(offered, 5) * 10 + minOf(park.stars, Safari.STAR_FAME.size) * 5 + shows(park) * 5).coerceAtMost(85)
    }
}

object SafariContinuous {
    const val ARRIVAL_INTERVAL = 15_000L
    const val EGG_CARE_MILLIS = 15 * 60_000L

    fun staffBonus(park: SafariPark): Int = SafariWorker.entries.sumOf { Safari.stage(park, it) } * 2

    fun advance(progress: SafariProgress, millis: Long, active: Boolean, week: Long? = null, date: Long? = null): SafariProgress {
        if (millis <= 0) return progress
        var state = progress
        var left = millis
        val automatic = SafariCare.entries.toSet()
        val beforeObserved = observe(state.park, state.families)
        state = state.copy(park = beforeObserved.first, newDiscoveries = state.newDiscoveries + beforeObserved.second)
        while (left > 0) {
            if (active && week != null) state = leaveEgg(state, week)
            val toEgg = if (active && week != null && state.park.egg == null && week >= state.park.eggWeek + Safari.WEEK_DAYS) {
                state.families.entries.mapNotNull { (plot, family) ->
                    val ready = SafariFamilies.automate(family, automatic)
                    if (state.park.plots[plot]?.resident == null || ready.animals.isEmpty() ||
                        minOf(ready.fed, ready.clean, ready.cared, ready.enriched) < SafariFamilies.CARE_GOOD) return@mapNotNull null
                    val remaining = EGG_CARE_MILLIS - ready.animals.maxOf { SafariFamilies.eggProgress(it) }
                    minOf(remaining, SafariFamilies.CARE_INTERVAL - ready.careMillis).takeIf { it > 0 }
                }.minOrNull() ?: Long.MAX_VALUE
            } else Long.MAX_VALUE
            val step = minOf(left, toEgg, if (state.live.open) ARRIVAL_INTERVAL - state.live.arrivalMillis else Long.MAX_VALUE)
            var born = 0
            val families = state.families.mapValues { (plot, family) ->
                val place = state.park.plots[plot]?.place
                val before = family.animals.size
                val next = SafariFamilies.advance(family, place?.let(state.park::level) ?: 0, step, active = true, automatic = automatic, countsForEgg = active)
                born += (next.animals.size - before).coerceAtLeast(0)
                next
            }
            state = state.copy(families = families, births = state.births + born)
            val observed = observe(state.park, state.families)
            state = state.copy(park = observed.first, newDiscoveries = state.newDiscoveries + observed.second)
            left -= step
            if (state.live.open) {
                state = state.copy(live = state.live.copy(arrivalMillis = state.live.arrivalMillis + step))
                if (state.live.arrivalMillis == ARRIVAL_INTERVAL) state = arrive(state, date, active)
            }
        }
        if (active && week != null) state = leaveEgg(state, week)
        return state
    }

    private fun observe(park: SafariPark, families: Map<Int, SafariFamily>): Pair<SafariPark, Set<Int>> {
        val seen = families.values.flatMap { family -> family.animals.map { it.species } }.toSet() + park.team.map { it.species }
        val fresh = seen - park.discovered
        return if (fresh.isEmpty()) park to emptySet() else park.copy(discovered = park.discovered + fresh) to fresh
    }

    private fun leaveEgg(progress: SafariProgress, week: Long): SafariProgress {
        val park = progress.park
        if (park.egg != null || week < park.eggWeek + Safari.WEEK_DAYS) return progress
        val plot = progress.families.keys.sorted().firstOrNull { plot ->
            park.plots[plot]?.resident != null && progress.families.getValue(plot).animals.any { SafariFamilies.eggProgress(it) >= EGG_CARE_MILLIS }
        } ?: return progress
        val resident = park.plots.getValue(plot).resident ?: return progress
        return progress.copy(park = park.copy(egg = SafariEgg(resident, plot, week)))
    }

    fun tend(progress: SafariProgress, plot: Int, care: SafariCare): SafariProgress {
        val family = progress.families[plot] ?: return progress
        val tended = SafariFamilies.tend(family, care)
        if (tended == family) return progress
        val jobs = progress.park.jobs
        val count = (jobs[care.worker] ?: 0).toLong().plus(1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        return progress.copy(
            park = progress.park.copy(jobs = jobs + (care.worker to count)),
            families = progress.families + (plot to tended),
        )
    }

    private fun arrive(progress: SafariProgress, date: Long?, rewards: Boolean): SafariProgress {
        val live = progress.live
        val guest = live.guests + 1
        val parkBefore = progress.park
        val offered = SafariPass.offered(progress.families)
        val demand = if (live.safariPass) SafariPass.demandPercent(parkBefore, progress.families) else 0
        val buysPass = demand > 0 && Random(parkBefore.seed * 41 + guest * 17).nextInt(100) < demand
        val fare = Safari.ticket(parkBefore) + if (buysPass) SafariPass.price(parkBefore, progress.families) else 0
        val stalls = parkBefore.plots.values.count { it.place == SafariPlace.STALL } * 2
        val rides = parkBefore.rides.count { Safari.offersRides(parkBefore, it) } * Safari.RIDE_FARE
        val baseGross = fare + stalls + rides
        val gross = baseGross + (baseGross.toLong() * staffBonus(parkBefore) / 100).toInt()
        val pay = progress.families.entries.sumOf { (plot, family) ->
            parkBefore.plots[plot]?.resident?.let { Safari.draw(parkBefore, it) * family.animals.size } ?: 0
        }
        val cost = ((pay.toLong() + Safari.upkeep(parkBefore) + 3) / 4).coerceAtMost(gross.toLong()).toInt()
        val net = gross - cost
        val money = (parkBefore.money.toLong() + net).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val happy = progress.families.values.any { it.animals.isNotEmpty() && minOf(it.fed, it.clean, it.cared, it.enriched) >= SafariFamilies.CARE_GOOD }
        val fame = if (happy && guest % 4L == 0L) (parkBefore.fame.toLong() + 1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt() else parkBefore.fame
        val goodHomes = progress.families.isNotEmpty() && progress.families.values.all {
            it.animals.isNotEmpty() && minOf(it.fed, it.clean, it.cared, it.enriched) >= SafariFamilies.CARE_GOOD
        }
        val prize = if (rewards && date != null && date > parkBefore.prizeDate && parkBefore.plots.size >= 4 && goodHomes) Safari.prize(parkBefore, date) else null
        val mew = rewards && !parkBefore.mew && Safari.perfect(parkBefore.copy(fame = fame))
        var families = progress.families
        var caught: Int? = null
        val catches = buysPass && offersCatch(progress.families, offered) && Random(parkBefore.seed * 31 + guest * 13).nextInt(100) < SafariPass.CATCH_PERCENT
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
        val park = parkBefore.copy(money = money, fame = fame, lastNet = net * 4, idled = 0,
            prizeDate = if (prize != null) date!! else parkBefore.prizeDate, mew = parkBefore.mew || mew)
        return progress.copy(
            park = park,
            families = families,
            live = live.copy(
                arrivalMillis = 0, guests = guest, passGuests = live.passGuests + if (buysPass) 1 else 0,
                lastCatch = caught ?: live.lastCatch,
                lastPrize = if (rewards) prize else live.lastPrize,
                lastMew = if (rewards) mew else live.lastMew,
            ),
            prize = prize ?: progress.prize, mew = progress.mew || mew,
            caught = progress.caught + listOfNotNull(caught),
            newDiscoveries = progress.newDiscoveries + listOfNotNull(caught),
        )
    }

    private fun offersCatch(families: Map<Int, SafariFamily>, offered: Int): Boolean =
        offered > 0 && families.values.any { family -> family.animals.any { it.available && !it.founder && !it.shiny } }
}
