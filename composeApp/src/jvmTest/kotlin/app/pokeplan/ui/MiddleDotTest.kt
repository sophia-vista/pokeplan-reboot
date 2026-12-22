package app.pokeplan.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class MiddleDotTest {
    private val root = File("src/commonMain/kotlin/app/pokeplan")

    private val pending = setOf("Planner.kt", "DayPlan.kt", "Gear.kt", "Help.kt", "Overview.kt", "Accounts.kt", "AccountList.kt", "Mint.kt")

    private val literal = Regex("\"((?:[^\"\\\\]|\\\\.)*)\"")
    private val separator = Regex(" (·|\\\\u00[Bb]7) ")

    @Test
    fun noCopyUsesAMiddleDotAsASeparator() {
        val offenders = root.walkTopDown().filter { it.isFile && it.extension == "kt" && it.name !in pending }.flatMap { f ->
            var inComment = false
            f.readLines().mapIndexedNotNull { i, raw ->
                val line = raw.trim()
                if (line.startsWith("/*")) inComment = true
                val skip = inComment || line.startsWith("//") || line.startsWith("*")
                if (line.contains("*/")) inComment = false
                if (skip) null
                else literal.findAll(line).map { it.groupValues[1] }.firstOrNull { separator.containsMatchIn(it) }?.let { "${f.relativeTo(root)}:${i + 1}: \"$it\"" }
            }.asSequence()
        }.toList()
        assertTrue(offenders.isEmpty(), "Middle dot separators (use a comma, DESIGN_SYSTEM 5.7):\n" + offenders.joinToString("\n"))
    }
}
