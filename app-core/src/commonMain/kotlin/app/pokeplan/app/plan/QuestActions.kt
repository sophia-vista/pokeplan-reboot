package app.pokeplan.app.plan

import app.pokeplan.app.quest.Quest
import app.pokeplan.app.quest.Quests
import app.pokeplan.app.quest.Requirement
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.app.grantIn
import app.pokeplan.app.GameStore
import app.pokeplan.app.AppData
import app.pokeplan.app.QuestState

val GameStore.activeQuests: List<Quest>
    get() = data.quests.filterValues { it.completedAtMillis == null }.keys.mapNotNull(Quests::get)

val GameStore.availableQuests: List<Quest>
    get() = Quests.all.filter { it.id !in data.quests && Quests.lockedReason(it, data) == null }

fun GameStore.questProgress(quest: Quest): List<Pair<Requirement, Int>> {
    val state = data.quests[quest.id] ?: return quest.requirements.map { it to 0 }
    return quest.requirements.map { it to Quests.current(it, state, data, zone) }
}

fun GameStore.questReady(quest: Quest): Boolean {
    val state = data.quests[quest.id] ?: return false
    return state.completedAtMillis == null && Quests.isComplete(quest, state, data, zone)
}

fun GameStore.acceptQuest(id: String): Boolean {
    val quest = Quests.get(id) ?: return false
    fun open(d: AppData) = id !in d.quests && Quests.lockedReason(quest, d) == null && activeQuests.size < Quests.MAX_ACTIVE
    if (!open(data)) return false
    return commit { d ->
        if (!open(d)) d to false
        else d.copy(quests = d.quests + (id to QuestState(nowMillis, before = d.lifeDays[streakDay].orEmpty()))) to true
    }
}

fun GameStore.claimQuest(id: String): OwnedPokemon? {
    val quest = Quests.get(id) ?: return null
    if (!questReady(quest)) return null
    return commit { d ->
        if (!questReady(quest)) return@commit d to null
        val (granted, reward) = grantIn(d, quest.speciesId, "Quest: ${quest.title}")
        granted.copy(quests = granted.quests + (id to granted.quests.getValue(id).copy(completedAtMillis = nowMillis))) to reward
    }
}
