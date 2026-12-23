package app.pokeplan.core.pokemon

import kotlinx.serialization.Serializable

@Serializable
data class TeamGrowth(val day: Long, val week: Long, val fromDays: Int = 0, val fromEvents: Int = 0) {
    val earned: Int get() = fromDays + fromEvents
}

object TeamRules {
    const val DAILY_XP = 8
    const val MEMORY_XP = 20
    const val MILESTONE_XP = 80
    const val WEEKLY_CAP_XP = 160
    const val MAX_CATCH_UP_DAYS = 3650L

    fun weekOf(day: Long): Long = day - (day + 3).mod(7L)

    fun start(today: Long): TeamGrowth = TeamGrowth(today, weekOf(today))

    fun thisWeek(growth: TeamGrowth, today: Long): TeamGrowth = if (growth.week == weekOf(today)) growth else TeamGrowth(growth.day, weekOf(today))

    fun settle(growth: TeamGrowth, today: Long, milestones: Set<Long> = emptySet()): Pair<TeamGrowth, Int> {
        if (today <= growth.day) return growth to 0
        var current = growth
        var total = 0
        for (day in maxOf(growth.day + 1, today - MAX_CATCH_UP_DAYS)..today) {
            current = thisWeek(current, day)
            val trickle = minOf(DAILY_XP, WEEKLY_CAP_XP - current.earned)
            current = current.copy(fromDays = current.fromDays + trickle)
            val milestone = if (day in milestones) minOf(MILESTONE_XP, WEEKLY_CAP_XP - current.earned) else 0
            current = current.copy(day = day, fromEvents = current.fromEvents + milestone)
            total += trickle + milestone
        }
        return current to total
    }

    fun memory(growth: TeamGrowth, today: Long): Pair<TeamGrowth, Int> {
        val current = thisWeek(growth, today)
        val points = minOf(MEMORY_XP, WEEKLY_CAP_XP - current.earned)
        return current.copy(fromEvents = current.fromEvents + points) to points
    }
}
