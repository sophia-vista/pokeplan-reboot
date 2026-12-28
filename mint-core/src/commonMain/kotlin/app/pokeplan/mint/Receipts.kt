package app.pokeplan.mint

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

data class ReceiptRead(val amountMinor: Long? = null, val shop: String = "", val day: LocalDate? = null) {
    val found: Boolean get() = amountMinor != null || shop.isNotEmpty() || day != null
}

object Receipts {
    const val OLDEST_DAYS = 400
    private const val SHOP_LINES = 8

    private val TOTALS = listOf(
        listOf("grand total", "total amount due", "total due", "amount due", "amount to pay", "balance due", "total payable"),
        listOf("total amount", "net total", "net amount", "total sales", "total"),
        listOf("amount paid", "you paid", "paid"),
    )
    private val NOT_TOTAL = listOf(
        "subtotal", "sub total", "sub-total", "items", "item", "qty", "quantity", "discount", "savings", "saved", "vat", "tax",
        "change", "tendered", "points", "exempt", "zero rated", "zero-rated", "before",
    )
    private val NOT_SHOP = listOf(
        "receipt", "invoice", "welcome", "thank", "tin", "vat", "tel", "phone", "mobile", "fax", "cashier", "date", "time", "order",
        "table", "street", "st.", "avenue", "ave", "road", "rd.", "blvd", "floor", "brgy", "barangay", "city", "philippines", "www", "http",
        "customer", "copy", "terminal", "serial", "min", "sn", "ptu", "permit", "reg", "store no", "branch no", "page",
    )
    private val NOT_DAY = listOf("valid", "issued", "issue", "expir", "expiry", "accred", "ptu", "permit", "due", "until", "warranty", "return")
    private val MONTHS = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private val SIGNS = mapOf("$" to "USD", "€" to "EUR", "£" to "GBP", "¥" to "JPY", "₩" to "KRW", "₱" to "PHP")

    private val AMOUNT = Regex("""(?<![\d.,/:\-#])\d{1,3}(?:[, ]\d{3})+(?:\.\d{2})?(?![\d/:%\-])|(?<![\d.,/:\-#])\d+(?:[.,]\d{2})?(?![\d/:%\-])""")
    private val YEAR_FIRST = Regex("""(?<!\d)(20\d{2})[-/.](\d{1,2})[-/.](\d{1,2})(?!\d)""")
    private val YEAR_LAST = Regex("""(?<!\d)(\d{1,2})[-/.](\d{1,2})[-/.](20\d{2}|\d{2})(?!\d)""")
    private val DAY_MONTH = Regex("""(?<!\d)(\d{1,2})(?:st|nd|rd|th)?[\s\-/.,]*([a-z]{3,9})[\s\-/.,]*(20\d{2}|\d{2})(?!\d)""")
    private val MONTH_DAY = Regex("""(?<![a-z])([a-z]{3,9})[\s\-/.]*(\d{1,2})(?:st|nd|rd|th)?[\s,\-/.]+(20\d{2}|\d{2})(?!\d)""")

    fun read(text: String, currency: String, today: LocalDate): ReceiptRead {
        val lines = text.lines().map { it.trim().replace(Regex("""\s+"""), " ") }.filter { it.isNotEmpty() }
        return ReceiptRead(amount(lines, currency), shop(lines), day(lines, today))
    }

    private fun words(line: String, list: List<String>): Boolean = list.any { word ->
        var at = line.indexOf(word)
        while (at >= 0) {
            val before = line.getOrNull(at - 1)
            val after = line.getOrNull(at + word.length)
            if ((before == null || !before.isLetter()) && (after == null || !after.isLetter() || !word.last().isLetter())) return@any true
            at = line.indexOf(word, at + 1)
        }
        false
    }

    private fun foreign(line: String, currency: String): Boolean =
        SIGNS.any { (sign, code) -> sign in line && code != currency } ||
            Money.common.any { it != currency && Regex("(?<![a-z])${it.lowercase()}(?![a-z])").containsMatchIn(line.lowercase()) }

    private fun amountsIn(line: String, currency: String): List<Long> =
        if (foreign(line, currency)) emptyList()
        else AMOUNT.findAll(line).mapNotNull { Money.parse(it.value.replace(" ", ""), currency) }.filter { it > 0 }.toList()

    private fun amount(lines: List<String>, currency: String): Long? {
        TOTALS.forEach { labels ->
            val found = lines.withIndex().filter { (_, l) -> l.lowercase().let { words(it, labels) && !words(it, NOT_TOTAL) } }.mapNotNull { (i, line) ->
                val here = amountsIn(line, currency)
                if (here.isNotEmpty()) here.last()
                else lines.getOrNull(i + 1)?.takeIf { next -> next.none { it.isLetter() } || next.lowercase().startsWith("php") }?.let { amountsIn(it, currency).singleOrNull() }
            }.distinct()
            if (found.size == 1) return found.single()
            if (found.size > 1) return null
        }
        return null
    }

    private fun shop(lines: List<String>): String {
        val line = lines.take(SHOP_LINES).firstOrNull { raw ->
            val l = raw.lowercase()
            raw.count { it.isLetter() } >= 3 && raw.count { it.isDigit() } <= raw.count { it.isLetter() } / 2 && !words(l, NOT_SHOP) && dayIn(l, null) == null
        } ?: return ""
        val clean = line.trim { !it.isLetterOrDigit() && it != ')' && it != '\'' }
        val named = if (clean.any { it.isLowerCase() }) clean else clean.lowercase().split(' ').joinToString(" ") { it.replaceFirstChar(Char::uppercaseChar) }
        return named.take(MintRules.NAME_MAX).trim()
    }

    private fun day(lines: List<String>, today: LocalDate): LocalDate? =
        lines.map { it.lowercase() }.filterNot { words(it, NOT_DAY) || NOT_DAY.any { w -> it.startsWith(w) } }.firstNotNullOfOrNull { dayIn(it, today) }

    private fun dayIn(line: String, today: LocalDate?): LocalDate? {
        fun date(year: String, month: Int, day: Int): LocalDate? =
            runCatching { LocalDate(year.toInt().let { if (it < 100) 2000 + it else it }, month, day) }.getOrNull()
        fun month(word: String): Int = MONTHS.indexOf(word.take(3)) + 1
        val found = YEAR_FIRST.findAll(line).map { m -> listOf(date(m.groupValues[1], m.groupValues[2].toInt(), m.groupValues[3].toInt())) } +
            DAY_MONTH.findAll(line).map { m -> listOf(date(m.groupValues[3], month(m.groupValues[2]), m.groupValues[1].toInt())) } +
            MONTH_DAY.findAll(line).map { m -> listOf(date(m.groupValues[3], month(m.groupValues[1]), m.groupValues[2].toInt())) } +
            YEAR_LAST.findAll(line).map { m ->
                val (a, b, y) = m.destructured
                listOf(date(y, a.toInt(), b.toInt()), date(y, b.toInt(), a.toInt()))
            }
        val oldest = today?.minus(OLDEST_DAYS, DateTimeUnit.DAY)
        return found.firstNotNullOfOrNull { ways -> ways.filterNotNull().filter { today == null || it in oldest!!..today }.maxOrNull() }
    }
}
