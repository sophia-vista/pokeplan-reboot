package app.pokeplan.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class DisplaySettingsGuardTest {
    private val roots = listOf(File("src/commonMain/kotlin"), File("../androidApp/src/main/kotlin"))

    private val rules = listOf(
        Rule("Date built by hand, use AppFormats", Regex("DateTimeFormatter|ofPattern\\(|HH:mm"), setOf("LocketRunner.kt")),
        Rule(
            "Raw Reduce motion misses the phone's own setting, use stillMotion()", Regex("settings\\.reduceMotion"),
            setOf("App.kt", "Menu.kt", "Settings.kt", "LauncherScreen.kt", "Town.kt", "MainActivity.kt", "CameraActivity.kt", "GlanceWidgets.kt"),
        ),
    )

    private class Rule(val why: String, val pattern: Regex, val allowed: Set<String>)

    @Test
    fun screensFollowTheMeSettings() {
        val files = roots.flatMap { root -> root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList() }
        assertTrue(files.size > 100, "Sources not found")
        val offenders = rules.flatMap { rule ->
            files.filter { it.name !in rule.allowed }.flatMap { f ->
                f.readLines().mapIndexedNotNull { i, line -> if (rule.pattern.containsMatchIn(line)) "${f.name}:${i + 1}: ${rule.why}" else null }
            }
        }
        assertTrue(offenders.isEmpty(), offenders.joinToString("\n"))
    }
}
