package app.pokeplan.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One module store that opens the first time it is needed, not when the app starts (DATA_AND_MIGRATIONS.md 13.4A).
 * Opening reads the module's whole document (and unseals Heal and Mint rows), so a screen waits for [ready] and shows
 * its loading state meanwhile. Reading [value] before then still works: it opens the store right there, on the
 * caller's thread, which is what every entry point without a startup screen does.
 */
class ModuleHandle<T : Any>(make: () -> T, opened: (T) -> Unit) {
    private val store = lazy { make().also(opened).also { ready = true } }

    /** True once the store is open; a Compose state, so a loading state gives way to the screen by itself. */
    var ready: Boolean by mutableStateOf(false)
        private set

    val value: T get() = store.value

    /** Opens the store off the UI thread; returns at once when it is already open. */
    suspend fun open() {
        if (!ready) withContext(Dispatchers.Default) { store.value }
    }
}
