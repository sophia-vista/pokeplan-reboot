package app.pokeplan.app.plan

import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.reward.Reward
import app.pokeplan.plan.PlanInsights
import app.pokeplan.plan.Streaks
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskList
import app.pokeplan.plan.TaskRules
import app.pokeplan.plan.TaskState
import app.pokeplan.plan.TaskViews
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import app.pokeplan.core.reward.link
import app.pokeplan.app.GameStore.Companion.WELCOME_BACK_BERRIES
import app.pokeplan.app.GameStore.Companion.WELCOME_BACK_RARE_CANDIES
import app.pokeplan.app.log
import app.pokeplan.app.noted
import app.pokeplan.app.GameStore
import app.pokeplan.app.AppData
import app.pokeplan.app.Counters

fun GameStore.reopen(id: String) {
    val task = data.tasks.firstOrNull { it.id == id } ?: return
    val link = task.link?.takeIf { task.ownedElsewhere }
    if (link != null) {
        if (task.state == TaskState.DONE || task.state == TaskState.WONT_DO) linkOwners[link.kind]?.undo(link)
        return
    }
    update { d -> d.copy(tasks = d.tasks.map { if (it.id == id) TaskRules.reopen(it) else it }) }
}

val GameStore.activeLists: List<TaskList> get() = data.lists.filter { !it.archived }

fun GameStore.oldestOpenTask(): Task? = data.tasks.filter { it.isOpen && it.seriesId == null }.minByOrNull { it.createdAtMillis }

internal val GameStore.lastActive: LocalDate? get() = data.activeDays.maxOrNull()

fun GameStore.welcomeBackDue(): Boolean {
    val last = lastActive ?: return false
    return Streaks.welcomeBack(last, streakDay) && !Counters.WELCOME.isSet(data.counters, last)
}

fun GameStore.claimWelcomeBack(): List<Reward> {
    if (!welcomeBackDue()) return emptyList()
    return commit { d ->
        val last = lastActive?.takeIf { welcomeBackDue() } ?: return@commit d to emptyList<Reward>()
        val berry = Items.randomBerry(rng)
        val rewards = listOf(Reward.ItemDrop(Items.RARE_CANDY, WELCOME_BACK_RARE_CANDIES), Reward.ItemDrop(berry, WELCOME_BACK_BERRIES))
        var bag = d.player.inventory
        var coins = d.player.coins
        listOf(Items.RARE_CANDY to WELCOME_BACK_RARE_CANDIES, berry to WELCOME_BACK_BERRIES).forEach { (item, n) ->
            bag.addCapped(item, n).let { (b, over) -> bag = b; coins += over }
        }
        val counters = Counters.WELCOME.set(d.counters, last, 1)
        noted(d, log("Welcome back", rewards, d.copy(counters = counters, player = d.player.copy(inventory = bag, coins = coins))), "plan:welcome:${last.toEpochDays()}", "PLAN", "absence:${last.toEpochDays()}", "welcome-back", nowMillis) to rewards
    }
}

fun GameStore.toggleRestDay(date: LocalDate): Boolean {
    fun allowed(d: AppData) = date in d.restDays || Streaks.canAddRestDays(d.restDays, setOf(date))
    if (!allowed(data)) return false
    return commit { d ->
        when {
            date in d.restDays -> d.copy(restDays = d.restDays - date) to true
            allowed(d) -> d.copy(restDays = d.restDays + date) to true
            else -> d to false
        }
    }
}

fun GameStore.wheel(days: Int = 7): PlanInsights.Wheel =
    PlanInsights.balanceWheel(data.tasks, data.focusHistory, today.minus(DatePeriod(days = days - 1)), today, zone)

fun GameStore.trend(weeks: Int = 6): List<PlanInsights.WeekPoint> = PlanInsights.weeklyTrend(
    data.tasks, data.focusHistory, weeks, today, zone, firstDayOfWeek,
)

fun GameStore.doneToday(): Int = data.tasks.count { it.state == TaskState.DONE && (it.completedAtMillis ?: 0L) >= startOfTodayMillis }

fun GameStore.todayTasks(): List<Task> = TaskViews.today(data.tasks.filter { it.state != TaskState.DELETED }, now)

fun GameStore.openTodayTasks(): List<Task> {
    val pending = data.pending.map { it.original.id }.toSet()
    return todayTasks().filter { it.id !in pending }
}
