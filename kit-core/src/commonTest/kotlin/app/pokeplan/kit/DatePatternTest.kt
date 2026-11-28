package app.pokeplan.kit

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DatePatternTest {
    private val saturday = LocalDate(2026, 11, 28)
    private val early = LocalDate(2026, 3, 7)

    @Test fun formatsEveryField() {
        assertEquals("Sat 28 Nov 2026", DatePattern.format(saturday, "EEE d MMM yyyy"))
        assertEquals("Saturday 28 November", DatePattern.format(saturday, "EEEE d MMMM"))
        assertEquals("2026-03-07", DatePattern.format(early, "yyyy-MM-dd"))
        assertEquals("07/03/26", DatePattern.format(early, "dd/MM/yy"))
        assertEquals("3/7/2026", DatePattern.format(early, "M/d/yyyy"))
        assertEquals("Mar 7, 2026", DatePattern.format(early, "MMM d, yyyy"))
    }

    @Test fun quotedTextIsCopied() {
        assertEquals("Day 28 of Nov", DatePattern.format(saturday, "'Day' d 'of' MMM"))
        assertEquals("it's 28", DatePattern.format(saturday, "'it''s' d"))
    }

    @Test fun oldListNamesStillMean_whatTheyDid() {
        assertEquals("dd/MM/yyyy", DatePattern.resolve("DAY_MONTH_YEAR_SLASH"))
        assertEquals("yyyy-MM-dd", DatePattern.resolve("ISO"))
        assertEquals("EEE d MMM", DatePattern.resolve("SHORT"))
        assertEquals("Sat 28 Nov", DatePattern.format(saturday, "SHORT"))
    }

    @Test fun aBrokenValueFallsBackToTheDefault() {
        assertEquals(DatePattern.DEFAULT, DatePattern.resolve(""))
        assertEquals(DatePattern.DEFAULT, DatePattern.resolve("hello"))
        assertEquals("Sat 28 Nov 2026", DatePattern.format(saturday, "ddd"))
    }

    @Test fun checkExplainsWhyAPatternIsRefused() {
        assertNull(DatePattern.check("dd/MM/yyyy"))
        assertNull(DatePattern.check("EEEE, d MMMM yyyy"))
        assertNull(DatePattern.check("'Day' d"))
        assertNotNull(DatePattern.check(""))
        assertNotNull(DatePattern.check("   "))
        assertNotNull(DatePattern.check("hello"))
        assertNotNull(DatePattern.check("ddd/MM"))
        assertNotNull(DatePattern.check("yyy"))
        assertNotNull(DatePattern.check("'open"))
        assertNotNull(DatePattern.check("//--"))
        assertNotNull(DatePattern.check("d".repeat(2) + " ".repeat(30)))
    }

    @Test fun withoutYearTakesThePunctuationWithIt() {
        assertEquals("EEE d MMM", DatePattern.withoutYear("EEE d MMM yyyy"))
        assertEquals("dd/MM", DatePattern.withoutYear("dd/MM/yyyy"))
        assertEquals("MM/dd", DatePattern.withoutYear("MM/dd/yyyy"))
        assertEquals("MM-dd", DatePattern.withoutYear("yyyy-MM-dd"))
        assertEquals("MMM d", DatePattern.withoutYear("MMM d, yyyy"))
        assertEquals("EEE d MMM", DatePattern.withoutYear("EEE d MMM"))
        assertEquals("yyyy", DatePattern.withoutYear("yyyy"))
    }

    @Test fun withoutWeekday() {
        assertEquals("d MMM yyyy", DatePattern.withoutWeekday("EEE d MMM yyyy"))
        assertEquals("d MMMM", DatePattern.withoutWeekday("EEEE, d MMMM"))
        assertEquals("dd/MM/yyyy", DatePattern.withoutWeekday("dd/MM/yyyy"))
    }

    @Test fun dayMonthIsTheFormatWithNeitherYearNorWeekday() {
        assertEquals("28 Nov", DatePattern.format(saturday, DatePattern.withoutWeekday(DatePattern.withoutYear("EEE d MMM yyyy"))))
        assertEquals("28/11", DatePattern.format(saturday, DatePattern.withoutWeekday(DatePattern.withoutYear("dd/MM/yyyy"))))
    }

    @Test fun withYearAddsOneOnlyWhenMissing() {
        assertEquals("EEE d MMM yyyy", DatePattern.withYear("EEE d MMM"))
        assertEquals("dd/MM/yyyy", DatePattern.withYear("dd/MM/yyyy"))
        assertEquals("d/M/yy", DatePattern.withYear("d/M/yy"))
        assertEquals("dd/MM/yyyy", DatePattern.withYear("dd/MM"))
        assertEquals("MM-dd-yyyy", DatePattern.withYear("MM-dd"))
    }

    @Test fun aTypedFieldShowsOnlyWhatItCanReadBack() {
        assertEquals("d MMM yyyy", DatePattern.forTyping("EEE d MMM yyyy"))
        assertEquals("dd/MM/yyyy", DatePattern.forTyping("dd/MM/yyyy"))
        assertEquals("dd/MM/yyyy", DatePattern.forTyping("dd/MM/yy"))
        assertEquals("yyyy-MM-dd", DatePattern.forTyping("EEE d MMM"))
        assertEquals("yyyy-MM-dd", DatePattern.forTyping("'Day' d MMM yyyy"))
    }

    @Test fun monthFirstReadsTheOrder() {
        assertTrue(DatePattern.monthFirst("MM/dd/yyyy"))
        assertFalse(DatePattern.monthFirst("MMM d, yyyy"))
        assertFalse(DatePattern.monthFirst("dd/MM/yyyy"))
        assertTrue(DatePattern.monthFirst("yyyy-MM-dd")) // harmless: a year-first date is read on its own path
        assertFalse(DatePattern.monthFirst("d MMM yyyy"))
    }

    @Test fun clockShowsTwentyFourOrTwelveHours() {
        assertEquals("19:05", ClockText.format(19, 5))
        assertEquals("7:05 PM", ClockText.format(19, 5, hour12 = true))
        assertEquals("12:00 AM", ClockText.format(0, 0, hour12 = true))
        assertEquals("12:30 PM", ClockText.format(12, 30, hour12 = true))
        assertEquals("09:30:07", ClockText.format(9, 30, second = 7))
        assertEquals("9:30:07 AM", ClockText.format(9, 30, hour12 = true, second = 7))
        assertEquals("07:45", ClockText.ofMinute(7 * 60 + 45))
        assertEquals("00:00", ClockText.ofMinute(24 * 60))
    }
}
