package app.pokeplan.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Screens take their gaps, insets and sizes from the tokens in `theme/PixelTheme.kt` (`Spacing`, `Sizes`, `pageFrame()`), and their
 * colours from `Pixel`. A literal `12.dp` in a padding or a raw `Color(0x...)` is how two screens end up with different margins.
 *
 * This is a ratchet: each file may keep the count below (art placement, scene palettes) but never exceed it, and a new file starts at 0.
 * Lower a number when you remove a literal; to add one, use a token instead (or add a token to the theme).
 */
class TokenBudgetTest {
    private val root = File("src/commonMain/kotlin/app/pokeplan/ui")

    private val dpGap = Regex("(padding|spacedBy|Spacer)\\([^)]*\\b\\d+\\.dp")
    private val rawColour = Regex("Color\\(0x")
    private val rawSp = Regex("\\b\\d+\\.sp\\b")

    private val dpBudget = mapOf(
        "care/Care.kt" to 1, "plan/Growth.kt" to 1, "screens/BuddyStage.kt" to 2,
    )
    private val colourBudget = mapOf(
        "DayBackground.kt" to 10, "Scene.kt" to 1, "base/BaseRoom.kt" to 1, "gear/GearLight.kt" to 1, "launcher/LauncherScreen.kt" to 1,
        "launcher/PmdUi.kt" to 2, "media/PhotoViewerScreen.kt" to 1, "mint/Accounts.kt" to 1, "mint/CardColor.kt" to 3,
        "screens/BuddyStage.kt" to 2, "screens/Cutscenes.kt" to 1, "world/StoryPlayer.kt" to 12, "world/World.kt" to 6,
        "world/WorldArt.kt" to 16, "world/WorldGames2.kt" to 3,
    )
    private val spBudget = mapOf("plan/DayPlan.kt" to 1)

    private fun over(rx: Regex, budget: Map<String, Int>): List<String> =
        root.walkTopDown().filter { it.isFile && it.extension == "kt" && !it.relativeTo(root).path.startsWith("theme") }.mapNotNull { f ->
            val name = f.relativeTo(root).path
            val n = f.readLines().count { rx.containsMatchIn(it) }
            val allowed = budget[name] ?: 0
            if (n > allowed) "$name: $n (budget $allowed)" else null
        }.toList()

    @Test
    fun gapsAndInsetsComeFromSpacingTokens() {
        val bad = over(dpGap, dpBudget)
        assertTrue(bad.isEmpty(), "Literal dp in padding, spacedBy or Spacer: use Spacing.* / Sizes.* (see DESIGN_SYSTEM 12E):\n" + bad.joinToString("\n"))
    }

    @Test
    fun coloursComeFromThePalette() {
        val bad = over(rawColour, colourBudget)
        assertTrue(bad.isEmpty(), "Raw Color(0x...): use a Pixel.* colour, or add one to the theme:\n" + bad.joinToString("\n"))
    }

    @Test
    fun textSizesComeFromTheTypography() {
        val bad = over(rawSp, spBudget)
        assertTrue(bad.isEmpty(), "Raw .sp: use MaterialTheme.typography:\n" + bad.joinToString("\n"))
    }
}
