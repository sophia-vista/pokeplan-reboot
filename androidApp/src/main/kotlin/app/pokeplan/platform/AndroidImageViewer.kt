package app.pokeplan.platform

import app.pokeplan.app.platform.ImageViewer
import android.content.ClipData
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import app.pokeplan.ViewMediaActivity
import androidx.core.content.FileProvider
import java.io.File

class AndroidImageViewer(private val activity: ComponentActivity) : ImageViewer {
    override fun bright(on: Boolean) {
        activity.runOnUiThread {
            val window = activity.window
            val attrs = window.attributes
            attrs.screenBrightness = if (on) WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = attrs
            if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    override fun share(png: ByteArray, name: String): String = try {
        val uri = export(png, name)
        val send = Intent(Intent.ACTION_SEND).setType(typeOf(name)).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        activity.startActivity(Intent.createChooser(send, "Share this picture"))
        "Choose where to send it."
    } catch (e: Exception) {
        "Could not share the picture."
    }

    override fun open(bytes: ByteArray, name: String): String = try {
        val uri = export(bytes, name)
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, typeOf(name)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        view.clipData = ClipData.newRawUri(null, uri)
        val own = arrayOf(ComponentName(activity, ViewMediaActivity::class.java))
        activity.startActivity(Intent.createChooser(view, "Open this picture").putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, own))
        ""
    } catch (e: Exception) {
        "No app could open the picture."
    }

    override fun save(bytes: ByteArray, name: String, done: (String) -> Unit) {
        var launcher: ActivityResultLauncher<String>? = null
        try {
            launcher = activity.activityResultRegistry.register("viewer-save", ActivityResultContracts.CreateDocument(typeOf(name))) { uri ->
                launcher?.unregister()
                if (uri == null) done("")
                else Thread {
                    val saved = runCatching { activity.contentResolver.openOutputStream(uri)!!.use { it.write(bytes) } }.isSuccess
                    activity.runOnUiThread { done(if (saved) "Saved a copy." else "Could not save the picture.") }
                }.start()
            }
            launcher.launch(File(name).name.ifBlank { "picture.png" })
        } catch (e: Exception) {
            launcher?.unregister()
            done("Could not save the picture.")
        }
    }

    override fun awake(on: Boolean) {
        activity.runOnUiThread { activity.window.decorView.keepScreenOn = on }
    }

    private fun export(bytes: ByteArray, name: String): Uri {
        val dir = File(activity.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, File(name).name.ifBlank { "receive-qr.png" }).apply { writeBytes(bytes) }
        return FileProvider.getUriForFile(activity, "${activity.packageName}.files", file)
    }

    private fun typeOf(name: String): String = when (name.substringAfterLast('.').lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        else -> "image/png"
    }
}
