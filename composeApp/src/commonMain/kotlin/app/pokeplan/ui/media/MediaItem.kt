package app.pokeplan.ui.media

import androidx.compose.ui.graphics.ImageBitmap
import app.pokeplan.ui.theme.ModuleAccent
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

fun interface MediaSource {
    suspend fun read(): ByteArray?

    suspend fun decode(maxEdge: Int): ImageBitmap? = if (maxEdge <= 0) decodePicture(read()) else decodeSmall(read(), maxEdge)
}

object MediaSources {
    fun bytes(bytes: ByteArray): MediaSource = MediaSource { bytes }

    @OptIn(ExperimentalEncodingApi::class)
    fun base64(data: String): MediaSource = MediaSource { if (data.isEmpty()) null else runCatching { Base64.decode(data) }.getOrNull() }
}

data class MediaItem(
    val id: String,
    val source: MediaSource,
    val mimeType: String? = null,
    val title: String? = null,
    val description: String? = null,
    val dateLabel: String? = null,
    val fileName: String? = null,
    val metadata: Map<String, String> = emptyMap(),
    val rotation: Int = 0,
    val fitMode: ImageFitMode? = null,
)

enum class ImageFitMode { FIT_CENTER, FILL_CENTER }

enum class ViewerBackdrop {
    DARK,

    LIGHT,
}

class ViewerAction(val label: String, val closesViewer: Boolean = true, val onClick: (MediaItem) -> Unit)

data class PhotoViewerConfig(
    val allowZoom: Boolean = true,
    val allowRotation: Boolean = true,
    val allowShare: Boolean = false,
    val showImageCounter: Boolean = true,
    val showMetadata: Boolean = false,
    val fitMode: ImageFitMode = ImageFitMode.FIT_CENTER,
    val allowFitToggle: Boolean = false,
    val backdrop: ViewerBackdrop = ViewerBackdrop.DARK,
    val crisp: Boolean = false,
    val brightScreen: Boolean = false,
    val module: ModuleAccent? = null,
    val actions: List<ViewerAction> = emptyList(),
    val onRotate: ((MediaItem, Int) -> Unit)? = null,
    val shareLabel: String = "picture",
)
