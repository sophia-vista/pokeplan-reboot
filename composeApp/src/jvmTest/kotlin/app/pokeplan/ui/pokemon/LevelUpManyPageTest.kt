package app.pokeplan.ui.pokemon

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.markRewardsSeen
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.LevelPlan
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.TestThreadQueue
import app.pokeplan.ui.UiThread
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class LevelUpManyPageTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }

    private fun model(candies: Int, more: List<OwnedPokemon>.() -> List<OwnedPokemon> = { this }): AppModel {
        val base = GameStore(MemoryStorage(), clock).also { it.start("Trainer", 25); it.markRewardsSeen() }.data
        val buddy = base.player.pokemon.single()
        fun mon(id: String, species: Int, form: String, level: Int, party: Boolean = false) = buddy.copy(id = id, speciesId = species, formIdentifier = form, nickname = id, level = level, inParty = party)
        val own = listOf(mon("Flame", 4, "charmander", 14), mon("Wool", 179, "mareep", 12, party = true), mon("Tall", 6, "charizard", 60), mon("Top", 9, "blastoise", 100)).more()
        val bag = base.player.inventory
        val data = base.copy(player = base.player.copy(pokemon = listOf(buddy) + own, trainerPoints = 100_000, inventory = bag.remove(Items.RARE_CANDY, bag[Items.RARE_CANDY]).add(Items.RARE_CANDY, candies).add(Items.SUPER_CANDY, 1)))
        return AppModel(GameStore(MemoryStorage(GameStore.json.encodeToString(AppData.serializer(), data)), clock))
    }

    private class Page(private val scene: ImageComposeScene, private val queue: TestThreadQueue) {
        private var nanos = 0L
        fun settle() = repeat(40) { queue.drain(); scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun words() = nodes().flatMap { it.words() }
        fun has(label: String) = words().any { label in it }
        fun waitsFor(label: String): Boolean {
            repeat(20) { if (has(label)) return true; settle() }
            return has(label)
        }
        private fun control(label: String) = nodes()
            .filter { n -> SemanticsActions.OnClick in n.config && n.tree().any { t -> t.words().any { it == label || it.startsWith("$label, ") } } }
            .minByOrNull { it.tree().size }
        fun enabled(label: String) = control(label)?.let { SemanticsProperties.Disabled !in it.config } == true
        fun click(label: String) {
            val found = control(label) ?: error("no control $label in ${words()}")
            found.config[SemanticsActions.OnClick].action!!.invoke(); settle()
        }
    }

    private fun page(model: AppModel, open: (String) -> Unit = {}, start: Set<String> = emptySet(), back: () -> Unit = {}, block: (Page) -> Unit) {
        val queue = TestThreadQueue()
        val scene = ImageComposeScene(width = 540, height = 2600, density = Density(1.5f, 1f), coroutineContext = queue) { PixelTheme { LevelUpMany(model, start, back, open) } }
        try { block(Page(scene, queue).also { it.settle() }) } finally { scene.close() }
    }

    private fun AppModel.level(id: String) = data.player.pokemon.first { it.id == id }.level
    private fun AppModel.candies() = data.player.inventory[Items.RARE_CANDY]

    @Test
    fun chooseTwoSeeThePriceRaiseThemAndUndo() {
        val m = model(500)
        page(m) { p ->
            assertFalse(p.has("Needs "), "nothing is asked before a Pokémon is chosen: ${p.words()}")
            p.click("Flame")
            p.click("Wool")
            repeat(5) { p.click("One level higher") }
            assertTrue(p.has("To Lv. 20"), p.words().toString())
            val price = LevelPlan.of(m.data.player.pokemon, setOf("Flame", "Wool"), 20).candies
            assertTrue(p.has("Needs $price Exp. Candies"), p.words().toString())
            assertTrue(p.has("You have 500: ${500 - price} left after"), p.words().toString())
            p.click("Level up 2")
            assertEquals(listOf(20, 20, 60, 500 - price), listOf(m.level("Flame"), m.level("Wool"), m.level("Tall"), m.candies()))
            assertTrue(p.has("2 Pokémon grew to Lv. 20!"), p.words().toString())
            assertTrue(p.waitsFor("Ready to evolve"), p.words().toString())
            p.click("Undo")
            assertEquals(listOf(14, 12, 500), listOf(m.level("Flame"), m.level("Wool"), m.candies()))
            assertFalse(p.has("grew to"), p.words().toString())
            assertTrue(p.has("Needs $price Exp. Candies"), "the choice is kept after Undo: ${p.words()}")
        }
    }

    @Test
    fun tooFewCandiesSayHowManyAreMissingAndTheMostICanFixesIt() {
        val m = model(20)
        page(m) { p ->
            p.click("Flame")
            repeat(20) { p.click("One level higher") }
            assertTrue(p.has(" short"), p.words().toString())
            assertFalse(p.enabled("Level up 1"))
            val most = LevelPlan.highest(m.data.player.pokemon, setOf("Flame"), 20)
            p.click("Most I can: $most")
            assertTrue(p.enabled("Level up 1"), p.words().toString())
            p.click("Level up 1")
            assertEquals(most, m.level("Flame"))
        }
    }

    @Test
    fun oneAlreadyAboveTheLevelIsNotLoweredAndTheTopCannotBeChosen() {
        val m = model(500)
        page(m) { p ->
            p.click("Top")
            assertFalse(p.has("To Lv."), "level 100 cannot be chosen: ${p.words()}")
            p.click("Flame")
            p.click("Tall")
            assertTrue(p.has("To Lv. 61"), p.words().toString())
            p.click("One level lower")
            assertTrue(p.has("1 already there"), p.words().toString())
            assertTrue(p.enabled("Level up 1"), p.words().toString())
        }
    }

    @Test
    fun everyoneAtOneLevelIsTwoTaps() {
        val m = model(500) { this + map { it.copy(id = it.id + "2", nickname = it.id + "2", level = 20, inParty = false) } }
        page(m) { p ->
            p.click("Any")
            p.click("Lv. 20 (4)")
            p.click("All 4 shown")
            assertTrue(p.has("To Lv. 21"), p.words().toString())
            p.click("Level up 4")
            assertEquals(listOf(21, 21, 21, 21, 14), listOf("Flame2", "Wool2", "Tall2", "Top2", "Flame").map { m.level(it) })
        }
    }

    @Test
    fun itOpensFromPcBoxesAndFromAPartyWithThatPartyChosen() {
        val m = model(500)
        val scene = { section: Int, block: (Page) -> Unit ->
            val queue = TestThreadQueue()
            val drawn = ImageComposeScene(width = 540, height = 2600, density = Density(1.5f, 1f), coroutineContext = queue) { PixelTheme { CollectionScreen(m, startSection = section) } }
            try { block(Page(drawn, queue).also { it.settle() }) } finally { drawn.close() }
        }
        scene(1) { p ->
            p.click("Level up")
            assertTrue(p.has("Show from"), p.words().toString())
            assertFalse(p.has("To Lv."), p.words().toString())
            p.click("Back")
            assertTrue(p.has("PC boxes"), p.words().toString())
        }
        scene(0) { p ->
            p.click("Level up")
            assertTrue(p.has("To Lv. 13") && p.has("Level up 1"), "Plan's party is chosen: ${p.words()}")
        }
    }

    @Test
    fun aRowOfTheResultOpensThatPokemon() {
        val m = model(500)
        var opened = ""
        page(m, open = { opened = it }) { p ->
            p.click("Flame")
            p.click("Level up 1")
            assertTrue(p.has("Flame grew to Lv. 15!"), p.words().toString())
            p.click("Lv. 14 > 15")
            assertEquals("Flame", opened)
        }
    }
}
