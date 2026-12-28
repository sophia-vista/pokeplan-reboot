package app.pokeplan

import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.pokeplan.platform.AndroidPhoneState
import app.pokeplan.reminders.WakeClock
import app.pokeplan.reminders.WakeService
import app.pokeplan.ui.gear.WakeScreen

class WakeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = if (resources.configuration.smallestScreenWidthDp < 600) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val display = WakeClock.shelf(this).display
        val still = AndroidPhoneState(applicationContext).systemReduceMotion
        setContent {
            val rings by WakeService.ringing.collectAsState()
            LaunchedEffect(rings.isEmpty()) { if (rings.isEmpty()) finishAndRemoveTask() }
            BackHandler { }
            WakeScreen(
                rings, display = display, reduceMotion = still,
                onStop = { WakeService.stop(applicationContext) },
                onSnooze = { WakeService.snooze(applicationContext) },
            )
        }
    }
}
