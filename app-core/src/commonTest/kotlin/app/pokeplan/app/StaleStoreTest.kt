package app.pokeplan.app

import app.pokeplan.app.plan.acceptQuest
import app.pokeplan.app.plan.claimQuest
import app.pokeplan.app.plan.claimWelcomeBack
import app.pokeplan.app.plan.completeMiniQuest
import app.pokeplan.app.plan.deleteCountdown
import app.pokeplan.app.plan.miniQuests
import app.pokeplan.app.plan.questReady
import app.pokeplan.app.plan.saveCountdown
import app.pokeplan.app.plan.settleGifts
import app.pokeplan.app.plan.toggleRestDay
import app.pokeplan.app.quest.Quests
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Region
import app.pokeplan.core.life.Encounter
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.core.pokemon.ItemUse
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.BaseKind
import app.pokeplan.core.reward.BefriendEvent
import app.pokeplan.core.reward.CareEvent
import app.pokeplan.core.reward.CareKind
import app.pokeplan.core.reward.HealEvent
import app.pokeplan.core.reward.HealKind
import app.pokeplan.core.reward.LinkEvent
import app.pokeplan.core.reward.LinkMoment
import app.pokeplan.core.reward.MintEvent
import app.pokeplan.core.reward.MintKind
import app.pokeplan.core.reward.Outbreak
import app.pokeplan.core.reward.OutbreakOption
import app.pokeplan.core.reward.SafariEvent
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StaleStoreTest {
    private val clock = FakeClock()

    private class Two(val stale: GameStore, val other: GameStore)

    private fun two(name: String): Two {
        val storage = MemoryStorage(shareKey = "stale-store-$name")
        val first = GameStore(storage, clock, TimeZone.UTC, Random(1))
        first.start("Red", 25)
        val stale = GameStore(storage, clock, TimeZone.UTC, Random(2))
        val other = GameStore(storage, clock, TimeZone.UTC, Random(3))
        return Two(stale, other)
    }

    private fun Two.otherGrants() = other.grant("potion-marker", 1)

    private fun Two.assertKept() = assertEquals(1, stale.data.player.inventory["potion-marker"])

    private fun GameStore.mine(): OwnedPokemon = data.player.pokemon.first()

    private fun GameStore.named(id: String) = data.player.pokemon.first { it.id == id }

    private fun care(id: Int, kind: CareKind = CareKind.ROUTINE) = CareEvent(kind, clock.millis + id)

    @Test
    fun careKeepsAnotherWritersChange() {
        val t = two("care")
        t.otherGrants()
        assertNotNull(t.stale.care(care(1)))
        t.assertKept()
    }

    @Test
    fun carePlayKeepsAnotherWritersChange() {
        val t = two("play")
        t.otherGrants()
        assertNotNull(t.stale.care(care(1, CareKind.PLAY)))
        t.assertKept()
    }

    @Test
    fun healPaysAnEventOnce() {
        val t = two("heal")
        val event = HealEvent("h1", HealKind.ACTIVITY, clock.millis, "r")
        assertNotNull(t.other.heal(event))
        t.otherGrants()
        assertNull(t.stale.heal(event))
        t.assertKept()
        assertNotNull(t.stale.heal(event.copy(id = "h2")))
        t.assertKept()
    }

    @Test
    fun basePaysAnEventOnce() {
        val t = two("base")
        val event = BaseEvent("b1", BaseKind.CHORE, clock.millis, "r")
        assertNotNull(t.other.base(event))
        assertNull(t.stale.base(event))
        t.otherGrants()
        assertNotNull(t.stale.base(event.copy(id = "b2")))
        t.assertKept()
    }

    @Test
    fun linkPaysAnEventOnce() {
        val t = two("link")
        val event = LinkEvent("l1", LinkMoment.MEMORY, clock.millis, "r")
        assertNotNull(t.other.link(event))
        assertNull(t.stale.link(event))
        t.otherGrants()
        assertNotNull(t.stale.link(event.copy(id = "l2")))
        t.assertKept()
    }

    @Test
    fun mintPaysAnEventOnce() {
        val t = two("mint")
        val event = MintEvent("m1", MintKind.RECONCILED, clock.millis, "r")
        assertNotNull(t.other.mint(event))
        t.otherGrants()
        assertNull(t.stale.mint(event))
        t.assertKept()
    }

    @Test
    fun safariPaysAVisitOnce() {
        val t = two("safari")
        val event = SafariEvent("s1", clock.millis, "person", 1)
        assertNotNull(t.other.safari(event))
        assertNull(t.stale.safari(event))
        t.otherGrants()
        assertNotNull(t.stale.safari(event.copy(id = "s2")))
        t.assertKept()
    }

    @Test
    fun befriendKeepsAnotherWritersChange() {
        val t = two("befriend")
        t.otherGrants()
        assertNotNull(t.stale.befriend(BefriendEvent(16, Dex.defaultForm(16).identifier, "v1", clock.millis)))
        t.assertKept()
    }

    @Test
    fun anEncounterIsMetOnce() {
        val t = two("meet")
        val option = OutbreakOption(16, Dex.defaultForm(16).identifier)
        val encounters = listOf("e1", "e2").map { Encounter(it, PokemonMethod.UNOWN, listOf(option), clock.millis) }
        t.other.update { it.copy(encounters = encounters) }
        t.stale.sync()
        assertNotNull(t.other.meet("e1", 16))
        assertNull(t.stale.meet("e1", 16))
        t.otherGrants()
        assertNotNull(t.stale.meet("e2", 16))
        t.assertKept()
    }

    @Test
    fun anOutbreakIsClaimedOnce() {
        val t = two("outbreak")
        val option = OutbreakOption(16, Dex.defaultForm(16).identifier)
        val outbreaks = listOf("o1", "o2").map { Outbreak(it, Region.MINT, listOf(option), 1, clock.millis) }
        t.other.update { it.copy(outbreaks = outbreaks) }
        t.stale.sync()
        assertNotNull(t.other.claimOutbreak("o1", 16))
        assertNull(t.stale.claimOutbreak("o1", 16))
        t.otherGrants()
        assertNotNull(t.stale.claimOutbreak("o2", 16))
        t.assertKept()
    }

    @Test
    fun aTutorialEggComesOnce() {
        val t = two("tutorial")
        assertNotNull(t.other.completeTutorial(Tutorials.CARE_BREATH))
        assertNull(t.stale.completeTutorial(Tutorials.CARE_BREATH))
        t.otherGrants()
        assertNotNull(t.stale.completeTutorial(Tutorials.HEAL_WALK))
        t.assertKept()
    }

    @Test
    fun aTownFindIsCollectedOnce() {
        val t = two("town")
        while (t.stale.townFinds().all { it == null }) clock.advanceDays(1)
        val index = t.stale.townFinds().indexOfFirst { it != null }
        assertNotNull(t.other.collectTownFind(index))
        assertNull(t.stale.collectTownFind(index))
    }

    @Test
    fun theMartSpendsOnlyTheCoinsThereAre() {
        val t = two("mart")
        t.other.update { it.copy(player = it.player.copy(coins = 100_000)) }
        t.stale.sync()
        t.other.update { it.copy(player = it.player.copy(coins = 0)) }
        assertEquals(0, t.stale.martBuy(Items.RARE_CANDY, 1))
        assertEquals(0, t.stale.data.player.coins)
    }

    @Test
    fun aMiniQuestIsPaidOnce() {
        val t = two("mini")
        val id = t.stale.miniQuests().first().id
        assertTrue(t.other.completeMiniQuest(id))
        assertFalse(t.stale.completeMiniQuest(id))
    }

    @Test
    fun theWelcomeBackGiftComesOnce() {
        val t = two("welcome")
        val long = t.other.streakDay.plus(DatePeriod(days = -20))
        t.other.update { it.copy(activeDays = setOf(long)) }
        t.stale.sync()
        assertEquals(2, t.other.claimWelcomeBack().size)
        assertTrue(t.stale.claimWelcomeBack().isEmpty())
    }

    @Test
    fun aRestDayKeepsTheOneAnotherWriterAdded() {
        val t = two("rest")
        val first = t.stale.streakDay.plus(DatePeriod(days = 1))
        val second = t.stale.streakDay.plus(DatePeriod(days = 2))
        assertTrue(t.other.toggleRestDay(first))
        assertTrue(t.stale.toggleRestDay(second))
        assertEquals(setOf<LocalDate>(first, second), t.stale.data.restDays)
    }

    @Test
    fun noMoreQuestsAreAcceptedThanAllowed() {
        val t = two("accept")
        t.other.update { it.copy(player = it.player.copy(trainerPoints = 1_000_000)) }
        t.stale.sync()
        val open = Quests.all.filter { Quests.lockedReason(it, t.stale.data) == null }.take(Quests.MAX_ACTIVE + 1)
        assertEquals(Quests.MAX_ACTIVE + 1, open.size)
        open.take(Quests.MAX_ACTIVE).forEach { assertTrue(t.other.acceptQuest(it.id)) }
        assertFalse(t.stale.acceptQuest(open.last().id))
    }

    @Test
    fun aQuestIsClaimedOnce() {
        val t = two("claim")
        t.other.update { it.copy(player = it.player.copy(trainerPoints = 1_000_000)) }
        t.stale.sync()
        val open = Quests.all.filter { Quests.lockedReason(it, t.stale.data) == null }
        val day = t.stale.streakDay
        val things = listOf("plan:task", "care:routine", "heal:activity", "mint:logged", "home:chore", "link:memory").associateWith { 500 }
        val ready = open.firstOrNull { quest ->
            t.other.update { d ->
                d.copy(
                    quests = mapOf(quest.id to QuestState(clock.millis)),
                    lifeDays = (0..200).associate { day.plus(DatePeriod(days = it)) to things },
                    activeDays = (0..200).map { day.plus(DatePeriod(days = it)) }.toSet(),
                )
            }
            t.stale.sync()
            t.stale.questReady(quest)
        }
        assertNotNull(ready)
        assertNotNull(t.other.claimQuest(ready.id))
        assertNull(t.stale.claimQuest(ready.id))
    }

    @Test
    fun aDeletedCountdownIsNotSettledBack() {
        val t = two("gifts")
        val ahead = t.other.streakDay.plus(DatePeriod(days = 30))
        t.other.saveCountdown(null, "Trip", ahead, 0, null, false)
        t.stale.sync()
        t.other.deleteCountdown(t.stale.data.dayCounts.single().id)
        t.stale.settleGifts()
        assertTrue(t.stale.data.countdowns.isEmpty())
    }

    @Test
    fun transferringReturnsTheItemGivenMeanwhile() {
        val t = two("transfer")
        val one = t.other.grantPokemon(16, "Test")
        val two = t.other.grantPokemon(19, "Test")
        val three = t.other.grantPokemon(10, "Test")
        t.other.grant("leftovers", 2)
        t.stale.sync()
        assertTrue(t.other.holdItem(one.id, "leftovers"))
        assertTrue(t.stale.transfer(one.id))
        assertEquals(2, t.stale.data.player.inventory["leftovers"])
        t.otherGrants()
        assertEquals(2, t.stale.transferMany(listOf(two.id, three.id)))
        t.assertKept()
    }

    @Test
    fun renamingKeepsAFeedMadeMeanwhile() {
        val t = two("rename")
        val id = t.stale.mine().id
        t.other.grant(Items.RARE_CANDY, 5)
        assertTrue(t.other.feedRareCandy(id, 5) > 0)
        val fed = t.other.named(id)
        t.stale.rename(id, "Sparky")
        assertEquals(fed.level, t.stale.named(id).level)
        assertEquals("Sparky", t.stale.named(id).nickname)
    }

    @Test
    fun feedingKeepsANameGivenMeanwhile() {
        val t = two("feed")
        val id = t.stale.mine().id
        t.other.grant(Items.RARE_CANDY, 5)
        t.stale.sync()
        t.other.rename(id, "Sparky")
        assertEquals(1, t.stale.feedRareCandy(id))
        assertEquals("Sparky", t.stale.named(id).nickname)
    }

    @Test
    fun aFullPartyTakesNoOneElse() {
        val t = two("party")
        val more = (1..OwnedPokemon.PARTY_SIZE + 1).map { t.other.grantPokemon(16, "Test").id }
        t.stale.sync()
        more.take(OwnedPokemon.PARTY_SIZE).forEach { assertTrue(t.other.setInParty(it, true, PartyIds.CARE)) }
        assertFalse(t.stale.setInParty(more.last(), true, PartyIds.CARE))
        assertEquals(OwnedPokemon.PARTY_SIZE, t.stale.data.player.partyOf(PartyIds.CARE).size)
    }

    @Test
    fun walkingCountsFromTheReadingAnotherWriterMade() {
        val t = two("steps")
        val id = t.other.grantPokemon(133, "Test").id
        t.stale.sync()
        val option = t.stale.evolutionOptions(id).first()
        t.other.stepReading(id, option, 100)
        assertEquals(50, t.stale.stepReading(id, option, 150))
    }

    @Test
    fun evolvingKeepsANameGivenMeanwhile() {
        val t = two("evolve")
        val id = t.other.grantPokemon(133, "Test").id
        t.other.grant("water-stone", 1)
        t.stale.sync()
        val option = t.stale.evolutionOptions(id).first { it.available }
        t.other.rename(id, "Splash")
        t.stale.evolve(id, option)
        assertEquals("Splash", t.stale.named(id).nickname)
        assertEquals(134, t.stale.named(id).speciesId)
    }

    @Test
    fun pettingKeepsANameGivenMeanwhile() {
        val t = two("pet")
        val id = t.stale.mine().id
        t.other.rename(id, "Sparky")
        assertTrue(t.stale.pet(id) > 0)
        assertEquals("Sparky", t.stale.named(id).nickname)
    }

    @Test
    fun holdingAndTakingKeepANameGivenMeanwhile() {
        val t = two("hold")
        val id = t.stale.mine().id
        t.other.grant("leftovers", 1)
        t.stale.sync()
        t.other.rename(id, "Sparky")
        assertTrue(t.stale.holdItem(id, "leftovers"))
        assertEquals("Sparky", t.stale.named(id).nickname)
        t.other.rename(id, "Bolt")
        assertTrue(t.stale.takeItem(id))
        assertEquals("Bolt", t.stale.named(id).nickname)
    }

    @Test
    fun usingAnItemKeepsANameGivenMeanwhile() {
        val t = two("use")
        val id = t.stale.mine().id
        val vitamin = Items.vitamins.keys.first()
        t.other.grant(vitamin, 1)
        t.stale.sync()
        t.other.rename(id, "Sparky")
        assertTrue(t.stale.useItem(ItemUse.Plain(vitamin), id))
        assertEquals("Sparky", t.stale.named(id).nickname)
    }

    @Test
    fun aBerrySpentMeanwhileCannotBeSpentAgain() {
        val t = two("berry")
        val berry = Items.berry(Items.flavors.values.first())
        t.other.grant(berry, 1)
        t.stale.sync()
        assertTrue(t.other.spendBerry(berry))
        assertFalse(t.stale.spendBerry(berry))
    }

    @Test
    fun aNoteDayCountsOnce() {
        val t = two("note")
        t.other.wrote(clock.millis)
        val progress = t.other.methodProgress(PokemonMethod.UNOWN)
        t.stale.wrote(clock.millis)
        assertEquals(progress, t.stale.methodProgress(PokemonMethod.UNOWN))
    }

    @Test
    fun aRecipeCountsOnceADay() {
        val t = two("cook")
        t.other.baseCooked("soup")
        val progress = t.other.methodProgress(PokemonMethod.POKEBLOCK)
        t.stale.baseCooked("soup")
        assertEquals(progress, t.stale.methodProgress(PokemonMethod.POKEBLOCK))
    }

    @Test
    fun aRestockCountsOnceADay() {
        val t = two("restock")
        t.other.baseRestocked()
        t.stale.baseRestocked()
        assertEquals(1, t.stale.rockDays())
    }

    @Test
    fun seedingTheHouseKeepsPointsAlreadyThere() {
        val t = two("seed")
        t.other.grantHouse(50, emptyList(), null)
        t.stale.seedHouse(10)
        assertEquals(50, t.stale.housePoints())
    }

    @Test
    fun choosingAHouseKeepsTheOnesAlreadyOwned() {
        val t = two("house")
        t.other.grantHouse(100_000, listOf("eevee"), "eevee")
        t.stale.sync()
        t.other.grantHouse(100_000, listOf("eevee", "mudkip"), "eevee")
        assertTrue(t.stale.chooseHouse("eevee"))
        assertEquals(listOf("eevee", "mudkip"), t.stale.data.houses)
    }

    @Test
    fun teamGrowthKeepsATeamAnotherWriterStarted() {
        val t = two("teams")
        val today = t.stale.today
        val a = t.other.grantPokemon(16, "Test").id
        val b = t.other.grantPokemon(19, "Test").id
        val c = t.other.grantPokemon(10, "Test").id
        assertTrue(t.other.joinTeam("a", a, today))
        t.stale.sync()
        assertTrue(t.other.joinTeam("b", b, today))
        t.stale.growTeams(setOf("a"), false, today.plus(DatePeriod(days = 1))) { _, _, _ -> emptyList() }
        assertEquals(setOf("a", "b"), t.stale.data.teamGrowth.keys)
        assertTrue(t.other.joinTeam("c", c, today))
        t.stale.teamMemory(listOf("a"), today.plus(DatePeriod(days = 2)))
        assertEquals(setOf("a", "b", "c"), t.stale.data.teamGrowth.keys)
    }

    @Test
    fun droppingATeamSendsMembersWhoJoinedMeanwhileToThePc() {
        val t = two("drop")
        val today = t.stale.today
        val a = t.other.grantPokemon(16, "Test").id
        val b = t.other.grantPokemon(19, "Test").id
        assertTrue(t.other.joinTeam("a", a, today))
        t.stale.sync()
        assertTrue(t.other.joinTeam("a", b, today))
        t.stale.dropTeams(listOf("a"))
        assertTrue(t.stale.data.player.partyOf(PartyIds.person("a")).isEmpty())
        assertTrue(t.stale.data.teamGrowth.isEmpty())
    }
}
