package app.pokeplan.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiveFloorsTest {
    private fun reached(floor: DiveFloor) = DeepDive.distances(floor.map, floor.stairs).keys

    @Test
    fun everyOpenSquareCanBeReachedFromTheStairs() {
        for (seed in 1L..40L) for (floor in listOf(1, 4, 7, 12)) for (door in listOf(DiveDoor.PLAIN, DiveDoor.SHOP, DiveDoor.HOUSE)) {
            val made = DiveFloors.make(seed, floor, door)
            val open = made.map.sumOf { row -> row.count { it == DiveFloors.GROUND } }
            assertEquals(open, reached(made).size, "seed $seed floor $floor $door")
            assertTrue(DeepDive.open(made.map, made.stairs) && made.rooms.any { made.stairs in it } && made.shop?.contains(made.stairs) != true)
        }
    }

    @Test
    fun waterIsWhereTheGamesHaveIt() {
        val wet = (1L..60L).flatMap { seed -> listOf(1, 6, 11).map { DiveRun.places[DiveRun.place(seed, it)].title to DiveFloors.make(seed, it) } }
            .groupBy({ it.first }) { (_, floor) -> floor.map.any { DiveFloors.WATER in it } }
        assertTrue(wet.getValue("Beach Cave").all { it } && wet.getValue("Drenched Bluff").all { it })
        assertTrue(wet.getValue("Crystal Cave").none { it })
    }

    @Test
    fun aFloorIsTheSameEachTime() {
        assertEquals(DiveFloors.make(9, 3).map, DiveFloors.make(9, 3).map)
    }

    @Test
    fun aTeamWalksAnUnbrokenPathToTheStairs() {
        for (trip in 1L..30L) for (tiles in listOf("ex-004", "ex-001", "rr-14", "not-a-place")) {
            val floor = TripFloors.make(tiles, trip, 2, 9)
            assertEquals(floor.stairs, floor.path.last())
            assertTrue(floor.path.zipWithNext().all { (a, b) -> DeepDive.canStep(floor.map, a, b) })
            assertEquals(0, floor.at(-1f))
            assertEquals(floor.path.lastIndex, floor.at(2f))
            assertTrue(floor.stairs in floor.seen(floor.path.lastIndex) && floor.seen(3).containsAll(floor.path.take(4)))
        }
    }

    @Test
    fun movesReachAsFarAsInTheGame() {
        fun reach(id: Int) = DiveMoves.attack(id)?.range
        assertEquals(DiveRange.CORNER, reach(52))
        assertEquals(DiveRange.LINE, reach(75))
        assertEquals(DiveRange.NEAR, reach(98))
        assertEquals(DiveRange.AROUND, reach(85))
        assertEquals(DiveRange.ROOM, reach(435))
        assertEquals(DiveRange.FRONT, reach(33))
    }

    @Test
    fun aTurnSaysWhoHitWhomAndForgetsItOnTheNext() {
        val made = DiveFloors.make(3, 1)
        val s = DeepDive.start(made.map, made.stairs, 3, 4, rooms = made.rooms).copy(traps = emptyList(), items = emptyList())
        val beside = DeepDive.around(made.map, s.hero.spot).first { it != made.stairs }
        val foe = DiveUnit(98, beside, 90, 90, 1, lastSeen = s.hero.spot)
        val hit = DivePilot.turn(s.copy(foes = listOf(foe), pp = s.pp.map { 0 }))
        assertEquals(DiveGrid.HERO, hit.acts.first().by)
        assertEquals(foe.id, hit.acts.first().hits.single().id)
        assertEquals(90 - hit.foes.single().hp, hit.acts.first().hits.single().damage)
        val theirs = hit.acts.drop(1).filter { it.by == foe.id }.flatMap { it.hits }
        assertEquals(s.hero.hp - hit.hero.hp, theirs.sumOf { it.damage })
        assertTrue(DeepDive.wait(hit.copy(foes = emptyList())).acts.isEmpty())
    }
}
