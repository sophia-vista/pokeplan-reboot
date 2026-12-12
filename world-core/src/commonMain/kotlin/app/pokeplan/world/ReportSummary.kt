package app.pokeplan.world

/** One Battling fight as the report shows it: the opposing team and whether yours won. */
data class FightLine(val opponent: String, val won: Boolean)

data class ReportSummary(
    val floors: Int = 0,
    val byDungeon: Map<String, Int> = emptyMap(),
    val xp: Int = 0,
    val poke: Int = 0,
    val memberXp: Int = 0,
    val berries: Int = 0,
    val treasure: Map<Int, Int> = emptyMap(),
    val milestones: List<Pair<String, MilestoneReward>> = emptyList(),
    val finds: List<Int> = emptyList(),
    val cleared: List<String> = emptyList(),
    val jobsDone: List<String> = emptyList(),
    val guardianFaced: Boolean = false,
    val eventsOpened: Int = 0,
    val eventsPassed: Int = 0,
    val choicesOffered: Int = 0,
    val setbacks: Int = 0,
    val retreats: List<String> = emptyList(),
    val trialsDone: List<String> = emptyList(),
    val hauls: Int = 0,
    val hauled: Map<String, Int> = emptyMap(),
    val fights: List<FightLine> = emptyList(),
    val bonusItems: List<String> = emptyList(),
) {
    val isEmpty: Boolean get() = hauls == 0 && fights.isEmpty() && floors == 0 && setbacks == 0 && retreats.isEmpty() && milestones.isEmpty() && finds.isEmpty() && jobsDone.isEmpty() && trialsDone.isEmpty() && !guardianFaced

    operator fun plus(o: ReportSummary): ReportSummary = ReportSummary(
        floors + o.floors, (byDungeon.keys + o.byDungeon.keys).associateWith { (byDungeon[it] ?: 0) + (o.byDungeon[it] ?: 0) },
        xp + o.xp, poke + o.poke, memberXp + o.memberXp, berries + o.berries,
        (treasure.keys + o.treasure.keys).associateWith { (treasure[it] ?: 0) + (o.treasure[it] ?: 0) },
        milestones + o.milestones, finds + o.finds, cleared + o.cleared, jobsDone + o.jobsDone, guardianFaced || o.guardianFaced,
        eventsOpened + o.eventsOpened, eventsPassed + o.eventsPassed, choicesOffered + o.choicesOffered,
        setbacks + o.setbacks, retreats + o.retreats, trialsDone + o.trialsDone,
        hauls + o.hauls, (hauled.keys + o.hauled.keys).associateWith { (hauled[it] ?: 0) + (o.hauled[it] ?: 0) }, fights + o.fights, bonusItems + o.bonusItems,
    )

    companion object {
        fun of(report: WorldReport, xpGained: Int, xpPerFloor: Int = 0): ReportSummary {
            var s = ReportSummary(xp = xpGained, memberXp = (report.memberFloors.values.maxOrNull() ?: 0) * xpPerFloor)
            for (e in report.events) s = when (e) {
                is WorldEvent.FloorCleared -> s.copy(floors = s.floors + 1, byDungeon = s.byDungeon + (e.dungeonId to (s.byDungeon[e.dungeonId] ?: 0) + 1))
                is WorldEvent.Poke -> s.copy(poke = s.poke + e.amount)
                is WorldEvent.Item -> if (e.itemId.startsWith("berry-")) s.copy(berries = s.berries + e.count) else s
                is WorldEvent.Treasure -> s.copy(treasure = s.treasure + (e.tier to (s.treasure[e.tier] ?: 0) + 1))
                is WorldEvent.Milestone -> s.copy(milestones = s.milestones + (e.dungeonId to e.reward))
                is WorldEvent.Found -> s.copy(finds = s.finds + e.speciesId)
                is WorldEvent.Cleared -> s.copy(cleared = s.cleared + e.dungeonId)
                is WorldEvent.MissionDone -> s.copy(jobsDone = s.jobsDone + e.missionId)
                is WorldEvent.Setback -> s.copy(setbacks = s.setbacks + 1)
                is WorldEvent.Retreat -> s.copy(retreats = s.retreats + e.dungeonId)
                is WorldEvent.ChoiceOffered -> s.copy(choicesOffered = s.choicesOffered + 1)
                is WorldEvent.FloorEvent -> if (e.userName != null) s.copy(eventsOpened = s.eventsOpened + 1) else s.copy(eventsPassed = s.eventsPassed + 1)
                is WorldEvent.Hauled -> s.copy(hauls = s.hauls + 1, hauled = e.items.fold(s.hauled) { m, id -> m + (id to (m[id] ?: 0) + 1) })
                is WorldEvent.Fought -> s.copy(
                    fights = s.fights + FightLine(e.opponent, e.won), poke = s.poke + e.poke, bonusItems = s.bonusItems + listOfNotNull(e.bonusItem),
                )
                WorldEvent.GuardianFaced, is WorldEvent.LayerGuardianFaced -> s.copy(guardianFaced = true)
                is WorldEvent.TrialDone -> s.copy(trialsDone = s.trialsDone + "${e.pokemonName}:${e.into}")
            }
            return s
        }
    }
}
