package app.pokeplan.app.diag

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PerfTallyTest {
    @Test
    fun framesAreFiledUnderTheScreenShownAtThatTime() {
        val t = PerfTally()
        t.screen("Home")
        repeat(10) { t.frame(10, 1) }
        t.frame(40, 2)
        t.screen("Care")
        t.frame(800, 3)
        val home = t.frameStats.first { it.screen == "Home" }
        assertEquals(11, home.frames)
        assertEquals(1, home.over16)
        assertEquals(1, home.over32)
        assertEquals(0, home.frozen)
        val care = t.frameStats.first { it.screen == "Care" }
        assertEquals(1, care.frozen)
        assertEquals(800, care.worstMillis)
    }

    @Test
    fun theEventListKeepsOnlyTheNewestAndSlowFramesAreNoted() {
        val t = PerfTally(maxEvents = 3)
        repeat(5) { t.frame(200L + it, it.toLong()) }
        assertEquals(listOf(202L, 203L, 204L), t.recent.map { it.value })
    }

    @Test
    fun spansReportMedianAndNinetyFifthPercentileAndFlagSlowOnes() {
        val t = PerfTally(slowSpanMillis = 100)
        (1..100).forEach { t.span("save", it.toLong(), 0) }
        val s = t.spanSummary().single()
        assertEquals(100, s.count)
        assertEquals(50, s.p50)
        assertEquals(95, s.p95)
        assertEquals(100, s.max)
        assertEquals(1, t.recent.count { it.kind == "slow" })
    }

    @Test
    fun textIsOneLineAndShort() {
        assertEquals("a b c", PerfText.clean("a\nb\tc\r", 20))
        assertEquals(5, PerfText.clean("x".repeat(50), 5).length)
        val t = PerfTally()
        t.note(0, "stall\n", "n\tame", 1, "line1\nline2")
        val body = PerfText.body(t)
        assertFalse('\t' in body)
        assertTrue("line1 line2" in body)
    }

    @Test
    fun theReportHasHeaderBodyPreviousRunAndCrash() {
        val text = PerfText.report(listOf("version 1.0"), "BODY\n", "OLD\n", "CRASH")
        assertTrue("version 1.0" in text)
        assertTrue("PREVIOUS RUN" in text && "OLD" in text)
        assertTrue("LAST CRASH" in text && "CRASH" in text)
        assertFalse("PREVIOUS RUN" in PerfText.report(listOf(), "BODY\n", null, null))
    }

    @Test
    fun timeIsAClockInUtc() {
        assertEquals("01:02:03Z", PerfText.time((3600L + 120 + 3) * 1000))
    }

    @Test
    fun summaryNamesTheSlowestBusyScreen() {
        val t = PerfTally()
        t.screen("World")
        repeat(40) { t.frame(30, 0) }
        assertTrue(t.summaryLines().any { "World" in it })
        assertEquals(listOf("Nothing recorded yet. Use the app for a while, then come back."), PerfTally().summaryLines())
    }

    @Test
    fun aStackKeepsTheTopFramesAndTheAppsOwnFramesButNotTheFrameworkBetween() {
        val stack = listOf("java.util.A.x(A.java:1)", "java.util.B.y(B.java:2)", "java.util.C.z(C.java:3)") +
            (1..30).map { "kotlin.coroutines.F$it.run(F.kt:$it)" } + listOf("app.pokeplan.ui.Home.draw(Home.kt:9)", "app.pokeplan.ui.App.go(App.kt:4)")
        val text = PerfText.frames(stack)
        assertTrue("A.x" in text && "C.z" in text)
        assertTrue("Home.draw" in text && "App.go" in text)
        assertFalse("F7" in text)
    }
}
