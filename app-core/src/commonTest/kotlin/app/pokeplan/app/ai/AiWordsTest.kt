package app.pokeplan.app.ai

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate

class AiWordsTest {
    private val today = LocalDate(2026, 12, 23)

    private fun day(text: String, past: Boolean = false, monthFirst: Boolean = false) = AiWords.date(text, today, past, monthFirst)?.toString()

    @Test fun readsDayWords() {
        assertEquals("2026-12-24", day("Tomorrow"))
        assertEquals("2026-12-25", day("fri"))
        assertEquals("2026-12-18", day("fri", past = true))
        assertEquals("2026-12-23", day("wednesday", past = true))
        assertEquals("2026-12-30", day("wed"))
        assertEquals("2026-12-18", day("last friday"))
        assertEquals("2026-12-26", day("in 3 days"))
        assertEquals("2026-12-16", day("1 week ago", past = true))
    }

    @Test fun aDayWithoutAYearFallsOnTheRightSide() {
        assertEquals("2027-01-04", day("Jan 4"))
        assertEquals("2026-01-04", day("4 January", past = true))
        assertEquals("2026-12-20", day("Dec 20", past = true))
    }

    @Test fun numericDatesFollowThePlayersOrder() {
        assertEquals("2027-04-01", day("4/1/2027", monthFirst = true))
        assertEquals("2027-01-04", day("4/1/2027"))
        assertEquals("2027-01-25", day("25/1/2027", monthFirst = true))
    }

    @Test fun readsTimesAndBoth() {
        assertEquals("21:00", AiWords.time("9pm"))
        assertEquals("09:30", AiWords.time("at 9:30"))
        assertEquals("2026-12-24T17:00", AiWords.dateTime("tomorrow at 5pm", today))
        assertEquals("2027-01-04T23:59", AiWords.dateTime("Jan 4", today))
        assertNull(AiWords.dateTime("soon", today))
    }
}
