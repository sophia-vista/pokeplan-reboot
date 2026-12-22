package app.pokeplan.ui.launcher

import app.pokeplan.mint.TxType
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.care.CareSection
import app.pokeplan.ui.mint.MintSection

/**
 * What a side-panel target asks of the module it opens, once the app has moved to the target's place (`FEATURES/LAUNCHER.md` 8.5).
 * The module's own screen does the work and its own locks still apply; this only sets where the screen starts.
 */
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
