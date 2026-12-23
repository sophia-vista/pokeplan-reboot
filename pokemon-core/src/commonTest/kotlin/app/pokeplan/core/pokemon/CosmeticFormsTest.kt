package app.pokeplan.core.pokemon

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CosmeticFormsTest {
    private val shellos = 422
    private val gastrodon = 423
    private val frillish = 592
    private val deerling = 585

    private fun owned(speciesId: Int, cosmetic: String?) = pokemon(speciesId).copy(cosmeticForm = cosmetic)

    @Test
    fun aVisitorsLookComesFromItsIdAndStaysTheSame() {
        assertEquals(CosmeticForms.visitorLook(Ids.UNOWN, "v3"), CosmeticForms.visitorLook(Ids.UNOWN, "v3"))
        assertTrue((1..60).map { CosmeticForms.visitorLook(Ids.UNOWN, "v$it") }.toSet().size > 5, "visitors differ")
        assertNull(CosmeticForms.visitorLook(frillish, "v3"))
    }

    @Test
    fun genderLooksAreNotVariants() {
        assertTrue(CosmeticForms.variants(frillish).isEmpty(), "Frillish's female look is a gender difference")
        assertTrue(CosmeticForms.variants(Ids.UNOWN).size == 27)
        val rng = Random(2)
        repeat(100) { assertNull(create(frillish, rng).cosmeticForm) }
    }

    @Test
    fun anEvolvedPokemonKeepsAVariantTheNewSpeciesHas() {
        val east = owned(shellos, "east").evolvedInto(gastrodon, "gastrodon")
        assertEquals("east", east.cosmeticForm)
        assertNull(owned(shellos, null).evolvedInto(gastrodon, "gastrodon").cosmeticForm)
        assertEquals("winter", owned(deerling, "winter").evolvedInto(586, "sawsbuck").cosmeticForm)
        assertNull(CosmeticForms.carryOver("east", 586), "a name the new species lacks is dropped")
    }

    @Test
    fun labelsReadAsTheGamesNameThem() {
        assertEquals("B", CosmeticForms.label(Ids.UNOWN, "b"))
        assertEquals("!", CosmeticForms.label(Ids.UNOWN, "exclamation"))
        assertEquals("A", CosmeticForms.label(Ids.UNOWN, null))
        assertEquals("West", CosmeticForms.label(shellos, null))
        assertEquals("East", CosmeticForms.label(shellos, "east"))
        assertEquals("Ruby Cream Strawberry Sweet", CosmeticForms.label(869, "ruby-cream-strawberry-sweet"))
        assertEquals("Plain", CosmeticForms.label(172, null))
    }

    @Test
    fun theSideCollectionCountsWhatIsOwnedNotWhatIsRolled() {
        val held = CosmeticForms.held(listOf(owned(Ids.UNOWN, "b"), owned(Ids.UNOWN, "b"), owned(Ids.UNOWN, null), owned(Ids.PIKACHU, null), owned(frillish, "female")))
        assertEquals(setOf(Ids.UNOWN to "b", Ids.UNOWN to null), held)
        assertTrue(CosmeticForms.total > 200, "every plain form and variant: ${CosmeticForms.total}")
        assertFalse(Ids.PIKACHU in CosmeticForms.species)
        assertTrue(Ids.UNOWN in CosmeticForms.species)
    }

    @Test
    fun theArtKeyNamesTheSpeciesAndTheVariant() {
        assertEquals("201-b", CosmeticForms.artKey(owned(Ids.UNOWN, "b")))
        assertNull(CosmeticForms.artKey(owned(Ids.UNOWN, null)))
        assertNull(CosmeticForms.artKey(owned(frillish, "female")))
    }

    private fun create(speciesId: Int, rng: Random) =
        Hatching.create("x", HatchOption(speciesId, Dex.defaultForm(speciesId).identifier), 0, 0, 25, rng)
}
