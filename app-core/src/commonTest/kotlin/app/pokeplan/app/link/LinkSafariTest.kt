package app.pokeplan.app.link

import app.pokeplan.app.testing.FakeClock
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.SafariRules
import app.pokeplan.link.LinkRules
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LinkSafariTest {

    private val utc = TimeZone.UTC
    private val start = LocalDateTime(2026, 11, 7, 18, 0).toInstant(utc).toEpochMilliseconds()

    private class Setup(val game: GameStore, val link: LinkStore, val clock: FakeClock)

    private fun setup(): Setup {
        val clock = FakeClock(start)
        val game = GameStore(MemoryStorage(), clock, utc, Random(7))
        game.start("Sophia", 25)
        return Setup(game, LinkStore(MemoryStorage(), clock, game, utc, rng = Random(3)), clock)
    }

    private fun LinkStore.people(n: Int) = (1..n).map { addPerson("Person $it", phone = "1", organization = "Org", category = "Friends").record!! }

    @Test
    fun aSafariIsSeededByTheOpaqueIdAlone() {
        val s = setup()
        val ana = s.link.addPerson("Ana", phone = "1", organization = "Org", category = "Friends").record!!
        val again = s.link.safariPool(ana.id)
        assertEquals(again, s.link.safariPool(ana.id))
        assertEquals(SafariRules.BASE_SLOTS, again.size)
        s.link.updatePerson(ana.copy(name = "Someone Else", organization = "Elsewhere"))
        assertEquals(again, s.link.safariPool(ana.id))
        assertFalse(LinkRules.safariRef(ana.id).contains(ana.id))
    }

    @Test
    fun morePeopleUnlockMoreSlotsWithoutReshufflingAndTheCountIsCapped() {
        val s = setup()
        val ana = s.link.addPerson("Ana", phone = "1", organization = "Org", category = "Friends").record!!
        val before = s.link.safariPool(ana.id)
        s.link.people(SafariRules.PEOPLE_PER_SLOT)
        val wider = s.link.safariPool(ana.id)
        assertEquals(SafariRules.BASE_SLOTS + 1, wider.size)
        assertEquals(before, wider.take(before.size))
        s.link.people(60)
        assertEquals(SafariRules.slots(SafariRules.PEOPLE_CAP), s.link.safariPool(ana.id).size)
        assertTrue(s.link.safariPool(ana.id).size <= SafariRules.MAX_SLOTS)
        assertEquals(SafariRules.PEOPLE_CAP, LinkRules.SAFARI_PEOPLE_CAP)
    }

    @Test
    fun theMeCardDoesNotWidenSafaris() {
        val s = setup()
        s.link.addPerson("Ana", phone = "1", organization = "Org", category = "Friends")
        val spread = LinkRules.safariSpread(s.link.data)
        s.link.createMe("Sophia")
        assertEquals(spread, LinkRules.safariSpread(s.link.data))
    }

    @Test
    fun aVisitCatchesOnePokemonOncePerPersonPerDayAndPaysNothingElse() {
        val s = setup()
        val ana = s.link.addPerson("Ana", phone = "1", organization = "Org", category = "Friends").record!!
        val coins = s.game.data.player.coins
        val owned = s.game.data.player.pokemon.size
        val out = assertNotNull(s.link.visitSafari(ana.id))
        assertEquals(1, out.filterIsInstance<Reward.Hatched>().size)
        assertEquals(owned + 1, s.game.data.player.pokemon.size)
        assertEquals(coins, s.game.data.player.coins)
        assertEquals(app.pokeplan.app.Origin.How.SAFARI, s.game.data.origins[out.filterIsInstance<Reward.Hatched>().single().pokemon.id]?.how)
        assertTrue(s.link.safariToday(ana.id).visited)
        assertNull(s.link.visitSafari(ana.id))
        s.clock.advanceDays(1)
        assertFalse(s.link.safariToday(ana.id).visited)
        assertNotNull(s.link.visitSafari(ana.id))
    }

    @Test
    fun everyPersonPaysOneVisitADayWithNoTotalLimit() {
        val s = setup()
        val people = s.link.people(8)
        val caught = people.count { s.link.visitSafari(it.id) != null }
        assertEquals(8, caught)
        assertTrue(s.link.safariToday(people.last().id).visited)
        assertNull(s.link.visitSafari(people.last().id), "the same person only once a day")
        s.clock.advanceDays(1)
        assertFalse(s.link.safariToday(people.last().id).visited)
    }

    @Test
    fun addingPeopleOrTurningTheSwitchOffPaysNothing() {
        val s = setup()
        val before = s.game.data.player.pokemon.size
        val ana = s.link.addPerson("Ana", phone = "1", organization = "Org", category = "Friends").record!!
        s.link.people(5)
        assertEquals(before, s.game.data.player.pokemon.size)
        s.link.setSafari(false)
        assertNull(s.link.visitSafari(ana.id))
        s.link.setSafari(true); s.link.setPostcardTrail(false)
        assertNull(s.link.visitSafari(ana.id))
        assertEquals(before, s.game.data.player.pokemon.size)
        assertEquals("Ana", s.link.data.people.first { it.id == ana.id }.name)
    }

    @Test
    fun theLogSaysOnlyFriendSafari() {
        val s = setup()
        val ana = s.link.addPerson("Ana Reyes", phone = "1", organization = "Org", category = "Friends").record!!
        s.link.visitSafari(ana.id)
        val entry = s.game.data.rewardLog.last()
        assertEquals(GameStore.SAFARI_SOURCE, entry.source)
        assertFalse(entry.toString().contains("Ana"))
        assertFalse(s.game.data.ledgerNotes.toString().contains("Ana"))
    }

    @Test
    fun aVisitNeverReplaysAcrossAReload() {
        val s = setup()
        val ana = s.link.addPerson("Ana", phone = "1", organization = "Org", category = "Friends").record!!
        assertNotNull(s.link.visitSafari(ana.id))
        s.game.reload()
        assertNull(s.link.visitSafari(ana.id))
    }

    @Test
    fun aSafariOpensOnlyOnceTheCardIsFilledIn() {
        val s = setup()
        val bare = s.link.addPerson("Bare Bo").record!!
        assertNull(s.link.visitSafari(bare.id), "a bare card has no Safari to visit")
        assertEquals(app.pokeplan.link.SafariGate.DETAILS_NEEDED, s.link.safariMissing(bare.id))
        s.link.addPerson("Fill Fi", phone = "1", organization = "Org", category = "Friends").record!!.let { assertNotNull(s.link.visitSafari(it.id)) }
    }
}
