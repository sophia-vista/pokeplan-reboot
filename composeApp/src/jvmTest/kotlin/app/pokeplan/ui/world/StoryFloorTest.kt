package app.pokeplan.ui.world

import app.pokeplan.ui.launcher.townMap
import app.pokeplan.world.floor.FloorGenerator
import app.pokeplan.ui.launcher.TownCell
import app.pokeplan.world.story.SceneEvent
import app.pokeplan.world.story.SceneType
import app.pokeplan.world.story.StoryCatalog
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue

class StoryFloorTest {
    @Test
    fun everySpotInADungeonSceneIsOnTheFloor() {
        val spots = StoryCatalog.all().flatMap { it.scenes }
            .filter { it.dungeonId != null && (it.type == SceneType.DUNGEON || it.type == SceneType.CINEMATIC) }
            .flatMap { scene -> scene.events.flatMap { spotsIn(it) } }
            .filter { (x, _) -> x in 0f..10f }
        assertTrue(spots.isNotEmpty())
        for ((width, height) in listOf(360 to 640, 720 to 1440, 1080 to 2340, 1440 to 3200, 800 to 1280)) {
            val tile = 24 * (width / 240).coerceAtLeast(1)
            val cols = width / tile + 2
            val rows = height / tile + 2
            val floor = storyFloor(width.toFloat(), height.toFloat(), tile)
            val map = FloorGenerator.band(cols, rows, 7L, floor.first, floor.last - floor.first + 1).townMap()
            val shift = (cols * tile - width) / 2
            val cell = width / 10f
            val top = (height - cell * 6) / 2
            for ((x, y) in spots) {
                val column = ((x * cell).roundToInt() + shift) / tile
                val row = (top + y * cell - 1).toInt() / tile
                assertTrue(map.at(column, row) == TownCell.GROUND, "$x,$y is on a wall at ${width}x$height")
            }
        }
    }

    private fun spotsIn(event: SceneEvent): List<Pair<Float, Float>> = when (event) {
        is SceneEvent.Show -> listOf(event.x to event.y)
        is SceneEvent.Move -> event.path
        is SceneEvent.Together -> event.events.flatMap { spotsIn(it) }
        is SceneEvent.Branch -> event.events.flatMap { spotsIn(it) }
        else -> emptyList()
    }
}
