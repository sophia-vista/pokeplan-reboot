package app.pokeplan.ui

import app.pokeplan.ui.screens.Release
import app.pokeplan.ui.screens.releases
import kotlin.test.Test
import kotlin.test.assertEquals

class ChangelogTest {
    @Test
    fun readsVersionsAndJoinsWrappedBullets() {
        val text = "# Changelog\n\nIntro.\n\n## 0.2.0\n\nAbout the release.\n\n- **Food** — a [list](http://x) (#12)\n  wraps here.\n- `Two` (part of REP-037)\n\n## 0.1.0\n\n- Old. Not run on a phone.\n- Not run on a phone.\n"
        assertEquals(
            listOf(Release("0.2.0", listOf("About the release.", "**Food**, a list wraps here.", "Two")), Release("0.1.0", listOf("Old."))),
            releases(text),
        )
    }

    @Test
    fun keepsOnlyTheNewest() {
        val text = (12 downTo 1).joinToString("\n") { "## 0.$it.0\n\n- x\n" }
        assertEquals((12 downTo 3).map { "0.$it.0" }, releases(text).map { it.version })
    }
}
