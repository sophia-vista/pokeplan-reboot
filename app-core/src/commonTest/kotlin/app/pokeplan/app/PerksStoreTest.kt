package app.pokeplan.app

import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.ItemUse
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Nature
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PerkBucket
import app.pokeplan.core.pokemon.PerkSource
import app.pokeplan.core.pokemon.Stat
import app.pokeplan.core.pokemon.StatCalculator
import app.pokeplan.core.reward.Reward
import app.pokeplan.plan.FocusEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage

class PerksStoreTest {

    private val utc = TimeZone.UTC
    private val start = LocalDateTime(2026, 10, 19, 9, 0).toInstant(utc).toEpochMilliseconds()
    private val storage = MemoryStorage()
    private val clock = FakeClock(start)
    private val s = GameStore(storage, clock, utc, Random(7)).also {
        it.start("Sophia", 25)
        it.setInParty(it.data.player.buddyId!!, true)
    }

    private fun edit(change: (AppData) -> AppData) {
        storage.save(GameStore.json.encodeToString(AppData.serializer(), change(s.data)))
        s.reload()
    }

    private fun editBuddy(change: (OwnedPokemon) -> OwnedPokemon) = edit { d ->
        d.copy(player = d.player.copy(pokemon = d.player.pokemon.map { if (it.id == d.player.planLeadId) change(it) else it }))
    }

    private fun give(item: String, n: Int = 1) = edit { d -> d.copy(player = d.player.copy(inventory = d.player.inventory.add(item, n))) }

    private val buddy get() = s.data.player.planLead!!

    @Test
    fun aHeldItemLeavesTheBagAndComesBack() {
        give("lucky-egg")
        assertTrue(s.holdItem(buddy.id, "lucky-egg"))
        assertEquals("lucky-egg", buddy.heldItem)
        assertEquals(0, s.data.player.inventory["lucky-egg"])
        assertTrue(s.perkSources.any { it.kind == PerkSource.Kind.HELD_ITEM && it.bucket == PerkBucket.CANDY_YIELD })

        give("amulet-coin")
        assertTrue(s.holdItem(buddy.id, "amulet-coin"))
        assertEquals("amulet-coin", buddy.heldItem)
        assertEquals(1, s.data.player.inventory["lucky-egg"], "the swapped-out item goes back to the bag")

        s.takeItem(buddy.id)
        assertNull(buddy.heldItem)
        assertEquals(1, s.data.player.inventory["amulet-coin"])
    }

    @Test
    fun onlyHoldableItemsCanBeHeld() {
        give("protein")
        assertFalse(s.holdItem(buddy.id, "protein"))
        assertFalse(s.holdItem(buddy.id, "lucky-egg"), "none in the bag")
        assertTrue(Items.holdable("metal-coat"), "trade evolution items can be held")
    }

    @Test
    fun canHoldTellsWhoCanTakeAnItemBeforeTheBagIsAsked() {
        assertTrue(s.canHold(buddy.id, "lucky-egg"), "holdable, whether or not one is in the bag")
        assertFalse(s.canHold(buddy.id, "protein"), "a vitamin is used, not held")
        give("lucky-egg")
        s.holdItem(buddy.id, "lucky-egg")
        assertFalse(s.canHold(buddy.id, "lucky-egg"), "already holding it")
        assertFalse(s.canHold("nobody", "lucky-egg"))
    }

    @Test
    fun usingAnItemCanBeTakenBack() {
        editBuddy { it.withIv(Stat.SPEED, 3) }
        give(Items.BOTTLE_CAP)
        val before = buddy
        assertTrue(s.useItem(ItemUse.BottleCap(Stat.SPEED), buddy.id))
        assertEquals(0, s.data.player.inventory[Items.BOTTLE_CAP])
        assertTrue(s.undoItemUse(Items.BOTTLE_CAP, before))
        assertEquals(1, s.data.player.inventory[Items.BOTTLE_CAP])
        assertEquals(3, buddy.ivs[Stat.SPEED])
    }

    @Test
    fun undoingAnItemKeepsCandiesFedAfterIt() {
        give("protein"); give(Items.RARE_CANDY, 3)
        val before = buddy
        assertTrue(s.useItem("protein", buddy.id))
        assertTrue(s.feedRareCandy(buddy.id) > 0)
        val fed = buddy
        assertFalse(s.undoItemUse("protein", before), "the Pokémon changed since, so the undo is refused")
        assertEquals(fed, buddy)
        assertEquals(0, s.data.player.inventory["protein"])
    }

    @Test
    fun undoingAnItemDoesNotDuplicateAHeldItemSwappedAfterIt() {
        give("leftovers"); give("lucky-egg"); give("protein")
        assertTrue(s.holdItem(buddy.id, "leftovers"))
        val before = buddy
        assertTrue(s.useItem("protein", buddy.id))
        assertTrue(s.holdItem(buddy.id, "lucky-egg"))
        assertFalse(s.undoItemUse("protein", before))
        assertEquals("lucky-egg", buddy.heldItem)
        assertEquals(1, s.data.player.inventory["leftovers"])
        assertEquals(0, s.data.player.inventory["lucky-egg"])
    }

    @Test
    fun anItemUseIsTakenBackOnlyOnce() {
        give("protein", 2)
        val first = buddy
        assertTrue(s.useItem("protein", buddy.id))
        val second = buddy
        assertTrue(s.useItem("protein", buddy.id))
        assertFalse(s.undoItemUse("protein", first), "only the latest use can be taken back")
        assertTrue(s.undoItemUse("protein", second))
        assertFalse(s.undoItemUse("protein", second), "a second tap does nothing")
        assertEquals(1, s.data.player.inventory["protein"])
        assertEquals(second, buddy)
    }

    @Test
    fun aBottleCapAndAMintNeedAChoice() {
        editBuddy { it.withIv(Stat.SPEED, 3) }
        give(Items.BOTTLE_CAP); give(Items.NATURE_MINT)
        assertFalse(s.useItem(Items.BOTTLE_CAP, buddy.id), "without a stat it does nothing")
        assertTrue(s.useItem(ItemUse.BottleCap(Stat.SPEED), buddy.id))
        assertEquals(StatCalculator.MAX_IV, buddy.ivs[Stat.SPEED])
        give(Items.BOTTLE_CAP)
        assertFalse(s.useItem(ItemUse.BottleCap(Stat.SPEED), buddy.id), "a perfect IV keeps the cap in the bag")
        assertEquals(1, s.data.player.inventory[Items.BOTTLE_CAP])
        assertFalse(s.useItem(ItemUse.NatureMint(buddy.nature), buddy.id), "the nature it has already")
        val other = Nature.entries.first { it != buddy.nature }
        assertTrue(s.useItem(ItemUse.NatureMint(other), buddy.id))
        assertEquals(other, buddy.nature)
        assertEquals(0, s.data.player.inventory[Items.NATURE_MINT])
    }

    @Test
    fun magicGuardHatchesAFailedSessionOnceAWeek() {
        editBuddy { it.withAbility("Magic Guard") }
        val before = s.data.player.pokemon.size
        s.startFocus(25, deepFocus = false)
        clock.advance(10 * 60_000L)
        s.focusEvent(FocusEvent.GaveUp)
        assertEquals(before + 1, s.data.player.pokemon.size, "the egg hatched anyway")
        assertTrue(s.data.lastFocusEnd!!.guarded)
        assertFalse(s.data.focusHistory.last().completed)
        assertTrue(s.data.rewardLog.last().rewards.any { it is Reward.Hatched })

        s.dismissFocusEnd()
        s.startFocus(25, deepFocus = false)
        clock.advance(10 * 60_000L)
        val second = s.focusEvent(FocusEvent.GaveUp)
        assertIs<FocusResult.Failed>(second, "only once a week")
        assertEquals(before + 1, s.data.player.pokemon.size)
    }

    @Test
    fun magicGuardNeedsTheMinimumEggTime() {
        editBuddy { it.withAbility("Magic Guard") }
        s.startFocus(25, deepFocus = false)
        clock.advance(2 * 60_000L)
        assertIs<FocusResult.Failed>(s.focusEvent(FocusEvent.GaveUp))
    }

    @Test
    fun theStreakKeeperPerkForgivesASecondMissedDay() {
        val days = listOf(19, 20, 21, 24).map { LocalDate(2026, 10, it) }.toSet()
        clock.millis = LocalDateTime(2026, 10, 24, 12, 0).toInstant(utc).toEpochMilliseconds()
        edit { it.copy(activeDays = days) }
        assertEquals(1, s.streak.current, "one free miss a week: the streak restarts on Saturday")
        give("leftovers")
        s.holdItem(buddy.id, "leftovers")
        editBuddy { it.withAbility("Regenerator").withTeraType(PokemonType.WATER).copy(level = 50, friendship = 255) }
        assertEquals(1, s.perks.extraForgivenDays)
        assertEquals(4, s.streak.current)
    }
}
