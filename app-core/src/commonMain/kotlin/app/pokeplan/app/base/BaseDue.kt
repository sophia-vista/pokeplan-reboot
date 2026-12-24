package app.pokeplan.app.base

import app.pokeplan.base.BaseData
import app.pokeplan.base.BaseRules
import app.pokeplan.base.DueState
import kotlinx.datetime.LocalDate

data class DueWork(val key: String, val title: String)

private const val CHORE = "chore:"
private const val UPKEEP = "upkeep:"

fun dueWork(data: BaseData, today: LocalDate, first: kotlinx.datetime.DayOfWeek): List<DueWork> =
    BaseRules.attention(BaseRules.views(data, today, first)).map { DueWork(CHORE + it.chore.id, it.chore.title) } +
        BaseRules.schedules(data, today).filter { it.state == DueState.OVERDUE || it.state == DueState.DUE }.map { DueWork(UPKEEP + it.schedule.id, it.schedule.title) }

fun BaseStore.finishDue(key: String): Boolean {
    if (dueWork(data, today, weekStart).none { it.key == key }) return false
    return if (key.startsWith(CHORE)) complete(key.removePrefix(CHORE)).record != null
    else completeMaintenance(key.removePrefix(UPKEEP)).record != null
}
