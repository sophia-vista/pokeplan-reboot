package app.pokeplan.app.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CopyAgeTest {
    private val day = 24 * 60 * 60 * 1000L
    private val last = 1_000 * day

    @Test
    fun aCopyIsOldAfterThreeDays() {
        assertFalse(CopyAge.isOld(null, last))
        assertFalse(CopyAge.isOld(last, last + 3 * day))
        assertTrue(CopyAge.isOld(last, last + 3 * day + 1))
        assertEquals(10, CopyAge.days(last, last + 10 * day + day / 2))
    }

    @Test
    fun theNoticeComesAfterAWeekAndAtMostOnceAWeek() {
        assertFalse(CopyAge.noticeDue(null, null, last))
        assertFalse(CopyAge.noticeDue(last, null, last + 7 * day - 1))
        assertTrue(CopyAge.noticeDue(last, null, last + 7 * day))
        assertFalse(CopyAge.noticeDue(last, last + 7 * day, last + 13 * day))
        assertTrue(CopyAge.noticeDue(last, last + 7 * day, last + 14 * day))
        assertTrue(CopyAge.noticeDue(last, last + 90 * day, last + 8 * day), "a clock set back does not silence it")
    }
}
