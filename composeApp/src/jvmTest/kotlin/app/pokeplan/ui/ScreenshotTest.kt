package app.pokeplan.ui

import app.pokeplan.ui.world.SendFoot
import app.pokeplan.app.grantPokemon
import app.pokeplan.app.world.athlonHeat
import app.pokeplan.app.world.athlonLeave
import app.pokeplan.app.world.athlonStart
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import app.pokeplan.app.platform.BackupAccess
import app.pokeplan.app.platform.BackupEntry
import app.pokeplan.app.platform.CalendarSource
import app.pokeplan.app.platform.CalendarWriteAccess
import app.pokeplan.app.platform.ContactSource
import app.pokeplan.app.platform.HuaweiReader
import app.pokeplan.app.platform.HuaweiReaderState
import app.pokeplan.app.platform.OffPhoneState
import app.pokeplan.app.platform.StagedBackup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import app.pokeplan.ui.launcher.limits
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.dialogueBox
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.LocalSystemTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.SystemTheme
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.plan.Rank
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import io.ktor.client.engine.mock.respond
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import app.pokeplan.app.gear.assignGearHelper
import app.pokeplan.app.gear.changeGear
import app.pokeplan.app.gear.gearFavorite
import app.pokeplan.app.gear.gearUsed
import app.pokeplan.app.gear.saveGearRates
import app.pokeplan.app.gear.setPickerOptions
import app.pokeplan.app.gear.stopwatchLap
import app.pokeplan.app.gear.stopwatchStart
import app.pokeplan.app.gear.timerAdd
import app.pokeplan.app.gear.timerStart
import app.pokeplan.app.world.worldAssign
import app.pokeplan.app.world.worldContestQuit
import app.pokeplan.app.world.worldContestSet
import app.pokeplan.app.world.worldContestStart
import app.pokeplan.app.world.worldEpisodeDone
import app.pokeplan.app.world.worldRecruit
import app.pokeplan.app.world.worldSettle
import app.pokeplan.app.world.worldStart
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.updates.UpdatePatch
import app.pokeplan.ui.updates.UpdateRelease
import app.pokeplan.app.plan.addAllDayEvent
import app.pokeplan.app.plan.addEvent
import app.pokeplan.app.plan.addList
import app.pokeplan.app.plan.addRecurring
import app.pokeplan.app.plan.addSubtask
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.archiveTasks
import app.pokeplan.app.plan.completeSubtask
import app.pokeplan.app.plan.completeTask
import app.pokeplan.app.plan.deleteTask
import app.pokeplan.app.plan.endEventOn
import app.pokeplan.app.plan.makeRepeating
import app.pokeplan.app.plan.moveToList
import app.pokeplan.app.plan.saveRepeatPreset
import app.pokeplan.app.plan.saveTaskTemplate
import app.pokeplan.app.plan.seriesOf
import app.pokeplan.app.plan.setEventCompanion
import app.pokeplan.app.plan.setEventDetails
import app.pokeplan.app.plan.setPlannedTime
import app.pokeplan.app.plan.setReminders
import app.pokeplan.app.plan.startFocus
import app.pokeplan.app.plan.tickFocus
import app.pokeplan.app.plan.updateTask
import app.pokeplan.app.plan.wontDo
import app.pokeplan.app.feedRareCandy
import app.pokeplan.app.grant
import app.pokeplan.app.grantHouse
import app.pokeplan.app.grantPokemon
import app.pokeplan.app.markRewardsSeen
import app.pokeplan.app.sendToPc
import app.pokeplan.app.setCareLead
import app.pokeplan.app.setInParty
import app.pokeplan.app.world.digCamp
import app.pokeplan.app.world.digSave
import app.pokeplan.app.world.diveCamp
import app.pokeplan.app.world.diveSave
import app.pokeplan.app.world.rescueSave
import app.pokeplan.app.world.avenueCamp
import app.pokeplan.app.world.avenueSave
import app.pokeplan.world.stockUpAll
import app.pokeplan.app.world.safariAdvance
import app.pokeplan.app.world.safariCamp
import app.pokeplan.app.world.safariConvert
import app.pokeplan.app.world.safariDesignate
import app.pokeplan.app.world.safariGates
import app.pokeplan.app.world.safariPass
import app.pokeplan.app.world.safariSave
import app.pokeplan.app.world.safariSettleAway
import app.pokeplan.app.setPlanLead
import app.pokeplan.app.transferMany
import app.pokeplan.app.slotGuardian
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ScreenshotTest {
    @get:Rule val uiThread = UiThread()
    /** The scene's clock as an `interact` block may advance it: it renders its own frames from here and leaves the new time behind. */
    private var frameNanos = 0L
    private val originalZone = java.util.TimeZone.getDefault()

    @org.junit.After
    fun restoreZone() = java.util.TimeZone.setDefault(originalZone)

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        fun collect(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::collect)
        return semanticsOwners.flatMap { collect(it.rootSemanticsNode) }
    }

    private fun render(name: String, frames: Int = 60, fontScale: Float = 1f, height: Int = 1080, width: Int = 540, density: Float = 1.5f, minBytes: Int = 5_000, timer: kotlinx.coroutines.test.TestDispatcher? = null, advanceDelays: Boolean = false, verify: (ImageComposeScene) -> Unit = {}, interact: (ImageComposeScene) -> Unit = {}, content: @Composable () -> Unit) {
        if (name in ScreenshotCompare.GOLDEN) warmImages(width, height, Density(density, fontScale), frames, content)
        val scale = Density(density, fontScale)
        val shown = @Composable { CompositionLocalProvider(LocalSystemTheme provides SystemTheme.Light) { content() } }
        val scene = if (timer == null) ImageComposeScene(width = width, height = height, density = scale) { shown() }
        else ImageComposeScene(width = width, height = height, density = scale, coroutineContext = timer) { shown() }
        try {
            var nanos = 0L
            repeat(frames) {
                timer?.scheduler?.runCurrent()
                androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
                scene.render(nanos).close()
                nanos += 50_000_000
                if (advanceDelays) requireNotNull(timer).scheduler.advanceTimeBy(50L) else Thread.sleep(20)
            }
            frameNanos = nanos
            interact(scene)
            nanos = maxOf(nanos, frameNanos)
            repeat(10) {
                timer?.scheduler?.runCurrent()
                scene.render(nanos).close()
                nanos += 50_000_000
                if (timer != null) timer.scheduler.advanceTimeBy(50L) else Thread.sleep(20)
            }
            timer?.scheduler?.runCurrent()
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            val bytes = scene.render(nanos).use { image ->
                image.encodeToData(EncodedImageFormat.PNG)!!.use { it.bytes }
            }
            verify(scene)
            File("build/screenshots/$name.png").apply { parentFile.mkdirs() }.writeBytes(bytes)
            // Golden gate: compare with the committed baseline (or write it under UPDATE_SCREENSHOTS=1). See
            // ScreenshotCompare and section 12 of docs/pokelife/ARCHITECTURE/TEST_STRATEGY.md.
            File("build/layout-problems.txt").appendText(crowdedKeys(scene, density).joinToString("") { "$name\t$it\n" })
            ScreenshotCompare.compare(name, bytes)
            assertTrue(bytes.size > minBytes, "$name drew almost nothing")
        } finally {
            scene.close()
        }
    }

    private fun warmImages(width: Int, height: Int, density: Density, frames: Int, content: @Composable () -> Unit) {
        val scene = ImageComposeScene(width = width, height = height, density = density) { CompositionLocalProvider(LocalSystemTheme provides SystemTheme.Light) { content() } }
        try {
            repeat(frames) { scene.render(it * 50_000_000L).close(); Thread.sleep(20) }
        } finally {
            scene.close()
        }
    }

    private fun env(model: AppModel, prefs: app.pokeplan.ui.launcher.LauncherPrefs = app.pokeplan.ui.launcher.LauncherPrefs(), editing: Boolean = false) = app.pokeplan.ui.launcher.WidgetEnv(
        model, fakeApps, prefs, fakeHost, null, 2, app.pokeplan.ui.launcher.TodayState(model.store.today), app.pokeplan.ui.launcher.BuddyMood(), false, editing, {}, {}, {}, {}, {}, {}, {}, {},
    )

    private val clock = object : Clock {
        var millis = System.currentTimeMillis()
        override fun nowMillis() = millis
    }

    private val seeded = kotlin.random.Random(SEED)

    private fun pinDay() {
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"))
        clock.millis = PINNED_MILLIS
    }

    private fun started(): GameStore = GameStore(MemoryStorage(), clock, rng = seeded).also { it.start("Sophia", 25); it.worldEpisodeDone(app.pokeplan.world.WorldMoments.INTRO_KEY) }.let { new -> worldOf(new) { it.copy(regions = null) } }

    private fun worldOf(store: GameStore, change: (app.pokeplan.world.WorldData) -> app.pokeplan.world.WorldData): GameStore =
        GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data.copy(world = change(store.data.world)))), clock, rng = seeded)

    @Test
    fun story() {
        val model = AppModel(started())
        val episode = app.pokeplan.world.story.StoryCatalog.all().first()
        listOf("kanto-5-cave", "kanto-4-camp", "intro-mew-1", "intro-mew-3", "intro-mew-5", "rescue-1-square", "rescue-4-absol", "explorers-1-guild", "explorers-2-morning", "explorers-6-hidden-land", "explorers-post-106-arrival", "unova-3-camp", "kalos-3-way", "alola-2-story", "galar-2-tangle", "paldea-4-camp", "hisui-3-highlands", "kanto-3-mansion", "johto-3-lake", "johto-4-beasts", "sinnoh-3-lakes").forEach { id ->
            val scene = app.pokeplan.world.story.StoryCatalog.scene(id)!!
            render("story-$id", frames = 120) { PixelTheme { app.pokeplan.ui.world.StoryPlayer(model, episode.copy(scenes = listOf(scene)), {}) } }
        }
    }

    @Test
    fun storyControls() {
        val model = AppModel(started())
        model.store.changeSettings { it.copy(storyAutoAdvance = true) }
        val episode = app.pokeplan.world.story.StoryCatalog.all().first()
        val scene = app.pokeplan.world.story.StoryCatalog.scene("kalos-3-way")!!
        render("story-auto-on", frames = 20) { PixelTheme { app.pokeplan.ui.world.StoryPlayer(model, episode.copy(scenes = listOf(scene)), {}) } }
        val lines = scene.events.filterIsInstance<app.pokeplan.world.story.SceneEvent.Say>().take(8).map { say -> app.pokeplan.ui.world.LoggedLine(say.who?.let { who -> scene.cast.first { it.id == who }.displayName.replace("{buddy}", "Eevee") }, say.text.replace("{buddy}", "Eevee").replace("{player}", "Sophia")) }
        render("story-log", frames = 30) { PixelTheme { app.pokeplan.ui.world.StoryLog(lines) {} } }
    }

    @Test
    fun pokegear() {
        pinDay()
        val store = started()
        val helper = store.grantPokemon(137, "test")
        store.assignGearHelper(app.pokeplan.core.pokemon.GearTool.CALCULATOR, helper.id)
        store.setPickerOptions(listOf("Pizza", "Sushi", "Tacos"))
        store.saveGearRates(app.pokeplan.app.GearRates("2026-10-30", mapOf("USD" to 1.0, "EUR" to 0.86, "JPY" to 152.3, "PHP" to 58.1, "GBP" to 0.75)))
        store.gearFavorite(app.pokeplan.core.pokemon.GearTool.CALCULATOR, true)
        store.gearUsed(app.pokeplan.core.pokemon.GearTool.UNITS)
        store.changeGear { it.copy(calcHistoryOn = true, calcHistory = listOf("2 + 3 × 4 = 14", "200 + 10% = 220"), pickerWeights = mapOf("Sushi" to 3), pickerHistoryOn = true, pickerHistory = listOf("Tacos"), diceHistoryOn = true, diceHistory = listOf("2d6+3: 4 + 5 + 3 = 12"), unitFavorites = listOf("length:mi>km")) }
        store.timerStart(store.timerAdd("Tea", 180_000)!!.id)
        store.timerAdd("Eggs", 600_000)
        store.stopwatchStart(); millisNow(5_000); store.stopwatchLap(); millisNow(7_300); store.stopwatchLap(); millisNow(2_000)
        val model = AppModel(store)
        render("gear-menu") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.gear.GearScreen(model) {} } } }
        app.pokeplan.core.pokemon.GearTool.entries.forEach { tool ->
            render("gear-xl-${tool.name.lowercase()}", height = 1700, fontScale = 1.3f) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.gear.GearScreen(model, start = tool) {} } } }
        }
    }

    private class PicturedCamera : app.pokeplan.ui.gear.CameraHost {
        override fun hasCamera() = true
        override fun granted() = true
        override fun ask(then: (Boolean) -> Unit) = then(true)
        override fun openSettings() {}
        override fun view(uri: String) {}
        override fun thumbnail(uri: String, size: Int) = androidx.compose.ui.graphics.ImageBitmap(size, size)

        @androidx.compose.runtime.Composable
        override fun Viewfinder(
            settings: app.pokeplan.ui.gear.CameraSettings, modifier: Modifier,
            onController: (app.pokeplan.ui.gear.CameraController?) -> Unit, onStatus: (app.pokeplan.ui.gear.CameraStatus) -> Unit,
        ) {
            androidx.compose.runtime.LaunchedEffect(Unit) {
                onController(object : app.pokeplan.ui.gear.CameraController {
                    override fun setZoom(ratio: Float) {}
                    override fun setFlash(mode: app.pokeplan.ui.gear.CameraFlash) {}
                    override fun focus(x: Float, y: Float) {}
                    override fun setExposure(index: Int) {}
                    override fun capture(done: (app.pokeplan.ui.gear.PhotoSaved?, String?) -> Unit) = done(app.pokeplan.ui.gear.PhotoSaved("Pictures", "test://photo"), null)
                    override fun setFeedback(haptics: Boolean, sound: Boolean) {}
                    override fun feedback(effect: app.pokeplan.ui.gear.CameraEffect) {}
                    override fun setLocation(on: Boolean, result: (Boolean) -> Unit) {}
                })
                onStatus(app.pokeplan.ui.gear.CameraStatus(zoomMin = 0.6f, zoomMax = 5f, hasFlash = true, ready = true, enhancements = listOf(app.pokeplan.ui.gear.CameraEnhance.HDR)))
            }
            Box(modifier.background(androidx.compose.ui.graphics.Color(0xFF3A4A3A)))
        }
    }

    @Test
    fun compositionCamera() {
        val host = PicturedCamera()
        val prefs = app.pokeplan.app.CameraPrefs(template = app.pokeplan.ui.gear.CompositionGuides.strip(app.pokeplan.ui.gear.GuideFilter.FOOD, emptyList()).first().id, scene = "food")
        var shot = false
        render("camera", height = 1200, interact = { scene -> if (!shot) { shot = true; tap(scene, 270f, 1059f) } }) { app.pokeplan.ui.gear.CameraScreen(host, prefs, {}, null, false, true, false, {}, false) }
        for ((name, x, y) in listOf(Triple("camera-settings", 492f, 48f), Triple("camera-guides", 270f, 1170f))) {
            var tapped = false
            render(name, height = 1200, interact = { scene -> if (!tapped) { tapped = true; tap(scene, x, y) } }) { app.pokeplan.ui.gear.CameraScreen(host, prefs, {}, null, false, true, false, {}, false) }
        }
        val model = AppModel(started(), camera = host)
        render("camera-in-gear") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.gear.GearScreen(model, start = app.pokeplan.core.pokemon.GearTool.COMPOSITION) {} } } }
        render("camera-xl", fontScale = 1.3f) { app.pokeplan.ui.gear.CameraScreen(host, prefs, {}, null, false, true, false, {}, false) }
    }

    private fun millisNow(plus: Long) { clock.millis += plus }

    @Test
    fun reactionsAndFaces() {
        for (dark in listOf(false, true)) {
            render("reactions-${if (dark) "dark" else "light"}", width = 540, height = 420, frames = 20) {
                PixelTheme(dark = dark) {
                    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(Spacing.M), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Spacing.S)) {
                        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Spacing.S)) {
                            app.pokeplan.app.ReactionIcon.entries.forEach { ReactionMark(it, size = 28.dp) }
                        }
                        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Spacing.S)) {
                            Emotion.entries.forEach { Portrait(1, false, it.name, emotion = it, size = 56.dp, framed = false) }
                        }
                        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Spacing.S)) {
                            listOf(false, true).forEach { shiny -> AnimatedSprite(58, shiny, "growlithe", size = 96.dp); Portrait(58, shiny, "growlithe", size = 96.dp) }
                            listOf(SpriteAction.IDLE_SIDE, SpriteAction.IDLE_UP, SpriteAction.POSE).forEach { AnimatedSprite(25, false, "pikachu", size = 96.dp, action = it) }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun bottomBar() {
        listOf(false, true).forEach { dark ->
            render("bottom-bar-${if (dark) "dark" else "light"}") {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        androidx.compose.foundation.layout.Row(
                            Modifier.align(androidx.compose.ui.Alignment.BottomCenter).fillMaxWidth().background(Pixel.Chrome).padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
                        ) {
                            Tab.entries.forEachIndexed { i, t ->
                                app.pokeplan.ui.screens.NavButton(t.label, t.icon, selected = i == 2, onClick = {}, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun menuBadgesAndSwitches() {
        val counts = listOf(1, 12, 123)
        for (dark in listOf(false, true)) for (width in listOf(360, 600)) {
            render("menu-controls-$width-$dark", width = width, height = 360, density = 1f, fontScale = 1.3f,
                frames = 12, minBytes = 1000, verify = { scene ->
                    fun descendants(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::descendants)
                    val nodes = scene.semanticsOwners.flatMap { descendants(it.unmergedRootSemanticsNode) }
                    fun text(value: String) = nodes.single { it.config.getOrNull(SemanticsProperties.Text)?.singleOrNull()?.text == value }
                    for (count in counts) {
                        val badge = text("$count")
                        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
                        badge.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
                        val layout = layouts.single()
                        val bounds = badge.boundsInRoot
                        assertTrue(layout.getLineEnd(0) == count.toString().length && layout.getLineRight(0) <= bounds.width && layout.getLineBottom(0) <= bounds.height, "Clipped badge: $count")
                        assertTrue(text("Tasks $count").boundsInRoot.right < bounds.left, "Overlapping badge: $count")
                    }
                    val switches = nodes.filter { SemanticsProperties.ToggleableState in it.config }.sortedBy { it.boundsInRoot.top }
                    assertTrue(switches.size == 2 && switches.first().boundsInRoot.height == 48f)
                    assertTrue(switches.first().boundsInRoot.bottom == switches.last().boundsInRoot.top)
                }) {
                PixelTheme(dark) {
                    Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(Spacing.Page)) {
                        app.pokeplan.ui.screens.MenuList(counts.map {
                            app.pokeplan.ui.screens.MenuEntry("$it", "oaks-letter", "Tasks $it", badge = it)
                        }) {}
                        app.pokeplan.ui.screens.SettingSwitch("Vibration", true) {}
                        app.pokeplan.ui.screens.SettingSwitch("Reduce motion", false, "Also stops the moving floors") {}
                    }
                }
            }
        }
    }

    @Test
    fun buttons() {
        listOf(false, true).forEach { dark ->
            render("buttons-${if (dark) "dark" else "light"}") {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) {
                        androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                            listOf("Start" to Pixel.Blue, "Done" to Pixel.Green, "Brand" to Pixel.Red, "Delete" to Pixel.Danger, "Cancel" to Pixel.InkSoft, "Gold" to Pixel.Yellow).forEach { (label, color) ->
                                androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                                    app.pokeplan.ui.theme.PixelButton(label, {}, color = color)
                                    app.pokeplan.ui.theme.PixelButton(label, {}, color = color, compact = true)
                                    app.pokeplan.ui.theme.PixelButton("Off", {}, color = color, enabled = false, compact = true)
                                    app.pokeplan.ui.theme.PixelButton(label, {}, color = color, loading = true, compact = true)
                                }
                            }
                            app.pokeplan.ui.theme.PixelButton("Full width button", {}, Modifier.padding(0.dp), Pixel.Blue)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun weatherTown() {
        val weathers = listOf(
            app.pokeplan.ui.launcher.Weather.CLEAR, app.pokeplan.ui.launcher.Weather.RAIN, app.pokeplan.ui.launcher.Weather.SNOW,
            app.pokeplan.ui.launcher.Weather.BLIZZARD, app.pokeplan.ui.launcher.Weather.SANDSTORM, app.pokeplan.ui.launcher.Weather.CLOUDS,
        )
        weathers.forEach { w ->
            render("weather-town-${w.name.lowercase()}", width = 360, height = 540, density = 1f, frames = 70) {
                Box(Modifier.fillMaxSize()) {
                    app.pokeplan.ui.launcher.TownBackdrop("lush-prairie", Modifier.fillMaxSize(), weather = w)
                    app.pokeplan.ui.launcher.WeatherLayer(w, 2, dungeon = true, calm = false, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }

    @Test
    fun taskPages() {
        val store = started()
        val today = store.today
        fun day(ahead: Int) = today.plus(kotlinx.datetime.DatePeriod(days = ahead))
        val work = store.addList("Work", app.pokeplan.plan.TaskList.COLORS[0], app.pokeplan.plan.TaskList.ICONS[0])!!
        val home = store.addList("Home", app.pokeplan.plan.TaskList.COLORS[2], app.pokeplan.plan.TaskList.ICONS[1])!!
        store.addTask("Water the plants", planned = day(-2), listId = home.id)
        val report = store.addTask(
            "Write the report", app.pokeplan.plan.Rank.B, planned = today, listId = work.id, estimateMinutes = 45,
            due = kotlinx.datetime.LocalDateTime(day(2), kotlinx.datetime.LocalTime(23, 59)),
        )
        store.addSubtask(report.id, "Outline it")
        store.addSubtask(report.id, "Check the figures against last year")
        store.completeSubtask(report.id, store.data.tasks.first { it.id == report.id }.subtasks.first().id)
        store.addTask("Book the dentist", planned = today, estimateMinutes = 15)
        store.addTask("Read a chapter", planned = today, evening = true)
        val stretch = store.addTask("Stretch", planned = today, plannedTime = kotlinx.datetime.LocalTime(19, 0), listId = home.id)
        store.makeRepeating(stretch.id, app.pokeplan.plan.Repeat.Daily())
        store.addTask("Call the bank", planned = day(1), estimateMinutes = 15)
        store.addTask("Send the invoice", planned = day(2), listId = work.id)
        store.addTask("Pay the rent", due = kotlinx.datetime.LocalDateTime(day(3), kotlinx.datetime.LocalTime(23, 59)))
        store.addTask("Plan the weekend", app.pokeplan.plan.Rank.D)
        val mail = store.addTask("Reply to mail", planned = today, listId = work.id)
        store.updateTask(mail.copy(state = app.pokeplan.plan.TaskState.DONE, completedAtMillis = store.startOfTodayMillis + 1))
        val bread = store.addTask("Buy bread", planned = today, listId = home.id)
        store.updateTask(bread.copy(state = app.pokeplan.plan.TaskState.DONE, completedAtMillis = store.startOfTodayMillis + 2))
        val skipped = store.addTask("Sort the old photos", listId = home.id)
        store.wontDo(skipped.id)
        val gone = store.addTask("Renew the library card")
        store.archiveTasks(setOf(gone.id))
        store.tick()
        val model = AppModel(store).also { it.module = app.pokeplan.ui.screens.Module.PLAN }
        listOf("light" to (false to 1f), "dark" to (true to 1f), "xl" to (false to 1.3f)).forEach { (name, look) ->
            val (dark, scale) = look
            fun shot(screen: String, content: @Composable () -> Unit) = render("tasks-$screen-$name", width = 540, height = 1170, density = 1.5f, fontScale = scale, frames = 30) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { content() } }
            }
            app.pokeplan.ui.plan.TasksView.entries.forEach { view ->
                shot(view.name.lowercase()) {
                    model.tasksView = view
                    model.planSection = app.pokeplan.ui.screens.PlanSection.TASKS
                    app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {}
                }
            }
            shot("page") { app.pokeplan.ui.plan.TaskPage(model, report.id, onFocus = {}) }
            shot("page-finished") { app.pokeplan.ui.plan.TaskPage(model, mail.id, onFocus = {}) }
            shot("page-more") { app.pokeplan.ui.plan.TaskPage(model, report.id, onFocus = {}, startMore = true) }
            shot("page-planned") { app.pokeplan.ui.plan.TaskPage(model, report.id, onFocus = {}, startEditing = app.pokeplan.ui.plan.TaskSetting.PLANNED) }
            shot("page-repeat") { app.pokeplan.ui.plan.TaskPage(model, stretch.id, onFocus = {}, startEditing = app.pokeplan.ui.plan.TaskSetting.REPEAT) }
            shot("add") { model.tasksView = app.pokeplan.ui.plan.TasksView.TODAY; app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.PLAN) { app.pokeplan.ui.plan.TasksPage(model, {}, {}, startAdding = true) } }
        }
    }

    @androidx.compose.runtime.Composable
    private fun RepeatOf(model: AppModel, id: String) {
        val task = model.data.tasks.first { it.id == id }
        val rule = model.store.seriesOf(task)?.recurrence
        app.pokeplan.ui.plan.RepeatEditor(rule?.repeat, rule?.start ?: model.store.today, model.data.settings.weekStart, model.store) {}
    }

    @Test
    fun planForms() {
        val store = started()
        store.data.player.buddyId?.let { check(store.setInParty(it, true)) }
        val today = store.today
        fun day(ahead: Int) = today.plus(kotlinx.datetime.DatePeriod(days = ahead))
        val work = store.addList("Work", app.pokeplan.plan.TaskList.COLORS[0], app.pokeplan.plan.TaskList.ICONS[0])!!
        store.addList("Home", app.pokeplan.plan.TaskList.COLORS[2], app.pokeplan.plan.TaskList.ICONS[1])
        store.addTask("Write the report about the spring planning round", planned = day(-4), listId = work.id)
        store.addTask("Water the plants", planned = day(-2))
        store.addTask("Book the dentist", planned = day(-1))
        val gym = store.addTask("Go swimming", planned = today)
        store.makeRepeating(gym.id, app.pokeplan.plan.Repeat.Weekly(every = 2, days = setOf(kotlinx.datetime.DayOfWeek.MONDAY, kotlinx.datetime.DayOfWeek.THURSDAY)))
        val report = store.addTask("Send the invoice", planned = today, listId = work.id)
        store.saveTaskTemplate(report.id, "Invoice")
        val model = AppModel(store)
        model.module = app.pokeplan.ui.screens.Module.PLAN
        model.planSection = app.pokeplan.ui.screens.PlanSection.TASKS
        fun tap(vararg labels: String): (ImageComposeScene) -> Unit = { scene ->
            fun tree(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = listOf(n) + n.children.flatMap { tree(it) }
            var nanos = frameNanos
            labels.forEach { label ->
                @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
                val node = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }.first { n ->
                    androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config &&
                        (n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text == label } ||
                            n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty().any { it.startsWith(label) })
                }
                node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke()
                repeat(20) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(15) }
            }
            frameNanos = nanos
        }
        listOf("light" to false, "dark" to true, "xl" to false).forEach { (name, dark) ->
            fun shot(screen: String, vararg labels: String, before: () -> Unit = {}, content: @androidx.compose.runtime.Composable () -> Unit) {
                before()
                render("forms-$screen-$name", frames = 30, fontScale = if (name == "xl") 1.3f else 1f, interact = tap(*labels)) {
                    PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.PLAN) { content() } } }
                }
            }
            val add: @androidx.compose.runtime.Composable () -> Unit = { app.pokeplan.ui.plan.TasksPage(model, {}, {}, startAdding = true) }
            val typed = { model.quickAddDrafts.clear(); model.quickAddDrafts["TODAY:"] = "Call the dentist friday 15:00 #home" }
            shot("add", before = typed, content = add)
            shot("add-date", "Date", before = typed, content = add)
            shot("add-repeat", "Repeat", "Week", before = typed, content = add)
            shot("add-more", "More", before = typed, content = add)
            shot("before") { app.pokeplan.ui.plan.FromBeforePage(model) {} }
            shot("before-pick", "Pick a day") { app.pokeplan.ui.plan.FromBeforePage(model) {} }
            shot("repeat") { app.pokeplan.ui.plan.TaskPage(model, gym.id, onFocus = {}, startEditing = app.pokeplan.ui.plan.TaskSetting.REPEAT) }
            shot("repeat-month", "Month") { app.pokeplan.ui.plan.TaskPage(model, gym.id, onFocus = {}, startEditing = app.pokeplan.ui.plan.TaskSetting.REPEAT) }
            shot("focus") { app.pokeplan.ui.plan.FocusScreen(model) {} }
            shot("focus-other", "Other") { app.pokeplan.ui.plan.FocusScreen(model) {} }
            shot("focus-task", "Working on") { app.pokeplan.ui.plan.FocusScreen(model) {} }
        }
    }

    @Test
    fun taskRepeatAndReminders() {
        val store = started()
        val task = store.addTask("Water the plants", planned = store.today)
        store.makeRepeating(task.id, app.pokeplan.plan.Repeat.Weekly(every = 2, days = setOf(kotlinx.datetime.DayOfWeek.MONDAY, kotlinx.datetime.DayOfWeek.THURSDAY)))
        store.setReminders(task.id, listOf(app.pokeplan.plan.ReminderOffset.AtTime, app.pokeplan.plan.ReminderOffset.Before(45)))
        store.tick()
        val later = store.data.tasks.first { it.seriesId != null && it.id != task.id && it.planned != null }
        store.updateTask(later.copy(planned = later.planned!!.plus(kotlinx.datetime.DatePeriod(days = 1))))
        val model = AppModel(store)
        listOf(false, true).forEach { dark ->
            render("task-repeat-${if (dark) "dark" else "light"}", height = 1800, frames = 8) {
                PixelTheme(dark) {
                    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                        RepeatOf(model, task.id)
                        app.pokeplan.ui.plan.RemindMe(model, store.data.tasks.first { it.id == task.id })
                    }
                }
            }
        }
    }

    /** The shared repeat editor with saved repeats (PLAN 5.1A): on a task card and in the quick add's More options, at 1.3x text. */
    @Test
    fun savedRepeatsInTheRepeatEditor() {
        val store = started()
        val week = app.pokeplan.plan.Repeat.Weekly(every = 2, days = setOf(kotlinx.datetime.DayOfWeek.MONDAY, kotlinx.datetime.DayOfWeek.THURSDAY))
        store.saveRepeatPreset(week, store.today)
        store.saveRepeatPreset(app.pokeplan.plan.Repeat.Monthly(1, app.pokeplan.plan.MonthlyRule.DayOfMonth(30)), store.today)
        store.saveRepeatPreset(app.pokeplan.plan.Repeat.Monthly(3, app.pokeplan.plan.MonthlyRule.NthWeekday(2, kotlinx.datetime.DayOfWeek.WEDNESDAY)), store.today)
        store.saveRepeatPreset(app.pokeplan.plan.Repeat.Weekly(days = setOf(kotlinx.datetime.DayOfWeek.FRIDAY)), store.today)
        val task = store.addTask("Water the plants", planned = store.today)
        store.makeRepeating(task.id, week)
        val model = AppModel(store)
        listOf(false, true).forEach { dark ->
            render("repeat-presets-${if (dark) "dark" else "light"}", height = 2200, fontScale = 1.3f, frames = 8) {
                PixelTheme(dark) {
                    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                        RepeatOf(model, task.id)
                        app.pokeplan.ui.plan.QuickAddBox(model, app.pokeplan.ui.plan.AddTo.TODAY, optionsOpen = true)
                    }
                }
            }
        }
    }

    @Test
    fun rewardFocusAndEventCompanion() {
        val store = started()
        val mate = store.grantPokemon(25, "Quest: Pikachu")
        store.setInParty(mate.id, true)
        store.setPlanLead(mate.id)
        val task = store.addTask("Write the quarterly report for the whole team", Rank.B, planned = store.today)
        val event = store.addEvent("Dentist appointment with a long name", store.today, kotlinx.datetime.LocalTime(10, 0), 60)
        store.setEventCompanion(event.id, mate.id)
        val model = AppModel(store)
        listOf(false, true).forEach { dark ->
            val n = if (dark) "dark" else "light"
            render("task-reward-$n", height = 1100, frames = 8) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.TaskPage(model, task.id, onFocus = {}, startMore = true) } }
            }
            render("event-companion-$n", height = 1100, frames = 8) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.EventPanel(model, model.data.events.single(), {}, {}) } }
            }
            render("plan-settings-rewards-$n", height = 1000, frames = 8) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(app.pokeplan.ui.theme.Spacing.M)) { app.pokeplan.ui.screens.PlanSettings(model) } } }
            }
        }
    }

    @Test
    fun taskSelectionOrderAndArchived() {
        val store = started()
        val list = store.addList("Groceries and household shopping run", app.pokeplan.plan.TaskList.COLORS[2], "sweet-apple")!!
        val first = store.addTask("Oat milk", Rank.E, listId = list.id)
        val long = store.addTask("Collect the parcel from the neighbour who signed for it while we were away on the long trip", Rank.D, listId = list.id)
        val gone = store.addTask("Renew the library card", Rank.C)
        store.archiveTasks(setOf(gone.id))
        val model = AppModel(store)
        val open = store.data.tasks.filter { it.isOpen && it.listId == list.id }
        listOf(false, true).forEach { dark ->
            render("task-select-${if (dark) "dark" else "light"}", height = 1900, frames = 8, fontScale = 1.3f) {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        androidx.compose.foundation.layout.Column(Modifier.padding(app.pokeplan.ui.theme.Spacing.XL), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(app.pokeplan.ui.theme.Spacing.M)) {
                            app.pokeplan.ui.plan.BulkBar(model, open, setOf(first.id, long.id)) {}
                            app.pokeplan.ui.plan.TaskGroup("Groceries", open, card = { t, _ -> app.pokeplan.ui.plan.SelectableTaskRow(model, t, t.id == long.id) {} })
                            app.pokeplan.ui.plan.TaskGroup(null, store.data.tasks.filter { it.state == app.pokeplan.plan.TaskState.ARCHIVED }, card = app.pokeplan.ui.plan.taskRows(model))
                        }
                    }
                }
            }
        }
    }

    @Test
    fun outstandingAndMonthlyRepeat() {
        val store = started()
        val longest = "Groceries and household shopping run"
        val a = store.addList(longest, app.pokeplan.plan.TaskList.COLORS[2], "sweet-apple")!!
        val b = store.addList("Thesis", app.pokeplan.plan.TaskList.COLORS[5], "journal")!!
        store.addList("Garden", app.pokeplan.plan.TaskList.COLORS[1], "journal")
        store.addTask("Call the bank", Rank.C)
        store.addTask("Oat milk", Rank.E, listId = a.id)
        store.addTask("Collect the parcel from the neighbour who signed for it while we were away on the long trip", Rank.D, listId = a.id)
        store.addTask("Draft chapter two", Rank.B, listId = b.id, planned = store.today)
        val model = AppModel(store)
        listOf(false, true).forEach { dark ->
            val n = if (dark) "dark" else "light"
            render("outstanding-$n", height = 1500, frames = 8) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { model.tasksView = app.pokeplan.ui.plan.TasksView.ALL; app.pokeplan.ui.plan.PlanView(model, app.pokeplan.ui.screens.PlanSection.TASKS, {}, {}, {}) } }
            }
        }
        val emptyStore = started()
        emptyStore.data.tasks.filter { it.deletedAtMillis == null }.forEach { emptyStore.deleteTask(it.id) }
        val empty = AppModel(emptyStore)
        listOf(false, true).forEach { dark ->
            render("outstanding-empty-${if (dark) "dark" else "light"}", frames = 8) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { empty.tasksView = app.pokeplan.ui.plan.TasksView.ALL; app.pokeplan.ui.plan.PlanView(empty, app.pokeplan.ui.screens.PlanSection.TASKS, {}, {}, {}) } }
            }
        }
        val rent = store.addTask("Pay the rent", Rank.C, planned = store.today)
        store.makeRepeating(rent.id, app.pokeplan.plan.Repeat.Monthly(2, app.pokeplan.plan.MonthlyRule.DayOfMonth(31)))
        listOf(false, true).forEach { dark ->
            render("task-repeat-monthly-${if (dark) "dark" else "light"}", height = 1100, frames = 8) {
                PixelTheme(dark) {
                    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                        RepeatOf(model, rent.id)
                    }
                }
            }
        }
    }

    @Test
    fun exactFields() {
        val store = started()
        listOf(false, true).forEach { dark ->
            render("exact-fields-${if (dark) "dark" else "light"}", height = 1500, frames = 8) {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        androidx.compose.foundation.layout.Column(Modifier.padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                            var day by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<kotlinx.datetime.LocalDate?>(store.today) }
                            var time by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<kotlinx.datetime.LocalTime?>(kotlinx.datetime.LocalTime(9, 30)) }
                            var minutes by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Int?>(90) }
                            var at by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(store.nowMillis - 3_600_000L) }
                            app.pokeplan.ui.screens.PixelDateTimeField(day, time, store.today, Pixel.Blue, { d, t -> day = d; time = t }, label = "Deadline", noDayLabel = "No deadline")
                            app.pokeplan.ui.screens.PixelDurationField(minutes, { minutes = it }, Pixel.Blue, label = "Estimate", noneLabel = "No estimate", presets = listOf(15, 30, 45, 60, 90))
                            app.pokeplan.ui.screens.PixelMomentField(at, { at = it }, store.nowMillis, Pixel.Blue, label = "It ended")
                        }
                    }
                }
            }
        }
    }

    @Test
    fun worldMapKantoList() {
        val store = started()
        val model = AppModel(store)
        model.worldSection = app.pokeplan.ui.world.WorldSection.EXPLORE
        model.worldLayer = app.pokeplan.world.WorldLayer.KANTO
        render("world-map-kanto-list", height = 9000, frames = 40) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
    }

    private fun worldMenuModel(): AppModel {
        pinDay()
        val store = started()
        val team = listOf(store.data.player.pokemon.first().id, store.grantPokemon(25, "test").id, store.grantPokemon(74, "test").id)
        store.worldAssign(1, team)
        store.worldStart(1, "tiny-woods")
        clock.millis += 9L * 60 * 60 * 1000
        store.worldSettle()
        store.worldRecruit(0)
        return AppModel(store)
    }

    @Test
    fun worldMenu() {
        val model = worldMenuModel()
        render("world-menu", timer = kotlinx.coroutines.test.StandardTestDispatcher()) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
    }

    @Test
    fun battleShop() {
        val base = worldMenuModel().store
        for (dark in listOf(false, true)) {
            for (tab in listOf("Today", "Battle Shop", "Prizes", "Supplies", "Forms")) {
                val model = AppModel(worldOf(base) { it.copy(battlePoints = 148, prizes = mapOf(app.pokeplan.world.ShopPrize.POWER to 1)) })
                model.worldSection = app.pokeplan.ui.world.WorldSection.SHOP
                val taps = if (tab == "Forms") arrayOf(tab, "Scroll of Waters") else arrayOf(tab)
                render("shop-${tab.substringBefore(' ')}-$dark", frames = 25, fontScale = if (dark) 1.3f else 1f,
                    height = if (dark) 1440 else 1080, interact = pressing(*taps)) {
                    PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } }
                }
            }
        }
    }

    @Test
    fun world() {
        val model = worldMenuModel()
        app.pokeplan.ui.world.WorldSection.entries.forEach { section ->
            model.worldSection = section
            render("world-${section.name.lowercase()}") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        }
        model.worldSection = app.pokeplan.ui.world.WorldSection.EXPLORE
        model.worldLayer = app.pokeplan.world.WorldLayer.KANTO
        render("world-map-kanto") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        render("world-xl-map-kanto", fontScale = 1.3f) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        model.worldLayer = app.pokeplan.world.WorldLayer.JOHTO
        render("world-map-johto") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        model.worldLayer = app.pokeplan.world.WorldLayer.HOENN
        render("world-map-hoenn") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        model.worldLayer = app.pokeplan.world.WorldLayer.SINNOH
        render("world-map-sinnoh") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        model.worldLayer = app.pokeplan.world.WorldLayer.RESCUE
        app.pokeplan.ui.world.WorldSection.entries.forEach { section ->
            model.worldSection = section
            render("world-xl-${section.name.lowercase()}", fontScale = 1.3f) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        }
    }

    @Test
    fun worldRegions() {
        val store = worldOf(started()) { it.copy(regions = app.pokeplan.world.WorldRegions.starting, layersDone = setOf("rescue"), discovered = (1..40).toSet()) }
        store.grantPokemon(57, "test")
        for (dark in listOf(false, true)) for (layer in listOf(app.pokeplan.world.WorldLayer.KANTO, app.pokeplan.world.WorldRegions.offers(store.data.world, store.data.player.pokemon).first(), app.pokeplan.world.WorldLayer.HISUI)) {
            val model = AppModel(store)
            model.worldSection = app.pokeplan.ui.world.WorldSection.EXPLORE
            model.worldLayer = layer
            render("world-regions-${layer.id}-${if (dark) "dark" else "light"}") { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
            model.worldSection = app.pokeplan.ui.world.WorldSection.SETTINGS
            if (layer == app.pokeplan.world.WorldLayer.KANTO) render("world-restart-${if (dark) "dark" else "light"}") { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        }
    }

    @Test
    fun worldTeamAdvice() {
        val store = started()
        listOf(373, 212, 130, 25, 74, 10).forEach { store.grantPokemon(it, "test") }
        val ids = store.data.player.pokemon.map { it.id }
        val dungeon = app.pokeplan.world.Dungeons.byId("victory-road-sinnoh")!!
        val poor = ids.filter { id -> store.data.player.pokemon.first { it.id == id }.let { app.pokeplan.world.TeamAdvice.matching(dungeon, it).isEmpty() } }.take(2)
        store.worldAssign(1, poor)
        val model = AppModel(store)
        model.worldLayer = app.pokeplan.world.WorldLayer.SINNOH
        fun shoot(name: String, dark: Boolean, scale: Float = 1f) = render(name, height = 900, frames = 30, fontScale = scale) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        model.worldSendPlace = dungeon.id
        model.worldSection = app.pokeplan.ui.world.WorldSection.SEND
        listOf(false, true).forEach { dark -> shoot("world-send-${if (dark) "dark" else "light"}", dark) }
        shoot("world-send-xl", false, 1.3f)
        val state = app.pokeplan.ui.world.SendState().also { it.picking = true }
        listOf(false, true).forEach { dark ->
            render("world-picker-${if (dark) "dark" else "light"}", height = 900, frames = 30) {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        val sending = app.pokeplan.ui.world.Sending(model, state, dungeon)
                        app.pokeplan.ui.screens.SectionScaffold("Team 1", null, onBack = {}, foot = { SendFoot(sending) }) { app.pokeplan.ui.world.SendPage(sending) }
                    }
                }
            }
        }
        model.worldSection = app.pokeplan.ui.world.WorldSection.TEAMS
        listOf(false, true).forEach { dark -> shoot("world-team-poor-${if (dark) "dark" else "light"}", dark) }
    }

    @Test
    fun worldTeamMap() {
        val store = started()
        listOf(4, 25, 133).forEach { store.grantPokemon(it, "test") }
        store.worldAssign(1, store.data.player.pokemon.map { it.id }.take(3))
        store.worldStart(1, "tiny-woods")
        val world = store.data.world
        val team = world.teams.first { it.id == 1 }
        listOf(false, true).forEach { dark ->
            render("world-team-map-${if (dark) "dark" else "light"}", height = 1170, frames = 24, interact = { scene ->
                fun tree(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = listOf(n) + n.children.flatMap { tree(it) }
                scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }.first { androidx.compose.ui.semantics.SemanticsActions.OnClick in it.config }
                    .config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke()
                var nanos = 3_000_000_000L
                repeat(20) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(15) }
            }) {
                PixelTheme(dark) {
                    Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(8.dp)) { app.pokeplan.ui.world.TripRow(AppModel(store), team, "Team 1", "Exploring Tiny Woods: floor 1", null) }
                }
            }
        }
    }

    @Test
    fun worldGameFrame() {
        val store = started()
        store.worldAssign(1, listOf(store.data.player.pokemon.first().id))
        store.worldStart(1, "tiny-woods")
        val model = AppModel(store)
        render("world-game-memory", height = 900, frames = 30) {
            PixelTheme {
                Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                    app.pokeplan.ui.screens.SectionScaffold("Sprite Memory", null, onBack = {}) {
                        app.pokeplan.ui.world.SpriteMemoryGame(model, 7L, 1, "memory:7") {}
                    }
                }
            }
        }
    }

    @Test
    fun worldGateRun() {
        val store = started()
        listOf(4, 7).forEach { store.grantPokemon(it, "test") }
        store.worldAssign(1, store.data.player.pokemon.map { it.id })
        store.worldStart(1, "tiny-woods")
        val model = AppModel(store)
        listOf(false, true).forEach { dark ->
            render("world-gate-run-${if (dark) "dark" else "light"}", height = 1000, frames = 60) {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        app.pokeplan.ui.screens.SectionScaffold("Gate Run", null, onBack = {}) {
                            app.pokeplan.ui.world.GateRunGame(model, 7L, 1, "gate:7", {}, startNow = true)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun worldUnderground() {
        val under = app.pokeplan.world.Underground
        val progress = app.pokeplan.world.DigProgress(
            spheres = 74, best = 5, upgrades = mapOf(app.pokeplan.world.DigUpgrade.RADAR to 1, app.pokeplan.world.DigUpgrade.WALL to 1),
            finds = app.pokeplan.world.DigFind.entries.filterIndexed { i, _ -> i % 3 != 0 }.associateWith { it.ordinal % 4 + 1 },
        )
        fun shot(name: String, dark: Boolean, scale: Float, tab: Float? = null, build: () -> app.pokeplan.world.DigState?) {
            val store = started()
            store.digCamp { progress }
            build()?.let { store.digSave(it) }
            val model = AppModel(store)
            render(name, height = 1100, frames = 40, fontScale = scale, interact = { scene ->
                if (tab != null) {
                    val at = androidx.compose.ui.geometry.Offset(tab, 713f)
                    scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, at)
                    scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, at)
                    repeat(30) { frameNanos += 50_000_000; scene.render(frameNanos).close(); Thread.sleep(20) }
                }
            }) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.UndergroundView(model, {}) } } }
        }
        fun dug(clear: Boolean): app.pokeplan.world.DigState {
            var s = under.start(progress, 12)
            var reached = 1
            while (reached < 3 || clear) {
                val spots = s.buried.flatMap { under.cells(it.find.rows, it.at) }
                while (s.status == app.pokeplan.world.DigStatus.DIGGING) s = under.hit(s.copy(holds = s.holdsMax), progress, spots.first { under.layer(s, it) > 0 })
                if (reached == 3) return s
                s = under.next(s, progress, 1)
                reached++
            }
            under.cells(s.buried.first().find.rows, s.buried.first().at).forEach { repeat(3) { _ -> s = under.hit(s, progress, it) } }
            repeat(4) { i -> s = under.hit(s.copy(tool = app.pokeplan.world.DigTool.HAMMER), progress, app.pokeplan.world.DigSpot(2 + i * 2, 10)) }
            return s
        }
        shot("underground-camp-dark", true, 1f) { null }
        shot("underground-upgrades-dark", true, 1f, 285f) { null }
        shot("underground-finds-dark", true, 1f, 440f) { null }
        shot("underground-dark", true, 1f) { dug(false) }
        shot("underground-light", false, 1f) { dug(false) }
        shot("underground-cleared-dark", true, 1f) { dug(true) }
        shot("underground-large-dark", true, 1.5f) { dug(false) }
        app.pokeplan.world.DigCave.entries.drop(1).forEach { cave ->
            shot("underground-${cave.name.lowercase()}-dark", true, 1f) {
                val done = dug(true)
                var s = under.next(done.copy(tunnels = listOf(app.pokeplan.world.DigTunnel(app.pokeplan.world.DigSort.FOSSIL, false, cave))), progress, 0)
                repeat(12) { i -> s = under.hit(s.copy(holds = s.holdsMax, tool = app.pokeplan.world.DigTool.HAMMER), progress, app.pokeplan.world.DigSpot(1 + i % 4 * 3, 2 + i / 4 * 4)) }
                s
            }
        }
        fun laid(vararg finds: app.pokeplan.world.DigFind) = dug(false).let { s ->
            var x = 0
            var y = 0
            var tall = 0
            val buried = finds.map { f ->
                val wide = f.rows.maxOf { it.length }
                if (x + wide > app.pokeplan.world.Underground.WIDTH) { x = 0; y += tall; tall = 0 }
                app.pokeplan.world.DigBuried(f, app.pokeplan.world.DigSpot(x, y)).also { x += wide; tall = maxOf(tall, f.rows.size) }
            }
            s.copy(buried = buried, rocks = emptyList(), layers = s.layers.map { "0".repeat(app.pokeplan.world.Underground.WIDTH) })
        }
        shot("underground-newfossils-dark", true, 1f) { laid(app.pokeplan.world.DigFind.COVER, app.pokeplan.world.DigFind.PLUME, app.pokeplan.world.DigFind.JAW, app.pokeplan.world.DigFind.SAIL, app.pokeplan.world.DigFind.BIRD, app.pokeplan.world.DigFind.FISH, app.pokeplan.world.DigFind.DRAKE, app.pokeplan.world.DigFind.DINO) }
        shot("underground-newstones-dark", true, 1f) { laid(app.pokeplan.world.DigFind.DUSK_STONE, app.pokeplan.world.DigFind.DAWN_STONE, app.pokeplan.world.DigFind.SHINY_STONE, app.pokeplan.world.DigFind.ICE_STONE, app.pokeplan.world.DigFind.ROCKY_HELMET, app.pokeplan.world.DigFind.BIG_NUGGET, app.pokeplan.world.DigFind.RELIC_STATUE, app.pokeplan.world.DigFind.RELIC_CROWN, app.pokeplan.world.DigFind.FLOAT_STONE, app.pokeplan.world.DigFind.RELIC_VASE, app.pokeplan.world.DigFind.RELIC_GOLD, app.pokeplan.world.DigFind.COMET_SHARD, app.pokeplan.world.DigFind.NUGGET, app.pokeplan.world.DigFind.MAX_REVIVE) }
        val lab = started()
        listOf("fossilized-bird", "fossilized-drake", "fossilized-fish", "cover-fossil", "helix-fossil").forEach { lab.grant(it, 1) }
        render("underground-lab-dark", height = 1100, frames = 40) { PixelTheme(true) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { androidx.compose.foundation.layout.Column(Modifier.padding(app.pokeplan.ui.theme.Spacing.M)) { app.pokeplan.ui.world.WorldLabView(AppModel(lab)) } } } }
        fun page(name: String, content: @androidx.compose.runtime.Composable () -> Unit) =
            render(name, height = 1100, frames = 40) { PixelTheme(true) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { content() } } }
        val grown = progress.copy(
            best = 12, spheres = 640, finds = progress.finds + mapOf(app.pokeplan.world.DigFind.HELIX to 3, app.pokeplan.world.DigFind.DOME to 1),
            base = mapOf(0 to app.pokeplan.world.DigFind.HELIX, 2 to app.pokeplan.world.DigFind.RELIC_STATUE, 5 to app.pokeplan.world.DigFind.LARGE_PRISM, 7 to app.pokeplan.world.DigFind.OLD_AMBER),
        )
        page("underground-museum-dark") { app.pokeplan.ui.world.DigMuseum(grown) }
        page("underground-seam-dark") { app.pokeplan.ui.world.DigSeam(grown) {} }
        page("underground-base-dark") { app.pokeplan.ui.world.DigBase(grown) {} }
        render("underground-tools-dark", height = 1100, frames = 40) {
            val store = started()
            store.digCamp { progress.copy(tools = app.pokeplan.world.DigTool.entries.toSet()) }
            store.digSave(dug(false).copy(holds = 40))
            PixelTheme(true) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.UndergroundView(AppModel(store), {}) } }
        }
        shot("underground-fallen-dark", true, 1f) { dug(false).copy(status = app.pokeplan.world.DigStatus.FALLEN, note = app.pokeplan.world.DigNote.FALLEN) }
    }

    @Test
    fun worldStadium() {
        pinDay()
        val base = started()
        val begun = app.pokeplan.world.Stadium.start(app.pokeplan.world.StadiumState(), 9, app.pokeplan.world.StadiumTrainee.SCORBUNNY, app.pokeplan.world.StadiumSupporter.entries.take(6), emptyList())
        val career = begun.career!!.copy(turn = 6, badges = 1, stamina = 55, mood = 3, knacks = listOf(app.pokeplan.world.StadiumKnack.BRICK_BREAK, app.pokeplan.world.StadiumKnack.GUARD), note = "Speed +14")
        val due = career.copy(turn = 8)
        val shots = listOf(
            "setup" to app.pokeplan.world.StadiumState(),
            "training" to begun.copy(career = career),
            "event" to begun.copy(career = career.copy(event = app.pokeplan.world.StadiumEvent.CURRY)),
            "gym" to begun.copy(career = due),
            "battle" to begun.copy(career = due.copy(battle = app.pokeplan.world.StadiumBattle(shown = 2, dynamaxAt = 1))),
            "over" to begun.copy(career = career.copy(over = true)),
        )
        for ((name, state) in shots) for (dark in listOf(true, false)) {
            val store = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), base.data.copy(world = base.data.world.copy(stadium = state)))), clock)
            val model = AppModel(store)
            render("stadium-$name-${if (dark) "dark" else "light"}", width = 1080, height = 2280, density = 3f, frames = 40) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.StadiumView(model, {}) } }
            }
        }
    }

    @Test
    fun worldAce() {
        pinDay()
        val base = started()
        val team = listOf(6, 448, 445).map { base.grantPokemon(it, "Quest: team") }
        listOf(130, 94).forEach { base.grantPokemon(it, "Quest: team") }
        val drawn = app.pokeplan.world.AceTournament.draw(app.pokeplan.world.AceState(seed = 11), clock.millis).let { it.copy(foes = listOf("iono") + it.foes.filter { id -> id != "iono" }.take(6)) }
        val fighting = app.pokeplan.world.AceTournament.start(drawn, team.map(app.pokeplan.world.AceTournament::copy))
        val second = app.pokeplan.world.AceTournament.leave(app.pokeplan.world.AceTournament.settle(fighting, true))
        val champion = (0 until 3).fold(drawn) { state, _ -> app.pokeplan.world.AceTournament.leave(app.pokeplan.world.AceTournament.settle(app.pokeplan.world.AceTournament.start(state, emptyList()), true)) }
        val out = app.pokeplan.world.AceTournament.leave(app.pokeplan.world.AceTournament.settle(fighting, false))
        kotlinx.coroutines.runBlocking {
            app.pokeplan.world.AceTournament.run(app.pokeplan.ui.world.ShowdownEngine, app.pokeplan.world.AceTournament.request(fighting, emptyList())!!)
        }
        fun shot(name: String, state: app.pokeplan.world.AceState, dark: Boolean = true, scale: Float = 1f, vararg taps: String) {
            val store = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), base.data.copy(battleBox = setOf(team.first().id), world = base.data.world.copy(ace = state)))), clock)
            val model = AppModel(store)
            render("ace-$name", frames = 100, width = 1080, height = 2280, density = 3f, fontScale = scale, interact = { scene ->
                fun tree(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = listOf(n) + n.children.flatMap { tree(it) }
                var nanos = frameNanos
                taps.forEach { label ->
                    val node = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }.first { n ->
                        androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config &&
                            tree(n).any { c ->
                                c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text == label } ||
                                    c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty().any { it == label }
                            }
                    }
                    node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke()
                    repeat(20) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(15) }
                }
                if (name in listOf("max-dark", "max-light", "maxed-dark", "maxed-light", "mega-dark", "mega-light")) {
                    for (label in listOf("Give up", if (name.startsWith("mega")) "Scary Face" else "Max Guard")) {
                        val button = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }.first { n ->
                            androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config &&
                                tree(n).any { c ->
                                    c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text == label } ||
                                        c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty().any { it == label }
                                }
                        }
                        check(button.positionInRoot.y + button.size.height <= 2280f) { "$label extends below the screen" }
                    }
                }
                frameNanos = nanos
            }) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.AceTournamentView(model, {}) } } }
        }
        for ((tag, dark, scale) in listOf(Triple("dark", true, 1f), Triple("light", false, 1f), Triple("large-dark", true, 1.5f))) {
            shot("bracket-$tag", app.pokeplan.world.AceTournament.leave(fighting), dark, scale)
            shot("battle-$tag", fighting, dark, scale)
            if (scale > 1f) {
                val battle = fighting.battle!!
                val lead = app.pokeplan.world.AceTournament.copy(team.first().withHeldItem(app.pokeplan.core.pokemon.Items.DYNAMAX_BAND))
                shot("maxed-$tag", fighting.copy(battle = battle.copy(team = listOf(lead) + battle.team.drop(1), choices = listOf("move 1 dynamax"))), dark, scale)
            }
            if (scale == 1f) {
                fun equipped(item: String, choice: String? = null): app.pokeplan.world.AceState {
                    val battle = fighting.battle!!
                    val lead = app.pokeplan.world.AceTournament.copy(team.first().withHeldItem(item))
                    return fighting.copy(battle = battle.copy(team = listOf(lead) + battle.team.drop(1), choices = listOfNotNull(choice)))
                }
                val stone = app.pokeplan.core.pokemon.Items.megaStone("charizard-mega-x")
                val band = app.pokeplan.core.pokemon.Items.DYNAMAX_BAND
                shot("mega-$tag", equipped(stone), dark, scale)
                shot("max-$tag", equipped(band), dark, scale, "Dynamax")
                shot("maxed-$tag", equipped(band, "move 1 dynamax"), dark, scale)
                shot("log-$tag", equipped(stone, "move 1 mega"), dark, scale, "Battle log")
                shot("details-$tag", equipped(band), dark, scale, "Details")
            }
            shot("team-$tag", drawn, dark, scale, "Battle Iono")
            if (tag == "dark") shot("battle-box", drawn, dark, scale, "Battle Iono", "Battle Box (1)", "Show all Pokémon", "Battle Box (1)")
        }
        shot("bracket-second-dark", second)
        shot("champion-dark", champion)
        shot("out-dark", out)
    }

    @Test
    fun worldPelago() {
        pinDay()
        val base = started()
        val places = mapOf(
            app.pokeplan.world.Isle.BEANS to listOf(731, 734),
            app.pokeplan.world.Isle.BERRIES to listOf(722, 759),
            app.pokeplan.world.Isle.CAVE to listOf(744, 769, 774),
            app.pokeplan.world.Isle.TRAINING to listOf(725),
            app.pokeplan.world.Isle.SPRING to listOf(728, 742),
        )
        val before = clock.millis - 9 * app.pokeplan.world.Pelago.HOUR
        val state = app.pokeplan.world.Pelago.start(9, before).copy(beans = 312, cast = places, arrived = listOf(759, 769, 774))
        val store = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), base.data.copy(world = base.data.world.copy(pelago = state)))), clock)
        fun press(vararg labels: String): (ImageComposeScene) -> Unit = { scene ->
            fun tree(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = listOf(n) + n.children.flatMap { tree(it) }
            var nanos = 3_000_000_000L
            labels.forEach { label ->
                @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
                val node = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }.first { n ->
                    androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config &&
                        tree(n).any { c ->
                            c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text == label } ||
                                c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty().any { it == label }
                        }
                }
                node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke()
                repeat(20) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(15) }
            }
        }
        for ((name, dark, taps) in listOf(
            Triple("berries", true, listOf("Isle Aplenny")),
            Triple("cave", true, listOf("Isle Aphun")),
            Triple("grow", true, listOf("Isle Evelup", "Grow")),
            Triple("spring", false, listOf("Isle Avue")),
            Triple("residents", true, listOf("Isle Aplenny", "Residents")),
        )) {
            val model = AppModel(store)
            render("pelago-$name", width = 1080, height = 2280, density = 3f, frames = 50, interact = press(*taps.toTypedArray())) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.PelagoView(model, {}) } }
            }
        }
    }

    @Test
    fun worldVillage() {
        pinDay()
        val rules = app.pokeplan.world.Village
        var planned = rules.start(9, guestForm = 25).copy(wave = 3, supplies = 500)
        listOf(
            app.pokeplan.world.VillageDefender.GUEST to 5, app.pokeplan.world.VillageDefender.OSHAWOTT to 2,
            app.pokeplan.world.VillageDefender.CYNDAQUIL to 0, app.pokeplan.world.VillageDefender.ROWLET to 6,
        ).forEach { (kind, post) -> planned = rules.place(planned, kind, post) }
        var fight = rules.begin(planned)
        repeat(120) { fight = rules.tick(fight) }
        fun show(name: String, dark: Boolean, run: app.pokeplan.world.VillageRun?, post: Int? = null) {
            val base = started()
            val state = app.pokeplan.world.VillageState(run = run, best = 6, stars = 2, wins = 1)
            val store = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), base.data.copy(world = base.data.world.copy(village = state)))), clock)
            val model = AppModel(store)
            render("village-$name", width = 1080, height = 2280, density = 3f, frames = 50, interact = { scene ->
                if (post != null) {
                    fun tree(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = listOf(n) + n.children.flatMap { tree(it) }
                    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
                    val node = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }.first { n ->
                        n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty().any { it.startsWith("Post ${post + 1},") }
                    }
                    node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke()
                    var nanos = 3_000_000_000L
                    repeat(20) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(15) }
                }
            }) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.VillageView(model, {}) } }
            }
        }
        show("start", true, null)
        show("plan", true, planned)
        show("recruit", true, planned, post = 3)
        show("train", false, planned, post = 2)
        show("fight", true, fight)
        show("boost", false, fight.copy(phase = app.pokeplan.world.VillagePhase.BOOST, walkers = emptyList()))
        show("won", true, planned.copy(wave = 10, gate = 14, phase = app.pokeplan.world.VillagePhase.WON))
    }

    @Test
    fun worldMaison() {
        pinDay()
        val base = started()
        val teams = mapOf(
            app.pokeplan.world.MaisonLine.SINGLES to listOf(448, 681, 663),
            app.pokeplan.world.MaisonLine.DOUBLES to listOf(359, 671, 282, 658),
            app.pokeplan.world.MaisonLine.TRIPLES to listOf(94, 609, 709, 711, 429, 623),
            app.pokeplan.world.MaisonLine.ROTATION to listOf(697, 706, 700, 701),
        ).mapValues { (_, all) -> all.map { app.pokeplan.world.MaisonTeams.copy(base.grantPokemon(it, "Quest: team"), app.pokeplan.core.dex.Dex.defaultForm(it)) } }
        listOf(133, 92, 25, 445, 130).forEach { base.grantPokemon(it, "Quest: team") }
        val now = clock.millis
        val mature = app.pokeplan.world.Maison.start(9, now).copy(
            bp = 1_860, teams = teams, charge = 7,
            streaks = mapOf(app.pokeplan.world.MaisonLine.SINGLES to 12, app.pokeplan.world.MaisonLine.DOUBLES to 5, app.pokeplan.world.MaisonLine.TRIPLES to 8, app.pokeplan.world.MaisonLine.ROTATION to 2),
            best = mapOf(app.pokeplan.world.MaisonLine.SINGLES to 19, app.pokeplan.world.MaisonLine.DOUBLES to 9, app.pokeplan.world.MaisonLine.TRIPLES to 11),
            styleBest = mapOf(app.pokeplan.world.MaisonStyle.ONE_TYPE to 11), upgrades = mapOf(app.pokeplan.world.MaisonUpgrade.SEATS to 1),
        )
        fun saved(state: app.pokeplan.world.MaisonState) = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), base.data.copy(world = base.data.world.copy(maison = state)))), clock)
        val away = mature.copy(at = now - 9 * 3_600_000L, next = now - 9 * 3_600_000L + 600_000L)
        val opened = mature.copy(best = mature.best + (app.pokeplan.world.MaisonLine.SINGLES to 22), superBest = mapOf(app.pokeplan.world.MaisonLine.SINGLES to 16))
        fun press(name: String, timer: kotlinx.coroutines.test.TestDispatcher, vararg labels: String): (ImageComposeScene) -> Unit = { scene ->
            fun tree(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = listOf(n) + n.children.flatMap { tree(it) }
            var nanos = frameNanos
            labels.forEach { label ->
                @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
                val node = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }.filter { n ->
                    androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config &&
                        tree(n).any { c ->
                            c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text == label } ||
                                c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty().any { it == label }
                        }
                }.minByOrNull { tree(it).size } ?: error("Maison $name has no control for $label")
                assertTrue(node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke(), "Maison $name did not accept $label")
                repeat(20) {
                    timer.scheduler.advanceTimeBy(50L)
                    timer.scheduler.runCurrent()
                    scene.render(nanos).close()
                    nanos += 50_000_000
                }
            }
            frameNanos = nanos
        }
        fun shot(name: String, state: app.pokeplan.world.MaisonState, dark: Boolean = true, scale: Float = 1f, height: Int = 2280, vararg taps: String) {
            val store = saved(state)
            val model = AppModel(store)
            val timer = kotlinx.coroutines.test.StandardTestDispatcher()
            render("maison-$name", width = 1080, height = height, density = 3f, fontScale = scale, frames = 50, timer = timer, interact = press(name, timer, *taps)) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.MaisonView(model, {}) } }
            }
        }
        for ((tag, dark, scale) in listOf(Triple("dark", true, 1f), Triple("light", false, 1f), Triple("large-dark", true, 1.5f))) {
            shot("floor-$tag", mature, dark, scale)
            shot("team-$tag", mature, dark, scale, 2280, "More", "Team")
            shot("away-$tag", away, dark, scale)
            shot("build-$tag", mature, dark, scale, 2280, "More", "Build")
        }
        shot("team-tall-dark", mature, true, 1f, 3600, "More", "Team", "Triples")
        val gentleman = mature.copy(duelWins = 5)
        val duel = app.pokeplan.world.MaisonChallenge.act(app.pokeplan.world.MaisonChallenge.start(mature, false), app.pokeplan.world.DuelAction.ATTACK)
        for ((tag, dark, scale) in listOf(Triple("dark", true, 1f), Triple("light", false, 1f), Triple("large-dark", true, 1.5f))) {
            shot("offer-$tag", gentleman, dark, scale, 2280, "Special challenger, 1 of 3")
            shot("duel-$tag", duel, dark, scale)
        }
        shot("duel-start-dark", app.pokeplan.world.MaisonChallenge.start(mature, false), true)
        shot("duel-won-dark", duel.copy(duel = duel.duel!!.copy(foeHp = listOf(0, 0, 0))), true)
        shot("team-empty-dark", app.pokeplan.world.Maison.start(9, now), true, 1f, 3000, "More", "Team")
        shot("fresh-dark", app.pokeplan.world.Maison.start(9, now))
        shot("super-dark", opened)
        shot("super-ask-dark", opened, true, 1f, 2280, "More", "Super Singles")
        shot("more-dark", mature, true, 1f, 2280, "More")
        shot("more-large-dark", opened, true, 1.5f, 2280, "More")
        val wall = opened.copy(at = now - 60_000L, next = now + 540_000L, superBest = app.pokeplan.world.MaisonLine.entries.associateWith { 16 }, styleBest = app.pokeplan.world.MaisonStyle.entries.associateWith { 24 })
        shot("visitor-dark", wall)
        for ((tag, dark, scale) in listOf(Triple("dark", true, 1f), Triple("light", false, 1f), Triple("large-dark", true, 1.5f))) {
            shot("trophies-$tag", opened, dark, scale, 2400, "More", "Trophies")
            shot("pick-$tag", app.pokeplan.world.Maison.start(9, now), dark, scale, 2280, "More", "Team", "Choose from your Pokémon")
        }
        val long = mature.copy(
            bp = 1_234_567, streaks = mature.streaks + (app.pokeplan.world.MaisonLine.SINGLES to 128), best = app.pokeplan.world.MaisonLine.entries.associateWith { 128 }, superBest = app.pokeplan.world.MaisonLine.entries.associateWith { 14 },
            teams = mature.teams + (app.pokeplan.world.MaisonLine.SINGLES to listOf(740, 931, 982).map { app.pokeplan.world.MaisonTeams.copy(base.grantPokemon(it, "Quest: team"), app.pokeplan.core.dex.Dex.defaultForm(it)) }),
        )
        shot("long-dark", long)
        shot("long-large-dark", long, true, 1.5f)
        shot("long-team-large-dark", long, true, 1.5f, 3000, "More", "Team")
        val map = AppModel(started())
        map.worldSection = app.pokeplan.ui.world.WorldSection.EXPLORE
        map.worldLayer = app.pokeplan.world.WorldLayer.KALOS
        render("world-map-kalos") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(map) } } }
    }

    @Test
    fun worldAvenue() {
        val kinds = app.pokeplan.world.AvenueKind.entries
        fun shop(i: Int, level: Int = 1, stock: Int = 3, price: app.pokeplan.world.AvenuePrice = app.pokeplan.world.AvenuePrice.FAIR) =
            app.pokeplan.world.AvenueShop(kinds[i], app.pokeplan.world.Avenue.keeperOf(kinds[i]), level, List(level + 1) { if (it == 0) stock else (stock + 3 - it).coerceIn(0, app.pokeplan.world.Avenue.CAPACITY[level - 1]) }, price)
        val mock = app.pokeplan.world.AvenueState(seed = 5, day = 4, money = 1_240, points = 60, shops = mapOf(0 to shop(0), 1 to shop(1, stock = 2), 2 to shop(2, stock = 0), 3 to shop(3, stock = 1)))
        val full = mock.copy(
            money = 9_200, points = 3_000, shiny = setOf(app.pokeplan.world.AvenueKeeper.PANSAGE),
            hired = app.pokeplan.world.Avenue.starters + app.pokeplan.world.AvenueKeeper.LILLIPUP + app.pokeplan.world.AvenueKeeper.PURRLOIN,
            shops = mapOf(
                0 to shop(0, 3, 4), 1 to shop(1, 3, 3), 2 to shop(2, 3, 4), 3 to shop(3, 3, 1),
                4 to shop(0, 2, 3).copy(keeper = app.pokeplan.world.AvenueKeeper.LILLIPUP), 5 to shop(1, 2, 1).copy(keeper = app.pokeplan.world.AvenueKeeper.PURRLOIN),
            ),
        )
        fun shot(name: String, dark: Boolean, state: app.pokeplan.world.AvenueState, scale: Float = 1f, millis: Int? = null, taps: List<Pair<Float, Float>> = emptyList(), keys: List<String> = emptyList()) {
            val store = started()
            store.avenueCamp { state }
            if (millis != null) {
                val open = app.pokeplan.world.Avenue.openDay(state, 12)
                store.avenueSave(app.pokeplan.world.Avenue.tick(open, millis))
            }
            val model = AppModel(store)
            render(name, height = 1180, frames = 50, fontScale = scale, interact = { scene ->
                for ((x, y) in taps) {
                    val at = androidx.compose.ui.geometry.Offset(x, y)
                    scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, at)
                    scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, at)
                    repeat(16) { frameNanos += 50_000_000; scene.render(frameNanos).close(); Thread.sleep(20) }
                }
                pressing(*keys.toTypedArray())(scene)
            }) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.AvenueView(model, {}) } } }
        }
        val hourAgo = started().nowMillis / app.pokeplan.world.Avenue.SLOT_MILLIS - 54
        shot("avenue-away-dark", true, app.pokeplan.world.Avenue.stockUpAll(mock.copy(money = 100_000)).copy(money = 1_240, settled = hourAgo))
        shot("avenue-morning-dark", true, mock)
        shot("avenue-morning-light", false, mock)
        shot("avenue-morning-large-dark", true, mock, 1.5f)
        shot("avenue-fresh-dark", true, app.pokeplan.world.Avenue.start(5))
        shot("avenue-full-dark", true, full)
        shot("avenue-open-lot-dark", true, app.pokeplan.world.Avenue.start(5), taps = listOf(90f to 620f))
        shot("avenue-more-dark", true, full, keys = listOf("More"))
        shot("avenue-change-dark", true, full, keys = listOf("More", "Change the shop"))
        shot("avenue-level-dark", true, mock, keys = listOf("More", "Change the shop"))
        val long = full.copy(hired = app.pokeplan.world.AvenueKeeper.entries.toSet(), shops = full.shops + (0 to shop(3, 3, 4).copy(keeper = app.pokeplan.world.AvenueKeeper.MUSHARNA)))
        shot("avenue-long-dark", true, long)
        shot("avenue-long-large-dark", true, long, 1.5f)
        shot("avenue-short-dark", true, app.pokeplan.world.Avenue.stock(app.pokeplan.world.Avenue.start(5), 0, 0, 2), taps = listOf(90f to 580f))
        shot("avenue-rush-full-dark", true, full, millis = 30_000)
        shot("avenue-rush-dark", true, mock, millis = 30_000)
        shot("avenue-rush-light", false, full, millis = 30_000)
        shot("avenue-rush-large-dark", true, mock, 1.5f, millis = 30_000)
        shot("avenue-books-dark", true, mock, millis = 60_000)
        shot("avenue-books-light", false, full, millis = 60_000)
        shot("avenue-books-large-dark", true, mock, 1.5f, millis = 60_000)
        val visiting = started()
        visiting.avenueCamp { mock.copy(cards = mapOf(app.pokeplan.world.AvenueRegular.LADY to app.pokeplan.world.AvenueCard("potion", stamps = 4, full = 1))) }
        val visited = AppModel(visiting)
        render("avenue-regular-dark", height = 1180) { PixelTheme(true) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.AvenueView(visited, {}, app.pokeplan.world.AvenueRegular.LADY) } } }
        val map = AppModel(started())
        map.worldSection = app.pokeplan.ui.world.WorldSection.EXPLORE
        map.worldLayer = app.pokeplan.world.WorldLayer.UNOVA
        render("world-map-unova") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(map) } } }
    }

    @Test
    fun worldSafariInvitations() {
        for (dark in listOf(true, false)) {
            val park = app.pokeplan.world.SafariPark(money = 150, fame = 6)
            render("safari-invitations-${if (dark) "dark" else "light"}", height = 2000, frames = 40) {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        app.pokeplan.ui.world.SafariChoices(park, 1, Modifier.fillMaxSize(), {}) {}
                    }
                }
            }
        }
    }

    @Test
    fun worldSafariOffers() {
        for (dark in listOf(true, false)) {
            val store = started()
            store.safariConvert()
            store.safariAdvance(300_000L, active = true)
            val model = AppModel(store)
            render("safari-offers-${if (dark) "dark" else "light"}", height = 3000, frames = 50, interact = { scene ->
                val node = scene.nodes().first { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { text -> text.startsWith("Review park extras") } }
                val at = node.boundsInRoot.center
                scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, at)
                scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, at)
            }, verify = { scene ->
                assertTrue(scene.nodes().any { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { text -> text == "Offer 2" } })
            }) {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        app.pokeplan.ui.world.SafariView(model, {})
                    }
                }
            }
        }
    }

    @Test
    fun worldSafariContinuous() {
        for (dark in listOf(true, false)) {
            val overview = AppModel(started())
            render("safari-flow-overview-${if (dark) "dark" else "light"}", height = 1500, frames = 50) {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        app.pokeplan.ui.world.SafariView(overview, {})
                    }
                }
            }
            val store = started()
            store.safariConvert()
            store.safariPass(true)
            store.safariGates(true)
            assertTrue(store.data.world.safariLive?.open == true)
            render("safari-flow-guide-${if (dark) "dark" else "light"}", frames = 50) {
                PixelTheme(dark) {
                    app.pokeplan.ui.world.GuideSheet(store.data.world.safari) {}
                }
            }
            val family = app.pokeplan.world.SafariFamily((34 downTo 32).map { app.pokeplan.world.SafariAnimal(it, founder = it == 34) })
            val mixed = worldOf(store) { it.copy(safari = it.safari.copy(fame = 24), safariFamilies = it.safariFamilies.orEmpty() + (0 to family)) }
            val mixedModel = AppModel(mixed)
            val openingMoney = mixed.data.world.safari.money
            render("safari-first-guest-${if (dark) "dark" else "light"}", height = 1500, frames = 50, interact = { scene ->
                repeat(13) {
                    frameNanos += 1_000_000_000L
                    scene.render(frameNanos).close()
                    Thread.sleep(20)
                }
                for (zone in listOf("North", "Park")) {
                    val node = scene.nodes().first { it.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text -> text.text == zone } }
                    node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke()
                    repeat(6) { frameNanos += 50_000_000; scene.render(frameNanos).close(); Thread.sleep(20) }
                }
            }, verify = {
                assertEquals(1L, mixed.data.world.safariLive?.guests)
                assertEquals(openingMoney + 7, mixed.data.world.safari.money)
            }) {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        app.pokeplan.ui.world.SafariView(mixedModel, {})
                    }
                }
            }
            val model = AppModel(store)
            render("safari-flow-habitat-${if (dark) "dark" else "light"}", height = 1600, frames = 50, interact = { scene ->
                val at = androidx.compose.ui.geometry.Offset(120f, 180f)
                scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, at)
                scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, at)
                repeat(16) { frameNanos += 50_000_000; scene.render(frameNanos).close(); Thread.sleep(20) }
            }) {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        app.pokeplan.ui.world.SafariView(model, {})
                    }
                }
            }
        }
        val away = started()
        away.safariConvert()
        away.safariGates(true)
        away.safariPass(true)
        away.safariAdvance(5 * 60_000L, active = true)
        away.safariDesignate(0, 1, true)
        clock.millis += 2 * 3_600_000L
        away.safariSettleAway()
        assertTrue(away.data.world.safariLive?.lastReport != null)
        val awayModel = AppModel(away)
        render("safari-flow-report-dark", height = 1900, frames = 50) {
            PixelTheme(true) {
                Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                    app.pokeplan.ui.world.SafariView(awayModel, {})
                }
            }
        }
    }

    @Test
    fun worldSafari() {
        val home = app.pokeplan.world.SafariPlace.TALL_GRASS
        fun plot(r: app.pokeplan.world.SafariResident) = app.pokeplan.world.SafariPlot(r.home, r)
        val stall = app.pokeplan.world.SafariPlace.STALL
        val residents = app.pokeplan.world.SafariResident.entries
        val built = app.pokeplan.world.SafariPark(
            seed = 5, day = 4, money = 312, fame = 30, team = residents.filter { it.stars < 3 }.toSet() + app.pokeplan.world.SafariResident.KANGASKHAN + app.pokeplan.world.SafariResident.SCYTHER + app.pokeplan.world.SafariResident.DRATINI,
            built = mapOf(stall to 1), wish = app.pokeplan.world.SafariWish(app.pokeplan.world.SafariWishKind.NEAR, place = app.pokeplan.world.SafariPlace.POND, near = stall),
            plots = mapOf(
                0 to plot(app.pokeplan.world.SafariResident.NIDORAN_M), 1 to plot(app.pokeplan.world.SafariResident.SCYTHER), 2 to plot(app.pokeplan.world.SafariResident.KANGASKHAN),
                3 to plot(app.pokeplan.world.SafariResident.DRATINI), 4 to app.pokeplan.world.SafariPlot(stall), 5 to plot(app.pokeplan.world.SafariResident.TAUROS), 6 to plot(app.pokeplan.world.SafariResident.DODUO),
            ),
        )
        val dressed = built.copy(
            shiny = setOf(app.pokeplan.world.SafariResident.SCYTHER), levels = app.pokeplan.world.SafariPlace.homes.associateWith { if (it == home) 2 else 1 },
            egg = app.pokeplan.world.SafariEgg(app.pokeplan.world.SafariResident.NIDORAN_M, 0, 0), built = app.pokeplan.world.SafariPlace.entries.filter { !it.home }.associateWith { 1 },
            plots = built.plots + (6 to app.pokeplan.world.SafariPlot(app.pokeplan.world.SafariPlace.PHOTO)) + (7 to app.pokeplan.world.SafariPlot(app.pokeplan.world.SafariPlace.LOOKOUT)),
        )
        fun shot(name: String, dark: Boolean, park: app.pokeplan.world.SafariPark, scale: Float = 1f, seconds: Int? = null, taps: List<Pair<Float, Float>> = emptyList(), perfect: Boolean = false) {
            val store = started()
            store.safariCamp { park }
            if (seconds != null) {
                var open = app.pokeplan.world.Safari.open(park, 12)
                if (perfect) while (!open.over) {
                    open = app.pokeplan.world.Safari.tick(open, 500)
                    for (worker in app.pokeplan.world.SafariWorker.entries) open = app.pokeplan.world.Safari.send(open, app.pokeplan.world.Safari.next(open, worker))
                }
                store.safariSave(app.pokeplan.world.Safari.tick(open, seconds * 1_000))
            }
            val model = AppModel(store)
            render(name, height = 1100, frames = 50, fontScale = scale, interact = { scene ->
                for ((x, y) in taps) {
                    val at = androidx.compose.ui.geometry.Offset(x, y)
                    scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, at)
                    scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, at)
                    repeat(16) { frameNanos += 50_000_000; scene.render(frameNanos).close(); Thread.sleep(20) }
                }
            }) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { androidx.compose.runtime.CompositionLocalProvider(app.pokeplan.ui.screens.LocalBuddy provides model.data.player.pokemon.first()) { app.pokeplan.ui.world.SafariView(model, {}) } } } }
        }
        val pen = listOf(120f to 420f)
        val idle = built.copy(lastNet = 220, takenFrom = 1, giftsFrom = 1, album = app.pokeplan.world.SafariKeepsake.entries.filterIndexed { i, _ -> i % 2 == 0 }.associateWith { 16 }, trips = mapOf(app.pokeplan.world.SafariCourier.DRATINI to app.pokeplan.world.SafariTrip(1, 1)))
        for ((n, d, f) in listOf(Triple("dark", true, 1f), Triple("light", false, 1f), Triple("large-dark", true, 1.5f))) shot("safari-idle-$n", d, idle, f)
        shot("safari-deliver-dark", true, built, seconds = 30)
        shot("safari-couriers-dark", true, idle, taps = listOf(143f to 949f))
        shot("safari-couriers-large-dark", true, idle.copy(trips = emptyMap()), 1.5f, taps = listOf(143f to 925f))
        shot("safari-album-dark", true, idle, taps = listOf(395f to 949f))
        val order = app.pokeplan.world.Safari.open(built, 12).troubles.first { it.job == app.pokeplan.world.SafariJob.ORDER }.at / 1000 + 1
        shot("safari-order-dark", true, built, seconds = order)
        shot("safari-flying-dark", true, built, seconds = order, taps = listOf(475f to 940f))
        shot("safari-fresh-dark", true, app.pokeplan.world.SafariPark(seed = 5))
        shot("safari-plan-dark", true, built)
        shot("safari-plan-light", false, built)
        shot("safari-plan-large-dark", true, built, 1.5f)
        shot("safari-family-dark", true, built, taps = listOf(120f to 280f))
        shot("safari-family-light", false, built, taps = listOf(120f to 280f))
        shot("safari-family-large-dark", true, built, 1.5f, taps = listOf(120f to 280f))
        val wide = dressed.copy(
            fame = 120, money = 900, rides = setOf(app.pokeplan.world.SafariResident.TAUROS),
            plots = dressed.plots - 5 + (8 to plot(app.pokeplan.world.SafariResident.TAUROS)) + (13 to plot(app.pokeplan.world.SafariResident.DODUO)),
        )
        shot("safari-zones-dark", true, wide)
        shot("safari-zones-light", false, wide)
        shot("safari-zones-large-dark", true, wide, 1.5f)
        shot("safari-zones-north-dark", true, wide, taps = listOf(270f to 160f))
        shot("safari-rides-open-dark", true, wide.copy(plots = wide.plots - 8 + (1 to plot(app.pokeplan.world.SafariResident.TAUROS))), seconds = 8)
        shot("safari-home-dark", true, built, taps = pen)
        shot("safari-home-large-dark", true, built, 1.5f, taps = pen)
        shot("safari-change-dark", true, built, taps = listOf(420f to 790f))
        shot("safari-change-light", false, built, taps = listOf(420f to 790f))
        shot("safari-invite-dark", true, app.pokeplan.world.SafariPark(seed = 5), taps = listOf(410f to 210f))
        shot("safari-busy-dark", true, built, seconds = 24, taps = listOf(270f to 1000f))
        shot("safari-started-dark", true, built, taps = listOf(270f to 1040f))
        shot("safari-dressed-dark", true, dressed, taps = listOf(120f to 200f))
        shot("safari-open-dark", true, built, seconds = 24)
        shot("safari-open-light", false, dressed, seconds = 24)
        shot("safari-open-large-dark", true, built, 1.5f, seconds = 24)
        shot("safari-books-dark", true, dressed.copy(egg = null, streaks = mapOf(app.pokeplan.world.SafariResident.NIDORAN_M to 5)), seconds = 60)
        shot("safari-books-light", false, dressed, seconds = 60)
        shot("safari-prize-dark", true, dressed.copy(egg = null), seconds = 60, perfect = true)
        shot("safari-prize-light", false, dressed.copy(egg = null), seconds = 60, perfect = true)
        shot("safari-prize-large-dark", true, dressed.copy(egg = null), 1.5f, seconds = 60, perfect = true)
        shot("safari-books-large-dark", true, dressed, 1.5f, seconds = 60)
        val seasoned = built.copy(
            jobs = app.pokeplan.world.SafariWorker.entries.associateWith { 39 }, happyDays = app.pokeplan.world.SafariResident.entries.associateWith { 5 },
            day = (2..99).first { app.pokeplan.world.Safari.event(built.copy(day = it)) != null && app.pokeplan.world.Safari.visitor(built.copy(day = it)) != null },
        )
        shot("safari-seasoned-dark", true, seasoned)
        shot("safari-evolved-books-dark", true, seasoned, seconds = 60)
        shot("safari-grow-dark", true, seasoned, taps = listOf(120f to 200f))
        shot("safari-evolved-dark", true, seasoned, seconds = 24, taps = emptyList())
        shot("safari-veterans-dark", true, seasoned.copy(jobs = app.pokeplan.world.SafariWorker.entries.associateWith { 150 }, grown = app.pokeplan.world.SafariResident.entries.filter { it.grows != null }.toSet()), seconds = 24)
    }

    private fun expedition(seed: Long, hero: Int = 4, stop: (app.pokeplan.world.DiveState) -> Boolean): app.pokeplan.world.DiveState? {
        fun made(floor: Int, door: app.pokeplan.world.DiveDoor) = app.pokeplan.world.DiveFloors.make(seed, floor, door)
        var run = made(1, app.pokeplan.world.DiveDoor.PLAIN).let { app.pokeplan.world.DeepDive.start(it.map, it.stairs, seed, hero, rooms = it.rooms) }
        repeat(2_500) {
            if (stop(run)) return run
            run = when {
                run.status != app.pokeplan.world.DiveStatus.PLAYING -> return null
                run.asks.isNotEmpty() -> app.pokeplan.world.DiveEvents.choose(run, 0)
                app.pokeplan.world.DivePerks.waiting(run) -> app.pokeplan.world.DivePerks.pick(run, app.pokeplan.world.DivePerks.choices(run).first())
                run.atStairs -> app.pokeplan.world.DiveRoute.ways(run).last().let { way ->
                    made(run.floor + 1, way.door).let { app.pokeplan.world.DeepDive.descend(run, it.map, it.stairs, it.shop, it.house, it.rooms, way.door, way.lane) }
                }
                else -> app.pokeplan.world.DivePilot.turn(run)
            }
        }
        return null
    }

    private fun expedition(stop: (app.pokeplan.world.DiveState) -> Boolean) = (1L..60L).firstNotNullOf { expedition(it, stop = stop) }

    @Test
    fun worldDeepDive() {
        fun shot(name: String, dark: Boolean, run: app.pokeplan.world.DiveState, scale: Float = 1f, frames: Int = 24) {
            val store = started()
            store.diveSave(run)
            val model = AppModel(store)
            render(name, height = 1170, frames = frames, fontScale = scale) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.DeepDiveView(model, {}) } } }
        }
        fun waits(run: app.pokeplan.world.DiveState, kind: app.pokeplan.world.DiveAskKind) = run.asks.firstOrNull()?.kind == kind
        val fight = expedition { run -> run.floor >= 6 && !app.pokeplan.world.DivePilot.waits(run) && run.foes.count { app.pokeplan.world.DeepDive.visible(run, it.spot) && !it.asleep } >= 2 }
        val path = expedition { it.floor == 6 && it.atStairs && it.picks == 0 && it.asks.isEmpty() }
        val pick = expedition { it.floor == 7 && it.note == app.pokeplan.world.DiveNote.LEVEL && app.pokeplan.world.DivePerks.waiting(it) && it.asks.isEmpty() }
        val boss = expedition { it.floor == 9 && it.atStairs && it.picks == 0 && it.asks.isEmpty() }
        listOf(false to "light", true to "dark").forEach { (dark, look) ->
            shot("deep-dive-walk-$look", dark, fight)
            shot("deep-dive-path-$look", dark, path)
            shot("deep-dive-upgrade-$look", dark, pick)
            shot("deep-dive-boss-$look", dark, boss)
        }
        shot("deep-dive-walk-large", true, fight, 1.5f)
        shot("deep-dive-path-large", true, path, 1.5f)
        shot("deep-dive-upgrade-large", true, pick, 1.5f)
        shot("deep-dive-boss-large", true, boss, 1.5f)
        shot("deep-dive-next-place", true, expedition { it.floor == 5 && it.atStairs && it.picks == 0 && it.asks.isEmpty() })
        val struck = expedition { run -> run.floor in 6..9 && !app.pokeplan.world.DivePilot.waits(run) && app.pokeplan.world.DivePilot.turn(run).acts.firstOrNull()?.let { it.by == 0 && it.move != 0 && it.hits.isNotEmpty() } == true }
        listOf(8, 10, 12, 14, 17).forEach { shot("deep-dive-move-$it", true, struck, frames = it) }
        val lake = expedition { run ->
            !app.pokeplan.world.DivePilot.waits(run) && run.turn - run.arrived > 10 &&
                (-3..3).sumOf { y -> (-3..3).count { x -> run.map.getOrNull(run.hero.spot.y + y)?.getOrNull(run.hero.spot.x + x) == app.pokeplan.world.DiveFloors.WATER } } >= 10
        }
        shot("deep-dive-water", true, lake)
        shot("deep-dive-low", true, expedition { it.floor > 5 && waits(it, app.pokeplan.world.DiveAskKind.LOW) })
        shot("deep-dive-guard", true, expedition { it.floor > 5 && waits(it, app.pokeplan.world.DiveAskKind.GUARD) })
        shot("deep-dive-shop", true, expedition { waits(it, app.pokeplan.world.DiveAskKind.SHOP) })
        shot("deep-dive-spring", true, expedition { waits(it, app.pokeplan.world.DiveAskKind.SPRING) })
        shot("deep-dive-house", true, expedition { it.note == app.pokeplan.world.DiveNote.HOUSE })
        val camp = started()
        camp.diveCamp { it.copy(treasure = 260, iq = 7, cleared = setOf(0), unlocked = setOf(133)) }
        val rested = AppModel(camp)
        render("deep-dive-camp", height = 1300, frames = 30) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.DeepDiveView(rested, {}) } } }
        render("deep-dive-partners", height = 2200, frames = 40, interact = { scene ->
            fun tree(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = listOf(n) + n.children.flatMap { tree(it) }
            val node = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }.first { n ->
                androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config && tree(n).any { c -> c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty().any { it.startsWith("Partners") } }
            }
            node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke()
            var nanos = 3_000_000_000L
            repeat(20) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(15) }
        }) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.DeepDiveView(rested, {}) } } }
        render("deep-dive-starter", height = 1100, frames = 90) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(8.dp)) { app.pokeplan.ui.world.DiveStarterPick(listOf(393, 4, 152), {}, {}) } } }
    }

    @Test
    fun worldRescueBase() {
        fun shot(name: String, dark: Boolean, tap: Boolean, scale: Float = 1f) {
            val store = started()
            store.rescueSave(app.pokeplan.world.RescueState(apples = 940.0, stones = 320.0, floor = 12, gummis = 5, iq = mapOf(0 to 6), stage = if (tap) 1 else 0, lastAt = clock.millis, helpers = listOf(
                app.pokeplan.world.RescueHelper(9), app.pokeplan.world.RescueHelper(6, app.pokeplan.world.RescueJob.BATTLE),
                app.pokeplan.world.RescueHelper(3), app.pokeplan.world.RescueHelper(2, app.pokeplan.world.RescueJob.BATTLE),
            )))
            val model = AppModel(store)
            render(name, height = 1100, frames = 60, fontScale = scale, interact = if (tap) pressing("Battle") else pressing()) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.RescueBaseView(model, {}) } } }
        }
        shot("rescue-gather-light", false, false)
        shot("rescue-battle-light", false, true)
        shot("rescue-gather-dark", true, false)
        shot("rescue-gather-large-dark", true, false, 1.5f)
        val strong = started()
        strong.rescueSave(app.pokeplan.world.RescueState(apples = 940.0, stones = 320.0, floor = 12, lastAt = clock.millis, lineup = mapOf(0 to 4, 1 to 155, 2 to 252), boosts = mapOf(0 to app.pokeplan.world.RescueBoost(10196, clock.millis + 30_000, clock.millis + 630_000)), helpers = listOf(
            app.pokeplan.world.RescueHelper(50), app.pokeplan.world.RescueHelper(50), app.pokeplan.world.RescueHelper(50),
        )))
        val forms = AppModel(strong)
        render("rescue-forms-light", height = 1100, frames = 60) { PixelTheme(false) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.RescueBaseView(forms, {}) } } }
        fun deep(name: String, height: Int, vararg taps: String) {
            val store = started()
            store.rescueSave(app.pokeplan.world.RescueState(apples = 940.0, stones = 320.0, floor = 20, seed = 11, teams = 1, stars = 1, points = 40, gummis = 2, lastAt = clock.millis, lineup = mapOf(0 to 66, 1 to 25, 2 to 1),
                treats = mapOf(app.pokeplan.core.dex.PokemonType.ELECTRIC to 3, app.pokeplan.core.dex.PokemonType.WATER to 2), iq = mapOf(0 to 8), helpers = listOf(
                    app.pokeplan.world.RescueHelper(9, app.pokeplan.world.RescueJob.BATTLE), app.pokeplan.world.RescueHelper(6, app.pokeplan.world.RescueJob.BATTLE), app.pokeplan.world.RescueHelper(3, app.pokeplan.world.RescueJob.BATTLE),
                )))
            val model = AppModel(store)
            render(name, height = height, frames = 60, interact = pressing(*taps)) { PixelTheme(false) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.RescueBaseView(model, {}) } } }
        }
        deep("rescue-boss-light", 1100, "Battle")
        deep("rescue-more-light", 1100, "Battle", "More")
        deep("rescue-helper-light", 1500, "Battle", "Machop Lv")
        deep("rescue-skills-light", 2900, "Base", "Skills")
        deep("rescue-challenges-light", 2400, "Base", "Challenges")
        val explorer = started()
        explorer.rescueSave(app.pokeplan.world.RescueState(apples = 3000.0, lastAt = clock.millis, areas = 4))
        val scouting = AppModel(explorer)
        render("rescue-explore-light", height = 1100, frames = 60, interact = pressing("Explore")) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.RescueBaseView(scouting, {}) } } }
        val walking = started()
        walking.rescueSave(app.pokeplan.world.RescueState(stage = 2, lastAt = clock.millis, helpers = List(6) { app.pokeplan.world.RescueHelper(2) }))
        val crowd = AppModel(walking)
        render("rescue-paths-light", height = 700, frames = 60, interact = pressing("Base")) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.RescueBaseView(crowd, {}) } } }
        val store = started()
        store.rescueSave(app.pokeplan.world.RescueState(stones = 800.0, floor = 25, stage = 1, gummis = 5, lastAt = clock.millis, points = 9, teams = 1, recruited = setOf(1, 7, 393, 912), skills = mapOf(app.pokeplan.world.RescueSkill.GREEN_THUMB to 2)))
        val model = AppModel(store)
        render("rescue-base-light", height = 2300, frames = 60, interact = pressing("Base")) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.RescueBaseView(model, {}) } } }
    }

    @Test
    fun worldShops() {
        val store = started()
        val model = AppModel(store)
        fun shoot(name: String, dark: Boolean, scale: Float = 1f) = render(name, height = 900, frames = 30, fontScale = scale) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        model.worldSection = app.pokeplan.ui.world.WorldSection.SHOP
        listOf(false, true).forEach { dark -> shoot("world-shop-kecleon${if (dark) "-dark" else ""}", dark) }
        shoot("world-shop-kecleon-xl", false, 1.3f)
        model.worldSection = app.pokeplan.ui.world.WorldSection.TOWN
        for (page in listOf("CAFE", "SWAP", "CAMP", "LAB")) for (dark in listOf(false, true)) {
            app.pokeplan.ui.world.townPageToOpen = page
            render("world-shop-${page.lowercase()}${if (dark) "-dark" else ""}", height = 1500) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        }
        app.pokeplan.ui.world.townPageToOpen = null
        for (game in listOf(app.pokeplan.ui.world.WorldSection.CONTESTS, app.pokeplan.ui.world.WorldSection.ATHLON)) {
            model.worldSection = game
            render("world-game-${game.name.lowercase()}-dark", height = 1500) { PixelTheme(true) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        }
        model.worldSection = app.pokeplan.ui.world.WorldSection.EXPLORE
        render("world-door-regions-dark", height = 1500, interact = pressing("Other regions")) { PixelTheme(true) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        for (layer in listOf(app.pokeplan.world.WorldLayer.RESCUE, app.pokeplan.world.WorldLayer.HOENN, app.pokeplan.world.WorldLayer.KANTO)) {
            model.worldLayer = layer
            render("world-door-${layer.id}-dark", height = 1100) { PixelTheme(true) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        }
    }

    @Test
    fun athlon() {
        val store = started()
        listOf(78, 68, 18).forEachIndexed { i, species ->
            store.grantPokemon(species, "test")
        }
        val ids = store.data.player.pokemon.filter { it.speciesId in listOf(78, 68, 18) }.map { it.id }
        val model = AppModel(store)
        model.worldSection = app.pokeplan.ui.world.WorldSection.ATHLON
        fun words(n: SemanticsNode) = n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        fun expect(scene: ImageComposeScene, name: String, page: String) {
            val shown = scene.nodes().flatMap { words(it) }
            check(shown.any { page in it }) { "$name: expected '$page', screen says ${shown.distinct()}" }
        }
        fun shoot(name: String, vararg taps: Pair<String, String>, dark: Boolean = false, scale: Float = 1f, page: String) =
            render(name, height = 1400, frames = 40, fontScale = scale, interact = { scene ->
                taps.forEach { (label, next) ->
                    pressing(label)(scene)
                    expect(scene, name, next)
                }
                expect(scene, name, page)
            }) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } }
            }
        shoot("athlon-courses", page = "Speed course")
        shoot("athlon-courses-dark", dark = true, page = "Speed course")
        for ((course, heats) in listOf("SPEED" to 0, "SPEED" to 1, "SPEED" to 2, "POWER" to 0, "SKILL" to 0)) {
            val kind = app.pokeplan.world.Course.valueOf(course)
            store.athlonLeave()
            store.athlonStart(kind, ids)
            repeat(heats) { store.athlonHeat(0.7, listOf(0.6, 0.9, 1.0)) }
            val event = store.data.world.athlon!!.next!!.label
            shoot("athlon-between-$course-$heats", page = "${kind.label} course, event")
            shoot("athlon-play-$course-$heats", "Play $event" to "$event court", page = "$event court")
        }
        store.athlonLeave()
        shoot("athlon-pick", "Speed course" to "Start the festival", page = "Start the festival")
        shoot("athlon-results", "Speed course" to "Start the festival", "Let them do it" to "Speed course finished", page = "Speed course finished")
    }

    @Test
    fun worldContestShots() {
        val base = started()
        listOf(6, 9, 3, 25, 350, 448, 65, 68, 133, 94).forEach { base.grantPokemon(it, "shots") }
        val roster = base.data.player.pokemon.mapIndexed { i, p -> p.copy(level = 20 + i * 6) }
        val store = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), base.data.copy(player = base.data.player.copy(pokemon = roster)))), clock)
        val model = AppModel(store)
        model.worldSection = app.pokeplan.ui.world.WorldSection.CONTESTS
        fun all(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = listOf(n) + n.children.flatMap(::all)
        fun words(n: androidx.compose.ui.semantics.SemanticsNode) = n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().map { it.text } + n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty()
        fun tap(vararg labels: String): (ImageComposeScene) -> Unit = { scene ->
            var nanos = frameNanos
            labels.forEach { label ->
                @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
                val node = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.first { n -> androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config && words(n).any { it.startsWith(label) } }
                node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke()
                repeat(20) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(15) }
            }
            frameNanos = nanos
        }
        val lead = store.data.player.pokemon.maxByOrNull { it.level }!!
        fun planned(kind: app.pokeplan.world.ContestKind) = app.pokeplan.world.Contests.bestSet(kind, lead)
        app.pokeplan.world.ContestKind.entries.forEach { kind -> store.worldContestSet(kind, lead.id, planned(kind).map { it.identifier }) }
        val name = lead.nickname
        val turn = arrayOf("Cool contest", name, "Start the show")
        val move = planned(app.pokeplan.world.ContestKind.COOL).map { it.name }
        val shots = listOf(
            "hall" to arrayOf(), "picker" to arrayOf("Cool contest"), "backstage" to arrayOf("Cool contest", name), "moves" to arrayOf("Cool contest", name, "Change moves"), "show" to turn,
            "choosing" to turn + arrayOf(move[0]),
            "result" to turn + arrayOf(move[0], move[1 % move.size], move[0], move[1 % move.size], move[0], "Why these hearts"),
        )
        for ((look, dark, scale) in listOf(Triple("dark", true, 1f), Triple("light", false, 1f), Triple("xl", true, 1.3f))) {
            shots.forEach { (shot, taps) ->
                model.store.worldContestQuit()
                render("contest-$shot-$look", height = if (shot == "moves") 2400 else 1700, fontScale = scale, interact = tap(*taps)) { PixelTheme(dark) { androidx.compose.runtime.CompositionLocalProvider(app.pokeplan.ui.screens.LocalReduceMotion provides (shot == "result" || shot == "choosing")) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } } }
            }
        }
        model.worldSection = app.pokeplan.ui.world.WorldSection.CONTESTS
        model.store.worldContestQuit()
        render("contest-acting-dark", height = 1300, interact = tap("Cool contest", name, "Start the show", move[0])) { PixelTheme(true) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        model.store.worldContestStart(app.pokeplan.world.ContestKind.COOL, store.data.player.pokemon.maxByOrNull { it.level }!!.id)
        render("contest-resume-dark", height = 1700) { PixelTheme(true) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        for (kind in app.pokeplan.world.ContestKind.entries) {
            model.worldSection = app.pokeplan.ui.world.WorldSection.CONTESTS
            model.store.worldContestStart(kind, store.data.player.pokemon.maxByOrNull { it.level }!!.id)
            render("contest-hall-${kind.name.lowercase()}-dark", height = 1500, density = 2.625f, width = 945, interact = tap(name)) { PixelTheme(true) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        }
        run {
            val star = store.data.player.pokemon.maxByOrNull { it.level }!!
            val world = store.data.world.copy(
                contest = null,
                ribbons = mapOf("COOL" to 4, "BEAUTY" to 4, "CUTE" to 4, "SMART" to 2),
                honours = store.data.world.honours + (star.id to app.pokeplan.world.Honours(ribbons = mapOf("COOL" to 4, "BEAUTY" to 2))),
                winners = listOf(
                    app.pokeplan.world.ContestWin(star.nickname, star.shownForm.id, false, app.pokeplan.world.ContestKind.COOL, 3),
                    app.pokeplan.world.ContestWin(star.nickname, star.shownForm.id, false, season = 1),
                ),
            )
            val champion = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data.copy(world = world))), clock)
            fun shoot(shot: String, still: Boolean, scale: Float, vararg taps: String) {
                champion.worldContestQuit()
                val shown = AppModel(champion).also { it.worldSection = app.pokeplan.ui.world.WorldSection.CONTESTS }
                render("contest-grand-$shot", height = 2000, fontScale = scale, interact = tap(*taps)) { PixelTheme(true) { androidx.compose.runtime.CompositionLocalProvider(app.pokeplan.ui.screens.LocalReduceMotion provides still) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(shown) } } } }
            }
            val move = planned(app.pokeplan.world.ContestKind.TOUGH).map { it.name }
            shoot("hall", false, 1f)
            shoot("case", false, 1f, "Ribbon case")
            shoot("winners", false, 1f, "Hall of winners")
            shoot("entry", false, 1f, "Grand Festival", star.nickname)
            shoot("pick", false, 1f, "Grand Festival")
            shoot("show", false, 1.3f, "Grand Festival", star.nickname, "Start the festival")
            val five = app.pokeplan.world.Contests.festivalKinds(app.pokeplan.world.Contests.season(champion.data.world)).flatMap { kind -> planned(kind).map { it.name }.let { set -> List(5) { set[it % set.size] } } }.toTypedArray()
            shoot("result", true, 1f, "Grand Festival", star.nickname, "Start the festival", *five)
            val normal = arrayOf("Tough contest", star.nickname, "Start the show", *Array(5) { move[it % move.size] })
            shoot("won", true, 1f, *normal)
            shoot("won-xl", true, 1.3f, *normal)
            champion.worldContestQuit()
            val light = AppModel(champion).also { it.worldSection = app.pokeplan.ui.world.WorldSection.CONTESTS }
            render("contest-grand-hall-light", height = 1400) { PixelTheme(false) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(light) } } }
        }
        run {
            val star = store.data.player.pokemon.maxByOrNull { it.level }!!
            val stocked = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data.copy(player = store.data.player.copy(inventory = store.data.player.inventory.add(app.pokeplan.core.pokemon.Items.berry("spicy"), 7))))), clock)
            fun shoot(shot: String, scale: Float, vararg taps: String) {
                stocked.worldContestQuit()
                val shown = AppModel(stocked).also { it.worldSection = app.pokeplan.ui.world.WorldSection.CONTESTS }
                render("contest-blend-$shot", height = 1500, fontScale = scale, interact = tap(*taps)) { PixelTheme(true) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(shown) } } }
            }
            shoot("backstage", 1f, "Cool contest", star.nickname)
            shoot("start", 1f, "Cool contest", star.nickname, "Condition 0 of 5")
            shoot("machine", 1f, "Cool contest", star.nickname, "Condition 0 of 5", "Blend it yourself for 2")
            shoot("start-xl", 1.3f, "Cool contest", star.nickname, "Condition 0 of 5")
            shoot("done", 1f, "Cool contest", star.nickname, "Condition 0 of 5", "Let it blend for 1")
        }
        model.store.worldContestQuit()
        run {
            val longest = store.data.player.pokemon.mapIndexed { i, p -> p.copy(nickname = "Longest Nickname Of ${i + 1}", level = if (i == 0) 5 else p.level) }
            val crowded = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data.copy(player = store.data.player.copy(pokemon = longest)))), clock)
            val lone = started()
            fun shoot(shot: String, on: GameStore, still: Boolean, vararg taps: String) {
                on.worldContestQuit()
                val shown = AppModel(on).also { it.worldSection = app.pokeplan.ui.world.WorldSection.CONTESTS }
                render("contest-audit-$shot", height = 1900, fontScale = 1.3f, interact = tap(*taps)) { PixelTheme(true) { androidx.compose.runtime.CompositionLocalProvider(app.pokeplan.ui.screens.LocalReduceMotion provides still) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(shown) } } } }
            }
            val long = longest.maxByOrNull { it.level }!!
            val set = planned(app.pokeplan.world.ContestKind.COOL).map { it.name }
            shoot("long-picker", crowded, false, "Cool contest")
            shoot("long-backstage", crowded, false, "Cool contest", long.nickname)
            shoot("long-show", crowded, false, "Cool contest", long.nickname, "Start the show")
            shoot("long-acting", crowded, false, "Cool contest", long.nickname, "Start the show", set[0])
            shoot("long-result", crowded, true, "Cool contest", long.nickname, "Start the show", set[0], set[1 % set.size], set[0], set[1 % set.size], set[0])
            shoot("lone-picker", lone, false, "Cool contest")
            shoot("lone-show", lone, false, "Cool contest", lone.data.player.pokemon.first().nickname, "Start the show")
            val weak = lone.data.player.pokemon.first()
            val only = weak.activeMoves.first().name
            shoot("lone-result", lone, true, "Cool contest", weak.nickname, "Start the show", only, only, only, only, only)
        }
    }

    @Test
    fun worldMissionBoard() {
        val base = started()
        val world = app.pokeplan.world.WorldData(
            xp = 400, clears = mapOf("tiny-woods" to 1),
            missions = listOf(app.pokeplan.world.MissionProgress("explore-woods-3"), app.pokeplan.world.MissionProgress("gather-10", 10, true)),
            missionsDone = setOf("rescue-vulpix"),
        )
        val store = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), base.data.copy(world = world))), clock)
        val model = AppModel(store)
        model.worldExploreGuild = true; model.worldSection = app.pokeplan.ui.world.WorldSection.EXPLORE
        for ((name, scale) in listOf("world-board" to 1f, "world-board-xl" to 1.3f)) {
            render(name, height = 1700, fontScale = scale) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.WorldScreen(model) } } }
        }
    }

    @Test
    fun worldRescueNotice() {
        val jobs = app.pokeplan.world.Missions.all.filter { it.rescued != null }.take(3)
        for (dark in listOf(false, true)) {
            render("world-rescue-notice${if (dark) "-dark" else ""}", height = 640) {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            jobs.forEach { m -> app.pokeplan.ui.theme.TextBox { app.pokeplan.ui.world.RescueCall(m) } }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun worldRecruit() {
        val store = started()
        val mon = store.data.player.pokemon.first()
        val find = app.pokeplan.world.Find(37, "tiny-woods", 4, 0L)
        render("world-recruit-ask") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.RecruitCard(find, null, {}, {}, {}) } } }
        render("world-recruit-joined") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.world.RecruitCard(null, mon, {}, {}, {}) } } }
    }

    @Test
    fun onboarding() {
        pinDay()
        render("onboarding") { App(MemoryStorage(), focusTab = true, fixedClock = clock) }
    }

    @Test
    fun home() {
        pinDay()
        val store = started()
        store.changeSettings { it.copy(reduceMotion = true) }
        val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
        render("home") { App(storage, focusTab = true, fixedClock = clock) }
    }

    @Test
    fun homeUndo() {
        pinDay()
        val store = started()
        store.changeSettings { it.copy(reduceMotion = true) }
        store.completeTask(store.data.tasks.single().id)
        val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
        render("home-undo") { App(storage, focusTab = true, fixedClock = clock) }
    }

    @Test
    fun homeWithRewards() {
        pinDay()
        val store = started()
        store.changeSettings { it.copy(reduceMotion = true) }
        store.completeTask(store.data.tasks.single().id)
        clock.millis += 11_000
        store.tick()
        store.grant("rare-candy", 12)
        store.grant("berry-sweet", 2)
        val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
        render("home-rewards") { App(storage, focusTab = true, fixedClock = clock) }
    }

    @Test
    fun planShinyBuddy() {
        val store = started()
        val data = store.data.copy(player = store.data.player.copy(pokemon = store.data.player.pokemon.map { it.copy(isShiny = true) }))
        val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), data.copy(lastSeenVersion = app.pokeplan.ui.AppVersion.NAME)))
        render("home-buddy-shiny", frames = 47) { App(storage, focusTab = true, start = Place.HOME) }
    }

    @Test
    fun planTorchicAfterAnEvent() {
        val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 255) }
        store.completeTask(store.data.tasks.single().id)
        clock.millis += 11_000
        store.tick()
        val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
        render("home-buddy-event", frames = 30) { App(storage, focusTab = true, start = Place.HOME) }
    }

    @Test
    fun planBuddyAsleepDuringFocus() {
        val store = started()
        store.startFocus(25, deepFocus = false)
        val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
        render("home-buddy-asleep") { App(storage, focusTab = true, start = Place.HOME) }
    }

    @Test
    fun largeText() {
        pinDay()
        val store = started()
        store.changeSettings { it.copy(reduceMotion = true) }
        store.addTask("Write the report for the quarterly review", Rank.B, planned = store.today, estimateMinutes = 45)
        val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
        render("large-text-home", fontScale = 1.8f) { App(storage, focusTab = true, fixedClock = clock) }
        val model = AppModel(store)
        render("large-text-planner", fontScale = 1.8f) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { run { model.module = app.pokeplan.ui.screens.Module.PLAN; model.planSection = null; app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } } }
        }
    }

    /** The PLAN home screen the owner calls cluttered (REP-065): lead, overview, quick actions, party. */
    @Test
    fun planHome() {
        fun populated(): GameStore {
            val store = started()
            val lead = store.grantPokemon(25, "Quest: Pikachu")
            store.setInParty(lead.id, true)
            store.setPlanLead(lead.id)
            store.setInParty(store.grantPokemon(1, "Quest: Bulbasaur").id, true)
            store.setInParty(store.grantPokemon(4, "Quest: Charmander").id, true)
            store.addTask("Write the quarterly report for the whole team", Rank.B, planned = store.today, estimateMinutes = 45)
            store.addTask("Water the plants", Rank.E, planned = store.today, plannedTime = kotlinx.datetime.LocalTime(19, 0))
            store.addTask("Call the bank about the card", Rank.C, planned = store.today)
            store.addTask("Buy oat milk on the way home", Rank.D)
            store.addTask("Draft chapter two of the thesis", Rank.B, planned = store.today, estimateMinutes = 90)
            store.addTask("Read the chapter for book club", Rank.E, planned = store.today)
            return store
        }
        fun renderHome(name: String, dark: Boolean, empty: Boolean) {
            val store = populated()
            if (empty) store.data.tasks.filter { it.deletedAtMillis == null }.forEach { store.deleteTask(it.id) }
            val model = AppModel(store)
            render(name, height = 1400) {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        model.module = app.pokeplan.ui.screens.Module.PLAN
                        model.planSection = null
                        app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {}
                    }
                }
            }
        }
        renderHome("plan-home-light", dark = false, empty = false)
        renderHome("plan-home-dark", dark = true, empty = false)
        renderHome("plan-home-empty-light", dark = false, empty = true)
        renderHome("plan-home-empty-dark", dark = true, empty = true)
    }

    /** The Tasks workspace with the list keys and their counts, then one open card with the shared repeat editor. */
    @Test
    fun planTasksLists() {
        val store = started()
        val work = store.addList("Work", app.pokeplan.plan.TaskList.COLORS[0], app.pokeplan.plan.TaskList.ICONS[0])!!
        val personal = store.addList("Personal", app.pokeplan.plan.TaskList.COLORS[1], app.pokeplan.plan.TaskList.ICONS[1])!!
        store.addList("Resto", app.pokeplan.plan.TaskList.COLORS[2], app.pokeplan.plan.TaskList.ICONS[2])
        store.addTask(
            "Finish the quarterly report", Rank.B, planned = store.today, listId = work.id,
            plannedTime = kotlinx.datetime.LocalTime(9, 0), due = kotlinx.datetime.LocalDateTime(store.today, kotlinx.datetime.LocalTime(17, 0)),
        )
        store.addTask("Water the plants", Rank.E, planned = store.today.plus(kotlinx.datetime.DatePeriod(days = 1)), listId = personal.id)
        store.addTask(
            "Book the dentist", Rank.C, listId = personal.id,
            due = kotlinx.datetime.LocalDateTime(store.today.plus(kotlinx.datetime.DatePeriod(days = 3)), kotlinx.datetime.LocalTime(10, 0)),
        )
        store.addTask("Plan the weekend", Rank.D)
        val model = AppModel(store)
        model.tasksView = app.pokeplan.ui.plan.TasksView.ALL
        listOf(false, true).forEach { dark ->
            render("plan-tasks-lists-${if (dark) "dark" else "light"}") {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        model.module = app.pokeplan.ui.screens.Module.PLAN
                        model.planSection = app.pokeplan.ui.screens.PlanSection.TASKS
                        app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {}
                    }
                }
            }
        }
        val weekly = store.data.tasks.first { it.title.startsWith("Finish the quarterly") }
        store.makeRepeating(weekly.id, app.pokeplan.plan.Repeat.Weekly(every = 2, days = setOf(kotlinx.datetime.DayOfWeek.MONDAY, kotlinx.datetime.DayOfWeek.THURSDAY)))
        val fresh = AppModel(store)
    }

    /** The P1 surfaces: the Calendar guide and split tray, the task Schedule tab, and the Focus setup. */
    @Test
    fun planExperience() {
        val store = started()
        val work = store.addList("Work", app.pokeplan.plan.TaskList.COLORS[0], app.pokeplan.plan.TaskList.ICONS[0])!!
        val report = store.addTask(
            "Finish the quarterly report", Rank.B, planned = store.today, listId = work.id,
            plannedTime = kotlinx.datetime.LocalTime(9, 0), due = kotlinx.datetime.LocalDateTime(store.today, kotlinx.datetime.LocalTime(17, 0)),
        )
        store.addTask("Water the plants", Rank.E, planned = store.today)
        store.addTask("Plan the weekend", Rank.D)
        store.makeRepeating(report.id, app.pokeplan.plan.Repeat.Weekly(every = 2, days = setOf(kotlinx.datetime.DayOfWeek.MONDAY, kotlinx.datetime.DayOfWeek.THURSDAY)))
        val model = AppModel(store)
        listOf(false, true).forEach { dark ->
            render("plan-calendar-guide-${if (dark) "dark" else "light"}") {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        model.module = app.pokeplan.ui.screens.Module.PLAN
                        model.planSection = app.pokeplan.ui.screens.PlanSection.CALENDAR
                        app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {}
                    }
                }
            }
        }
        model.focusTaskId = report.id
        render("plan-focus-setup-light", height = 1400) {
            PixelTheme(false) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.FocusScreen(model) } }
        }
    }

    /** The P2 surfaces: the outstanding-task review, the quick add's templates and list, and the tray's suggested times. */
    @Test
    fun planP2() {
        val store = started()
        val work = store.addList("Work", app.pokeplan.plan.TaskList.COLORS[0], app.pokeplan.plan.TaskList.ICONS[0])!!
        val back = { n: Int -> store.today.minus(kotlinx.datetime.DatePeriod(days = n)) }
        store.addTask("Send the invoice to the printing company before the end of the month", Rank.B, planned = back(4), listId = work.id)
        store.addTask("Call the dentist", Rank.D, planned = back(2))
        store.addTask("Renew library card", Rank.E, planned = back(1))
        val weekly = store.addTask("Weekly report", Rank.B, estimateMinutes = 45, notes = "Send to Sam", listId = work.id)
        store.addSubtask(weekly.id, "Gather the numbers")
        store.saveTaskTemplate(weekly.id)
        store.addTask("Water the plants", Rank.E, planned = store.today, estimateMinutes = 15)
        store.addTask("Plan the weekend", Rank.D, estimateMinutes = 60)
        val busy = store.addTask("Team call", Rank.C, planned = store.today, plannedTime = kotlinx.datetime.LocalTime(11, 0), estimateMinutes = 60)
        val model = AppModel(store)
        val plan = app.pokeplan.plan.DayTimeline.build(store.data.tasks, store.today, store.now)
        listOf(false, true).forEach { dark ->
            val mode = if (dark) "dark" else "light"
            render("plan-p2-review-$mode", height = 1500) {
                PixelTheme(dark) {
                    Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        app.pokeplan.ui.plan.FromBeforePage(model) {}
                        app.pokeplan.ui.plan.TaskGroup("Open", store.data.tasks.filter { it.isOpen }, card = app.pokeplan.ui.plan.taskRows(model))
                    }
                }
            }
            render("plan-p2-quickadd-$mode", height = 1100) {
                PixelTheme(dark) {
                    Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) {
                        app.pokeplan.ui.plan.QuickAddBox(model, app.pokeplan.ui.plan.AddTo.TODAY, templatesOpen = true)
                    }
                }
            }
            render("plan-p2-quickadd-options-$mode", height = 1500) {
                PixelTheme(dark) {
                    Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) {
                        app.pokeplan.ui.plan.QuickAddBox(model, app.pokeplan.ui.plan.AddTo.TODAY, optionsOpen = true)
                    }
                }
            }
            render("plan-p2-suggest-$mode", height = 900) {
                PixelTheme(dark) {
                    Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) {
                        app.pokeplan.ui.plan.PlanSuggestionsBox(model, plan.tray + plan.undated, plan, store.today) {}
                    }
                }
            }
        }
        check(busy.id.isNotEmpty())
    }

    @Test
    fun berryPlots() {
        val hour = 3_600_000L
        val start = 1_000_000_000_000L
        val plots = listOf(
            app.pokeplan.base.Plot("plot-1", "spicy", start),
            app.pokeplan.base.Plot("plot-2", "sour", start - 3 * hour, watered = true),
            app.pokeplan.base.Plot("plot-3", "sweet", start - 5 * hour),
            app.pokeplan.base.Plot("plot-4", "bitter", start - 7 * hour - 12 * 60_000L),
        )
        listOf(false, true).forEach { dark ->
            listOf("growing" to start, "ripe" to start + 8 * hour).forEach { (label, now) ->
                render("berryplots-$label-${if (dark) "dark" else "light"}", frames = 3, width = 1080, height = 1000, density = 3f) {
                    PixelTheme(dark) {
                        Box(Modifier.fillMaxSize()) {
                            DayBackground(12, 0, dark = dark)
                            Box(Modifier.padding(horizontal = 16.dp, vertical = 24.dp)) {
                                app.pokeplan.ui.base.BerryPlotsPanel(plots, now, if (label == "ripe") "Gathered 2 sour berries." else null) {}
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun dayBackgrounds() {
        render("day-backgrounds", frames = 3) {
            androidx.compose.foundation.layout.Row(Modifier.fillMaxSize()) {
                listOf(7 to 0, 12 to 0, 20 to 0, 23 to 30).forEach { (h, m) ->
                    Box(Modifier.weight(1f).fillMaxSize()) { DayBackground(h, m) }
                }
            }
        }
    }

    @Test
    fun planner() {
        pinDay()
        val store = started()
        store.changeSettings { it.copy(reduceMotion = true) }
        store.addTask("Write the report", Rank.B, planned = store.today, estimateMinutes = 45)
        store.addTask("Reply to mail", Rank.E, planned = store.today)
        store.addSubtask(store.data.tasks.last().id, "Open the draft")
        store.addTask("Water the plants", Rank.D, planned = store.today.minus(kotlinx.datetime.DatePeriod(days = 2)))
        store.addTask("Read a chapter", Rank.D, planned = store.today)
        store.setPlannedTime(store.data.tasks.last().id, kotlinx.datetime.LocalTime(21, 0))
        store.addTask("Book the dentist", Rank.C, planned = store.today.plus(kotlinx.datetime.DatePeriod(days = 1)), estimateMinutes = 15)
        store.addTask("Pay the rent", Rank.B, planned = store.today.plus(kotlinx.datetime.DatePeriod(days = 3)))
        store.addTask("Buy stamps", Rank.E, planned = store.today.plus(kotlinx.datetime.DatePeriod(days = 3)))
        val groceries = store.addList("Groceries", app.pokeplan.plan.TaskList.COLORS[2], "sweet-apple")!!
        store.addList("Thesis", app.pokeplan.plan.TaskList.COLORS[5], "journal")
        store.addTask("Oat milk", Rank.E, listId = groceries.id)
        store.moveToList(store.data.tasks.first { it.title == "Buy stamps" }.id, groceries.id)
        store.addTask("Call the bank", Rank.C)
        store.addRecurring(app.pokeplan.plan.Task(id = "", title = "Stretch", createdAtMillis = 0L), app.pokeplan.plan.Recurrence(app.pokeplan.plan.Repeat.Daily(1), store.today))
        store.completeTask(store.data.tasks.first().id)
        clock.millis += 11_000
        store.tick()
        store.markRewardsSeen()
        val model = AppModel(store)
        render("planner", height = 3000) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { run { model.module = app.pokeplan.ui.screens.Module.PLAN; model.planSection = null; app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } } }
        }
        render("planner-today") {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { run { model.module = app.pokeplan.ui.screens.Module.PLAN; model.planSection = null; app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } } }
        }
        render("planner-soon") {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { model.tasksView = app.pokeplan.ui.plan.TasksView.UPCOMING; app.pokeplan.ui.plan.PlanView(model, app.pokeplan.ui.screens.PlanSection.TASKS, {}, {}, {}) } }
        }
        render("planner-done") {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { model.tasksView = app.pokeplan.ui.plan.TasksView.DONE; app.pokeplan.ui.plan.PlanView(model, app.pokeplan.ui.screens.PlanSection.TASKS, {}, {}, {}) } }
        }
        store.makeRepeating(store.data.tasks.first { it.title == "Pay the rent" }.id, app.pokeplan.plan.Repeat.Weekly())
        render("planner-all", height = 1700) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { model.tasksView = app.pokeplan.ui.plan.TasksView.ALL; app.pokeplan.ui.plan.PlanView(model, app.pokeplan.ui.screens.PlanSection.TASKS, {}, {}, {}) } }
        }
    }

    @Test
    fun plannerDay() {
        val model = plannerDayModel()
        model.eventsView = app.pokeplan.ui.plan.EventsView.DAY
        render("planner-day", height = 2400) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.PlanView(model, app.pokeplan.ui.screens.PlanSection.CALENDAR, {}, {}, {}) } }
        }
    }

    @Test
    fun plannerWeek() {
        val model = plannerDayModel()
        val store = model.store
        val gym = store.addTask("Gym", Rank.C, planned = store.today.plus(kotlinx.datetime.DatePeriod(days = 2)), estimateMinutes = 60)
        store.setPlannedTime(gym.id, kotlinx.datetime.LocalTime(17, 0))
        val study = store.addTask("Study for the quiz", Rank.B, planned = store.today.plus(kotlinx.datetime.DatePeriod(days = 4)), estimateMinutes = 120)
        store.setPlannedTime(study.id, kotlinx.datetime.LocalTime(14, 0))
        val colors = app.pokeplan.plan.TaskList.COLORS
        store.addAllDayEvent("Condo", store.today.plus(kotlinx.datetime.DatePeriod(days = 1)), store.today.plus(kotlinx.datetime.DatePeriod(days = 5)), colors[0])
        store.addAllDayEvent("RTO", store.today.plus(kotlinx.datetime.DatePeriod(days = 2)), color = colors[3])
        render("planner-week", height = 2400) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.PlanView(model, app.pokeplan.ui.screens.PlanSection.CALENDAR, {}, {}, {}, startWeek = true) } }
        }
    }

    @Test
    fun plannerMonth() {
        val store = started()
        val colors = app.pokeplan.plan.TaskList.COLORS
        val start = store.today
        fun day(n: Int) = start.plus(kotlinx.datetime.DatePeriod(days = n))
        store.addAllDayEvent("Home", day(-3), day(-1), colors[0])
        store.addAllDayEvent("Condo", day(0), day(4), colors[0])
        store.addAllDayEvent("Home", day(5), day(9), colors[0])
        listOf(0, 1, 2, 3).forEach { store.addAllDayEvent("RTO", day(it), color = colors[3]) }
        listOf(8, 9, 10).forEach { store.addAllDayEvent("WFH", day(it), color = colors[3]) }
        store.addEvent("The Odyssey", day(4), kotlinx.datetime.LocalTime(19, 0), 150, colors[1])
        store.addEvent("Gym", day(-20), kotlinx.datetime.LocalTime(18, 0), color = colors[2], repeat = app.pokeplan.plan.EventRepeat.WEEKLY)
        store.addTask("Pay the rent", Rank.B, planned = day(2))
        store.addTask("Book the dentist", Rank.C, planned = day(0))
        val model = AppModel(store)
        render("planner-month", height = 1700) {
            PixelTheme {
                Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                    app.pokeplan.ui.plan.EventsScreen(model, emptySet(), {}, startView = app.pokeplan.ui.plan.EventsView.MONTH)
                }
            }
        }
    }

    @Test
    fun plannerRepeatingEvent() {
        val store = started()
        val gym = store.addEvent("Gym", store.today, kotlinx.datetime.LocalTime(18, 0), color = app.pokeplan.plan.TaskList.COLORS[2], repeat = app.pokeplan.plan.EventRepeat.WEEKLY)
        store.endEventOn(gym.id, store.today.plus(kotlinx.datetime.DatePeriod(days = 63)))
        val model = AppModel(store)
        val shown = store.data.events.single().occurrences(store.today, store.today).single()
        render("planner-repeating-event", height = 1200) {
            PixelTheme {
                Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                    androidx.compose.foundation.layout.Column(Modifier.padding(16.dp)) { app.pokeplan.ui.plan.EventPanel(model, shown, {}) {} }
                }
            }
        }
    }

    private fun plannerDayModel(): AppModel {
        val store = started()
        val report = store.addTask("Write the report", Rank.B, planned = store.today, estimateMinutes = 90)
        store.setPlannedTime(report.id, kotlinx.datetime.LocalTime(9, 0))
        val call = store.addTask("Call the dentist", Rank.E, planned = store.today)
        store.setPlannedTime(call.id, kotlinx.datetime.LocalTime(10, 0))
        val run = store.addTask("Evening run", Rank.C, planned = store.today, estimateMinutes = 45)
        store.setPlannedTime(run.id, kotlinx.datetime.LocalTime(18, 30))
        store.addTask("Reply to mail", Rank.E, planned = store.today)
        store.addTask("Buy a birthday card", Rank.E)
        store.addEvent("Piano lesson", store.today, kotlinx.datetime.LocalTime(16, 0), 45)
        store.setShownCalendars(setOf(1L))
        val day = store.today
        fun at(h: Int, m: Int) = kotlinx.datetime.LocalDateTime(day, kotlinx.datetime.LocalTime(h, m))
        val calendars = object : CalendarSource {
            override fun permitted() = true
            override fun requestPermission(done: (Boolean) -> Unit) = done(true)
            override fun calendars() = listOf(app.pokeplan.plan.DeviceCalendar(1, "Work", "sophia@example.com"))
            override fun events(calendarIds: Set<Long>, from: kotlinx.datetime.LocalDate, to: kotlinx.datetime.LocalDate) = listOf(
                app.pokeplan.plan.CalendarEvent("standup", 1, "Team standup", at(9, 30), at(10, 0), color = 0xFF3F51B5),
                app.pokeplan.plan.CalendarEvent("lunch", 1, "Lunch with Sam", at(12, 0), at(13, 0), color = 0xFF0B8043),
                app.pokeplan.plan.CalendarEvent("bday", 1, "Mum's birthday", at(0, 0), kotlinx.datetime.LocalDateTime(day.plus(kotlinx.datetime.DatePeriod(days = 1)), kotlinx.datetime.LocalTime(0, 0)), allDay = true),
            )
        }
        return AppModel(store, calendars = calendars)
    }

    @Test
    fun focusSetup() {
        val model = AppModel(started())
        render("focus-setup") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.FocusScreen(model) } } }
    }

    @Test
    fun focusRunning() {
        val store = started()
        store.startFocus(25, deepFocus = true)
        val model = AppModel(store)
        render("focus-running") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.FocusScreen(model) } } }
    }

    private fun storeWithTeam(hatched: Int = 4): GameStore {
        val store = started()
        repeat(hatched) {
            store.startFocus(25, deepFocus = false)
            clock.millis += 25 * 60_000L + 1
            store.tickFocus()
        }
        store.grant("rare-candy", 30)
        store.grant("protein", 2)
        store.grant("berry-sweet", 3)
        store.feedRareCandy(store.data.player.buddyId!!, 12)
        return store
    }

    private fun collection(name: String, section: Int, open: Boolean = false, hatched: Int = 4, fontScale: Float = 1f, height: Int = 1080, everyone: Boolean = false, dark: Boolean = false, rank: Boolean = false, setup: (GameStore) -> Unit = {}) {
        val made = storeWithTeam(hatched).also(setup)
        val store = if (!rank) made else GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), made.data.copy(player = made.data.player.copy(trainerPoints = 700)))), clock)
        val model = AppModel(store)
        render(name, fontScale = fontScale, height = height) {
            PixelTheme(dark = dark) {
                Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                    app.pokeplan.ui.pokemon.CollectionScreen(model, section, if (open) store.data.player.buddyId else null, startPcEveryone = everyone)
                }
            }
        }
    }

    @Test
    fun collectionParty() = collection("collection-party", 0)

    @Test
    fun collectionPartyRegions() = collection("collection-party-regions", 0, hatched = 6) { store ->
        val plan = store.data.player.party.filter { it.id != store.data.player.buddyId }
        plan.take(2).forEach { store.setInParty(it.id, true, app.pokeplan.core.pokemon.PartyIds.CARE) }
        store.setCareLead(plan[1].id)
    }

    @Test
    fun pokedexEntry() {
        val store = storeWithTeam()
        store.grantPokemon(5, "test")
        val model = AppModel(store)
        val rows = app.pokeplan.core.dex.Dex.regionDex(app.pokeplan.core.dex.Region.KANTO).mapIndexed { i, s -> (i + 1) to s }
        render("pokedex-entry", height = 2200) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.pokemon.DexEntryScreen(model, rows, 5, {}, {}) } }
        }
    }

    @Test
    fun pokedexEntrySeenOnly() {
        val store = storeWithTeam()
        store.markSeen(listOf(41))
        val model = AppModel(store)
        val rows = app.pokeplan.core.dex.Dex.species.filter { it.id in 1..151 }.map { it.id to it }
        render("pokedex-entry-seen", height = 1100) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.pokemon.DexEntryScreen(model, rows, 41, {}, {}) } }
        }
    }

    @Test
    fun pokedexForms() {
        val store = storeWithTeam()
        store.grantPokemon(3, "test")
        val model = AppModel(store)
        val rows = app.pokeplan.core.dex.Dex.regionDex(app.pokeplan.core.dex.Region.KANTO).mapIndexed { i, s -> (i + 1) to s }
        render("pokedex-forms", height = 1400) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.pokemon.DexEntryScreen(model, rows, 3, {}, {}) } }
        }
    }

    private fun cutscene(name: String, frames: Int, still: Boolean, finishEvolution: Boolean = false, scene: (GameStore) -> app.pokeplan.ui.screens.Cutscene) {
        val store = storeWithTeam(hatched = 1)
        store.changeSettings { it.copy(reduceMotion = still) }
        store.markRewardsSeen()
        val model = AppModel(store)
        model.cutscene = scene(store)
        val timer = if (finishEvolution) kotlinx.coroutines.test.StandardTestDispatcher() else null
        render(name, frames = frames, timer = timer, advanceDelays = finishEvolution, verify = { rendered ->
            if (finishEvolution) {
                val lines = rendered.nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }
                assertTrue(lines.any { it.text.endsWith("evolved into Charmeleon!") }, "Missing evolution result: $lines")
            }
        }) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.CutsceneHost(model) } }
        }
    }

    @Test
    fun hatchEgg() = cutscene("hatch-egg", frames = 3, still = false) {
        app.pokeplan.ui.screens.Cutscene.Hatch(it.data.player.pokemon.last(), fromTask = false)
    }

    @Test
    fun hatchShiny() = cutscene("hatch-shiny", frames = 30, still = true) {
        app.pokeplan.ui.screens.Cutscene.Hatch(it.data.player.pokemon.last().copy(isShiny = true), fromTask = true)
    }

    @Test
    fun arrivalCare() = cutscene("arrival-care", frames = 60, still = true) {
        app.pokeplan.ui.screens.Cutscene.Hatch(it.data.player.pokemon.last(), fromTask = false, how = app.pokeplan.app.Origin.How.CARE_EGG)
    }

    private fun visitorEgg(name: String, still: Boolean, frames: Int) {
        val base = storeWithTeam(hatched = 1)
        val gift = base.data.player.pokemon.last()
        val origin = app.pokeplan.app.Origin(
            app.pokeplan.app.Origin.How.BEFRIENDED, app.pokeplan.core.dex.Region.CARE,
            visitor = app.pokeplan.app.VisitorOrigin(speciesId = 25, visitorId = "v-test", epochDay = 20_000L, note = "Befriended on a sunny day."),
        )
        val withOrigin = base.data.copy(origins = base.data.origins + (gift.id to origin))
        val store = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), withOrigin)), clock)
        store.changeSettings { it.copy(reduceMotion = still) }
        store.markRewardsSeen()
        val model = AppModel(store)
        model.cutscene = app.pokeplan.ui.screens.Cutscene.Hatch(gift, fromTask = false, how = app.pokeplan.app.Origin.How.BEFRIENDED)
        render(name, frames = frames) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.CutsceneHost(model) } }
        }
    }

    @Test
    fun visitorLeavesAnEgg() = visitorEgg("visitor-leaves-egg", still = true, frames = 30)

    @Test
    fun visitorLeavesAnEggMoving() = visitorEgg("visitor-leaves-egg-moving", still = false, frames = 170)

    @Test
    fun arrivalHeal() = cutscene("arrival-heal", frames = 60, still = true) {
        app.pokeplan.ui.screens.Cutscene.Hatch(it.data.player.pokemon.last(), fromTask = false, how = app.pokeplan.app.Origin.How.FIELD_EGG)
    }

    @Test
    fun arrivalMint() = cutscene("arrival-mint", frames = 60, still = true) {
        app.pokeplan.ui.screens.Cutscene.Hatch(it.data.player.pokemon.last().copy(isShiny = true), fromTask = false, how = app.pokeplan.app.Origin.How.LEDGER_EGG)
    }

    @Test
    fun evolution() = cutscene("evolution", frames = 30, still = true) {
        val before = it.grantPokemon(4, "test")
        app.pokeplan.ui.screens.Cutscene.Evolve(before, before.evolvedInto(5, "charmeleon"))
    }

    @Test
    fun evolutionAnimatedEnds() = cutscene("evolution-end", frames = 360, still = false, finishEvolution = true) {
        val before = it.grantPokemon(4, "test")
        app.pokeplan.ui.screens.Cutscene.Evolve(before, before.evolvedInto(5, "charmeleon"))
    }

    private fun evolving(name: String, from: Int, into: Int) {
        for ((stage, frames) in listOf("start" to 12, "flash" to 34, "end" to 260)) cutscene("evolving-$name-$stage", frames = frames, still = false) {
            val before = it.grantPokemon(from, "test")
            app.pokeplan.ui.screens.Cutscene.Evolve(before, before.evolvedInto(into, app.pokeplan.core.dex.Dex.defaultForm(into).identifier))
        }
    }

    @Test
    fun evolvingShortToTall() = evolving("tall", 129, 130)

    @Test
    fun evolvingPikachu() = evolving("pikachu", 25, 26)

    @Test
    fun evolvingToOlderArt() = evolving("older", 519, 520)

    @Test
    fun evolvingToAStill() = evolving("still", 731, 732)

    @Test
    fun spriteShadows() {
        val worst = listOf(41, 315, 478, 417, 411, 409, 482, 669, 479, 166, 483, 146, 264, 959, 25, 143)
        render("sprite-shadows", frames = 60, width = 1080, height = 2000, density = 2.625f) {
            PixelTheme {
                Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(12.dp)) {
                    worst.chunked(4).forEach { row -> Row { row.forEach { Sprite(it, false, "", size = 92.dp) } } }
                    worst.chunked(4).forEach { row -> Row { row.forEach { AnimatedSprite(it, false, "", size = 92.dp, animate = false) } } }
                }
            }
        }
    }

    @Test
    fun spritePoses() {
        val poses = listOf(SpriteAction.IDLE, SpriteAction.WALK_DOWN, SpriteAction.IDLE_SIDE, SpriteAction.WALK_SIDE, SpriteAction.HOP, SpriteAction.SLEEP)
        render("sprite-poses", frames = 60, width = 1080, height = 1400, density = 2.625f) {
            PixelTheme {
                Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(12.dp)) {
                    listOf(19, 98, 921, 41, 483).forEach { id -> Row { poses.forEach { AnimatedSprite(id, false, "", size = 64.dp, animate = false, action = it, fixedScale = 3, ground = 8.dp) } } }
                }
            }
        }
    }

    @Test
    fun largeTextPlaces() {
        listOf("home" to Place.HOME, "plan" to Place.PLAN, "planner" to Place.PLANNER, "focus" to Place.FOCUS, "care" to Place.CARE, "pokemon" to Place.COLLECTION, "me" to Place.ME, "world" to Place.WORLD).forEach { (name, place) ->
            val store = storeWithTeam()
            store.addTask("Write the report for the quarterly meeting with a long title that wraps", Rank.B, planned = store.today, estimateMinutes = 45)
            store.addTask("Reply to mail", Rank.E, planned = store.today)
            store.markRewardsSeen()
            store.markVersionSeen(AppVersion.NAME)
            val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
            render("xl-$name", fontScale = 1.3f) { App(storage, focusTab = true, start = place) }
        }
    }

    @Test
    fun emptyStates() {
        listOf("home" to Place.HOME, "planner" to Place.PLANNER, "focus" to Place.FOCUS, "care" to Place.CARE, "pokemon" to Place.COLLECTION, "world" to Place.WORLD, "me" to Place.ME).forEach { (name, place) ->
            val store = started()
            store.markRewardsSeen()
            store.markVersionSeen(AppVersion.NAME)
            val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
            render("empty-$name") { App(storage, focusTab = true, start = place) }
        }
    }

    private fun dark(name: String, place: Place) {
        val store = storeWithTeam()
        store.addTask("Write the report", Rank.B, planned = store.today, estimateMinutes = 45)
        store.addTask("Reply to mail", Rank.E, planned = store.today)
        store.changeSettings { it.copy(theme = app.pokeplan.app.ThemeMode.DARK) }
        store.markRewardsSeen()
        val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
        render(name) { App(storage, focusTab = true, start = place) }
    }

    @Test
    fun datePickerAndNumbers() {
        val today = kotlinx.datetime.LocalDate(2026, 11, 11)
        render("date-picker-saturday", height = 900) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.PixelDatePicker(kotlinx.datetime.LocalDate(2026, 11, 3), today, app.pokeplan.ui.theme.ModuleAccent.MINT.accent, {}, initiallyOpen = true, weekStart = kotlinx.datetime.DayOfWeek.SATURDAY) } }
        }
        listOf(false, true).forEach { dark ->
            render("date-picker-${if (dark) "dark" else "light"}", height = 900) {
                PixelTheme(dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        androidx.compose.foundation.layout.Column(Modifier.padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                            app.pokeplan.ui.screens.PixelDatePicker(kotlinx.datetime.LocalDate(2026, 11, 3), today, app.pokeplan.ui.theme.ModuleAccent.MINT.accent, {}, initiallyOpen = true)
                            androidx.compose.material3.Text("\u20B11,250.50   60 min   308   1,000.00", style = androidx.compose.material3.MaterialTheme.typography.bodyLarge)
                            androidx.compose.material3.Text("\u20B11,250.50   60 min   308", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun homeModules() {
        val store = storeWithTeam()
        store.markRewardsSeen()
        store.markVersionSeen(AppVersion.NAME)
        val model = AppModel(store)
        val mint = model.mint
        mint.addAccount("Daily", app.pokeplan.mint.AccountType.BANK, "PHP", 1_000_000)
        mint.addBill("Internet", "PHP", app.pokeplan.mint.Frequency.MONTHLY, store.today, 149_900)
        model.heal.logDrink(250)
        model.care.addRoutine("Stretch for five minutes")
        model.base.addChore("Take out the bins")
        model.link.addFollowUp("Reply to Ana", due = store.today)
        listOf(false, true).forEach { dark ->
            render("home-modules-${if (dark) "dark" else "light"}", height = 4800) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.HomeScreen(model) {} } }
            }
        }
        render("home-modules-large-text", fontScale = 1.8f, height = 6600) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.HomeScreen(model) {} } }
        }
        render("plan-compact-lead", height = 1100) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { model.module = app.pokeplan.ui.screens.Module.PLAN; model.planSection = null; app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } }
        }
    }

    @Test
    fun darkHome() = dark("dark-home", Place.HOME)

    @Test
    fun darkPlanner() = dark("dark-planner", Place.PLANNER)

    @Test
    fun darkFocus() = dark("dark-focus", Place.FOCUS)

    @Test
    fun darkPokemon() = dark("dark-pokemon", Place.COLLECTION)

    @Test
    fun darkMe() = dark("dark-me", Place.ME)

    @Test
    fun darkCare() = dark("dark-care", Place.CARE)

    @Test
    fun darkWorld() = dark("dark-world", Place.WORLD)

    @Test
    fun darkGear() = dark("dark-gear", Place.GEAR)

    @Test
    fun darkPlan() = dark("dark-plan", Place.PLAN)

    @Test
    fun moduleLeadStages() {
        val store = storeWithTeam(hatched = 7)
        store.markRewardsSeen(); store.markVersionSeen(AppVersion.NAME)
        val others = store.data.player.pokemon.filter { it.id != store.data.player.buddyId }
        val ids = app.pokeplan.core.pokemon.PartyIds
        listOf(ids.PLAN, ids.HEAL, ids.MINT, ids.BASE, ids.LINK).forEachIndexed { i, party -> others.getOrNull(i)?.let { store.setInParty(it.id, true, party) } }
        others.getOrNull(5)?.let { p -> store.worldAssign(0, listOf(p.id)) }
        val model = AppModel(store)
        for (dark in listOf(false, true)) {
            val tag = if (dark) "dark" else "light"
            for (module in listOf(app.pokeplan.ui.screens.Module.PLAN, app.pokeplan.ui.screens.Module.HEAL, app.pokeplan.ui.screens.Module.MINT, app.pokeplan.ui.screens.Module.BASE, app.pokeplan.ui.screens.Module.LINK, app.pokeplan.ui.screens.Module.WORLD)) {
                model.module = module
                render("lead-$tag-${module.name.lowercase()}", height = 1500) { PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } } }
            }
        }
        model.module = null
    }

    @Test
    fun moduleAccentsBothPalettes() {
        val store = storeWithTeam()
        store.addTask("Write the report", Rank.B, planned = store.today, estimateMinutes = 45)
        store.markRewardsSeen(); store.markVersionSeen(AppVersion.NAME)
        val model = AppModel(store)
        model.care.addRoutine("Drink a glass of water", kotlinx.datetime.LocalTime(9, 0))
        for (dark in listOf(false, true)) {
            val tag = if (dark) "dark" else "light"
            fun shot(name: String, content: @Composable () -> Unit) = render("accent-$tag-$name") { PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { content() } } }
            shot("home") { app.pokeplan.ui.screens.HomeScreen(model) {} }
            shot("modules") { model.module = null; app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} }
            shot("plan") { model.module = app.pokeplan.ui.screens.Module.PLAN; model.planSection = null; app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} }
            shot("care") { model.module = app.pokeplan.ui.screens.Module.CARE; model.careSection = null; app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} }
            shot("world") { app.pokeplan.ui.world.WorldScreen(model) }
            shot("planner") { model.module = app.pokeplan.ui.screens.Module.PLAN; model.planSection = app.pokeplan.ui.screens.PlanSection.TASKS; model.tasksView = app.pokeplan.ui.plan.TasksView.TODAY; app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} }
            shot("heal") { model.module = app.pokeplan.ui.screens.Module.HEAL; model.healSection = null; app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} }
            shot("gear") { app.pokeplan.ui.gear.GearScreen(model) {} }
        }
        model.module = null; model.planSection = null
    }

    @Test
    fun collectionPc() = collection("collection-pc", 1, hatched = 14)

    @Test
    fun collectionPcEveryone() = collection("collection-pc-everyone", 1, hatched = 8, height = 1400, everyone = true)

    @Test
    fun collectionPcEveryoneDark() = collection("collection-pc-everyone-dark", 1, hatched = 8, height = 1400, everyone = true, dark = true)

    private fun levelUpMany(name: String, dark: Boolean = false, fontScale: Float = 1f, candies: Int = 400, owned: Int = 60, vararg taps: String) {
        val made = storeWithTeam(1)
        val species = listOf(6, 448, 25, 94, 133, 134, 123, 4, 179, 1).map { app.pokeplan.core.dex.Dex.defaultForm(it) }
        val first = made.data.player.pokemon.first()
        val more = List(owned) { i ->
            val form = species[i % species.size]
            first.copy(id = "l$i", speciesId = form.speciesId, formIdentifier = form.identifier, nickname = app.pokeplan.core.dex.Dex.species(form.speciesId).name, level = if (i < 10) 52 - i * 4 else 20, inParty = i == 0)
        }
        val player = made.data.player
        val bag = player.inventory.remove("rare-candy", player.inventory["rare-candy"]).add("rare-candy", candies)
        val store = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), made.data.copy(player = player.copy(pokemon = player.pokemon + more, inventory = bag, trainerPoints = 700)))), clock)
        val model = AppModel(store)
        val tap: (ImageComposeScene) -> Unit = { scene ->
            fun tree(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = listOf(n) + n.children.flatMap { tree(it) }
            fun words(n: androidx.compose.ui.semantics.SemanticsNode) =
                n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().map { it.text } + n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty()
            var nanos = frameNanos
            (listOf("Level up") + taps).forEach { label ->
                val node = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }
                    .filter { n -> androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config && tree(n).any { t -> words(t).any { it == label || it.startsWith("$label, ") } } }.minBy { tree(it).size }
                node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke()
                repeat(20) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(15) }
            }
            frameNanos = nanos
        }
        render(name, fontScale = fontScale, height = 1140, interact = tap) {
            PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.pokemon.CollectionScreen(model, 1) } }
        }
    }

    private val levelUpPicks = arrayOf("Eevee", "Vaporeon", "Scyther", "Charmander", "Mareep")

    @Test
    fun levelUpManyFirst() = levelUpMany("level-up-many-first")

    @Test
    fun levelUpManyChosen() = levelUpMany("level-up-many-chosen", dark = true, taps = levelUpPicks)

    @Test
    fun levelUpManyShort() = levelUpMany("level-up-many-short", candies = 90, taps = levelUpPicks + "One level higher" + "One level higher")

    @Test
    fun levelUpManyLargeText() = levelUpMany("level-up-many-large", dark = true, fontScale = 1.5f, taps = levelUpPicks)

    @Test
    fun levelUpManyDone() = levelUpMany("level-up-many-done", dark = true, taps = levelUpPicks + "Level up 5")

    @Test
    fun levelUpManyWholeLevel() = levelUpMany("level-up-many-level", candies = 2_400, owned = 320, taps = arrayOf("Any", "Lv. 20 (311)", "All 311 shown"))

    @Test
    fun levelUpManyWholeLevelDone() = levelUpMany("level-up-many-level-done", candies = 2_400, owned = 320, taps = arrayOf("Any", "Lv. 20 (311)", "All 311 shown", "Level up 311"))

    @Test
    fun collectionPcBoxes() = collection("collection-pc-boxes", 1, hatched = 40)

    @Test
    fun collectionDex() = collection("collection-dex", 2) { s ->
        s.markSeen(app.pokeplan.core.dex.Dex.regionDex(app.pokeplan.core.dex.Region.PLAN).take(2).map { it.id })
    }

    @Test
    fun collectionDexIndex() = collection("collection-dex-index", 2, hatched = 3) { s ->
        s.markSeen(app.pokeplan.core.dex.Dex.regionDex(app.pokeplan.core.dex.Region.PLAN).take(2).map { it.id })
    }

    @Test
    fun collectionBag() = collection("collection-bag", 3)

    private fun bagStocked(s: GameStore) {
        listOf("super-candy", "thunder-stone", "link-cord", "lure-fire", "everstone", "bottle-cap", "nature-mint", "ability-capsule", "tera-shard-fire", "lucky-egg").forEach { s.grant(it, 2) }
    }

    @Test
    fun collectionBagItems() = collection("collection-bag-items", 3, hatched = 6, height = 2600, rank = true, setup = ::bagStocked)

    @Test
    fun collectionBagItemsDark() = collection("collection-bag-items-dark", 3, hatched = 6, height = 2600, dark = true, rank = true, setup = ::bagStocked)

    @Test
    fun lures() {
        val base = storeWithTeam(6)
        app.pokeplan.core.pokemon.Lures.all.forEach { base.grant(it, 2) }
        val data = base.data.copy(player = base.data.player.copy(lures = listOf(
            app.pokeplan.core.pokemon.ActiveLure(app.pokeplan.core.pokemon.LureKind.TYPE, "FIRE", sure = true, scope = "care", left = 7),
            app.pokeplan.core.pokemon.ActiveLure(app.pokeplan.core.pokemon.LureKind.REGION, "LINK", scope = "all"),
        )))
        val store = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), data)), clock)
        val model = AppModel(store)
        render("lures", height = 1500) {
            PixelTheme {
                Column(Modifier.fillMaxSize().background(Pixel.Paper).padding(Spacing.M), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Spacing.S)) {
                    app.pokeplan.ui.pokemon.ActiveLures(model, store.data.player.lures)
                    app.pokeplan.ui.theme.TextBox { app.pokeplan.ui.pokemon.LureSetup(model, "max-lure-ghost") {} }
                    app.pokeplan.ui.theme.TextBox {
                        Column {
                            listOf("lure-fire", "max-lure-water", "super-lure", "max-lure-rarity", "region-lure-care", "max-region-lure-link", "shiny-lure", "special-lure").chunked(4).forEach { row ->
                                androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Spacing.M)) {
                                    row.forEach { app.pokeplan.ui.ItemIcon(it, size = app.pokeplan.ui.theme.Sizes.IconL) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun whom(name: String, item: String, dark: Boolean = false, hatched: Int = 12) {
        val base = storeWithTeam(hatched).also(::bagStocked)
        val text = GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), base.data.copy(player = base.data.player.copy(trainerPoints = 700)))
        val store = GameStore(MemoryStorage(text), clock)
        val model = AppModel(store)
        render(name, height = 1500) {
            PixelTheme(dark = dark) {
                Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(Spacing.M)) {
                    app.pokeplan.ui.theme.TextBox { app.pokeplan.ui.pokemon.WhomBox(model, item, {}) {} }
                }
            }
        }
    }

    @Test
    fun bagWhomUse() = whom("bag-whom-use", "protein")

    @Test
    fun bagWhomHoldDark() = whom("bag-whom-hold-dark", "lucky-egg", dark = true)

    @Test
    fun bagWhomEvolve() = whom("bag-whom-evolve", "super-candy", hatched = 3)

    @Test
    fun bagWhomNobody() = whom("bag-whom-nobody", "thunder-stone", hatched = 1)

    @Test
    fun collectionMart() = collection("collection-mart", 4, height = 1600)

    @Test
    fun collectionMartDark() = collection("collection-mart-dark", 4, height = 1600, dark = true)

    @Test
    fun pokemonDetail() = collection("pokemon-detail", 0, open = true)

    private fun pokemonDetailFull(name: String, fontScale: Float, height: Int) {
        val base = storeWithTeam()
        val text = GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), base.data.copy(player = base.data.player.copy(trainerPoints = 700)))
        val store = GameStore(MemoryStorage(text), clock)
        val model = AppModel(store)
        render(name, fontScale = fontScale, height = height) {
            PixelTheme {
                Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                    app.pokeplan.ui.pokemon.PokemonDetail(model, store.data.player.party.last()) {}
                }
            }
        }
    }

    @Test
    fun pokemonDetailWhole() = pokemonDetailFull("pokemon-detail-whole", 1f, 2700)

    @Test
    fun pokemonDetailLargeText() = pokemonDetailFull("pokemon-detail-large-text", 1.8f, 4300)

    private fun me(name: String, section: Int) = meStore(name) { model ->
        app.pokeplan.ui.screens.MeScreen(model, section)
    }

    private fun modules(name: String, module: app.pokeplan.ui.screens.Module?, plan: app.pokeplan.ui.screens.PlanSection? = null) =
        meStore(name, prepare = { it.module = module; it.planSection = plan }) { model -> app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} }

    private fun meStore(name: String, prepare: (AppModel) -> Unit = {}, height: Int = 1080, fontScale: Float = 1f, dark: Boolean = false, interact: (ImageComposeScene) -> Unit = {}, content: @Composable (AppModel) -> Unit) {
        val store = storeWithTeam()
        val t = store.addTask("Write the report", Rank.B, planned = store.today)
        clock.millis += 11 * 60_000L
        store.completeTask(t.id)
        clock.millis += 11_000
        store.tick()
        val model = AppModel(store).also(prepare)
        render(name, fontScale = fontScale, height = height, interact = interact) {
            PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { content(model) } }
        }
    }

    @Test
    fun me() = me("me", -1)

    private fun fakeUpdates(release: UpdateRelease? = null, downloaded: Boolean = false, allowInstall: Boolean = true) = object : app.pokeplan.ui.updates.UpdateAccess {
        override var problem: String? = null
            private set
        override suspend fun check(): UpdateRelease? = release
        override suspend fun download(release: UpdateRelease, onProgress: (Int) -> Unit): Boolean = true
        override fun downloaded(release: UpdateRelease): Boolean = downloaded
        override suspend fun install(release: UpdateRelease): Boolean = true
        override fun canInstall(): Boolean = allowInstall
        override fun openInstallSettings() {}
        override fun openReleasePage(release: UpdateRelease) {}
    }

    /** The About page and its Updates box in each state a player can meet. */
    private fun meAbout(name: String, dark: Boolean = false, downloaded: Boolean = false, allowInstall: Boolean = true, release: UpdateRelease? = null) {
        val model = AppModel(storeWithTeam(), updates = fakeUpdates(release, downloaded, allowInstall))
        render(name, height = 1400) {
            PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.MeScreen(model, 9) } }
        }
    }

    @Test
    fun meAboutPage() = meAbout("me-about")

    @Test
    fun meAboutPageDark() = meAbout("me-about-dark", dark = true)

    /** A release one minor version above the one this build says it is, so the screenshots stay an update after a bump. */
    private fun newerRelease(): UpdateRelease {
        val parts = AppVersion.NAME.split('.').mapNotNull { it.toIntOrNull() }
        val version = if (parts.size == 3) "${parts[0]}.${parts[1] + 1}.0" else "9.9.9"
        return UpdateRelease(
            version, 400, 121_591_547L, "a".repeat(64), tag = "v$version",
            patches = listOf(
                UpdatePatch(
                    fromVersion = AppVersion.NAME, fromBuild = AppVersion.BUILD.toLong(),
                    asset = "patch-${AppVersion.NAME}-to-$version.patch.gz", sizeBytes = 4_461_963L, sha256 = "b".repeat(64),
                ),
            ),
        )
    }

    @Test
    fun meAboutUpdate() = meAbout("me-about-update", release = newerRelease())

    @Test
    fun meAboutUpdateDark() = meAbout("me-about-update-dark", dark = true, release = newerRelease())

    @Test
    fun meAboutInstallPermission() = meAbout("me-about-install-permission", downloaded = true, allowInstall = false, release = newerRelease())

    /** The Me menu says Update beside Settings once a newer release is known. */
    @Test
    fun meUpdateBadge() {
        val model = AppModel(storeWithTeam(), updates = fakeUpdates(newerRelease()))
        render("me-update-badge") {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.MeScreen(model, -1) } }
        }
    }

    @Test
    fun modulesMenu() = modules("modules", null)

    @Test
    fun modulesMenuDark() = meStore("modules-dark", prepare = { it.module = null }, dark = true) { model ->
        app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {}
    }

    @Test
    fun planMenu() = modules("plan", app.pokeplan.ui.screens.Module.PLAN)

    @Test
    fun sideMenu() = listOf(Triple(false, 1f, "light"), Triple(true, 1f, "dark"), Triple(false, 1.3f, "xl")).forEach { (dark, scale, tone) ->
        val open: (ImageComposeScene) -> Unit = { scene -> tapClock = frameNanos; tapAt(scene, 488f, 52f); frameNanos = tapClock }
        for (module in listOf(app.pokeplan.ui.screens.Module.PLAN, app.pokeplan.ui.screens.Module.MINT, app.pokeplan.ui.screens.Module.WORLD)) {
            meStore("side-menu-${module.name.lowercase()}-$tone", prepare = { it.module = module }, fontScale = scale, dark = dark, interact = open) { model ->
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } }
            }
        }
    }

    @Test
    fun formPieces() = listOf(Triple(false, 1f, "light"), Triple(true, 1f, "dark"), Triple(false, 1.3f, "xl")).forEach { (dark, scale, tone) ->
        render("form-pieces-$tone", fontScale = scale, frames = 8) {
            PixelTheme(dark = dark) {
                Column(Modifier.fillMaxSize().background(Pixel.Paper)) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame(), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                        app.pokeplan.ui.screens.FormHeadline("Pay the water bill")
                        app.pokeplan.ui.screens.FormBox {
                            Column {
                                app.pokeplan.ui.screens.SettingLine("Account", "Wallet", {})
                                app.pokeplan.ui.screens.SettingLine("Repeats", "Every month on the last working day, until I stop it", {})
                                app.pokeplan.ui.screens.SettingLine("Reminder", "", {}, "Add a reminder")
                                app.pokeplan.ui.screens.SettingLine("Counts toward", "Home and utilities", {})
                            }
                        }
                    }
                    app.pokeplan.ui.screens.PageFoot { app.pokeplan.ui.theme.PixelButton("Save", {}, Modifier.fillMaxWidth(), Pixel.Blue, main = true) }
                    app.pokeplan.ui.screens.PageFoot {
                        app.pokeplan.ui.theme.PixelButton("Skip", {}, Modifier.weight(1f), Pixel.InkSoft)
                        app.pokeplan.ui.theme.PixelButton("Pay", {}, Modifier.weight(1f), Pixel.Blue, main = true)
                    }
                }
            }
        }
    }

    @Test
    fun sectionsSheet() = meStore("sections-sheet", prepare = { it.module = app.pokeplan.ui.screens.Module.HEAL }) { model ->
        app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {}
        val rows = app.pokeplan.ui.heal.HealSection.menu.map { app.pokeplan.ui.screens.MenuEntry(it.name, it.icon, it.label) }
        app.pokeplan.ui.screens.NavSheet("Heal", {}) { app.pokeplan.ui.screens.MenuRows(rows) {} }
    }

    /** A finger pull down at the top of the Modules list: the search bar is revealed from there. */
    private fun pullToSearch(scene: ImageComposeScene) {
        val x = 270f
        var y = 420f
        scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, androidx.compose.ui.geometry.Offset(x, y), type = androidx.compose.ui.input.pointer.PointerType.Touch)
        repeat(30) {
            y += 8f
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Move, androidx.compose.ui.geometry.Offset(x, y), type = androidx.compose.ui.input.pointer.PointerType.Touch)
        }
        scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, androidx.compose.ui.geometry.Offset(x, y), type = androidx.compose.ui.input.pointer.PointerType.Touch)
    }

    private fun tap(scene: ImageComposeScene, x: Float, y: Float) {
        scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, androidx.compose.ui.geometry.Offset(x, y), type = androidx.compose.ui.input.pointer.PointerType.Touch)
        scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, androidx.compose.ui.geometry.Offset(x, y), type = androidx.compose.ui.input.pointer.PointerType.Touch)
    }

    @Test
    fun modulesSearch() = meStore("modules-search", prepare = { it.module = null }, interact = ::pullToSearch) { model ->
        app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {}
    }

    @Test
    fun linkPeopleSearch() = link("link-people-search", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1300, interact = ::pullToSearch)

    @Test
    fun planMenuFull() = meStore("plan-full", prepare = { it.module = app.pokeplan.ui.screens.Module.PLAN; it.store.markRewardsSeen() }, height = 3200) { model ->
        app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {}
    }

    @Test
    fun planGrowth() = me("plan-growth", 2)

    @Test
    fun planNotes() = listOf("light" to 1f, "dark" to 1f, "large" to 1.3f).forEach { (look, fontScale) ->
        val body = "## Shared responsibility\n\nAWS secures the cloud; **you** secure what is *in* it.\n- [x] Read the IAM page\n- [ ] Watch the video\n<details><summary>Who patches the guest OS?</summary>\nThe customer.\n</details>\n\n```quiz\n{\"questions\":[{\"type\":\"choice\",\"q\":\"Which service stores objects in the cloud?\",\"choices\":[\"Simple Storage Service, which keeps objects in buckets and is built to be durable across several locations\",\"EC2\",\"IAM\"],\"answer\":\"Simple Storage Service, which keeps objects in buckets and is built to be durable across several locations\"},{\"type\":\"matching\",\"q\":\"Match each.\",\"pairs\":[[\"S3\",\"Storage\"],[\"EC2\",\"Servers\"]]}]}\n```"
        listOf("list", "menu", "reader", "writing", "quiz", "overview", "score", "questions", "question", "matching").forEach { state ->
            val model = AppModel(storeWithTeam(), noteFiles = null, notesStorage = app.pokeplan.app.storage.MemoryStorage()).also { it.module = app.pokeplan.ui.screens.Module.PLAN; it.planSection = app.pokeplan.ui.screens.PlanSection.NOTES }
            val store = model.openNotes()!!
            fun add(id: String, title: String, words: String, folder: String) = store.import(app.pokeplan.plan.notes.Note(id, title, words, folder), replace = false)
            add("n2", "Garden ideas", "Move the herbs to the sunny side", "Home")
            add("n4", "", "A note with no title\nIts second line, long enough that it has to be cut off at the end of the row", "Recipes")
            add("n5", "Wi-Fi and meter numbers", "Router, water meter, breaker box", "Home")
            add("n3", "Packing list", "- [x] Passport\n- [x] Charger\n- [x] Rain jacket\n- [ ] Camera", "Home")
            store.setType("n3", app.pokeplan.plan.notes.NoteType.CHECKLIST)
            store.setType("n5", app.pokeplan.plan.notes.NoteType.REFERENCE)
            add("n1", "Cloud practitioner: the shared responsibility model", body, "Certifications")
            store.pin("n1", true)
            if (state == "quiz" || state == "overview" || state == "score") {
                val asked = listOf("Who patches the guest OS of EC2?" to "The customer", "Which service stores objects?" to "S3", "Which service runs code without servers?" to "Lambda", "Who secures the data centres?" to "AWS",
                    "What gives a user access?" to "An IAM policy", "What copies data to another region?" to "Replication", "Which plan costs less for steady use?" to "Savings Plans", "What watches spending?" to "Budgets")
                val json = asked.joinToString(",\n") { (q, a) -> "{\"type\":\"choice\",\"q\":\"$q\",\"choices\":[\"$a\",\"${if (a == "AWS") "The customer" else "AWS"}\",\"Nobody\"],\"answer\":\"$a\"}" }
                store.import(app.pokeplan.plan.notes.Note("n1", "Cloud practitioner", "```quiz\n{\"questions\":[\n$json\n]}\n```", "Certifications"), replace = true)
                store.settings(app.pokeplan.plan.notes.NotesSettings(shuffleQuestions = false, shuffleChoices = false))
            }
            model.notesAt = when (state) {
                "reader", "writing" -> app.pokeplan.ui.plan.notes.NotesAt.Reading("n1")
                "quiz", "overview", "score" -> app.pokeplan.ui.plan.notes.NotesAt.Quizzing("n1")
                "questions" -> app.pokeplan.ui.plan.notes.NotesAt.Questions("n1")
                "question" -> app.pokeplan.ui.plan.notes.NotesAt.Asking("n1", 0)
                "matching" -> app.pokeplan.ui.plan.notes.NotesAt.Asking("n1", 1)
                else -> app.pokeplan.ui.plan.notes.NotesAt.Listing
            }
            // The menu and the writing page are reached the way a player reaches them.
            val reach: (ImageComposeScene) -> Unit = { scene ->
                fun all(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = listOf(n) + n.children.flatMap(::all)
                val nodes = scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }
                if (state == "menu") nodes.first { n -> androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config && ("Menu" in n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty() || n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text == "Menu" }) }
                    .config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke()
                var beat = 2_000_000_000L
                fun tap(word: String) {
                    scene.semanticsOwners.flatMap { all(it.rootSemanticsNode) }.first { n ->
                        androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config && (n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty() + n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().map { it.text }).contains(word)
                    }.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke()
                    repeat(6) { scene.render(beat).close(); beat += 50_000_000; Thread.sleep(8) }
                }
                if (state == "quiz") { tap("The customer"); tap("Next"); tap("AWS") }
                if (state == "overview" || state == "score") {
                    tap("The customer"); tap("Next"); tap("AWS"); tap("Next"); tap("Skip"); tap("AWS"); tap("Next"); tap("Overview")
                    if (state == "score") tap("Finish, 5 left open")
                }
                if (state == "writing") nodes.first { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.EditableText)?.text?.startsWith("AWS secures") == true }
                    .config[androidx.compose.ui.semantics.SemanticsActions.RequestFocus].action!!.invoke()
            }
            render("plan-notes-$state-$look", height = if (state == "list") 1500 else 1080, fontScale = fontScale, interact = reach) {
                PixelTheme(look == "dark") { app.pokeplan.ui.plan.notes.NotesFullScreen(model) }
            }
        }
    }

    @Test
    fun planSettingsNotes() = listOf(false, true).forEach { dark ->
        val model = AppModel(storeWithTeam(), noteFiles = null, notesStorage = app.pokeplan.app.storage.MemoryStorage()).also { it.module = app.pokeplan.ui.screens.Module.PLAN; it.planSection = app.pokeplan.ui.screens.PlanSection.SETTINGS }
        render("plan-settings-notes-${if (dark) "dark" else "light"}", height = 3200) {
            PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } }
        }
    }

    @Test
    fun aiPrompt() {
        val model = AppModel(started())
        model.mint.addAccount("GCash", app.pokeplan.mint.AccountType.CASH, "PHP", 500_000)
        render("ai-prompt-page", height = 1200) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.AiPromptPage(model) {} } }
        }
        render("ai-prompt-names", height = 1200, interact = { scene ->
            val at = androidx.compose.ui.geometry.Offset(60f, 832f)
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, at)
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, at)
        }) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.AiPromptPage(model) {} } }
        }
        render("ai-prompt-me", height = 1200) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.MeScreen(model, -1) } }
        }
    }

    @Test
    fun aiPromptOnAModule() {
        val model = AppModel(started())
        render("ai-module-prompt", height = 600, minBytes = 2_000) {
            PixelTheme {
                Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                    androidx.compose.foundation.layout.Column { app.pokeplan.ui.plan.AiSettingsGroup(model) }
                }
            }
        }
    }

    @Test
    fun addToPokeLife() = listOf(false, true).forEach { dark ->
        val store = started()
        val call = store.addTask("Call the landlord", Rank.C).id
        val file = """{"pokelife":1,"items":[{"op":"add","to":"plan.task","fields":{"title":"Book the dentist","planned":"2027-01-04","time":"09:30"}},
               {"op":"add","to":"base.shopping","fields":{"name":"Oat milk"}},
               {"op":"update","to":"plan.task","id":"$call","was":{},"fields":{"done":true}},
               {"op":"add","to":"mint.expense","fields":{"amount":"120"}}]}"""
        val refused = "{\"pokelife\":9}"
        listOf("text" to "Buy oat milk", "ai" to file, "bad" to refused).forEach { (name, shared) ->
            val model = AppModel(store).also { it.pendingShare = app.pokeplan.ui.PendingShare(shared) }
            render("share-$name-${if (dark) "dark" else "light"}", height = 1200, minBytes = 2_000) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.ShareScreen(model) } }
            }
        }
        val money = AppModel(store)
        if (money.mint.data.accounts.isEmpty()) money.mint.addAccount("GCash", app.pokeplan.mint.AccountType.CASH, "PHP", 500_000)
        val cats = money.mint.data.categories.filter { it.kind == app.pokeplan.mint.CategoryKind.EXPENSE }.take(2).map { it.name }
        val spent = """{"pokelife":1,"items":[{"op":"add","to":"mint.expense","fields":{"amount":"1250","account":"GCash","payee":"Market","date":"yesterday","time":"6pm","split":"${cats[0]} 1000, ${cats[1]} 250"}}]}"""
        listOf("words" to "Dentist tomorrow 9am", "split" to spent).forEach { (name, shared) ->
            val model = AppModel(store).also { it.pendingShare = app.pokeplan.ui.PendingShare(shared) }
            if (model.mint.data.accounts.isEmpty()) model.mint.addAccount("GCash", app.pokeplan.mint.AccountType.CASH, "PHP", 500_000)
            render("share-$name-${if (dark) "dark" else "light"}", height = 1200, minBytes = 2_000) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.ShareScreen(model) } }
            }
        }
        val large = AppModel(store).also { it.pendingShare = app.pokeplan.ui.PendingShare("Buy oat milk\nThe unsweetened one") }
        render("share-large-${if (dark) "dark" else "light"}", height = 1200, fontScale = 1.3f) {
            PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.ShareScreen(large) } }
        }
        val results = AppModel(store).also {
            it.aiChanges = listOf(
                app.pokeplan.app.ai.AiChange("Book the dentist", app.pokeplan.app.ai.AiOutcome.ADDED, "2027-01-04, 09:30, rank C", "PLAN", undo = { true }),
                app.pokeplan.app.ai.AiChange("Oat milk", app.pokeplan.app.ai.AiOutcome.ADDED, "", "BASE", undo = { true }),
                app.pokeplan.app.ai.AiChange("Expense", app.pokeplan.app.ai.AiOutcome.LEFT_OUT, "Account is needed.", "MINT"),
            )
        }
        render("share-results-${if (dark) "dark" else "light"}", height = 1200) {
            PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.AiChangesSheet(results) } }
        }
    }

    @Test
    fun aboutCredits() = listOf(false, true).forEach { dark ->
        render("about-credits-${if (dark) "dark" else "light"}", height = 1800) {
            PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.theme.TextBox { app.pokeplan.ui.screens.CreditsList() } } }
        }
    }

    @Test
    fun meHome() = me("me-home", -1)

    private fun care(name: String, section: app.pokeplan.ui.care.CareSection?, height: Int = 1080, careParty: Int = 0, visiting: Boolean = false, fontScale: Float = 1f, dark: Boolean = false, skipOne: Boolean = false, journalDraft: String = "", calm: Boolean = false, journalEntries: Int = 0, fresh: Boolean = false, unlogged: Boolean = false, interact: (ImageComposeScene) -> Unit = {}, page: app.pokeplan.ui.care.CarePage? = null) {
        val store = storeWithTeam()
        store.markRewardsSeen()
        store.data.player.pokemon.filter { it.id != store.data.player.buddyId }.take(careParty).forEach { store.setInParty(it.id, true, app.pokeplan.core.pokemon.PartyIds.CARE) }
        val model = AppModel(store)
        val care = model.care
        // fresh: a save with no Care record yet (REP-056 first use); unlogged: records but no diary card today.
        if (!fresh) {
            val water = care.addRoutine("Drink a glass of water", kotlinx.datetime.LocalTime(9, 0))
            val stretch = care.addRoutine("Stretch for five minutes")
            care.addRoutine("Wind down without the phone", kotlinx.datetime.LocalTime(22, 0))
            care.completeRoutine(water.id)
            if (skipOne) care.skipRoutine(stretch.id)
            care.practiseSkill("stop")
            if (!unlogged) care.saveDiary(mapOf(app.pokeplan.care.Emotion.JOY to 3, app.pokeplan.care.Emotion.FEAR to 2), skills = setOf("stop"), note = "A calm morning")
            care.write("Tea with a friend after work.", tags = setOf("People"))
            repeat(journalEntries) { care.write("Entry ${it + 2}: a quiet evening.", tags = setOf("Self")) }
        }
        model.module = app.pokeplan.ui.screens.Module.CARE
        model.careSection = section
        if (calm) model.careSection = app.pokeplan.ui.care.CareSection.CALM
        model.journalDraft = journalDraft
        model.carePage = if (page is app.pokeplan.ui.care.CarePage.Day) app.pokeplan.ui.care.CarePage.Day(care.today) else if (page is app.pokeplan.ui.care.CarePage.History) app.pokeplan.ui.care.CarePage.History(care.data.routines.first().id) else page
        if (visiting) care.visitors().first().let { v -> care.startVisit(v.speciesId); care.visitAct(app.pokeplan.care.CareAction.WORDS) }
        render(name, fontScale = fontScale, height = height, interact = interact) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } } }
    }

    private fun heal(name: String, section: app.pokeplan.ui.heal.HealSection?, height: Int = 1500, healParty: Int = 0, fontScale: Float = 1f, empty: Boolean = false, dark: Boolean = false, sleep: Boolean = false, wellness: Int = 0, weightOn: Boolean = false, charts: Boolean = false, range: Int? = null, group: app.pokeplan.heal.ReadingGroup? = null, period: Boolean = false) {
        val store = storeWithTeam()
        store.markRewardsSeen()
        store.data.player.pokemon.filter { it.id != store.data.player.buddyId }.take(healParty).forEach { store.setInParty(it.id, true, app.pokeplan.core.pokemon.PartyIds.HEAL) }
        val model = AppModel(store)
        if (weightOn) model.heal.setTodayMetric(app.pokeplan.heal.TodayMetric.WEIGHT, true)
        if (!empty) {
            val heal = model.heal
            heal.setFieldResearch(true)
            heal.logActivity(app.pokeplan.heal.ActivityType.WALK, 35, note = "Along the river")
            heal.logDrink(250); heal.logDrink(330)
            heal.logSleep(clock.millis - 9 * 3_600_000L, clock.millis - 2 * 3_600_000L)
            heal.logMeasurement(app.pokeplan.heal.MeasureType.WEIGHT, 68.4, "kg")
            heal.addGoal(app.pokeplan.heal.GoalKind.WEEKLY_ACTIVE_MINUTES, 150)
            heal.setHydrationTarget(2000)
            val med = heal.addMedication(
                "Metformin", "500 mg", "With breakfast", listOf(kotlinx.datetime.LocalTime(8, 0), kotlinx.datetime.LocalTime(20, 0)),
                startDay = model.store.today, supplyLeft = 12, refillAt = 4,
            ).record
            if (med != null) heal.logDose(med.id, model.store.today, kotlinx.datetime.LocalTime(8, 0), app.pokeplan.heal.DoseStatus.TAKEN)
            heal.addMedication("Vitamin D", startDay = model.store.today, supplyLeft = 5)
            heal.saveAppointment(app.pokeplan.heal.Appointment("", "Dental cleaning", model.store.today, kotlinx.datetime.LocalTime(14, 30), "Smile Clinic"))
            heal.saveSymptom(app.pokeplan.heal.SymptomRecord("", "Headache", clock.millis - 3_600_000L, model.store.today, app.pokeplan.heal.Severity.MILD))
            heal.saveHealthNote(app.pokeplan.heal.HealthNote("", model.store.today, "Slept better with the window open"))
            if (section == app.pokeplan.ui.heal.HealSection.WELLNESS && wellness == 2) {
                val t = clock.millis
                val p = "huawei-screen"; val app_ = "com.huawei.health"
                heal.importFromProvider(app.pokeplan.heal.ProviderRead(listOf(
                    app.pokeplan.heal.Imported.Steps(p, app_, "steps:a", 8321, t - 60_000),
                    app.pokeplan.heal.Imported.Steps(p, app_, "steps:b", 12045, t - 86_400_000L),
                    app.pokeplan.heal.Imported.Vital(p, app_, "hl:a", app.pokeplan.heal.VitalType.HEART_RATE_LOW, 54.0, t - 60_000),
                    app.pokeplan.heal.Imported.Vital(p, app_, "hh:a", app.pokeplan.heal.VitalType.HEART_RATE_HIGH, 118.0, t - 60_000),
                    app.pokeplan.heal.Imported.Vital(p, app_, "sl:a", app.pokeplan.heal.VitalType.SLEEP_LENGTH, 442.0, t - 60_000),
                    app.pokeplan.heal.Imported.Vital(p, app_, "spl:a", app.pokeplan.heal.VitalType.SPO2_LOW, 94.0, t - 60_000),
                    app.pokeplan.heal.Imported.Vital(p, app_, "sph:a", app.pokeplan.heal.VitalType.SPO2_HIGH, 99.0, t - 60_000),
                    app.pokeplan.heal.Imported.Vital(p, app_, "rhr:a", app.pokeplan.heal.VitalType.RESTING_HEART_RATE, 58.0, t - 60_000),
                    app.pokeplan.heal.Imported.Vital(p, app_, "spo2:a", app.pokeplan.heal.VitalType.SPO2, 97.0, t - 60_000),
                    app.pokeplan.heal.Imported.Vital(p, app_, "skin:a", app.pokeplan.heal.VitalType.SKIN_TEMPERATURE, 34.1, t - 60_000),
                    app.pokeplan.heal.Imported.Vital(p, app_, "stress:a", app.pokeplan.heal.VitalType.STRESS, 31.0, t - 60_000),
                    app.pokeplan.heal.Imported.Vital(p, app_, "sleepscore:a", app.pokeplan.heal.VitalType.SLEEP_SCORE, 81.0, t - 60_000),
                ), 0, t))
            }
            store.markRewardsSeen()
        }
        if (charts) seedHealCharts(model)
        if (period) model.healData.periods.maxByOrNull { it.day }?.let { model.heal.setPeriodDays(it.day, 5) }
        model.module = app.pokeplan.ui.screens.Module.HEAL
        model.healSection = if (sleep) app.pokeplan.ui.heal.HealSection.WELLNESS else section
        model.healWellnessTab = if (sleep) 4 else wellness
        model.healReadingGroup = group
        model.healPeriodOpen = period
        range?.let { model.healChartRange = it }
        render(name, fontScale = fontScale, height = height) { PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } } }
    }

    /** 28 days of drinks, walks, nights, weights, steps and Huawei-style readings, with gaps, so the charts have something to draw (REP-064). */
    private fun seedHealCharts(model: AppModel) {
        val heal = model.heal
        val zone = kotlinx.datetime.TimeZone.currentSystemDefault()
        val today = model.store.today
        fun at(daysAgo: Int, h: Int, m: Int = 0) = kotlinx.datetime.LocalDateTime(today.minus(kotlinx.datetime.DatePeriod(days = daysAgo)), kotlinx.datetime.LocalTime(h, m)).toInstant(zone).toEpochMilliseconds()
        val p = "huawei-screen"; val app_ = "com.huawei.health"
        val read = ArrayList<app.pokeplan.heal.Imported>()
        for (d in 0 until 28) {
            if (d % 5 != 3) { heal.logDrink(250 + (d * 37) % 300, atMillis = at(d, 9)); heal.logDrink(330 + (d * 53) % 400, atMillis = at(d, 13)); if (d % 2 == 0) heal.logDrink(500, atMillis = at(d, 17)) }
            if (d % 3 != 1) heal.logActivity(app.pokeplan.heal.ActivityType.WALK, 20 + (d * 7) % 55, endedAtMillis = at(d, 18))
            if (d in 0..20 && d % 6 != 4) heal.logSleep(at(d + 1, 21 + d % 3, 15 * (d % 4)), at(d, 6 + d % 2, 10 * (d % 5)))
            if (d % 7 == 2) heal.logSleep(at(d, 14), at(d, 14, 40))
            if (d % 3 == 0) heal.logMeasurement(app.pokeplan.heal.MeasureType.WEIGHT, 68.4 + ((d * 37) % 9 - 4) * 0.1, "kg", atMillis = at(d, 7, 12))
            if (d % 4 != 2) read += app.pokeplan.heal.Imported.Steps(p, app_, "steps:$d", 4000 + (d * 911) % 8000, at(d, 21))
            if (d % 5 != 1) {
                read += app.pokeplan.heal.Imported.Vital(p, app_, "hl:$d", app.pokeplan.heal.VitalType.HEART_RATE_LOW, 50.0 + d % 7, at(d, 21))
                read += app.pokeplan.heal.Imported.Vital(p, app_, "hh:$d", app.pokeplan.heal.VitalType.HEART_RATE_HIGH, 105.0 + (d * 5) % 40, at(d, 21))
                read += app.pokeplan.heal.Imported.Vital(p, app_, "spl:$d", app.pokeplan.heal.VitalType.SPO2_LOW, 92.0 + d % 4, at(d, 21))
                read += app.pokeplan.heal.Imported.Vital(p, app_, "sph:$d", app.pokeplan.heal.VitalType.SPO2_HIGH, 97.0 + d % 3, at(d, 21))
                read += app.pokeplan.heal.Imported.Vital(p, app_, "stress:$d", app.pokeplan.heal.VitalType.STRESS, 25.0 + (d * 11) % 40, at(d, 21))
                read += app.pokeplan.heal.Imported.Vital(p, app_, "skin:$d", app.pokeplan.heal.VitalType.SKIN_TEMPERATURE, 33.6 + (d % 6) * 0.2, at(d, 21))
            }
        }
        // Four finished cycles and the one running, as Huawei's Cycle Calendar page gives them (8.3).
        listOf(112 to 29, 83 to 28, 55 to 31, 24 to 29, 0 to null).forEach { (ago, len) ->
            read += app.pokeplan.heal.Imported.Period(p, app_, "period:$ago", today.minus(kotlinx.datetime.DatePeriod(days = ago)), len, at(ago, 21))
        }
        heal.importFromProvider(app.pokeplan.heal.ProviderRead(read, 0, model.store.nowMillis))
        heal.markHuaweiRead()
    }

    /** REP-161, REP-192: the four HEAL pages as lists, light, dark and large text. */
    @Test
    fun healLists() = listOf(Triple("light", false, 1f), Triple("dark", true, 1f), Triple("large", false, 1.3f)).forEach { (tone, dark, scale) ->
        val h = if (scale > 1f) 1500 else 1100
        heal("heal-list-today-$tone", null, height = h, fontScale = scale, dark = dark, charts = true)
        heal("heal-list-body-$tone", app.pokeplan.ui.heal.HealSection.WELLNESS, height = h, fontScale = scale, dark = dark, charts = true)
        heal("heal-list-activity-$tone", app.pokeplan.ui.heal.HealSection.ACTIVITY, height = h, fontScale = scale, dark = dark, charts = true)
        heal("heal-list-records-$tone", app.pokeplan.ui.heal.HealSection.RECORDS, height = h, fontScale = scale, dark = dark)
    }

    /** REP-213: a metric's own page for each kind, and the period calendar. */
    @Test
    fun healMetricPages() = listOf(Triple("light", false, 1f), Triple("dark", true, 1f), Triple("large", false, 1.3f)).forEach { (tone, dark, scale) ->
        val w = app.pokeplan.ui.heal.HealSection.WELLNESS
        val h = if (scale > 1f) 1500 else 1200
        heal("heal-page-water-$tone", w, height = h, fontScale = scale, dark = dark, charts = true, wellness = 1)
        heal("heal-page-sleep-$tone", w, height = h, fontScale = scale, dark = dark, charts = true, wellness = 4)
        heal("heal-page-measures-$tone", w, height = h, fontScale = scale, dark = dark, charts = true, weightOn = true, wellness = 2)
        heal("heal-page-steps-$tone", w, height = h, fontScale = scale, dark = dark, charts = true, wellness = 3, group = app.pokeplan.heal.ReadingGroup.STEPS)
        heal("heal-page-period-$tone", w, height = h, fontScale = scale, dark = dark, charts = true, wellness = 3, period = true)
    }

    /** REP-056 HEAL first use: a save with no record (every line "Not logged", one lead key), the same with weight turned on, a used save with the repeat keys, and Settings, both palettes at 1.3x. */
    @Test
    fun healFirstUse() = listOf(false, true).forEach { dark ->
        val tone = if (dark) "dark" else "light"
        heal("heal-first-use-$tone", null, height = 2600, fontScale = 1.3f, dark = dark, empty = true)
        heal("heal-first-use-weight-$tone", null, height = 2800, fontScale = 1.3f, dark = dark, empty = true, weightOn = true)
        heal("heal-first-use-used-$tone", null, height = 3200, fontScale = 1.3f, dark = dark, weightOn = true)
        heal("heal-first-use-settings-$tone", app.pokeplan.ui.heal.HealSection.SETTINGS, height = 2600, fontScale = 1.3f, dark = dark, empty = true)
        heal("heal-first-use-body-$tone", app.pokeplan.ui.heal.HealSection.WELLNESS, height = 2000, fontScale = 1.3f, dark = dark, empty = true, wellness = 2)
    }

    /** REP-064 charts first, lists behind a pull-down: Water, Exercise, Sleep, Body and a Readings list, 28 days of data with gaps, light and dark. */
    @Test
    fun healCharts() = listOf(false, true).forEach { dark ->
        val tone = if (dark) "dark" else "light"
        val wellness = app.pokeplan.ui.heal.HealSection.WELLNESS
        heal("heal-charts-overview-$tone", wellness, height = 2600, dark = dark, charts = true, weightOn = true)
        heal("heal-charts-water-$tone", wellness, height = 2400, dark = dark, charts = true, wellness = 1)
        heal("heal-charts-body-$tone", wellness, height = 2200, dark = dark, charts = true, wellness = 2, weightOn = true)
        heal("heal-charts-readings-$tone", wellness, height = 2000, dark = dark, charts = true, wellness = 3)
        heal("heal-charts-exercise-$tone", app.pokeplan.ui.heal.HealSection.ACTIVITY, height = 2000, dark = dark, charts = true)
        heal("heal-charts-sleep-$tone", app.pokeplan.ui.heal.HealSection.ACTIVITY, height = 2600, dark = dark, charts = true, sleep = true)
    }

    /** REP-064 dashboard: the 90 day range, a reading's detail with the skin temperature average, the period history, and the overview at 1.3x text. */
    @Test
    fun healDashboardDetails() {
        val wellness = app.pokeplan.ui.heal.HealSection.WELLNESS
        heal("heal-charts-water-90", wellness, height = 2400, charts = true, wellness = 1, range = 90)
        heal("heal-charts-skin", wellness, height = 2400, charts = true, wellness = 3, group = app.pokeplan.heal.ReadingGroup.SKIN_TEMPERATURE)
        heal("heal-charts-period", wellness, height = 2000, charts = true, wellness = 3, period = true)
        heal("heal-charts-overview-xl", wellness, height = 3600, fontScale = 1.3f, charts = true, weightOn = true)
    }

    @Test
    fun healChartsLargeText() = heal("heal-charts-sleep-xl", app.pokeplan.ui.heal.HealSection.ACTIVITY, height = 3200, fontScale = 1.3f, charts = true, sleep = true)

    @Test
    fun healMenu() = heal("heal-menu", null, height = 2400, healParty = 3)

    @Test
    fun healMenuEmptyShowsTheTutorialAndNoScore() = heal("heal-menu-empty", null, height = 2000, empty = true)

    @Test
    fun healMenuDark() = heal("heal-menu-dark", null, height = 2400, healParty = 3, dark = true)

    @Test
    fun healFoodPages() {
        val store = storeWithTeam()
        val model = AppModel(store)
        fun food(name: String, serving: String, kcal: Double, protein: Double?) = model.heal.saveFood(
            app.pokeplan.heal.Food("", name, serving, app.pokeplan.heal.Nutrients(listOfNotNull(app.pokeplan.heal.Nutrient.KCAL to kcal, protein?.let { app.pokeplan.heal.Nutrient.PROTEIN to it }).toMap())),
        ).record!!
        val rice = food("Garlic rice", "1 cup", 242.0, 4.4)
        val adobo = food("Chicken adobo", "1 serving", 412.0, null)
        model.heal.logFood(rice.id, 1.0, app.pokeplan.heal.MealSlot.BREAKFAST)
        model.heal.logFood(adobo.id, 1.0, app.pokeplan.heal.MealSlot.LUNCH)
        model.heal.logFood(rice.id, 2.0, app.pokeplan.heal.MealSlot.LUNCH)
        model.heal.saveMealOf("Usual lunch", model.healData.meals)
        listOf(
            "day" to app.pokeplan.ui.heal.FoodScreen.Day,
            "add" to app.pokeplan.ui.heal.FoodScreen.Add,
            "portion" to app.pokeplan.ui.heal.FoodScreen.Portion(rice.id),
            "new" to app.pokeplan.ui.heal.FoodScreen.Edit(null),
        ).forEach { (name, screen) ->
            render("heal-food-$name", height = 1300) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.heal.FoodView(model, screen) } } }
        }
    }

    @Test
    fun healGoals() {
        val store = storeWithTeam()
        val model = AppModel(store)
        listOf(app.pokeplan.heal.GoalKind.WEEKLY_ACTIVE_MINUTES to 150, app.pokeplan.heal.GoalKind.WEEKLY_WORKOUTS to 3, app.pokeplan.heal.GoalKind.WEEKLY_STRENGTH_DAYS to 2, app.pokeplan.heal.GoalKind.DAILY_STEPS to 8000).forEach { model.heal.addGoal(it.first, it.second) }
        model.heal.logActivity(app.pokeplan.heal.ActivityType.WALK, 40)
        model.heal.logActivity(app.pokeplan.heal.ActivityType.STRENGTH, 30, endedAtMillis = store.nowMillis - 3_600_000)
        model.heal.setFoodTarget(app.pokeplan.heal.Nutrient.PROTEIN, 90.0)
        val egg = model.heal.saveFood(app.pokeplan.heal.Food("", "Eggs", "2", app.pokeplan.heal.Nutrients(mapOf(app.pokeplan.heal.Nutrient.PROTEIN to 52.0)))).record!!
        model.heal.logFood(egg.id, 1.0, app.pokeplan.heal.MealSlot.LUNCH)
        val at = store.nowMillis - 1_000
        model.heal.importFromProvider(app.pokeplan.heal.ProviderRead(listOf(app.pokeplan.heal.Imported.Steps(app.pokeplan.heal.HealImport.PROVIDER_HEALTH_CONNECT, "android", "steps:${store.today}", 4_911, at)), at - 86_400_000L, at, false))
        model.healSection = app.pokeplan.ui.heal.HealSection.ACTIVITY
        render("heal-activity-goals-week", height = 1600) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.HEAL) { app.pokeplan.ui.heal.HealScreen(model) } } } }
        model.healGoalsOpen = true
        render("heal-goals", height = 1400) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.HEAL) { app.pokeplan.ui.heal.HealScreen(model) } } } }
    }

    @Test
    fun healMethods() {
        val store = storeWithTeam()
        store.markRewardsSeen()
        store.data.player.pokemon.first { it.id != store.data.player.buddyId }.let { store.setInParty(it.id, true, app.pokeplan.core.pokemon.PartyIds.HEAL) }
        val model = AppModel(store)
        model.heal.setFieldResearch(true)
        model.heal.setHydrationTarget(2000)
        model.heal.addGoal(app.pokeplan.heal.GoalKind.WEEKLY_ACTIVE_MINUTES, 150)
        model.heal.logActivity(app.pokeplan.heal.ActivityType.WALK, 40)
        model.heal.logDrink(500, atMillis = clock.millis - 5 * 3_600_000L)
        model.heal.logDrink(250)
        model.heal.logSleep(clock.millis - 9 * 3_600_000L, clock.millis - 2 * 3_600_000L)
        listOf(1, 3, 4, 6).forEach { model.heal.logSleep(clock.millis - it * 86_400_000L - (9 - it % 2) * 3_600_000L, clock.millis - it * 86_400_000L - 2 * 3_600_000L) }
        model.heal.saveAppointment(app.pokeplan.heal.Appointment("", "Dentist", model.store.today, kotlinx.datetime.LocalTime(14, 30)))
        repeat(7) { store.healFound(app.pokeplan.core.life.PokemonMethod.SAFARI_ZONE) }
        store.healFound(app.pokeplan.core.life.PokemonMethod.FISHING_ROD)
        store.healFound(app.pokeplan.core.life.PokemonMethod.POKEMON_SLEEP)
        repeat(2) { store.healFound(app.pokeplan.core.life.PokemonMethod.POKEMON_CENTER) }
        store.markRewardsSeen()
        val med = model.heal.addMedication("Metformin", "500 mg", times = listOf(kotlinx.datetime.LocalTime(8, 0), kotlinx.datetime.LocalTime(20, 0))).record!!
        model.heal.logDose(med.id, model.store.today, kotlinx.datetime.LocalTime(8, 0), app.pokeplan.heal.DoseStatus.TAKEN)
        model.heal.saveSymptom(app.pokeplan.heal.SymptomRecord("", "Headache", clock.millis - 3_600_000L, model.store.today, app.pokeplan.heal.Severity.MILD))
        model.heal.logActivity(app.pokeplan.heal.ActivityType.STRENGTH, 50, endedAtMillis = clock.millis - 3 * 86_400_000L)
        model.heal.logMeasurement(app.pokeplan.heal.MeasureType.WEIGHT, 68.4, "kg")
        store.markRewardsSeen()
        model.module = app.pokeplan.ui.screens.Module.HEAL
        fun shot(name: String, section: app.pokeplan.ui.heal.HealSection?, tab: Int = 0, height: Int = 1520) {
            model.healSection = section
            model.healWellnessTab = tab
            render(name, height = height) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } } }
        }
        shot("heal-method-body", app.pokeplan.ui.heal.HealSection.WELLNESS, 0)
        shot("heal-method-activity", app.pokeplan.ui.heal.HealSection.ACTIVITY)
        shot("heal-method-water", app.pokeplan.ui.heal.HealSection.WELLNESS, 1)
        shot("heal-method-sleep", app.pokeplan.ui.heal.HealSection.WELLNESS, 4)
        shot("heal-method-records", app.pokeplan.ui.heal.HealSection.RECORDS)
        repeat(3) { store.healFound(app.pokeplan.core.life.PokemonMethod.SAFARI_ZONE) }
        repeat(3) { store.healFound(app.pokeplan.core.life.PokemonMethod.POKEMON_CENTER) }
        shot("heal-method-records-egg", app.pokeplan.ui.heal.HealSection.RECORDS)
        clock.millis += 2 * 3_600_000L
        shot("heal-method-today", null, height = 2000)
        shot("heal-method-activity-ready", app.pokeplan.ui.heal.HealSection.ACTIVITY)
    }

    @Test
    fun healSymptomForm() {
        val store = storeWithTeam()
        val model = AppModel(store)
        model.heal.saveSymptom(app.pokeplan.heal.SymptomRecord("", "Headache", clock.millis - 3_600_000L, store.today, app.pokeplan.heal.Severity.MILD))
        render("heal-symptom-form", height = 1700) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.heal.RecordFormPage(model, app.pokeplan.ui.heal.RecordForm.Symptom(model.healData.symptoms.single())) {} } }
        }
    }

    @Test
    fun healRecordsBelowTheMedicines() = heal("heal-records-all", app.pokeplan.ui.heal.HealSection.RECORDS, height = 2200)

    @Test
    fun healReadings() = heal("heal-readings", app.pokeplan.ui.heal.HealSection.WELLNESS, height = 2200, wellness = 3)

    @Test
    fun healReadingsDark() = heal("heal-readings-dark", app.pokeplan.ui.heal.HealSection.WELLNESS, height = 2200, dark = true, wellness = 3)

    @Test
    fun healActivity() = heal("heal-activity", app.pokeplan.ui.heal.HealSection.ACTIVITY, height = 2000)

    @Test
    fun healMedications() = heal("heal-medications", app.pokeplan.ui.heal.HealSection.RECORDS, height = 2400)

    @Test
    fun healMedicationsDark() = heal("heal-medications-dark", app.pokeplan.ui.heal.HealSection.RECORDS, height = 2400, dark = true)

    @Test
    fun healMedicationsEmpty() = heal("heal-medications-empty", app.pokeplan.ui.heal.HealSection.RECORDS, height = 1800, empty = true)

    @Test
    fun largeTextHeal() {
        heal("heal-xl-menu", null, height = 4200, healParty = 3, fontScale = 1.3f)
        app.pokeplan.ui.heal.HealSection.entries.forEach { heal("heal-xl-${it.name.lowercase()}", it, height = 2400, fontScale = 1.3f) }
    }

    private fun mint(name: String, section: app.pokeplan.ui.mint.MintSection?, height: Int = 1500, mintParty: Int = 0, fontScale: Float = 1f, empty: Boolean = false, dark: Boolean = false, hide: Boolean = false, bills: Boolean = false, settings: ((AppModel) -> Unit)? = null, gate: Boolean = false, interact: (ImageComposeScene) -> Unit = {}) {
        val store = storeWithTeam()
        store.markRewardsSeen()
        store.data.player.pokemon.filter { it.id != store.data.player.buddyId }.take(mintParty).forEach { store.setInParty(it.id, true, app.pokeplan.core.pokemon.PartyIds.MINT) }
        val model = AppModel(store, gate = if (gate) object : app.pokeplan.app.platform.DeviceGate { override fun available() = true; override fun authenticate(onResult: (Boolean) -> Unit) {}; override fun leftAt() = 0L } else null)
        if (!empty) {
            val mint = model.mint
            val bank = mint.addAccount("Daily account", app.pokeplan.mint.AccountType.BANK, "PHP", 4_250_000, suffix = "4821", group = "Daily spending", card = "blue").record!!
            val wallet = mint.addAccount("E-wallet", app.pokeplan.mint.AccountType.EWALLET, "PHP", 350_000, card = "gold").record!!
            val card = mint.addAccount("Credit card", app.pokeplan.mint.AccountType.CREDIT_CARD, "PHP", 0).record!!
            mint.record(app.pokeplan.mint.TxType.INCOME, 3_500_000, bank.id, categoryId = "cat-salary", payee = "Salary")
            mint.record(app.pokeplan.mint.TxType.EXPENSE, 184_550, bank.id, categoryId = "cat-food", payee = "Wet market")
            mint.record(app.pokeplan.mint.TxType.EXPENSE, 62_000, wallet.id, categoryId = "cat-transport", payee = "Commute")
            mint.record(app.pokeplan.mint.TxType.EXPENSE, 320_000, card.id, categoryId = "cat-shopping", payee = "Shoes")
            mint.record(app.pokeplan.mint.TxType.TRANSFER, 500_000, bank.id, toAccountId = wallet.id)
            mint.addBudget(800_000, "PHP", app.pokeplan.mint.BudgetPeriod.MONTHLY, "cat-food")
            mint.addBudget(2_000_000, "PHP", app.pokeplan.mint.BudgetPeriod.MONTHLY, null)
            mint.addBill("Internet", "PHP", app.pokeplan.mint.Frequency.MONTHLY, model.store.today, 149_900)
            mint.addBill("Electricity", "PHP", app.pokeplan.mint.Frequency.MONTHLY, model.store.today, null)
            if (hide) mint.setHideValues(true)
            store.markRewardsSeen()
        }
        settings?.invoke(model)
        model.module = app.pokeplan.ui.screens.Module.MINT
        model.mintSection = section
        if (bills) model.mintPlansTab = 1
        render(name, fontScale = fontScale, height = height, minBytes = if (gate && section == null) 3_000 else 5_000, interact = interact) { PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } } }
    }

    private fun press(scene: ImageComposeScene, label: String) {
        fun tree(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = listOf(n) + n.children.flatMap(::tree)
        val node = scene.semanticsOwners.flatMap { tree(it.rootSemanticsNode) }.first { n ->
            androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config && tree(n).any { c ->
                c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty().any { it.startsWith(label) } ||
                    c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { it.text.startsWith(label) }
            }
        }
        node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke()
        repeat(20) { scene.render(frameNanos).close(); frameNanos += 50_000_000; Thread.sleep(20) }
    }

    private fun mintReports(name: String, height: Int = 1700, fontScale: Float = 1f, dark: Boolean = false, hide: Boolean = false, span: app.pokeplan.mint.TrendSpan? = null, gap: Boolean = false, interact: (ImageComposeScene) -> Unit = {}) =
        mint(name, app.pokeplan.ui.mint.MintSection.PLANS, height, fontScale = fontScale, dark = dark, interact = interact, settings = { model ->
            val mint = model.mint
            val bank = model.mintData.accounts.first()
            val food = listOf(620_000L, 690_000L, 640_000L, 730_000L, 710_000L)
            val dining = listOf(410_000L, 530_000L, 390_000L, 620_000L, 480_000L)
            for (back in 1..5) {
                if (gap && back == 3) continue
                val at = app.pokeplan.kit.Calendars.addMonths(app.pokeplan.kit.Periods.monthStart(model.store.today), -back).toEpochDays() * 86_400_000L + 2 * 86_400_000L
                mint.record(app.pokeplan.mint.TxType.INCOME, 3_800_000, bank.id, categoryId = "cat-salary", atMillis = at)
                mint.record(app.pokeplan.mint.TxType.EXPENSE, 1_200_000, bank.id, categoryId = "cat-rent", atMillis = at)
                mint.record(app.pokeplan.mint.TxType.EXPENSE, food[back - 1], bank.id, categoryId = "cat-food", atMillis = at)
                mint.record(app.pokeplan.mint.TxType.EXPENSE, dining[back - 1], bank.id, categoryId = "cat-dining", atMillis = at)
            }
            if (hide) mint.setHideValues(true)
            model.store.markRewardsSeen()
            model.mintChartSpan = span
            model.mintPlansTab = 2
        })

    @Test
    fun mintReportsCharts() = mintReports("mint-reports")

    @Test
    fun mintReportsMore() {
        mintReports("mint-reports-flow", height = 2200, interact = { press(it, "Money in and spent") })
        mintReports("mint-reports-category", interact = { press(it, "Eating out") })
        mintReports("mint-reports-gap", height = 2200, gap = true, interact = { press(it, "Money in and spent") })
        mintReports("mint-reports-weeks", span = app.pokeplan.mint.TrendSpan.WEEKS)
        mintReports("mint-reports-year", span = app.pokeplan.mint.TrendSpan.YEAR)
        mintReports("mint-reports-hidden", hide = true)
        mintReports("mint-reports-dark", dark = true)
        mintReports("mint-reports-xl", height = 2600, fontScale = 1.3f)
    }

    @Test
    fun arrivalHome() = cutscene("arrival-home", frames = 60, still = true) {
        app.pokeplan.ui.screens.Cutscene.Hatch(it.data.player.pokemon.last(), fromTask = false, how = app.pokeplan.app.Origin.How.HABITAT_EGG)
    }

    private fun basePage(name: String, section: app.pokeplan.ui.base.BaseSection?, height: Int = 1700, fontScale: Float = 1f, dark: Boolean = false, content: (@Composable (AppModel) -> Unit)? = null) {
        val store = storeWithTeam()
        store.markRewardsSeen()
        store.data.player.pokemon.filter { it.id != store.data.player.buddyId }.take(2).forEach { store.setInParty(it.id, true, app.pokeplan.core.pokemon.PartyIds.BASE) }
        val model = AppModel(store)
        val home = model.base
        val today = model.store.today
        val daily = app.pokeplan.base.Recurrence(app.pokeplan.base.RepeatKind.DAILY)
        val weekly = app.pokeplan.base.Recurrence(app.pokeplan.base.RepeatKind.WEEKLY)
        val kitchen = home.data.areas.first { it.name == "Kitchen" }.id
        val bath = home.data.areas.first { it.name == "Bathroom" }.id
        home.addChore("Wash the dishes", daily, today, areaId = kitchen)
        home.addChore("Wipe the shelves", weekly, today.plus(6, DateTimeUnit.DAY), areaId = kitchen)
        home.addChore("Scrub the shower", weekly, today.plus(2, DateTimeUnit.DAY), areaId = bath)
        val towels = home.addChore("Wash the towels", weekly, today, areaId = bath).record!!
        home.complete(towels.id)
        home.addChore("Take out the bins", weekly, today.plus(-3, DateTimeUnit.DAY))
        val fridge = home.addAsset("Fridge", brand = "Coolco", areaId = kitchen).record!!
        home.addSchedule("Clean the filter", today.plus(-2, DateTimeUnit.DAY), app.pokeplan.base.Recurrence(app.pokeplan.base.RepeatKind.MONTHLY), assetId = fridge.id)
        home.addSupply("Rice", "kg", 4500, 2000, areaId = kitchen)
        home.addSupply("Eggs", "pieces", 2000, 2000, areaId = kitchen)
        home.addSupply("Milk", "cartons", 3000, 1000, areaId = kitchen)
        home.addSupply("Dish soap", "bottles", 1000, 1000)
        home.addSupply("Batteries", "pieces", 8000, 2000)
        home.addRestock("Tomatoes")
        home.addRestock("Bread")
        home.setInBasket(app.pokeplan.base.BaseRules.basketKey(app.pokeplan.base.BaseRules.restockList(home.data).first { it.name == "Bread" }), true)
        listOf(Triple("Sinigang", 45, 4), Triple("Chicken curry", 50, 4), Triple("Garlic rice", 15, 2), Triple("Banana cake", 60, 8)).forEach { (title, minutes, serves) ->
            home.addRecipe(app.pokeplan.base.Recipe("", title, servings = serves, cookMinutes = minutes, ingredients = listOf("2 cups rice"), steps = listOf("Cook for $minutes minutes.")))
        }
        store.markRewardsSeen()
        model.module = app.pokeplan.ui.screens.Module.BASE
        model.baseSection = section
        render(name, fontScale = fontScale, height = height, width = 540) {
            PixelTheme(dark = dark) {
                Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                    if (content == null) app.pokeplan.ui.screens.ModulesScreen(model, focusTab = false) {}
                    else androidx.compose.foundation.layout.Column(Modifier.padding(20.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) { content(model) }
                }
            }
        }
    }

    @Composable
    private fun RecordPreview(model: AppModel, kind: String) {
        val data = model.baseData
        val fridge = data.assets.first()
        androidx.compose.runtime.remember(kind) {
            if (kind == "item") {
                model.base.addWarranty(fridge.id, "Coolco", expiryDay = model.store.today.plus(20, DateTimeUnit.DAY))
                model.base.logMaintenance("Changed the seal", assetId = fridge.id, cost = "450", day = model.store.today.plus(-9, DateTimeUnit.DAY))
            }
            if (kind == "recipe") model.base.addRecipe(app.pokeplan.base.Recipe("", "Chicken adobo", servings = 4, prepMinutes = 10, cookMinutes = 45, ingredients = listOf("1 kg chicken", "1/2 cup soy sauce", "6 cloves garlic", "3 bay leaves", "salt to taste"), steps = listOf("Mix chicken, soy sauce and garlic. Rest for 30 minutes.", "Brown the chicken.")))
        }
        when (kind) {
            "chore" -> app.pokeplan.ui.base.ChorePage(model, app.pokeplan.base.BaseRules.views(data, model.store.today, kotlinx.datetime.DayOfWeek.MONDAY).first { it.chore.title == "Wash the towels" }, {}) {}
            "supply" -> app.pokeplan.ui.base.SupplyPage(model, model.baseData.supplies.first { it.name == "Dish soap" }, {}) {}
            "item" -> app.pokeplan.ui.base.ItemPage(model, model.baseData.assets.first(), {}) {}
            else -> app.pokeplan.ui.base.RecipeBody(model, model.baseData.recipes.first { it.name == "Chicken adobo" })
        }
    }

    @Test
    fun smallPicks() {
        listOf(Triple("light", false, 1f), Triple("dark", true, 1f), Triple("xl", false, 1.3f)).forEach { (tone, dark, scale) ->
            val store = storeWithTeam()
            store.markRewardsSeen()
            val model = AppModel(store)
            model.base.addSupply("Garlic", quantityMilli = 12_000, unit = "cloves")
            model.base.addSupply("Soy sauce", quantityMilli = 1_000, unit = "bottle")
            model.base.addSupply("Peppercorns", quantityMilli = 1_000, unit = "pack", lowMilli = 1_000)
            model.base.addSupply("Bay leaves")
            model.heal.setDrinkSizes(listOf(200, 250, 500, 750))
            fun page(name: String, content: @Composable () -> Unit) = render("small-picks-$name-$tone", fontScale = scale, height = 1500) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(20.dp)) { androidx.compose.foundation.layout.Column { content() } } }
            }
            page("recipe") { app.pokeplan.ui.base.ShoppingPicker(model, "r", listOf("1 kg chicken", "8 cloves garlic, minced", "1/2 cup soy sauce", "1/2 cup cane vinegar", "3 bay leaves", "1 tsp peppercorns")) {} }
            page("dates") { app.pokeplan.ui.gear.EverydayTool(model, {}, app.pokeplan.ui.gear.Sum.DATES, listOf("14 Feb 2027", "30")) }
            page("drinks") { app.pokeplan.ui.heal.DrinkSizes(model) }
        }
    }

    @Test
    fun cookingLibraryScreens() {
        val library = app.pokeplan.base.CookingContent.decode(File("../assets/cooking/library.json").readText())
        val store = storeWithTeam()
        store.markRewardsSeen()
        val model = AppModel(store)
        val saved = model.base.addRecipe(app.pokeplan.base.Recipe("", "Chicken adobo", category = "Dinner", servings = 4, prepMinutes = 10, cookMinutes = 45, ingredients = listOf("1 kg chicken", "1/2 cup soy sauce", "6 cloves garlic"), steps = listOf("Marinate the chicken.", "Brown the chicken."))).record!!
        model.base.toggleRecipeFavorite(saved.id)
        model.base.addRecipe(app.pokeplan.base.Recipe("", "Garlic rice", category = "Side", servings = 2, ingredients = listOf("1 cup rice", "2 cloves garlic"), steps = listOf("Fry the garlic.", "Toss with rice.")))
        fun page(name: String, height: Int, content: @Composable () -> Unit) {
            for (suffix in listOf("", "-dark", "-large")) {
                val scale = if (suffix == "-large") 1.3f else 1f
                render("cooking-$name$suffix", height = (height * scale * scale).toInt(), fontScale = scale, frames = 80) {
                    PixelTheme(dark = suffix == "-dark") {
                        Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(20.dp)) {
                            Column(Modifier.fillMaxSize()) { content() }
                        }
                    }
                }
            }
        }
        page("my-recipes", 520) {
            app.pokeplan.ui.base.RecipesTab(model, app.pokeplan.ui.base.RecipesState(null), null) {}
        }
        fun explore(name: String, height: Int, setup: app.pokeplan.ui.base.RecipesState.() -> Unit) = page(name, height) {
            val state = androidx.compose.runtime.remember {
                app.pokeplan.ui.base.RecipesState(null).apply {
                    section = app.pokeplan.ui.base.RecipesSection.EXPLORE
                    setup()
                }
            }
            app.pokeplan.ui.base.RecipesMainTabs(state, app.pokeplan.ui.base.accent)
            app.pokeplan.ui.base.RecipesSearchField(state)
            app.pokeplan.ui.base.CookingLibraryContent(model, library, state, {}, {})
            if (state.openRef != null) app.pokeplan.ui.screens.PageFoot { app.pokeplan.ui.base.ReviewFoot(state) }
        }
        explore("explore", 2550) {}
        explore("explore-open", 3350) { expandedGroups.add("Sauces and dressings") }
        page("learn", 1680) {
            val state = app.pokeplan.ui.base.RecipesState(null).apply { section = app.pokeplan.ui.base.RecipesSection.LEARN }
            app.pokeplan.ui.base.RecipesMainTabs(state, app.pokeplan.ui.base.accent)
            app.pokeplan.ui.base.RecipesSearchField(state)
            app.pokeplan.ui.base.CookingLibraryContent(model, library, state, {}, {})
        }
        val burger = app.pokeplan.ui.base.LibraryRef(app.pokeplan.base.LibraryHitKind.FRAMEWORK, "framework.burger")
        explore("burger-builder", 1300) { openRef = burger }
        explore("burger-custom", 2000) {
            openRef = burger
            expandedSlots.add("burger.patty")
            customFields.add("burger.patty")
            builderSelections = mapOf("burger.patty" to app.pokeplan.base.FrameworkSelection(custom = listOf("Grilled mushroom")))
        }
        page("guide-safety", 2800) {
            val state = app.pokeplan.ui.base.RecipesState(null).apply {
                section = app.pokeplan.ui.base.RecipesSection.LEARN
                openRef = app.pokeplan.ui.base.LibraryRef(app.pokeplan.base.LibraryHitKind.GUIDE, "guide.chicken-safety")
            }
            app.pokeplan.ui.base.CookingLibraryContent(model, library, state, {}, {})
        }
        page("cook-guidance", 920) {
            val framework = library.frameworks.first { it.id == "framework.chicken-rice-bowl" }
            val selections = framework.slots.associate { it.id to app.pokeplan.base.FrameworkSelection(it.defaultOptionIds) }
            val recipe = app.pokeplan.base.CookingContent.build(library, framework.id, selections).recipe!!
            val state = app.pokeplan.ui.base.RecipesState(null).apply {
                startCooking(recipe.id)
                cookIndex = 4
            }
            app.pokeplan.ui.base.CookView(model, recipe, 2, library, state, {}) {}
        }
        val chicken = model.base.addCookingComponent(app.pokeplan.base.PersonalComponent("", "Soup chicken", type = "Protein", servings = 4, ingredients = listOf("500 g chicken pieces", "1 tbsp fish sauce"), steps = listOf("Brown for 2 minutes, then stir in the fish sauce."), meat = app.pokeplan.base.MeatState.CHICKEN)).record!!
        val broth = model.base.addCookingComponent(app.pokeplan.base.PersonalComponent("", "Beef cube broth", type = "Liquid", servings = 4, ingredients = listOf("4 cups water", "2 beef cubes"))).record!!
        val greens = model.base.addCookingComponent(app.pokeplan.base.PersonalComponent("", "Shredded cabbage", type = "Quick greens", servings = 4, ingredients = listOf("3/4 cup shredded cabbage"))).record!!
        val slots = listOf(
            app.pokeplan.base.PersonalSlot("new:p", "Protein", listOf("Protein"), step = "Add the protein."),
            app.pokeplan.base.PersonalSlot("new:l", "Liquid", listOf("Liquid"), step = "Add the liquid."),
            app.pokeplan.base.PersonalSlot("new:g", "Quick greens", listOf("Quick greens"), required = false, step = "Add the greens."),
        )
        val framework = model.base.saveCookingFramework(app.pokeplan.base.PersonalFramework("", "Aromatics first soup", slots, checkBeforeSlotId = "new:g", finalSteps = listOf("Serve."))).record!!
        explore("creator-kitchen", 2900) {}
        page("creator-part", 2000) { app.pokeplan.ui.base.PersonalComponentForm(model, chicken, {}, {}) }
        page("creator-framework", 1400) { app.pokeplan.ui.base.FrameworkForm(model, framework, {}, {}, {}) }
        explore("creator-builder", 1900) {
            openRef = app.pokeplan.ui.base.LibraryRef(app.pokeplan.base.LibraryHitKind.FRAMEWORK, framework.id)
            builderSelections = mapOf(
                framework.slots[0].id to app.pokeplan.base.FrameworkSelection(listOf(chicken.id)),
                framework.slots[1].id to app.pokeplan.base.FrameworkSelection(listOf(broth.id)),
                framework.slots[2].id to app.pokeplan.base.FrameworkSelection(listOf(greens.id)),
            )
        }
    }

    @Test
    fun basePages() {
        listOf("chore", "supply", "item", "recipe").forEach { kind ->
            basePage("base-record-$kind", null, height = 1500) { model -> RecordPreview(model, kind) }
        }
        basePage("base-record-shopping", app.pokeplan.ui.base.BaseSection.SHOPPING, height = 1500)
        basePage("base-new-putaway", null, height = 900) { model ->
            model.baseData.supplies.first { it.name == "Dish soap" }.let { model.base.setInBasket("s:${it.id}", true) }
            app.pokeplan.ui.base.ShoppingPage(model, androidx.compose.runtime.remember { app.pokeplan.ui.base.ShoppingState().apply { asking = true } })
        }
        basePage("base-new-cook", null, height = 900) { model -> app.pokeplan.ui.base.CookView(model, model.baseData.recipes.first(), 4) {} }
        basePage("base-new-donebefore", null, height = 900) { model -> app.pokeplan.ui.base.DoneBeforePage(model) }
        val sections = listOf(null, app.pokeplan.ui.base.BaseSection.CHORES, app.pokeplan.ui.base.BaseSection.STOCK, app.pokeplan.ui.base.BaseSection.SHOPPING, app.pokeplan.ui.base.BaseSection.RECIPES)
        sections.forEachIndexed { i, section ->
            val name = section?.name?.lowercase() ?: "today"
            basePage("base-new-$i-$name", section, height = 1500)
            basePage("base-new-$i-$name-dark", section, height = 1500, dark = true)
            basePage("base-new-$i-$name-large", section, height = 1900, fontScale = 1.3f)
        }
    }

    private fun household(name: String, section: app.pokeplan.ui.base.BaseSection?, height: Int = 1500, homeParty: Int = 0, fontScale: Float = 1f, empty: Boolean = false, dark: Boolean = false, width: Int = 540, interact: (ImageComposeScene) -> Unit = {}) {
        val store = storeWithTeam()
        store.markRewardsSeen()
        store.data.player.pokemon.filter { it.id != store.data.player.buddyId }.take(homeParty).forEach { store.setInParty(it.id, true, app.pokeplan.core.pokemon.PartyIds.BASE) }
        val model = AppModel(store)
        if (!empty) {
            val home = model.base
            val today = model.store.today
            val kitchen = home.data.areas.first { it.name == "Kitchen" }.id
            home.addChore("Wash the dishes", app.pokeplan.base.Recurrence(app.pokeplan.base.RepeatKind.DAILY), today, areaId = kitchen)
            home.addChore("Take out the bins", app.pokeplan.base.Recurrence(app.pokeplan.base.RepeatKind.WEEKLY), today.plus(-3, DateTimeUnit.DAY))
            home.addChore("Descale the kettle")
            home.addSupply("Dish soap", "bottles", 1000, 1000, areaId = kitchen)
            home.addSupply("Rice", "kg", 4500, 2000)
            val fridge = home.addAsset("Fridge", brand = "Coolco", model = "C-200", areaId = kitchen).record!!
            home.addWarranty(fridge.id, provider = "Coolco", expiryDay = today.plus(20, DateTimeUnit.DAY))
            home.addSchedule("Clean the filter", today.plus(-2, DateTimeUnit.DAY), app.pokeplan.base.Recurrence(app.pokeplan.base.RepeatKind.MONTHLY), assetId = fridge.id)
            store.markRewardsSeen()
        }
        model.module = app.pokeplan.ui.screens.Module.BASE
        model.baseSection = section
        render(name, fontScale = fontScale, height = height, width = width, interact = interact) { PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } } }
    }

    @Test
    fun baseHouse() {
        val store = storeWithTeam(hatched = 7)
        store.markRewardsSeen()
        store.data.player.pokemon.filter { it.id != store.data.player.buddyId }.take(4).forEach { store.setInParty(it.id, true, app.pokeplan.core.pokemon.PartyIds.BASE) }
        val model = AppModel(store)
        fun shot(name: String, points: Int, design: String?, dark: Boolean = false, fontScale: Float = 1f) {
            store.grantHouse(points, design?.let(::listOf).orEmpty(), design)
            render(name, frames = 3, width = 1080, height = 3200, density = 3f, fontScale = fontScale) {
                PixelTheme(dark = dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                            app.pokeplan.ui.base.HouseOutside(model, {}) {}
                            app.pokeplan.ui.base.HouseView(model)
                        }
                    }
                }
            }
        }
        shot("base-house-none", 0, null)
        shot("base-house-hut", 4, "pikachu")
        shot("base-house-building", 14, "pikachu", dark = true)
        shot("base-house-finished", 100, "squirtle")
        shot("base-house-xl", 14, "treecko", fontScale = 1.3f)
    }

    private fun baseAreas(name: String, open: Boolean) = listOf(false, true).forEach { dark ->
        val model = AppModel(started())
        val long = model.base.addArea("W".repeat(app.pokeplan.base.BaseRules.TITLE_MAX))!!
        val id = if (open) long.id else null
        render("$name-${if (dark) "dark" else "light"}", height = if (open) 1900 else 1300, width = 480, density = 1.5f) {
            PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(8.dp)) { app.pokeplan.ui.base.AreasBox(model, id) } }
        }
    }

    @Test
    fun baseAreasControls() = baseAreas("base-areas", open = false)

    @Test
    fun baseAreasRename() = baseAreas("base-areas-rename", open = true)

    @Test
    fun baseExampleChips() = listOf(false, true).forEach { dark ->
        val d = if (dark) "dark" else "light"
        household("base-examples-chores-$d", app.pokeplan.ui.base.BaseSection.CHORES, height = 1100, empty = true, dark = dark, width = 480)
        household("base-examples-stock-$d", app.pokeplan.ui.base.BaseSection.STOCK, height = 1100, empty = true, dark = dark, width = 480)
    }

    @Test
    fun baseMenu() = household("home-menu", null, height = 2600, homeParty = 3)

    @Test
    fun baseMenuEmptyShowsTheTutorial() = household("home-menu-empty", null, height = 2000, empty = true)

    @Test
    fun baseMenuDark() = household("home-menu-dark", null, height = 2600, homeParty = 3, dark = true)

    @Test
    fun largeTextHousehold() {
        app.pokeplan.ui.base.BaseSection.entries.filter { it != app.pokeplan.ui.base.BaseSection.HOUSE }.forEach { household("home-xl-${it.name.lowercase()}", it, height = 2800, fontScale = 1.3f) }
    }

    @Test
    fun arrivalLink() = cutscene("arrival-link", frames = 60, still = true) {
        app.pokeplan.ui.screens.Cutscene.Hatch(it.data.player.pokemon.last(), fromTask = false, how = app.pokeplan.app.Origin.How.POSTCARD_EGG)
    }

    private fun link(name: String, section: app.pokeplan.ui.link.LinkSection?, height: Int = 1500, linkParty: Int = 3, fontScale: Float = 1f, empty: Boolean = false, dark: Boolean = false, prepare: (AppModel) -> Unit = {}, interact: (androidx.compose.ui.ImageComposeScene) -> Unit = {}, contacts: ContactSource? = null) {
        val store = storeWithTeam()
        store.markRewardsSeen()
        store.data.player.pokemon.filter { it.id != store.data.player.buddyId }.take(linkParty).forEach { store.setInParty(it.id, true, app.pokeplan.core.pokemon.PartyIds.LINK) }
        val noBatch = object : app.pokeplan.app.platform.PhotoBatchChooser { override fun choose(max: Int, done: (List<ByteArray>?, String?) -> Unit) {} }
        val model = AppModel(store, images = object : app.pokeplan.app.platform.ImageChooser { override fun choose(done: (ByteArray?, String?) -> Unit) {} }, galleryPhotos = noBatch, filePhotos = noBatch, contacts = contacts)
        if (!empty) {
            val link = model.link
            val today = model.store.today
            val ana = link.addPerson("Ana Reyes", organization = "Choir", category = "Friend", tags = listOf("choir"), favorite = true).record!!
            val ben = link.addPerson("Ben Cruz", preferred = "Benny", category = "Family").record!!
            link.addNote(ana.id, "Prefers texts in the evening.")
            link.addDate(app.pokeplan.link.DateKind.BIRTHDAY, "Birthday", today.plus(6, DateTimeUnit.DAY).monthNumber, today.plus(6, DateTimeUnit.DAY).dayOfMonth, 1994, personId = ana.id)
            link.addDate(app.pokeplan.link.DateKind.ANNIVERSARY, "Anniversary", 2, 29, personId = ben.id)
            link.addFollowUp("Send the choir photos", ana.id, today.plus(-2, DateTimeUnit.DAY))
            link.addFollowUp("Ask about the visit", ben.id)
            link.complete(link.addFollowUp("Return the book").record!!.id)
            store.markRewardsSeen()
        }
        prepare(model)
        model.module = app.pokeplan.ui.screens.Module.LINK
        model.linkSection = section
        render(name, fontScale = fontScale, height = height, interact = interact) { PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } } }
    }

    /** A small PNG for the LINK photo screenshots, drawn with Skia and encoded the way the store keeps a picture. */
    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private fun photo64(sky: Int, ground: Int, w: Int = 96, h: Int = 72): String {
        val surface = org.jetbrains.skia.Surface.makeRasterN32Premul(w, h)
        surface.canvas.apply {
            clear(sky)
            drawRect(org.jetbrains.skia.Rect.makeXYWH(0f, h * 0.62f, w.toFloat(), h * 0.38f), org.jetbrains.skia.Paint().apply { color = ground })
            drawCircle(w * 0.24f, h * 0.3f, h * 0.16f, org.jetbrains.skia.Paint().apply { color = 0xFFFFF3C4.toInt() })
        }
        return kotlin.io.encoding.Base64.encode(surface.makeImageSnapshot().encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)!!.bytes)
    }

    @Test
    fun linkProfile() {
        fun model(): Pair<AppModel, app.pokeplan.link.Person> {
            val store = storeWithTeam()
            val m = AppModel(store)
            val ana = m.link.createMe("Ana Reyes").record!!
            m.link.setBirthday(ana.id, 3, 14, 1994)
            m.link.updateProfile(
                ana.id,
                app.pokeplan.link.Profile(
                    socials = listOf(app.pokeplan.link.Social("Instagram", "@ana.reyes.choir"), app.pokeplan.link.Social("Discord", "anaverylongusername#1234")),
                    likes = listOf("Ramen", "Rainy days", "Pikachu"), dislikes = listOf("Loud chewing", "Cold rooms"),
                    answers = listOf(app.pokeplan.link.Answer("Favourite Pokémon", "Eevee"), app.pokeplan.link.Answer("Motto", "Be kind, be curious, be early")),
                    mbti = "INFP", enneagram = 4, enneagramWing = 5, loveLanguages = listOf(app.pokeplan.link.LoveLanguage.TIME, app.pokeplan.link.LoveLanguage.WORDS),
                    attachment = app.pokeplan.link.Attachment.SECURE, disc = listOf(app.pokeplan.link.Disc.I, app.pokeplan.link.Disc.S),
                    bigFive = mapOf(app.pokeplan.link.Trait.OPENNESS to app.pokeplan.link.Level.HIGH, app.pokeplan.link.Trait.EXTRAVERSION to app.pokeplan.link.Level.LOW),
                    birth = app.pokeplan.link.Birth(minutes = 8 * 60 + 5, utcOffsetMinutes = 480, placeName = "Manila", latitude = 14.5995, longitude = 120.9842, kuaFormula = "B"),
                ),
            )
            return m to m.linkData.people.first { it.isMe }
        }
        for (dark in listOf(false, true)) {
            for ((tag, tab, edit) in listOf(Triple("about", 0, false), Triple("mind", 1, false), Triple("stars", 2, false), Triple("about-edit", 0, true), Triple("mind-edit", 1, true), Triple("stars-edit", 2, true))) {
                if (dark && tag != "stars" && tag != "about") continue
                val (m, p) = model()
                render("link-profile-$tag${if (dark) "-dark" else ""}", height = if (tag == "stars") 4200 else 2200) {
                    PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { Column(Modifier.padding(20.dp)) { app.pokeplan.ui.theme.TextBox { app.pokeplan.ui.link.PersonProfileTab(m, p, tab, edit) } } } }
                }
            }
        }
    }

    @Test
    fun linkPersonScreen() {
        fun open(tab: Int): (AppModel) -> Unit = { m ->
            val long = m.link.addPerson("Maria Clara Delos Santos-Villanueva de la Cruz-Fernandez", organization = "Barangay Health Centre of the Northern District", category = "Colleague", phone = "+63 917 555 0100").record!!
            m.link.addNote(long.id, "Prefers texts in the evening.")
            m.link.addFollowUp("Send the choir photos", long.id)
            m.link.setFavorite(long.id, true)
            m.link.setAvatar(long.id, 25)
            val memory = m.link.addMemory("Lunch by the choir room", app.pokeplan.link.PartialDate(2024, 3, 14), place = "Choir room", personIds = listOf(long.id)).record
            memory?.let { mem ->
                m.link.addPhoto(mem.id, photo64(0xFF9BD3F0.toInt(), 0xFF6E8F52.toInt()), caption = "Choir room window")
                m.link.addPhoto(mem.id, photo64(0xFFF5C58A.toInt(), 0xFF8C5A3C.toInt()))
            }
            m.linkPersonTab = tab
            m.linkPersonId = long.id
        }
        link("link-person", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1900, prepare = open(0))
        link("link-person-dark", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1900, dark = true, prepare = open(0))
        link("link-person-photo", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1900, prepare = open(0), interact = { scene ->
            tapAt(scene, 126f, 1420f)
        })
        link("link-person-notes", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1500, prepare = open(2))
        link("link-person-followups", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1500, prepare = open(3))
    }

    @Test
    fun linkPersonTeam() {
        fun open(tab: Int): (AppModel) -> Unit = { m ->
            val ana = m.link.addPerson("Ana Reyes", category = "Friend").record!!
            listOf(133, 25, 175).forEach { species ->
                val mon = m.store.grantPokemon(species, "test")
                m.store.sendToPc(mon.id)
                m.link.joinTeam(ana.id, mon.id)
            }
            m.link.addMemory("Lunch by the choir room", personIds = listOf(ana.id))
            listOf(447, 1).forEach { m.store.sendToPc(m.store.grantPokemon(it, "test").id) }
            m.linkPersonTab = tab
            m.linkPersonId = ana.id
        }
        link("link-person-with-team", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1200, prepare = open(0))
        link("link-person-with-team-dark", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1200, dark = true, prepare = open(0))
        link("link-person-with-team-safari", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1200, prepare = { m ->
            open(0)(m)
            val ana = m.linkData.people.first { it.id == m.linkPersonId }
            m.link.addNote(ana.id, "Likes the window seat.")
            m.link.setBirthday(ana.id, 3, 14, 1994)
        })
        link("link-person-with-team-large", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1200, fontScale = 1.3f, prepare = open(0))
        link("link-team", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1900, prepare = open(4))
        link("link-team-add", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1200, prepare = open(5))
        link("link-team-dark", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1900, dark = true, prepare = open(4))
    }

    @Test
    fun linkPersonConnections() {
        fun open(m: AppModel) {
            val ana = m.link.addPerson("Ana Reyes", category = "Friend").record!!
            val ben = m.link.addPerson("Benedict Maximilian Villanueva-Santos", category = "Colleague").record!!
            val cy = m.link.addPerson("Cy").record!!
            m.link.addConnection(ana.id, ben.id, "Flatmate from the second year")
            m.link.addConnection(ana.id, cy.id, "Sister")
            m.linkPersonTab = 0
            m.linkPersonId = ana.id
        }
        link("link-person-connections", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1500, prepare = ::open)
        link("link-person-connections-dark", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1500, dark = true, prepare = ::open)
    }

    @Test
    fun linkMemoryDetailBusy() {
        fun seed(m: AppModel) {
            val names = listOf("Casey", "Jehm", "Kim", "Isis", "Marie Antoinette Villanueva")
            val ids = names.map { m.link.addPerson(it).record!!.id }
            val era = m.link.addEra("MITDC DSF Mid-Year Overnight Retreat of the Whole Group").record!!
            val memory = m.link.addMemory("DQ Q4 Overnight with the whole team at the house", app.pokeplan.link.PartialDate(2026, 11, 27), place = "Jehm House", personIds = ids, eraIds = listOf(era.id)).record!!
            m.link.addPhoto(memory.id, photo64(0xFF9BD3F0.toInt(), 0xFF6E8F52.toInt()), caption = "exchange gift hauls")
            m.link.addPhoto(memory.id, photo64(0xFFF5C58A.toInt(), 0xFF8C5A3C.toInt()), caption = "5am eepy, everyone asleep on the couch by the window")
            m.link.addPhoto(memory.id, photo64(0xFF7E6BC4.toInt(), 0xFF3B2E63.toInt()), caption = "pikelbol")
            m.store.markRewardsSeen()
            app.pokeplan.ui.link.openMemory(m, memory.id)
        }
        link("link-memory-detail-busy", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1800, prepare = ::seed)
        link("link-memory-detail-busy-dark", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1800, dark = true, prepare = ::seed)
    }

    @Test
    fun linkSearchFilters() {
        for (dark in listOf(false, true)) {
            val m = AppModel(storeWithTeam())
            val ana = m.link.addPerson("Ana Reyes", category = "Friend").record!!
            m.link.addEra("College years")
            m.link.addMemory("Lunch", app.pokeplan.link.PartialDate(2024, 3, 14), personIds = listOf(ana.id))
            render("link-search-filters${if (dark) "-dark" else ""}", height = 1300) {
                PixelTheme(dark = dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                        Column(Modifier.padding(20.dp)) {
                            app.pokeplan.ui.link.SearchFilters(m, app.pokeplan.link.SearchFilter(kinds = setOf(app.pokeplan.link.HitKind.MEMORY), year = 2024)) {}
                        }
                    }
                }
            }
        }
    }

    @Test
    fun linkQuestionSets() {
        fun seed(m: AppModel) {
            m.link.setQuestions("Family", listOf("Nickname", "Favourite food", "One word for me", "What do you want everyone to remember about the summer we spent together by the lake"))
        }
        for (dark in listOf(false, true)) {
            val m = AppModel(storeWithTeam()).also(::seed)
            render("link-question-sets${if (dark) "-dark" else ""}", height = 2000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { Column(Modifier.padding(20.dp)) { app.pokeplan.ui.link.QuestionSetsBox(m) } } }
            }
        }
    }

    @Test
    fun linkMemories() {
        fun seed(m: AppModel) {
            val ana = m.linkData.people.firstOrNull()
            val today = m.store.today
            val college = m.link.addEra("College years", start = app.pokeplan.link.PartialDate(2020), end = app.pokeplan.link.PartialDate(2024)).record
            val lunch = m.link.addMemory("Lunch by the choir room", app.pokeplan.link.PartialDate(2024, 3, 14), place = "Choir room", personIds = listOfNotNull(ana?.id), eraIds = listOfNotNull(college?.id)).record
            val ramen = m.link.addMemory("Ramen after the recital", app.pokeplan.link.PartialDate(2023), place = "Kichitora", personIds = listOfNotNull(ana?.id), eraIds = listOfNotNull(college?.id)).record
            m.link.addMemory("The long bus home", app.pokeplan.link.PartialDate(2022, 6), place = "Rizal", personIds = listOfNotNull(ana?.id))
            m.link.addMemory("Somewhere in the rain", note = "No date, only the rain.", personIds = listOfNotNull(ana?.id))
            m.link.addMemory("Anniversary picnic", app.pokeplan.link.PartialDate(today.year - 1, today.monthNumber, today.dayOfMonth), personIds = listOfNotNull(ana?.id))
            lunch?.let { mem ->
                m.link.addPhoto(mem.id, photo64(0xFF9BD3F0.toInt(), 0xFF6E8F52.toInt()), caption = "Choir room window")
                m.link.addPhoto(mem.id, photo64(0xFFF5C58A.toInt(), 0xFF8C5A3C.toInt()))
            }
            ramen?.let { mem -> m.link.addPhoto(mem.id, photo64(0xFF7E6BC4.toInt(), 0xFF3B2E63.toInt()), caption = "Kichitora at night") }
            m.store.markRewardsSeen()
        }
        link("link-memories", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1600, prepare = ::seed)
        link("link-memories-dark", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1600, dark = true, prepare = ::seed)
        // Pulled down at the top: the search field and the filters come out of hiding (the timeline's own state).
        link("link-memories-search", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1900, prepare = ::seed, interact = ::pullToSearch)
        link("link-memories-search-dark", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1900, dark = true, prepare = ::seed, interact = ::pullToSearch)
        link("link-memories-chapters", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1900, prepare = ::seed, interact = { scene ->
            tapAt(scene, 270f, 374f)
            tapAt(scene, 270f, 500f)
        })
        link("link-memories-gallery", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1500, prepare = ::seed, interact = { scene ->
            tapAt(scene, 434f, 374f)
        })
        link("link-memories-gallery-dark", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1500, dark = true, prepare = ::seed, interact = { scene ->
            tapAt(scene, 434f, 374f)
        })
        link("link-memories-gallery-empty", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1200, empty = true, interact = { scene ->
            tapAt(scene, 434f, 155f)
        })
        link("link-memories-photo", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1500, prepare = ::seed, interact = { scene ->
            tapAt(scene, 434f, 374f)
            tapAt(scene, 162f, 551f)
        })
        // A timeline row opens the read-first Memory Detail; its Edit key opens the form (the screenshot below taps through to it).
        link("link-memory-detail", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1500, prepare = ::seed, interact = { scene ->
            tapAt(scene, 270f, 880f)
        })
        link("link-memory-detail-dark", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1500, dark = true, prepare = ::seed, interact = { scene ->
            tapAt(scene, 270f, 880f)
        })
        // The form on one memory, so the date editor and its delete key have a screenshot of their own.
        val store = storeWithTeam()
        val model = AppModel(store)
        val ana = model.link.addPerson("Ana Reyes", organization = "Choir", category = "Friend").record
        val era = model.link.addEra("College years", app.pokeplan.link.PartialDate(2020), app.pokeplan.link.PartialDate(2024)).record
        model.link.addMemory("Lunch by the choir room", app.pokeplan.link.PartialDate(2024, 3, 14), place = "Choir room", time = "12:30", personIds = listOfNotNull(ana?.id), eraIds = listOfNotNull(era?.id))
        render("link-memory-form", height = 1600) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { Column(Modifier.padding(20.dp)) { app.pokeplan.ui.theme.TextBox { app.pokeplan.ui.link.MemoryForm(model, existing = model.link.memories().first(), onDone = {}) } } } }
        }
        // The same form with photos kept under its fields, and the picker's key.
        val photoStore = storeWithTeam()
        val photoModel = AppModel(photoStore, images = object : app.pokeplan.app.platform.ImageChooser { override fun choose(done: (ByteArray?, String?) -> Unit) {} })
        val photoAna = photoModel.link.addPerson("Ana Reyes", organization = "Choir", category = "Friend").record
        val photoEra = photoModel.link.addEra("College years", app.pokeplan.link.PartialDate(2020), app.pokeplan.link.PartialDate(2024)).record
        val photoMemory = photoModel.link.addMemory("Lunch by the choir room", app.pokeplan.link.PartialDate(2024, 3, 14), place = "Choir room", time = "12:30", personIds = listOfNotNull(photoAna?.id), eraIds = listOfNotNull(photoEra?.id)).record
        photoMemory?.let { mem ->
            photoModel.link.addPhoto(mem.id, photo64(0xFF9BD3F0.toInt(), 0xFF6E8F52.toInt()), caption = "Choir room window")
            photoModel.link.addPhoto(mem.id, photo64(0xFFF5C58A.toInt(), 0xFF8C5A3C.toInt()))
        }
        render("link-memory-photos", height = 2400) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { Column(Modifier.padding(20.dp)) { app.pokeplan.ui.theme.TextBox { app.pokeplan.ui.link.MemoryForm(photoModel, existing = photoModel.link.memories().first(), onDone = {}) } } } }
        }
    }

    @Test
    fun linkPersonPicture() {
        for (dark in listOf(false, true)) {
            val m = AppModel(storeWithTeam())
            val p = m.link.addPerson("Ana Reyes", organization = "Choir").record!!
            render("link-person-picture${if (dark) "-dark" else ""}", height = 1700) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { Column(Modifier.padding(20.dp)) { app.pokeplan.ui.link.PersonPicture(m, p) {} } } }
            }
        }
    }

    @Test
    fun linkMenu() = link("link-menu", null, height = 2600, linkParty = 3)

    @Test
    fun linkMenuEmptyShowsTheTutorial() = link("link-menu-empty", null, height = 2000, empty = true)

    @Test
    fun linkMenuDark() = link("link-menu-dark", null, height = 2600, linkParty = 3, dark = true)

    @Test
    fun linkReminders() {
        val on: (AppModel) -> Unit = { m ->
            m.link.setReminders(true)
            m.link.data.dates.firstOrNull()?.let { m.link.setDateRemind(it.id, 3) }
            m.link.data.followUps.firstOrNull { it.due != null }?.let { m.link.setFollowUpRemind(it.id, true) }
        }
        val filled: (AppModel) -> Unit = { m ->
            on(m)
            val today = m.store.today
            m.link.addDate(app.pokeplan.link.DateKind.CUSTOM, "Climbing club day", 1, 9)
            m.link.addFollowUp("Return the tent", m.link.data.people.first { it.name == "Ben Cruz" }.id)
            m.link.addMemory("Anniversary picnic", app.pokeplan.link.PartialDate(today.year - 1, today.monthNumber, today.dayOfMonth), personIds = listOf(m.link.data.people.first().id))
        }
        link("link-reminders", app.pokeplan.ui.link.LinkSection.REMINDERS, height = 1600, prepare = filled)
        link("link-reminders-dark", app.pokeplan.ui.link.LinkSection.REMINDERS, height = 1600, dark = true, prepare = filled)
        link("link-reminders-xl", app.pokeplan.ui.link.LinkSection.REMINDERS, height = 2000, fontScale = 1.3f, prepare = filled)
        link("link-today-xl", null, height = 2600, fontScale = 1.3f, prepare = filled)
        link("link-today-filled", null, height = 1600, prepare = filled)
        link("link-people-xl", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1600, fontScale = 1.3f, prepare = filled)
        link("link-memories-xl", app.pokeplan.ui.link.LinkSection.MEMORIES, height = 1800, fontScale = 1.3f, prepare = filled)
        link("link-person-xl", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 2200, fontScale = 1.3f, prepare = { m -> filled(m); m.linkPersonId = m.link.data.people.first().id })
        link("link-settings-reminders", app.pokeplan.ui.link.LinkSection.SETTINGS, height = 2600, prepare = on)
        link("link-settings-reminders-dark", app.pokeplan.ui.link.LinkSection.SETTINGS, height = 2600, dark = true, prepare = on)
    }

    @Test
    fun linkQuickFillCards() {
        for ((kind, missing) in listOf("group" to 0, "birthday" to 1, "contact" to 2)) {
            val model = AppModel(storeWithTeam())
            val person = model.link.addPerson("Carla", phone = if (missing == 2) "" else "0917 555 0123", organization = "Choir").record!!
            val group = model.link.addGroup("Climbing").record!!
            if (missing != 0) model.link.setGroups(person.id, listOf(group.id))
            if (missing != 1) model.link.setBirthday(person.id, 3, 3, null)
            render("link-quickfill-$kind", height = 1300) {
                PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.QuickFillScreen(model, app.pokeplan.ui.screens.Module.LINK) {} } }
            }
        }
    }

    @Test
    fun linkAlbumSearchAndAnswers() {
        fun prepared(model: AppModel) {
            val ana = model.linkData.people.first { it.name == "Ana Reyes" }
            val era = model.link.addEra("College years", app.pokeplan.link.PartialDate(2020), app.pokeplan.link.PartialDate(2024)).record!!
            for ((title, year) in listOf("Lunch by the choir room" to 2024, "Ramen after the recital" to 2023)) {
                model.link.addMemory(title, app.pokeplan.link.PartialDate(year, 3, 14), personIds = listOf(ana.id), eraIds = listOf(era.id))
            }
            model.link.updateProfile(ana.id, app.pokeplan.link.Profile(answers = listOf(app.pokeplan.link.Answer("Nickname", "Annie"), app.pokeplan.link.Answer("Favourite food", "Kare-kare")), mbti = "INFP"))
        }
        for (dark in listOf(false, true)) {
            val tag = if (dark) "-dark" else ""
            val scale = if (dark) 1f else 1.3f
            link("link-chapter$tag", app.pokeplan.ui.link.LinkSection.MEMORIES, fontScale = scale, dark = dark, prepare = { m -> prepared(m); app.pokeplan.ui.link.openChapter(m, m.linkData.eras.single().id) })
            link("link-search$tag", null, fontScale = scale, dark = dark, prepare = { m -> prepared(m); m.linkSearchRequest = "choir" })
            link("link-answers$tag", app.pokeplan.ui.link.LinkSection.PEOPLE, fontScale = scale, dark = dark, height = 2200, prepare = { m -> prepared(m); app.pokeplan.ui.link.openPerson(m, m.linkData.people.first { it.name == "Ana Reyes" }.id, 1) })
            link("link-settings$tag", app.pokeplan.ui.link.LinkSection.SETTINGS, fontScale = scale, dark = dark, height = 2400)
        }
    }

    @Test
    fun linkSeveralNumbers() {
        val card = app.pokeplan.link.ContactCard("a", "Ana Reyes", listOf("0922 555 0199"), listOf("ana@example.com"), "Northside Music School")
        for (dark in listOf(false, true)) {
            val model = AppModel(storeWithTeam())
            val ana = model.link.addPerson("Ana Reyes", phone = "0917 555 0142", organization = "Northside Choir").record!!
            model.link.updatePerson(ana.copy(morePhones = listOf("0922 555 0111"), moreEmails = listOf("ana.r@school.example"), email = "ana@old.example"))
            val tag = if (dark) "-dark" else ""
            render("link-import-changed$tag", height = 1500, fontScale = if (dark) 1f else 1.3f) {
                val found = model.link.contactChanges(listOf(card), mapOf("a" to ana.id)).single()
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { Column(Modifier.padding(20.dp), androidx.compose.foundation.layout.Arrangement.spacedBy(app.pokeplan.ui.theme.Spacing.M)) { app.pokeplan.ui.link.ChangedPerson(model, found) {} } } }
            }
            render("link-person-edit-numbers$tag", height = 1500) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { Column(Modifier.padding(20.dp)) { app.pokeplan.ui.link.PersonForm(model, model.linkData.people.first { it.id == ana.id }) {} } } }
            }
        }
    }

    @Test
    fun linkContactImport() {
        fun fake(allowed: Boolean) = object : ContactSource {
            override fun permitted() = allowed
            override fun requestPermission(done: (Boolean) -> Unit) = done(allowed)
            override fun contacts() = listOf(
                app.pokeplan.link.ContactCard("a", "Ana Reyes", listOf("0917 123 4567"), emptyList(), "Choir", app.pokeplan.link.ContactBirthday(3, 14, 1994)),
                app.pokeplan.link.ContactCard("b", "Maria Clara Delos Santos-Villanueva de la Cruz-Fernandez", listOf("+63 917 555 0100"), emptyList(), "Barangay Health Centre", app.pokeplan.link.ContactBirthday(2, 29)),
                app.pokeplan.link.ContactCard("c", "Ben Cruz"),
                app.pokeplan.link.ContactCard("d", "Carla Mendoza", listOf("02 8123 4567")),
                app.pokeplan.link.ContactCard("e", "Dan"),
            )
        }
        for (dark in listOf(false, true)) {
            for ((tag, allowed) in listOf("ask" to false, "pick" to true)) {
                val store = storeWithTeam()
                val source = fake(allowed)
                val model = AppModel(store, contacts = source)
                model.link.addPerson("Ana Reyes", organization = "Choir")
                model.link.addPerson("Carla M.", phone = "02 8123 4567")
                model.link.importContacts(listOf(app.pokeplan.link.ImportPick(app.pokeplan.link.ContactCard("c", "Ben"))))
                render("link-import-$tag${if (dark) "-dark" else ""}", height = 1700) {
                    PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { Column(Modifier.padding(20.dp)) { app.pokeplan.ui.link.ContactImportView(model, source) {} } } }
                }
            }
        }
        val source = fake(true)
        for ((tag, scale) in listOf("picked" to 1f, "picked-xl" to 1.3f)) {
            val model = AppModel(storeWithTeam(), contacts = source)
            model.link.addPerson("Carla M.", phone = "02 8123 4567")
            model.link.addPerson("Carla Mendoza Jr.", phone = "02 8123 4567")
            model.link.importContacts(listOf(app.pokeplan.link.ImportPick(app.pokeplan.link.ContactCard("c", "Ben"))))
            render("link-import-$tag", height = 2000, fontScale = scale, interact = pressing("Pick", "Carla Mendoza")) {
                PixelTheme(dark = false) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { Column(Modifier.padding(20.dp)) { app.pokeplan.ui.link.ContactImportView(model, source) {} } } }
            }
        }
        link("link-people-import", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1300, contacts = source, interact = { scene ->
            // The import key sits in the closed More accordion under the list.
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, androidx.compose.ui.geometry.Offset(90f, 525f))
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, androidx.compose.ui.geometry.Offset(90f, 525f))
        })
        for (dark in listOf(false, true)) link("link-dates-remind${if (dark) "-dark" else ""}", app.pokeplan.ui.link.LinkSection.REMINDERS, height = 2100, dark = dark, interact = { scene ->
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, androidx.compose.ui.geometry.Offset(268f, 443f))
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, androidx.compose.ui.geometry.Offset(268f, 443f))
        })
    }

    @Test
    fun largeTextLink() {
        app.pokeplan.ui.link.LinkSection.entries.forEach { link("link-xl-${it.name.lowercase()}", it, height = 2800, fontScale = 1.3f) }
    }

    @Test
    fun mintMenu() = mint("mint-menu", null, height = 2400, mintParty = 3)

    @Test
    fun mintMenuEmptyShowsTheTutorial() = mint("mint-menu-empty", null, height = 2000, empty = true)

    @Test
    fun mintMenuDark() = mint("mint-menu-dark", null, height = 2400, mintParty = 3, dark = true)

    @Test
    fun mintMenuWithAmountsHidden() = mint("mint-menu-hidden", null, height = 2400, mintParty = 1, hide = true)

    @Test
    fun mintActivityAndAccounts() {
        mint("mint-activity", app.pokeplan.ui.mint.MintSection.ACTIVITY, height = 2800)
        mint("mint-accounts", app.pokeplan.ui.mint.MintSection.ACCOUNTS, height = 2200)
        for (dark in listOf(false, true)) mint("mint-add${if (dark) "-dark" else ""}", app.pokeplan.ui.mint.MintSection.ACTIVITY, height = 2200, dark = dark, settings = { it.mintStartType = app.pokeplan.mint.TxType.EXPENSE })
        mint("mint-add-xl", app.pokeplan.ui.mint.MintSection.ACTIVITY, height = 2600, fontScale = 1.3f, settings = { it.mintStartType = app.pokeplan.mint.TxType.EXPENSE })
    }

    @Test
    fun mintFirstAccount() {
        mint("mint-first-account", app.pokeplan.ui.mint.MintSection.ACCOUNTS, height = 2200, empty = true)
        mint("mint-first-account-dark", app.pokeplan.ui.mint.MintSection.ACCOUNTS, height = 2200, empty = true, dark = true)
        mint("mint-first-account-xl", app.pokeplan.ui.mint.MintSection.ACCOUNTS, height = 2800, empty = true, fontScale = 1.3f)
    }

    @Test
    fun healConnections() {
        heal("heal-connections", app.pokeplan.ui.heal.HealSection.CONNECTIONS, height = 2200)
    }

    @Test
    fun healHuaweiProbe() {
        class Fake(val on: Boolean, val seen: app.pokeplan.integrations.huawei.HuaweiSeen) : HuaweiReader {
            override fun state() = HuaweiReaderState(installed = true, screenReading = on, notificationReading = on, walking = false)
            override fun seen() = seen
            override fun clear() {}
            override fun walk(known: app.pokeplan.integrations.huawei.HuaweiWalk.Known, done: (String?) -> Unit, scan: app.pokeplan.integrations.huawei.HuaweiWalk.Scan) = done(null)
            override fun turnOff() {}
            override fun openScreenReadingSettings() {}
            override fun openNotificationSettings() {}
            override fun openAppInfo() {}
        }
        val page = app.pokeplan.integrations.huawei.ScreenCapture(1, "MainActivity", listOf(
            app.pokeplan.integrations.huawei.ScreenNode("Health", viewId = "com.huawei.health:id/title", type = "TextView", depth = 1),
            app.pokeplan.integrations.huawei.ScreenNode("12,045", "Steps 12045 of 10000", "com.huawei.health:id/tv_step_value", "TextView", 3, clickable = true),
            app.pokeplan.integrations.huawei.ScreenNode("Sleep  7 h 12 min", viewId = "com.huawei.health:id/sleep_card", type = "LinearLayout", depth = 3, clickable = true),
            app.pokeplan.integrations.huawei.ScreenNode(viewId = "com.huawei.health:id/recycler", type = "RecyclerView", depth = 2, scrollable = true),
        ))
        fun hw(id: String, text: String) = app.pokeplan.integrations.huawei.ScreenNode(text, viewId = "com.huawei.health:id/hw_show_health_running_history_child_item_$id")
        val sessions = app.pokeplan.integrations.huawei.ScreenCapture(2, "SportHistoryActivity", listOf(
            hw("chief_sport_type_text", "Outdoor walk"), hw("date", "January 3"), hw("left_date_text", "5:40 PM"), hw("chief_sport_data_text", "3.10"),
            hw("chief_sport_data_unit", "km"), hw("center_text", "00:41:05"),
        ))
        val seen = app.pokeplan.integrations.huawei.HuaweiSeen(listOf(page, sessions), listOf(app.pokeplan.integrations.huawei.NotificationCapture(2, "12,045 steps", "Goal 10,000 steps · 8.2 km")))
        listOf(false, true).forEach { dark ->
            val model = AppModel(storeWithTeam())
            render("heal-huawei-off${if (dark) "-dark" else ""}", height = 700) { PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                androidx.compose.foundation.layout.Column(Modifier.padding(16.dp)) { app.pokeplan.ui.heal.HuaweiProbeBox(model, Fake(false, app.pokeplan.integrations.huawei.HuaweiSeen())) } } } }
            render("heal-huawei-seen${if (dark) "-dark" else ""}", height = 2000) { PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                androidx.compose.foundation.layout.Column(Modifier.padding(16.dp)) { app.pokeplan.ui.heal.HuaweiProbeBox(model, Fake(true, seen), startShowing = true) } } } }
        }
    }

    @Test
    fun mintLockedAndSettings() {
        mint("mint-locked", null, height = 900, gate = true, settings = { it.mint.setGate(true) })
        mint("mint-settings", app.pokeplan.ui.mint.MintSection.SETTINGS, height = 3200, gate = true, settings = { it.mint.setBillReminders(true) })
        mint("mint-bills-reminders", app.pokeplan.ui.mint.MintSection.PLANS, bills = true, height = 2600, settings = { it.mint.setBillReminders(true) })
    }

    @Test
    fun mintBillsSettled() = mint("mint-bills-settled", app.pokeplan.ui.mint.MintSection.PLANS, bills = true, height = 2200, settings = { m ->
        val bill = m.mint.data.bills.first { it.name == "Internet" }
        m.mint.settle(bill.id, bill.firstDue, app.pokeplan.mint.SettleStatus.PAID, 149_900)
    })

    @Test
    fun mintReceiveQrAndIncomeBill() {
        val png = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/q842iQAAAABJRU5ErkJggg=="
        for (dark in listOf(false, true)) {
            val store = storeWithTeam()
            store.markRewardsSeen()
            val model = AppModel(store, images = object : app.pokeplan.app.platform.ImageChooser { override fun choose(done: (ByteArray?, String?) -> Unit) {} })
            val acc = model.mint.addAccount("Daily account", app.pokeplan.mint.AccountType.BANK, "PHP", 4_250_000).record!!
            model.mint.setReceiveQr(acc.id, png)
            render("mint-account-qr${if (dark) "-dark" else ""}", height = 1100, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountOptions(model, model.mintData.accounts.first()) {} } }
            }
        }
        mint("mint-bills-income", app.pokeplan.ui.mint.MintSection.PLANS, bills = true, height = 2200, settings = { m ->
            m.mint.addBill("Salary", "PHP", app.pokeplan.mint.Frequency.MONTHLY, m.store.today, 3_500_000, categoryId = "cat-salary", income = true)
        })
    }

    @Test
    fun mintAccountActionsNarrowLargeFont() {
        val model = AppModel(storeWithTeam())
        val acc = model.mint.addAccount("Daily account", app.pokeplan.mint.AccountType.BANK, "PHP", 4_250_000).record!!
        render("mint-account-actions-narrow", height = 300, width = 540, fontScale = 1.3f, minBytes = 1_500) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountOptions(model, model.mintData.accounts.first { it.id == acc.id }) {} } }
        }
    }

    @Test
    fun mintCardColorPicker() {
        for (dark in listOf(false, true)) render("mint-card-colour-picker${if (dark) "-dark" else ""}", height = 700, minBytes = 3_000) {
            PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.CardColorPicker("#A98CF0") {} } }
        }
    }

    @Test
    fun mintAccountGroupsArrangeAndApp() {
        val launcher = object : app.pokeplan.app.platform.AppLauncher {
            val apps = listOf(app.pokeplan.app.platform.InstalledApp("GCash", "com.globe.gcash.android"), app.pokeplan.app.platform.InstalledApp("Maya", "com.paymaya"))
            override fun installed() = apps
            override fun label(packageName: String) = apps.firstOrNull { it.packageName == packageName }?.label
            override fun open(packageName: String) = true
        }
        val long = "Savings, investments and goals for later"
        check(long.length == 40)
        for (dark in listOf(false, true)) {
            val model = AppModel(storeWithTeam(), appLauncher = launcher)
            model.mint.addAccount("Daily account", app.pokeplan.mint.AccountType.BANK, "PHP", 4_250_000, group = "Daily spending")
            val gcash = model.mint.addAccount("GCash", app.pokeplan.mint.AccountType.EWALLET, "PHP", 120_000, group = "Daily spending").record!!
            val shared = model.mint.addAccount("Shared family fund", app.pokeplan.mint.AccountType.BANK, "PHP", 900_000, group = "Daily spending").record!!
            model.mint.updateAccount(shared.copy(hideFromTotal = true))
            model.mint.addAccount("Emergency fund", app.pokeplan.mint.AccountType.BANK, "PHP", 8_000_000, group = long)
            model.mint.addAccount("Dollar savings", app.pokeplan.mint.AccountType.BANK, "USD", 150_000, group = long)
            val card = model.mint.addAccount("Credit card", app.pokeplan.mint.AccountType.CREDIT_CARD, "PHP", 123_456_789, group = "Cards", limitMinor = 200_000_000, statementDay = 22, dueDay = 11).record!!
            model.mint.addAccount("Wallet", app.pokeplan.mint.AccountType.CASH, "PHP", 45_000)
            model.mint.updateAccount(gcash.copy(appPackage = "com.globe.gcash.android", hideFromTotal = true))
            val suffix = if (dark) "-dark" else ""
            render("mint-accounts-grouped$suffix", height = 1300, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountList(model, null) {} } }
            }
            render("mint-accounts-arrange$suffix", height = 1500, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountList(model, null, startArranging = true) {} } }
            }
            val g = model.mintData.accounts.first { it.id == gcash.id }
            render("mint-account-edit-app$suffix", height = 2100, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountOptions(model, g, startEditing = true) {} } }
            }
            render("mint-account-card-limit$suffix", height = 650, minBytes = 1_500) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountOptions(model, model.mintData.accounts.first { it.id == card.id }) {} } }
            }
            render("mint-account-card-edit$suffix", height = 2300, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountOptions(model, model.mintData.accounts.first { it.id == card.id }, startEditing = true) {} } }
            }
            render("mint-account-open-app$suffix", height = 400, minBytes = 1_500) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountOptions(model, g) {} } }
            }
        }
    }

    @Test
    fun mintPayLaterPlans() {
        for (dark in listOf(false, true)) {
            val model = AppModel(storeWithTeam())
            val m = model.mint
            val today = model.store.today
            fun ago(days: Int) = kotlinx.datetime.LocalDate.fromEpochDays(today.toEpochDays() - days)
            fun ahead(days: Int) = kotlinx.datetime.LocalDate.fromEpochDays(today.toEpochDays() + days)
            val wallet = m.addAccount("GCash", app.pokeplan.mint.AccountType.EWALLET, "PHP", 500_000).record!!
            val later = m.addAccount("SPayLater", app.pokeplan.mint.AccountType.PAY_LATER, "PHP", 0, limitMinor = 3_000_000, statementDay = 20, dueDay = 5).record!!
            val old = m.addPlanPurchase(later.id, "Old phone", 40_000, null, 2, app.pokeplan.mint.PlanEvery.MONTH, ago(120), day = ago(150)).record!!
            m.payPlan(old.id, 40_000, wallet.id, ago(100))
            val phones = m.addPlanPurchase(later.id, "Headphones", 120_000, null, 3, app.pokeplan.mint.PlanEvery.MONTH, ahead(20), app.pokeplan.mint.FeeRule.RatePerPeriod(200), app.pokeplan.mint.FeeKind.INTEREST).record!!
            m.payPlan(phones.id, 20_000, wallet.id)
            val laptop = m.addPlanPurchase(later.id, "Laptop sleeve and mouse", 100_000, null, 5, app.pokeplan.mint.PlanEvery.MONTH, ago(65), day = ago(100)).record!!
            m.payPlan(laptop.id, 30_000, wallet.id, ago(60))
            m.refundPlan(laptop.id, 20_000)
            m.addLateFee(laptop.id, 3, 5_000)
            m.addPlanPurchase(later.id, "Phone case", 45_000, null, 3, app.pokeplan.mint.PlanEvery.MONTH, ahead(20))
            val suffix = if (dark) "-dark" else ""
            render("mint-paylater-bill$suffix", height = 1300, minBytes = 3_000) {
                PixelTheme(dark = dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) {
                        app.pokeplan.ui.theme.TextBox {
                            val bill = model.mint.openBills(later.id).first { it.lines.size > 1 }
                            androidx.compose.foundation.layout.Column { app.pokeplan.ui.mint.BillRow(model, bill, true, {}, {}) }
                        }
                    }
                }
            }
            render("mint-paylater-options$suffix", height = 1900, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountOptions(model, model.mintData.accounts.first { it.id == later.id }) {} } }
            }
            render("mint-plan-form$suffix", height = 3500, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.theme.TextBox { app.pokeplan.ui.mint.NewPurchaseForm(model, model.mintData.accounts.first { it.id == later.id }, "Standing fan", "12345.67", "12", "1.5") {} } } }
            }
            render("mint-plan-options$suffix", height = 2000, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.theme.TextBox { app.pokeplan.ui.mint.PlanOptions(model, laptop.id) {} } } }
            }
        }
    }

    @Test
    fun mintExistingInstallments() {
        for (dark in listOf(false, true)) {
            val model = AppModel(storeWithTeam())
            val later = model.mint.addAccount("SPayLater", app.pokeplan.mint.AccountType.PAY_LATER, "PHP", 0, limitMinor = 300_000_000, dueDay = 5).record!!
            val suffix = if (dark) "-dark" else ""
            render("mint-existing-installments$suffix", height = 2100, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.theme.TextBox {
                    app.pokeplan.ui.mint.NewPurchaseForm(model, later, startExisting = true, existingAmounts = listOf("1234567.89", "1234567.89", "999999.99"), existingFees = listOf("", "12345.67", "")) {}
                } } }
            }
            render("mint-existing-hint$suffix", height = 700, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountOptions(model, model.mintData.accounts.first { it.id == later.id }) {} } }
            }
        }
    }

    @Test
    fun mintPaydays() {
        for (dark in listOf(false, true)) {
            val suffix = if (dark) "-dark" else ""
            val model = AppModel(storeWithTeam())
            model.mint.addBill("Salary", "PHP", app.pokeplan.mint.Frequency.SEMI_MONTHLY, kotlinx.datetime.LocalDate(2026, 11, 15), 2_500_000, income = true, days = listOf(15, 30), workday = true, estimate = true)
            model.mint.setDayOff(kotlinx.datetime.LocalDate(2026, 12, 24), true)
            render("mint-paydays-bills$suffix", height = 900, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) { app.pokeplan.ui.mint.BillsView(model, startManage = true) } } }
            }
            val fresh = AppModel(storeWithTeam())
            for ((tag, scale) in listOf("" to 1f, "-large" to 1.3f)) render("mint-paydays-add$tag$suffix", height = 1900, fontScale = scale, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) { app.pokeplan.ui.mint.BillsView(fresh, startAdding = true, startIncome = true, startFrequency = app.pokeplan.mint.Frequency.SEMI_MONTHLY) } } }
            }
            render("mint-paydays-holidays$suffix", height = 2300, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.PaydaysAndHolidays(model) } }
            }
        }
    }

    @Test
    fun mintInstallmentEntryPoints() {
        fun ago(today: kotlinx.datetime.LocalDate, d: Int) = kotlinx.datetime.LocalDate.fromEpochDays(today.toEpochDays() - d)
        fun ahead(today: kotlinx.datetime.LocalDate, d: Int) = kotlinx.datetime.LocalDate.fromEpochDays(today.toEpochDays() + d)
        for (dark in listOf(false, true)) {
            val suffix = if (dark) "-dark" else ""
            val a = AppModel(storeWithTeam())
            a.mint.addAccount("SPayLater", app.pokeplan.mint.AccountType.PAY_LATER, "PHP", 0, limitMinor = 3_000_000)
            a.mint.addAccount("GCash", app.pokeplan.mint.AccountType.EWALLET, "PHP", 500_000)
            a.mintStartType = app.pokeplan.mint.TxType.EXPENSE
            render("mint-activity-installments$suffix", height = 3100, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) { app.pokeplan.ui.mint.ActivityView(a, startInstallments = true, startAmount = "12345.67") } } }
            }
            val m = AppModel(storeWithTeam())
            val today = m.store.today
            val wallet = m.mint.addAccount("GCash", app.pokeplan.mint.AccountType.EWALLET, "PHP", 500_000, group = "Daily").record!!
            val later = m.mint.addAccount("SPayLater", app.pokeplan.mint.AccountType.PAY_LATER, "PHP", 0, limitMinor = 3_000_000, group = "Credit").record!!
            val card = m.mint.addAccount("Credit card", app.pokeplan.mint.AccountType.CREDIT_CARD, "PHP", 150_000, group = "Credit").record!!
            m.mint.addAccount("Savings", app.pokeplan.mint.AccountType.BANK, "PHP", 8_000_000, group = "Daily")
            val hiddenAcc = m.mint.addAccount("Shared fund", app.pokeplan.mint.AccountType.BANK, "PHP", 900_000).record!!
            m.mint.updateAccount(hiddenAcc.copy(hideFromTotal = true))
            m.mint.addPlanPurchase(later.id, "Headphones", 120_000, null, 3, app.pokeplan.mint.PlanEvery.MONTH, ago(today, 3), day = ago(today, 33))
            m.mint.addPlanPurchase(card.id, "Phone case and charger", 90_000, null, 3, app.pokeplan.mint.PlanEvery.MONTH, ahead(today, 9))
            m.mint.addBill("Rent", "PHP", app.pokeplan.mint.Frequency.MONTHLY, ahead(today, 5), 800_000)
            m.mintStartType = app.pokeplan.mint.TxType.TRANSFER
            render("mint-activity-payfor$suffix", height = 1800, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) { app.pokeplan.ui.mint.ActivityView(m) } } }
            }
            render("mint-bills-installments$suffix", height = 1900, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) { app.pokeplan.ui.mint.BillsView(m, openInstallments = true) } } }
            }
            m.module = app.pokeplan.ui.screens.Module.MINT
            m.mintSection = app.pokeplan.ui.mint.MintSection.BREAKDOWN
            render("mint-overview-breakdown$suffix", height = 2300, minBytes = 3_000) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(m, focusTab = true) {} } }
            }
        }
        mint("mint-account-types-large", app.pokeplan.ui.mint.MintSection.ACCOUNTS, height = 1900, fontScale = 1.3f, empty = true)
    }

    @Test
    fun mintQrFullScreen() {
        val quietViewer = object : app.pokeplan.app.platform.ImageViewer {
            override fun bright(on: Boolean) = Unit
            override fun share(png: ByteArray, name: String): String = ""
            override fun save(bytes: ByteArray, name: String, done: (String) -> Unit) = Unit
            override fun open(bytes: ByteArray, name: String): String = ""
            override fun awake(on: Boolean) = Unit
        }
        val qr = app.pokeplan.ui.gear.QrCode.encode("https://example.com/pay/daily-account-4821")!!
        val quiet = 4
        val scale = 400 / (qr.size + 2 * quiet)
        val side = (qr.size + 2 * quiet) * scale
        val px = IntArray(side * side) { i ->
            val x = i % side / scale - quiet
            val y = i / side / scale - quiet
            if (qr.dark(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val skia = org.jetbrains.skia.Bitmap().apply {
            allocPixels(org.jetbrains.skia.ImageInfo.makeN32(side, side, org.jetbrains.skia.ColorAlphaType.PREMUL))
            installPixels(java.nio.ByteBuffer.allocate(px.size * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN).also { b -> px.forEach { b.putInt(it) } }.array())
        }.let { org.jetbrains.skia.Image.makeFromBitmap(it) }
        val square = skia.toComposeImageBitmap()
        val w = 540; val h = 1188
        val surface = org.jetbrains.skia.Surface.makeRasterN32Premul(w, h)
        surface.canvas.apply {
            clear(0xFFFFFFFF.toInt())
            drawRRect(org.jetbrains.skia.RRect.makeXYWH(30f, 200f, w - 60f, 700f, 40f), org.jetbrains.skia.Paint().apply { color = 0xFF1F6FD6.toInt() })
            drawRect(org.jetbrains.skia.Rect.makeXYWH(80f, 300f, w - 160f, w - 160f), org.jetbrains.skia.Paint().apply { color = 0xFFFFFFFF.toInt() })
            drawImageRect(skia, org.jetbrains.skia.Rect.makeXYWH(90f, 310f, w - 180f, w - 180f))
        }
        val portrait = surface.makeImageSnapshot().toComposeImageBitmap()
        val png = { i: org.jetbrains.skia.Image -> i.encodeToData(EncodedImageFormat.PNG)!!.bytes }
        for ((shape, bytes) in listOf("square" to png(skia), "portrait" to png(surface.makeImageSnapshot()))) for (dark in listOf(false, true)) {
            render("mint-qr-fullscreen-$shape${if (dark) "-dark" else ""}", minBytes = 3_000) {
                PixelTheme(dark = dark) {
                    val state = androidx.compose.runtime.remember {
                        app.pokeplan.ui.media.PhotoViewerState(
                            listOf(app.pokeplan.ui.media.MediaItem("qr", app.pokeplan.ui.media.MediaSources.bytes(bytes), title = "Daily account", description = "Receive money QR code")), 0,
                            app.pokeplan.ui.media.PhotoViewerConfig(
                                allowShare = true, showImageCounter = false, backdrop = app.pokeplan.ui.media.ViewerBackdrop.LIGHT, crisp = true,
                                module = app.pokeplan.ui.theme.ModuleAccent.MINT, shareLabel = "QR code",
                            ),
                        )
                    }
                    app.pokeplan.ui.media.PhotoViewerScreen(state, {}, quietViewer)
                }
            }
        }
        // The shared viewer as a gallery: a counter, the caption and date, the Info panel open, in both palettes.
        val shots = listOf(0xFF5B8DEF.toInt(), 0xFFEF8D5B.toInt(), 0xFF5BEF8D.toInt()).mapIndexed { i, colour ->
            val surf = org.jetbrains.skia.Surface.makeRasterN32Premul(900, 600)
            surf.canvas.clear(colour)
            surf.canvas.drawRect(org.jetbrains.skia.Rect.makeXYWH(100f + i * 80f, 120f, 300f, 300f), org.jetbrains.skia.Paint().apply { color = 0xFF202030.toInt() })
            png(surf.makeImageSnapshot())
        }
        for (dark in listOf(false, true)) render("photo-viewer-gallery${if (dark) "-dark" else ""}", minBytes = 3_000) {
            PixelTheme(dark = dark) {
                val state = androidx.compose.runtime.remember {
                    app.pokeplan.ui.media.PhotoViewerState(
                        shots.mapIndexed { i, b ->
                            app.pokeplan.ui.media.MediaItem(
                                "p$i", app.pokeplan.ui.media.MediaSources.bytes(b), "image/png", title = "Beach trip", description = "Photo ${i + 1} of the trip",
                                dateLabel = "Summer 2019", fileName = "beach-$i.png",
                            )
                        },
                        1, app.pokeplan.ui.media.PhotoViewerConfig(showMetadata = true, module = app.pokeplan.ui.theme.ModuleAccent.LINK, allowShare = true, actions = listOf(app.pokeplan.ui.media.ViewerAction("Open memory") {})),
                    ).also { it.toggleInfo() }
                }
                app.pokeplan.ui.media.PhotoViewerScreen(state, {}, quietViewer)
            }
        }
        val acc = AppModel(storeWithTeam(), images = object : app.pokeplan.app.platform.ImageChooser { override fun choose(done: (ByteArray?, String?) -> Unit) {} }).let { m -> m to m.mint.addAccount("Daily account", app.pokeplan.mint.AccountType.BANK, "PHP", 4_250_000).record!! }
        val enc = { b: org.jetbrains.skia.Image -> kotlin.io.encoding.Base64.encode(b.encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)!!.bytes) }
        acc.first.mint.setReceiveQr(acc.second.id, enc(surface.makeImageSnapshot()))
        render("mint-account-qr-portrait", height = 2000, minBytes = 3_000) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountOptions(acc.first, acc.first.mintData.accounts.first()) {} } }
        }
        render("mint-account-edit-qr", height = 2000, minBytes = 3_000) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountOptions(acc.first, acc.first.mintData.accounts.first(), startEditing = true) {} } }
        }
        val bare = AppModel(storeWithTeam(), images = object : app.pokeplan.app.platform.ImageChooser { override fun choose(done: (ByteArray?, String?) -> Unit) {} })
        bare.mint.addAccount("Spare wallet", app.pokeplan.mint.AccountType.CASH, "PHP", 10_000)
        render("mint-account-edit-noqr", height = 1700, minBytes = 3_000) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.mint.AccountOptions(bare, bare.mintData.accounts.first(), startEditing = true) {} } }
        }
    }

    @Test
    fun tileBoxCorners() {
        listOf(2, 120, 260, 420, 560, 700).forEach { frames ->
            render("tilebox-$frames", frames = frames, height = 380) {
                PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) {
                    app.pokeplan.ui.world.TileBox("mt-ember", listOf(app.pokeplan.ui.world.TileWalker(25, false, "Pikachu")), animate = true) { Text("Team 2") }
                } }
            }
        }
    }

    @Test
    fun mintAccountEdit() {
        val store = storeWithTeam()
        val model = AppModel(store)
        val account = model.mint.addAccount("Daily account", app.pokeplan.mint.AccountType.BANK, "PHP", 4_250_000, suffix = "4821", group = "Daily spending").record!!
        val fresh = model.mint.addAccount("Spare wallet", app.pokeplan.mint.AccountType.CASH, "PHP", 10_000).record!!
        model.mint.record(app.pokeplan.mint.TxType.EXPENSE, 184_550, account.id, categoryId = "cat-food", payee = "Wet market")
        render("mint-account-edit", height = 1900) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { androidx.compose.foundation.layout.Column { app.pokeplan.ui.mint.AccountOptions(model, account, startEditing = true) {}; app.pokeplan.ui.mint.AccountOptions(model, fresh, startEditing = true) {} } } }
        }
    }

    /** The screens the UX audit changed, at the largest Android text size (2x), to see that nothing clips or overlaps. */
    @Test
    fun auditLargestText() {
        mint("audit-mint-overview", null, height = 3600, fontScale = 2f)
        mint("audit-mint-activity", app.pokeplan.ui.mint.MintSection.ACTIVITY, height = 3600, fontScale = 2f)
        mint("audit-mint-plans", app.pokeplan.ui.mint.MintSection.PLANS, height = 3600, fontScale = 2f)
        heal("audit-heal-today", null, height = 3600, fontScale = 2f)
        heal("audit-heal-activity", app.pokeplan.ui.heal.HealSection.ACTIVITY, height = 3600, fontScale = 2f)
        link("audit-link-people", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 3600, fontScale = 2f)
        household("audit-base-belongings", app.pokeplan.ui.base.BaseSection.BELONGINGS, height = 3600, fontScale = 2f)
    }

    @Test
    fun largeTextMint() {
        mint("mint-xl-menu", null, height = 4200, mintParty = 3, fontScale = 1.3f)
        app.pokeplan.ui.mint.MintSection.entries.forEach { mint("mint-xl-${it.name.lowercase()}", it, height = 2800, fontScale = 1.3f) }
    }

    @Test
    fun homeRegions() {
        pinDay()
        val store = storeWithTeam()
        store.changeSettings { it.copy(reduceMotion = true) }
        store.addTask("Write the report", Rank.B, planned = store.today, estimateMinutes = 45)
        store.markRewardsSeen()
        store.markVersionSeen(AppVersion.NAME)
        store.data.player.pokemon.filter { it.id != store.data.player.buddyId }.take(2).forEach { store.setInParty(it.id, true, app.pokeplan.core.pokemon.PartyIds.CARE) }
        val model = AppModel(store)
        val water = model.care.addRoutine("Drink a glass of water", kotlinx.datetime.LocalTime(9, 0))
        model.care.addRoutine("Stretch for five minutes")
        model.care.completeRoutine(water.id)
        store.markRewardsSeen()
        render("home-regions", height = 1700) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.HomeScreen(model) {} } } }
    }

    @Test
    fun careRoutineEditor() {
        pinDay()
        val model = AppModel(storeWithTeam())
        val r = model.care.addRoutine("Drink a glass of water", kotlinx.datetime.LocalTime(9, 0), setOf(kotlinx.datetime.DayOfWeek.MONDAY, kotlinx.datetime.DayOfWeek.FRIDAY))
        render("care-routine-edit-xl", fontScale = 1.3f, height = 1500) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.care.RoutinePage(model, app.pokeplan.ui.care.CarePage.Edit(r.id)) } } }
    }

    @Test
    fun largeTextModules() {
        app.pokeplan.ui.screens.PlanSection.entries.filter { it != app.pokeplan.ui.screens.PlanSection.FOCUS }.forEach { sec ->
            meStore("plan-xl-${sec.name.lowercase()}", prepare = { it.module = app.pokeplan.ui.screens.Module.PLAN; it.planSection = sec }, height = 1500, fontScale = 1.3f) { m -> app.pokeplan.ui.screens.ModulesScreen(m, focusTab = true) {} }
        }
        meStore("plan-xl-menu", prepare = { it.module = app.pokeplan.ui.screens.Module.PLAN; it.store.markRewardsSeen() }, height = 3600, fontScale = 1.3f) { m -> app.pokeplan.ui.screens.ModulesScreen(m, focusTab = true) {} }
        care("care-xl-today", null, height = 2400, fontScale = 1.3f)
        app.pokeplan.ui.care.CareSection.entries.forEach { care("care-xl-${it.name.lowercase()}", it, height = 1500, fontScale = 1.3f) }
        (0..3).forEach { collection("collection-xl-$it", it, hatched = 6, fontScale = 1.3f, height = 1500) }
        collection("collection-xl-menu", -1, fontScale = 1.3f)
    }

    @Test
    fun loadingStates() {
        for ((suffix, dark, scale) in listOf(Triple("", false, 1f), Triple("-dark", true, 1f), Triple("-xl", false, 1.3f))) {
            render("loading$suffix", height = 1200, fontScale = scale) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { LoadingGallery() } } }
        }
        render("loading-screen") { PixelTheme(false) { app.pokeplan.ui.theme.LoadingScreen("PokéLife", status = "Opening your save…") } }
        render("loading-screen-dark") { PixelTheme(true) { app.pokeplan.ui.theme.LoadingScreen("PokéLife", status = "Opening your save…") } }
        // Reduce motion on so the first frame is the finished one (the fade-in would otherwise start at nothing).
        for ((suffix, dark) in listOf("" to false, "-dark" to true)) {
            render("startup$suffix") { androidx.compose.runtime.CompositionLocalProvider(app.pokeplan.ui.screens.LocalReduceMotion provides true) { app.pokeplan.ui.screens.StartupLoading(darkTheme = dark) } }
        }
    }

    @Composable
    private fun LoadingGallery() {
        val A = androidx.compose.foundation.layout.Arrangement
        Column(Modifier.padding(Spacing.L), verticalArrangement = A.spacedBy(Spacing.L)) {
            Text("A loading key keeps the label's width", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = A.spacedBy(Spacing.S)) {
                app.pokeplan.ui.theme.PixelButton("Save a copy", {})
                app.pokeplan.ui.theme.PixelButton("Save a copy", {}, loading = true)
            }
            Row(horizontalArrangement = A.spacedBy(Spacing.S)) {
                app.pokeplan.ui.theme.PixelButton("Restore from a file", {}, color = Pixel.Warning)
                app.pokeplan.ui.theme.PixelButton("Restore from a file", {}, color = Pixel.Warning, loading = true)
            }
            Row(horizontalArrangement = A.spacedBy(Spacing.S)) {
                app.pokeplan.ui.theme.PixelIconButton("close", "Close", {})
                app.pokeplan.ui.theme.PixelIconButton("close", "Close", {}, loading = true)
                app.pokeplan.ui.theme.PixelButton("Save", {}, compact = true)
                app.pokeplan.ui.theme.PixelButton("Save", {}, compact = true, loading = true)
            }
            Text("Skeletons hold a list, a card and a paragraph", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
            app.pokeplan.ui.theme.TextBox {
                Column(verticalArrangement = A.spacedBy(Spacing.M)) {
                    app.pokeplan.ui.theme.PixelTitle("Automatic backups")
                    app.pokeplan.ui.theme.SkeletonRows(count = 2)
                }
            }
            Row(horizontalArrangement = A.spacedBy(Spacing.S)) {
                app.pokeplan.ui.theme.SkeletonPanel(Modifier.weight(1f), height = 72.dp)
            }
            app.pokeplan.ui.theme.LoadingState("Reading contacts")
            Box(Modifier.fillMaxWidth().height(150.dp)) { app.pokeplan.ui.theme.LoadingOverlay("Restoring your save…") }
        }
    }

    @Test
    fun componentGallery() {
        for ((suffix, dark, scale) in listOf(Triple("", false, 1f), Triple("-dark", true, 1f), Triple("-xl", false, 1.3f))) {
            render("components$suffix", height = 4800, fontScale = scale) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { Gallery() } } }
        }
    }

    /** The Mart's amount picker, open, with the smallest and the largest price, at normal and large text. */
    @Test
    fun martPickerOpen() = listOf(1f, 1.8f).forEach { scale ->
        val store = storeWithTeam(4)
        val rich = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data.copy(player = store.data.player.copy(coins = 98_765)))), clock)
        val model = AppModel(rich)
        render("mart-picker-${if (scale > 1f) "xl" else "open"}", height = 1400, fontScale = scale, interact = pressing("Buy")) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.pokemon.CollectionScreen(model, 4, null) } } }
    }

    @Test
    fun taskPageLong() {
        val store = started()
        val task = store.addTask("Prepare the quarterly report and the slides for the whole regional team before the holidays", planned = store.today.plus(kotlinx.datetime.DatePeriod(days = 9)))
        store.addSubtask(task.id, "Ask every department for its numbers and check them against last year"); store.addSubtask(task.id, "Go")
        store.updateTask(store.data.tasks.first { it.id == task.id }.copy(due = kotlinx.datetime.LocalDateTime(store.today.plus(kotlinx.datetime.DatePeriod(days = 12)), kotlinx.datetime.LocalTime(17, 30))))
        store.setPlannedTime(task.id, kotlinx.datetime.LocalTime(9, 0))
        store.setReminders(task.id, listOf(app.pokeplan.plan.ReminderOffset.AtTime, app.pokeplan.plan.ReminderOffset.Before(10), app.pokeplan.plan.ReminderOffset.Before(60)))
        store.completeSubtask(task.id, store.data.tasks.first { it.id == task.id }.subtasks.last().id)
        val model = AppModel(store)
        listOf(1f, 1.8f).forEach { scale ->
            render("task-long-${if (scale > 1f) "xl" else "page"}", height = 1400, fontScale = scale, frames = 20) {
                PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.TaskPage(model, task.id, onFocus = {}) } }
            }
        }
    }

    @Composable
    private fun Gallery() {
        val A = androidx.compose.foundation.layout.Arrangement
        val states = listOf("Rest" to app.pokeplan.ui.theme.KeyPreview(app.pokeplan.ui.theme.KeyState.Rest), "Hover" to app.pokeplan.ui.theme.KeyPreview(app.pokeplan.ui.theme.KeyState.Hovered),
            "Press" to app.pokeplan.ui.theme.KeyPreview(app.pokeplan.ui.theme.KeyState.Pressed), "Focus" to app.pokeplan.ui.theme.KeyPreview(app.pokeplan.ui.theme.KeyState.Rest, focused = true),
            "Off" to app.pokeplan.ui.theme.KeyPreview(app.pokeplan.ui.theme.KeyState.Disabled), "Load" to app.pokeplan.ui.theme.KeyPreview(app.pokeplan.ui.theme.KeyState.Loading))
        androidx.compose.foundation.layout.Column(Modifier.padding(Spacing.L), verticalArrangement = A.spacedBy(Spacing.S)) {
            for ((name, color) in listOf("Blue" to Pixel.Blue, "Green" to Pixel.Green, "Red" to Pixel.Danger, "Yellow" to Pixel.Yellow, "Neutral" to Pixel.InkSoft)) {
                Text(name, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = A.spacedBy(Spacing.XS)) {
                    states.forEach { (label, pv) -> app.pokeplan.ui.theme.PixelButton(label, {}, color = color, preview = pv, enabled = pv.state != app.pokeplan.ui.theme.KeyState.Disabled) }
                }
            }
            Text("Main key", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
            for (color in listOf(Pixel.Blue, Pixel.Green, Pixel.Yellow, Pixel.InkSoft) + app.pokeplan.ui.theme.ModuleAccent.entries.map { it.accent }) {
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = A.spacedBy(Spacing.XS)) {
                    states.forEach { (label, pv) -> app.pokeplan.ui.theme.PixelButton(label, {}, color = color, preview = pv, enabled = pv.state != app.pokeplan.ui.theme.KeyState.Disabled, main = true) }
                }
            }
            Text("Ticks (to do, done, off)", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = A.spacedBy(Spacing.S)) {
                listOf(Pixel.Green, Pixel.InkSoft).forEach { c ->
                    app.pokeplan.ui.theme.TickButton("To do", {}, c); app.pokeplan.ui.theme.TickButton("Done", {}, c, done = true)
                    app.pokeplan.ui.theme.TickButton("Off", {}, c, enabled = false); app.pokeplan.ui.theme.TickButton("Done, off", {}, c, done = true, enabled = false)
                }
            }
            Text("Compact", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = A.spacedBy(Spacing.S)) {
                app.pokeplan.ui.theme.PixelButton("Add", {}, compact = true); app.pokeplan.ui.theme.PixelButton("Add", {}, compact = true, enabled = false)
                app.pokeplan.ui.theme.PixelButton("Back", {}, color = Pixel.InkSoft, compact = true)
            }
            Text("Tabs and chips (selected, hover, press, focus, off)", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = A.spacedBy(Spacing.S)) {
                app.pokeplan.ui.screens.TabButton("Open", false, {}); app.pokeplan.ui.screens.TabButton("Done", true, {}); app.pokeplan.ui.screens.TabButton("Any", false, {}, enabled = false)
                app.pokeplan.ui.plan.ArrowButton("‹", "Back", true) {}; app.pokeplan.ui.plan.ArrowButton("›", "Next", false) {}
            }
            app.pokeplan.ui.screens.PixelDropdown(listOf<String?>(null, "Weekly", "Monthly"), null, { it ?: "All" }, {})
            app.pokeplan.ui.screens.PixelDropdown(listOf<String?>("Groceries and household supplies for the month"), "Groceries and household supplies for the month", { it ?: "" }, {})
            app.pokeplan.ui.plan.Segmented(listOf("Day", "Week", "Month"), 1) {}
            Text("Rows", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
            app.pokeplan.ui.theme.ChoiceRow(true, {}) { Text("Chosen") }
            app.pokeplan.ui.theme.ChoiceRow(false, {}) { Text("Not chosen") }
            app.pokeplan.ui.theme.ToggleRow("A setting", true, detail = "On") {}
            app.pokeplan.ui.theme.ToggleRow("A setting", false) {}
            app.pokeplan.ui.theme.ListRow(onClick = {}) { Text("A list row") }
            Text("Notices and chips", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
            app.pokeplan.ui.theme.NoticeTone.entries.forEach { app.pokeplan.ui.theme.Notice("A ${it.name.lowercase()} notice.", tone = it) }
            app.pokeplan.ui.theme.StatChip("12", { Text("★") })
            Text("Text fields (rest, placeholder, error, off, read-only)", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
            app.pokeplan.ui.theme.PixelField("Some text", {}, Modifier.fillMaxWidth(), singleLine = true, label = "Title", helper = "Up to 60 letters")
            app.pokeplan.ui.theme.PixelField("", {}, Modifier.fillMaxWidth(), singleLine = true, placeholder = "Add a task")
            app.pokeplan.ui.theme.PixelField("", {}, Modifier.fillMaxWidth(), singleLine = true, label = "Title", error = "Give it a name")
            app.pokeplan.ui.theme.PixelField("Locked", {}, Modifier.fillMaxWidth(), singleLine = true, label = "Title", enabled = false)
            app.pokeplan.ui.theme.PixelField("Read only", {}, Modifier.fillMaxWidth(), singleLine = true, readOnly = true)
            app.pokeplan.ui.theme.PixelBar(0.6f)
        }
    }

    @Test
    fun firstUse() {
        fun page(name: String, prepare: (AppModel) -> Unit = {}, content: @Composable (AppModel) -> Unit) {
            val model = AppModel(started()).also(prepare)
            render("first-$name", height = 1500) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { content(model) } } }
        }
        page("home") { app.pokeplan.ui.screens.HomeScreen(it) {} }
        page("modules") { app.pokeplan.ui.screens.ModulesScreen(it, focusTab = true) {} }
        page("plan") { it.module = app.pokeplan.ui.screens.Module.PLAN; app.pokeplan.ui.screens.ModulesScreen(it, focusTab = true) {} }
        app.pokeplan.ui.screens.PlanSection.entries.forEach { sec ->
            page("plan-${sec.name.lowercase()}") { it.module = app.pokeplan.ui.screens.Module.PLAN; it.planSection = sec; app.pokeplan.ui.screens.ModulesScreen(it, focusTab = true) {} }
        }
        page("care") { it.module = app.pokeplan.ui.screens.Module.CARE; app.pokeplan.ui.screens.ModulesScreen(it, focusTab = true) {} }
        app.pokeplan.ui.care.CareSection.entries.forEach { sec ->
            page("care-${sec.name.lowercase()}") { it.module = app.pokeplan.ui.screens.Module.CARE; it.careSection = sec; app.pokeplan.ui.screens.ModulesScreen(it, focusTab = true) {} }
        }
        app.pokeplan.ui.world.WorldSection.entries.filter { it != app.pokeplan.ui.world.WorldSection.SETTINGS }.forEach { sec ->
            page("world-${sec.name.lowercase()}") { it.worldSection = sec; app.pokeplan.ui.world.WorldScreen(it) }
        }
        for (i in 0..3) page("pokemon-$i") { app.pokeplan.ui.pokemon.CollectionScreen(it, i) }
        page("pokemon-quests") { app.pokeplan.ui.pokemon.CollectionScreen(it, -1) }
        page("me") { app.pokeplan.ui.screens.MeScreen(it, -1) }
    }

    @Test
    fun careNewPages() {
        for (dark in listOf(false, true)) for (scale in listOf(1f, 1.3f)) {
            val tone = (if (dark) "dark" else "light") + if (scale > 1f) "-large" else ""
            care("care-new-settings-$tone", app.pokeplan.ui.care.CareSection.SETTINGS, height = 1500, dark = dark, fontScale = scale)
            care("care-new-calm-$tone", app.pokeplan.ui.care.CareSection.CALM, height = 3200, dark = dark, fontScale = scale)
            care("care-new-first-$tone", app.pokeplan.ui.care.CareSection.ROUTINES, height = 1500, dark = dark, fontScale = scale, fresh = true)
            care("care-new-history-$tone", app.pokeplan.ui.care.CareSection.ROUTINES, height = 1500, dark = dark, fontScale = scale, page = app.pokeplan.ui.care.CarePage.History(""))
        }
    }

    @Test
    fun careToday() = care("care", null)

    @Test
    fun carePages() = listOf(false, true).forEach { dark ->
        val tone = if (dark) "dark" else "light"
        val day = storeWithTeam().today
        for ((suffix, scale) in listOf("" to 1f, "-xl" to 1.3f)) {
            care("care-checkin-$tone$suffix", app.pokeplan.ui.care.CareSection.DREAM, height = 1300, dark = dark, fontScale = scale, page = app.pokeplan.ui.care.CarePage.CheckIn())
            care("care-write-$tone$suffix", app.pokeplan.ui.care.CareSection.DREAM, height = 1080, dark = dark, fontScale = scale, page = app.pokeplan.ui.care.CarePage.Write(), journalDraft = "Walked by the river.")
            care("care-day-$tone$suffix", app.pokeplan.ui.care.CareSection.DREAM, height = 1080, dark = dark, fontScale = scale, page = app.pokeplan.ui.care.CarePage.Day(day))
            care("care-today-$tone$suffix", null, height = 1500, dark = dark, fontScale = scale)
            care("care-days-$tone$suffix", app.pokeplan.ui.care.CareSection.DREAM, height = 1300, dark = dark, fontScale = scale, journalEntries = 2)
        }
    }

    /** REP-213, REP-228, REP-189 and REP-190: the editor, a step, the break, a skill and the month. */
    @Test
    fun careMore() = listOf(false, true).forEach { dark ->
        val tone = if (dark) "dark" else "light"
        for ((suffix, scale) in listOf("" to 1f, "-xl" to 1.3f)) {
            val store = storeWithTeam()
            store.markRewardsSeen()
            val model = AppModel(store)
            val care = model.care
            val steps = listOf(app.pokeplan.care.RoutineStep("Dim the lights"), app.pokeplan.care.RoutineStep("Stretch your shoulders", 2), app.pokeplan.care.RoutineStep("Read a page"))
            val routine = care.addRoutine("Wind down", kotlinx.datetime.LocalTime(22, 0), steps = steps)
            care.completeRoutine(care.addRoutine("Drink a glass of water").id)
            (0 until 12).forEach { i -> care.saveDiary(mapOf(app.pokeplan.care.Emotion.JOY to 1 + i % 5), note = null, forDay = care.today.minus(kotlinx.datetime.DatePeriod(days = i))) }
            (0 until 12).forEach { i -> care.data.diary.getOrNull(i)?.let { c -> care.restore(care.data.copy(diary = care.data.diary.map { if (it.id == c.id) it.copy(mood = 1 + i % 5) else it })) } }
            care.write("Tea with a friend.", tags = setOf("People"))
            model.module = app.pokeplan.ui.screens.Module.CARE
            fun shot(name: String, height: Int = 800, content: @androidx.compose.runtime.Composable () -> Unit) =
                render("care2-$name-$tone$suffix", fontScale = scale, height = height) { PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { content() } } }
            shot("edit", 1100) { app.pokeplan.ui.care.RoutinePage(model, app.pokeplan.ui.care.CarePage.Edit(routine.id)) }
            shot("step") { app.pokeplan.ui.care.RoutineStepsPage(model, app.pokeplan.ui.care.CarePage.Steps(routine.id)) }
            shot("skill") { app.pokeplan.ui.care.SkillPage(model, app.pokeplan.care.Skills.byId("stop")!!) {} }
            care.arrive()
            render("care2-skillstep-$tone$suffix", fontScale = scale, height = 800 * 3 / 2, interact = { scene -> tap(scene, 270f, 1150f); tap(scene, 360f, 1150f) }) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.care.SkillPage(model, app.pokeplan.care.Skills.all.first { it.name == "Non-judgemental stance" }) {} } }
            }
            model.calmBreakSeconds = 120
            model.calmBreakStartedAt = model.now - 21_000
            shot("breath") { app.pokeplan.ui.care.BreathPage(model) }
            model.calmBreakStartedAt = null
            shot("trends", 1100) { androidx.compose.foundation.layout.Column(Modifier.padding(16.dp)) { app.pokeplan.ui.care.CareTrendsView(model) } }
        }
    }

    @Test
    fun careDreamFull() = care("care-full", app.pokeplan.ui.care.CareSection.DREAM, height = 3600, careParty = 3)

    @Test
    fun careVisit() = care("care-visit", app.pokeplan.ui.care.CareSection.DREAM, height = 3800, careParty = 3, visiting = true, page = app.pokeplan.ui.care.CarePage.Visitors)

    @Test
    fun careRoutines() = care("care-routines", app.pokeplan.ui.care.CareSection.ROUTINES)

    @Test
    fun careCalm() = care("care-calm", app.pokeplan.ui.care.CareSection.ROUTINES, calm = true, height = 1400)

    @Test
    fun careSkillGuide() = care("care-skill-guide", app.pokeplan.ui.care.CareSection.ROUTINES, calm = true, interact = { scene ->
        scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, androidx.compose.ui.geometry.Offset(200f, 945f))
        scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, androidx.compose.ui.geometry.Offset(200f, 945f))
    })

    @Test
    fun careFirstUse() = listOf(false, true).forEach { dark ->
        val tone = if (dark) "dark" else "light"
        care("care-first-use-$tone", null, height = 1500, fontScale = 1.3f, dark = dark, fresh = true)
        care("care-first-use-diary-$tone", app.pokeplan.ui.care.CareSection.DREAM, height = 1500, fontScale = 1.3f, dark = dark, fresh = true)
    }

    @Test
    fun careDiaryUnlogged() = care("care-diary-unlogged", app.pokeplan.ui.care.CareSection.DREAM, unlogged = true)

    @Test
    fun careDiary() = care("care-diary", app.pokeplan.ui.care.CareSection.DREAM)

    @Test
    fun careJournalList() = care("care-journal-list", app.pokeplan.ui.care.CareSection.DREAM, height = 1300, journalEntries = 3, interact = { scene -> tap(scene, 390f, 168f) })

    @Test
    fun careJournalListDark() = care("care-journal-list-dark", app.pokeplan.ui.care.CareSection.DREAM, height = 1300, dark = true, journalEntries = 3, interact = { scene -> tap(scene, 390f, 168f) })

    @Test
    fun careJournalPrompt() = care("care-journal-prompt", app.pokeplan.ui.care.CareSection.DREAM, height = 1300, journalDraft = "Walked by the river.", journalEntries = 2, interact = { scene -> tap(scene, 270f, 330f) })

    /** A row held half-way through a swipe to the left: the trash mark shows behind it. */
    @Test
    fun careJournalSwipe() = care("care-journal-swipe", app.pokeplan.ui.care.CareSection.DREAM, height = 1300, journalDraft = "Walked by the river.", journalEntries = 2, interact = { scene ->
        val to = androidx.compose.ui.input.pointer.PointerType.Touch
        var x = 470f
        scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, androidx.compose.ui.geometry.Offset(x, 855f), type = to)
        repeat(12) { x -= 8f; scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Move, androidx.compose.ui.geometry.Offset(x, 855f), type = to) }
    })

    @Test
    fun careJournalSearch() = care("care-journal-search", app.pokeplan.ui.care.CareSection.DREAM, height = 1300, journalDraft = "Walked by the river after work.", journalEntries = 4, interact = ::pullToSearch)

    @Test
    fun careJournalSearchDark() = care("care-journal-search-dark", app.pokeplan.ui.care.CareSection.DREAM, height = 1300, dark = true, journalDraft = "Walked by the river after work.", journalEntries = 4, interact = ::pullToSearch)

    @Test
    fun careJournal() = care("care-journal", app.pokeplan.ui.care.CareSection.DREAM, journalDraft = "Walked by the river after work.")

    @Test
    fun careTrends() = me("care-trends", 3)

    private fun weekToLookBackOn(): AppModel {
        val store = storeWithTeam(9)
        clock.millis += 6 * 86_400_000L
        listOf("Reply to the landlord" to 0, "Plan the trip" to 0, "Sweep the floor" to 1, "Book the dentist" to 2, "Water the plants" to 2, "Return the parcel" to 2, "Write the report" to 4).forEach { (title, day) ->
            val task = store.addTask(title, Rank.E, planned = store.today)
            val kept = clock.millis
            clock.millis = kept + 11 * 60_000L - day * 86_400_000L
            store.completeTask(task.id)
            clock.millis = kept
        }
        store.addEvent("Lunch with a friend", store.today, kotlinx.datetime.LocalTime(12, 0))
        val model = AppModel(store)
        model.care.restore(app.pokeplan.care.CareData(diary = (0 until 70).filter { it % 7 != 3 && it % 11 != 5 }.map { app.pokeplan.care.DiaryCard("c$it", store.today.minus(DatePeriod(days = it)), 0L, mood = 1 + (it * 7 + it / 5) % 5) }))
        return model
    }

    @Test
    fun lookBack() {
        for ((tone, dark, scale) in listOf(Triple("light", false, 1f), Triple("dark", true, 1f), Triple("xl", false, 1.3f))) {
            val model = weekToLookBackOn()
            fun page(name: String, height: Int, shown: AppModel = model, content: @Composable (AppModel) -> Unit) = render("look-back-$name-$tone", fontScale = scale, height = height) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(20.dp)) { androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)) { content(shown) } } }
            }
            page("week", 1200) { app.pokeplan.ui.screens.LookBackPage(it, {}, {}) }
            page("year", 1300) { app.pokeplan.ui.screens.LookBackPage(it, {}, {}, startYear = true) }
            page("empty", 500, AppModel(storeWithTeam())) { app.pokeplan.ui.screens.LookBackPage(it, {}, {}, startYear = true) }
            render("look-back-stats-$tone", fontScale = scale, height = 1300) { PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.MeScreen(model, 4) } } }
        }
    }

    @Test
    fun mintCardPaymentStaysInSight() {
        val model = AppModel(storeWithTeam())
        val m = model.mint
        val today = model.store.today
        fun ahead(days: Int) = today.plus(DatePeriod(days = days))
        m.addAccount("Wallet", app.pokeplan.mint.AccountType.EWALLET, "PHP", 2_006_800)
        val due = ahead(9)
        val card = m.addAccount("Credit card", app.pokeplan.mint.AccountType.CREDIT_CARD, "PHP", 0, limitMinor = 3_000_000, statementDay = today.minus(DatePeriod(days = 5)).dayOfMonth, dueDay = due.dayOfMonth).record!!
        m.restore(m.data.copy(accounts = m.data.accounts.map { if (it.id == card.id) it.copy(openingMinor = 320_000, openingDay = today.minus(DatePeriod(days = 60))) else it }))
        m.addBill("Internet", "PHP", app.pokeplan.mint.Frequency.MONTHLY, ahead(5), 149_900)
        m.addBill("Music", "PHP", app.pokeplan.mint.Frequency.MONTHLY, ahead(7), 14_900, accountId = card.id)
        render("mint-card-payment", height = 1100) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(20.dp)) { app.pokeplan.ui.mint.OverviewCard(model) } }
        }
    }

    @Test
    fun careDream() = care("care-dream", app.pokeplan.ui.care.CareSection.DREAM, careParty = 2)

    @Test
    fun meSettings() = me("me-settings", 0)

    @Test
    fun meStats() = meStore("me-stats", prepare = { m -> m.store.transferMany(List(3) { m.store.grantPokemon(16, "Quest").id }) }) { model ->
        app.pokeplan.ui.screens.MeScreen(model, 4)
    }

    @Test
    fun meSettingsGeneral() = meStore("me-settings-general", height = 2300) { model -> app.pokeplan.ui.screens.MeScreen(model, 5) }

    @Test
    fun meSettingsDateTime() = listOf(false, true).forEach { dark ->
        meStore("me-settings-date-time${if (dark) "-dark" else ""}", height = 1600, dark = dark) { model ->
            app.pokeplan.ui.screens.MeScreen(model, 12)
        }
    }

    @Test
    fun meSettingsPrivacy() = me("me-settings-privacy", 6)

    @Test
    fun meSettingsNotifications() = me("me-settings-notifications", 7)

    @Test
    fun meSettingsHomeAndRewards() {
        me("me-settings-home", 13)
        me("me-settings-rewards", 14)
    }

    @Test
    fun meSettingsBackups() = me("me-settings-backups", 8)

    @Test
    fun meHelp() = me("me-help", 1)

    @Test
    fun collectionGuardians() = collection("collection-guardians", 0, hatched = 6) { store ->
        val ids = listOf("uxie", "mew", "celebi").map { name -> store.grantPokemon(app.pokeplan.core.dex.Dex.species.first { it.identifier == name }.id, "Quest").id }
        store.slotGuardian(ids[0], app.pokeplan.core.pokemon.PartyIds.PLAN)
    }

    @Test
    fun onboardingStarters() {
        val store = GameStore(MemoryStorage(), clock)
        render("onboarding-starters") {
            PixelTheme { PixelBackground("bw12", Modifier.fillMaxSize()) { app.pokeplan.ui.screens.OnboardingScreen(store, startStep = 3) } }
        }
    }

    @Test
    fun collectionMenu() = collection("collection-menu", -1)

    @Test
    fun special() {
        pinDay()
        val base = started()
        val state = app.pokeplan.app.special.SpecialState(
            progress = mapOf("roam" to 6, "seal:care" to 30, "seal:heal" to 24, "wormhole" to 120, "past" to 2, "gift" to 3, "key:home" to 90),
            roamer = 243, roamerModule = "care", sightings = 1, keys = setOf(485),
            waiting = listOf(app.pokeplan.app.special.SpecialMeeting("special-1", app.pokeplan.core.special.SpecialWay.PAST, listOf(984, 985, 986))),
        )
        val changed = base.data.copy(player = base.data.player.copy(trainerPoints = 3_300), special = state)
        val store = GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), changed)), clock)
        val model = AppModel(store)
        render("special") {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.pokemon.CollectionScreen(model, 5) } }
        }
    }

    @Test
    fun meMenu() = me("me-menu", -1)

    private val fakeApps = listOf(
        "Calendar" to app.pokeplan.ui.launcher.AppCategory.PRODUCTIVITY, "Camera" to app.pokeplan.ui.launcher.AppCategory.OTHER, "Chess" to app.pokeplan.ui.launcher.AppCategory.GAMES,
        "Clock" to app.pokeplan.ui.launcher.AppCategory.OTHER, "Maps" to app.pokeplan.ui.launcher.AppCategory.TRAVEL, "Messages" to app.pokeplan.ui.launcher.AppCategory.SOCIAL,
        "Music" to app.pokeplan.ui.launcher.AppCategory.MEDIA, "News" to app.pokeplan.ui.launcher.AppCategory.NEWS, "Notes" to app.pokeplan.ui.launcher.AppCategory.PRODUCTIVITY,
        "Phone" to app.pokeplan.ui.launcher.AppCategory.OTHER, "Photos" to app.pokeplan.ui.launcher.AppCategory.MEDIA, "Settings" to app.pokeplan.ui.launcher.AppCategory.OTHER,
        "Tasks" to app.pokeplan.ui.launcher.AppCategory.PRODUCTIVITY, "Weather" to app.pokeplan.ui.launcher.AppCategory.OTHER,
    ).map { (name, c) -> app.pokeplan.ui.launcher.LauncherApp("pkg.$name", name, c) }

    private val fakeHost = object : app.pokeplan.ui.launcher.LauncherHost {
        override suspend fun icon(key: String) = null
        override fun open(key: String) {}
        override fun appInfo(key: String) {}
        override fun uninstall(key: String) {}
        override fun openBaseSettings() {}
        override fun openPokemon(id: String) {}
        override fun openApp(place: Place) {}
    }

    private fun panelShot(name: String, mode: app.pokeplan.ui.launcher.PanelMode, start: (app.pokeplan.ui.launcher.PanelState) -> app.pokeplan.ui.launcher.PanelStart = { app.pokeplan.ui.launcher.PanelStart() }, height: Int = 1700, fontScale: Float = 1f, apps: List<app.pokeplan.ui.launcher.LauncherApp> = fakeApps, pins: List<String> = listOf("pkg.Phone", "pkg.Maps", "pkg.Camera"), configure: (app.pokeplan.ui.launcher.PanelState) -> app.pokeplan.ui.launcher.PanelState = { it }, minBytes: Int = 8_000) {
        val store = started()
        listOf(1, 4, 7, 25, 133).forEach { store.grantPokemon(it, "test") }
        store.timerAdd("Tea", 180_000)?.let { store.timerStart(it.id) }
        val model = AppModel(store)
        val state = configure(app.pokeplan.ui.launcher.PanelState().addLayout(mode).let { s -> if (mode == app.pokeplan.ui.launcher.PanelMode.DAILY) app.pokeplan.ui.launcher.PanelState() else s })
        val prefs = pins.fold(app.pokeplan.ui.launcher.LauncherPrefs().withPanel(state)) { p, key -> p.pin(key) }
        val days = listOf("2026-10-31", "2026-11-01", "2026-11-02", "2026-11-03", "2026-11-04").mapIndexed { n, d -> app.pokeplan.ui.launcher.DayForecast(d, listOf(61, 3, 0, 71, 95)[n], 31.0 - n, 25.0) }
        val e = app.pokeplan.ui.launcher.WidgetEnv(
            model, apps, prefs, fakeHost, app.pokeplan.ui.launcher.Forecast("Tokyo, Japan", 18.4, 3, days, 0L), 2, app.pokeplan.ui.launcher.TodayState(model.store.today), app.pokeplan.ui.launcher.BuddyMood(), false, false, {}, {}, {}, {}, {}, {}, {}, {},
            battery = app.pokeplan.ui.launcher.BatteryStatus(76, false),
        )
        render(name, height = height, fontScale = fontScale, minBytes = minBytes) {
            PixelTheme {
                Box(Modifier.fillMaxSize().background(Pixel.Night)) {
                    app.pokeplan.ui.launcher.PanelLayer(e, androidx.compose.animation.core.Animatable(1f), {}, {}, {}, start(state))
                }
            }
        }
    }

    @Test
    fun launcherSidePanelOverTown() {
        val store = started()
        listOf(1, 4, 7, 25, 133, 150).forEach { store.grantPokemon(it, "test") }
        val model = AppModel(store)
        val prefs = app.pokeplan.ui.launcher.LauncherPrefs().pin("pkg.Phone").pin("pkg.Messages").pin("pkg.Camera")
        render("launcher-panel-town", height = 1170) { app.pokeplan.ui.launcher.LauncherScreen(model, fakeApps, prefs, {}, isDefault = true, phone = fakeHost) }
        // The handle opens it with a tap too.
        render("launcher-panel-town-tap", height = 1170, interact = { scene ->
            fun frames(n: Int) = repeat(n) { scene.render(frameNanos).close(); frameNanos += 20_000_000; Thread.sleep(10) }
            val at = androidx.compose.ui.geometry.Offset(12f, 585f)
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, at); frames(2)
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, at); frames(60)
        }) { app.pokeplan.ui.launcher.LauncherScreen(model, fakeApps, prefs, {}, isDefault = true, phone = fakeHost) }
        // Half-way through the drag.
        render("launcher-panel-town-half", height = 1170, interact = { scene ->
            fun frames(n: Int) = repeat(n) { scene.render(frameNanos).close(); frameNanos += 20_000_000; Thread.sleep(10) }
            val to = androidx.compose.ui.input.pointer.PointerType.Touch
            var x = 8f
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, androidx.compose.ui.geometry.Offset(x, 600f), type = to); frames(2)
            repeat(8) { x += 25f; scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Move, androidx.compose.ui.geometry.Offset(x, 600f), type = to); frames(2) }
        }) { app.pokeplan.ui.launcher.LauncherScreen(model, fakeApps, prefs, {}, isDefault = true, phone = fakeHost) }
        // A drag in from the left edge opens the panel over the town; the page behind is dimmed and does not move.
        render("launcher-panel-town-open", height = 1170, interact = { scene ->
            fun frames(n: Int) = repeat(n) { scene.render(frameNanos).close(); frameNanos += 20_000_000; Thread.sleep(10) }
            val touch = androidx.compose.ui.input.pointer.PointerType.Touch
            var ms = 1_000_000L
            fun send(kind: androidx.compose.ui.input.pointer.PointerEventType, x: Float) { scene.sendPointerEvent(kind, androidx.compose.ui.geometry.Offset(x, 600f), timeMillis = ms, type = touch) }
            send(androidx.compose.ui.input.pointer.PointerEventType.Press, 8f); frames(2); ms += 16
            var x = 8f
            while (x < 420f) { x += 30f; ms += 16; send(androidx.compose.ui.input.pointer.PointerEventType.Move, x); frames(1) }
            ms += 16; send(androidx.compose.ui.input.pointer.PointerEventType.Release, x); frames(60)
        }) { app.pokeplan.ui.launcher.LauncherScreen(model, fakeApps, prefs, {}, isDefault = true, phone = fakeHost) }
    }

    @Test
    fun launcherSidePanel() {
        val p = app.pokeplan.ui.launcher.PanelMode.entries
        panelShot("launcher-panel-daily", app.pokeplan.ui.launcher.PanelMode.DAILY)
        panelShot("launcher-panel-travel", app.pokeplan.ui.launcher.PanelMode.TRAVEL)
        panelShot("launcher-panel-work", app.pokeplan.ui.launcher.PanelMode.WORK)
        panelShot("launcher-panel-study", app.pokeplan.ui.launcher.PanelMode.STUDY)
        panelShot("launcher-panel-gaming", app.pokeplan.ui.launcher.PanelMode.GAMING)
        val withTrip = { st: app.pokeplan.ui.launcher.PanelState ->
            val trip = st.active.components.first { it.kind == app.pokeplan.ui.launcher.PanelKind.TRIP }
            st.setArg(st.active.id, trip.id, app.pokeplan.ui.launcher.PanelTrip("Beijing, China", "2026-12-01", "2026-12-14", "CNY", "Asia/Shanghai", "Chinese").encode())
        }
        panelShot("launcher-panel-trip", app.pokeplan.ui.launcher.PanelMode.TRAVEL, configure = withTrip)
        panelShot("launcher-panel-trip-edit", app.pokeplan.ui.launcher.PanelMode.TRAVEL, { st -> app.pokeplan.ui.launcher.PanelStart(editing = true, configId = st.active.components.first { it.kind == app.pokeplan.ui.launcher.PanelKind.TRIP }.id) }, height = 2400, configure = withTrip)
        panelShot("launcher-panel-list", app.pokeplan.ui.launcher.PanelMode.DAILY, { app.pokeplan.ui.launcher.PanelStart(editing = true) })
        panelShot("launcher-panel-edit", app.pokeplan.ui.launcher.PanelMode.TRAVEL, { app.pokeplan.ui.launcher.PanelStart(editing = true, configId = "c1") })
        panelShot("launcher-panel-layouts", app.pokeplan.ui.launcher.PanelMode.WORK, { app.pokeplan.ui.launcher.PanelStart(editing = true, layouts = true) }, height = 2300)
        panelShot("launcher-panel-work-compact", app.pokeplan.ui.launcher.PanelMode.WORK, configure = { it.setDensity(it.activeId, app.pokeplan.ui.launcher.PanelDensity.COMPACT) })
        panelShot("launcher-panel-add", app.pokeplan.ui.launcher.PanelMode.GAMING, { app.pokeplan.ui.launcher.PanelStart(editing = true, adding = true) }, height = 3600)
        check(p.isNotEmpty())
        panelShot("launcher-panel-empty", app.pokeplan.ui.launcher.PanelMode.DAILY, height = 1170, configure = { it.blankLayout("My panel") }, minBytes = 1_000)
        val long = fakeApps.map { it.copy(label = it.label + " Professional Edition") }
        panelShot("launcher-panel-full", app.pokeplan.ui.launcher.PanelMode.DAILY, height = 2000, apps = long, pins = long.map { it.key })
        val named = long + app.pokeplan.ui.launcher.LauncherApp("pkg.wechat", "\u5fae\u4fe1", app.pokeplan.ui.launcher.AppCategory.SOCIAL) +
            app.pokeplan.ui.launcher.LauncherApp("pkg.alipay", "\u652f\u4ed8\u5b9d Alipay", app.pokeplan.ui.launcher.AppCategory.OTHER)
        val filled = { st: app.pokeplan.ui.launcher.PanelState ->
            val part = st.active.components.first { it.kind == app.pokeplan.ui.launcher.PanelKind.APPS }
            (listOf("pkg.wechat", "pkg.alipay") + fakeApps.take(10).map { it.key }).fold(st) { acc, key -> acc.toggleApp(acc.active.id, part.id, key) }
        }
        panelShot("launcher-panel-apps", app.pokeplan.ui.launcher.PanelMode.DAILY, height = 2000, apps = named, configure = filled)
        panelShot("launcher-panel-apps-pick", app.pokeplan.ui.launcher.PanelMode.DAILY, { st -> app.pokeplan.ui.launcher.PanelStart(editing = true, configId = st.active.components.first { it.kind == app.pokeplan.ui.launcher.PanelKind.APPS }.id) }, height = 1700, apps = named, configure = filled)
        panelShot("launcher-panel-apps-edit", app.pokeplan.ui.launcher.PanelMode.DAILY, { app.pokeplan.ui.launcher.PanelStart(editing = true) }, height = 1170, apps = named, configure = filled)
        panelShot("launcher-panel-search", app.pokeplan.ui.launcher.PanelMode.DAILY, { app.pokeplan.ui.launcher.PanelStart(query = "\u4fe1") }, height = 1170, apps = named, minBytes = 1_000)
    }

    @Test
    fun launcherSettingsAndEmoji() {
        val model = AppModel(started())
        render("launcher-settings") { PixelTheme { app.pokeplan.ui.launcher.LauncherSettings(model, app.pokeplan.ui.launcher.LauncherPrefs(), {}, false, 2, 2, fakeHost, {}, {}, {}, {}, {}) } }
        render("launcher-settings-floor") { PixelTheme { app.pokeplan.ui.launcher.LauncherSettings(model, app.pokeplan.ui.launcher.LauncherPrefs(scene = "crystal-cave"), {}, false, 2, 2, fakeHost, {}, {}, {}, {}, {}) } }
        render("launcher-emoji", height = 700) {
            PixelTheme {
                Box(Modifier.fillMaxSize().background(Pixel.Night).padding(16.dp)) {
                    androidx.compose.foundation.layout.Column {
                        app.pokeplan.ui.theme.PmdText("\uD83C\uDFE0Home", 2)
                        app.pokeplan.ui.theme.PmdText("\uD83D\uDCBB WFH", 2)
                        app.pokeplan.ui.theme.PmdText("Run \uD83C\uDFC3 today \u2764\uFE0F", 2)
                    }
                }
            }
        }
    }

    @Test
    fun launcherHome() {
        val store = started()
        listOf(1, 4, 7, 39, 52, 54, 94, 133, 143, 150, 151, 25, 175, 183).forEach { store.grantPokemon(it, "test") }
        val model = AppModel(store)
        val prefs = app.pokeplan.ui.launcher.LauncherPrefs().pin("pkg.Phone").pin("pkg.Messages").pin("pkg.Camera")
        render("launcher-home") { app.pokeplan.ui.launcher.LauncherScreen(model, fakeApps, prefs, {}, isDefault = false, phone = fakeHost) }
        val old = app.pokeplan.ui.launcher.LauncherPrefs.decode("").pin("pkg.Phone").pin("pkg.Messages").pin("pkg.Camera")
        render("launcher-old-framed", height = 1170) { app.pokeplan.ui.launcher.LauncherScreen(model, fakeApps, old, {}, isDefault = true, phone = fakeHost) }
        render("launcher-old-plain", height = 1170) { app.pokeplan.ui.launcher.LauncherScreen(model, fakeApps, old.copy(framed = false), {}, isDefault = true, phone = fakeHost) }
    }

    @Test
    fun launcherNight() {
        val store = started()
        listOf(1, 4, 7, 39, 52, 54, 94, 133, 143, 150, 151, 25, 175, 183).forEach { store.grantPokemon(it, "test") }
        val zone = java.util.TimeZone.getDefault()
        val cal = java.util.Calendar.getInstance(zone).apply { set(java.util.Calendar.HOUR_OF_DAY, 20); set(java.util.Calendar.MINUTE, 39) }
        clock.millis = cal.timeInMillis
        val model = AppModel(store)
        val prefs = app.pokeplan.ui.launcher.LauncherPrefs(scene = "dark-hill").pin("pkg.Phone").pin("pkg.Messages").pin("pkg.Camera")
        render("launcher-night", height = 1170) { app.pokeplan.ui.launcher.LauncherScreen(model, fakeApps, prefs, {}, isDefault = false, phone = fakeHost) }
    }

    @Test
    fun launcherFloor() {
        val store = started()
        listOf(1, 4, 7, 39, 52, 54, 94, 133, 143, 150, 151, 25, 175, 183).forEach { store.grantPokemon(it, "test") }
        val model = AppModel(store)
        val prefs = app.pokeplan.ui.launcher.LauncherPrefs().pin("pkg.Phone").pin("pkg.Messages").pin("pkg.Camera")
        render("launcher-floor", height = 1170) { app.pokeplan.ui.launcher.LauncherScreen(model, fakeApps, prefs.copy(scene = "crystal-cave"), {}, isDefault = true, phone = fakeHost) }
        render("launcher-floor-new", height = 1170) { app.pokeplan.ui.launcher.LauncherScreen(model, fakeApps, prefs.copy(scene = "ex-090").withNewLayout(store.today.toEpochDays().toLong()), {}, isDefault = true, phone = fakeHost) }
        render("launcher-floor-rescue", height = 1170) { app.pokeplan.ui.launcher.LauncherScreen(model, fakeApps, prefs.copy(scene = "rr-14"), {}, isDefault = true, phone = fakeHost) }
    }

    @Test
    fun launcherGrid() {
        val store = started()
        listOf(1, 4, 7, 39, 52, 54, 94, 133, 143, 150, 151, 25, 175, 183).forEach { store.grantPokemon(it, "test") }
        val model = AppModel(store)
        val prefs = app.pokeplan.ui.launcher.LauncherPrefs().pin("pkg.Phone").pin("pkg.Messages").pin("pkg.Camera")
        render("launcher-grid", height = 1170) { app.pokeplan.ui.launcher.LauncherScreen(model, fakeApps, prefs, {}, isDefault = true, phone = fakeHost) }
    }

    @Test
    fun launcherComingUp() {
        val store = started()
        val model = AppModel(store)
        val ana = model.link.addPerson("Ana Reyes").record!!
        val ben = model.link.addPerson("Ben Santos").record!!
        model.link.setBirthday(ana.id, store.today.plus(DatePeriod(days = 0)).month.ordinal + 1, store.today.day, 1994)
        store.today.plus(DatePeriod(days = 5)).let { model.link.addDate(app.pokeplan.link.DateKind.ANNIVERSARY, "Anniversary", it.month.ordinal + 1, it.day, personId = ben.id) }
        fun shot(name: String) {
            val env = app.pokeplan.ui.launcher.WidgetEnv(
                model, fakeApps, app.pokeplan.ui.launcher.LauncherPrefs(), fakeHost, null, 3, app.pokeplan.ui.launcher.TodayState(store.today), app.pokeplan.ui.launcher.BuddyMood(), false, false,
                {}, {}, {}, {}, {}, {}, {}, {},
            )
            val scene = ImageComposeScene(width = 540, height = 330, density = Density(1.5f, 1f)) {
                PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Night).padding(12.dp)) { app.pokeplan.ui.launcher.WidgetBody(app.pokeplan.ui.launcher.WidgetSlot(app.pokeplan.ui.launcher.WidgetArea.TODAY, app.pokeplan.ui.launcher.WidgetKind.DATES), env) } }
            }
            repeat(30) { scene.render(it * 50_000_000L).close(); Thread.sleep(20) }
            File("build/screenshots/$name.png").apply { parentFile.mkdirs() }.writeBytes(scene.render(2_000_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes)
            scene.close()
        }
        shot("launcher-coming-up")
        store.changeSettings { it.copy(lockedModules = it.lockedModules + "LINK") }
        shot("launcher-coming-up-locked")
    }

    @Test
    fun launcherGridSizes() {
        val store = started()
        listOf(1, 4, 7, 39, 52).forEach { store.grantPokemon(it, "test") }
        store.addTask("Write the report", Rank.B, planned = store.today)
        val model = AppModel(store)
        val kinds = listOf(app.pokeplan.ui.launcher.WidgetKind.CLOCK, app.pokeplan.ui.launcher.WidgetKind.BUDDY, app.pokeplan.ui.launcher.WidgetKind.NAV, app.pokeplan.ui.launcher.WidgetKind.PINNED, app.pokeplan.ui.launcher.WidgetKind.ACTIONS, app.pokeplan.ui.launcher.WidgetKind.CALENDAR, app.pokeplan.ui.launcher.WidgetKind.AGENDA, app.pokeplan.ui.launcher.WidgetKind.FORECAST)
        for ((name, wide, tall) in listOf(Triple("min", false, false), Triple("half", true, false))) {
            var row = 0
            val grid = kinds.flatMap { k ->
                val l = k.limits()
                val w = if (wide) l.minW.coerceAtLeast(2) else l.minW
                val h = l.minH
                listOf(app.pokeplan.ui.launcher.GridWidget(app.pokeplan.ui.launcher.WidgetPage.HOME, k, "", 0, row, w, h)).also { row += h }
            }
            val prefs = app.pokeplan.ui.launcher.LauncherPrefs().pin("pkg.Phone").pin("pkg.Messages").pin("pkg.Camera").pin("pkg.Maps").withGrid(grid)
            val env = app.pokeplan.ui.launcher.WidgetEnv(model, fakeApps, prefs, fakeHost, null, 3, app.pokeplan.ui.launcher.TodayState(store.today), app.pokeplan.ui.launcher.BuddyMood(), false, false, {}, {}, {}, {}, {}, {}, {}, {})
            render("grid-sizes-$name", height = 1500) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Night)) { app.pokeplan.ui.launcher.GridHomePage(env, null) } } }
        }
    }

    @Test
    fun launcherGridSizeMatrix() {
        val store = started()
        listOf(1, 4, 7, 39, 52).forEach { store.grantPokemon(it, "test") }
        store.addTask("Write the report", Rank.B, planned = store.today)
        val model = AppModel(store)
        val kinds = listOf(
            app.pokeplan.ui.launcher.WidgetKind.CLOCK, app.pokeplan.ui.launcher.WidgetKind.STATUS, app.pokeplan.ui.launcher.WidgetKind.BUDDY,
            app.pokeplan.ui.launcher.WidgetKind.NAV, app.pokeplan.ui.launcher.WidgetKind.PINNED, app.pokeplan.ui.launcher.WidgetKind.OFTEN,
            app.pokeplan.ui.launcher.WidgetKind.ACTIONS, app.pokeplan.ui.launcher.WidgetKind.CALENDAR, app.pokeplan.ui.launcher.WidgetKind.AGENDA,
            app.pokeplan.ui.launcher.WidgetKind.FORECAST,
        )
        val sizes = listOf(1 to 1, 1 to 2, 2 to 1, 2 to 2, 4 to 2, 2 to 3, 4 to 3, 4 to 4, 4 to 6, 4 to 8, 4 to 10)
        for (k in kinds) for ((w, h) in sizes) {
            val l = k.limits()
            if (w !in l.minW..l.maxW || h !in l.minH..l.maxH) continue
            val grid = listOf(app.pokeplan.ui.launcher.GridWidget(app.pokeplan.ui.launcher.WidgetPage.HOME, k, "", 0, 0, w, h))
            val prefs = app.pokeplan.ui.launcher.LauncherPrefs().pin("pkg.Phone").pin("pkg.Messages").pin("pkg.Camera").pin("pkg.Maps").withGrid(grid)
            val env = app.pokeplan.ui.launcher.WidgetEnv(model, fakeApps, prefs, fakeHost, null, 3, app.pokeplan.ui.launcher.TodayState(store.today), app.pokeplan.ui.launcher.BuddyMood(), false, false, {}, {}, {}, {}, {}, {}, {}, {})
            val rows = app.pokeplan.ui.launcher.WidgetGrid.ROW_DP * h + 16
            render("gridsize-${k.name.lowercase()}-${w}x$h", frames = 8, height = (rows * 1.5f).toInt(), minBytes = 500) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Night)) { app.pokeplan.ui.launcher.GridHomePage(env, null) } } }
        }
    }

    @Test
    fun launcherAgendaLightDay() {
        val store = started()
        store.addTask("Write the report", Rank.B, planned = store.today)
        store.addTask("Water the plants", Rank.C, planned = store.today.plus(kotlinx.datetime.DatePeriod(days = 1)))
        store.addTask("Call the bank", Rank.C, planned = store.today.plus(kotlinx.datetime.DatePeriod(days = 1)))
        val model = AppModel(store)
        val grid = listOf(app.pokeplan.ui.launcher.GridWidget(app.pokeplan.ui.launcher.WidgetPage.HOME, app.pokeplan.ui.launcher.WidgetKind.AGENDA, "", 0, 0, 4, 8))
        val prefs = app.pokeplan.ui.launcher.LauncherPrefs().withGrid(grid)
        val env = app.pokeplan.ui.launcher.WidgetEnv(model, fakeApps, prefs, fakeHost, null, 3, app.pokeplan.ui.launcher.TodayState(store.today), app.pokeplan.ui.launcher.BuddyMood(), false, false, {}, {}, {}, {}, {}, {}, {}, {})
        render("launcher-agenda-light-day", frames = 8, height = ((app.pokeplan.ui.launcher.WidgetGrid.ROW_DP * 8 + 16) * 1.5f).toInt(), minBytes = 500) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Night)) { app.pokeplan.ui.launcher.GridHomePage(env, null) } } }
    }

    @Test
    fun launcherGridEditBar() {
        val store = started()
        val model = AppModel(store)
        val prefs = app.pokeplan.ui.launcher.LauncherPrefs().withPages(3)
        for ((name, scale, shown) in listOf(Triple("launcher-edit-bar", 1f, app.pokeplan.ui.launcher.WidgetPage.PAGE3), Triple("launcher-edit-bar-xl", 1.3f, app.pokeplan.ui.launcher.WidgetPage.PAGE3), Triple("launcher-edit-bar-home", 1f, app.pokeplan.ui.launcher.WidgetPage.HOME), Triple("launcher-edit-bar-home-xl", 1.3f, app.pokeplan.ui.launcher.WidgetPage.HOME))) {
            val env = app.pokeplan.ui.launcher.WidgetEnv(model, fakeApps, prefs, fakeHost, null, 3, app.pokeplan.ui.launcher.TodayState(store.today), app.pokeplan.ui.launcher.BuddyMood(), false, true, {}, {}, {}, {}, {}, {}, {}, {}, pages = 3)
            render(name, height = 900, fontScale = scale) {
                PixelTheme {
                    Box(Modifier.fillMaxSize().background(Pixel.Night), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
                        app.pokeplan.ui.launcher.GridHomePage(env, null)
                        app.pokeplan.ui.launcher.GridEditBar(env, shown)
                    }
                }
            }
        }
    }

    @Test
    fun launcherDrawer() {
        val long = mapOf(app.pokeplan.ui.launcher.SuiteApp.CURRENCY to "PokéLife Currency Converter")
        val suiteApps = app.pokeplan.ui.launcher.SuiteApp.entries.map { suite ->
            app.pokeplan.ui.launcher.LauncherApp("suite.${suite.name}", long[suite] ?: "PokéLife ${suite.label}", app.pokeplan.ui.launcher.AppCategory.PRODUCTIVITY, suite = suite)
        }
        val apps = fakeApps + suiteApps + app.pokeplan.ui.launcher.LauncherApp("other.planner", "Trip Planner")
        val alphabet = ('A'..'Z').flatMap { c -> listOf("$c first", "$c second").map { app.pokeplan.ui.launcher.LauncherApp("az.$it", it) } }
        val art = listOf("town-map", "zoom-lens", "star-piece", "timer-ball", "oaks-letter", "gb-sounds", "member-card", "journal", "scope-lens", "explorer-kit", "sun-stone")
        val artwork = (apps + alphabet).mapIndexed { i, app -> app.key to art[i % art.size] }.toMap()
        val drawerHost = object : app.pokeplan.ui.launcher.LauncherHost by fakeHost {
            override suspend fun icon(key: String): androidx.compose.ui.graphics.ImageBitmap? {
                val item = artwork[key]?.let { decodeAsset(itemPath(it)) } ?: return null
                val tile = androidx.compose.ui.graphics.ImageBitmap(96, 96)
                val face = listOf(0xFF614F8D, 0xFFA14F55, 0xFF315C84, 0xFF386D5C, 0xFFB07A2E, 0xFFE8E4DA)[(artwork.keys.indexOf(key) + 2) % 6]
                val paint = androidx.compose.ui.graphics.Paint().apply { color = androidx.compose.ui.graphics.Color(face) }
                androidx.compose.ui.graphics.Canvas(tile).apply {
                    drawRect(0f, 0f, 96f, 96f, paint)
                    drawImageRect(
                        item, dstOffset = androidx.compose.ui.unit.IntOffset(18, 18), dstSize = androidx.compose.ui.unit.IntSize(60, 60),
                        paint = androidx.compose.ui.graphics.Paint().apply { filterQuality = androidx.compose.ui.graphics.FilterQuality.None },
                    )
                }
                return tile
            }
        }
        val prefs = app.pokeplan.ui.launcher.LauncherPrefs().recordLaunch("pkg.Settings").recordLaunch("pkg.Messages").recordLaunch("pkg.Maps")
        val grid = prefs.copy(drawer = prefs.drawer.copy(view = app.pokeplan.ui.launcher.DrawerView.GRID))
        val model = AppModel(started())
        listOf(true, false).forEach { dark ->
            val palette = if (dark) "dark" else "light"
            fun shot(
                name: String, start: app.pokeplan.ui.launcher.LauncherPrefs = prefs, scale: Float = 1f, width: Int = 720, hidden: Boolean = false, list: List<app.pokeplan.ui.launcher.LauncherApp> = apps,
                verify: (ImageComposeScene) -> Unit = {}, interact: (ImageComposeScene) -> Unit = {},
            ) = render("drawer-$name-$palette", width = width, height = 1560, density = 2f, fontScale = scale, interact = interact, verify = verify) {
                PixelTheme(dark) {
                    var current by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(start) }
                    app.pokeplan.ui.launcher.AppListPage(list, current, drawerHost, {}, {}, onDrawerPrefs = { current = current.copy(drawer = it) }, startHidden = hidden)
                }
            }
            shot("list")
            shot("apps", prefs.copy(drawer = prefs.drawer.copy(showSuite = false, showRecents = false)))
            shot("wave", prefs.copy(drawer = prefs.drawer.copy(showSuite = false, showRecents = false)), verify = { scene ->
                val labels = scene.nodes().flatMap { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty() }
                assertTrue("N" in labels && "Music" !in labels, "$labels")
            }, interact = touchLetter(2.5f / 7f))
            shot("alphabet", list = apps + alphabet)
            shot("alphabet-wave", prefs.copy(drawer = prefs.drawer.copy(showSuite = false, showRecents = false)), list = apps + alphabet, verify = { scene ->
                val labels = scene.nodes().flatMap { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty() }
                assertTrue("K first" in labels && "J second" !in labels, "$labels")
            }, interact = touchLetter(10.5f / 26f))
            shot("scrolled", verify = { scene ->
                val labels = scene.nodes().flatMap { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty() }
                assertTrue("N" in labels && "News" in labels && "Music" !in labels, "$labels")
            }) { scene ->
                val actions = androidx.compose.ui.semantics.SemanticsActions.CustomActions
                scene.nodes().flatMap { it.config.getOrNull(actions).orEmpty() }.first { it.label == "Jump to N" }.action()
            }
            shot("grid", interact = pressing("Show as a grid"))
            shot("grid-large-text", grid.copy(drawer = grid.drawer.copy(showSuite = false, showRecents = false)), scale = 1.3f)
            shot("grid-alphabet", grid.copy(drawer = grid.drawer.copy(showSuite = false, showRecents = false)), list = apps + alphabet)
            shot("grid-alphabet-wave", grid.copy(drawer = grid.drawer.copy(showSuite = false, showRecents = false)), list = apps + alphabet, verify = { scene ->
                val labels = scene.nodes().flatMap { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty() }
                assertTrue("K" in labels && "K first" in labels && "J second" !in labels, "$labels")
            }, interact = touchLetter(10.5f / 26f))
            shot("collapsed", interact = pressing("PokéLife Suite"))
            shot("no-suite", prefs.copy(drawer = prefs.drawer.copy(suiteOff = app.pokeplan.ui.launcher.SuiteApp.entries.toSet())))
            shot("hidden", prefs.hide("pkg.Chess"), hidden = true)
            shot("tablet", grid, width = 1600)
            shot("search", grid, verify = { scene ->
                val labels = scene.nodes().flatMap { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty() }
                assertTrue("Plan" in labels && "Trip Planner" in labels)
                assertTrue(labels.none { it in listOf("PokéLife Suite", "Recently used", "Category filters", "Installed apps") })
            }) { scene -> type(scene, "plan") }
            shot("no-match") { scene -> type(scene, "zzzz") }
            render("drawer-settings-$palette", width = 720, height = 1560, density = 2f) {
                PixelTheme(dark) {
                    app.pokeplan.ui.launcher.LauncherSettings(
                        model, prefs.hide("suite.CALCULATOR"), {}, true, 1, 2, fakeHost, {}, {}, {}, {}, {}, start = app.pokeplan.ui.launcher.SettingsPage.APPS, apps = apps,
                    )
                }
            }
        }
    }

    private fun touchLetter(at: Float): (ImageComposeScene) -> Unit = { scene ->
        val index = scene.nodes().first { "Alphabetical fast scroll" in it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty() }.boundsInRoot
        scene.sendPointerEvent(
            androidx.compose.ui.input.pointer.PointerEventType.Press,
            androidx.compose.ui.geometry.Offset(index.center.x, index.top + index.height * at), type = androidx.compose.ui.input.pointer.PointerType.Touch,
        )
    }

    private fun type(scene: ImageComposeScene, text: String) {
        val setText = androidx.compose.ui.semantics.SemanticsActions.SetText
        scene.nodes().first { setText in it.config }.config[setText].action!!.invoke(androidx.compose.ui.text.AnnotatedString(text))
    }

    @Test
    fun launcherList() {
        val many = fakeApps + ('D'..'L').flatMap { c -> listOf(1, 2).map { app.pokeplan.ui.launcher.LauncherApp("pkg.$c$it", "$c app $it") } }
        render("launcher-list") {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.launcher.AppListPage(many, app.pokeplan.ui.launcher.LauncherPrefs(), fakeHost, {}, {}) } }
        }
        for (town in listOf("lush-prairie", "drenched-bluff", "dark-hill")) {
            val store = started()
            listOf(1, 4, 7, 39, 52, 54, 94, 133, 143, 150, 151, 25, 175, 183).forEach { store.grantPokemon(it, "test") }
            val prefs = app.pokeplan.ui.launcher.LauncherPrefs().withScene(town).pin("pkg.Phone").pin("pkg.Messages")
            render("launcher-town-$town") { app.pokeplan.ui.launcher.LauncherScreen(AppModel(store), fakeApps, prefs, {}, isDefault = true, phone = fakeHost) }
        }
        val planned = started()
        planned.addTask("Write the report", Rank.B, planned = planned.today, estimateMinutes = 45)
        planned.addTask("Reply to mail", Rank.E, planned = planned.today)
        planned.addEvent("Gym", planned.today, kotlinx.datetime.LocalTime(18, 30))
        app.pokeplan.ui.launcher.Weather.entries.filter { it != app.pokeplan.ui.launcher.Weather.CLEAR && it != app.pokeplan.ui.launcher.Weather.LIVE }.forEach { weather ->
            val sky = started().also { st -> listOf(1, 4, 25, 133, 150).forEach { st.grantPokemon(it, "test") } }
            render("launcher-weather-${weather.name.lowercase()}") {
                app.pokeplan.ui.launcher.LauncherScreen(AppModel(sky), fakeApps, app.pokeplan.ui.launcher.LauncherPrefs().copy(weather = weather), {}, isDefault = true, phone = fakeHost)
            }
        }
        val phone = started().also { st -> listOf(1, 4, 25, 133, 150).forEach { st.grantPokemon(it, "test") } }
        render("launcher-phone", width = 923, height = 1990, density = 2.625f) {
            app.pokeplan.ui.launcher.LauncherScreen(AppModel(phone), fakeApps, app.pokeplan.ui.launcher.LauncherPrefs().pin("pkg.Phone").pin("pkg.Messages"), {}, isDefault = true, phone = fakeHost)
        }
        val days = listOf("2026-10-31", "2026-11-01", "2026-11-02", "2026-11-03", "2026-11-04").mapIndexed { n, d -> app.pokeplan.ui.launcher.DayForecast(d, listOf(61, 3, 0, 71, 95)[n], 31.0 - n, 25.0) }
        val shownAt = kotlinx.datetime.LocalDateTime(2026, 11, 1, 9, 0).toInstant(kotlinx.datetime.TimeZone.currentSystemDefault()).toEpochMilliseconds()
        val sample = app.pokeplan.ui.launcher.Forecast("Manila, Philippines", 29.6, 61, days, shownAt - 15 * 3_600_000L)
        render("launcher-forecast") { PixelTheme { app.pokeplan.ui.launcher.ForecastPage(sample, app.pokeplan.ui.launcher.LauncherPrefs(), 2, true, shownAt, {}, {}) } }
        render("launcher-widgets") { PixelTheme { app.pokeplan.ui.launcher.WidgetsPage(app.pokeplan.ui.launcher.LauncherPrefs(), {}, fakeHost, 2, {}) } }
        val moody = app.pokeplan.ui.launcher.BuddyMood().also { m -> m.meet(phone.data.player.pokemon.last(), app.pokeplan.ui.Emotion.SURPRISED, app.pokeplan.ui.Emotion.HAPPY) }
        val buddy = requireNotNull(phone.data.player.buddy)
        val visitor = requireNotNull(moody.visitor).pokemon
        render("launcher-buddy", timer = kotlinx.coroutines.test.StandardTestDispatcher(), verify = { rendered ->
            val portraits = rendered.nodes().flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
            assertTrue("${buddy.nickname}, level ${buddy.level}" in portraits && visitor.nickname in portraits, "Missing buddy or visitor: $portraits")
        }) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Night)) { androidx.compose.foundation.layout.Column(Modifier.padding(20.dp)) {
            app.pokeplan.ui.launcher.WidgetBody(app.pokeplan.ui.launcher.WidgetSlot(app.pokeplan.ui.launcher.WidgetArea.HOME_TOP, app.pokeplan.ui.launcher.WidgetKind.BUDDY), env(AppModel(phone)).let { e -> app.pokeplan.ui.launcher.WidgetEnv(e.model, e.apps, e.prefs, e.host, null, 2, e.today, moody, false, false, {}, {}, {}, {}, {}, {}, {}, {}) })
        } } } }
        render("launcher-towns") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.launcher.TownPicker("meadow", {}, {}) } } }
        render("launcher-pokemon-menu") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.launcher.PokemonMenu(started().data.player.buddy!!, false, 2, {}, {}, {}) } } }
        render("launcher-settings") { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.launcher.LauncherSettings(AppModel(started()), app.pokeplan.ui.launcher.LauncherPrefs().pin("pkg.Phone"), {}, false, 2, 2, fakeHost, {}, {}, {}, {}, {}) } } }
        render("launcher-sheet") {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.launcher.AppSheet(fakeApps[2], app.pokeplan.ui.launcher.LauncherPrefs(), {}, {}, fakeHost) } }
        }
    }

    @Test
    fun appWithTownBackground() {
        val store = started()
        store.changeSettings { it.copy(appBackground = "lush-prairie") }
        val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
        render("app-town-background") { App(storage, focusTab = true) }
    }

    @Test
    fun wideWindows() {
        val store = started()
        val storage = MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data))
        render("wide-home-medium", width = 900, height = 700, density = 1f) { App(storage, focusTab = true) }
        render("wide-home-expanded", width = 1280, height = 800, density = 1f) { App(storage, focusTab = true) }
    }

    @Test
    fun careRoutinesSkipped() = listOf(false, true).forEach { dark -> care("care-routines-skipped-${if (dark) "dark" else "light"}", app.pokeplan.ui.care.CareSection.ROUTINES, height = 1500, dark = dark, skipOne = true) }

    @Test
    fun careRoutinesYesterday() = listOf(false, true).forEach { dark ->
        care("care-routines-yesterday-${if (dark) "dark" else "light"}", app.pokeplan.ui.care.CareSection.ROUTINES, height = 1000, dark = dark, skipOne = true, interact = { scene ->
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, androidx.compose.ui.geometry.Offset(374f, 285f))
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, androidx.compose.ui.geometry.Offset(374f, 285f))
        })
    }

    @Test
    fun mintBillOpened() = listOf(false, true).forEach { dark ->
        mint("mint-bill-open-${if (dark) "dark" else "light"}", app.pokeplan.ui.mint.MintSection.PLANS, bills = true, height = 1400, dark = dark, interact = { scene ->
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, androidx.compose.ui.geometry.Offset(130f, 195f))
            scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, androidx.compose.ui.geometry.Offset(130f, 195f))
        })
    }

    @Test
    fun holdToConfirmKeys() = listOf(false, true).forEach { dark ->
        render("hold-key-${if (dark) "dark" else "light"}", height = 700, minBytes = 1_000, interact = { scene -> scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, androidx.compose.ui.geometry.Offset(270f, 200f)); scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, androidx.compose.ui.geometry.Offset(270f, 200f)) }) {
            PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.theme.TextBox {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    app.pokeplan.ui.theme.HoldToConfirm("Hold to erase this device", {})
                    androidx.compose.runtime.CompositionLocalProvider(app.pokeplan.ui.screens.LocalReduceMotion provides true) { app.pokeplan.ui.theme.HoldToConfirm("Hold to erase this device", {}) }
                }
            } } }
        }
    }

    private class FakeBackups(val off: OffPhoneState?) : BackupAccess {
        override val hasOffPhone get() = true
        override fun offPhone() = off
        override fun automatic() = emptyList<BackupEntry>()
        override fun lowStorage() = false
        override fun backupNow() = ""
        override fun restoreAutomatic(millis: Long) = ""
        override fun saveCopy(millis: Long?, passphrase: String, onDone: (String) -> Unit) {}
        override fun chooseFile(onChosen: (StagedBackup?, String?) -> Unit) {}
        override fun applyChosen(passphrase: String?, onDone: (String) -> Unit) {}
    }

    @Test
    fun oneHomeForSettings() {
        meStore("one-home-notifications", height = 3200) { model ->
            model.link.setReminders(true); model.mint.setBillReminders(true)
            app.pokeplan.ui.screens.MeScreen(model, 7)
        }
        meStore("one-home-link", height = 4200) { model ->
            model.module = app.pokeplan.ui.screens.Module.LINK; model.linkSection = app.pokeplan.ui.link.LinkSection.SETTINGS
            app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {}
        }
        meStore("one-home-heal", height = 2600) { model ->
            model.module = app.pokeplan.ui.screens.Module.HEAL; model.healSection = app.pokeplan.ui.heal.HealSection.SETTINGS
            app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {}
        }
        val model = AppModel(storeWithTeam(), files = app.pokeplan.app.platform.FileSaver { _, _ -> "Saved." })
        val scene = ImageComposeScene(width = 540, height = 1900, density = Density(1.5f, 1f)) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.MeScreen(model, 8) } } }
        var nanos = 0L
        fun settle() = repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(20) }
        fun words(n: androidx.compose.ui.semantics.SemanticsNode) = allNodes(n).flatMap { c ->
            c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().map { it.text } + c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty()
        }
        fun tap(text: String, last: Boolean = false) {
            val found = scene.semanticsOwners.flatMap { it.rootSemanticsNode.let(::allNodes) }
                .filter { n -> androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config && words(n).any { text in it } }
            check(found.isNotEmpty()) { "no '$text' among " + scene.semanticsOwners.flatMap { it.rootSemanticsNode.let(::allNodes) }.filter { androidx.compose.ui.semantics.SemanticsActions.OnClick in it.config }.map { words(it) } }
            (if (last) found.last() else found.first()).config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action?.invoke()
            settle()
        }
        settle(); tap("Export one module"); tap("Link"); tap("Erase data"); tap("Link", last = true)
        File("build/screenshots/one-home-data-link.png").writeBytes(scene.render(nanos).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        scene.close()
    }

    @Test
    fun backupsWithoutAModule() {
        for ((tag, left) in listOf("before" to emptyList<String>(), "built" to listOf("Link"))) {
            val model = AppModel(storeWithTeam(), backups = object : BackupAccess by FakeBackups(null) {
                override fun automatic() = listOf(BackupEntry(clock.nowMillis(), 1, left), BackupEntry(clock.nowMillis() - 86_400_000L, 1))
            })
            val scene = ImageComposeScene(width = 540, height = 700, density = Density(1.5f, 1f)) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.MeScreen(model, 8) } } }
            var nanos = 0L
            fun settle() = repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(20) }
            settle()
            scene.semanticsOwners.flatMap { it.rootSemanticsNode.let(::allNodes) }
                .first { n -> androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config && allNodes(n).any { c -> c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().any { "Go back to a backup" in it.text } } }
                .config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action?.invoke()
            settle()
            File("build/screenshots/backups-$tag.png").writeBytes(scene.render(nanos).encodeToData(EncodedImageFormat.PNG)!!.bytes)
            scene.close()
        }
    }

    private fun pressing(vararg labels: String): (ImageComposeScene) -> Unit = { scene ->
        labels.forEach { label ->
            val found = scene.semanticsOwners.flatMap { allNodes(it.rootSemanticsNode) }.filter { n ->
                androidx.compose.ui.semantics.SemanticsActions.OnClick in n.config && allNodes(n).any { c ->
                    val words = c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text).orEmpty().map { it.text } +
                        c.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription).orEmpty()
                    words.any { it == label || it.startsWith("$label,") || it.startsWith("$label ") }
                }
            }
            val node = requireNotNull(found.minByOrNull { allNodes(it).size }) { "No control says $label" }
            performUiAction(label) { node.config[androidx.compose.ui.semantics.SemanticsActions.OnClick].action!!.invoke() }
            repeat(20) { frameNanos += 50_000_000; scene.render(frameNanos).close(); Thread.sleep(15) }
        }
    }

    private fun allNodes(n: androidx.compose.ui.semantics.SemanticsNode): List<androidx.compose.ui.semantics.SemanticsNode> = listOf(n) + n.children.flatMap(::allNodes)

    @Test
    fun offPhoneBackupCard() = listOf(false, true).forEach { dark ->
        val now = clock.nowMillis()
        val day = 24 * 60 * 60 * 1000L
        val states = listOf(
            "not set up" to Pair<OffPhoneState?, Boolean>(null, false), "setup form" to Pair<OffPhoneState?, Boolean>(null, true),
            "healthy" to Pair<OffPhoneState?, Boolean>(OffPhoneState("Google Drive: PokeLife backups", now - day / 2, null), false),
            "old" to Pair<OffPhoneState?, Boolean>(OffPhoneState("Google Drive: PokeLife backups", now - 5 * day, null), false),
            "problem" to Pair<OffPhoneState?, Boolean>(OffPhoneState("Google Drive: PokeLife backups", now - 5 * day, "The folder is not available any more. Choose it again."), false),
        )
        render("offphone-card-${if (dark) "dark" else "light"}", height = 2600) {
            PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    states.forEach { (_, st) -> app.pokeplan.ui.theme.TextBox { Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) { app.pokeplan.ui.screens.OffPhoneSection(FakeBackups(st.first), now, {}, { _, _ -> }, startSetting = st.second) } } }
                }
            } }
        }
    }

    @Test
    fun recoveryChoiceScreen() = listOf(false, true).forEach { dark ->
        render("recovery-choice-${if (dark) "dark" else "light"}", height = 1000) {
            app.pokeplan.ui.screens.RecoveryChoice(clock.nowMillis() - 40L * 24 * 60 * 60 * 1000, {}, {}, darkTheme = dark)
        }
    }

    @Test
    fun accordion() = listOf(false, true).forEach { dark ->
        render("accordion-${if (dark) "dark" else "light"}", height = 400, minBytes = 2_000) {
            PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) {
                androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(app.pokeplan.ui.theme.Spacing.M)) {
                    app.pokeplan.ui.theme.TextBox { app.pokeplan.ui.theme.Accordion("Mint perks", summary = "2 perks") { androidx.compose.material3.Text("Ledger Research +10%") } }
                    app.pokeplan.ui.theme.TextBox { app.pokeplan.ui.theme.Accordion("Mint perks", startOpen = true) { androidx.compose.material3.Text("Ledger Research +10%") } }
                }
            } }
        }
    }
    /** An IOU is income someone owes back: still owed and received, with the longest name, both palettes. */
    @Test
    fun mintIou() {
        for (dark in listOf(false, true)) {
            mint("mint-iou" + if (dark) "-dark" else "", app.pokeplan.ui.mint.MintSection.ACTIVITY, height = 2900, dark = dark, settings = { m ->
                val wallet = m.mint.addAccount("Wallet", app.pokeplan.mint.AccountType.CASH, "PHP", 5_000_00).record!!
                m.mint.record(app.pokeplan.mint.TxType.EXPENSE, 1_200_00, wallet.id, payee = "Dinner", atMillis = m.store.nowMillis)
                m.mint.record(app.pokeplan.mint.TxType.INCOME, 900_00, wallet.id, payee = "Alexandria Montgomery-Santos", atMillis = m.store.nowMillis, status = app.pokeplan.mint.TxStatus.PENDING, iou = true)
                m.mint.record(app.pokeplan.mint.TxType.INCOME, 100_00, wallet.id, payee = "Ana", atMillis = m.store.nowMillis, iou = true)
            })
        }
    }

    @Test
    fun settingsBlockedAndLocks() {
        val phone = object : app.pokeplan.app.platform.PhoneState {
            override val screenOff = false
            override val inCall = false
            override val notificationsAllowed = false
            override val exactAlarms = false
        }
        val gate = object : app.pokeplan.app.platform.DeviceGate {
            override fun available() = true
            override fun authenticate(onResult: (Boolean) -> Unit) = onResult(true)
            override fun leftAt() = 0L
        }
        for (dark in listOf(false, true)) {
            val model = AppModel(storeWithTeam(), phone = phone, gate = gate)
            val suffix = if (dark) "-dark" else ""
            render("settings-notifications-blocked$suffix", height = 1300, width = 540, fontScale = 1.3f) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) { app.pokeplan.ui.screens.NotificationSettings(model) } } }
            }
            render("settings-privacy$suffix", height = 1300, width = 540, fontScale = 1.3f) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) { app.pokeplan.ui.screens.ModulesSettings(model) } } }
            }
        }
    }

    @Test
    fun linkPeopleGroups() {
        val prepare = { m: AppModel ->
            val club = m.link.addGroup("Climbing club").record!!
            m.linkData.people.filter { !it.isMe }.forEach { p -> m.link.setGroups(p.id, p.groupIds + club.id) }
        }
        link("link-people-groups", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1500, prepare = prepare)
        link("link-people-groups-xl", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 2400, fontScale = 1.3f, prepare = prepare)
    }

    @Test
    fun planCalendarShowsLinkAndPeopleInEvents() {
        val store = storeWithTeam()
        store.markRewardsSeen()
        val model = AppModel(store)
        val today = store.today
        val ana = model.link.addPerson("Ana Reyes").record!!
        val soon = today.plus(1, DateTimeUnit.DAY)
        model.link.addDate(app.pokeplan.link.DateKind.BIRTHDAY, "Birthday", soon.monthNumber, soon.dayOfMonth, 1994, personId = ana.id)
        model.link.addFollowUp("Send the choir photos", ana.id, today.plus(2, DateTimeUnit.DAY))
        val event = store.addAllDayEvent("Choir weekend", today.plus(2, DateTimeUnit.DAY))
        model.integrations.setPeople(event.id, listOf(ana.id))
        render("plan-link-week", height = 2000) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.PlanView(model, app.pokeplan.ui.screens.PlanSection.CALENDAR, {}, {}, {}, startWeek = true) } }
        }
        render("plan-event-new", height = 1500) {
            PixelTheme {
                Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                    app.pokeplan.ui.plan.NewEventPanel(app.pokeplan.ui.plan.Draft("Choir weekend", today, 9 * 60, 60, people = listOf(ana.id)), {}, {}, today = today, model = model)
                }
            }
        }
        render("plan-event-people", height = 1800) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.EventPanel(model, model.data.events.first { it.id == event.id }, {}) {} } }
        }
    }

    @Test
    fun planEventsViews() {
        val model = plannerDayModel()
        val store = model.store
        val today = store.today
        fun day(n: Int) = today.plus(n, DateTimeUnit.DAY)
        val colors = app.pokeplan.plan.TaskList.COLORS
        store.addAllDayEvent("Choir weekend", day(4), day(6), colors[5])
        store.addEvent("Gym with Robin", day(1), kotlinx.datetime.LocalTime(18, 0), 60, colors[2], app.pokeplan.plan.EventRepeat.WEEKLY)
        store.addEvent("Dentist check-up", day(12), kotlinx.datetime.LocalTime(10, 30), 45, colors[1])
        store.addTask("Pay the rent", Rank.B, due = kotlinx.datetime.LocalDateTime(day(3), kotlinx.datetime.LocalTime(17, 0)))
        store.addTask("Send the choir photos to everyone who came", Rank.C, planned = day(3))
        val views = app.pokeplan.ui.plan.EventsView.entries
        val shown = model.data.events.first { it.title == "Gym with Robin" }.occurrences(day(1), day(1)).single()
        listOf(Triple("light", false, 1f), Triple("dark", true, 1f), Triple("xl", false, 1.3f)).forEach { (mode, dark, scale) ->
            views.forEach { view ->
                render("events-${view.name.lowercase()}-$mode", height = 1200, fontScale = scale) {
                    PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.PLAN) { app.pokeplan.ui.plan.EventsScreen(model, emptySet(), {}, startView = view) } } }
                }
            }
            render("events-toplan-$mode", height = 1200, fontScale = scale, interact = { scene -> tapAt(scene, 270f, 1170f) }) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.PLAN) { app.pokeplan.ui.plan.EventsScreen(model, emptySet(), {}, startView = app.pokeplan.ui.plan.EventsView.DAY) } } }
            }
            render("events-form-new-$mode", height = 1200, fontScale = scale) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.PLAN) { app.pokeplan.ui.plan.NewEventPanel(app.pokeplan.ui.plan.Draft("Choir weekend", day(3), 9 * 60, 60, description = "Bring the new score."), {}, {}, today = today, model = model) } } }
            }
            render("events-form-time-$mode", height = 1600, fontScale = scale) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.PLAN) { app.pokeplan.ui.plan.NewEventPanel(app.pokeplan.ui.plan.Draft("", day(3), 9 * 60, 60), {}, {}, today = today, model = model, startOpen = "Time") } } }
            }
            render("events-form-edit-$mode", height = 1600, fontScale = scale) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.PLAN) { app.pokeplan.ui.plan.EventPanel(model, shown, {}) {} } } }
            }
        }
    }

    @Test
    fun linkEventRowsAndExport() {
        val store = storeWithTeam()
        store.markRewardsSeen()
        val model = AppModel(store)
        val today = store.today
        val ids = listOf("Ana Reyes", "Ben Cruz", "Cy Lim").map { model.link.addPerson(it).record!!.id }
        val lunch = store.addEvent("Lunch", today, kotlinx.datetime.LocalTime(12, 0), 90)
        val choir = store.addAllDayEvent("Choir weekend", today)
        model.integrations.setPeople(lunch.id, ids)
        model.integrations.setPeople(choir.id, ids.take(1))
        for ((name, dark, scale) in listOf(Triple("light", false, 1f), Triple("dark", true, 1f), Triple("xl", false, 1.3f))) {
            render("event-rows-day-$name", height = 2000, fontScale = scale) {
                PixelTheme(dark = dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.plan.PlanView(model, app.pokeplan.ui.screens.PlanSection.CALENDAR, {}, {}, {}) } }
            }
            render("ai-export-$name", height = 900, fontScale = scale) {
                PixelTheme(dark = dark) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(20.dp)) {
                        androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) { app.pokeplan.ui.plan.ExportForAi(model) {} }
                    }
                }
            }
        }
    }

    @Test
    fun addToPokeLifeChangesALinkToDo() = listOf(false, true).forEach { dark ->
        val model = AppModel(storeWithTeam())
        val ana = model.link.addPerson("Ana Reyes").record!!.id
        val photos = model.link.addFollowUp("Send the choir photos", ana, kotlinx.datetime.LocalDate(2026, 12, 20)).record!!.id
        val tent = model.link.addFollowUp("Return the tent", null, null).record!!.id
        val call = model.link.addFollowUp("Call Ella", null, null).record!!.id
        val file = """{"pokelife":1,"items":[
            {"op":"update","to":"link.followup","id":"$photos","was":{"day":"2026-12-20"},"fields":{"day":"2027-01-01"}},
            {"op":"update","to":"link.followup","id":"$tent","was":{},"fields":{"done":true}},
            {"op":"update","to":"link.followup","id":"$call","was":{"title":"Ring Ella"},"fields":{"title":"Call Ella soon"}}]}"""
        model.pendingShare = app.pokeplan.ui.PendingShare(file)
        render("share-link-todo-${if (dark) "dark" else "light"}", height = 1400) {
            PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.ShareScreen(model) } }
        }
    }

    @Test
    fun addToPokeLifeMoney() = listOf("light" to 1f, "dark" to 1f, "large" to 1.3f).forEach { (name, scale) ->
        val model = AppModel(started())
        fun account(label: String, type: app.pokeplan.mint.AccountType) = model.mint.data.accounts.firstOrNull { it.name == label } ?: model.mint.addAccount(label, type, "PHP", 500_000).record!!
        val bank = account("Bank", app.pokeplan.mint.AccountType.BANK)
        account("Pay later", app.pokeplan.mint.AccountType.PAY_LATER)
        val day = model.mint.today
        model.mint.record(app.pokeplan.mint.TxType.EXPENSE, 23_900, bank.id, payee = "Shopee")
        val file = """{"pokelife":1,"items":[
            {"op":"add","to":"mint.expense","fields":{"amount":239,"account":"Bank","payee":"Sports backpack","date":"$day"}},
            {"op":"add","to":"mint.expense","fields":{"amount":1470,"account":"Pay later","payee":"Coffee grinder","date":"$day","installments":3,"installmentFee":0.24}},
            {"op":"add","to":"mint.transfer","fields":{"amount":9291.19,"from":"Bank","to":"Pay later","date":"$day"}}]}"""
        model.pendingShare = app.pokeplan.ui.PendingShare(file)
        render("share-money-$name", height = 1400, fontScale = scale) {
            PixelTheme(name == "dark") { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.ShareScreen(model) } }
        }
    }

    private var tapClock = 10_000_000_000L

    private fun tapAt(scene: ImageComposeScene, x: Float, y: Float) {
        val at = androidx.compose.ui.geometry.Offset(x, y)
        scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Press, at)
        scene.sendPointerEvent(androidx.compose.ui.input.pointer.PointerEventType.Release, at)
        repeat(6) { tapClock += 50_000_000; scene.render(tapClock).close() }
    }

    @Test
    fun linkPeopleMyOrder() {
        val prepare = { m: AppModel -> m.link.addPerson("Cy Dela Cruz", organization = "Gym"); Unit }
        link("link-people-order", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1500, prepare = prepare, interact = { scene ->
            pullToSearch(scene)
            repeat(10) { tapClock += 50_000_000; scene.render(tapClock).close() }
            tapAt(scene, 85f, 342f)
            tapAt(scene, 85f, 342f)
        })
        link("link-people-order-xl", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 2400, fontScale = 1.3f, prepare = prepare, interact = { scene ->
            pullToSearch(scene)
            repeat(10) { tapClock += 50_000_000; scene.render(tapClock).close() }
            tapAt(scene, 85f, 342f)
            tapAt(scene, 85f, 342f)
        })
    }

    @Test
    fun linkPeopleGroupsManager() {
        link("link-people-groups-manager", app.pokeplan.ui.link.LinkSection.PEOPLE, height = 1800, interact = { scene -> tapAt(scene, 270f, 525f) })
    }

    /** A phone with a Google calendar (read-only here) and a second one chosen for the sync, holding a repeating invite. */
    private class EventCalendar : CalendarSource, app.pokeplan.integrations.CalendarWriter, CalendarWriteAccess {
        val rows = mutableMapOf<Long, app.pokeplan.integrations.ProviderRow>()
        override fun permitted() = true
        override fun requestPermission(done: (Boolean) -> Unit) = done(true)
        override fun calendars() = listOf(
            app.pokeplan.plan.DeviceCalendar(1, "Work", "sophia@example.com", google = true),
            app.pokeplan.plan.DeviceCalendar(4, "Family", "sophia@example.com", google = true),
        )
        override fun events(calendarIds: Set<Long>, from: kotlinx.datetime.LocalDate, to: kotlinx.datetime.LocalDate) = emptyList<app.pokeplan.plan.CalendarEvent>()
        override fun eventExists(calendarId: Long, providerId: Long) = rows.containsKey(providerId)
        override fun writePermitted() = true
        override fun requestWritePermission(done: (Boolean) -> Unit) = done(true)
        override fun writableCalendars() = listOf(app.pokeplan.integrations.TargetCalendar(4, "Family", "sophia@example.com"))
        override fun read(calendarId: Long, ids: Set<Long>): Map<Long, app.pokeplan.integrations.ProviderRow>? = rows.filterKeys { it in ids }
        override fun insert(calendarId: Long, event: app.pokeplan.integrations.ProviderEvent): Long? = null
        override fun update(id: Long, event: app.pokeplan.integrations.ProviderEvent) = true
        override fun delete(id: Long) = true
    }

    /** The P1 event surfaces: a PLAN event with its additions, a read-only Google event, an editable one, and kept notes. */
    @Test
    fun planEventDetails() {
        val store = started()
        val day = store.today.plus(2, DateTimeUnit.DAY)
        val phone = EventCalendar()
        val model = AppModel(store, calendars = phone)
        val choir = store.addEvent("Choir rehearsal", day, kotlinx.datetime.LocalTime(19, 0), 90)
        store.setEventDetails(choir.id, "Bring the new score and a pencil.", "Parish hall", 30)
        val task = store.addTask("Print the score", Rank.D, planned = day)
        model.integrations.setNotes(choir.id, "Ask about the concert dates.")
        model.integrations.addLine(choir.id, "Water bottle", "c1"); model.integrations.addLine(choir.id, "Folder", "c2"); model.integrations.tickLine(choir.id, "c1")
        model.integrations.linkTask(choir.id, task.id)
        val zone = kotlinx.datetime.TimeZone.currentSystemDefault()
        fun at(d: kotlinx.datetime.LocalDate, h: Int) = kotlinx.datetime.LocalDateTime(d, kotlinx.datetime.LocalTime(h, 0))
        val dentist = app.pokeplan.plan.CalendarEvent(
            "11@1", 1, "Dentist check-up with Dr. Okafor", at(day, 10), at(day, 11), location = "Maple Street Clinic", description = "Bring the insurance card.",
        )
        val sync = app.pokeplan.plan.CalendarEvent("77@${kotlinx.datetime.TimeZone.currentSystemDefault().let { z -> with(z) { at(day, 15).toInstant().toEpochMilliseconds() } }}", 4, "Team sync", at(day, 15), at(day, 16))
        phone.rows[77] = app.pokeplan.integrations.ProviderRow(
            77, false,
            app.pokeplan.integrations.ProviderEvent(
                "Team sync", false, kotlinx.datetime.TimeZone.currentSystemDefault().let { z -> with(z) { at(day, 15).toInstant().toEpochMilliseconds() } }, null, "PT1H", zone.id, "FREQ=WEEKLY;COUNT=8", null,
                description = "Agenda in the doc", location = "Room 4",
            ),
        )
        model.planSync!!.enable(app.pokeplan.integrations.TargetCalendar(4, "Family", "sophia@example.com"))
        model.integrations.setNotes(app.pokeplan.integrations.EventKeys.device(1, 5), "Booked the room for 8 people.", app.pokeplan.integrations.SourceSnapshot("Birthday dinner", day.toString(), "Work"))
        model.integrations.markUnavailable(setOf(app.pokeplan.integrations.EventKeys.device(1, 5)))
        listOf(false, true).forEach { dark ->
            val mode = if (dark) "dark" else "light"
            render("plan-event-panel-$mode", height = 2300) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.plan.EventPanel(model, store.data.events.first { it.id == choir.id }, {}) {} } }
            }
            render("plan-device-readonly-$mode", height = 1800) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.plan.DeviceEventPanel(model, dentist) {} } }
            }
            render("plan-device-editable-$mode", frames = 6, height = 2300) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { app.pokeplan.ui.plan.DeviceEventPanel(model, sync) {} } }
            }
            render("plan-kept-notes-$mode", height = 1500) {
                PixelTheme(dark) { Box(Modifier.fillMaxSize().background(Pixel.Paper).padding(16.dp)) { androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) { app.pokeplan.ui.plan.KeptNotesBox(model, startOpen = true) } } }
            }
        }
    }

    private class FakeCalendar : CalendarSource, app.pokeplan.integrations.CalendarWriter, CalendarWriteAccess {
        val rows = mutableMapOf<Long, app.pokeplan.integrations.ProviderRow>()
        override fun permitted() = true
        override fun requestPermission(done: (Boolean) -> Unit) = done(true)
        override fun calendars() = emptyList<app.pokeplan.plan.DeviceCalendar>()
        override fun events(calendarIds: Set<Long>, from: kotlinx.datetime.LocalDate, to: kotlinx.datetime.LocalDate) = emptyList<app.pokeplan.plan.CalendarEvent>()
        override fun writePermitted() = true
        override fun requestWritePermission(done: (Boolean) -> Unit) = done(true)
        override fun writableCalendars() = listOf(
            app.pokeplan.integrations.TargetCalendar(3, "PokéLife", "someone.with.a.long.address@gmail.com"),
            app.pokeplan.integrations.TargetCalendar(4, "Family", "someone.with.a.long.address@gmail.com"),
        )
        override fun read(calendarId: Long, ids: Set<Long>): Map<Long, app.pokeplan.integrations.ProviderRow>? = rows.filterKeys { it in ids }
        override fun insert(calendarId: Long, event: app.pokeplan.integrations.ProviderEvent): Long? = (50L + rows.size).also { rows[it] = app.pokeplan.integrations.ProviderRow(it, false, event) }
        override fun update(id: Long, event: app.pokeplan.integrations.ProviderEvent): Boolean = true
        override fun delete(id: Long): Boolean = rows.remove(id) != null
    }

    @Test
    fun calendarSyncCard() {
        fun shot(name: String, fontScale: Float, prepare: (AppModel) -> Unit = {}, interact: (ImageComposeScene) -> Unit = {}) {
            val store = storeWithTeam()
            val model = AppModel(store, calendars = FakeCalendar())
            store.addEvent("Choir", store.today.plus(2, DateTimeUnit.DAY), kotlinx.datetime.LocalTime(9, 0))
            prepare(model)
            render(name, fontScale = fontScale, height = 700, interact = interact) {
                PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { androidx.compose.foundation.layout.Column(Modifier.padding(20.dp)) { app.pokeplan.ui.integrations.CalendarSyncCard(model) } } }
            }
        }
        shot("calendar-sync-off", 1f)
        shot("calendar-sync-off-xl", 1.3f)
        val on = { m: AppModel -> m.planSync!!.enable(app.pokeplan.integrations.TargetCalendar(3, "PokéLife", "someone.with.a.long.address@gmail.com")); Unit }
        shot("calendar-sync-on", 1f, prepare = on)
        shot("calendar-sync-on-xl", 1.3f, prepare = on)
        shot("calendar-sync-turning-off", 1f, prepare = on, interact = { scene -> tapAt(scene, 258f, 228f) })
    }

    /** Does [times] real pieces of work in each module, so its method fills the way it does on the phone. */
    private fun GameStore.work(times: (app.pokeplan.core.life.LifeModule) -> Int) {
        app.pokeplan.core.life.LifeModule.entries.forEach { m ->
            repeat(times(m)) { n ->
                val at = this@ScreenshotTest.clock.millis
                when (m) {
                    app.pokeplan.core.life.LifeModule.PLAN -> addEvent("Trip $n", today.plus(3, DateTimeUnit.DAY), kotlinx.datetime.LocalTime(10, 0), 60)
                    app.pokeplan.core.life.LifeModule.CARE -> care(app.pokeplan.core.reward.CareEvent(app.pokeplan.core.reward.CareKind.ROUTINE, at))
                    app.pokeplan.core.life.LifeModule.HEAL -> heal(app.pokeplan.core.reward.HealEvent("h$n", app.pokeplan.core.reward.HealKind.ACTIVITY, at, "h$n"))
                    app.pokeplan.core.life.LifeModule.MINT -> mint(app.pokeplan.core.reward.MintEvent("m$n", app.pokeplan.core.reward.MintKind.LOGGED, at, "m$n"))
                    app.pokeplan.core.life.LifeModule.BASE -> base(app.pokeplan.core.reward.BaseEvent("b$n", app.pokeplan.core.reward.BaseKind.CHORE, at, "b$n"))
                    app.pokeplan.core.life.LifeModule.LINK -> link(app.pokeplan.core.reward.LinkEvent("l$n", app.pokeplan.core.reward.LinkMoment.MEMORY, at, "l$n"))
                }
            }
        }
    }

    private fun methodSheet(name: String, store: GameStore, dark: Boolean, fontScale: Float = 1f) {
        store.markRewardsSeen()
        val model = AppModel(store)
        render(name, height = 3300, fontScale = fontScale) {
            PixelTheme(dark) {
                Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                    androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(app.pokeplan.ui.theme.Spacing.M)) {
                        app.pokeplan.core.life.LifeModule.entries.forEach { app.pokeplan.ui.pokemon.MethodPanel(model, it) }
                    }
                }
            }
        }
    }

    @Test
    fun methodPanelsReady() = listOf(false, true).forEach { dark ->
        val store = storeWithTeam()
        store.work { app.pokeplan.core.life.PokemonMethod.of(it).needed * (if (it == app.pokeplan.core.life.LifeModule.HEAL) 2 else 1) }
        store.tick()
        clock.millis += 3 * 24 * 3_600_000L
        store.tick()
        methodSheet("methods-ready-${if (dark) "dark" else "light"}", store, dark)
        if (!dark) methodSheet("methods-ready-large-text", store, false, fontScale = 1.3f)
    }

    @Test
    fun methodPanelsCounting() = listOf(false, true).forEach { dark ->
        val store = storeWithTeam()
        store.work { if (it == app.pokeplan.core.life.LifeModule.CARE) 4 else app.pokeplan.core.life.PokemonMethod.of(it).needed - 1 }
        methodSheet("methods-counting-${if (dark) "dark" else "light"}", store, dark)
    }

    @Test
    fun methodOnTheCareScreen() {
        val store = storeWithTeam()
        store.work { if (it == app.pokeplan.core.life.LifeModule.CARE) 4 else 0 }
        clock.millis += 3_600_000L
        store.markRewardsSeen()
        val model = AppModel(store).also { it.care.addRoutine("Drink a glass of water"); it.module = app.pokeplan.ui.screens.Module.CARE }
        render("methods-care-screen", height = 1900) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.ModulesScreen(model, focusTab = true) {} } } }
    }

    @Test
    fun methodOnTheLinkScreen() = link("methods-link-screen", null, height = 1700, linkParty = 3, prepare = { m -> m.store.work { if (it == app.pokeplan.core.life.LifeModule.LINK) 2 else 0 }; m.store.markRewardsSeen() })

    @Test
    fun methodLinesOnHome() {
        val store = storeWithTeam()
        store.work { app.pokeplan.core.life.PokemonMethod.of(it).needed }
        store.tick()
        clock.millis += 3 * 24 * 3_600_000L
        store.tick(); store.markRewardsSeen()
        val model = AppModel(store)
        render("methods-home", height = 2300) { PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.screens.HomeScreen(model, {}) {} } } }
    }

    private companion object {
        const val SEED = 25
        const val PINNED_MILLIS = 1_796_551_200_000L
    }
}
