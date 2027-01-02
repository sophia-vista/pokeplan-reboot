package app.pokeplan.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class EngineCopiesTest {
    private class Job(val pattern: Regex, val home: String, val use: String)

    private val roots = listOf("../world-core/src/commonMain/kotlin" to 60, "../pokemon-core/src/commonMain/kotlin" to 40, "../app-core/src/commonMain/kotlin" to 60, "src/commonMain/kotlin/app/pokeplan/ui" to 250)

    private val jobs = listOf(
        Job(Regex("Effectiveness\\.\\w+(, *Effectiveness\\.\\w+)* *->"), "TypeChart.kt", "a row of TypeStrength"),
        Job(Regex("AWAY\\w*\\)?\\.coerceAtLeast|coerceAtMost\\([^)]*(AWAY|away)|coerceIn\\([^)]*AWAY|min(Of)?\\([^)]*(now|elapsed)[^)]*AWAY"), "TimeAway.kt", "TimeAway"),
        Job(Regex("same\\(-?\\d, -?\\d\\)\\) \\d|mask or \\(1 shl"), "WallPieces.kt", "WallPieces"),
    )

    private fun copies(lines: List<String>): List<Pair<Int, Job>> =
        SourceScan.code(lines).flatMap { (i, line) -> jobs.filter { it.pattern.containsMatchIn(line) }.map { i + 1 to it } }

    @Test
    fun noGameWritesItsOwnTypeStrengthsWallsOrTimeAway() {
        val problems = roots.flatMap { (root, least) ->
            SourceScan.kotlinUnder(File(root), atLeast = least).flatMap { (path, lines) ->
                copies(lines).filter { (_, job) -> !path.endsWith("/${job.home}") }.map { (line, job) -> "$path:$line. Use ${job.use}" }
            }
        }
        assertEquals(emptyList(), problems)
    }

    @Test
    fun theRulesCatchACopyAndNothingElse() {
        fun hits(line: String) = copies(listOf(line)).map { it.second.home }
        assertEquals(listOf("TypeChart.kt"), hits("Effectiveness.SUPER -> 2.0"))
        assertEquals(listOf("TimeAway.kt"), hits("val real = min(now - trip.settledTo, MAX_AWAY_MILLIS)"))
        assertEquals(listOf("TimeAway.kt"), hits("val elapsed = minOf(elapsedRaw, SafariIdle.AWAY_MILLIS)"))
        assertEquals(listOf("TimeAway.kt"), hits("val ahead = (state.at - now - AWAY_MILLIS).coerceAtLeast(0)"))
        assertEquals(listOf("TimeAway.kt"), hits("(now - park.takenFrom).coerceIn(0, AWAY_MILLIS)"))
        assertEquals(listOf("WallPieces.kt"), hits("(if (same(0, -1)) 1 else 0)"))
        listOf("TimeAway.counted(state.at, now, AWAY_MILLIS)", "share * away / AWAY_MILLIS", "TypeChart.against(own, it) == Effectiveness.SUPER").forEach { assertEquals(emptyList(), hits(it), it) }
    }
}
