package app.pokeplan.app.plan

import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.reward.CandyType
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.reward.Feature
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.core.reward.Reward
import app.pokeplan.plan.MiniQuest
import app.pokeplan.plan.MiniQuests
import app.pokeplan.plan.Streaks
import app.pokeplan.plan.toEpochMillis
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import app.pokeplan.app.GameStore.Companion.MINI_QUEST_SOURCE
import app.pokeplan.app.log
import app.pokeplan.app.noted
import app.pokeplan.app.GameStore
import app.pokeplan.app.Counters
import app.pokeplan.app.ModulesInUse

fun GameStore.miniQuests(): List<MiniQuest> {
    val hidden = ModulesInUse.hidden(data.settings.hiddenModules)
    return MiniQuests.withRecords(
        streakDay, rerolled = Counters.MINI_QUEST_REROLL.isSet(data.counters, streakDay), hidden = hidden,
        records = miniQuestPicks().filter { it.first !in hidden }.map { MiniQuests.recordQuest(it.first, it.second) },
    )
}

fun GameStore.miniQuestPicks(): List<Pair<String, String>> {
    val prefix = "mq-pick-$streakDay-"
    return data.counters.entries.filter { it.key.startsWith(prefix) }.sortedBy { it.value }.map { it.key.removePrefix(prefix).substringBefore('=') to it.key.substringAfter('=') }
}

fun GameStore.miniQuestDone(id: String): Boolean = Counters.MINI_QUEST.isSet(data.counters, streakDay, id)

fun GameStore.canRerollMiniQuests(): Boolean = !Counters.MINI_QUEST_REROLL.isSet(data.counters, streakDay) && miniQuests().let { quests -> quests.any { it.from == null } && quests.none { miniQuestDone(it.id) } }

fun GameStore.rerollMiniQuests() {
    if (!canRerollMiniQuests()) return
    update { d -> d.copy(counters = Counters.MINI_QUEST_REROLL.set(d.counters, streakDay, 1)) }
}

fun GameStore.completeMiniQuest(id: String): Boolean {
    fun open() = miniQuests().takeIf { quests -> quests.any { it.id == id } && !miniQuestDone(id) }
    if (open() == null) return false
    return commit { d ->
        val quests = open() ?: return@commit d to false
        val day = streakDay
        val berry = Items.randomBerry(rng)
        val allDone = quests.all { it.id == id || miniQuestDone(it.id) }
        val berries = 1 + if (allDone) MiniQuests.ALL_THREE_BONUS_BERRIES else 0
        val candies = MiniQuests.RARE_CANDIES + if (allDone) MiniQuests.ALL_THREE_BONUS_CANDIES else 0
        val counters = Counters.MINI_QUEST.set(d.counters, day, 1, detail = id)
        val (withBerry, berryOverflow) = d.player.inventory.addCapped(berry, berries)
        val (bag, candyOverflow) = withBerry.addCapped(Items.RARE_CANDY, candies)
        noted(d, log(MINI_QUEST_SOURCE, listOf(Reward.ItemDrop(berry, berries), Reward.Candies(CandyType.RARE, candies)), d.copy(
            counters = counters, player = d.player.copy(inventory = bag, coins = d.player.coins + berryOverflow + candyOverflow),
        ), seen = true), "plan:quest:${day.toEpochDays()}:$id", "PLAN", id, "mini-quest", nowMillis) to true
    }
}

internal fun GameStore.meetMiniQuest(module: LifeModule, kind: String) {
    if (!TrainerRank.isVisible(Feature.MINI_QUESTS, data.player.trainerPoints)) return
    miniQuests().filter { it.record?.let { r -> r.module == module.name && kind in r.kinds } == true }.forEach { completeMiniQuest(it.id) }
}

fun GameStore.miniQuestRewards(): List<Reward> {
    val since = LocalDateTime(streakDay, kotlinx.datetime.LocalTime(Streaks.ROLLOVER_HOUR, 0)).toEpochMillis(zone)
    return data.rewardLog.filter { it.source == MINI_QUEST_SOURCE && it.atMillis >= since }.flatMap { it.rewards }
}
