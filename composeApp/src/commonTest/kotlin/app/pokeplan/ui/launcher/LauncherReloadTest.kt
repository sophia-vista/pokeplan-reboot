package app.pokeplan.ui.launcher

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LauncherReloadTest {
    @Test
    fun settingsErasedElsewhereReplaceTheOnesHeld() {
        val held = LauncherPrefs().pin("pkg.Phone")
        assertNull(held.changedOnDisk(held.encode()))
        assertEquals(LauncherPrefs().encode(), held.changedOnDisk(null)?.encode())
    }
}
