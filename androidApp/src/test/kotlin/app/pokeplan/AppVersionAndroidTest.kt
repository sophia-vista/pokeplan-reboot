package app.pokeplan

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.pokeplan.ui.AppVersion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppVersionAndroidTest {
    @Test
    fun usesTheApkVersionNameAndANonNegativeBuild() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        assertEquals(info.versionName, AppVersion.NAME)
        assertTrue(AppVersion.BUILD >= 0)
    }
}
