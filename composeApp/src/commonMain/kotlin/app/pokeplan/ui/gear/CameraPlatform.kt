package app.pokeplan.ui.gear

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import app.pokeplan.app.CameraPrefs

data class CameraSettings(val front: Boolean, val shape: PhotoShape, val portrait: Boolean, val enhance: CameraEnhance = CameraEnhance.OFF)

enum class CameraEnhance(val label: String) { OFF("Enhance off"), HDR("HDR"), NIGHT("Night") }

enum class CameraEffect { LEVEL, SELECT }

class CameraStatus(
    val zoom: Float = 1f,
    val zoomMin: Float = 1f,
    val zoomMax: Float = 1f,
    val hasFlash: Boolean = false,
    val exposureLow: Int = 0,
    val exposureHigh: Int = 0,
    val ready: Boolean = false,
    val problem: String? = null,
    val turns: Int = 0,
    val enhancements: List<CameraEnhance> = emptyList(),
)

class PhotoSaved(val place: String, val uri: String)

interface CameraController {
    fun setZoom(ratio: Float)
    fun setFlash(mode: CameraFlash)

    fun focus(x: Float, y: Float)

    fun setExposure(index: Int)

    fun capture(done: (PhotoSaved?, String?) -> Unit)

    fun setFeedback(haptics: Boolean, sound: Boolean)

    fun feedback(effect: CameraEffect)

    fun setLocation(on: Boolean, result: (Boolean) -> Unit = {})
}

interface CameraHost {
    fun hasCamera(): Boolean
    fun granted(): Boolean

    fun ask(then: (Boolean) -> Unit)

    fun openSettings()

    fun view(uri: String)

    val locked: Boolean get() = false

    fun thumbnail(uri: String, size: Int): ImageBitmap? = null

    fun keepPrefs(prefs: CameraPrefs, haptics: Boolean, reduceMotion: Boolean) {}

    @Composable
    fun Viewfinder(settings: CameraSettings, modifier: Modifier, onController: (CameraController?) -> Unit, onStatus: (CameraStatus) -> Unit)
}
