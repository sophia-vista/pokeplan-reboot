package app.pokeplan.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ModuleHandle<T : Any>(make: () -> T, opened: (T) -> Unit) {
    private val store = lazy { make().also(opened).also { ready = true } }

    var ready: Boolean by mutableStateOf(false)
        private set

    val value: T get() = store.value

    suspend fun open() {
        if (!ready) withContext(Dispatchers.Default) { store.value }
    }
}
