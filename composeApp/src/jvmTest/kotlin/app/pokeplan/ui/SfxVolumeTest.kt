package app.pokeplan.ui

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SfxVolumeTest {
    private val store = GameStore(MemoryStorage(), object : Clock { override fun nowMillis() = 1_790_000_000_000L })

    private fun heard(play: AppModel.() -> Unit): List<Pair<Sfx, Float>> {
        val out = mutableListOf<Pair<Sfx, Float>>()
        val player = object : CryPlayer {
            override fun play(speciesId: Int, volume: Float) = Unit

            override fun effect(sound: Sfx, volume: Float) {
                out += sound to volume
            }
        }
        AppModel(store, cries = player).play()
        return out
    }

    private fun share(sound: Sfx, play: AppModel.() -> Unit): Float {
        return heard(play).single().second / (store.data.settings.effectsLevel * Loudness.effect(sound))
    }

    @Test
    fun menuSoundsAreQuietWhoeverPlaysThem() {
        Sfx.entries.filter { it.part == SfxPart.MENU }.forEach { sound ->
            assertEquals(TAP_GAIN, share(sound) { tap(sound) }, 0.001f, sound.name)
            assertEquals(TAP_GAIN, share(sound) { effect(sound) }, 0.001f, sound.name)
        }
    }

    @Test
    fun resultsPlayAtNormalVolumeEvenFromATap() {
        Sfx.entries.filter { it.part == SfxPart.RESULT }.forEach { sound ->
            assertEquals(1f, share(sound) { tap(sound) }, 0.001f, sound.name)
            assertEquals(1f, share(sound) { effect(sound) }, 0.001f, sound.name)
        }
        assertTrue(listOf(Sfx.MISSION_SUCCESS, Sfx.ITEM_GET, Sfx.STAIRS_DOWN, Sfx.LEVEL_UP, Sfx.TO_PC, Sfx.GOOD_MARK, Sfx.CONTEST_LOST).all { it.part == SfxPart.RESULT })
    }

    @Test
    fun menusNeverPlayAResultSound() {
        val menu = Regex("(?:sound = |\\bui\\()(?:app\\.pokeplan\\.ui\\.)?Sfx\\.([A-Z_]+)")
        val used = File("src/commonMain/kotlin").walk().filter { it.extension == "kt" }.flatMap { file -> menu.findAll(file.readText()).map { file.name to Sfx.valueOf(it.groupValues[1]) } }.toList()
        assertTrue(used.size > 10)
        assertEquals(emptyList(), used.filter { it.second.part == SfxPart.RESULT })
    }

    @Test
    fun aTouchSoundIsQuietAsATapAndNormalWhenItMarksSomethingDone() {
        assertEquals(TAP_GAIN, share(Sfx.SELECT) { tap(Sfx.SELECT) }, 0.001f)
        assertEquals(1f, share(Sfx.SELECT) { effect(Sfx.SELECT) }, 0.001f)
    }
}
