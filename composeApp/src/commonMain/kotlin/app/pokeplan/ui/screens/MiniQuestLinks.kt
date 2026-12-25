package app.pokeplan.ui.screens

import app.pokeplan.app.plan.MiniQuestStores
import app.pokeplan.app.plan.miniQuestsPicked
import app.pokeplan.app.plan.pickMiniQuests
import app.pokeplan.app.plan.tickMiniQuests
import app.pokeplan.core.reward.Feature
import app.pokeplan.plan.MiniQuest
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Place
import app.pokeplan.ui.base.BaseSection
import app.pokeplan.ui.care.CareSection
import app.pokeplan.app.plan.miniQuestPicks

private val questStores = listOf(Module.CARE, Module.HEAL, Module.MINT, Module.BASE, Module.LINK)

private fun AppModel.gives(m: Module): Boolean = uses(m) && m !in lockedModules

internal fun AppModel.miniQuestStores(): MiniQuestStores = MiniQuestStores(
    care = if (gives(Module.CARE) && careReady) care else null,
    heal = if (gives(Module.HEAL) && healReady) heal else null,
    mint = if (gives(Module.MINT) && mintReady) mint else null,
    base = if (gives(Module.BASE) && baseReady) base else null,
    link = if (gives(Module.LINK) && linkReady) link else null,
)

internal fun AppModel.miniQuestLocks(): Set<String> =
    data.settings.lockedModules + if (mintReady && mintData.settings.gate) setOf(Module.MINT.name) else emptySet()

internal suspend fun AppModel.settleMiniQuests() {
    if (!data.onboarded || !store.sees(Feature.MINI_QUESTS)) return
    val wanted = if (store.miniQuestsPicked()) store.miniQuestPicks().map { it.first }.toSet() else questStores.map { it.name }.toSet()
    questStores.filter { it.name in wanted && gives(it) }.forEach { openModule(it) }
    store.pickMiniQuests(miniQuestStores())
    store.tickMiniQuests(miniQuestStores())
}

internal fun AppModel.openMiniQuest(quest: MiniQuest, go: (Place) -> Unit) {
    when (quest.from) {
        "PLAN" -> go(Place.PLANNER)
        "CARE" -> { go(Place.CARE); careSection = CareSection.ROUTINES }
        "HEAL" -> go(Place.HEAL)
        "MINT" -> go(Place.MINT)
        "BASE" -> { go(Place.BASE); baseSection = BaseSection.CHORES }
        "LINK" -> { go(Place.LINK); app.pokeplan.ui.link.openReminders(this, dates = false) }
    }
}
