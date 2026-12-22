package app.pokeplan.ui.mint

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MintAiTest {
    private val png = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 13, 10, 26, 10, 0, 0, 0, 13, 1)
    private val json = headersOf(HttpHeaders.ContentType, "application/json")
    private fun client(engine: MockEngine) = MintAiClient(HttpClient(engine))
    private fun ok(text: String, stop: String = "end_turn") = """{"content":[{"type":"text","text":${JsonPrimitive(text)}}],"stop_reason":"$stop"}"""
    private suspend fun problemFor(status: HttpStatusCode): String {
        val r = client(MockEngine { respond("{}", status, json) }).read("sk-test-secret", listOf(png), "p")
        assertTrue(r is AiReading.Failed, "$status")
        assertTrue("sk-test-secret" !in r.problem)
        return r.problem
    }

    @Test
    fun oneRequestCarriesTheKeyOnlyAsAHeaderAndTheScreenshotsThenThePrompt() = kotlinx.coroutines.test.runTest {
        var seen: HttpRequestData? = null
        var sent = ""
        val engine = MockEngine { request -> seen = request; sent = request.body.toByteArray().decodeToString(); respond(ok("date,description,amount\n2026-11-01,Lunch,-1.00"), HttpStatusCode.OK, json) }
        val result = client(engine).read("sk-test-secret", listOf(png, png), "THE PROMPT")
        assertEquals(AiReading.Text("date,description,amount\n2026-11-01,Lunch,-1.00"), result)
        val request = seen!!
        assertEquals("https://api.anthropic.com/v1/messages", request.url.toString())
        assertEquals("sk-test-secret", request.headers["x-api-key"])
        assertEquals("2023-06-01", request.headers["anthropic-version"])
        assertTrue("sk-test-secret" !in sent, "the key is never in the body")
        val root = Json.parseToJsonElement(sent).jsonObject
        val content = root["messages"]!!.jsonArray[0].jsonObject["content"]!!.jsonArray
        assertEquals(listOf("image", "image", "text"), content.map { it.jsonObject["type"]!!.jsonPrimitive.content })
        assertEquals("image/png", content[0].jsonObject["source"]!!.jsonObject["media_type"]!!.jsonPrimitive.content)
        assertEquals("THE PROMPT", content[2].jsonObject["text"]!!.jsonPrimitive.content)
        assertEquals("claude-sonnet-5-6", root["model"]!!.jsonPrimitive.content)
        assertEquals("medium", root["output_config"]!!.jsonObject["effort"]!!.jsonPrimitive.content)
        assertEquals("default", root["fallbacks"]!!.jsonPrimitive.content)
        assertEquals("server-side-fallback-2026-07-01", request.headers["anthropic-beta"])
    }

    @Test
    fun refusalsBecomeShortAdviceThatNeverEchoesTheKey() = kotlinx.coroutines.test.runTest {
        assertEquals("Anthropic refused the key. Check it in Mint → Settings.", problemFor(HttpStatusCode.Unauthorized))
        assertEquals("Anthropic is rate limiting this key. Wait a minute and try again.", problemFor(HttpStatusCode.TooManyRequests))
        assertEquals("Anthropic is busy right now. Try again in a minute.", problemFor(HttpStatusCode(529, "Overloaded")))
        assertEquals("Anthropic could not use that request: bad image", MintAiClient.problem(400, """{"error":{"message":"bad image"}}"""))
        assertEquals("Anthropic could not use that request.", MintAiClient.problem(400, "<html>"))
        assertEquals("Anthropic answered 418.", MintAiClient.problem(418, ""))
    }

    @Test
    fun unusablePicturesAreRefusedBeforeAnythingIsSent() = kotlinx.coroutines.test.runTest {
        var calls = 0
        val c = client(MockEngine { calls++; respond(ok("x"), HttpStatusCode.OK, json) })
        assertTrue(c.read("k", emptyList(), "p") is AiReading.Failed)
        assertTrue(c.read("k", List(MintAiClient.MAX_PICTURES + 1) { png }, "p") is AiReading.Failed)
        assertTrue(c.read("k", listOf(ByteArray(13) { 1 }), "p") is AiReading.Failed)
        assertEquals(0, calls)
    }

    @Test
    fun aReplyThatIsCutOffOrEmptyOrNotAnAnswerIsNotTreatedAsRows() {
        assertTrue(MintAiClient.parse(ok("date,description,amount", "max_tokens")) is AiReading.Failed)
        assertTrue(MintAiClient.parse("""{"content":[],"stop_reason":"end_turn"}""") is AiReading.Failed)
        assertTrue(MintAiClient.parse("<html>") is AiReading.Failed)
        assertTrue(MintAiClient.parse(ok("date,description,amount\n2026-11-01,Lunch,-1.00", "refusal")) is AiReading.Failed)
        assertEquals(AiReading.Text("a\nb"), MintAiClient.parse("""{"content":[{"type":"text","text":"a"},{"type":"thinking","thinking":"x"},{"type":"text","text":"b"}]}"""))
    }

    @Test
    fun anOfflinePhoneGetsAPlainMessage() = kotlinx.coroutines.test.runTest {
        val r = client(MockEngine { throw RuntimeException("sk-test-secret unreachable") }).read("sk-test-secret", listOf(png), "p")
        assertEquals(AiReading.Failed("Could not reach Anthropic. Check the connection and try again."), r)
    }

    @Test
    fun base64MatchesTheStandardVectorsAndTheTypeComesFromTheBytes() {
        assertEquals("", MintAiClient.base64(byteArrayOf()))
        assertEquals("Zg==", MintAiClient.base64("f".encodeToByteArray()))
        assertEquals("Zm8=", MintAiClient.base64("fo".encodeToByteArray()))
        assertEquals("Zm9v", MintAiClient.base64("foo".encodeToByteArray()))
        assertEquals("Zm9vYmFy", MintAiClient.base64("foobar".encodeToByteArray()))
        assertEquals("image/png", MintAiClient.mediaType(png))
        assertEquals("image/jpeg", MintAiClient.mediaType(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())))
        assertEquals("image/webp", MintAiClient.mediaType("RIFF1234WEBPVP8 ".encodeToByteArray()))
        assertNull(MintAiClient.mediaType("GIF89a".encodeToByteArray()))
    }
}
