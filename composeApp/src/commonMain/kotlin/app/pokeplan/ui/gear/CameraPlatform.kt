package app.pokeplan.ui.gear

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** What the live view is bound to: which camera, and the shape of the saved picture (GEAR 5.24). [portrait] is the phone's held-upright shape. */
data class CameraSettings(val front: Boolean, val shape: PhotoShape, val portrait: Boolean)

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

    /** Takes one photo and saves it to the gallery; [done] gets the saved photo, or a problem in words. */
    fun capture(done: (PhotoSaved?, String?) -> Unit)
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

    /** Opens a saved photo in the gallery. */
    fun view(uri: String)

    @Composable
    fun Viewfinder(settings: CameraSettings, modifier: Modifier, onController: (CameraController?) -> Unit, onStatus: (CameraStatus) -> Unit)
}
