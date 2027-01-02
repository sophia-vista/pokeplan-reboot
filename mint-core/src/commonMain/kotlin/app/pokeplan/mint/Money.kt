package app.pokeplan.mint

object Money {
    fun scale(currency: String): Int = when (currency) { "JPY", "KRW", "VND" -> 0; else -> 2 }

    private const val PESO_CODE = "PHP"
    private const val PESO = "\u20B1"

    val common: List<String> = listOf("PHP", "USD", "EUR", "JPY", "GBP", "SGD", "AUD", "CAD", "HKD", "KRW")

    const val MAX_MINOR: Long = 100_000_000_000_000L
    private val grouped = Regex("""\d{1,3}(?:,\d{3})+|\d{1,3}(?:\.\d{3})+""")

    fun parse(text: String, currency: String): Long? {
        val scale = scale(currency)
        val cleaned = text.trim().filter { it.isDigit() || it == '.' || it == ',' }
        if (cleaned.isEmpty() || cleaned.none { it.isDigit() }) return null
        val lastDot = cleaned.lastIndexOf('.')
        val lastComma = cleaned.lastIndexOf(',')
        val decimalAt = when {
            lastDot >= 0 && lastComma >= 0 -> maxOf(lastDot, lastComma)
            lastDot >= 0 -> if (cleaned.count { it == '.' } == 1) lastDot else -1
            lastComma >= 0 -> {
                val after = cleaned.length - lastComma - 1
                if (cleaned.count { it == ',' } == 1 && after in 1..2 && scale > 0) lastComma else -1
            }
            else -> -1
        }
        val integer = if (decimalAt < 0) cleaned else cleaned.substring(0, decimalAt)
        if (integer.any { !it.isDigit() } && !grouped.matches(integer)) return null
        if (decimalAt >= 0 && cleaned[decimalAt] in integer) return null
        val whole = integer.filter { it.isDigit() }
        val fraction = if (decimalAt < 0) "" else cleaned.substring(decimalAt + 1)
        if (fraction.length > scale) return null
        if (whole.length > 15) return null
        var minor = (whole.ifEmpty { "0" }).toLongOrNull() ?: return null
        repeat(scale) { minor = minor * 10 }
        val frac = fraction.padEnd(scale, '0')
        if (scale > 0 && frac.isNotEmpty()) minor += frac.toLong()
        return minor.takeIf { it in 0..MAX_MINOR }
    }

    fun format(minor: Long, currency: String, hidden: Boolean = false): String {
        if (hidden) return if (currency == PESO_CODE) "$PESO••••" else "$currency ••••"
        val negative = minor < 0
        val abs = if (minor == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(minor)
        val scale = scale(currency)
        var divisor = 1L
        repeat(scale) { divisor *= 10 }
        val whole = (abs / divisor).toString().reversed().chunked(3).joinToString(",").reversed()
        val fraction = if (scale == 0) "" else "." + (abs % divisor).toString().padStart(scale, '0')
        return (if (negative) "-" else "") + (if (currency == PESO_CODE) PESO else "$currency ") + "$whole$fraction"
    }

    fun whole(minor: Long, currency: String, hidden: Boolean = false): String {
        val unit = minorPerUnit(currency)
        val units = (kotlin.math.abs(minor) + unit / 2) / unit
        val text = format(units * unit, currency, hidden)
        return if (hidden) text else (if (minor < 0 && units > 0) "-" else "") + (if (scale(currency) == 0) text else text.substringBeforeLast('.'))
    }

    fun minorPerUnit(currency: String): Long {
        var unit = 1L
        repeat(scale(currency)) { unit *= 10 }
        return unit
    }

    fun label(currency: String): String = if (currency == PESO_CODE) PESO else currency

    fun plain(minor: Long, currency: String): String {
        val scale = scale(currency)
        var divisor = 1L
        repeat(scale) { divisor *= 10 }
        if (scale == 0) return minor.toString()
        val abs = kotlin.math.abs(minor)
        return (if (minor < 0) "-" else "") + "${abs / divisor}.${(abs % divisor).toString().padStart(scale, '0')}"
    }
}
