package app.pokeplan.platform

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import app.pokeplan.LiveStore
import app.pokeplan.app.platform.RecipePhotos
import kotlin.random.Random

class AndroidRecipePhotos(private val activity: ComponentActivity) : RecipePhotos {
    private var waiting: ((String?, String?) -> Unit)? = null

    private val picker = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { take(it) }

    private fun files() = LiveStore.get(activity)?.recipeFiles

    override fun pick(done: (id: String?, problem: String?) -> Unit) {
        if (waiting != null) return done(null, "A photo is already being chosen.")
        waiting = done
        runCatching { picker.launch(arrayOf("image/*")) }.onFailure { waiting = null; done(null, "This phone has no file picker.") }
    }

    private fun take(uri: Uri?) {
        val done = waiting ?: return
        waiting = null
        if (uri == null) return done(null, null)
        Thread {
            val id = runCatching {
                require(uri.scheme == "content")
                val bytes = shrunk(activity, uri) ?: return@runCatching null
                val id = Random.nextLong().toULong().toString(16)
                files()?.put(id, bytes) ?: return@runCatching null
                id
            }.getOrNull()
            activity.runOnUiThread { done(id, if (id == null) "That picture could not be added." else null) }
        }.start()
    }

    override fun bytes(id: String): ByteArray? = files()?.get(id)

    override fun sweep(keep: Set<String>) { files()?.let { sweepWithGrace(it, keep, System.currentTimeMillis()) } }

    override fun eraseAll() { files()?.let { f -> f.list().forEach { f.delete(it.first) } } }
}
