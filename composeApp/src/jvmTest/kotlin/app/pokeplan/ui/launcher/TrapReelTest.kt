package app.pokeplan.ui.launcher

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.UiThread
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import app.pokeplan.app.grantPokemon
import org.junit.Rule

class TrapReelTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock {
        override fun nowMillis() = 1_797_336_000_000L
    }

    @Test
    fun trapReel() {
        val only = System.getProperty("trapReel.only")?.takeIf { it.isNotBlank() }?.split(',')?.map { it.trim().uppercase() }
        FloorTrap.entries.filter { only == null || it.name in only }.forEach { trap ->
            val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25) }
            listOf(133, 1, 4, 7, 152).forEach { store.grantPokemon(it, "test") }
            val model = AppModel(store)
            val laid: (DungeonFloor) -> DungeonFloor = { floor ->
                val cells = floor.rooms.flatMap { it.cells }.filter { (it.x + it.y) % 2 == 0 && it != floor.stairs }
                floor.withTraps(cells.associateWith { trap })
            }
            val scene = ImageComposeScene(width = 540, height = 720, density = Density(1.5f, 1f)) {
                Town(model, "drenched-bluff", active = true, onMenu = {}, modifier = Modifier.fillMaxSize(), size = 6, interactive = true, floorEdit = laid)
            }
            val dir = File("build/trap-reel/${trap.name.lowercase()}").apply { deleteRecursively(); mkdirs() }
            var nanos = 0L
            repeat(20) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(20) }
            repeat(125) { i ->
                File(dir, "f%04d.png".format(i)).writeBytes(scene.render(nanos).encodeToData(EncodedImageFormat.PNG)!!.bytes)
                nanos += 80_000_000
                Thread.sleep(80)
            }
            scene.close()
            assertTrue(dir.listFiles()!!.size == 125, "${trap.name}: frames missing")
        }
    }
}
