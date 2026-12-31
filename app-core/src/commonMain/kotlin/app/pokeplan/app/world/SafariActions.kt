package app.pokeplan.app.world

import app.pokeplan.app.GameStore
import app.pokeplan.world.SafariAdmission
import app.pokeplan.world.SafariCare
import app.pokeplan.world.SafariContinuous
import app.pokeplan.world.SafariFamilies
import app.pokeplan.world.SafariIdle
import app.pokeplan.world.SafariLive
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariProgress
import app.pokeplan.world.SafariReport

fun GameStore.safariAdvance(millis: Long, active: Boolean) {
    val now = nowMillis
    val week = weekStart.toEpochDays().toLong()
    val date = today.toEpochDays().toLong()
    update { data ->
        val world = data.world
        val families = world.safariFamilies ?: return@update data
        val live = (world.safariLive ?: SafariLive()).migrated()
        val after = SafariContinuous.advance(SafariProgress(world.safari, families, live), millis, active, week, if (active) date else null)
        val settled = if (active) after.live.copy(settledAt = now) else after.live
        val next = data.copy(world = world.copy(safari = after.park, safariFamilies = after.families, safariLive = settled))
        safariAward(next, after.prize, after.mew)
    }
}

private fun mergeReports(old: SafariReport?, fresh: SafariReport): SafariReport = if (old == null) fresh else SafariReport(
    millis = old.millis + fresh.millis,
    guests = old.guests + fresh.guests,
    passGuests = old.passGuests + fresh.passGuests,
    earned = old.earned + fresh.earned,
    capped = old.capped || fresh.capped,
    births = old.births + fresh.births,
    caught = (old.caught + fresh.caught).distinct(),
    discoveries = (old.discoveries + fresh.discoveries).distinct().sorted(),
)

private fun migrateLegacy(park: SafariPark, live: SafariLive, now: Long): Pair<SafariPark, SafariLive> {
    if (live.settledAt != 0L) return park.copy(idleRetired = true) to live
    val (reconciled, paid) = SafariIdle.reconcile(park, now)
    val report = if (paid > 0) mergeReports(live.lastReport, SafariReport(earned = paid)) else live.lastReport
    return reconciled to live.copy(settledAt = now, lastReport = report)
}

fun GameStore.safariSettleAway() {
    val now = nowMillis
    val week = weekStart.toEpochDays().toLong()
    update { data ->
        val world = data.world
        val families = world.safariFamilies ?: return@update data
        val originalMoney = world.safari.money
        val oldLive = (world.safariLive ?: SafariLive()).migrated()
        val before = oldLive.settledAt
        var park = world.safari
        var live = oldLive
        var legacy = 0
        if (before == 0L) {
            val (reconciled, paid) = SafariIdle.reconcile(park, now)
            park = reconciled
            legacy = paid
            live = live.copy(settledAt = now)
        } else if (before > now) {
            live = live.copy(settledAt = now)
        }
        park = park.copy(idleRetired = true)
        val elapsedRaw = if (before in 1..now) now - before else 0L
        val elapsed = minOf(elapsedRaw, SafariIdle.AWAY_MILLIS)
        val capped = elapsedRaw > elapsed
        val base = SafariProgress(park, families, live)
        val after = if (elapsed > 0L) SafariContinuous.advance(base, elapsed, active = false, week = week, date = null) else base
        val earned = (after.park.money.toLong() - originalMoney.toLong()).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        val fresh = SafariReport(
            millis = elapsed,
            guests = (after.live.guests - live.guests).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
            passGuests = (after.live.passGuests - live.passGuests).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
            earned = earned,
            capped = capped,
            births = after.births,
            caught = after.caught,
            discoveries = after.newDiscoveries.sorted(),
        )
        val report = if (fresh.empty && legacy == 0) live.lastReport else mergeReports(live.lastReport, fresh)
        val nextLive = after.live.copy(settledAt = now, lastReport = report)
        val nextWorld = world.copy(safari = after.park, safariFamilies = after.families, safariLive = nextLive)
        if (nextWorld == world) data else data.copy(world = nextWorld)
    }
}

fun GameStore.safariGates(open: Boolean) = update { data ->
    val world = data.world
    val live = world.safariLive?.migrated() ?: return@update data
    if (open && world.safariFamilies.isNullOrEmpty()) return@update data
    data.copy(world = world.copy(safariLive = live.copy(open = open, admission = SafariAdmission.SIGHTSEEING)))
}

fun GameStore.safariGates(open: Boolean, admission: SafariAdmission) = update { data ->
    val world = data.world
    val live = world.safariLive?.migrated() ?: return@update data
    if (open && world.safariFamilies.isNullOrEmpty()) return@update data
    data.copy(world = world.copy(safariLive = live.copy(open = open, safariPass = admission != SafariAdmission.SIGHTSEEING, admission = SafariAdmission.SIGHTSEEING)))
}

fun GameStore.safariPass(enabled: Boolean) = update { data ->
    val world = data.world
    val live = world.safariLive?.migrated() ?: return@update data
    data.copy(world = world.copy(safariLive = live.copy(safariPass = enabled, admission = SafariAdmission.SIGHTSEEING)))
}

fun GameStore.safariDismissReport() = update { data ->
    val world = data.world
    val live = world.safariLive ?: return@update data
    data.copy(world = world.copy(safariLive = live.copy(lastReport = null)))
}

fun GameStore.safariTend(plot: Int, care: SafariCare) = update { data ->
    val world = data.world
    val families = world.safariFamilies ?: return@update data
    val live = (world.safariLive ?: SafariLive()).migrated()
    val after = SafariContinuous.tend(SafariProgress(world.safari, families, live), plot, care)
    data.copy(world = world.copy(safari = after.park, safariFamilies = after.families))
}

fun GameStore.safariDesignate(plot: Int, index: Int, available: Boolean) = update { data ->
    val world = data.world
    val families = world.safariFamilies ?: return@update data
    val family = families[plot] ?: return@update data
    data.copy(world = world.copy(safariFamilies = families + (plot to SafariFamilies.designate(family, index, available))))
}

fun GameStore.safariEvolve(plot: Int, index: Int, species: Int) = update { data ->
    val world = data.world
    val families = world.safariFamilies ?: return@update data
    val family = families[plot] ?: return@update data
    data.copy(world = world.copy(safariFamilies = families + (plot to SafariFamilies.evolve(family, index, species))))
}

internal fun legacyMigration(park: SafariPark, live: SafariLive, now: Long): Pair<SafariPark, SafariLive> = migrateLegacy(park, live, now)
