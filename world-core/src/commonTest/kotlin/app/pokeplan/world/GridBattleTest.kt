package app.pokeplan.world

import app.pokeplan.core.dex.PokemonType
import app.pokeplan.world.floor.FloorRect
import app.pokeplan.world.floor.FloorTile
import app.pokeplan.world.floor.GeneratedFloor
import app.pokeplan.world.grid.Cell
import app.pokeplan.world.grid.Fighter
import app.pokeplan.world.grid.GridAction
import app.pokeplan.world.grid.GridBattle
import app.pokeplan.world.grid.GridEvent
import app.pokeplan.world.grid.GridMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GridBattleTest {
    private fun map(vararg rows: String, rooms: List<FloorRect> = emptyList()): GridMap {
        val cols = rows[0].length
        val tiles = Array(cols * rows.size) { when (rows[it / cols][it % cols]) { '.' -> FloorTile.FLOOR; '~' -> FloorTile.WATER; else -> FloorTile.WALL } }
        return GridMap(GeneratedFloor(cols, rows.size, tiles, rooms, null))
    }

    private fun move(range: DiveRange, ailment: DiveAilment? = null) = DiveAttack(1, "Test", PokemonType.NORMAL, 50, range, 2, ailment)

    private fun fighter(id: Int, friend: Boolean, x: Int, y: Int, vararg moves: DiveAttack, asleep: Boolean = false) =
        Fighter(id, 25, friend, Cell(x, y), 60, 50, 50, moves.toList(), asleep)

    private val open = arrayOf("##########", "#........#", "#........#", "##########")

    @Test
    fun noStepCutsACorner() {
        val corner = map("####", "#.##", "##.#", "####")
        assertFalse(corner.canStep(Cell(1, 1), Cell(1, 1)))
        assertNull(corner.firstStep(Cell(1, 1), Cell(2, 2)))
    }

    @Test
    fun sightIsTheRoomOrTwoSquares() {
        val room = map(*open, rooms = listOf(FloorRect(1, 1, 8, 2)))
        assertTrue(room.sees(Cell(1, 1), Cell(8, 2)))
        val hall = map(*open)
        assertTrue(hall.sees(Cell(1, 1), Cell(3, 1)))
        assertFalse(hall.sees(Cell(1, 1), Cell(4, 1)))
    }

    @Test
    fun lineMovesStopAtTheFirstOneAndRunOut() {
        val user = fighter(1, true, 1, 1, move(DiveRange.LINE))
        val near = fighter(2, false, 3, 1)
        val far = fighter(3, false, 4, 1)
        val battle = GridBattle(map(*open), listOf(user, near, far))
        val use = GridAction.Use(0, Cell(1, 0))
        assertEquals(listOf(2), battle.act(user, use).filterIsInstance<GridEvent.Hurt>().map { it.id })
        assertEquals(60, far.hp)
        battle.act(user, use)
        assertTrue(battle.act(user, use).isEmpty())
    }

    @Test
    fun aMoveTwoAheadHitsWithoutMovingAndStopsAtAWallCorner() {
        val map = map("######", "#....#", "#....#", "######")
        val user = fighter(1, true, 1, 1, move(DiveRange.NEAR))
        val foe = fighter(2, false, 3, 1)
        val battle = GridBattle(map, listOf(user, foe))
        battle.act(user, GridAction.Use(0, Cell(1, 0)))
        assertEquals(Cell(1, 1), user.cell)
        assertTrue(foe.hp < foe.maxHp)
    }

    @Test
    fun onlySomeFrontMovesGoRoundACorner() {
        val map = map("#####", "#.#.#", "#...#", "#####")
        val user = fighter(1, true, 1, 1, move(DiveRange.FRONT), move(DiveRange.CORNER))
        val battle = GridBattle(map, listOf(user, fighter(2, false, 2, 2)))
        assertTrue(battle.targets(user, user.moves[0], Cell(1, 1)).isEmpty())
        assertEquals(1, battle.targets(user, user.moves[1], Cell(1, 1)).size)
    }

    @Test
    fun waterStopsAStepButNotAMove() {
        val map = map("#####", "#.~.#", "#####", rooms = listOf(FloorRect(1, 1, 3, 1)))
        val user = fighter(1, true, 1, 1, move(DiveRange.LINE))
        val battle = GridBattle(map, listOf(user, fighter(2, false, 3, 1)))
        assertTrue(!map.canStep(Cell(1, 1), Cell(1, 0)))
        assertEquals(1, battle.targets(user, user.moves[0], Cell(1, 0)).size)
    }

    @Test
    fun aMoveIsNotAimedAtAFoeOutOfSight() {
        val map = map("#########", "#.......#", "#########")
        val user = fighter(1, true, 1, 1, move(DiveRange.LINE))
        val battle = GridBattle(map, listOf(user, fighter(2, false, 7, 1)))
        assertEquals(1, battle.targets(user, user.moves[0], Cell(1, 0)).size)
        assertTrue(battle.inView(user, user.moves[0], Cell(1, 0)).isEmpty())
    }

    @Test
    fun burnTakesATwelfthEachTurn() {
        val user = fighter(1, true, 1, 1, move(DiveRange.FRONT, DiveAilment.BURN))
        val foe = fighter(2, false, 2, 1)
        val battle = GridBattle(map(*open), listOf(user, foe))
        battle.act(user, GridAction.Use(0, Cell(1, 0)))
        val before = foe.hp
        battle.act(foe, GridAction.Wait)
        assertEquals(before - 5, foe.hp)
    }

    @Test
    fun aSleeperWakesOnlyBesideAFoe() {
        val user = fighter(1, true, 1, 1)
        val foe = fighter(2, false, 6, 1, move(DiveRange.FRONT), asleep = true)
        val battle = GridBattle(map(*open), listOf(user, foe))
        assertTrue(battle.foeTurn().isEmpty())
        user.cell = Cell(5, 1)
        assertTrue(battle.foeTurn().first() is GridEvent.Woke)
        assertTrue(user.hp < user.maxHp)
    }

    @Test
    fun aFoeWalksToWhereItLastSawATarget() {
        val user = fighter(1, true, 3, 1)
        val foe = fighter(2, false, 5, 1, move(DiveRange.FRONT))
        val battle = GridBattle(map(*open), listOf(user, foe))
        battle.foeTurn()
        assertEquals(Cell(4, 1), foe.cell)
    }

    @Test
    fun aFoeWithNothingInSightPicksAWayOutAndKeepsIt() {
        val room = map("#######", "#.....#", "#.....#", "###.###", "###.###", "#######", rooms = listOf(FloorRect(1, 1, 5, 2)))
        val foe = fighter(2, false, 1, 1, move(DiveRange.FRONT))
        val battle = GridBattle(room, listOf(foe))
        battle.foeTurn()
        assertEquals(Cell(3, 3), foe.lastSeen)
        battle.foeTurn()
        battle.foeTurn()
        assertEquals(Cell(3, 3), foe.cell)
    }
}
