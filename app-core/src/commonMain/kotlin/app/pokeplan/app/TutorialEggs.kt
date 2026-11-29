package app.pokeplan.app

import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.PartyIds

/** The first egg a tutorial pays: where it comes from, which party it joins and how the log names it. */
internal data class TutorialEgg(val region: Region, val party: String, val how: Origin.How, val logPrefix: String)

/** Which tutorials are offered and what each pays; the store only runs the reward engine and saves the result. */
internal object TutorialEggs {
    fun offered(
        data: AppData, id: String,
        careBreaks: Int = 0, healActivities: Int = 0, mintRecords: Int = 0, homeRecords: Int = 0, linkRecords: Int = 0,
    ): Boolean = data.onboarded && id !in data.tutorials && when (id) {
        Tutorials.PLAN_FOCUS -> data.focusHistory.none { it.completed }
        Tutorials.CARE_BREATH -> careBreaks == 0
        Tutorials.HEAL_WALK -> healActivities == 0
        Tutorials.MINT_TALLY -> mintRecords == 0
        Tutorials.BASE_TIDY -> homeRecords == 0
        Tutorials.LINK_POSTCARD -> linkRecords == 0
        else -> false
    }

    fun eggFor(data: AppData, id: String): TutorialEgg? = when (id) {
        Tutorials.PLAN_FOCUS -> TutorialEgg(data.settings.region.open, PartyIds.PLAN, Origin.How.FOCUS_EGG, "")
        Tutorials.CARE_BREATH -> TutorialEgg(Region.CARE, PartyIds.CARE, Origin.How.CARE_EGG, GameStore.CARE_LOG_PREFIX)
        Tutorials.HEAL_WALK -> TutorialEgg(Region.HEAL, PartyIds.HEAL, Origin.How.FIELD_EGG, GameStore.HEAL_LOG_PREFIX)
        Tutorials.MINT_TALLY -> TutorialEgg(Region.MINT, PartyIds.MINT, Origin.How.LEDGER_EGG, GameStore.MINT_LOG_PREFIX)
        Tutorials.BASE_TIDY -> TutorialEgg(Region.BASE, PartyIds.BASE, Origin.How.HABITAT_EGG, GameStore.BASE_LOG_PREFIX)
        Tutorials.LINK_POSTCARD -> TutorialEgg(Region.LINK, PartyIds.LINK, Origin.How.POSTCARD_EGG, GameStore.LINK_LOG_PREFIX)
        else -> null
    }
}
