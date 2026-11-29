package app.pokeplan.app

import app.pokeplan.base.Decorations
import app.pokeplan.core.reward.PlayerState
import app.pokeplan.core.reward.RewardRules
import app.pokeplan.plan.TargetConversion
import kotlinx.datetime.LocalDate

/**
 * The one-way tidy-ups a save goes through each time it is opened or written: older shapes become the current one.
 * Pure `AppData` in, `AppData` out; the only outside facts are the clock, so [GameStore] stays about the save and its events.
 */
internal class AppDataMigrations(private val nowMillis: () -> Long, private val today: () -> LocalDate) {
    fun renameBaseLock(d: AppData): AppData =
        if ("HOME" !in d.settings.lockedModules) d else d.copy(settings = d.settings.copy(lockedModules = d.settings.lockedModules - "HOME" + "BASE"))

    fun foldPoke(before: AppData, after: AppData): AppData {
        val migrated = if (before.pokeMigration == null || after.pokeMigration == null) migratePoke(after) else after
        val earned = migrated.world.pokeEarned
        if (earned == 0) return migrated
        return migrated.copy(player = migrated.player.copy(coins = migrated.player.coins + earned), world = migrated.world.copy(pokeEarned = 0))
    }

    private fun mergeHabits(d: AppData): AppData {
        if (d.habits.isEmpty()) return d
        val known = d.series.map { it.template.id }.toSet()
        val merged = d.habits.filter { it.id !in known }.map { TaskSeries.of(it, nowMillis()) }
        return d.copy(series = d.series + merged, habits = emptyList(), legacyHabits = d.legacyHabits + d.habits, habitsMergedAtMillis = d.habitsMergedAtMillis ?: nowMillis())
    }

    private fun convertTargets(d: AppData): AppData {
        if (d.series.none { it.target != null }) return d
        return d.copy(series = d.series.map { s ->
            val target = s.target ?: return@map s
            s.copy(recurrence = TargetConversion.toRecurrence(target, s.createdOn ?: today()), target = null)
        })
    }

    private fun migratePoke(d: AppData): AppData {
        if (d.pokeMigration != null) return if (d.world.legacyPoke == 0) d else d.copy(world = d.world.copy(legacyPoke = 0))
        val total = d.player.coins + d.world.legacyPoke
        return d.copy(
            player = d.player.copy(coins = total), world = d.world.copy(legacyPoke = 0),
            pokeMigration = PokeMigration(d.player.coins, d.world.legacyPoke, nowMillis(), RewardRules.VERSION),
        )
    }

    fun tidy(d: AppData): AppData = d.copy(settings = d.settings.clamped(), player = migrateRoles(d.player)).let(::migratePoke).let(Places::resolve).let(Places::guardiansToModules).let(::mergeHabits).let(::convertTargets).let(::startDecorations)

    fun startDecorations(d: AppData): AppData =
        if (d.decorationStarters) d else d.copy(decorationStarters = true, decorations = d.decorations + Decorations.STARTERS.filter { it !in d.decorations })

    private fun migrateRoles(p: PlayerState): PlayerState {
        if (p.rolesVersion >= GameStore.ROLES_VERSION) return p
        val lead = p.buddyId?.takeIf { id -> p.party.any { it.id == id } }
        return p.copy(planLeadId = p.planLeadId ?: lead, rolesVersion = GameStore.ROLES_VERSION)
    }
}
