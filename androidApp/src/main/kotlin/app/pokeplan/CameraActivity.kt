package app.pokeplan

import android.app.KeyguardManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.app.CameraPrefs
import app.pokeplan.app.gear.changeCamera
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.StoreWrites
import app.pokeplan.platform.AndroidCameraHost
import app.pokeplan.platform.AndroidSensorFeed
import app.pokeplan.platform.CameraPrefsFile
import app.pokeplan.ui.gear.CameraPermission
import app.pokeplan.ui.gear.CompositionCamera
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * PokéLife Camera (GEAR 5.24A.4): the Composition Camera on its own, so a photo is a tap away and never waits for the app to open.
 * It starts at once from the camera's small private file; when the phone is unlocked it then opens the save for the favourites and
 * keeps them in step. Over the lock screen ([MediaStore.ACTION_STILL_IMAGE_CAMERA_SECURE]) it never opens the save, the calendar or the
 * Keystore, opens no photo and no part of the app, and ignores the location switch.
 */
class CameraActivity : ComponentActivity() {
    private var store: GameStore? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The same rule as the app: phones stay portrait (the camera turns its buttons and guide itself), tablets rotate.
        requestedOrientation = if (resources.configuration.smallestScreenWidthDp < 600) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        val keyguard = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
        val secure = intent?.action == MediaStore.ACTION_STILL_IMAGE_CAMERA_SECURE && keyguard?.isKeyguardLocked == true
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
            // Unlocked only: open the save off the main thread, after the view is already live, and take its copy of the choices.
            LaunchedEffect(Unit) {
                if (secure) return@LaunchedEffect
                val opened = withContext(Dispatchers.IO) { runCatching { widgetStore(applicationContext) }.getOrNull() } ?: return@LaunchedEffect
                store = opened
                prefs = opened.data.gear.camera
                haptics = opened.data.settings.haptics
                reduce = opened.data.settings.reduceMotion
            }
            PixelTheme(dark) {
                CompositionLocalProvider(LocalReduceMotion provides reduce) {
                    Column(Modifier.fillMaxSize().background(Pixel.Paper).systemBarsPadding().verticalScroll(rememberScrollState()).padding(Spacing.M)) {
                        CameraPermission(host) {
                            CompositionCamera(
                                host, prefs,
                                change = { update ->
                                    val next = update(prefs)
                                    prefs = next
                                    host.keepPrefs(next, haptics, reduce)
                                    store?.changeCamera(update)
                                },
                                sensors = sensors, hapticsOn = haptics, reduceMotion = reduce,
                                onOpenApp = { startActivity(Intent(this@CameraActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                                startFront = front,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Leaving the screen: let a changed choice reach the disk before the system may end the process (unlocked only; locked never opened the save).
        if (store != null) Thread({ StoreWrites.flush(1_000) }, "store-flush").start()
    }

    companion object {
        const val EXTRA_FRONT = "app.pokeplan.FRONT"
        private const val PAPER_LIGHT = 0xFFF7F5F0.toInt()
        private const val PAPER_DARK = 0xFF14151F.toInt()
    }
}
