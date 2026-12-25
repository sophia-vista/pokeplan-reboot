package app.pokeplan.widgets

import android.content.Context
import app.pokeplan.app.GameStore
import app.pokeplan.app.ModulesInUse
import app.pokeplan.app.base.BaseStore
import app.pokeplan.app.base.dueWork
import app.pokeplan.app.care.CareStore
import app.pokeplan.base.EntryStatus
import app.pokeplan.baseStore
import app.pokeplan.careReadable
import app.pokeplan.careStore
import app.pokeplan.integrations.AgendaEntry
import app.pokeplan.integrations.DayAgenda
import app.pokeplan.plan.Rank
import app.pokeplan.app.plan.doneToday
import app.pokeplan.app.plan.openTodayTasks

internal const val TODAY_TASK = "task"
internal const val TODAY_ROUTINE = "routine"
internal const val TODAY_CHORE = "chore"

private const val SHOWN_ROWS = 8

internal data class TodayRow(val kind: String, val id: String, val title: String, val rank: Rank? = null, val icon: String? = null)

internal data class TodayList(val rows: List<TodayRow>, val done: Int, val total: Int, val plan: Boolean)

private fun GameStore.modulesOff(): Set<String> = data.settings.lockedModules + ModulesInUse.hidden(data.settings.hiddenModules)

internal fun todayList(context: Context, game: GameStore): TodayList {
    val off = game.modulesOff()
    val care = if ("CARE" !in off && careReadable(context)) runCatching { careStore(context, game) }.getOrNull() else null
    val base = if ("BASE" !in off) runCatching { baseStore(context, game) }.getOrNull() else null
    return todayList(game, care, base)
}

internal fun todayList(game: GameStore, care: CareStore?, base: BaseStore?): TodayList {
    val off = game.modulesOff()
    val rows = LinkedHashMap<AgendaEntry, TodayRow>()
    var done = 0

    val plan = "PLAN" !in off
    if (plan) {
        game.openTodayTasks().forEach {
            val minute = it.plannedTime?.let { t -> t.hour * 60 + t.minute }
            rows[AgendaEntry("PLAN", it.title, null, minute, TODAY_TASK, it.id)] = TodayRow(TODAY_TASK, it.id, it.title, rank = it.rank)
        }
        done += game.doneToday()
    }
    if (care != null && "CARE" !in off) {
        care.todayRoutines().forEach {
            if (it.doneOn(care.today)) done++
            else rows[AgendaEntry("CARE", it.title, null, null, TODAY_ROUTINE, it.id)] = TodayRow(TODAY_ROUTINE, it.id, it.title, icon = it.icon)
        }
    }
    if (base != null && "BASE" !in off) {
        dueWork(base.data, base.today, base.weekStart).filter { it.key.startsWith("chore:") }.forEach {
            rows[AgendaEntry("BASE", it.title, null, null, TODAY_CHORE, it.key)] = TodayRow(TODAY_CHORE, it.key, it.title)
        }
        val chores = base.data.chores.map { it.id }.toSet()
        done += base.data.entries.count { it.status == EntryStatus.DONE && it.day == base.today && it.choreId in chores }
    }

    val ordered = DayAgenda.ordered(rows.keys.toList()).mapNotNull { rows[it] }
    return TodayList(ordered.take(SHOWN_ROWS), done, done + ordered.size, plan)
}
