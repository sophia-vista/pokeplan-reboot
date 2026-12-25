package app.pokeplan.platform

import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import app.pokeplan.AndroidTestBase
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class AndroidImageViewerTest : AndroidTestBase() {
    @Test
    fun leavingABrightPictureKeepsTheFocusSessionsScreenFlag() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val viewer = AndroidImageViewer(activity)
        val content = activity.window.findViewById<View>(android.R.id.content)

        viewer.bright(true)
        shadowOf(activity.mainLooper).idle()
        assertTrue(content.keepScreenOn)

        viewer.bright(false)
        shadowOf(activity.mainLooper).idle()
        assertFalse(content.keepScreenOn)
        assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)
    }
}
