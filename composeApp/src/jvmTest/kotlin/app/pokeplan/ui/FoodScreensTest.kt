package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.platform.CodeScanner
import app.pokeplan.app.platform.GearServices
import app.pokeplan.app.platform.TextFileChooser
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.heal.Food
import app.pokeplan.heal.MealSlot
import app.pokeplan.heal.Nutrient
import app.pokeplan.heal.Nutrients
import app.pokeplan.ui.heal.FoodLookupClient
import app.pokeplan.ui.heal.FoodScreen
import app.pokeplan.ui.heal.FoodView
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import app.pokeplan.app.markRewardsSeen
import app.pokeplan.app.setInParty
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class FoodScreensTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_797_000_000_000L }
    private val asked = java.util.concurrent.ConcurrentLinkedQueue<String>()

    private fun model(): AppModel {
        val store = GameStore(MemoryStorage(), clock).also { it.start("Ash", 25); it.markRewardsSeen() }
        val model = AppModel(
            store,
            services = GearServices(scanner = object : CodeScanner { override fun scan(onResult: (String?) -> Unit) = onResult("4800016552017") }),
            textFiles = object : TextFileChooser {
                override fun choose(done: (name: String?, text: String?, problem: String?) -> Unit) =
                    done("fnri.csv", "name,serving,kcal\nRice,1 cup,205\nEgg,1,78\n", null)
            },
        )
        val rice = model.heal.saveFood(Food("", "Garlic rice", "1 cup", Nutrients(mapOf(Nutrient.KCAL to 242.0, Nutrient.PROTEIN to 4.4)))).record!!
        store.setInParty(store.data.player.pokemon.first().id, true, app.pokeplan.core.pokemon.PartyIds.HEAL)
        assertTrue(store.data.player.healLead != null)
        model.heal.logActivity(app.pokeplan.heal.ActivityType.WALK, 30)
        for (ago in 0..4) model.heal.logFood(rice.id, 2.0, MealSlot.LUNCH, clock.nowMillis() - ago * 86_400_000L)
        return model
    }

    private fun shoot(name: String, model: AppModel, start: FoodScreen, taps: List<Offset> = emptyList(), height: Int = 1170) {
        val client = FoodLookupClient {
            HttpClient(MockEngine { request ->
                asked += request.url.toString()
                respond("""{"status":1,"product":{"product_name":"Crackers","serving_size":"1 pack","serving_quantity":25,"nutriments":{"energy-kcal_100g":440,"proteins_100g":8}}}""")
            })
        }
        val scene = ImageComposeScene(width = 540, height = height, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize().background(Pixel.Paper)) { app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.HEAL) { FoodView(model, start, client) } } }
        }
        var nanos = 0L
        fun settle(n: Int = 40) = repeat(n) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
        try {
            settle()
            for (tap in taps) {
                scene.sendPointerEvent(PointerEventType.Press, tap); settle(2)
                scene.sendPointerEvent(PointerEventType.Release, tap); settle()
            }
            val bytes = scene.render(nanos).encodeToData(EncodedImageFormat.PNG)!!.bytes
            File("build/screenshots/$name.png").apply { parentFile.mkdirs() }.writeBytes(bytes)
        } finally { scene.close() }
    }

    @Test
    fun theFoodScreensDrawAndALookupSendsOnlyWhenAsked() {
        shoot("food-day", model(), FoodScreen.Day, height = 1600)
        shoot("food-add", model(), FoodScreen.Add)
        model().let { shoot("food-portion", it, FoodScreen.Portion(it.healData.foods.first().id)) }
        assertTrue(asked.isEmpty())
        shoot("food-table-ask", model(), FoodScreen.Day, listOf(Offset(270f, 1096f)), height = 1600)
        shoot("food-scan-ask", model(), FoodScreen.Add, listOf(Offset(430f, 262f)))
        assertTrue(asked.isEmpty())
        shoot("food-scan-found", model(), FoodScreen.Lookup("4800016552017"))
        kotlin.test.assertEquals("https://world.openfoodfacts.org/api/v2/product/4800016552017.json?fields=product_name,brands,serving_size,serving_quantity,nutriments", asked.single())
    }
}
