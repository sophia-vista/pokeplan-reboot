package app.pokeplan.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A menu or section icon is a real item sprite: a name with no picture draws nothing and leaves a gap (Gear's "star" and "clock", 0.381.2). */
class ItemIconAssetsTest {
    private val named = Regex("""\b(?:SectionLabel|EmptyState|ItemIcon)\([^\n]*?icon = "([a-z0-9-]+)"|\bItemIcon\("([a-z0-9-]+)"""")
    private val meRow = Regex("""\b[A-Z_]+\("[^"]+", "([a-z0-9-]+)"\)""")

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
            !id.startsWith("mega-stone-") && listOf("items", "items-all", "pmd-items").none { File("../assets/$it/$id.png").exists() }
        }
        assertEquals(emptyList(), missing)
    }
}
