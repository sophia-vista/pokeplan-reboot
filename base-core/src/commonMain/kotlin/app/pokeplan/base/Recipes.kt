package app.pokeplan.base

import app.pokeplan.kit.Check
import app.pokeplan.kit.Names
import app.pokeplan.kit.SearchQuery
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/** The recipe book's rules (`MODULES/BASE.md` 4.4B): limits, links, scaling a quantity, and the lines that go to Shopping. */
object RecipeRules {
    const val NAME_MAX = BaseRules.TITLE_MAX
    const val INGREDIENTS_MAX = 100
    const val INGREDIENT_MAX = 200
    const val STEPS_MAX = 100
    const val STEP_MAX = 2000
    const val LINK_MAX = 2000
    const val SERVINGS_MAX = 999
    const val MINUTES_MAX = 1440
    const val RECIPES_MAX = 1000

    /** One line per entry: blank lines dropped, each line trimmed and cut at [maxLength], at most [maxLines] kept. */
    fun lines(text: String, maxLines: Int, maxLength: Int): List<String> =
        text.lines().map { it.trim().take(maxLength) }.filter { it.isNotEmpty() }.take(maxLines)

    fun ingredientLines(text: String): List<String> = lines(text, INGREDIENTS_MAX, INGREDIENT_MAX)

    fun stepLines(text: String): List<String> = lines(text, STEPS_MAX, STEP_MAX)

    /** The recipe as it is saved: text trimmed and cut to its limits, empty links and numbers out of range cleared. */
    fun tidy(r: Recipe): Recipe {
        val keptSteps = r.steps.map { it.trim().take(STEP_MAX) }.filter { it.isNotEmpty() }.take(STEPS_MAX)
        val keptIngredients = r.ingredients.map { it.trim().take(INGREDIENT_MAX) }.filter { it.isNotEmpty() }.take(INGREDIENTS_MAX)
        return r.copy(
            name = r.name.trim(),
            category = Names.tidy(r.category, BaseRules.TITLE_MAX),
            source = r.source.trim().take(LINK_MAX),
            servings = r.servings?.takeIf { it in 1..SERVINGS_MAX },
            prepMinutes = r.prepMinutes?.takeIf { it in 1..MINUTES_MAX },
            cookMinutes = r.cookMinutes?.takeIf { it in 1..MINUTES_MAX },
            ingredients = keptIngredients,
            fixedIngredients = r.fixedIngredients.map { it.trim() }.filter { it in keptIngredients }.distinct(),
            steps = keptSteps,
            note = Names.tidy(r.note, BaseRules.NOTE_MAX),
            imageUrl = r.imageUrl.trim().takeIf { checkLink(it) is Check.Ok }.orEmpty(),
            frameworkId = r.frameworkId.trim().take(120),
            componentIds = r.componentIds.map { it.trim().take(120) }.filter { it.isNotEmpty() }.distinct().take(100),
            learning = tidyLearning(keptSteps, r.learning),
            safety = r.safety.map { it.copy(text = it.text.trim().take(BaseRules.NOTE_MAX), source = it.source.trim().take(LINK_MAX), reviewed = it.reviewed.trim().take(20)) }
                .filter { it.text.isNotEmpty() }.distinctBy { it.text }.take(INGREDIENTS_MAX),
        )
    }

    private fun tidyLearning(steps: List<String>, learning: List<RecipeLearning>): List<RecipeLearning> {
        val byKey = learning.groupBy { it.step.trim() to it.occurrence.coerceAtLeast(0) }
        val seen = mutableMapOf<String, Int>()
        val result = mutableListOf<RecipeLearning>()
        for (step in steps) {
            val occurrence = seen[step] ?: 0
            seen[step] = occurrence + 1
            byKey[step to occurrence].orEmpty().forEach { cue ->
                val tidy = cue.copy(
                    step = step,
                    occurrence = occurrence,
                    tipIds = cue.tipIds.map(String::trim).filter(String::isNotEmpty).distinct().take(100),
                    guideIds = cue.guideIds.map(String::trim).filter(String::isNotEmpty).distinct().take(100),
                    safety = cue.safety.map { it.copy(text = it.text.trim().take(STEP_MAX), source = it.source.trim().take(LINK_MAX), reviewed = it.reviewed.trim().take(20)) }
                        .filter { it.text.isNotEmpty() }.distinctBy { it.text }.take(50),
                )
                if (tidy.tipIds.isNotEmpty() || tidy.guideIds.isNotEmpty() || tidy.safety.isNotEmpty()) result += tidy
            }
        }
        return result.take(STEPS_MAX)
    }

    fun learningFor(r: Recipe, stepIndex: Int): RecipeLearning? {
        val step = r.steps.getOrNull(stepIndex) ?: return null
        val occurrence = r.steps.take(stepIndex).count { it == step }
        return r.learning.firstOrNull { it.step == step && it.occurrence == occurrence }
    }

    fun check(r: Recipe): Check {
        (BaseRules.checkTitle(r.name, "recipe") as? Check.Refused)?.let { return it }
        if (r.source.isNotBlank()) (checkLink(r.source.trim()) as? Check.Refused)?.let { return it }
        return Check.Ok
    }

    // ---- links ----

    private val LINK = Regex("""https?://[^\s<>"'`]+""", RegexOption.IGNORE_CASE)

    /** The first web address in [text] (a shared line is often "Title https://..."), without the punctuation that ends a sentence. */
    fun findLink(text: String): String? =
        LINK.find(text)?.value?.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}')?.takeIf { it.length <= LINK_MAX }

    private class Parts(val scheme: String, val host: String, val rest: String)

    private fun parts(link: String): Parts? {
        val match = Regex("""^(https?)://([^/?#]*)(.*)$""", RegexOption.IGNORE_CASE).matchEntire(link.trim()) ?: return null
        val (scheme, authority, rest) = match.destructured
        if ('@' in authority) return null
        val host = authority.substringBefore(':').lowercase()
        if (host.isEmpty() || host.any { it.isWhitespace() }) return null
        return Parts(scheme.lowercase(), authority.lowercase(), rest)
    }

    /** Only http and https addresses with a host and no user name or password are fetched or kept. */
    fun checkLink(link: String): Check = when {
        link.isBlank() || link.length > LINK_MAX -> Check.Refused("That is not a web address the phone can open.")
        link.any { it.isWhitespace() } -> Check.Refused("That is not a web address the phone can open.")
        parts(link) == null -> Check.Refused("Use a web address that starts with http:// or https://, with no name or password in it.")
        else -> Check.Ok
    }

    /** Two links name the same page when they match ignoring the part after `#`, a trailing slash and the letter case of the host. */
    fun linkKey(link: String): String {
        val p = parts(link) ?: return link.trim().lowercase()
        val path = p.rest.substringBefore('#').let { if (it == "/") "" else it.trimEnd('/') }
        return "${p.scheme}://${p.host}$path"
    }

    fun findBySource(recipes: List<Recipe>, link: String): Recipe? {
        val key = linkKey(link)
        return recipes.firstOrNull { it.source.isNotBlank() && linkKey(it.source) == key }
    }

    /** The site a link points to, for a row ("example.com"). */
    fun site(link: String): String = parts(link)?.host?.substringBefore(':')?.removePrefix("www.").orEmpty()

    // ---- search and rows ----

    fun matches(r: Recipe, query: SearchQuery): Boolean = query.matchesAny(r.name, r.category, r.note, site(r.source)) || query.matchesAny(r.ingredients)

    fun categories(recipes: List<Recipe>): List<String> =
        recipes.map { it.category.trim() }.filter { it.isNotEmpty() }.groupBy { it.lowercase() }.values.map { it.first() }.sortedBy { it.lowercase() }

    /** "serves 4 · 45 min · example.com": what a row says under the name. */
    fun detail(r: Recipe): String = listOfNotNull(
        r.servings?.let { "serves $it" },
        totalMinutes(r)?.let { minutesLabel(it) },
        site(r.source).takeIf { it.isNotEmpty() },
    ).joinToString(", ")

    fun totalMinutes(r: Recipe): Int? = when {
        r.prepMinutes == null && r.cookMinutes == null -> null
        else -> (r.prepMinutes ?: 0) + (r.cookMinutes ?: 0)
    }

    fun minutesLabel(minutes: Int): String = when {
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0 -> "${minutes / 60} h"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }

    // ---- scaling ----

    private val UNICODE = mapOf(
        '½' to 0.5, '⅓' to 1.0 / 3, '⅔' to 2.0 / 3, '¼' to 0.25, '¾' to 0.75, '⅕' to 0.2, '⅖' to 0.4, '⅗' to 0.6, '⅘' to 0.8,
        '⅙' to 1.0 / 6, '⅚' to 5.0 / 6, '⅛' to 0.125, '⅜' to 0.375, '⅝' to 0.625, '⅞' to 0.875,
    )
    private const val VULGAR = "½⅓⅔¼¾⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞"

    private const val NUMBER = """\d+\s+\d+/\d+|\d+\s*[$VULGAR]|\d+/\d+|[$VULGAR]|\d+(?:\.\d+|,\d{1,2}(?!\d))?"""
    private val QUANTITY = Regex("""^($NUMBER)(?:(\s*(?:-|–|—|to)\s*)($NUMBER))?""")
    private val PARTS = Regex("""^(?:(\d+)\s+(\d+)/(\d+)|(\d+)\s*([$VULGAR])|(\d+)/(\d+)|([$VULGAR])|(\d+)(?:[.,](\d+))?)$""")

    private fun value(token: String): Double? {
        val m = PARTS.matchEntire(token.trim()) ?: return null
        val g = m.groupValues
        return when {
            g[1].isNotEmpty() -> if (g[3].toInt() == 0) null else g[1].toDouble() + g[2].toDouble() / g[3].toDouble()
            g[4].isNotEmpty() -> g[4].toDouble() + (UNICODE[g[5][0]] ?: return null)
            g[6].isNotEmpty() -> if (g[7].toInt() == 0) null else g[6].toDouble() / g[7].toDouble()
            g[8].isNotEmpty() -> UNICODE[g[8][0]]
            else -> (g[9] + if (g[10].isNotEmpty()) "." + g[10] else "").toDoubleOrNull()
        }
    }

    private val FRACTIONS = listOf(1 to 8, 1 to 4, 1 to 3, 3 to 8, 1 to 2, 5 to 8, 2 to 3, 3 to 4, 7 to 8)

    /** A quantity as the kitchen says it: "2", "1 1/2", "2/3" when within a hundredth of an eighth or third, otherwise a decimal to two places. */
    fun formatQuantity(v: Double): String {
        if (v >= 1000) return v.roundToLong().toString()
        val whole = floor(v)
        val frac = v - whole
        if (frac < 0.01) return whole.toLong().toString()
        if (1 - frac < 0.01) return (whole + 1).toLong().toString()
        FRACTIONS.firstOrNull { (n, d) -> abs(frac - n.toDouble() / d) < 0.01 }?.let { (n, d) ->
            return if (whole < 1) "$n/$d" else "${whole.toLong()} $n/$d"
        }
        val text = ((v * 100).roundToLong() / 100.0).toString()
        return text.removeSuffix(".0")
    }

    /**
     * An ingredient line for [to] servings when the recipe is for [from]: only a quantity at the very start of the line changes (a number, decimal,
     * fraction, mixed number, unicode fraction or a range of two), by the ratio; everything after it is kept as written. A line with no leading quantity,
     * a quantity followed by something that makes it part of a word or a measure ("1-inch", "2%"), or a missing or equal servings is returned as it was.
     */
    fun scaleLine(line: String, from: Int?, to: Int?): String {
        if (from == null || to == null || from <= 0 || to <= 0 || from == to) return line
        val lead = line.length - line.trimStart().length
        val body = line.substring(lead)
        val m = QUANTITY.find(body) ?: return line
        val end = m.range.last + 1
        val next = body.getOrNull(end)
        if (next != null && !next.isWhitespace() && !next.isLetter()) return line
        val ratio = to.toDouble() / from
        val first = value(m.groupValues[1])?.times(ratio) ?: return line
        val separator = m.groupValues[2]
        val rest = body.substring(end)
        val scaled = if (separator.isEmpty()) formatQuantity(first) else {
            val second = value(m.groupValues[3])?.times(ratio) ?: return line
            formatQuantity(first) + separator + formatQuantity(second)
        }
        return line.substring(0, lead) + scaled + rest
    }

    fun scaled(r: Recipe, servings: Int?): List<String> = r.ingredients.map { if (it in r.fixedIngredients) it else scaleLine(it, r.servings, servings) }

    // ---- shopping ----

    private fun shoppingKey(text: String): String = text.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

    /** The name a restocking line gets from an ingredient line. */
    /** The minutes a step names ("simmer for 20 min"), for the cooking timer; 5 when it names none. */
    fun stepMinutes(step: String): Int =
        Regex("(\\d{1,3})\\s*(min\\b|mins\\b|minute)", RegexOption.IGNORE_CASE).find(step)?.groupValues?.get(1)?.toInt()?.takeIf { it > 0 } ?: 5

    private val UNITS = setOf(
        "g", "kg", "mg", "ml", "l", "oz", "lb", "lbs", "cup", "cups", "tbsp", "tsp", "tablespoon", "tablespoons", "teaspoon", "teaspoons",
        "clove", "cloves", "can", "cans", "pack", "packs", "slice", "slices", "piece", "pieces", "pinch", "stalk", "stalks", "bunch", "head", "heads",
    )

    fun splitAmount(line: String): Pair<String, String> {
        val words = line.trim().split(Regex("\\s+"))
        var n = words.takeWhile { it.first().isDigit() || it.first() in "½¼¾⅓⅔" }.size
        if (n == 0 || n == words.size) return "" to line.trim()
        if (n < words.size - 1 && words[n].lowercase().trimEnd('.', ',') in UNITS) n++
        return words.take(n).joinToString(" ") to words.drop(n).joinToString(" ")
    }

    private val CUTS = setOf(
        "large", "small", "medium", "chopped", "finely", "roughly", "thinly", "minced", "sliced", "diced", "grated", "peeled", "crushed", "cubed",
        "beaten", "softened", "melted",
    )
    private val ASIDE = Regex("""\([^)]*\)|,.*$|\s+(?:to taste|for\s+.*)$""")

    private fun single(word: String): String = when {
        word.length < 4 || word.endsWith("ss") -> word
        word.endsWith("leaves") -> word.dropLast(3) + "f"
        word.endsWith("ies") -> word.dropLast(3) + "y"
        listOf("oes", "ses", "xes", "ches", "shes").any { word.endsWith(it) } -> word.dropLast(2)
        word.endsWith("s") -> word.dropLast(1)
        else -> word
    }

    private fun foodName(text: String): String =
        shoppingKey(text.lowercase().replace(ASIDE, " ")).split(' ').filter { it !in CUTS }.dropWhile { it == "of" }.joinToString(" ", transform = ::single)

    data class InStock(val supply: Supply, val enough: Boolean)

    fun inStock(line: String, supplies: List<Supply>): InStock? {
        val food = foodName(splitAmount(line).second)
        if (food.isEmpty()) return null
        return supplies.filter { !it.archived && it.quantityMilli != 0L && foodName(it.name) == food }
            .map { InStock(it, it.quantityMilli != null && !BaseRules.isLow(it)) }
            .let { found -> found.firstOrNull { it.enough } ?: found.firstOrNull() }
    }

    fun stockNote(found: InStock): String = when {
        found.supply.quantityMilli == null -> "In Stock, not counted"
        !found.enough -> "In Stock, but low"
        else -> "In Stock: ${Quantity.format(found.supply.quantityMilli)} ${found.supply.unit}".trim()
    }

    fun shoppingName(line: String): String = Names.tidy(line.replace(Regex("\\s+"), " "), BaseRules.TITLE_MAX)

    /** Which of [lines] are not yet on the restocking list under the same name (ignoring case and spaces); a repeat inside [lines] counts once. */
    fun newShoppingLines(lines: List<String>, existing: List<String>): List<String> {
        val seen = existing.map { shoppingKey(it) }.toMutableSet()
        return lines.map { shoppingName(it) }.filter { it.isNotEmpty() && seen.add(shoppingKey(it)) }
    }
}
