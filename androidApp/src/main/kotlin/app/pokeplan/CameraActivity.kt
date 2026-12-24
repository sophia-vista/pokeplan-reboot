package app.pokeplan

import android.app.KeyguardManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.pokeplan.app.gear.changeCamera
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.StoreWrites
import app.pokeplan.platform.AndroidCameraHost
import app.pokeplan.platform.AndroidSensorFeed
import app.pokeplan.platform.CameraPrefsFile
import app.pokeplan.ui.gear.CameraScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CameraActivity : ComponentActivity() {
    private var store: GameStore? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = if (resources.configuration.smallestScreenWidthDp < 600) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        val keyguard = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
        val secure = intent?.action == ACTION_SECURE_CAMERA && keyguard?.isKeyguardLocked == true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) setShowWhenLocked(true)
        val dark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val host = AndroidCameraHost(this, secure)
        val sensors = AndroidSensorFeed(this)
        val saved = CameraPrefsFile.read(this)
        val front = intent?.getBooleanExtra(EXTRA_FRONT, false) == true
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(if (dark) PAPER_DARK else PAPER_LIGHT))
        setContent {
            var prefs by remember { mutableStateOf(saved.prefs) }
            var haptics by remember { mutableStateOf(saved.haptics) }
            var reduce by remember { mutableStateOf(saved.reduceMotion) }
            LaunchedEffect(Unit) {
                if (secure) return@LaunchedEffect
                val opened = withContext(Dispatchers.IO) { runCatching { widgetStore(applicationContext) }.getOrNull() } ?: return@LaunchedEffect
                store = opened
                prefs = opened.data.gear.camera
                haptics = opened.data.settings.haptics
                reduce = opened.data.settings.reduceMotion || app.pokeplan.platform.AndroidPhoneState(applicationContext).systemReduceMotion
            }
            CameraScreen(
                host, prefs,
                change = { update ->
                    val next = update(prefs)
                    prefs = next
                    host.keepPrefs(next, haptics, reduce)
                    store?.changeCamera(update)
                },
                sensors = sensors, hapticsOn = haptics, reduceMotion = reduce, dark = dark,
                onOpenApp = { startActivity(Intent(this@CameraActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                startFront = front,
            )
        }
    }

    override fun onStop() {
        super.onStop()
        if (store != null) Thread({ StoreWrites.flush(1_000) }, "store-flush").start()
    }

    companion object {
        const val ACTION_SECURE_CAMERA = "android.media.action.STILL_IMAGE_CAMERA_SECURE"
        const val EXTRA_FRONT = "app.pokeplan.FRONT"
        private const val PAPER_LIGHT = 0xFFF7F5F0.toInt()
        private const val PAPER_DARK = 0xFF14151F.toInt()
    }
}
