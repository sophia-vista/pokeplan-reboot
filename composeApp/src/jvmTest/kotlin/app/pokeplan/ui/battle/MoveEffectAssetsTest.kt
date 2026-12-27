package app.pokeplan.ui.battle

import app.pokeplan.core.dex.Dex
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MoveEffectAssetsTest {
    private val folder = File("../assets/move-fx")

    private fun rows(name: String) = File(folder, name).readLines().filter { it.isNotBlank() }.map { it.split('\t') }

    @Test
    fun everyMoveNamesEffectsThatAreThere() {
        val strips = rows("fx.tsv").associateBy { it[0] }
        strips.values.forEach { row ->
            assertEquals(row[3].toInt(), row[4].split(',').size, row[0])
            assertTrue(File(folder, "${row[0]}.png").isFile, row[0])
        }
        rows("moves.tsv").forEach { row ->
            assertNotNull(Dex.move(row[0].toInt()), row[0])
            row[2].split(',').forEach { assertTrue(it in strips, "${row[0]} $it") }
        }
    }
}
