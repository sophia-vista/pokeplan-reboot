package app.pokeplan.ui.launcher

import app.pokeplan.mint.TxType
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.care.CareSection
import app.pokeplan.ui.mint.MintSection

fun applyPanelTarget(model: AppModel, target: PanelTarget) {
    when (target) {
        PanelTarget.ADD_TASK -> model.addTaskRequested = true
        PanelTarget.ADD_EXPENSE -> { model.mintStartType = TxType.EXPENSE; model.mintSection = MintSection.ACTIVITY }
        PanelTarget.ADD_JOURNAL -> { model.careSection = CareSection.DREAM; model.carePage = app.pokeplan.ui.care.CarePage.Write() }
        PanelTarget.CHECK_IN -> { model.careSection = CareSection.DREAM; model.carePage = app.pokeplan.ui.care.CarePage.CheckIn() }
        PanelTarget.MINT_ACTIVITY -> model.mintSection = MintSection.ACTIVITY
        PanelTarget.MINT_ACCOUNTS -> model.mintSection = MintSection.ACCOUNTS
        PanelTarget.CARE_CALM -> { model.careSection = CareSection.CALM }
        PanelTarget.START_FOCUS, PanelTarget.ALL_APPS, PanelTarget.PLAN, PanelTarget.HEAL, PanelTarget.CARE, PanelTarget.BASE,
        PanelTarget.LINK, PanelTarget.GEAR, PanelTarget.WORLD, PanelTarget.POKEMON -> {}
    }
}
