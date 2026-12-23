package app.pokeplan

import app.pokeplan.app.AppData
import app.pokeplan.app.Settings
import app.pokeplan.core.dex.Region
import app.pokeplan.plan.FocusEvent
import app.pokeplan.plan.FocusRules
import app.pokeplan.reminders.FocusQuiet
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FocusQuietTest {
    private val session = FocusRules.start("f", 25, 0, false, Region.PLAN, null)

    @Test
    fun theModeIsWantedOnlyWhileAChosenSessionRuns() {
        val on = AppData(focus = session, settings = Settings(focusSilence = true))
        assertTrue(FocusQuiet.wanted(on, 60_000))
        assertFalse(FocusQuiet.wanted(on.copy(settings = Settings()), 60_000))
        assertFalse(FocusQuiet.wanted(on.copy(focus = session.apply(FocusEvent.EmergencyPauseStarted, 60_000)), 90_000))
        assertFalse(FocusQuiet.wanted(on, 26 * 60_000))
        assertFalse(FocusQuiet.wanted(on.copy(focus = null), 0))
    }
}
