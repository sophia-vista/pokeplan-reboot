package app.pokeplan.integrations.huawei

import app.pokeplan.heal.Imported
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Cycle Calendar's Period records page, written from the owner's screenshot of 30 November 2026. */
class HuaweiCycleTest {
    private val utc = TimeZone.UTC
    private val now = LocalDateTime(2026, 11, 30, 23, 50).toInstant(utc).toEpochMilliseconds()
    private fun n(text: String) = ScreenNode(text)

    private val records = ScreenCapture(1, "H5proWebViewContainerActivity", listOf(
        n("Period records"), n("Avg period"), n("4 days"), n("Avg cycle"), n("31 days"), n("2026"),
        n("Current cycle: 8 days"), n("Started on 11/23"),
        n("Cycle: 31 days"), n("10/23–11/22"),
        n("Cycle: 28 days"), n("09/25–10/22"),
        n("Cycle: 39 days"), n("08/17–09/24"),
    ))

    private fun periods(vararg s: ScreenCapture) = HuaweiRecords.read(HuaweiSeen(s.toList()), now, utc).filterIsInstance<Imported.Period>().associate { it.id to it }

    @Test fun eachCycleGivesItsFirstDayAndLength() {
        val p = periods(records)
        assertEquals(setOf("period:2026-11-23", "period:2026-10-23", "period:2026-09-25", "period:2026-08-17"), p.keys)
        assertEquals(null, p.getValue("period:2026-11-23").cycleDays, "the current cycle has no length yet")
        assertEquals(31, p.getValue("period:2026-10-23").cycleDays)
        assertEquals(28, p.getValue("period:2026-09-25").cycleDays)
        assertEquals(LocalDate(2026, 8, 17), p.getValue("period:2026-08-17").day)
    }

    @Test fun aCycleThatCrossesTheNewYearStartsInTheYearBefore() {
        val page = ScreenCapture(2, "H5proWebViewContainerActivity", listOf(n("2026"), n("Cycle: 31 days"), n("12/19–01/18")))
        val p = periods(page)
        assertEquals(setOf("period:2025-12-19"), p.keys)
        assertEquals(31, p.getValue("period:2025-12-19").cycleDays)
    }

    @Test fun theCalendarAndOtherPagesGiveNothing() {
        val calendar = ScreenCapture(3, "H5proWebViewContainerActivity", listOf(n("Cycle Calendar"), n("Fertile window starts in 4 days"), n("Cycle30 days total"), n("Period ended")))
        assertTrue(periods(calendar).isEmpty())
    }

    @Test fun periodsAreCountedUnderTheCycleSource() {
        val parts = HuaweiRecords.sourceRecords(HuaweiSeen(listOf(records)), now, utc)
        assertEquals(4, parts.getValue("cycle").size)
    }
}
