package app.pokeplan.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.world.GameSession
import kotlinx.coroutines.awaitCancellation
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class GameSessionTest {
    @get:Rule val uiThread = UiThread()
    @Test
    fun aGameWakesPausesAndLeavesWithItsNewestState() {
        val model = AppModel(GameStore(MemoryStorage(), object : Clock { override fun nowMillis() = 1_760_000_000_000L }))
        var foreground by mutableStateOf(true)
        var shown by mutableStateOf(true)
        var turn by mutableStateOf(1)
        val log = mutableListOf<String>()
        val scene = ImageComposeScene(width = 10, height = 10) {
            val now = turn
            if (shown) GameSession(model, foreground, save = { log += "save $now" }, leave = { log += "leave $now" }) {
                log += "awake"
                try { awaitCancellation() } finally { log += "asleep" }
            }
        }
        var nanos = 0L
        fun settle() {
            Snapshot.sendApplyNotifications()
            repeat(3) { scene.render(nanos).close(); nanos += 16_666_667L }
        }
        settle()
        assertEquals(true, model.playing)
        assertEquals(listOf("awake"), log)
        turn = 2
        settle()
        foreground = false
        settle()
        assertEquals(listOf("awake", "asleep", "save 2"), log)
        assertEquals(true, model.playing)
        foreground = true
        turn = 3
        settle()
        shown = false
        settle()
        assertEquals(listOf("awake", "asleep", "save 2", "awake"), log.take(4))
        assertEquals(setOf("asleep", "leave 3"), log.drop(4).toSet())
        assertEquals(6, log.size)
        assertEquals(false, model.playing)
        scene.close()
    }
}
