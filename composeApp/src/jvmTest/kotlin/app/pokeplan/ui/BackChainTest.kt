package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.care.CareSection
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.world.WorldSection
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import org.jetbrains.skia.EncodedImageFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class BackChainTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
    private fun model() = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() })

    private fun scene(content: @Composable () -> Unit, block: (Scene) -> Unit) {
        val scene = ImageComposeScene(width = 540, height = 1080, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { content() } }
        }
        val failed = runCatching { block(Scene(scene)) }.exceptionOrNull()
        runCatching { scene.close() }.onFailure { if (failed == null) throw it }
        failed?.let { throw it }
    }

    private class Scene(val scene: ImageComposeScene) {
        private var nanos = 0L
        fun settle(frames: Int = 40) = repeat(frames) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(2) }
        fun back() {
            val at = Offset(90f, 58f)
            scene.sendPointerEvent(PointerEventType.Press, at); settle(2)
            scene.sendPointerEvent(PointerEventType.Release, at); settle()
            scene.sendPointerEvent(PointerEventType.Exit, at); settle()
        }
        fun header(): List<Int> {
            val png = scene.render(nanos).use { frame -> frame.encodeToData(EncodedImageFormat.PNG)!!.use { it.bytes } }
            return org.jetbrains.skia.Image.makeFromEncoded(png).use { image ->
                org.jetbrains.skia.Bitmap.makeFromImage(image).use { bitmap ->
                    (0 until 120).flatMap { y -> (0 until 540 step 6).map { x -> bitmap.getColor(x, y) } }
                }
            }
        }
    }

    @Test
    fun planSectionsGoBackToTodayThenToModules() {
        for (section in PlanSection.entries) {
            val m = model().also { it.module = Module.PLAN; it.planSection = section }
            scene({ app.pokeplan.ui.screens.ModulesScreen(m, focusTab = true) {}; if (m.notesOpen) app.pokeplan.ui.plan.notes.NotesFullScreen(m) }) { s ->
                s.settle()
                s.back()
                assertNull(m.planSection, "Back from Plan's ${section.label} lands on Today")
                assertEquals(Module.PLAN, m.module)
                s.back()
                assertNull(m.module, "and Back from Today lands on Modules")
            }
        }
    }

    @Test
    fun careSectionsGoBackToTodayThenToModules() {
        for (section in CareSection.entries) {
            val m = model().also { it.module = Module.CARE; it.careSection = section }
            scene({ app.pokeplan.ui.screens.ModulesScreen(m, focusTab = true) {} }) { s ->
                s.settle()
                s.back()
                assertNull(m.careSection, "Back from Care's ${section.label} lands on Care's Today")
                assertEquals(Module.CARE, m.module)
                s.back()
                assertNull(m.module, "and Back from Care's Today lands on Modules")
            }
        }
    }

    @Test
    fun worldSectionsGoBackToTheWorldMenuThenToModules() {
        for (section in WorldSection.entries) {
            val m = model().also { it.module = Module.WORLD; it.worldSection = section }
            scene({ app.pokeplan.ui.screens.ModulesScreen(m, focusTab = true) {} }) { s ->
                s.settle()
                s.back()
                if (section == WorldSection.SHOP) {
                    assertEquals(WorldSection.TOWN, m.worldSection, "Back from the shop lands on the town")
                    s.settle()
                    s.back()
                }
                if (section == WorldSection.ALL_TEAMS) {
                    assertEquals(WorldSection.TEAMS, m.worldSection, "Back from All teams lands on Teams")
                    s.settle()
                    s.back()
                }
                if (section in listOf(WorldSection.RAID, WorldSection.RESCUE, WorldSection.DIVE, WorldSection.UNDERGROUND, WorldSection.SAFARI, WorldSection.AVENUE, WorldSection.MAISON, WorldSection.PELAGO, WorldSection.STADIUM, WorldSection.VILLAGE, WorldSection.ACE, WorldSection.CONTESTS, WorldSection.ATHLON)) {
                    assertEquals(WorldSection.EXPLORE, m.worldSection, "Back from ${section.label} lands on the map")
                    s.settle()
                    s.back()
                }
                assertNull(m.worldSection, "Back from World's ${section.label} lands on World's menu")
                assertEquals(Module.WORLD, m.module)
                s.back()
                assertNull(m.module, "and Back from World's menu lands on Modules")
            }
        }
    }

    @Test
    fun pokemonSectionsGoBackToThePokemonMenu() {
        val menu = model().let { m -> var h: List<Int> = emptyList(); scene({ app.pokeplan.ui.pokemon.CollectionScreen(m, startSection = -1) }) { s -> s.settle(); h = s.header() }; h }
        for (i in 0..4) {
            val m = model()
            scene({ app.pokeplan.ui.pokemon.CollectionScreen(m, startSection = i) }) { s ->
                s.settle()
                val inside = s.header()
                assertTrue(inside != menu, "section $i shows its own header")
                s.back()
                assertEquals(menu, s.header(), "Back from Pokémon section $i shows the Pokémon menu")
            }
        }
    }

    @Test
    fun meSectionsGoBackToTheMeMenu() {
        fun headerOf(start: Int) = model().let { m -> var h: List<Int> = emptyList(); scene({ app.pokeplan.ui.screens.MeScreen(m, startSection = start) }) { s -> s.settle(); h = s.header() }; h }
        val menu = headerOf(-1)
        for (i in listOf(0, 4, 5, 6, 7, 8)) {
            val m = model()
            scene({ app.pokeplan.ui.screens.MeScreen(m, startSection = i) }) { s ->
                s.settle()
                assertTrue(s.header() != menu, "section $i shows its own header")
                s.back()
                assertEquals(menu, s.header(), "Back from Me section $i shows the Me page")
            }
        }
        val helpAndAbout = headerOf(0)
        for (i in listOf(1, 9, 10)) {
            val m = model()
            scene({ app.pokeplan.ui.screens.MeScreen(m, startSection = i) }) { s ->
                s.settle()
                s.back()
                assertEquals(helpAndAbout, s.header(), "Back from Me section $i shows Help and about")
                s.back()
                assertEquals(menu, s.header(), "and Back again shows the Me page")
            }
        }
    }

    @Test
    fun aTabKeepsItsSectionWhenAnotherTabIsShown() {
        val m = model()
        val tab = mutableStateOf(0)
        var first = true
        scene({
            val start = if (first) 0 else -1
            app.pokeplan.ui.screens.ScreenSwitch(tab.value) { t ->
                if (t == 0) app.pokeplan.ui.screens.MeScreen(m, startSection = start) else Box(Modifier.fillMaxSize())
            }
        }) { s ->
            s.settle()
            val opened = s.header()
            first = false
            tab.value = 1; s.settle()
            tab.value = 0; s.settle()
            assertEquals(opened, s.header(), "Me still shows Help and about after another tab was open")
        }
    }

    @Test
    fun thePokemonTabKeepsItsSectionWhenAnotherTabIsShown() {
        val m = model()
        val tab = mutableStateOf(0)
        var first = true
        scene({
            val start = if (first) 2 else -1
            app.pokeplan.ui.screens.ScreenSwitch(tab.value) { t ->
                if (t == 0) app.pokeplan.ui.pokemon.CollectionScreen(m, startSection = start) else Box(Modifier.fillMaxSize())
            }
        }) { s ->
            s.settle()
            val dex = s.header()
            first = false
            tab.value = 1; s.settle()
            tab.value = 0; s.settle()
            assertEquals(dex, s.header(), "the Pokémon tab still shows the Pokédex after another tab was open")
        }
    }

    @Test
    fun aTownFacilityGoesBackToTheTownBeforeLeavingTheSection() {
        val m = model().also { it.module = Module.WORLD; it.worldSection = WorldSection.TOWN }
        app.pokeplan.ui.world.townPageToOpen = "CAFE"
        try {
            scene({ app.pokeplan.ui.screens.ModulesScreen(m, focusTab = true) {} }) { s ->
                s.settle()
                s.back()
                assertEquals(WorldSection.TOWN, m.worldSection, "the header's Back from the Café lands on the town")
                s.back()
                assertNull(m.worldSection, "and Back from the town leaves the section")
            }
        } finally {
            app.pokeplan.ui.world.townPageToOpen = null
        }
    }

}
