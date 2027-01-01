package app.pokeplan.ui.base

import app.pokeplan.base.CookingContent
import app.pokeplan.base.CookingLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import res.Res

internal object CookingBundle {
    private var cached: CookingLibrary? = null

    suspend fun load(): CookingLibrary? {
        cached?.let { return it }
        val text = runCatching { withContext(Dispatchers.Default) { Res.readBytes("files/cooking/library.json").decodeToString() } }.getOrNull() ?: return null
        val library = runCatching { CookingContent.decode(text) }.getOrNull() ?: return null
        if (CookingContent.validate(library).isNotEmpty()) return null
        cached = library
        return library
    }
}
