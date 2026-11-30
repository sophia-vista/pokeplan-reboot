package app.pokeplan.base

import app.pokeplan.kit.Names
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** What a page's structured data gave: everything of a [Recipe] except its id and times of saving. */
data class ImportedRecipe(
    val name: String,
    val category: String = "",
    val servings: Int? = null,
    val prepMinutes: Int? = null,
    val cookMinutes: Int? = null,
    val ingredients: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val note: String = "",
    val imageUrl: String = "",
) {
    fun toRecipe(id: String, source: String, nowMillis: Long): Recipe =
        RecipeRules.tidy(Recipe(id, name, category, source, servings, prepMinutes, cookMinutes, ingredients, steps, note, imageUrl, nowMillis, nowMillis))
}

sealed interface PageRecipe {
    /** The page declares a recipe. */
    data class Found(val recipe: ImportedRecipe) : PageRecipe

    /** The page has no recipe the phone can read; [title] is the page's own title, for saving the link alone. */
    data class None(val title: String?) : PageRecipe
}

/**
 * Reads the recipe a web page declares (`MODULES/BASE.md` 4.4B): schema.org `Recipe` structured data in `application/ld+json`, found as an object, a
 * list or inside `@graph`. Pure text in, a recipe out; the page is neither kept nor guessed at.
 */
object RecipeImport {
    /** The most of a page that is read (bytes of text, as characters); the fetcher stops at the same figure. */
    const val PAGE_MAX_CHARS = 3_000_000

    private val json = Json { isLenient = true; ignoreUnknownKeys = true }
    private val SCRIPT = Regex("""<script\b[^>]*\btype\s*=\s*["']?application/ld\+json["']?[^>]*>(.*?)</script\s*>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val TITLE = Regex("""<title\b[^>]*>(.*?)</title\s*>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val META = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)

    fun parse(html: String): PageRecipe {
        val page = html.take(PAGE_MAX_CHARS)
        val found = SCRIPT.findAll(page).mapNotNull { block -> read(block.groupValues[1]) }.toList()
        val best = found.firstOrNull { it.ingredients.isNotEmpty() } ?: found.firstOrNull()
        val title = pageTitle(page)
        if (best == null) return PageRecipe.None(title)
        return PageRecipe.Found(if (best.name.isBlank() && title != null) best.copy(name = title) else best).takeIf { it.recipe.name.isNotBlank() } ?: PageRecipe.None(title)
    }

    private fun read(script: String): ImportedRecipe? {
        val text = script.trim().removePrefix("<!--").removeSuffix("-->").trim().removePrefix("//<![CDATA[").removeSuffix("//]]>").trim()
        val root = try { json.parseToJsonElement(text) } catch (e: Exception) { return null }
        return candidates(root, 0).firstOrNull { isRecipe(it) }?.let(::recipe)
    }

    private fun candidates(element: JsonElement, depth: Int): Sequence<JsonObject> = sequence {
        if (depth > 4) return@sequence
        when (element) {
            is JsonArray -> element.forEach { yieldAll(candidates(it, depth + 1)) }
            is JsonObject -> {
                yield(element)
                (element["@graph"] as? JsonArray)?.forEach { yieldAll(candidates(it, depth + 1)) }
                element["mainEntity"]?.let { yieldAll(candidates(it, depth + 1)) }
            }
            else -> {}
        }
    }

    private fun isRecipe(o: JsonObject): Boolean {
        val types = when (val t = o["@type"]) {
            is JsonPrimitive -> listOfNotNull(t.contentOrNull)
            is JsonArray -> t.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            else -> emptyList()
        }
        return types.any { it.substringAfterLast('/').equals("Recipe", ignoreCase = true) }
    }

    private fun recipe(o: JsonObject): ImportedRecipe {
        val total = minutes(o["totalTime"])
        val prep = minutes(o["prepTime"])
        val cook = minutes(o["cookTime"]) ?: if (prep == null) total else null
        val ingredients = strings(o["recipeIngredient"] ?: o["ingredients"]).flatMap { it.lines() }.map { clean(it) }.filter { it.isNotEmpty() }
        return ImportedRecipe(
            name = Names.tidy(clean(text(o["name"]).orEmpty()), RecipeRules.NAME_MAX),
            category = Names.tidy(clean(strings(o["recipeCategory"]).firstOrNull().orEmpty()), BaseRules.TITLE_MAX),
            servings = servings(o["recipeYield"]),
            prepMinutes = prep,
            cookMinutes = cook,
            ingredients = ingredients.map { it.take(RecipeRules.INGREDIENT_MAX) }.take(RecipeRules.INGREDIENTS_MAX),
            steps = steps(o["recipeInstructions"]).map { it.take(RecipeRules.STEP_MAX) }.take(RecipeRules.STEPS_MAX),
            note = Names.tidy(clean(text(o["description"]).orEmpty()), BaseRules.NOTE_MAX),
            imageUrl = image(o["image"]),
        )
    }

    private fun text(e: JsonElement?): String? = (e as? JsonPrimitive)?.contentOrNull

    /** A list of strings from a string, a list of strings or a list of objects with a name; anything else is nothing. */
    private fun strings(e: JsonElement?): List<String> = when (e) {
        is JsonPrimitive -> listOfNotNull(e.contentOrNull)
        is JsonArray -> e.flatMap { strings(it) }
        is JsonObject -> listOfNotNull(text(e["name"]) ?: text(e["text"]))
        else -> emptyList()
    }

    private fun steps(e: JsonElement?): List<String> = when (e) {
        is JsonPrimitive -> splitSteps(e.contentOrNull.orEmpty())
        is JsonArray -> e.flatMap { steps(it) }
        is JsonObject -> when {
            e["itemListElement"] != null -> steps(e["itemListElement"])
            else -> splitSteps(text(e["text"]) ?: text(e["name"]).orEmpty())
        }
        else -> emptyList()
    }

    /** A step written as paragraphs or lines is several steps; a sentence is one. */
    private fun splitSteps(raw: String): List<String> {
        val broken = decode(raw).replace(Regex("""<\s*(?:br|/p|/li|/div)\b[^>]*>""", RegexOption.IGNORE_CASE), "\n")
        return broken.lines().map { clean(it) }.filter { it.isNotEmpty() }
    }

    private fun servings(e: JsonElement?): Int? =
        strings(e).firstNotNullOfOrNull { Regex("""\d+""").find(it)?.value?.toIntOrNull() }?.takeIf { it in 1..RecipeRules.SERVINGS_MAX }

    private val DURATION = Regex("""^P(?:(\d+)D)?(?:T(?:(\d+)H)?(?:(\d+)M)?(?:\d+S)?)?$""", RegexOption.IGNORE_CASE)

    private fun minutes(e: JsonElement?): Int? {
        val m = DURATION.matchEntire(text(e)?.trim().orEmpty()) ?: return null
        val (d, h, min) = m.destructured
        val total = (d.toIntOrNull() ?: 0) * 1440 + (h.toIntOrNull() ?: 0) * 60 + (min.toIntOrNull() ?: 0)
        return total.takeIf { it in 1..RecipeRules.MINUTES_MAX }
    }

    private fun image(e: JsonElement?): String {
        val url = when (e) {
            is JsonPrimitive -> e.contentOrNull
            is JsonArray -> e.firstNotNullOfOrNull { image(it).ifEmpty { null } }
            is JsonObject -> text(e["url"]) ?: text(e["contentUrl"])
            else -> null
        }.orEmpty().trim()
        return url.takeIf { RecipeRules.checkLink(it) is app.pokeplan.kit.Check.Ok }.orEmpty()
    }

    private fun pageTitle(page: String): String? {
        val head = page.take(200_000)
        val og = META.findAll(head).map { it.value }.firstOrNull { Regex("""(?:property|name)\s*=\s*["']og:title["']""", RegexOption.IGNORE_CASE).containsMatchIn(it) }
            ?.let { tag -> Regex("""content\s*=\s*"([^"]*)"|content\s*=\s*'([^']*)'""", RegexOption.IGNORE_CASE).find(tag)?.let { it.groupValues[1].ifEmpty { it.groupValues[2] } } }
        val raw = og?.takeIf { it.isNotBlank() } ?: TITLE.find(head)?.groupValues?.get(1)
        return raw?.let { Names.tidy(clean(it), RecipeRules.NAME_MAX) }?.takeIf { it.isNotEmpty() }
    }

    // ---- text ----

    private val TAG = Regex("""<[^>]*>""")
    private val ENTITY = Regex("""&(#[xX][0-9a-fA-F]+|#\d+|[a-zA-Z][a-zA-Z0-9]*);""")
    private val NAMED = mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ", "ndash" to "–", "mdash" to "—", "hellip" to "…",
        "rsquo" to "’", "lsquo" to "‘", "rdquo" to "”", "ldquo" to "“", "deg" to "°", "frac12" to "½", "frac14" to "¼", "frac34" to "¾",
        "eacute" to "é", "egrave" to "è", "agrave" to "à", "ccedil" to "ç", "ntilde" to "ñ", "times" to "×", "bull" to "•",
    )

    /** A value as plain text: tags removed, entities decoded (twice over, as pages often double-escape), white space collapsed. */
    fun clean(raw: String): String {
        val once = decode(raw)
        val unescaped = if ('&' in once) decode(once) else once
        return unescaped.replace(TAG, " ").replace(' ', ' ').replace(Regex("\\s+"), " ").trim()
    }

    private fun decode(text: String): String = ENTITY.replace(text) { m ->
        val body = m.groupValues[1]
        when {
            body.startsWith("#x") || body.startsWith("#X") -> codePoint(body.substring(2).toIntOrNull(16))
            body.startsWith("#") -> codePoint(body.substring(1).toIntOrNull())
            else -> NAMED[body] ?: NAMED[body.lowercase()]
        } ?: m.value
    }

    private fun codePoint(code: Int?): String? = when {
        code == null || code <= 0 || code > 0x10FFFF || code in 0xD800..0xDFFF -> null
        code < 0x10000 -> code.toChar().toString()
        else -> { val c = code - 0x10000; charArrayOf((0xD800 + (c shr 10)).toChar(), (0xDC00 + (c and 0x3FF)).toChar()).concatToString() }
    }
}
