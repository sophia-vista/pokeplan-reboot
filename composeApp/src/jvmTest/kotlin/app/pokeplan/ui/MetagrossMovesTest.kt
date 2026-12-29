package app.pokeplan.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.grantPokemon
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.core.pokemon.Moveset
import app.pokeplan.ui.pokemon.HeldItemPicker
import app.pokeplan.ui.pokemon.MovePicker
import app.pokeplan.core.pokemon.HeldItems
import app.pokeplan.core.pokemon.Inventory
import app.pokeplan.core.pokemon.Items
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.PixelTheme
import java.io.File
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class MetagrossMovesTest {
    @get:Rule val uiThread = UiThread()

    @Test
    fun tapsChangeMeteorMashAndLaterMovesAtLevel80() {
        val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
        val base = GameStore(MemoryStorage(), clock).also { it.start("Tester", 25) }
        val mon = base.grantPokemon(376, "Test").copy(level = 80)
        val moves = Moveset.learnable(mon)
        val start = moves.indexOfFirst { it.identifier == "meteor-mash" }
        assertTrue(start in 3 until moves.lastIndex)
        val initial = moves.take(3).map { it.identifier }
        val player = base.data.player
        val data = base.data.copy(player = player.copy(pokemon = player.pokemon.map { if (it.id == mon.id) mon.withMoves(initial) else it }))
        val storage = MemoryStorage(GameStore.json.encodeToString(AppData.serializer(), data))
        val model = AppModel(GameStore(storage, clock))
        fun current() = model.data.player.pokemon.single { it.id == mon.id }
        val queue = TestThreadQueue()
        val scene = ImageComposeScene(width = 1080, height = 2160, density = Density(3f, 1f), coroutineContext = queue) {
            PixelTheme { NavSheet("Change moves", {}, scroll = false) { MovePicker(model, current()) {} } }
        }
        var nanos = 0L
        fun settle(count: Int = 6) = repeat(count) {
            queue.drain()
            scene.render(nanos).close()
            nanos += 50_000_000
        }
        fun nodes(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap { nodes(it) }
        fun controls() = scene.semanticsOwners.flatMap { nodes(it.rootSemanticsNode) }
        fun shot(name: String) {
            val file = File("build/screenshots/metagross-$name.png")
            file.parentFile.mkdirs()
            file.writeBytes(scene.render(nanos).use { it.encodeToData()!!.bytes })
        }
        fun tap(target: SemanticsNode) {
            val point = target.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, point, type = PointerType.Touch)
            settle(2)
            scene.sendPointerEvent(PointerEventType.Release, point, type = PointerType.Touch)
            settle()
        }
        fun tapMove(label: String) = tap(controls().single { it.config.getOrNull(SemanticsActions.OnClick)?.label == label })
        try {
            settle(20)
            for (index in start..moves.lastIndex) {
                val move = moves[index]
                val scroll = controls().single { SemanticsActions.ScrollToIndex in it.config }
                assertTrue(scroll.config[SemanticsActions.ScrollToIndex].action!!.invoke(index))
                settle()
                if (index == start) shot("moves")
                tapMove("Add ${move.name}")
                assertEquals(initial + move.identifier, current().moves)
                tapMove("Remove ${move.name}")
                assertEquals(initial, current().moves)
            }
            tapMove("Add ${moves.last().name}")
            val scroll = controls().single { SemanticsActions.ScrollToIndex in it.config }
            assertTrue(scroll.config[SemanticsActions.ScrollToIndex].action!!.invoke(start))
            settle()
            tapMove("Add Meteor Mash")
            settle(20)
            shot("replace")
            val replace = controls().last { node ->
                SemanticsActions.OnClick in node.config && nodes(node).any {
                    moves.first().name in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                }
            }
            tap(replace)
            settle(20)
            val saved = GameStore(storage, clock).data.player.pokemon.single { it.id == mon.id }
            assertEquals(listOf("meteor-mash") + initial.drop(1) + moves.last().identifier, saved.moves)
        } finally {
            scene.close()
        }
    }
    @Test
    fun tapsEquipTheLastHeldItemAndSwapIt() {
        val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
        val base = GameStore(MemoryStorage(), clock).also { it.start("Tester", 25) }
        val id = base.data.player.buddyId!!
        val choices = HeldItems.perks.keys.sorted()
        assertTrue(choices.size > 6)
        val data = base.data.copy(player = base.data.player.copy(inventory = Inventory(choices.associateWith { 1 })))
        val model = AppModel(GameStore(MemoryStorage(GameStore.json.encodeToString(AppData.serializer(), data)), clock))
        fun current() = model.data.player.pokemon.single { it.id == id }
        val queue = TestThreadQueue()
        var saves = 0
        val scene = ImageComposeScene(width = 1080, height = 2160, density = Density(3f, 1f), coroutineContext = queue) {
            PixelTheme { NavSheet("Held item", {}, scroll = false) { HeldItemPicker(model, current()) { saves++ } } }
        }
        var nanos = 0L
        fun settle(count: Int = 8) = repeat(count) {
            queue.drain()
            scene.render(nanos).close()
            nanos += 50_000_000
        }
        fun nodes(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::nodes)
        fun controls() = scene.semanticsOwners.flatMap { nodes(it.rootSemanticsNode) }
        fun equip(item: String, index: Int) {
            val scroll = controls().single { SemanticsActions.ScrollToIndex in it.config }
            assertTrue(scroll.config[SemanticsActions.ScrollToIndex].action!!.invoke(index))
            settle()
            val target = controls().single { it.config.getOrNull(SemanticsActions.OnClick)?.label == "Give ${Items.name(item)}" }
            val point = target.boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, point, type = PointerType.Touch)
            settle(2)
            scene.sendPointerEvent(PointerEventType.Release, point, type = PointerType.Touch)
            settle()
            assertEquals(item, current().heldItem)
        }
        try {
            settle(20)
            equip(choices.last(), choices.lastIndex)
            equip(choices[choices.lastIndex - 1], choices.lastIndex - 1)
            assertEquals(2, saves)
            assertEquals(1, model.data.player.inventory[choices.last()])
        } finally {
            scene.close()
        }
    }

}
