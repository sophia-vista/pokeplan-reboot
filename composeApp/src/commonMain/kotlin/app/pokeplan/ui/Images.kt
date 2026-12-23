package app.pokeplan.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CancellationException

@Composable
internal fun rememberCachedImage(cache: BitmapCache, key: String, load: suspend () -> ImageBitmap?): ImageBitmap? =
    produceState(cache[key], key) {
        value = cache[key]
        if (value == null) {
            value = loadOrNull(load)
            cache[key] = value
        }
    }.value

@Composable
internal fun <K> rememberCachedImage(cache: MutableMap<K, ImageBitmap?>, key: K, load: suspend () -> ImageBitmap?): ImageBitmap? =
    produceState(cache[key], key) {
        value = cache[key]
        if (value == null) {
            value = loadOrNull(load)
            cache[key] = value
        }
    }.value

private suspend fun loadOrNull(load: suspend () -> ImageBitmap?): ImageBitmap? =
    try { load() } catch (e: CancellationException) { throw e } catch (e: Throwable) { null }
