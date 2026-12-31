package app.pokeplan.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.util.WeakHashMap
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher

private val sceneQueues = WeakHashMap<ImageComposeScene, TestDispatcher>()

@OptIn(ExperimentalComposeUiApi::class, ExperimentalCoroutinesApi::class)
internal fun pumpedScene(width: Int, height: Int, density: Density, content: @Composable () -> Unit): ImageComposeScene {
    val queue = StandardTestDispatcher()
    val scene = ImageComposeScene(width = width, height = height, density = density, coroutineContext = queue, content = content)
    sceneQueues[scene] = queue
    return scene
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun settleScene(scene: ImageComposeScene, nanos: Long, frames: Int, step: Long = 50_000_000L): Long {
    val queue = sceneQueues[scene]
    var n = nanos
    repeat(frames) {
        queue?.scheduler?.runCurrent()
        Snapshot.sendApplyNotifications()
        scene.render(n).close()
        n += step
        queue?.scheduler?.advanceTimeBy(50L)
    }
    return n
}
