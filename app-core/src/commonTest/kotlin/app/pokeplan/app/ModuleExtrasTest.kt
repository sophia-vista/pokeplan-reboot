package app.pokeplan.app

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ModuleExtrasTest {
    @Test
    fun aMuteOnlyCountsWhileItsModuleIsHidden() {
        val shown = AppData(settings = Settings(mutedModules = setOf("CARE")))
        assertTrue(shown.mutedReminderModules().isEmpty())
        val hidden = shown.copy(settings = shown.settings.copy(hiddenModules = setOf("CARE")))
        assertEquals(setOf("CARE"), hidden.mutedReminderModules())
    }

    @Test
    fun boxStylesAndMutesSurviveASaveRoundTrip() {
        val data = AppData(settings = Settings(mutedModules = setOf("BASE")), pcBoxes = mapOf(2 to PcBox("Shinies", "bw07")))
        val back = Json.decodeFromString(AppData.serializer(), Json.encodeToString(AppData.serializer(), data))
        assertEquals(data.pcBoxes, back.pcBoxes)
        assertEquals(data.settings.mutedModules, back.settings.mutedModules)
    }
}
