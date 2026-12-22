package app.pokeplan.ui.mint

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/** The result of one reading: the model's text, or what to tell the player. */
sealed interface AiReading {
    data class Text(val reply: String) : AiReading
    data class Failed(val problem: String) : AiReading
}

/**
 * Mint's opt-in AI screenshot reader (REP-137; `MODULES/MINT.md` 22A, `ARCHITECTURE/INTEGRATIONS_AND_PRIVACY.md` 12.2).
 * One request to Anthropic's Messages API per reading, with the player's own key: the chosen screenshots and a prompt
 * (account name, currency and type, and the open category names). No account, no server of ours, no retry loop, nothing kept.
 * The key is only ever the `x-api-key` header; it is never put in a message, an error or a log.
 */
class MintAiClient(private val http: HttpClient = newHttpClient()) {
    suspend fun read(key: String, pictures: List<ByteArray>, prompt: String): AiReading {
        if (pictures.isEmpty()) return AiReading.Failed("There are no screenshots to read.")
        if (pictures.size > MAX_PICTURES) return AiReading.Failed("Choose at most $MAX_PICTURES screenshots at a time.")
        if (pictures.sumOf { it.size } > MAX_BYTES) return AiReading.Failed("Those screenshots are too big to send together. Choose fewer.")
        val kinds = pictures.map { mediaType(it) ?: return AiReading.Failed("One of those is not a PNG, JPEG or WebP picture.") }
        return try {
            val response = http.post(ENDPOINT) {
                header("x-api-key", key)
                header("anthropic-version", VERSION)
                header("anthropic-beta", FALLBACK_BETA)
                contentType(ContentType.Application.Json)
                setBody(body(pictures, kinds, prompt).toString())
            }
            val text = response.bodyAsText()
            if (!response.status.isSuccess()) AiReading.Failed(problem(response.status.value, text)) else parse(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AiReading.Failed("Could not reach Anthropic. Check the connection and try again.")
        }
    }

    fun close() = http.close()

    companion object {
        const val ENDPOINT = "https://api.anthropic.com/v1/messages"
        const val VERSION = "2023-06-01"
        const val MODEL = "claude-sonnet-5-6"
        // Set explicitly: this model defaults to medium, one level under the one before it.
        const val EFFORT = "medium"
        // Lets the API retry a declined request on another model, inside the same request.
        const val FALLBACK_BETA = "server-side-fallback-2026-07-01"
        const val MAX_TOKENS = 16_000
        const val MAX_PICTURES = 10
        const val MAX_BYTES = 20_000_000

        fun newHttpClient(): HttpClient = HttpClient { install(HttpTimeout) { connectTimeoutMillis = 10_000; requestTimeoutMillis = 180_000; socketTimeoutMillis = 180_000 } }

        fun mediaType(bytes: ByteArray): String? = when {
            bytes.size > 12 && bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() && bytes[2] == 'N'.code.toByte() && bytes[3] == 'G'.code.toByte() -> "image/png"
            bytes.size > 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() -> "image/jpeg"
            bytes.size > 12 && bytes.decodeToString(0, 4) == "RIFF" && bytes.decodeToString(8, 12) == "WEBP" -> "image/webp"
            else -> null
        }

        internal fun body(pictures: List<ByteArray>, kinds: List<String>, prompt: String): JsonObject = buildJsonObject {
            put("model", MODEL)
            put("max_tokens", MAX_TOKENS)
            put("output_config", buildJsonObject { put("effort", EFFORT) })
            put("fallbacks", "default")
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "user")
                    put("content", buildJsonArray {
                        pictures.forEachIndexed { i, bytes ->
                            add(buildJsonObject {
                                put("type", "image")
                                put("source", buildJsonObject {
                                    put("type", "base64")
                                    put("media_type", kinds[i])
                                    put("data", base64(bytes))
                                })
                            })
                        }
                        add(buildJsonObject { put("type", "text"); put("text", prompt) })
                    })
                })
            })
        }

        internal fun parse(text: String): AiReading = try {
            val root = Json.parseToJsonElement(text).jsonObject
            val reply = (root["content"] as? JsonArray).orEmpty()
                .map { it.jsonObject }
                .filter { it["type"]?.jsonPrimitive?.contentOrNull == "text" }
                .joinToString("\n") { it["text"]?.jsonPrimitive?.contentOrNull.orEmpty() }
            when {
                // A declined reading can carry part of a CSV; none of it is kept.
                root["stop_reason"]?.jsonPrimitive?.contentOrNull == "refusal" -> AiReading.Failed("The assistant declined to read those screenshots. Choose others, or paste a CSV instead.")
                root["stop_reason"]?.jsonPrimitive?.contentOrNull == "max_tokens" -> AiReading.Failed("That was too many rows to read at once. Choose fewer screenshots.")
                reply.isBlank() -> AiReading.Failed("The assistant sent nothing back. Try again.")
                else -> AiReading.Text(reply)
            }
        } catch (e: Exception) {
            AiReading.Failed("The assistant sent something that is not an answer.")
        }

        /** What to tell the player for a refusal; the provider's own message is kept only for a bad request, and never contains the key. */
        internal fun problem(status: Int, text: String): String = when (status) {
            401, 403 -> "Anthropic refused the key. Check it in Mint → Settings."
            402 -> "The Anthropic account has no credit left."
            413 -> "Those screenshots are too big to send. Choose fewer."
            429 -> "Anthropic is rate limiting this key. Wait a minute and try again."
            500, 502, 503, 504, 529 -> "Anthropic is busy right now. Try again in a minute."
            400 -> {
                val why = runCatching { Json.parseToJsonElement(text).jsonObject["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull }.getOrNull()
                "Anthropic could not use that request" + (why?.take(160)?.let { ": $it" } ?: ".")
            }
            else -> "Anthropic answered $status."
        }

        private val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

        internal fun base64(bytes: ByteArray): String {
            val out = StringBuilder((bytes.size + 2) / 3 * 4)
            var i = 0
            while (i < bytes.size) {
                val b0 = bytes[i].toInt() and 0xFF
                val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xFF else 0
                val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xFF else 0
                out.append(ALPHABET[b0 shr 2]).append(ALPHABET[(b0 and 3) shl 4 or (b1 shr 4)])
                out.append(if (i + 1 < bytes.size) ALPHABET[(b1 and 15) shl 2 or (b2 shr 6)] else '=')
                out.append(if (i + 2 < bytes.size) ALPHABET[b2 and 63] else '=')
                i += 3
            }
            return out.toString()
        }
    }
}
