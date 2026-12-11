package app.pokeplan.ui.gear

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import app.pokeplan.app.CameraPrefs

/** What the live view is bound to: which camera, the shape of the saved picture (GEAR 5.24) and the enhancement (5.24A.3). [portrait] is the window's shape. */
data class CameraSettings(val front: Boolean, val shape: PhotoShape, val portrait: Boolean, val enhance: CameraEnhance = CameraEnhance.OFF)

/** HDR and Night are only offered when the phone's camera extensions report them (GEAR 5.24A.3). */
enum class CameraEnhance(val label: String) { OFF("Enhance off"), HDR("HDR"), NIGHT("Night") }

/** Feedback the screen asks the phone to give (GEAR 5.24A.2); the shutter, saved and failed ones the host plays itself when it takes a photo. */
enum class CameraEffect { LEVEL, SELECT }

/** What the camera reports about itself after it is bound; the zoom and exposure ranges are the camera's own, never assumed. */
class CameraStatus(
    val zoom: Float = 1f,
    val zoomMin: Float = 1f,
    val zoomMax: Float = 1f,
    val hasFlash: Boolean = false,
    val exposureLow: Int = 0,
    val exposureHigh: Int = 0,
    val ready: Boolean = false,
    val problem: String? = null,
    /** How the phone is held, in clockwise quarter turns from the window's upright (GEAR 5.24A.1). */
    val turns: Int = 0,
    /** The enhancements this camera offers right now (empty when none, or not known yet). */
    val enhancements: List<CameraEnhance> = emptyList(),
)

/** A photo that is now in the gallery: [place] is the folder in words, [uri] opens it. */
class PhotoSaved(val place: String, val uri: String)

/** What the Composition Camera screen asks of the running camera. All calls come from the main thread. */
interface CameraController {
    fun setZoom(ratio: Float)
    fun setFlash(mode: CameraFlash)

    /** Focus and meter at ([x], [y]) in 0..1 of the live view. */
    fun focus(x: Float, y: Float)

    /** Exposure compensation as the camera's own index (see [CameraStatus.exposureLow] and [CameraStatus.exposureHigh]). */
    fun setExposure(index: Int)

    /** Takes one photo and saves it to the gallery; [done] gets the saved photo, or a problem in words. The shutter, saved and failed feedback is played here. */
    fun capture(done: (PhotoSaved?, String?) -> Unit)

    /** Which feedback the phone plays: the haptics (already ANDed with the app's own switch) and the shutter sound. */
    fun setFeedback(haptics: Boolean, sound: Boolean)

    /** Plays one UI haptic effect, if haptics are on. */
    fun feedback(effect: CameraEffect)

    /** Adds the phone's last known location to a photo; turning it on asks the permission and calls [result] with whether it was given. Never done in locked mode. */
    fun setLocation(on: Boolean, result: (Boolean) -> Unit = {})
}

/**
 * The phone side of the Composition Camera (GEAR 5.24): the permission, the live view and the shutter. The guide is drawn by the
 * common screen over [Viewfinder]; nothing here knows about guides, and nothing is uploaded. The camera runs only while
 * [Viewfinder] is in the composition and the app is in front.
 */
interface CameraHost {
    fun hasCamera(): Boolean
    fun granted(): Boolean

    /** Asks for the camera permission (calls [then] at once when it is already given). */
    fun ask(then: (Boolean) -> Unit)

    /** Opens the phone's settings page for this app, for a permission that was refused. */
    fun openSettings()

    /** Opens a saved photo in the gallery. Does nothing in locked mode. */
    fun view(uri: String)

    /** True when the camera is showing over the lock screen (GEAR 5.24A.4): nothing but the camera and this session's photos. */
    val locked: Boolean get() = false

    /** A small picture of a saved photo, or null if it cannot be read. Call off the main thread. */
    fun thumbnail(uri: String, size: Int): ImageBitmap? = null

    /** Keeps a copy of the choices where the camera screen can read them without opening the save (GEAR 5.24A.5). */
    fun keepPrefs(prefs: CameraPrefs, haptics: Boolean, reduceMotion: Boolean) {}

    @Composable
    fun Viewfinder(settings: CameraSettings, modifier: Modifier, onController: (CameraController?) -> Unit, onStatus: (CameraStatus) -> Unit)
}
