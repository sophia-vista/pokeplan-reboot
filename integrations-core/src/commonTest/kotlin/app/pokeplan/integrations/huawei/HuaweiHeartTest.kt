package app.pokeplan.integrations.huawei

import app.pokeplan.heal.Imported
import app.pokeplan.heal.VitalType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The Heart card's pages, written from the owner's screenshots of 30 November 2026 (Day page, All data list). */
class HuaweiHeartTest {
    private val utc = TimeZone.UTC
    private val now = LocalDateTime(2026, 11, 30, 23, 50).toInstant(utc).toEpochMilliseconds()
    private fun n(text: String) = ScreenNode(text)

    private val dayPage = ScreenCapture(1, "FrameLayout", listOf(
        n("Heart"), n("Day"), n("Week"), n("Month"), n("Year"), n("Nov 30 (Mon)"),
        n("57–165"), n("bpm"), n("Heart rate range"), n("94"), n("Last updated 23:36"), n("Resting heart rate 75 bpm"),
        n("Heart rate"), n("HRV"), n("View all data"),
    ))

    private val allData = ScreenCapture(2, "FrameLayout", listOf(
        n("All data"), n("Heart rate"), n("High HR"), n("Low HR"), n("HRV"), n("November 2026"),
        n("57–165 bpm"), n("11/30"), n("55–130 bpm"), n("11/29"), n("56–160 bpm"), n("11/28"),
    ))

    private fun vitals(vararg s: ScreenCapture) = HuaweiRecords.read(HuaweiSeen(s.toList()), now, utc).filterIsInstance<Imported.Vital>().associate { it.id to it.value }

    @Test fun theDayPageGivesTheRangeAndTheRestingRate() {
        val v = vitals(dayPage)
        assertEquals(57.0, v["heartlow:2026-11-30"])
        assertEquals(165.0, v["hearthigh:2026-11-30"])
        assertEquals(75.0, v["restingheartrate:2026-11-30"])
    }

    @Test fun theAllDataListGivesOneRangePerDay() {
        val v = vitals(allData)
        assertEquals(setOf("heartlow:2026-11-30", "hearthigh:2026-11-30", "heartlow:2026-11-29", "hearthigh:2026-11-29", "heartlow:2026-11-28", "hearthigh:2026-11-28"), v.keys)
        assertEquals(130.0, v["hearthigh:2026-11-29"])
        assertEquals(56.0, v["heartlow:2026-11-28"])
    }

    @Test fun aHeartPageWinsOverTheHealthPageCardForTheSameDay() {
        val card = ScreenCapture(
            now - 1000, "MainActivity",
            listOf(ScreenNode("Heart", viewId = "com.huawei.health:id/function_set_items_title"), ScreenNode("Heart rate 94 bpm", viewId = "com.huawei.health:id/function_set_items_data")),
        )
        val records = HuaweiRecords.read(HuaweiSeen(listOf(card, dayPage)), now, utc).filterIsInstance<Imported.Vital>()
        assertEquals(1, records.count { it.id == "heartlow:2026-11-30" })
        assertEquals(57.0, records.first { it.id == "heartlow:2026-11-30" }.value)
    }

    @Test fun otherPagesAndNonsenseGiveNothing() {
        val week = ScreenCapture(3, "FrameLayout", listOf(n("Nov 24 - Nov 30"), n("1200–1650 bpm"), n("Resting heart rate 8 bpm")))
        assertTrue(vitals(week).isEmpty())
        assertEquals(HuaweiOutcome.READ, HuaweiSources.byId("heart")!!.support)
    }

    @Test fun heartReadsAreCountedUnderHeart() {
        val parts = HuaweiRecords.sourceRecords(HuaweiSeen(listOf(dayPage, allData)), now, utc)
        assertTrue(parts.getValue("heart").filterIsInstance<Imported.Vital>().any { it.type == VitalType.RESTING_HEART_RATE })
    }
}
