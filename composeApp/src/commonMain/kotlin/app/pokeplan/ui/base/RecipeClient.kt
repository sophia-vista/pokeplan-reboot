package app.pokeplan.ui.base

import app.pokeplan.base.RecipeImport
import app.pokeplan.base.RecipeRules
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlin.coroutines.cancellation.CancellationException

/** What fetching a recipe page ended on: the page's text, or the plain-words reason it could not be read. */
sealed interface PageFetch {
    data class Page(val html: String) : PageFetch

    data class Failed(val reason: String) : PageFetch
}

/**
 * The one network request BASE makes (`MODULES/BASE.md` 4.4B): a GET of the link the player gave, with a plain client name and nothing else, read up to
 * [RecipeImport.PAGE_MAX_CHARS] bytes. It is made only when the player taps Get recipe or shares a link to Recipe (PokéLife); the page's text is handed
 * on and never logged or kept.
 */
class RecipeClient(private val newHttp: () -> HttpClient = ::newHttpClient) {
    suspend fun fetch(link: String): PageFetch {
        if (RecipeRules.checkLink(link) is app.pokeplan.kit.Check.Refused) return PageFetch.Failed("That is not a web address the phone can open.")
        val http = newHttp()
        return try {
            http.prepareGet(fetchAddress(link)) {
                header(HttpHeaders.UserAgent, USER_AGENT)
                header(HttpHeaders.Accept, "text/html,application/xhtml+xml;q=0.9,*/*;q=0.5")
            }.execute { response ->
                if (!response.status.isSuccess()) return@execute PageFetch.Failed(
                    "The site answered with error ${response.status.value}. Some sites refuse phones; add the recipe by hand and keep the link.",
                )
                val declared = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
                if (declared != null && declared > MAX_BYTES) return@execute tooLarge()
                val channel = response.bodyAsChannel()
                val chunks = ArrayList<ByteArray>()
                var total = 0
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val n = channel.readAvailable(buffer, 0, buffer.size)
                    if (n < 0) break
                    total += n
                    if (total > MAX_BYTES) return@execute tooLarge()
                    chunks += buffer.copyOf(n)
                }
                val bytes = ByteArray(total)
                var at = 0
                for (c in chunks) { c.copyInto(bytes, at); at += c.size }
                PageFetch.Page(bytes.decodeToString())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PageFetch.Failed(if (isTimeout(e)) "That page took too long to answer." else "Could not reach that page. Check the link and the connection.")
        } finally {
            http.close()
        }
    }

    private fun tooLarge() = PageFetch.Failed("That page is too large to read.")

    private fun isTimeout(e: Exception): Boolean = e::class.simpleName.orEmpty().contains("Timeout", ignoreCase = true)

    companion object {
        const val MAX_BYTES = RecipeImport.PAGE_MAX_CHARS
        const val USER_AGENT = "PokeLife recipe import"

        /** An http link is fetched as https (Android refuses plain http); the saved source link stays as the player gave it. */
        fun fetchAddress(link: String): String = if (link.startsWith("http://", ignoreCase = true)) "https://" + link.substring("http://".length) else link

        fun newHttpClient(): HttpClient = HttpClient {
            install(HttpTimeout) { connectTimeoutMillis = 8_000; requestTimeoutMillis = 15_000; socketTimeoutMillis = 15_000 }
        }
    }
}
