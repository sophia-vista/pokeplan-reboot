package app.pokeplan.ui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.pokemon.PokemonDetail
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import app.pokeplan.app.candiesNeeded
import app.pokeplan.app.grant
import app.pokeplan.app.isFavorite
import app.pokeplan.app.markRewardsSeen
import app.pokeplan.app.setMoves
import org.junit.Rule

@OptIn(ExperimentalComposeUiApi::class)
class PokemonDetailTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }

    private fun model(): AppModel {
        val base = GameStore(MemoryStorage(), clock).also { it.start("Trainer", 25); it.markRewardsSeen(); it.grant("rare-candy", 30); it.grant("protein", 2); it.grant("super-candy", 1) }
        val player = base.data.player
        val buddy = player.pokemon.single()
        val extra = buddy.copy(id = "extra", nickname = "Extra", inParty = false)
        val legend = buddy.copy(id = "legend", speciesId = 150, formIdentifier = "mewtwo", nickname = "Mewtwo", inParty = false)
        val soon = buddy.copy(id = "soon", speciesId = 4, formIdentifier = "charmander", nickname = "Flame", level = 15, candyProgress = 0, inParty = false)
        val ready = soon.copy(id = "ready", level = 16)
        val data = base.data.copy(player = player.copy(pokemon = listOf(buddy, extra, legend, soon, ready), trainerPoints = 100_000))
        return AppModel(GameStore(MemoryStorage(GameStore.json.encodeToString(AppData.serializer(), data)), clock))
    }

    private class Page(private val scene: ImageComposeScene) {
        private var nanos = 0L
        fun settle() = repeat(40) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun words() = nodes().flatMap { it.words() }
        fun has(label: String) = words().any { it == label || it.startsWith(label) }
        private fun control(label: String) = nodes()
            .filter { n -> SemanticsActions.OnClick in n.config && n.tree().any { label in it.words() } }
            .minByOrNull { it.tree().size }
        fun enabled(label: String) = control(label)?.let { SemanticsProperties.Disabled !in it.config } == true
        fun click(label: String) {
            val found = control(label) ?: error("no control $label in ${words()}")
            found.config[SemanticsActions.OnClick].action!!.invoke(); settle()
        }
        fun clickAction(label: String) {
            val found = nodes().first { it.config.getOrNull(SemanticsActions.OnClick)?.label == label }
            found.config[SemanticsActions.OnClick].action!!.invoke(); settle()
        }
    }

    private fun page(model: AppModel, id: String, block: (Page) -> Unit) {
        val scene = ImageComposeScene(width = 540, height = 3000, density = Density(1.5f, 1f)) {
            PixelTheme { PokemonDetail(model, model.data.player.pokemon.first { it.id == id }) {} }
        }
        try { block(Page(scene).also { it.settle() }) } finally { scene.close() }
    }

    @Test
    fun whatItWasBornWithIsAWordUntilTapped() {
        val m = model()
        page(m, "extra") { p ->
            p.click("Stats")
            assertTrue(p.has("Born with: "), p.words().toString())
            assertFalse(p.has("Born with, of 31"))
            p.clickAction("Show numbers")
            assertTrue(p.has("Born with, of 31"), p.words().toString())
        }
    }

    @Test
    fun theMenuKeepsEveryOldAction() {
        val m = model()
        val own = m.data.player.pokemon.first { it.id == "extra" }
        m.store.setMoves("extra", listOf(own.activeMoves.first().identifier))
        page(m, "extra") { p ->
            p.click("Menu")
            listOf("Hear cry", "Rename", "Star", "Natural moves", "Change moves", "Make buddy", "Move to...", "Give item", "Transfer").forEach { assertTrue(p.enabled(it), "$it in ${p.words()}") }
            p.click("Move to...")
            assertTrue(p.has("Plan party"), p.words().toString())
            p.click("Star")
            assertTrue(m.store.isFavorite("extra"))
        }
    }

    @Test
    fun theFactsAreOnThePageWithoutTheMenu() {
        val m = model()
        val own = m.data.player.pokemon.first { it.id == "extra" }
        page(m, "extra") { p ->
            fun shows(facts: List<String>) = facts.forEach { assertTrue(p.has(it), "$it in ${p.words()}") }
            shows(listOf("Lv. ${own.level}", "Resting in the PC", "Next level", "0 of ", "30 Exp. Candies", "Friendship", "Raichu needs "))
            assertEquals(1, p.words().count { it == "Resting in the PC" })
            p.click("Stats")
            shows(listOf("Born with: ", "Best stat"))
            p.click("Moves")
            shows(own.activeMoves.map { it.name })
            p.click("About")
            shows(listOf("No. 0025", "Species", "Gender", "Nature", "Ability", "Met ", "Holds nothing"))
        }
    }

    @Test
    fun theFootKeysOpenLevelingItemsAndEvolution() {
        val m = model()
        page(m, "extra") { p ->
            p.click("Level up")
            assertTrue(p.enabled("Feed 1") && p.enabled("Feed 10"), p.words().toString())
        }
        page(m, "extra") { p ->
            p.click("Use item")
            assertTrue(p.enabled("Use"), p.words().toString())
        }
        page(m, "extra") { p ->
            p.click("Evolve")
            assertTrue(p.has("Raichu"), p.words().toString())
        }
    }

    @Test
    fun theLevelUpSheetStaysOpenShowsTheGainAndUndoesIt() {
        val m = model()
        fun own() = m.data.player.pokemon.first { it.id == "extra" }
        val before = own()
        val candies = m.data.player.inventory["rare-candy"]
        page(m, "extra") { p ->
            p.click("Level up")
            p.click("Level up (${m.store.candiesNeeded(own())})")
            assertEquals(before.level + 1, own().level)
            assertTrue(p.has("Extra grew to Lv. ${before.level + 1}!"), p.words().toString())
            assertTrue(p.has("Level up again ("), p.words().toString())
            assertEquals(null, m.undoItem)
            p.click("Undo")
            assertEquals(before, own())
            assertEquals(candies, m.data.player.inventory["rare-candy"])
            assertFalse(p.has("Extra grew to"), p.words().toString())
            assertTrue(p.has("Feed 1"), p.words().toString())
        }
    }

    @Test
    fun aRareCandyInTheSheetGivesOneLevelAndUndoes() {
        val m = model().also { it.store.grant("true-rare-candy", 2) }
        fun own() = m.data.player.pokemon.first { it.id == "extra" }
        val before = own()
        page(m, "extra") { p ->
            p.click("Level up")
            p.click("Use a Rare Candy (2)")
            assertEquals(before.level + 1, own().level)
            assertEquals(1, m.data.player.inventory["true-rare-candy"])
            p.click("Undo")
            assertEquals(before, own())
            assertEquals(2, m.data.player.inventory["true-rare-candy"])
        }
    }

    @Test
    fun aReadyPokemonIsAskedStraightAwayAndCancelUsesNothing() {
        val m = model()
        fun own() = m.data.player.pokemon.first { it.id == "ready" }
        val before = own()
        page(m, "ready") { p ->
            p.click("Evolve")
            assertTrue(p.has("Evolve Flame into Charmeleon?"), p.words().toString())
            p.click("Cancel")
            assertFalse(p.has("Evolve Flame into"), p.words().toString())
            assertEquals(before, own())
        }
    }

    @Test
    fun levellingIntoAnEvolutionOffersItInTheSheet() {
        val m = model()
        fun own() = m.data.player.pokemon.first { it.id == "soon" }
        page(m, "soon") { p ->
            p.click("Level up")
            assertFalse(p.has("Evolve into"), p.words().toString())
            p.click("Level up (${m.store.candiesNeeded(own())})")
            assertTrue(p.enabled("Evolve into Charmeleon"), p.words().toString())
            p.click("Evolve into Charmeleon")
            assertTrue(p.has("Evolve Flame into Charmeleon?"), p.words().toString())
        }
    }

    @Test
    fun aLegendaryCanBeTheBuddy() {
        val m = model()
        page(m, "legend") { p ->
            p.click("Menu")
            assertTrue(p.has("Guardian of"), p.words().toString())
            p.click("Make buddy")
            assertEquals("legend", m.data.player.buddyId)
        }
    }
}
