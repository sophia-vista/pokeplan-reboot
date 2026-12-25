package app.pokeplan.ui

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.CosmeticForms
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class PmdLooksTest {
    private val pmd = listOf("../assets/pmd", "assets/pmd").map(::File).first { it.isDirectory }

    private fun pairs(name: String) = File(pmd, name).readLines().filter { it.isNotBlank() }.map { it.substringBefore('\t') to it.substringAfter('\t').toInt() }

    private fun ids(name: String) = File(pmd, name).readLines().filter { it.isNotBlank() }.map { it.substringBefore('\t').toInt() }.toSet()

    private val formIds = Dex.forms.map { it.id }.toSet()

    private val sheets = ids("pmd.tsv")
    private val faces = ids("portraits/portraits.tsv")

    @Test
    fun everyListedVariantIsAKnownLookWithItsFiles() {
        val listed = pairs("variants.tsv")
        assertEquals(listed.size, listed.map { it.first }.toSet().size, "one row for each look")
        val known = CosmeticForms.species.flatMap { id -> CosmeticForms.variants(id).map { CosmeticForms.artKey(id, it) } }.toSet() + "493-unknown"
        for ((key, id) in listed) {
            assertTrue(key in known, "$key is a cosmetic look")
            val species = key.substringBefore('-').toInt()
            assertTrue(id == species || (id >= 30000 && id !in formIds), "$key has its own id, not a form's: $id")
            assertTrue(id in sheets || id in faces, "$key has a sheet or a portrait")
            if (id in sheets) assertTrue(File(pmd, "$id.png").isFile, "$key has its idle sheet")
            if (id in faces) assertTrue(File(pmd, "portraits/$id.png").isFile, "$key has its portrait")
        }
    }

    @Test
    fun aStandInPointsAtArtAndHasNoneOfItsOwn() {
        for ((form, art) in pairs("standins.tsv")) {
            val id = form.toInt()
            assertTrue(id in formIds, "$id is a form")
            assertTrue(id !in sheets && id !in faces, "$id has no art of its own")
            assertTrue(art in sheets || art in faces, "$art has art for $id")
        }
    }

    @Test
    fun ownTempoRockruffIsDrawnAsRockruff() = runBlocking {
        val all = animations()
        assertEquals("pmd/744", all.getValue(10151).sheetName(false))
        assertEquals("pmd/744-shiny", all.getValue(10151).sheetName(true))
        assertNull(look(10151, false, null).still)
    }

    @Test
    fun aCosmeticLookUsesItsOwnSheetAndKeepsItsShinyStillWhenNoneWasDrawn() = runBlocking {
        val ids = variantIds()
        assertEquals(Look(ids.getValue("201-b"), null), look(201, true, "201-b"))
        val cream = "869-ruby-cream-love-sweet"
        assertEquals(Look(ids.getValue(cream), null), look(869, false, cream))
        assertEquals(Look(869, cream), look(869, true, cream))
        assertEquals(Look(676, "676-dandy"), look(676, false, "676-dandy"))
    }
}
