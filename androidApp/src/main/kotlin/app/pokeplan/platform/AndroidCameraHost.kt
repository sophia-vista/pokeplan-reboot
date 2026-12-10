package app.pokeplan.platform

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.util.Rational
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
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import app.pokeplan.ui.gear.CameraController
import app.pokeplan.ui.gear.CameraFlash
import app.pokeplan.ui.gear.CameraHost
import app.pokeplan.ui.gear.CameraSettings
import app.pokeplan.ui.gear.CameraStatus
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
 * Nothing is uploaded, no location is added to a photo, and no file name is remembered.
 */
class AndroidCameraHost(private val activity: ComponentActivity) : CameraHost {
    private val permission = PermissionAsker(activity, Manifest.permission.CAMERA)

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
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(uri), "image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
        }
    }

    @Composable
    override fun Viewfinder(settings: CameraSettings, modifier: Modifier, onController: (CameraController?) -> Unit, onStatus: (CameraStatus) -> Unit) {
        val context = LocalContext.current
        val view = remember {
            PreviewView(context).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }
        val session = remember { CameraSession(activity, view) }
        session.report = onStatus
        DisposableEffect(session) {
            onController(session)
            onDispose { session.release(); onController(null) }
        }
        LaunchedEffect(settings) { session.bind(settings) }
        AndroidView(factory = { view }, modifier = modifier)
    }
}

private class CameraSession(private val activity: ComponentActivity, private val view: PreviewView) : CameraController {
    var report: (CameraStatus) -> Unit = {}
    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var still: ImageCapture? = null
    private var settings: CameraSettings? = null
    private var flashMode = CameraFlash.OFF
    private var zoomLive: LiveData<ZoomState>? = null
    private var released = false
    private val zoomObserver = Observer<ZoomState> { publish(it) }

    fun bind(next: CameraSettings) {
        settings = next
        val future = ProcessCameraProvider.getInstance(activity)
        future.addListener({
            if (released) return@addListener
            try {
                provider = future.get()
                rebind()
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
        val selector = if (s.front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        try {
            if (!p.hasCamera(selector)) {
                report(CameraStatus(problem = if (s.front) "This phone has no front camera." else "This phone has no back camera."))
                return
            }
            val strategy = if (s.shape == PhotoShape.R16_9) AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY else AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
            val resolution = ResolutionSelector.Builder().setAspectRatioStrategy(strategy).build()
            val preview = Preview.Builder().setResolutionSelector(resolution).build().also { it.surfaceProvider = view.surfaceProvider }
            val image = ImageCapture.Builder()
                .setResolutionSelector(resolution)
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setFlashMode(flashInt(flashMode))
                .build()
            val rotation = view.display?.rotation ?: Surface.ROTATION_0
            val ratio = if (s.portrait) Rational(s.shape.short, s.shape.long) else Rational(s.shape.long, s.shape.short)
            val viewport = ViewPort.Builder(ratio, rotation).setScaleType(ViewPort.FILL_CENTER).build()
            val group = UseCaseGroup.Builder().addUseCase(preview).addUseCase(image).setViewPort(viewport).build()
            val bound = p.bindToLifecycle(activity, selector, group)
            camera = bound
            still = image
            zoomLive = bound.cameraInfo.zoomState.also { it.observe(activity, zoomObserver) }
            publish(zoomLive?.value)
        } catch (e: Exception) {
            report(CameraStatus(problem = "The camera could not be started."))
        }
    }

    private fun publish(zoom: ZoomState?) {
        val bound = camera ?: return
        val exposure = bound.cameraInfo.exposureState
        report(
            CameraStatus(
                zoom = zoom?.zoomRatio ?: 1f, zoomMin = zoom?.minZoomRatio ?: 1f, zoomMax = zoom?.maxZoomRatio ?: 1f,
                hasFlash = bound.cameraInfo.hasFlashUnit(),
                exposureLow = exposure.exposureCompensationRange.lower, exposureHigh = exposure.exposureCompensationRange.upper,
                ready = true,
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

    override fun capture(done: (PhotoSaved?, String?) -> Unit) {
        val image = still
        if (image == null) { done(null, "The camera is not ready yet."); return }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) { done(null, "Saving photos needs Android 10 or newer on this phone."); return }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "PokeLife_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, PLACE)
        }
        val options = ImageCapture.OutputFileOptions.Builder(activity.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values).build()
        try {
            image.takePicture(options, ContextCompat.getMainExecutor(activity), object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val uri = output.savedUri
                    if (uri == null) done(null, "The photo was taken but the phone did not say where it went.") else done(PhotoSaved(PLACE, uri.toString()), null)
                }

                override fun onError(exception: ImageCaptureException) {
                    done(null, "The photo could not be saved.")
                }
            })
        } catch (e: Exception) {
            done(null, "The photo could not be taken.")
        }
    }

    fun release() {
        released = true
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
