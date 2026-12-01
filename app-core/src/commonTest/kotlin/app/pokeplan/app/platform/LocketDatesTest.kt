package app.pokeplan.app.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LocketDatesTest {
    @Test
    fun readsTheViewerScreen() {
        val f = LocketDates.find(listOf("2026", "December 1st", "gmeets in 2026", "9:58 PM"))!!
        assertEquals(LocketDates.Found(2026, 12, 1, 21, 58), f)
        assertEquals("2026-12-01", f.date); assertEquals("21:58", f.time)
    }

    @Test
    fun aYearOnItsOwnLineBeatsOneInACaption() {
        assertEquals(2025, LocketDates.find(listOf("best of 2026", "2025", "March 3rd", "7:05 AM"))!!.year)
    }

    @Test
    fun midnightAndNoonAreRight() {
        assertEquals(0 to 5, LocketDates.find(listOf("2026", "January 2nd", "12:05 AM"))!!.let { it.hour to it.minute })
        assertEquals(12 to 30, LocketDates.find(listOf("2026", "January 2nd", "12:30 PM"))!!.let { it.hour to it.minute })
    }

    @Test
    fun aMissingYearIsSaidSoAndAMissingPartIsNotGuessed() {
        assertNull(LocketDates.find(listOf("December 1st", "9:58 PM"))!!.year)
        assertNull(LocketDates.find(listOf("2026", "December 1st")))
        assertNull(LocketDates.find(listOf("2026", "9:58 PM")))
        assertNull(LocketDates.find(listOf("2026", "February 30th", "9:58 PM")))
        assertNull(LocketDates.find(listOf("2026", "December 1st", "13:61 PM")))
    }

    @Test
    fun aTwentyFourHourClockIsTheFallback() {
        assertEquals(21 to 58, LocketDates.find(listOf("2026", "Dec 1", "21:58"))!!.let { it.hour to it.minute })
        assertEquals(9 to 58, LocketDates.find(listOf("2026", "Dec. 1st", "21:58", "9:58 am"))!!.let { it.hour to it.minute }, "a clock with AM or PM wins")
    }
}
