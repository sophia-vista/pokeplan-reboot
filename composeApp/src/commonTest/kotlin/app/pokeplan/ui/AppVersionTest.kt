package app.pokeplan.ui

import kotlin.test.Test
import kotlin.test.assertTrue

class AppVersionTest {
    @Test
    fun versionNameHasThreeNumbersAndBuildIsNotNegative() {
        assertTrue(Regex("""\d+\.\d+\.\d+""").matches(AppVersion.NAME), AppVersion.NAME)
        assertTrue(AppVersion.BUILD >= 0)
    }
}
