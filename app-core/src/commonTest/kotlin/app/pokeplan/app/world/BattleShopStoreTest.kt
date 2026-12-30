package app.pokeplan.app.world

import app.pokeplan.app.GameStore
import app.pokeplan.app.AppData
import app.pokeplan.app.grantPokemon
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.ApricornBall
import app.pokeplan.world.Isle
import app.pokeplan.world.ContestKind
import app.pokeplan.world.Contests
import app.pokeplan.world.Course
import app.pokeplan.world.Pelago
import app.pokeplan.world.KecleonShop
import app.pokeplan.world.VillagePhase
import app.pokeplan.core.pokemon.Inventory
import app.pokeplan.world.BattleShop
import app.pokeplan.world.DigFind
import app.pokeplan.world.Maison
import app.pokeplan.world.MaisonAway
import app.pokeplan.world.ShopPrize
import app.pokeplan.world.Stadium
import app.pokeplan.world.StadiumBattle
import app.pokeplan.world.StadiumCareer
import app.pokeplan.world.StadiumSkill
import app.pokeplan.world.Underground
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BattleShopStoreTest {
    private var now = 1_700_000_000_000L
    private val storage = MemoryStorage()
    private fun open() = GameStore(storage, { now }, TimeZone.UTC, Random(5))
    private val store = open().also { it.start("Red", 25) }

    @Test
    fun permanentStockReachesTheBagAndCraftsAllSevenBalls() {
        store.update { it.copy(player = it.player.copy(coins = 1_000_000)) }
        val offers = KecleonShop.fixed + KecleonShop.formItems + KecleonShop.megaStones + KecleonShop.supplies
        for (offer in offers.distinctBy { it.itemId }) {
            val n = store.data.player.inventory[offer.itemId]
            assertTrue(store.worldBuy(offer.itemId), offer.itemId)
            assertEquals(n + offer.count, store.data.player.inventory[offer.itemId], offer.itemId)
        }
        ApricornBall.entries.forEach {
            assertTrue(store.worldCraftBall(it))
            assertEquals(1, store.data.player.inventory[it.item])
        }
    }

    @Test
    fun contestVictoryKeepsTheRibbonAndLetsThePlayerChooseOneVitamin() {
        val entrant = store.data.player.pokemon.first()
        val show = Contests.start(store.data.world, ContestKind.BEAUTY, entrant, now)
        store.update { it.copy(world = it.world.copy(contest = show.copy(condition = 100))) }
        val before = store.data.player.inventory
        repeat(Contests.TURNS) { store.worldContestPlay(0) }
        assertTrue(store.data.world.winners.isNotEmpty())
        assertEquals(before["berry-dry"] + 3, store.data.player.inventory["berry-dry"])
        assertEquals(before[Items.NATURE_MINT] + 1, store.data.player.inventory[Items.NATURE_MINT])
        assertTrue(store.worldBuy("zinc", Payment.PRIZE))
        assertFalse(store.worldBuy("protein", Payment.PRIZE))
    }

    @Test
    fun aSpeedMedalAddsTrainingItemsOnlyOnImprovement() {
        val ids = List(3) { store.grantPokemon(101, "test").id }
        val before = store.data.player.inventory
        repeat(2) {
            assertTrue(store.athlonStart(Course.SPEED, ids, seed = 1))
            repeat(3) { store.athlonHeat(1.0) }
        }
        assertEquals(before["swift-wing"] + 3, store.data.player.inventory["swift-wing"])
        assertEquals(before["carbos"] + 1, store.data.player.inventory["carbos"])
    }

    @Test
    fun villageAndRescueMilestonesSurviveRevisitingTheSameSave() {
        val run = store.villageStart().run!!.copy(wave = 6, phase = VillagePhase.PLAN)
        val rescue = store.data.world.rescue.copy(best = 11)
        val before = store.data.player.inventory
        repeat(2) {
            val s = open()
            s.villageSave(run)
            s.rescueSave(rescue)
        }
        val bag = open().data.player.inventory
        for (id in listOf("berry-sweet", "berry-sour")) assertEquals(before[id] + 3, bag[id])
    }

    @Test
    fun pelagoCaveAndGrowthPayAlongsideTheOriginalTreasure() {
        store.pelagoAct { Pelago.place(it.copy(beans = 200), Isle.CAVE, Pelago.FIRST.first()) }
        repeat(2) { store.pelagoAct { Pelago.grow(it, Isle.CAVE) } }
        repeat(3) {
            now += 8 * Pelago.HOUR
            assertTrue(store.pelagoCollect().items.keys.any { it in app.pokeplan.world.Gathering.salvage })
            assertTrue(store.pelagoCollect().empty)
        }
        assertEquals(1, Items.evolutionItems.sumOf { store.data.player.inventory[it] })
        val restored = open()
        assertTrue(restored.worldBuy(Items.zCrystals.keys.last(), Payment.PRIZE))
        assertFalse(restored.worldBuy(Items.zCrystals.keys.first(), Payment.PRIZE))
        repeat(6) {
            now += 8 * Pelago.HOUR
            restored.pelagoCollect()
        }
        restored.pelagoSettle()
        assertEquals(1, open().data.world.prizes[ShopPrize.CRYSTAL])
    }

    @Test
    fun purchasesAndFreeChoicesCommitWithTheirOwnBalance() {
        store.update { it.copy(player = it.player.copy(coins = 400), world = it.world.copy(battlePoints = 120)) }
        assertTrue(store.worldBuy("scroll-of-waters"))
        assertEquals(0, store.data.player.coins)
        assertFalse(store.worldBuy(Items.DYNAMAX_BAND, Payment.BP))
        assertTrue(store.worldBuy(Items.ABILITY_PATCH, Payment.BP))
        assertFalse(store.worldBuy(Items.ABILITY_PATCH, Payment.BP))
        val restored = open()
        assertEquals(0L, restored.data.world.battlePoints)
        assertEquals(1, restored.data.player.inventory[Items.ABILITY_PATCH])
        assertEquals(1, restored.data.player.inventory["scroll-of-waters"])
    }

    @Test
    fun eachBattleOfferActuallyReachesTheBag() {
        store.update { it.copy(world = it.world.copy(battlePoints = 10000, milestonesPaid = setOf("dusty-bowl:9"))) }
        val expected = Items.feathers.keys + Items.vitamins.keys + Items.powerItems.keys + Items.zCrystals.keys +
            PokemonType.entries.map(Items::teraShard) + listOf("leftovers", "scope-lens", Items.NATURE_MINT,
                Items.ABILITY_CAPSULE, Items.ABILITY_PATCH, Items.BOTTLE_CAP, Items.DYNAMAX_BAND)
        assertEquals(expected, BattleShop.stock.map { it.itemId }.toSet())
        for (id in expected) {
            val n = store.data.player.inventory[id]
            assertTrue(store.worldBuy(id, Payment.BP), id)
            assertEquals(n + 1, store.data.player.inventory[id])
        }
        val bp = store.data.world.battlePoints
        store.update { it.copy(player = it.player.copy(inventory = Inventory(mapOf("leftovers" to Inventory.MAX_STACK)))) }
        assertFalse(store.worldBuy("leftovers", Payment.BP))
        assertEquals(bp, store.data.world.battlePoints)
    }

    @Test
    fun restoringASettledSaveCannotCollectItsWinsTwice() {
        store.maisonSettle(true)
        now += 8 * 3_600_000L
        store.maisonSettle(true)
        val snapshot = GameStore.json.encodeToString(AppData.serializer(), store.data)
        val saved = store.data.world
        assertTrue(saved.battlePoints > 0)
        val restored = GameStore(MemoryStorage(snapshot), { now }, TimeZone.UTC, Random(5))
        restored.maisonSettle(true)
        restored.maisonAct(Maison::collect)
        restored.maisonAct(Maison::collect)
        assertEquals(saved.maison.bp + saved.maison.away!!.bp, restored.data.world.maison.bp)
        assertEquals(saved.battlePoints, restored.data.world.battlePoints)
    }

    @Test
    fun cheeringCreditsTheSameDefencesAsWatching() {
        store.maisonSettle(false)
        repeat(Maison.CHEERS) { store.maisonAct(Maison::cheer) }
        val after = store.data.world
        assertTrue(after.maison.defencesWon > 0)
        assertEquals(after.maison.defencesWon, after.battlePoints)
    }

    @Test
    fun pendingMaisonMoneyStaysLocalAndOnlyNewDefencesPayOnce() {
        store.update { it.copy(world = it.world.copy(maison = Maison.start(41, now).copy(bp = 731, away = MaisonAway(bp = 54, turnedBack = 2)))) }
        now += 8 * 3_600_000L
        val settled = store.maisonSettle(true)
        val report = checkNotNull(settled.away)
        assertTrue(report.turnedBack > 2)
        val restored = open()
        restored.maisonSettle(true)
        repeat(2) { restored.maisonAct(Maison::collect) }
        assertEquals(731 + report.bp, restored.data.world.maison.bp)
        assertEquals(report.turnedBack - 2L, open().data.world.battlePoints)
    }

    @Test
    fun aChampionshipBeforeDustyBowlKeepsTheBandUntilUnlocked() {
        val career = StadiumCareer(seed = 1, badges = 8, turn = Stadium.TURNS, battle = StadiumBattle(shown = 100),
            stats = StadiumSkill.entries.associateWith { 500 })
        store.stadiumAct { it.copy(career = career) }
        repeat(2) { store.stadiumAct(Stadium::finish) }
        val restored = open()
        assertEquals(14L, restored.data.world.battlePoints)
        assertEquals(1, restored.data.world.prizes[ShopPrize.BAND])
        assertFalse(restored.worldBuy(Items.DYNAMAX_BAND, Payment.PRIZE))
        restored.update { it.copy(world = it.world.copy(milestonesPaid = setOf("dusty-bowl:9"))) }
        assertTrue(restored.worldBuy(Items.DYNAMAX_BAND, Payment.PRIZE))
        assertFalse(restored.worldBuy(Items.DYNAMAX_BAND, Payment.PRIZE))
        assertEquals(1, open().data.player.inventory[Items.DYNAMAX_BAND])
    }

    @Test
    fun dugStonesAndFossilsTransferOnceWhileMaterialsStayLocal() {
        store.digCamp { it.copy(finds = mapOf(DigFind.FIRE_STONE to 7)) }
        store.worldSettle()
        assertEquals(0, store.data.player.inventory["fire-stone"])
        val haul = listOf(DigFind.THUNDER_STONE, DigFind.FIRE_STONE, DigFind.FIRE_STONE, DigFind.HELIX, DigFind.HARD_STONE)
        val wall = Underground.start(store.data.world.digProgress, 5).copy(haul = haul)
        store.digSave(wall)
        val restored = open()
        restored.digSave(wall)
        restored.digSave(Underground.start(restored.data.world.digProgress, 6))
        restored.digSave(wall)
        val bag = restored.data.player.inventory
        assertEquals(1, bag["thunder-stone"])
        assertEquals(2, bag["fire-stone"])
        assertEquals(1, bag["helix-fossil"])
        assertEquals(0, bag["hard-stone"])
    }

    @Test
    fun treasureCompletesACollectionIncludingHeldStonesThenAllowsRepeats() {
        val stones = Items.megaStones
        val held = stones.first()
        val missing = stones.last()
        store.update { d ->
            val mon = d.player.pokemon.first().copy(heldItem = held)
            d.copy(player = d.player.copy(pokemon = listOf(mon), inventory = Inventory(stones.drop(1).dropLast(1).associateWith { 1 })),
                world = d.world.copy(treasure = mapOf(3 to 200)))
        }
        val draws = generateSequence {
            now++
            store.worldOpenTreasure(3).takeIf { it.isNotEmpty() }
        }.flatMap { it.keys }.filter { it.startsWith("mega-stone-") }.take(2).toList()
        assertEquals(missing, draws.first())
        assertTrue(draws[1] in stones)
    }
}
