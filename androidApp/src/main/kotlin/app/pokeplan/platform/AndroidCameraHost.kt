package app.pokeplan.platform

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.media.MediaActionSound
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.util.Size
import android.util.Rational
import android.view.HapticFeedbackConstants
import android.view.OrientationEventListener
import android.view.Surface
import androidx.activity.ComponentActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.core.ZoomState
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import app.pokeplan.app.CameraPrefs
import app.pokeplan.ui.gear.CameraController
import app.pokeplan.ui.gear.CameraEffect
import app.pokeplan.ui.gear.CameraEnhance
import app.pokeplan.ui.gear.CameraFlash
import app.pokeplan.ui.gear.CameraHost
import app.pokeplan.ui.gear.CameraSettings
import app.pokeplan.ui.gear.CameraStatus
import app.pokeplan.ui.gear.DeviceTurns
import app.pokeplan.ui.gear.PhotoSaved
import app.pokeplan.ui.gear.PhotoShape
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * The Composition Camera's phone side (GEAR 5.24): CameraX preview and still capture, the camera permission and the gallery save.
 * The preview and the saved picture share one viewport, so the guide the screen draws over [Viewfinder] sits on exactly what is saved.
 * The camera is bound to the activity's lifecycle (it stops in the background) and released when the view leaves the screen.
 * Nothing is uploaded, no file name is remembered, and a photo carries a place only when the owner has switched that on (GEAR 5.24A.6).
 * [secure] is the camera opened over the lock screen (5.24A.4): it opens no photo, ignores the location switch and reads nothing but its own small file.
 */
class AndroidCameraHost(private val activity: ComponentActivity, private val secure: Boolean = false) : CameraHost {
    private val permission = PermissionAsker(activity, Manifest.permission.CAMERA)
    private val places = PermissionAsker(activity, Manifest.permission.ACCESS_COARSE_LOCATION)

    override val locked: Boolean get() = secure

    override fun hasCamera(): Boolean = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    override fun granted(): Boolean = permission.granted()

    override fun ask(then: (Boolean) -> Unit) = permission.ask(then)

    override fun openSettings() {
        try {
            activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
        }
    }

    override fun view(uri: String) {
        if (secure) return
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(uri), "image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
        }
    }

    override fun thumbnail(uri: String, size: Int): ImageBitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return try { activity.contentResolver.loadThumbnail(Uri.parse(uri), Size(size, size), null).asImageBitmap() } catch (e: Exception) { null }
    }

    override fun keepPrefs(prefs: CameraPrefs, haptics: Boolean, reduceMotion: Boolean) = CameraPrefsFile.write(activity, prefs, haptics, reduceMotion)

    @Composable
    override fun Viewfinder(settings: CameraSettings, modifier: Modifier, onController: (CameraController?) -> Unit, onStatus: (CameraStatus) -> Unit) {
        val context = LocalContext.current
        val view = remember {
            PreviewView(context).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }
        val session = remember { CameraSession(activity, view, places, secure) }
        session.report = onStatus
        DisposableEffect(session) {
            onController(session)
            onDispose { session.release(); onController(null) }
        }
        LaunchedEffect(settings) { session.bind(settings) }
        // The view scales its picture to fill and is not clipped by itself: without this, 1:1 shows more than is saved.
        AndroidView(factory = { view }, modifier = modifier.clipToBounds())
    }
}

private class CameraSession(
    private val activity: ComponentActivity,
    private val view: PreviewView,
    private val places: PermissionAsker,
    private val secure: Boolean,
) : CameraController {
    var report: (CameraStatus) -> Unit = {}
    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var still: ImageCapture? = null
    private var settings: CameraSettings? = null
    private var flashMode = CameraFlash.OFF
    private var zoomLive: LiveData<ZoomState>? = null
    private var released = false
    private var extensions: ExtensionsManager? = null
    private var turns = 0
    private var haptics = true
    private var sound = true
    private var location = false
    private var chime: MediaActionSound? = null
    private val tilt = object : OrientationEventListener(activity) {
        override fun onOrientationChanged(degrees: Int) {
            val next = DeviceTurns.fromDegrees(degrees, turns)
            if (next == turns) return
            turns = next
            still?.targetRotation = DeviceTurns.surfaceRotation(turns)
            publish(zoomLive?.value)
        }
    }
    private val zoomObserver = Observer<ZoomState> { publish(it) }

    fun bind(next: CameraSettings) {
        settings = next
        val future = ProcessCameraProvider.getInstance(activity)
        future.addListener({
            if (released) return@addListener
            try {
                val got = future.get()
                provider = got
                if (extensions != null) { rebind(); return@addListener }
                // The extensions manager answers a moment later; the camera opens plain first so the view is never waiting on it.
                rebind()
                val ask = ExtensionsManager.getInstanceAsync(activity, got)
                ask.addListener({
                    if (released) return@addListener
                    try { extensions = ask.get(); rebind() } catch (e: Exception) { }
                }, ContextCompat.getMainExecutor(activity))
            } catch (e: Exception) {
                report(CameraStatus(problem = "The camera could not be opened."))
            }
        }, ContextCompat.getMainExecutor(activity))
    }

    private fun rebind() {
        val p = provider ?: return
        val s = settings ?: return
        zoomLive?.removeObserver(zoomObserver)
        zoomLive = null
        camera = null
        still = null
        p.unbindAll()
        val base = if (s.front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        try {
            if (!p.hasCamera(base)) {
                report(CameraStatus(problem = if (s.front) "This phone has no front camera." else "This phone has no back camera."))
                return
            }
            val strategy = if (s.shape == PhotoShape.R16_9) AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY else AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
            val resolution = ResolutionSelector.Builder().setAspectRatioStrategy(strategy).build()
            val preview = Preview.Builder().setResolutionSelector(resolution).build().also { it.surfaceProvider = view.surfaceProvider }
            val image = ImageCapture.Builder()
                .setResolutionSelector(resolution)
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .setFlashMode(flashInt(flashMode))
                .setTargetRotation(DeviceTurns.surfaceRotation(turns))
                .build()
            val rotation = view.display?.rotation ?: Surface.ROTATION_0
            val ratio = if (s.portrait) Rational(s.shape.short, s.shape.long) else Rational(s.shape.long, s.shape.short)
            val viewport = ViewPort.Builder(ratio, rotation).setScaleType(ViewPort.FILL_CENTER).build()
            val group = UseCaseGroup.Builder().addUseCase(preview).addUseCase(image).setViewPort(viewport).build()
            val bound = try {
                p.bindToLifecycle(activity, selector(base, s.enhance), group)
            } catch (e: Exception) {
                // An extension that will not bind with this set of use cases: fall back to the plain camera.
                p.unbindAll()
                p.bindToLifecycle(activity, base, group)
            }
            camera = bound
            still = image
            zoomLive = bound.cameraInfo.zoomState.also { it.observe(activity, zoomObserver) }
            if (tilt.canDetectOrientation()) tilt.enable()
            publish(zoomLive?.value)
        } catch (e: Exception) {
            report(CameraStatus(problem = "The camera could not be started."))
        }
    }

    private fun modeOf(e: CameraEnhance): Int? = when (e) { CameraEnhance.HDR -> ExtensionMode.HDR; CameraEnhance.NIGHT -> ExtensionMode.NIGHT; CameraEnhance.OFF -> null }

    private fun selector(base: CameraSelector, want: CameraEnhance): CameraSelector {
        val manager = extensions ?: return base
        val mode = modeOf(want) ?: return base
        return try { if (manager.isExtensionAvailable(base, mode)) manager.getExtensionEnabledCameraSelector(base, mode) else base } catch (e: Exception) { base }
    }

    private fun offered(): List<CameraEnhance> {
        val manager = extensions ?: return emptyList()
        val s = settings ?: return emptyList()
        val base = if (s.front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        return listOf(CameraEnhance.HDR, CameraEnhance.NIGHT).filter { e -> try { manager.isExtensionAvailable(base, modeOf(e)!!) } catch (x: Exception) { false } }
    }

    private fun publish(zoom: ZoomState?) {
        val bound = camera ?: return
        val exposure = bound.cameraInfo.exposureState
        report(
            CameraStatus(
                zoom = zoom?.zoomRatio ?: 1f, zoomMin = zoom?.minZoomRatio ?: 1f, zoomMax = zoom?.maxZoomRatio ?: 1f,
                hasFlash = bound.cameraInfo.hasFlashUnit(),
                exposureLow = exposure.exposureCompensationRange.lower, exposureHigh = exposure.exposureCompensationRange.upper,
                ready = true, turns = turns, enhancements = offered(),
            ),
        )
    }

    private fun flashInt(mode: CameraFlash): Int = when (mode) {
        CameraFlash.OFF -> ImageCapture.FLASH_MODE_OFF
        CameraFlash.AUTO -> ImageCapture.FLASH_MODE_AUTO
        CameraFlash.ON -> ImageCapture.FLASH_MODE_ON
    }

    override fun setZoom(ratio: Float) {
        try { camera?.cameraControl?.setZoomRatio(ratio) } catch (e: Exception) { }
    }

    override fun setFlash(mode: CameraFlash) {
        flashMode = mode
        still?.flashMode = flashInt(mode)
    }

    override fun focus(x: Float, y: Float) {
        val bound = camera ?: return
        try {
            val point = view.meteringPointFactory.createPoint(x * view.width, y * view.height)
            bound.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(point).setAutoCancelDuration(3, TimeUnit.SECONDS).build())
        } catch (e: Exception) {
        }
    }

    override fun setExposure(index: Int) {
        try { camera?.cameraControl?.setExposureCompensationIndex(index) } catch (e: Exception) { }
    }

    override fun setFeedback(haptics: Boolean, sound: Boolean) {
        this.haptics = haptics
        this.sound = sound
        if (sound && chime == null) chime = try { MediaActionSound().also { it.load(MediaActionSound.SHUTTER_CLICK) } } catch (e: Exception) { null }
    }

    override fun feedback(effect: CameraEffect) {
        when (effect) {
            CameraEffect.LEVEL -> buzz(HapticFeedbackConstants.CLOCK_TICK)
            CameraEffect.SELECT -> buzz(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    /** Uses the view's own haptic feedback, so the phone's touch-vibration setting applies and no vibrate permission is needed. */
    private fun buzz(kind: Int) {
        if (haptics) try { view.performHapticFeedback(kind) } catch (e: Exception) { }
    }

    private fun saved() = buzz(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)

    private fun failed() = buzz(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)

    /** The click follows the phone's silent mode, and plays whatever the switch says where the phone is set to require it (GEAR 5.24A.2). */
    private fun click() {
        if (sound || soundRequired()) try { (chime ?: MediaActionSound().also { chime = it }).play(MediaActionSound.SHUTTER_CLICK) } catch (e: Exception) { }
    }

    private fun soundRequired(): Boolean = try {
        val id = android.content.res.Resources.getSystem().getIdentifier("config_camera_sound_forced", "bool", "android")
        id != 0 && android.content.res.Resources.getSystem().getBoolean(id)
    } catch (e: Exception) { false }

    override fun setLocation(on: Boolean, result: (Boolean) -> Unit) {
        if (secure) { location = false; return }
        if (!on) { location = false; return }
        places.ask { ok -> location = ok; result(ok) }
    }

    /** The newest last-known place the phone already holds; nothing is looked up for it. */
    @android.annotation.SuppressLint("MissingPermission")
    private fun lastPlace(): Location? {
        if (secure || !location || !places.granted()) return null
        val manager = activity.getSystemService(android.content.Context.LOCATION_SERVICE) as? LocationManager ?: return null
        return try {
            manager.getProviders(true).mapNotNull { manager.getLastKnownLocation(it) }.maxByOrNull { it.time }
        } catch (e: Exception) { null }
    }

    override fun capture(done: (PhotoSaved?, String?) -> Unit) {
        val image = still
        if (image == null) { done(null, "The camera is not ready yet."); failed(); return }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) { done(null, "Saving photos needs Android 10 or newer on this phone."); failed(); return }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "PokeLife_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, PLACE)
        }
        val builder = ImageCapture.OutputFileOptions.Builder(activity.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        lastPlace()?.let { here -> builder.setMetadata(ImageCapture.Metadata().also { it.location = here }) }
        val options = builder.build()
        buzz(HapticFeedbackConstants.VIRTUAL_KEY)
        click()
        try {
            image.takePicture(options, ContextCompat.getMainExecutor(activity), object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val uri = output.savedUri
                    if (uri == null) { failed(); done(null, "The photo was taken but the phone did not say where it went.") } else { saved(); done(PhotoSaved(PLACE, uri.toString()), null) }
                }

                override fun onError(exception: ImageCaptureException) {
                    failed()
                    done(null, "The photo could not be saved.")
                }
            })
        } catch (e: Exception) {
            failed()
            done(null, "The photo could not be taken.")
        }
    }

    fun release() {
        released = true
        tilt.disable()
        chime?.release()
        chime = null
        zoomLive?.removeObserver(zoomObserver)
        zoomLive = null
        camera = null
        still = null
        try { provider?.unbindAll() } catch (e: Exception) { }
    }

    private companion object {
        const val PLACE = "Pictures/PokéLife"
    }
}
