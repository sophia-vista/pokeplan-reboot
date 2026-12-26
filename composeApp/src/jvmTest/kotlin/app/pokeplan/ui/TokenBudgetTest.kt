package app.pokeplan.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TokenBudgetTest {
    private val root = File("src/commonMain/kotlin/app/pokeplan/ui")

    private val dpGap = Regex("(padding|spacedBy|Spacer)\\([^)]*\\b\\d+\\.dp")
    private val rawColour = Regex("Color\\(0x")
    private val rawSp = Regex("\\b\\d+\\.sp\\b")

    private val dpBudget = mapOf(
        "plan/Growth.kt" to 1, "screens/BuddyStage.kt" to 2,
    )
    private val colourBudget = mapOf(
        "DayBackground.kt" to 10, "Scene.kt" to 1, "gear/GearLight.kt" to 1, "launcher/LauncherScreen.kt" to 1,
        "launcher/PmdUi.kt" to 2, "mint/Accounts.kt" to 1, "mint/CardColor.kt" to 3,
        "screens/BuddyStage.kt" to 2, "screens/Cutscenes.kt" to 1, "world/StoryPlayer.kt" to 12, "world/World.kt" to 5,
        "world/WorldArt.kt" to 13, "world/WorldGames2.kt" to 3,
    )
    private val spBudget = mapOf("plan/DayPlan.kt" to 1)

    private fun problems(rx: Regex, budget: Map<String, Int>): List<String> {
        val files = SourceScan.kotlinUnder(root, atLeast = 250).filterKeys { !it.startsWith("theme") }
        return SourceScan.budgetProblems(files.mapValues { (_, lines) -> lines.count { rx.containsMatchIn(it) } }.filterValues { it > 0 }, budget)
    }

    @Test
    fun gapsAndInsetsComeFromSpacingTokens() {
        val bad = problems(dpGap, dpBudget)
        assertTrue(bad.isEmpty(), "Literal dp in padding, spacedBy or Spacer: use Spacing.* / Sizes.* (see DESIGN_SYSTEM 12E):\n" + bad.joinToString("\n"))
    }

    @Test
    fun coloursComeFromThePalette() {
        val bad = problems(rawColour, colourBudget)
        assertTrue(bad.isEmpty(), "Raw Color(0x...): use a Pixel.* colour, or add one to the theme:\n" + bad.joinToString("\n"))
    }

    @Test
    fun textSizesComeFromTheTypography() {
        val bad = problems(rawSp, spBudget)
        assertTrue(bad.isEmpty(), "Raw .sp: use MaterialTheme.typography:\n" + bad.joinToString("\n"))
    }

    @Test
    fun theRulesCatchLiteralsAndNothingElse() {
        assertTrue(dpGap.containsMatchIn("Modifier.padding(12.dp)") && rawColour.containsMatchIn("Color(0xFF00FF00)") && rawSp.containsMatchIn("fontSize = 14.sp"))
        assertFalse(dpGap.containsMatchIn("Modifier.padding(Spacing.M).size(12.dp)") || rawColour.containsMatchIn("Color.Black") || rawSp.containsMatchIn("size.sp"))
    }
}
