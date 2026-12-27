package app.pokeplan.ui

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.ApricornBall
import app.pokeplan.core.pokemon.FormRoutes
import app.pokeplan.core.pokemon.HeldItems
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Lures
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ItemIconAssetsTest {
    private val named = Regex("""\b(?:SectionLabel|EmptyState|ItemIcon)\([^\n]*?icon = "([a-z0-9-]+)"|\bItemIcon\("([a-z0-9-]+)"""")
    private val meRow = Regex("""\b[A-Z_]+\("[^"]+", "([a-z0-9-]+)"\)""")

    private fun packed(id: String) = runBlocking { decodeAsset(itemPath(Lures.specOf(id)?.let(::lureArt) ?: id)) != null }

    @Test
    fun everyItemInTheCatalogueHasAPackedPicture() {
        val written = Regex("\"([a-z0-9]+(?:-[a-z0-9]+)*)\"")
        val sources = File("../pokemon-core/src/commonMain/kotlin/app/pokeplan/core/pokemon").walkTopDown().filter { it.extension == "kt" }
        val ids = (sources.flatMap { f -> written.findAll(f.readText()).map { it.groupValues[1] } } +
            Items.vitamins.keys + Items.feathers.keys + Items.powerItems.keys + Items.zCrystals.keys + Items.fossils.keys + Items.fossilHalves + app.pokeplan.world.DigFind.entries.filter { it.bag }.map { it.item } + HeldItems.perks.keys +
            Items.evolutionItems + Items.tradeItems + Items.heldEvolutionItems + ApricornBall.apricorns + PokemonType.entries.map { "tera-shard-${it.name.lowercase()}" } +
            listOf("spicy", "dry", "sweet", "bitter", "sour").map(Items::berry) + Lures.all)
            .filter { Items.get(it) != null && !it.endsWith("-") }.toSortedSet()
        assertTrue(ids.size > 170, "found only ${ids.size} items: the catalogue moved, so this checks nothing")
        val drawnAsAPokemon = { id: String -> id.startsWith("mega-stone-") || FormRoutes.formItem(id)?.forms?.values?.any { Dex.form(it) != null } == true }
        assertEquals(emptyList(), ids.filterNot(drawnAsAPokemon).filterNot(::packed))
    }

    @Test
    fun aPictureThatIsNotPackedIsMissed() {
        assertTrue(File("../assets/items-all/absorb-bulb.png").exists(), "the example is in the folder")
        assertEquals(listOf(false, false, true), listOf("absorb-bulb", "no-such-item", "power-weight").map(::packed))
    }

    @Test
    fun everyNamedIconHasAPicture() {
        val ui = File("src/commonMain/kotlin/app/pokeplan/ui")
        val icons = ui.walkTopDown().filter { it.extension == "kt" }.flatMap { f ->
            val text = f.readText()
            val found = named.findAll(text).map { m -> m.groupValues.drop(1).first { it.isNotEmpty() } } +
                if (f.name == "Me.kt") meRow.findAll(text).map { it.groupValues[1] } else emptySequence()
            found.map { f.name to it }
        }.toSet()
        assertTrue(icons.size > 10, "found only ${icons.size} icons: the pattern no longer matches the code")
        val missing = icons.filter { (_, id) ->
            !id.startsWith("mega-stone-") && !packed(id)
        }
        assertEquals(emptyList(), missing)
    }
}
