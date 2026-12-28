package app.pokeplan.app.world

import app.pokeplan.core.pokemon.CandyRules
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.pokeplan.app.AppData
import app.pokeplan.app.BuddyEvent
import app.pokeplan.app.GameStore
import app.pokeplan.app.Origin
import app.pokeplan.app.Place
import app.pokeplan.app.World
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.buddyEvent
import app.pokeplan.app.grantPokemon
import app.pokeplan.app.placeOf
import app.pokeplan.app.setInParty
import app.pokeplan.app.setMoves
import app.pokeplan.app.slotGuardian

class WorldStoreTest {
    private class Clock(var millis: Long = 1_700_000_000_000L) : app.pokeplan.app.storage.Clock { override fun nowMillis() = millis }

    private fun store(clock: Clock = Clock()) = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(5)).also { it.start("Sophia", 25) }

    @Test
    fun fossilsDugBeforeTheyCouldBeRevivedReachTheBagOnce() {
        val store = store()
        val helix = app.pokeplan.world.DigFind.HELIX
        store.digCamp { it.copy(finds = mapOf(helix to 5, app.pokeplan.world.DigFind.HEART_SCALE to 2)) }
        val start = app.pokeplan.world.Underground.start(store.data.world.digProgress, 1)
        val saved = store.digSave(start.copy(haul = listOf(helix)))
        assertEquals(2, store.data.player.inventory["helix-fossil"])
        assertEquals(0, store.data.player.inventory["heart-scale"])
        store.digSave(start.copy(haul = listOf(helix)))
        store.digSave(saved)
        store.worldSettle()
        assertEquals(2, store.data.player.inventory["helix-fossil"])
        assertEquals(6, store.data.world.digProgress.finds[helix])
    }

    @Test
    fun aVisitToTheWorldAloneBackfillsOldFossils() {
        val store = store()
        store.digCamp { it.copy(finds = mapOf(app.pokeplan.world.DigFind.DINO to 3)) }
        repeat(2) { store.worldSettle() }
        assertEquals(1, store.data.player.inventory["fossilized-dino"])
    }

    @Test
    fun aGalarPokemonNeedsBothHalvesAndThePrice() {
        val store = store()
        store.update { it.copy(player = it.player.copy(coins = 2_000, inventory = it.player.inventory.add("fossilized-bird", 1))) }
        assertNull(store.worldRevivePair("fossilized-bird", "fossilized-drake"))
        store.update { it.copy(player = it.player.copy(coins = 100, inventory = it.player.inventory.add("fossilized-drake", 1))) }
        assertNull(store.worldRevivePair("fossilized-bird", "fossilized-drake"))
        store.update { it.copy(player = it.player.copy(coins = 2_000)) }
        assertEquals(880, assertNotNull(store.worldRevivePair("fossilized-bird", "fossilized-drake")).speciesId)
        assertEquals(1_500, store.data.player.coins)
        assertEquals(0, store.data.player.inventory["fossilized-bird"] + store.data.player.inventory["fossilized-drake"])
    }

    @Test
    fun theGiantWakesOnceInTheDeepSeam() {
        val store = store()
        val plates = app.pokeplan.world.DigFind.entries.filter { it.sort == app.pokeplan.world.DigSort.PLATE }.associateWith { 1 }
        store.digCamp { it.copy(finds = plates) }
        val cleared = app.pokeplan.world.Underground.dive(store.data.world.digProgress, 1, emptySet())
            .copy(wall = app.pokeplan.world.DeepSeam.GIANT_WALL, status = app.pokeplan.world.DigStatus.CLEARED)
        repeat(2) { store.digSave(cleared) }
        assertEquals(1, store.data.player.pokemon.count { it.speciesId == app.pokeplan.world.DeepSeam.GIANT })
        assertTrue(store.data.world.digProgress.giant)
    }

    @Test
    fun aTeamExploresWhileTimePassesAndItsFindsJoinTheCollection() {
        val clock = Clock()
        val store = store(clock)
        val team = listOf(store.data.player.pokemon.first().id, store.grantPokemon(25, "test").id, store.grantPokemon(74, "test").id)
        assertTrue(store.worldAssign(1, team))
        assertTrue(store.worldStart(1, "tiny-woods"))
        clock.millis += 8L * 60 * 60 * 1000
        val report = assertNotNull(store.worldSettle())
        assertTrue(report.data.xp > 0)
        repeat(20) { if (store.data.world.finds.isEmpty()) { clock.millis += 12L * 60 * 60 * 1000; store.worldSettle() } }
        assertTrue(store.data.world.xp > 0 && store.data.player.coins > 0)
        assertTrue(store.data.world.finds.isNotEmpty(), "a few days find someone")
        val before = store.data.player.pokemon.size
        val recruit = assertNotNull(store.worldRecruit(0))
        assertEquals(before + 1, store.data.player.pokemon.size)
        assertEquals(app.pokeplan.app.Origin.How.WORLD, store.data.origins[recruit.id]?.how)
        assertTrue(recruit.id in store.data.player.pokemon.map { it.id }, "the same persistent Pokémon as any other")
        assertNull(store.worldRecruit(999))
    }

    @Test
    fun aRecruitKeepsTheColourItWasMetIn() {
        val finds = (1L..100_000L).asSequence().map { app.pokeplan.world.Find(25, "tiny-woods", 1, it) }
        for (find in listOf(finds.first { it.shiny }, finds.first { !it.shiny })) {
            val store = store()
            store.update { it.copy(world = it.world.copy(finds = listOf(find))) }
            assertEquals(find.shiny, assertNotNull(store.worldRecruit(0)).isShiny)
        }
    }

    @Test
    fun aWildFindIsShinyAboutOnceInAHundredAndTwentyEight() {
        val shiny = (1L..100_000L).count { app.pokeplan.world.Find(25, "tiny-woods", 1, it).shiny }
        assertTrue(shiny in 700..1100, "$shiny")
    }

    @Test
    fun moveChoicesAreCheckedSavedAndCanGoBackToNatural() {
        val store = store()
        val id = store.data.player.pokemon.first().id
        fun mon() = store.data.player.pokemon.first { it.id == id }
        val options = app.pokeplan.core.pokemon.Moveset.learnable(mon()).map { it.identifier }
        assertTrue(options.size >= 2)
        assertTrue(mon().moves.isEmpty(), "natural until a choice is made")
        assertTrue(store.setMoves(id, options.take(2)))
        assertEquals(options.take(2), mon().activeMoves.map { it.identifier })
        assertFalse(store.setMoves(id, listOf("not-a-move")))
        assertFalse(store.setMoves("nobody", options.take(1)))
        assertEquals(options.take(2), mon().moves, "a refused choice changes nothing")
        assertTrue(store.setMoves(id, emptyList()))
        assertTrue(mon().moves.isEmpty())
    }

    @Test
    fun everyMemberOfATeamGetsTheFullExperienceForEachFloorOnce() {
        val clock = Clock()
        val store = store(clock)
        val one = store.data.player.pokemon.first().id
        val two = store.grantPokemon(25, "test").id
        val three = store.grantPokemon(74, "test").id
        val outside = store.grantPokemon(10, "test").id
        assertTrue(store.worldAssign(1, listOf(one, two, three)))
        assertTrue(store.worldStart(1, "tiny-woods"))
        fun mon(id: String) = store.data.player.pokemon.first { it.id == id }
        val before = listOf(one, two, three, outside).associateWith(::mon)
        val partner = store.data.player.pokemon.filter { it.inParty }.maxOfOrNull { it.level }
        clock.millis += 6L * 60 * 60 * 1000
        val report = assertNotNull(store.worldSettle())
        val floors = report.events.count { it is app.pokeplan.world.WorldEvent.FloorCleared || it is app.pokeplan.world.WorldEvent.Setback }
        assertTrue(floors > 0)
        listOf(one, two, three).forEach { assertEquals(before.getValue(it).gainXp(floors * CandyRules.XP_PER_FLOOR, partner ?: before.getValue(it).level), mon(it), "member $it") }
        assertEquals(before.getValue(outside), mon(outside))
        val after = listOf(one, two, three).associateWith(::mon)
        store.worldSettle()
        assertEquals(after, listOf(one, two, three).associateWith(::mon))
    }

    @Test
    fun sendMyStrongestSendsTheBestTeamForTheDungeon() {
        val store = store()
        listOf(7, 4, 1, 10, 16, 74).forEach { store.grantPokemon(it, "test") }
        val dungeon = assertNotNull(app.pokeplan.world.Dungeons.byId("tiny-woods"))
        val expected = app.pokeplan.world.WorldSim.bestTeam(dungeon, store.worldIdle().filter { !app.pokeplan.core.pokemon.Guardians.canBe(it) }).map { it.id }.toSet()
        assertTrue(expected.isNotEmpty())
        assertTrue(store.worldQuickSend("tiny-woods"))
        assertEquals(expected, store.data.world.team(1)!!.members.toSet())
        assertNotNull(store.data.world.team(1)!!.expedition)
        assertFalse(store.worldQuickSend("no-such-dungeon"))
    }

    @Test
    fun quickSendWithARequiredMemberTakesItEvenWhenWeakest() {
        val store = store()
        listOf(6, 9, 3, 149, 143).forEach { store.grantPokemon(it, "test") }
        store.grantPokemon(10, "test")
        val dungeon = assertNotNull(app.pokeplan.world.Dungeons.byId("tiny-woods"))
        val idle = store.worldIdle()
        val weak = app.pokeplan.world.WorldSim.bestTeam(dungeon, idle, idle.size).last().id
        assertFalse(weak in app.pokeplan.world.WorldSim.bestTeam(dungeon, idle).map { it.id })
        val others = app.pokeplan.world.WorldSim.bestTeam(dungeon, idle.filter { it.id != weak }, app.pokeplan.world.WorldTeam.MAX_MEMBERS - 1).map { it.id }
        assertTrue(store.worldQuickSend("tiny-woods", required = weak))
        assertEquals((others + weak).toSet(), store.data.world.team(1)!!.members.toSet())
        assertNotNull(store.data.world.team(1)!!.expedition)
        assertFalse(store.worldCanJoin(weak))
        assertFalse(store.worldQuickSend("tiny-woods", required = weak), "it is already out")
        assertNull(store.data.world.team(2)?.expedition)
    }

    @Test
    fun oneTapFillsSendsAndRecallsEveryTeam() {
        val store = store(Clock())
        listOf(7, 4, 1, 10, 16, 74, 25, 6).forEach { store.grantPokemon(it, "test") }

        assertTrue(store.worldSendIdle() >= 2)
        val out = store.data.world.teams.filter { it.expedition != null }
        assertEquals(out.size, store.worldRecallAll())
        assertTrue(store.data.world.teams.all { it.expedition == null })

        val first = out.first()
        assertTrue(store.worldSendAgain(first.id))
        assertEquals(first.last, store.data.world.team(first.id)!!.expedition!!.dungeonId)
    }

    @Test
    fun gatheringAndBattlingAreSentCreditedAndRecalledLikeExploring() {
        val clock = Clock()
        val store = store(clock)
        listOf(7, 4, 1, 10, 16, 74, 25, 6).forEach { store.grantPokemon(it, "test") }
        store.update { it.copy(world = it.world.copy(xp = 300, gatherXp = 30, clears = mapOf("tiny-woods" to 1))) }

        assertTrue(store.worldQuickSend("tiny-woods", app.pokeplan.world.Pursuit.GATHER))
        val gather = assertNotNull(store.data.world.team(101))
        assertEquals(app.pokeplan.world.Pursuit.GATHER, gather.expedition!!.job)
        assertTrue(gather.members.isNotEmpty())

        assertTrue(store.worldQuickSend(app.pokeplan.world.Ladders.kanto.id, app.pokeplan.world.Pursuit.BATTLE))
        assertEquals(app.pokeplan.world.Pursuit.BATTLE, store.data.world.team(201)!!.expedition!!.job)
        assertTrue(gather.members.none { it in store.data.world.team(201)!!.members }, "a Pokémon is on one team across pursuits")

        assertNotNull(store.worldGameCredit("flip:1", 101, 5))
        assertNull(store.worldGameCredit("flip:1", 101, 5))
        assertNotNull(store.worldGameCredit("sudoku:2", 201, 5))

        clock.millis += 6L * 60 * 60 * 1000
        store.worldSettle()
        assertTrue(store.data.world.team(101)!!.expedition!!.floorsClimbed >= 10, "hauls were made, one a floor")
        assertTrue(store.data.world.gatherXp > 30)
        store.worldRecall(101)
        assertNull(store.data.world.team(101)!!.expedition)
    }

    @Test
    fun gatheringHaulsReachTheBagAndTheReportIsShown() {
        val clock = Clock()
        val store = store(clock)
        listOf(7, 4, 1, 10, 16, 74, 25, 6).forEach { store.grantPokemon(it, "test") }
        store.update { it.copy(world = it.world.copy(xp = 300, clears = mapOf("tiny-woods" to 1))) }
        val before = store.data.player.inventory.counts.values.sum()
        assertTrue(store.worldQuickSend("tiny-woods", app.pokeplan.world.Pursuit.GATHER))

        clock.millis += 3L * 60 * 60 * 1000
        assertNotNull(store.worldSettle(), "a settled Gathering trip returns a report")
        assertTrue(store.data.player.inventory.counts.values.sum() > before, "the hauled items are in the bag")
        assertTrue(store.data.world.items.isEmpty(), "nothing is left staged")
        assertTrue(store.data.world.gatherXp > 0)
        val report = assertNotNull(store.worldReport(), "the Report card has something to show")
        assertTrue(report.hauls > 0)
    }

    @Test
    fun theWorldHomeListsGatheringAndBattlingTeamsAndRanks() {
        val store = store(Clock())
        listOf(7, 4, 1, 10, 16, 74, 25, 6).forEach { store.grantPokemon(it, "test") }
        store.update { it.copy(world = it.world.copy(xp = 300, gatherXp = 30, clears = mapOf("tiny-woods" to 1))) }
        assertTrue(store.worldQuickSend("tiny-woods", app.pokeplan.world.Pursuit.GATHER))
        assertTrue(store.worldQuickSend(app.pokeplan.world.Ladders.kanto.id, app.pokeplan.world.Pursuit.BATTLE))
        val digest = WorldDigest.of(store.data)
        assertEquals(setOf(app.pokeplan.world.Pursuit.GATHER, app.pokeplan.world.Pursuit.BATTLE), digest.out.map { it.job }.toSet())
        assertEquals("Tiny Woods", digest.out.first { it.job == app.pokeplan.world.Pursuit.GATHER }.placeName)
        assertTrue(digest.out.first { it.job == app.pokeplan.world.Pursuit.BATTLE }.progress.startsWith("fight 1 of "))
        assertEquals(1, digest.pursuits.first { it.job == app.pokeplan.world.Pursuit.GATHER }.out)
        assertEquals(null, digest.pursuits.first { it.job == app.pokeplan.world.Pursuit.GATHER }.lock)
        val locked = WorldDigest.of(store.data.copy(world = store.data.world.copy(xp = 0, gatherXp = 0)))
        assertTrue(locked.pursuits.first { it.job == app.pokeplan.world.Pursuit.GATHER }.lock != null, "a locked pursuit says what unlocks it")
    }

    @Test
    fun mewJoinsOnceWhenTheOpeningIsFinished() {
        val store = store()
        store.worldEpisodeDone("intro:1")
        assertTrue(store.data.world.finds.none { it.speciesId == 151 })
        val said = setOf(app.pokeplan.world.story.IntroMewChapter.MEW_JOINED)
        store.worldEpisodeDone("intro:1", said)
        store.worldEpisodeDone("intro:1", said)
        assertEquals(1, store.data.world.finds.count { it.speciesId == 151 })
        val mew = assertNotNull(store.worldRecruit(store.data.world.finds.indexOfFirst { it.speciesId == 151 }))
        assertEquals(151, mew.speciesId)
        store.worldEpisodeDone("intro:1", said)
        assertTrue(store.data.world.finds.none { it.speciesId == 151 }, "a replay does not give a second Mew")
    }

    @Test
    fun theOpeningLeftHalfwayWaitsAndKeepsItsPlaceAndMew() {
        val store = store()
        val welcome = app.pokeplan.world.WorldMoment.Welcome
        assertEquals(welcome, store.worldMoment())
        store.worldStoryProgress("intro:1", 2, emptySet())
        assertTrue(store.worldMoment(left = setOf(welcome)) != welcome, "left, it does not open again by itself")
        assertEquals(welcome, store.worldMoment(), "the next visit opens it")
        assertEquals(2, store.data.world.storyResume["intro:1"], "where it was left")
        store.worldEpisodeDone("intro:1", setOf(app.pokeplan.world.story.IntroMewChapter.MEW_JOINED))
        assertEquals(1, store.data.world.finds.count { it.speciesId == 151 })
        assertTrue(store.worldMoment() != welcome)
    }

    @Test
    fun grantPokemonCanGiveASpecificForm() {
        val store = store(Clock())
        val primal = store.grantPokemon(app.pokeplan.world.Story.GUARDIAN_SPECIES, GameStore.WORLD_SOURCE, Origin.How.WORLD, app.pokeplan.world.Story.GUARDIAN_FORM)
        assertEquals("dialga-primal", primal.formIdentifier)
        assertEquals("dialga", store.grantPokemon(483, "test").formIdentifier, "without a form it is the default one")
    }

    @Test
    fun kantosLegendsJoinTheCollectionOnceWhenTheirQuestsAreMet() {
        val storage = MemoryStorage()
        val first = GameStore(storage, Clock(), TimeZone.UTC, Random(5)).also { it.start("Sophia", 25) }
        val world = app.pokeplan.world.WorldData(
            xp = 1_000_000, clears = mapOf("power-plant" to 3, "seafoam-islands" to 1, "cerulean-cave" to 1), layersDone = setOf("kanto"),
        )
        val json = kotlinx.serialization.json.Json { encodeDefaults = true; ignoreUnknownKeys = true }
        storage.text = json.encodeToString(AppData.serializer(), first.data.copy(world = world))
        val store = GameStore(storage, Clock(), TimeZone.UTC, Random(5))
        store.worldSettle()
        val owned = store.data.player.pokemon.map { it.speciesId }
        assertTrue(145 in owned && 150 in owned, "Zapdos and Mewtwo joined")
        assertFalse(144 in owned || 151 in owned, "Articuno and Mew are not met yet")
        assertEquals(setOf("kanto-zapdos", "kanto-mewtwo"), store.data.world.legends)
        val count = store.data.player.pokemon.size
        store.worldSettle()
        assertEquals(count, store.data.player.pokemon.size, "given once")
        assertTrue(store.data.rewardLog.any { it.source == GameStore.WORLD_SOURCE })
    }

    @Test
    fun theGuardianIsGrantedOnceHoweverOftenTheWorldSettles() {
        val storage = MemoryStorage()
        val first = GameStore(storage, Clock(), TimeZone.UTC, Random(5)).also { it.start("Sophia", 25) }
        val json = kotlinx.serialization.json.Json { encodeDefaults = true; ignoreUnknownKeys = true }
        storage.text = json.encodeToString(AppData.serializer(), first.data.copy(world = app.pokeplan.world.WorldData(guardianDone = true)))
        val store = GameStore(storage, Clock(), TimeZone.UTC, Random(5))
        fun guardians() = store.data.player.pokemon.count { it.speciesId == app.pokeplan.world.Story.GUARDIAN_SPECIES && it.formIdentifier == app.pokeplan.world.Story.GUARDIAN_FORM }
        store.worldSettle()
        store.worldSettle()
        assertEquals(1, guardians())
        assertTrue(store.data.world.guardianGranted)
    }

    @Test
    fun aFindCanBeRecruitedOnlyOnceAndLeavesTheList() {
        val storage = MemoryStorage()
        val first = GameStore(storage, Clock(), TimeZone.UTC, Random(5)).also { it.start("Sophia", 25) }
        val find = app.pokeplan.world.Find(speciesId = 25, dungeonId = "tiny-woods", floor = 1, at = 0L)
        val json = kotlinx.serialization.json.Json { encodeDefaults = true; ignoreUnknownKeys = true }
        storage.text = json.encodeToString(AppData.serializer(), first.data.copy(world = app.pokeplan.world.WorldData(finds = listOf(find))))
        val store = GameStore(storage, Clock(), TimeZone.UTC, Random(5))
        val before = store.data.player.pokemon.size
        assertNotNull(store.worldRecruit(0))
        assertNull(store.worldRecruit(0), "the find is gone, so a second tap recruits no one")
        assertEquals(before + 1, store.data.player.pokemon.size)
        assertTrue(store.data.world.finds.isEmpty())
    }

    @Test
    fun aLegendAlreadyOwnedFromAPlanQuestIsNotGivenTwiceButStillCounts() {
        val storage = MemoryStorage()
        val first = GameStore(storage, Clock(), TimeZone.UTC, Random(5)).also { it.start("Sophia", 25) }
        val world = app.pokeplan.world.WorldData(xp = 1_000_000, clears = mapOf("cerulean-cave" to 1), layersDone = setOf("kanto"))
        val json = kotlinx.serialization.json.Json { encodeDefaults = true; ignoreUnknownKeys = true }
        storage.text = json.encodeToString(AppData.serializer(), first.data.copy(world = world))
        val store = GameStore(storage, Clock(), TimeZone.UTC, Random(5))
        store.grantPokemon(150, "Quest: Earn the trust of Mewtwo")
        store.worldSettle()
        assertEquals(1, store.data.player.pokemon.count { it.speciesId == 150 }, "still one Mewtwo")
        assertTrue(store.data.world.hasLegend("kanto-mewtwo"), "the World quest counts, so its boost applies")
    }

    @Test
    fun aPokemonOnATeamIsInNoOtherPlace() {
        val store = store(Clock())
        val buddy = store.data.player.buddyId!!
        val grant = store.grantPokemon(25, "test")
        assertTrue(store.setInParty(grant.id, true))
        assertTrue(store.worldIdle().none { it.id == grant.id || it.id == buddy }, "the PC only: the buddy and a party member are not offered")
        assertTrue(store.worldAssign(1, listOf(grant.id, buddy)))
        assertEquals(Place.WorldTeam(1), store.placeOf(grant.id))
        assertTrue(store.data.player.party.isEmpty())
        assertNull(store.data.player.buddyId)
        assertTrue(store.setInParty(grant.id, true))
        assertEquals(listOf(buddy), store.data.world.team(1)!!.members)
        assertEquals(Place.Party(app.pokeplan.core.pokemon.PartyIds.PLAN), store.placeOf(grant.id))
    }

    @Test
    fun noLegendaryJoinsAWorldTeam() {
        val store = store(Clock())
        val mewtwo = store.grantPokemon(150, "Quest: test")
        assertTrue(store.worldIdle().none { it.id == mewtwo.id })
        assertFalse(store.worldCanJoin(mewtwo.id))
        assertFalse(store.worldAssign(1, listOf(mewtwo.id)))
    }

    @Test
    fun theIdleListIsStrongestFirst() {
        val store = store(Clock())
        repeat(5) { store.grantPokemon(10 + it, "test") }
        val idle = store.worldIdle()
        assertEquals(idle.sortedByDescending { it.level }.map { it.level }, idle.map { it.level })
    }

    @Test
    fun theReportCollectsEverySettleUntilItIsDismissed() {
        val clock = Clock()
        val store = store(clock)
        assertNull(store.worldReport(), "nothing yet")
        store.worldAssign(1, listOf(store.data.player.pokemon.first().id))
        store.worldStart(1, "tiny-woods")
        clock.millis += 3L * 60 * 60 * 1000
        store.worldSettle()
        val first = assertNotNull(store.worldReport())
        clock.millis += 3L * 60 * 60 * 1000
        store.worldSettle()
        val both = assertNotNull(store.worldReport())
        assertTrue(both.floors > first.floors && both.xp > first.xp, "the second settle adds to the first")
        assertEquals(store.data.world.xp, both.xp, "all the XP so far came since the start")
        val bag = store.data.player.inventory.counts.values.sum()
        val log = store.data.rewardLog.size
        store.worldReportDismiss()
        assertNull(store.worldReport())
        assertEquals(bag, store.data.player.inventory.counts.values.sum())
        assertEquals(log, store.data.rewardLog.size)
    }

    @Test
    fun aWorldRecruitIsNotAnEggHatching() {
        val store = store(Clock())
        store.grantPokemon(25, GameStore.WORLD_SOURCE, Origin.How.WORLD)
        assertTrue(store.buddyEvent()?.event != BuddyEvent.HATCHED, "a recruit is not a hatch moment")
        val other = store(Clock())
        other.grantPokemon(25, "test")
        assertEquals(BuddyEvent.HATCHED, other.buddyEvent()?.event, "any other grant still is")
    }

    @Test
    fun theJobAlertIsSetForTheFirstJobAndCanBeSwitchedOff() {
        val clock = Clock()
        val store = store(clock)
        val mon = store.data.player.pokemon.first().id
        val trip = app.pokeplan.world.Expedition("tiny-woods", clock.millis, clock.millis)
        val world = app.pokeplan.world.WorldData(xp = 400, clears = mapOf("tiny-woods" to 1))
            .acceptMission("explore-woods-3")!!.copy(teams = listOf(app.pokeplan.world.WorldTeam(1, listOf(mon), trip)))
        val data = store.data.copy(world = world)
        val at = assertNotNull(WorldAlerts.nextJobDone(data, clock.millis), "an exploring team will finish the job")
        assertTrue(at > clock.millis)
        assertNull(WorldAlerts.nextJobDone(data.copy(settings = data.settings.copy(worldJobAlerts = false)), clock.millis), "switched off")
        assertNull(WorldAlerts.nextJobDone(data, at), "nothing is due after it")
    }

    @Test
    fun worldPaysStraightIntoTheBagAndTheRewardLog() {
        val clock = Clock()
        val store = store(clock)
        val bagBefore = store.data.player.inventory.counts.values.sum()
        store.worldAssign(1, listOf(store.data.player.pokemon.first().id))
        store.worldStart(1, "tiny-woods")
        clock.millis += 12L * 60 * 60 * 1000
        store.worldSettle()
        assertTrue(store.data.world.items.isEmpty())
        assertTrue(store.data.player.inventory.counts.values.sum() > bagBefore)
        val entry = store.data.rewardLog.lastOrNull { it.source.startsWith("World") }
        assertNotNull(entry, "the trip is in the reward history")
        assertTrue(entry.rewards.any { it is app.pokeplan.core.reward.Reward.Poke } && entry.rewards.any { it is app.pokeplan.core.reward.Reward.ItemDrop })
        assertTrue(entry.seen, "World's entries never pop up a reveal")
        val entries = store.data.rewardLog.count { it.source.startsWith("World") }
        clock.millis += 60_000L
        store.worldSettle()
        assertEquals(entries, store.data.rewardLog.count { it.source.startsWith("World") })
        val tier = store.data.world.treasure.keys.firstOrNull()
        if (tier != null) {
            val bag = store.data.player.inventory.counts.values.sum()
            val found = store.worldOpenTreasure(tier)
            assertTrue(found.isNotEmpty())
            assertTrue(store.data.world.items.isEmpty())
            assertTrue(store.data.player.inventory.counts.values.sum() >= bag + found.values.sum())
            assertTrue(store.data.rewardLog.any { it.source == "World: treasure" })
        }
    }

    @Test
    fun theRulesRefuseWhatTheyShould() {
        val store = store()
        assertFalse(store.worldAssign(1, listOf("nobody")), "a Pokémon that is not owned cannot go")
        assertFalse(store.worldStart(1, "tiny-woods"), "an empty team cannot go")
        val id = store.data.player.pokemon.first().id
        assertTrue(store.worldAssign(1, listOf(id)))
        assertTrue(store.worldAssign(2, listOf(id)), "one team at a time: it moves from the first")
        assertTrue(store.data.world.team(1)!!.members.isEmpty())
        assertTrue(store.worldAssign(1, listOf(id)))
        assertFalse(store.worldStart(1, "mt-steel"), "Mt. Steel needs a higher rank")
        assertTrue(store.worldStart(1, "tiny-woods"))
        assertFalse(store.worldAssign(2, listOf(id)), "on an expedition under way it cannot be moved")
        store.worldRecall(1)
        assertNull(store.data.world.team(1)?.expedition)
    }

    @Test
    fun quickSendPicksTheStrongestFreePokemonAGuardianIncludedWhenItIsOne() {
        val store = store()
        store.grantPokemon(25, "test"); store.grantPokemon(74, "test"); store.grantPokemon(10, "test")
        val legend = store.grantPokemon(150, "test")
        assertTrue(store.worldQuickSend("tiny-woods"))
        val team = store.data.world.team(1)!!
        assertTrue(team.members.isNotEmpty() && team.members.size <= 4 && team.expedition != null)
        assertTrue(team.members.all { id -> store.data.player.pokemon.any { it.id == id } })
        assertTrue(store.worldQuickSend("tiny-woods").not() || store.data.world.team(2) != null)
    }

    @Test
    fun recommendOffersOnlyThePcAndTheTeamsOwnMembersNeverTheBuddyAPartyOrAGuardian() {
        val store = store()
        val spare = store.grantPokemon(10, "test")
        val mewtwo = store.grantPokemon(150, "test")
        assertTrue(store.slotGuardian(mewtwo.id, "plan"))
        val ids = assertNotNull(store.worldRecommend("tiny-woods", 1)).ids
        assertTrue(spare.id in ids)
        assertFalse(mewtwo.id in ids, "a slotted Guardian is not offered")
        assertTrue(ids.all { id -> app.pokeplan.app.Places.of(store.data, id) == Place.Pc }, "only the PC is offered")
        assertNull(store.worldRecommend("no-such-dungeon", 1))
    }

    private val json = kotlinx.serialization.json.Json { encodeDefaults = true; ignoreUnknownKeys = true }

    private fun storeWith(clock: Clock, world: app.pokeplan.world.WorldData): GameStore {
        val storage = MemoryStorage()
        val first = GameStore(storage, clock, TimeZone.UTC, Random(5)).also { it.start("Sophia", 25) }
        storage.text = json.encodeToString(AppData.serializer(), first.data.copy(world = world))
        return GameStore(storage, clock, TimeZone.UTC, Random(5))
    }

    @Test
    fun galarsRegionalBirdsJoinAsTheirOwnForms() {
        val store = storeWith(Clock(), app.pokeplan.world.WorldData(
            xp = 1_000_000,
            clears = mapOf("slumbering-weald" to 3, "dusty-bowl" to 3, "galar-mine-2" to 3),
        ))
        store.worldSettle()
        val birds = store.data.player.pokemon.filter { it.speciesId in setOf(144, 145, 146) }
        assertEquals(setOf("articuno-galar", "zapdos-galar", "moltres-galar"), birds.map { it.formIdentifier }.toSet())
        assertEquals(setOf("galar-articuno", "galar-zapdos", "galar-moltres"), store.data.world.legends)
        store.worldSettle()
        assertEquals(3, store.data.player.pokemon.count { it.speciesId in setOf(144, 145, 146) }, "given once")
    }

    @Test
    fun aGoldTreasureBoxCanHoldAMegaStone() {
        val clock = Clock()
        val store = storeWith(clock, app.pokeplan.world.WorldData(xp = 1, treasure = mapOf(3 to 60)))
        val found = mutableSetOf<String>()
        repeat(60) { clock.millis += 1_000; found += store.worldOpenTreasure(3).keys.filter { it.startsWith("mega-stone-") } }
        assertTrue(found.isNotEmpty(), "a gold box holds a Mega Stone sometimes")
        found.forEach { assertEquals(1, store.data.player.inventory[it], it) }
    }

    @Test
    fun aGoldTreasureBoxCanHoldARareCandy() {
        val clock = Clock()
        val store = storeWith(clock, app.pokeplan.world.WorldData(xp = 1, treasure = mapOf(3 to 200)))
        var found = 0
        repeat(200) { clock.millis += 1_000; found += store.worldOpenTreasure(3)[app.pokeplan.core.pokemon.Items.LEVEL_CANDY] ?: 0 }
        assertTrue(found in 1..40, "$found of 200")
        assertEquals(found, store.data.player.inventory[app.pokeplan.core.pokemon.Items.LEVEL_CANDY])
    }

    @Test
    fun aRegionalFindRecruitsTheRegionsForm() {
        val store = storeWith(Clock(), app.pokeplan.world.WorldData(
            finds = listOf(app.pokeplan.world.Find(19, "verdant-cavern", 1, 0L, "rattata-alola")),
            discovered = setOf(19),
        ))
        val mon = assertNotNull(store.worldRecruit(0))
        assertEquals("rattata-alola", mon.formIdentifier)
        assertTrue(store.data.player.pokemon.any { it.id == mon.id && it.formIdentifier == "rattata-alola" })
    }

    @Test
    fun replaceTeamTakesThePicksFromTheirPlacesAndRefusesWhileTheTeamIsOut() {
        val store = store()
        val a = store.grantPokemon(10, "test")
        val b = store.grantPokemon(43, "test")
        assertTrue(store.worldAssign(1, listOf(a.id)))
        assertTrue(store.worldReplaceTeam(1, "tiny-woods"))
        val members = store.data.world.team(1)!!.members
        assertTrue(a.id in members && b.id in members)
        members.forEach { assertEquals(Place.WorldTeam(1), app.pokeplan.app.Places.of(store.data, it)) }
        assertTrue(store.worldStart(1, "tiny-woods"))
        assertFalse(store.worldReplaceTeam(1, "tiny-woods"), "refused while out")
        assertEquals(members, store.data.world.team(1)!!.members)
        assertFalse(store.worldReplaceTeam(1, "no-such-dungeon"))
    }
}
