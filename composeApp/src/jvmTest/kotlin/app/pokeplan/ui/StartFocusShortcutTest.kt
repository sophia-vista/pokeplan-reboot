package app.pokeplan.ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import app.pokeplan.app.plan.startFocus
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

class StartFocusShortcutTest {
    @get:Rule val uiThread = UiThread()
    private val clock = Clock { 1_700_000_000_000L }

    private fun store() = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() }

    @Test
    fun startsTheLastLengthAndNeverDeepFocus() {
        val store = store()
        store.changeSettings { it.copy(defaultFocusMinutes = 45, deepFocus = true) }
        val model = AppModel(store)
        model.startFocusRequested = true
        model.startRequestedFocus()
        val session = store.data.focus!!
        assertEquals(45 * 60_000L, session.durationMillis)
        assertFalse(session.deepFocus)
        assertFalse(model.startFocusRequested)
    }

    @Test
    fun leavesARunningSessionAlone() {
        val store = store()
        val running = store.startFocus(10, deepFocus = false)
        val model = AppModel(store)
        model.startFocusRequested = true
        model.startRequestedFocus()
        assertEquals(running.id, store.data.focus!!.id)
    }

    @Test
    fun aColdStartFromTheShortcutStartsTheSession() {
        val storage = MemoryStorage(GameStore.json.encodeToString(AppData.serializer(), store().data))
        var seen: AppData? = null
        val scene = ImageComposeScene(width = 540, height = 1080, density = Density(1.5f)) {
            App(storage, focusTab = true, start = Place.FOCUS, startFocusNow = true, onDataChanged = { seen = it })
        }
        try {
            var nanos = 0L
            repeat(60) { scene.render(nanos).close(); nanos += 50_000_000 }
        } finally {
            scene.close()
        }
        assertEquals(25 * 60_000L, seen?.focus?.durationMillis)
    }
}
