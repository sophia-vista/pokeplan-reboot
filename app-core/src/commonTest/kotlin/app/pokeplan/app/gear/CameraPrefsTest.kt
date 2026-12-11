package app.pokeplan.app.gear

import app.pokeplan.app.CameraPrefs
import app.pokeplan.app.GameStore
import app.pokeplan.app.GearData
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** GEAR 5.24: what the Composition Camera remembers is device-only, defaulted, and changes nothing else. */
class CameraPrefsTest {
    private class FixedClock : Clock { override fun nowMillis() = 1_700_000_000_000L }

    private fun store() = GameStore(MemoryStorage(), FixedClock(), TimeZone.UTC, Random(3)).also { it.start("Sophia", 25) }

    @Test
    fun anOlderSaveWithoutTheCameraLoadsWithDefaults() {
        val g = Json { ignoreUnknownKeys = true }.decodeFromString(GearData.serializer(), "{}")
        assertEquals(CameraPrefs(), g.camera)
        assertEquals("", g.camera.template)
        assertNull(g.camera.levelLine)
        assertTrue(g.camera.suggestZoom)
        // GEAR 5.24A: feedback and the shutter sound start on, nothing extra is added to a photo, and no scene is chosen.
        assertTrue(g.camera.feedback); assertTrue(g.camera.shutterSound)
        assertEquals("OFF", g.camera.enhance)
        assertEquals(false, g.camera.location)
        assertEquals("", g.camera.scene)
    }

    @Test
    fun theChoicesRoundTripThroughTheSave() {
        val prefs = CameraPrefs(template = "spiral", orientation = 3, favourites = listOf("odds", "thirds"), shape = "R16_9", flash = "AUTO", levelLine = true, suggestZoom = false,
            feedback = false, shutterSound = false, enhance = "NIGHT", location = true, scene = "food")
        val json = Json.encodeToString(GearData.serializer(), GearData(camera = prefs))
        assertEquals(prefs, Json.decodeFromString(GearData.serializer(), json).camera)
    }

    @Test
    fun changingTheCameraTouchesNothingElseInGear() {
        val store = store()
        val before = store.data.gear
        store.changeCamera { it.copy(template = "thirds", favourites = listOf("thirds")) }
        assertEquals("thirds", store.data.gear.camera.template)
        assertEquals(before.copy(camera = store.data.gear.camera), store.data.gear)
    }
}
