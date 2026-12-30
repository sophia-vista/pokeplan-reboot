package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.ApricornBall
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ActivitiesTest {
    private fun mon(id: String, species: Int, level: Int = 50, held: String? = null): OwnedPokemon =
        Hatching.create(id, HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(1)).copy(level = level, heldItem = held)

    @Test
    fun legacyZygardeStoneCannotTransformInBattleOrOnDisplay() {
        val p = mon("z", 718, held = "mega-stone-zygarde-mega")
        assertEquals(null, app.pokeplan.core.pokemon.FormRoutes.megaForm(p))
        assertTrue(BattleIdentity.transformations(listOf(p), emptySet()).isEmpty())
    }

    @Test
    fun aPickedTransformationWinsOverTheDefaultOrder() {
        val team = listOf(mon("a", 6, held = Items.megaStone("charizard-mega-y")), mon("b", 143, held = Items.DYNAMAX_BAND))
        val options = BattleIdentity.transformations(team, emptySet())
        assertEquals(listOf(BattleIdentity.Change.MEGA, BattleIdentity.Change.DYNAMAX), options.map { it.change })
        assertEquals(BattleIdentity.Change.MEGA, BattleIdentity.transformation(team, emptySet())?.change)
        assertEquals(BattleIdentity.Change.DYNAMAX, BattleIdentity.transformation(team, emptySet(), options[1].key)?.change)
        assertEquals(WorldSim.power(team, Pursuits.favouring(emptySet())) + 4.0, Pursuits.power(team, emptySet(), options[1].key))
    }

    @Test
    fun everyPhotoJobHasItsSubjectOnTheWayUp() {
        val photos = Missions.all.filter { it.kind == MissionKind.PHOTO }
        assertEquals(6, photos.size)
        photos.forEach { m ->
            val dungeon = assertNotNull(Dungeons.byId(m.dungeonId!!))
            assertTrue(dungeon.wild.any { it.speciesId == m.subject && it.fromFloor <= m.floor }, m.id)
            assertTrue(m.itemId in ApricornBall.apricorns, m.id)
        }
    }

    @Test
    fun claimingAPhotoJobKeepsThePhoto() {
        val job = Missions.all.first { it.id == "photo-paras" }
        val data = WorldData(missions = listOf(MissionProgress(job.id, 1, done = true)))
        val claimed = assertNotNull(data.claimMission(job.id))
        assertEquals(setOf(46), claimed.photos)
        assertEquals(1, claimed.items["white-apricorn"])
    }

    @Test
    fun aBigCurryLastsTwiceAsLongAndIsUsedUp() {
        val data = WorldData(teams = listOf(WorldTeam(1, listOf("a"))), meals = setOf(1), bigMeals = setOf(1))
        val sent = assertNotNull(data.start(1, "tiny-woods", 1_000L))
        assertEquals(Cooking.BIG_MEAL_FLOORS, sent.team(1)?.expedition?.mealFloors)
        assertTrue(sent.meals.isEmpty() && sent.bigMeals.isEmpty())
    }

    @Test
    fun rangerEventsAreOpenedByTypeAndNeverNeeded() {
        val tree = FloorEventKind.APRICORN_TREE
        assertNotNull(FloorEvents.opener(tree, listOf(mon("a", 19))))
        assertEquals(null, FloorEvents.opener(tree, listOf(mon("a", 92))))
        assertEquals(setOf(PokemonType.FIRE), FloorEventKind.BRUSH.types)
    }

    @Test
    fun onlyFarmTripsBringApricorns() {
        val site = Dungeons.byId("tiny-woods")!!
        fun hauls(style: GatherStyle) = (0 until 400).flatMap { Gathering.haul(1, Expedition(site.id, 0L, 0L, job = Pursuit.GATHER, style = style.name), it, site, 1) }
        assertTrue(hauls(GatherStyle.FARM).any { it in ApricornBall.apricorns })
        assertTrue(hauls(GatherStyle.MINE).none { it in ApricornBall.apricorns })
    }

    @Test
    fun eachBallGivesOneSmallThingAndIsRemembered() {
        val before = mon("a", 25)
        val friend = ApricornBall.FRIEND.caught(before)
        assertEquals(before.friendship + ApricornBall.FRIENDSHIP, friend.friendship)
        assertEquals("friend-ball", friend.ball)
        assertEquals(before.evs.total + ApricornBall.EVS, ApricornBall.HEAVY.caught(before).evs.total)
    }
}
