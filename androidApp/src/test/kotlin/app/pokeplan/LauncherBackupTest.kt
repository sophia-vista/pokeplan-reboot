package app.pokeplan

import android.content.Context
import app.pokeplan.app.storage.StoreWrites
import app.pokeplan.data.BackupBundle
import app.pokeplan.ui.launcher.LauncherPrefs
import app.pokeplan.ui.launcher.WidgetArea
import app.pokeplan.ui.launcher.WidgetKind
import app.pokeplan.ui.launcher.WidgetSlot
import app.pokeplan.ui.launcher.hostedWidgetIds
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import app.pokeplan.app.plan.addTask

@RunWith(RobolectricTestRunner::class)
class LauncherBackupTest : AndroidTestBase() {
    private val stored get() = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    private fun save(prefs: LauncherPrefs) = stored.edit().putString("prefs", prefs.encode()).commit()
    private fun saved() = LauncherPrefs.decode(stored.getString("prefs", null))
    private fun widget(id: Int) = WidgetSlot(WidgetArea.TODAY, WidgetKind.ANDROID, id.toString())
    private fun haveSomethingSaved() { widgetStore(context).addTask("Water the plants"); StoreWrites.flush() }

    @Test fun theHomeLayoutGoesIntoABackupAndComesBack() {
        haveSomethingSaved()
        save(LauncherPrefs().pin("pkg.Maps"))
        val docs = LiveStore.get(context)!!.live.snapshot()
        val text = BackupBundle.encode(docs, 1, 1L)

        save(LauncherPrefs().pin("pkg.Other"))
        val ready = BackupBundle.stage(text, Int.MAX_VALUE) as BackupBundle.Staged.Ready
        LiveStore.get(context)!!.live.replaceAll(mapOf(BackupBundle.LAUNCHER to ready.documents.getValue(BackupBundle.LAUNCHER)), 2L)

        assertEquals(listOf("pkg.Maps"), saved().pinned)
    }

    @Test fun otherAppsWidgetsComeBackOnlyWhereThisPhoneStillHasThem() {
        haveSomethingSaved()
        save(LauncherPrefs().addWidget(widget(12)).addWidget(widget(15)))
        val layout = LiveStore.get(context)!!.live.snapshot().getValue(BackupBundle.LAUNCHER)

        save(LauncherPrefs().addWidget(widget(12)))
        LiveStore.get(context)!!.live.replaceAll(mapOf(BackupBundle.LAUNCHER to layout), 2L)

        assertEquals(setOf(12), saved().hostedWidgetIds())
        assertTrue(LiveStore.get(context)!!.live.read(BackupBundle.LAUNCHER) == null)
    }
}
