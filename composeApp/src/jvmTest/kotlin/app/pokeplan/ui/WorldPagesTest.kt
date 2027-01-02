package app.pokeplan.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.worldAssign
import app.pokeplan.app.world.worldStart
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.world.WorldSection
import app.pokeplan.ui.world.openSend
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.pokeplan.app.grantPokemon
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class WorldPagesTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
    private fun model() = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() })

    private class Page(val scene: ImageComposeScene, private val queue: kotlinx.coroutines.test.TestDispatcher) {
        private var nanos = 0L
        fun settle(frames: Int = 30) = repeat(frames) {
            queue.scheduler.runCurrent()
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            scene.render(nanos).close()
            nanos += 50_000_000
            queue.scheduler.advanceTimeBy(50L)
        }
        private fun nodes(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { nodes(it) }
        private fun words(n: SemanticsNode): String =
            (n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }).joinToString(" ") +
                " " + n.children.joinToString(" ") { words(it) }

        fun shows(text: String) = scene.semanticsOwners.flatMap { nodes(it.rootSemanticsNode) }.any { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().any { text in it.text } }

        fun hasControl(label: String) = scene.semanticsOwners.flatMap { nodes(it.rootSemanticsNode) }.any { n -> n.config.contains(SemanticsActions.OnClick) && label in words(n) }

        fun until(done: () -> Boolean) {
            val deadline = System.nanoTime() + 10_000_000_000
            while (!done() && System.nanoTime() < deadline) settle(5)
        }

        fun press(label: String, exact: Boolean = false) {
            fun matches(node: SemanticsNode): Boolean {
                if (!node.config.contains(SemanticsActions.OnClick)) return false
                val text = words(node).trim()
                return if (exact) text == label else label in text
            }
            val deadline = System.nanoTime() + 10_000_000_000
            while (scene.semanticsOwners.none { nodes(it.rootSemanticsNode).any(::matches) } && System.nanoTime() < deadline) settle(5)
            val all = scene.semanticsOwners.flatMap { nodes(it.rootSemanticsNode) }
            val node = assertNotNull(all.filter(::matches).minByOrNull { words(it).trim().length }, "no control says $label among ${all.filter { it.config.contains(SemanticsActions.OnClick) }.map { words(it).trim() }}")
            performUiAction(label) { node.config[SemanticsActions.OnClick].action!!.invoke() }
            settle()
        }
    }

    private fun page(model: AppModel, backupQueue: TestThreadQueue = TestThreadQueue(), block: Page.() -> Unit) {
        model.module = Module.WORLD
        val queue = kotlinx.coroutines.test.StandardTestDispatcher()
        val scene = ImageComposeScene(width = 540, height = 3000, density = Density(1.5f, 1f), coroutineContext = queue) {
            androidx.compose.runtime.CompositionLocalProvider(app.pokeplan.ui.screens.LocalRestartDispatcher provides backupQueue) {
                PixelTheme { Box(Modifier.fillMaxSize()) { app.pokeplan.ui.world.WorldScreen(model) } }
            }
        }
        try { Page(scene, queue).apply { settle() }.block() } finally { scene.close() }
    }

    @Test
    fun theSendingPageSendsThePickedTeamAndReturnsToToday() {
        val model = model()
        model.store.grantPokemon(16, "test")
        model.openSend("tiny-woods", WorldSection.EXPLORE)
        page(model) {
            press("Send")
            val team = model.data.world.teams.first { it.expedition != null }
            assertEquals("tiny-woods", team.expedition?.dungeonId)
            assertNull(model.worldSection, "the team is watched from Today")
        }
    }

    @Test
    fun theFormsPriceIsTheAmountDeductedAndBattlePointsStaySeparate() {
        val model = withWorld(coins = 400) { world, _ -> world.copy(battlePoints = 10, prizes = mapOf(app.pokeplan.world.ShopPrize.POWER to 1)) }
        model.worldSection = WorldSection.SHOP
        page(model) {
            press("Forms")
            press("Scroll of Waters")
            press("Buy for 400")
            assertEquals(1, model.data.player.inventory["scroll-of-waters"])
            assertEquals(0, model.data.player.coins)
            press("Battle Shop")
            press("Protein")
            press("Buy for 10 BP")
            assertEquals(1, model.data.player.inventory["protein"])
            assertEquals(0L, model.data.world.battlePoints)
            press("Prizes")
            press("Power Anklet")
            press("Claim")
            assertEquals(1, model.data.player.inventory["power-anklet"])
            assertTrue(model.data.world.prizes.isEmpty())
        }
    }

    @Test
    fun kecleonsOneShopSellsWhatIsTapped() {
        val model = withWorld(coins = 2_500) { world, _ -> world }
        val stone = app.pokeplan.core.pokemon.Items.megaStone("lucario-mega")
        model.worldSection = WorldSection.SHOP
        page(model) {
            press("Mega Stones")
            press(app.pokeplan.core.pokemon.Items.name(stone))
            press("Buy for 2000")
            assertEquals(1, model.data.player.inventory[stone])
            assertEquals(500, model.data.player.coins)
            assertEquals(WorldSection.SHOP, model.worldSection)
        }
    }

    private fun withWorld(coins: Int = 0, backups: app.pokeplan.app.platform.BackupAccess? = null, change: (app.pokeplan.world.WorldData, String) -> app.pokeplan.world.WorldData): AppModel {
        val data = model().store.data
        val next = data.copy(player = data.player.copy(coins = coins), world = change(data.world, data.player.pokemon.first().id))
        return AppModel(GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), next)), clock), backups = backups)
    }

    @Test
    fun sendingAnEmptyTeamFromAllTeamsOpensTheSendPage() {
        val model = model()
        model.worldSection = WorldSection.ALL_TEAMS
        page(model) {
            press("Send")
            assertEquals(WorldSection.SEND, model.worldSection)
            assertNotNull(model.worldSendPlace)
        }
    }

    @Test
    fun aTeamThatCannotBeSentAgainSaysWhy() {
        val model = withWorld { world, member ->
            world.copy(
                teams = listOf(app.pokeplan.world.WorldTeam(1, members = listOf(member), last = "tiny-woods")),
                raid = app.pokeplan.world.RaidRun(app.pokeplan.world.WorldLayer.RESCUE.id, clock.nowMillis(), listOf(1)),
            )
        }
        model.worldSection = WorldSection.ALL_TEAMS
        page(model) {
            press("Send again")
            assertTrue(shows("is at the raid den"))
            assertEquals(WorldSection.ALL_TEAMS, model.worldSection)
        }
    }

    @Test
    fun theMapKeepsItsMenuKeyBesideJobs() {
        val model = withWorld { world, _ -> world.copy(xp = 400, clears = mapOf("tiny-woods" to 1)) }
        model.worldSection = WorldSection.EXPLORE
        page(model) {
            assertTrue(hasControl("Menu"))
            press("Jobs")
            assertTrue(model.worldExploreGuild)
        }
    }

    @Test
    fun theMapCountsMissingPokemonAndBuildsALookout() {
        val data = model().store.data
        val rich = data.copy(player = data.player.copy(coins = 30_000))
        val model = AppModel(GameStore(MemoryStorage(GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), rich)), clock))
        model.worldSection = WorldSection.EXPLORE
        page(model) {
            assertTrue(shows(" missing"))
            press("More in")
            press("Lookout")
            press("Build")
            assertEquals(1, app.pokeplan.world.Lookouts.level(model.data.world, model.worldLayer))
            assertEquals(5_000, model.data.player.coins)
        }
    }

    @Test
    fun noRegionGameCarriesTheMenuKeyAndTheOtherPagesDo() {
        val games = listOf(
            WorldSection.RESCUE, WorldSection.DIVE, WorldSection.UNDERGROUND, WorldSection.SAFARI, WorldSection.AVENUE, WorldSection.MAISON, WorldSection.PELAGO,
            WorldSection.STADIUM, WorldSection.VILLAGE, WorldSection.ACE, WorldSection.CONTESTS, WorldSection.ATHLON, WorldSection.GAMES,
        )
        games.forEach { game -> val model = model().also { it.worldSection = game }; page(model) { assertTrue(!hasControl("Menu"), "$game") } }
        listOf(WorldSection.TEAMS, WorldSection.TOWN, WorldSection.ARCHIVE).forEach { shown ->
            val model = model().also { it.worldSection = shown }
            page(model) { assertTrue(hasControl("Menu"), "$shown") }
        }
    }

    @Test
    fun aGuardianLetsTheNextRegionOpenFromTheMap() {
        val model = withWorld(coins = 10_500) { world, _ -> world.copy(layersDone = setOf("rescue"), discovered = (1..15).toSet()) }
        val pick = app.pokeplan.world.WorldRegions.offers(model.data.world, model.data.player.pokemon).first()
        model.worldSection = WorldSection.EXPLORE
        page(model) {
            assertTrue(shows("Open a new region"))
            model.worldLayer = pick
            settle()
            assertTrue(shows("${pick.label} is not open yet"))
            press("Open for")
            assertTrue(app.pokeplan.world.WorldRegions.isOpen(model.data.world, pick))
            assertEquals(500, model.data.player.coins)
            assertTrue(shows("Other regions"))
        }
    }

    private class Backups(private val answer: String) : app.pokeplan.app.platform.BackupAccess {
        override fun automatic() = emptyList<app.pokeplan.app.platform.BackupEntry>()
        override fun lowStorage() = false
        var calls = 0
        override fun backupNow() = answer.also { calls++ }
        override fun restoreAutomatic(millis: Long) = ""
        override fun saveCopy(millis: Long?, passphrase: String, onDone: (String) -> Unit) = onDone("")
        override fun chooseFile(onChosen: (app.pokeplan.app.platform.StagedBackup?, String?) -> Unit) = onChosen(null, "")
        override fun applyChosen(passphrase: String?, onDone: (String) -> Unit) = onDone("")
    }

    private fun restart(answer: String): AppModel {
        val backups = Backups(answer)
        val pending = TestThreadQueue()
        val model = withWorld(coins = 77, backups = backups) { world, _ -> world.copy(regions = null, xp = 70_000, clears = mapOf("tiny-woods" to 3)) }
        model.worldSection = WorldSection.SETTINGS
        page(model, pending) {
            press("Restart WORLD", exact = true)
            assertEquals(70_000, model.data.world.xp, "the first press only asks")
            press("Keep it", exact = true)
            assertEquals(70_000, model.data.world.xp)
            press("Restart WORLD", exact = true)
            press("Restart", exact = true)
            assertEquals(0, backups.calls)
            assertEquals(70_000, model.data.world.xp, "the restart waits for the backup")
            pending.drain()
            assertEquals(1, backups.calls)
            until { shows(answer) }
            assertTrue(shows(answer), "The restart must report the backup result")
        }
        return model
    }

    @Test
    fun aRestartAsksFirstBacksUpAndKeepsThePoke() {
        val model = restart("Backed up.")
        assertEquals(0, model.data.world.xp)
        assertEquals(app.pokeplan.world.WorldRegions.starting, model.data.world.regions)
        assertEquals(77, model.data.player.coins)
        assertTrue(model.data.player.pokemon.isNotEmpty())
    }

    @Test
    fun aRestartWithoutABackupChangesNothing() {
        val model = restart("Not enough storage for a backup.")
        assertEquals(70_000, model.data.world.xp)
        assertNull(model.data.world.regions)
    }

    @Test
    fun theMaisonFillsATeamFromMore() {
        val model = model()
        listOf(448, 445, 94).forEach { model.store.grantPokemon(it, "test") }
        model.worldSection = WorldSection.MAISON
        page(model) {
            press("More")
            press("Team")
            press("Choose from your Pokémon")
            listOf("Lucario", "Garchomp", "Gengar").forEach { press(it) }
            assertTrue(shows("3 of 3"))
            press("Done")
            press("Save team")
            assertEquals(setOf(448, 445, 94), model.data.world.maison.team(app.pokeplan.world.MaisonLine.SINGLES).map { it.species }.toSet())
        }
    }

    @Test
    fun aTeamPickerNarrowsByType() {
        val model = model()
        listOf(94, 6).forEach { model.store.grantPokemon(it, "test") }
        model.worldSection = WorldSection.CONTESTS
        page(model) {
            press("Cool contest")
            assertTrue(hasControl("Charizard") && hasControl("Gengar"))
            press("Any type")
            press("Ghost", exact = true)
            until { hasControl("Gengar") && !hasControl("Charizard") }
            assertTrue(hasControl("Gengar") && !hasControl("Charizard"))
        }
    }

    private fun story(model: AppModel, block: Page.() -> Unit) {
        val first = app.pokeplan.world.story.SceneEvent.Say(null, "First line.")
        val scene = app.pokeplan.world.story.StoryScene("t", "Test", app.pokeplan.world.story.SceneType.STAGE, "meadow", emptyList(), listOf(first, app.pokeplan.world.story.SceneEvent.Say(null, "Second line."), app.pokeplan.world.story.SceneEvent.End))
        val episode = app.pokeplan.world.story.StoryEpisode(null, 99, "Test", listOf(scene))
        val queue = kotlinx.coroutines.test.StandardTestDispatcher()
        val screen = ImageComposeScene(width = 540, height = 1200, density = Density(1.5f, 1f), coroutineContext = queue) {
            PixelTheme { app.pokeplan.ui.world.StoryPlayer(model, episode, {}) }
        }
        try { Page(screen, queue).apply { settle() }.block() } finally { screen.close() }
    }

    @Test
    fun theOpeningStoryLeftStaysLeftUntilTheNextVisit() {
        val model = model()
        val opening = app.pokeplan.ui.screens.Cutscene.World(app.pokeplan.world.WorldMoment.Welcome)
        model.currentTab = Tab.MODULES
        model.module = Module.WORLD
        val queue = kotlinx.coroutines.test.StandardTestDispatcher()
        val screen = ImageComposeScene(width = 540, height = 1200, density = Density(1.5f, 1f), coroutineContext = queue) {
            PixelTheme { app.pokeplan.ui.screens.CutsceneHost(model) }
        }
        try {
            Page(screen, queue).apply {
                settle()
                assertEquals<Any?>(opening, model.cutscene)
                model.momentsLeft += opening.moment
                model.cutscene = null
                settle()
                assertNull(model.cutscene, "it does not open again by itself")
                model.currentTab = Tab.HOME
                settle()
                model.currentTab = Tab.MODULES
                settle()
                assertEquals<Any?>(opening, model.cutscene, "the next visit goes on with it")
            }
        } finally { screen.close() }
    }

    @Test
    fun theStoryLogListsTheLinesSoFar() {
        story(model()) {
            settle(60)
            press("Log")
            assertTrue(shows("First line."))
            press("Close")
        }
    }

    @Test
    fun autoAdvanceIsOffUntilTurnedOnAndThenReachesTheNextLineByItself() {
        val model = model()
        story(model) {
            settle(80)
            assertTrue(shows("First line."), "waits for a tap")
            press("Auto: off")
            assertTrue(model.data.settings.storyAutoAdvance)
            until { "intro:99" in model.data.world.episodesDone }
            assertTrue("intro:99" in model.data.world.episodesDone, "both lines passed with no tap")
        }
    }

    @Test
    fun goingBackFromAGameCountsWhatWasDone() {
        val model = model()
        model.store.worldAssign(1, listOf(model.data.player.pokemon.first().id))
        model.store.worldStart(1, "tiny-woods")
        model.worldSection = WorldSection.GAMES
        page(model) {
            press("Sprite Memory")
            press("Back")
            assertEquals(0L, model.data.world.teams.first().expedition?.creditMillis, "nothing done, nothing counted")
            press("Sprite Memory")
            press("Face-down card")
            press("Back")
            assertTrue(model.data.world.teams.first().expedition!!.creditMillis > 0, "a flipped card counts")
        }
    }
}
