package app.pokeplan.ui.media

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class PhotoViewerState(val items: List<MediaItem>, initialIndex: Int, val config: PhotoViewerConfig) {
    var index: Int by mutableIntStateOf(initialIndex.coerceIn(0, maxOf(items.lastIndex, 0)))
        private set

    var controlsVisible: Boolean by mutableStateOf(true)
        private set
    var infoOpen: Boolean by mutableStateOf(false)
        private set
    var fit: ImageFitMode by mutableStateOf(config.fitMode)
        private set

    private val rotations = mutableStateMapOf<String, Int>()

    var zoomed: Boolean by mutableStateOf(false)
        private set

    var notice: String? by mutableStateOf(null)

    var playing: Boolean by mutableStateOf(false)
        private set

    val current: MediaItem? get() = items.getOrNull(index)
    val hasPrevious: Boolean get() = index > 0
    val hasNext: Boolean get() = index < items.lastIndex

    fun show(page: Int) {
        val next = page.coerceIn(0, maxOf(items.lastIndex, 0))
        if (next != index) {
            index = next
            notice = null
        }
        zoomed = false
    }

    fun rotationOf(item: MediaItem): Int = rotations[item.id] ?: (((item.rotation % 4) + 4) % 4)

    fun rotate(item: MediaItem): Int = ((rotationOf(item) + 1) % 4).also { rotations[item.id] = it }

    fun markZoomed(on: Boolean) {
        zoomed = on
        if (on) stopSlideshow()
    }

    fun startSlideshow() {
        if (items.size < 2) return
        playing = true
        controlsVisible = false
        infoOpen = false
    }

    fun stopSlideshow() {
        if (!playing) return
        playing = false
        controlsVisible = true
    }

    val nextSlide: Int get() = if (hasNext) index + 1 else 0

    fun toggleControls() { if (playing) stopSlideshow() else controlsVisible = !controlsVisible }

    fun toggleInfo() { infoOpen = !infoOpen }

    fun toggleFit() { fit = if (fit == ImageFitMode.FIT_CENTER) ImageFitMode.FILL_CENTER else ImageFitMode.FIT_CENTER }

    fun backClosesInfo(): Boolean {
        if (playing) {
            stopSlideshow()
            return true
        }
        return infoOpen.also { if (it) infoOpen = false }
    }
}

class PhotoViewerController {
    var session: PhotoViewerState? by mutableStateOf(null)
        private set

    val isOpen: Boolean get() = session != null

    fun open(images: List<MediaItem>, initialIndex: Int = 0, config: PhotoViewerConfig = PhotoViewerConfig()) {
        session = PhotoViewerState(images, initialIndex, config)
    }

    fun close() { session = null }
}
