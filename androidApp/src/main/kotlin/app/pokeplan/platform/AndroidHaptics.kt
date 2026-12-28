package app.pokeplan.platform

import app.pokeplan.app.platform.HapticPlayer
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

internal fun phoneVibrator(context: Context): Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
} else {
    @Suppress("DEPRECATION")
    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
}

class AndroidHaptics(context: Context) : HapticPlayer {
    private val vibrator: Vibrator? = phoneVibrator(context)

    override fun tick() {
        try {
            val v = vibrator?.takeIf { it.hasVibrator() } ?: return
            v.vibrate(VibrationEffect.createOneShot(25, 120))
        } catch (e: Exception) {
        }
    }
}
