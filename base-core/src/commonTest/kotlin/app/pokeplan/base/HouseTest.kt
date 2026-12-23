package app.pokeplan.base

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HouseTest {
    @Test
    fun theHouseIsBuiltAtTenAndFinishedAtForty() {
        assertEquals(HouseStage.HUT, House.stage(9))
        assertEquals(HouseStage.BUILDING, House.stage(10))
        assertEquals(HouseStage.BUILDING, House.stage(39))
        assertEquals(HouseStage.FINISHED, House.stage(40))
    }

    @Test
    fun everyFiftyPointsAfterFortyAllowOneMoreHouseUpToSixteen() {
        assertEquals(listOf(1, 1, 1, 2, 2, 3), listOf(0, 40, 89, 90, 139, 140).map(House::allowed))
        assertEquals(16, House.allowed(100_000))
        assertEquals(listOf(10, 40, 90, 140), listOf(0, 10, 40, 90).map { House.nextAt(it) })
        assertNull(House.nextAt(100_000))
    }

    @Test
    fun theFirstHouseMayChangeUntilItIsFinishedAndLaterOnesAreAdded() {
        assertEquals(listOf("eevee"), House.choose(emptyList(), 0, "eevee"))
        assertEquals(listOf("mudkip"), House.choose(listOf("eevee"), 39, "mudkip"))
        assertNull(House.choose(listOf("eevee"), 40, "mudkip"))
        assertEquals(listOf("eevee", "mudkip"), House.choose(listOf("eevee"), 90, "mudkip"))
        assertEquals(listOf("eevee", "mudkip"), House.choose(listOf("eevee", "mudkip"), 90, "eevee"))
        assertNull(House.choose(emptyList(), 0, "ditto"))
    }

    @Test
    fun pastChoresCountOneAndPastUpkeepTwo() {
        val day = LocalDate(2026, 12, 1)
        val data = BaseData(
            entries = listOf(
                ChoreEntry("a", "c", day, EntryStatus.DONE, day),
                ChoreEntry("b", "c", day, EntryStatus.SKIPPED, day),
            ),
            maintenance = listOf(MaintenanceRecord("m", "Filter", day = day)),
        )
        assertEquals(3, House.pastPoints(data))
    }
}
