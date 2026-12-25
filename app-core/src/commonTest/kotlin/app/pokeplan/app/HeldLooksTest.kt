package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.worldAssign
import app.pokeplan.app.world.worldStart
import app.pokeplan.core.pokemon.CosmeticForms
import kotlin.random.Random
import kotlinx.datetime.TimeZone
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.ItemCategory
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.PerkBucket
import app.pokeplan.core.pokemon.Perks
import app.pokeplan.world.Cloaks
import app.pokeplan.world.KecleonShop
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HeldLooksTest {
    private val store = GameStore(MemoryStorage(), FakeClock(1_700_000_000_000L), TimeZone.UTC, Random(5)).also { it.start("Ash", 25) }

    private fun owned(id: String) = store.data.player.pokemon.first { it.id == id }

    private fun give(item: String) = store.update { it.copy(player = it.player.copy(inventory = it.player.inventory.add(item))) }

    @Test
    fun aPlateChangesArceusOnlyWhileHeld() {
        val arceus = store.grantPokemon(493, "test")
        assertNull(arceus.cosmeticForm)
        give("flame-plate")
        assertTrue(store.holdItem(arceus.id, "flame-plate"))
        assertEquals("493-fire", CosmeticForms.artKey(owned(arceus.id)))
        assertTrue((493 to "fire") in CosmeticForms.held(store.data.player.pokemon))
        assertTrue(store.takeItem(arceus.id))
        assertNull(CosmeticForms.artKey(owned(arceus.id)))
    }

    @Test
    fun anOwnedLookStaysAndAMemoryOnlyCoversIt() {
        val silvally = store.grantPokemon(773, "test").copy(cosmeticForm = "dark")
        assertEquals("water", CosmeticForms.shown(silvally.copy(heldItem = "water-memory")))
        assertEquals("dark", CosmeticForms.shown(silvally.copy(heldItem = "flame-plate")))
        assertEquals("dark", CosmeticForms.shown(silvally))
    }

    @Test
    fun heldFormsAreTheFormShown() {
        val charizard = store.grantPokemon(6, "test")
        val stone = Items.megaStone("charizard-mega-x")
        assertEquals("charizard-mega-x", charizard.copy(heldItem = stone).shownForm.identifier)
        assertEquals("charizard-gmax", charizard.copy(heldItem = Items.DYNAMAX_BAND).shownForm.identifier)
        assertEquals("charizard", charizard.shownForm.identifier)
        val giratina = store.grantPokemon(487, "test")
        give("griseous-orb")
        assertTrue(store.holdItem(giratina.id, "griseous-orb"))
        assertEquals("giratina-origin", owned(giratina.id).shownForm.identifier)
    }

    @Test
    fun aGuardianHoldsAnItemAndALegendaryLeadGetsItsPerk() {
        val lugia = store.grantPokemon(249, "test")
        assertTrue(store.slotGuardian(lugia.id, PartyIds.PLAN))
        give("amulet-coin")
        assertTrue(store.holdItem(lugia.id, "amulet-coin"))
        assertEquals("amulet-coin", owned(lugia.id).heldItem)
        val led = Perks.total(owned(lugia.id))[PerkBucket.COINS]
        assertTrue(led > Perks.total(owned(lugia.id).withHeldItem(null))[PerkBucket.COINS])
    }

    @Test
    fun burmyTakesTheCloakOfThePlaceItIsSentTo() {
        val burmy = store.grantPokemon(412, "test")
        assertNull(burmy.cosmeticForm)
        assertTrue(store.worldAssign(1, listOf(burmy.id)))
        assertTrue(store.worldStart(1, "tiny-woods"))
        assertNull(owned(burmy.id).cosmeticForm)
        assertEquals("sandy", Cloaks.of("thunderwave-cave"))
        assertEquals("trash", Cloaks.of("power-plant"))
        assertNull(Cloaks.of("tiny-woods"))
    }

    @Test
    fun mothimHasOneLookAndRandomFormsAreGone() {
        repeat(20) {
            for (species in listOf(412, 414, 493, 773)) assertNull(store.grantPokemon(species, "test").cosmeticForm)
        }
        assertTrue(CosmeticForms.variants(414).isEmpty())
        assertNull(CosmeticForms.carryOver("sandy", 414))
    }

    @Test
    fun everyPlateAndMemoryIsSoldAndHoldable() {
        assertEquals(34, CosmeticForms.items.size)
        for (item in CosmeticForms.items) {
            assertTrue(KecleonShop.formItems.any { it.itemId == item }, item)
            assertTrue(Items.holdable(item), item)
            assertEquals(ItemCategory.FORM, Items.category(item))
        }
    }
}
