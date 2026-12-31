package app.pokeplan.world

import kotlin.random.Random
import kotlinx.serialization.Serializable

enum class SafariAdmission { SIGHTSEEING, SAFARI, PREMIUM }

@Serializable
data class SafariLive(
    val open: Boolean = false,
    val admission: SafariAdmission = SafariAdmission.SIGHTSEEING,
    val arrivalMillis: Long = 0,
    val guests: Long = 0,
    val lastCatch: Int? = null,
    val lastPrize: String? = null,
    val lastMew: Boolean = false,
)

data class SafariProgress(
    val park: SafariPark,
    val families: Map<Int, SafariFamily>,
    val live: SafariLive,
    val prize: String? = null,
    val mew: Boolean = false,
)

object SafariContinuous {
    const val ARRIVAL_INTERVAL = 15_000L
    const val EGG_CARE_MILLIS = 15 * 60_000L

    fun ticket(park: SafariPark, admission: SafariAdmission): Int = when (admission) {
        SafariAdmission.SIGHTSEEING -> Safari.ticket(park)
        SafariAdmission.SAFARI -> Safari.ticket(park) * 3 / 2
        SafariAdmission.PREMIUM -> Safari.ticket(park) * 2
    }

    fun advance(progress: SafariProgress, millis: Long, active: Boolean, week: Long? = null, date: Long? = null): SafariProgress {
        if (!active || millis <= 0) return progress
        var state = progress
        var left = millis
        val automatic = SafariCare.entries.filter { Safari.stage(progress.park, it.worker) > 0 }.toSet()
        while (left > 0) {
            if (week != null) state = leaveEgg(state, week)
            val toEgg = if (week != null && state.park.egg == null && week >= state.park.eggWeek + Safari.WEEK_DAYS) {
                state.families.entries.mapNotNull { (plot, family) ->
                    val ready = SafariFamilies.automate(family, automatic)
                    if (state.park.plots[plot]?.resident == null || ready.animals.isEmpty() ||
                        minOf(ready.fed, ready.clean, ready.cared, ready.enriched) < SafariFamilies.CARE_GOOD) return@mapNotNull null
                    val remaining = EGG_CARE_MILLIS - ready.animals.maxOf { it.happyMillis }
                    minOf(remaining, SafariFamilies.CARE_INTERVAL - ready.careMillis).takeIf { it > 0 }
                }.minOrNull() ?: Long.MAX_VALUE
            } else Long.MAX_VALUE
            val step = minOf(left, toEgg, if (state.live.open) ARRIVAL_INTERVAL - state.live.arrivalMillis else Long.MAX_VALUE)
            val families = state.families.mapValues { (plot, family) ->
                val place = state.park.plots[plot]?.place
                SafariFamilies.advance(family, place?.let(state.park::level) ?: 0, step, active = true, automatic = automatic)
            }
            state = state.copy(families = families)
            left -= step
            if (state.live.open) {
                state = state.copy(live = state.live.copy(arrivalMillis = state.live.arrivalMillis + step))
                if (state.live.arrivalMillis == ARRIVAL_INTERVAL) state = arrive(state, date)
            }
        }
        if (week != null) state = leaveEgg(state, week)
        return state
    }

    private fun leaveEgg(progress: SafariProgress, week: Long): SafariProgress {
        val park = progress.park
        if (park.egg != null || week < park.eggWeek + Safari.WEEK_DAYS) return progress
        val plot = progress.families.keys.sorted().firstOrNull { plot ->
            park.plots[plot]?.resident != null && progress.families.getValue(plot).animals.any { it.happyMillis >= EGG_CARE_MILLIS }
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

    private fun arrive(progress: SafariProgress, date: Long?): SafariProgress {
        val live = progress.live
        val guest = live.guests + 1
        val fare = ticket(progress.park, live.admission)
        val stalls = progress.park.plots.values.count { it.place == SafariPlace.STALL } * 2
        val rides = progress.park.rides.count { Safari.offersRides(progress.park, it) } * Safari.RIDE_FARE
        val gross = fare + stalls + rides
        val pay = progress.families.entries.sumOf { (plot, family) ->
            progress.park.plots[plot]?.resident?.let { Safari.draw(progress.park, it) * family.animals.size } ?: 0
        }
        val cost = ((pay.toLong() + Safari.upkeep(progress.park) + 3) / 4).coerceAtMost(gross.toLong()).toInt()
        val net = gross - cost
        val money = (progress.park.money.toLong() + net).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val happy = progress.families.values.any { it.animals.isNotEmpty() && minOf(it.fed, it.clean, it.cared, it.enriched) >= SafariFamilies.CARE_GOOD }
        val fame = if (happy && guest % 4L == 0L) (progress.park.fame.toLong() + 1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt() else progress.park.fame
        val goodHomes = progress.families.isNotEmpty() && progress.families.values.all {
            it.animals.isNotEmpty() && minOf(it.fed, it.clean, it.cared, it.enriched) >= SafariFamilies.CARE_GOOD
        }
        val prize = if (date != null && date > progress.park.prizeDate && progress.park.plots.size >= 4 && goodHomes) Safari.prize(progress.park, date) else null
        val mew = !progress.park.mew && Safari.perfect(progress.park.copy(fame = fame))
        var families = progress.families
        var caught: Int? = null
        val catches = when (live.admission) {
            SafariAdmission.SIGHTSEEING -> false
            SafariAdmission.SAFARI -> Random(progress.park.seed * 31 + guest).nextBoolean()
            SafariAdmission.PREMIUM -> true
        }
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
        val park = progress.park.copy(money = money, fame = fame, lastNet = net * 4, idled = 0,
            prizeDate = if (prize != null) date!! else progress.park.prizeDate, mew = progress.park.mew || mew)
        return progress.copy(park = park, families = families,
            live = live.copy(arrivalMillis = 0, guests = guest, lastCatch = caught, lastPrize = prize, lastMew = mew),
            prize = prize ?: progress.prize, mew = progress.mew || mew)
    }
}
