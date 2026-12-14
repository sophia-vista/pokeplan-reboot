package app.pokeplan.mint

import kotlinx.datetime.LocalDate

object StatementImport {
    const val MAX_CHARS = 2_000_000
    const val MAX_ROWS = 5_000

    sealed interface Parsed {
        data class Table(val rows: List<List<String>>, val delimiter: Char) : Parsed
        data class Refused(val reason: String) : Parsed
    }

    fun parse(text: String): Parsed {
        if (text.length > MAX_CHARS) return Parsed.Refused("That file is too big to import (over ${MAX_CHARS / 1_000_000} million characters).")
        val body = text.removePrefix("﻿")
        if (body.isBlank()) return Parsed.Refused("That file is empty.")
        if (body.take(2000).any { it == '\u0000' }) return Parsed.Refused("That does not look like a text (CSV) file.")
        val delimiter = detectDelimiter(body)
        val rows = ArrayList<List<String>>()
        val field = StringBuilder()
        var row = ArrayList<String>()
        var quoted = false
        var i = 0
        fun endField() { row.add(field.toString().trim()); field.clear() }
        fun endRow() {
            endField()
            if (row.any { it.isNotEmpty() }) rows.add(row)
            row = ArrayList()
        }
        while (i < body.length) {
            val c = body[i]
            when {
                quoted -> if (c == '"') {
                    if (i + 1 < body.length && body[i + 1] == '"') { field.append('"'); i++ } else quoted = false
                } else field.append(c)
                c == '"' && field.isBlank() -> { field.clear(); quoted = true }
                c == delimiter -> endField()
                c == '\r' -> { if (i + 1 < body.length && body[i + 1] == '\n') i++; endRow() }
                c == '\n' -> endRow()
                else -> field.append(c)
            }
            i++
            if (rows.size > MAX_ROWS + 50) return Parsed.Refused("That file has more than $MAX_ROWS rows. Split it by month and import them one at a time.")
        }
        if (quoted) return Parsed.Refused("A quoted field in that file never ends, so it is not a well-formed CSV.")
        if (field.isNotEmpty() || row.isNotEmpty()) endRow()
        if (rows.size < 2) return Parsed.Refused("That file needs a header row and at least one transaction.")
        return Parsed.Table(rows, delimiter)
    }

    private fun detectDelimiter(text: String): Char {
        val lines = text.lineSequence().take(8).filter { it.isNotBlank() }.toList()
        fun fields(line: String, d: Char): Int {
            var q = false; var n = 1
            for (c in line) if (c == '"') q = !q else if (c == d && !q) n++
            return n
        }
        return listOf(',', ';', '\t').maxByOrNull { d -> if (lines.isEmpty()) 0 else lines.map { fields(it, d) }.let { f -> if (f.all { it == f.first() } && f.first() > 1) f.first() * 10 else f.max() } } ?: ','
    }

    data class Columns(
        val date: Int? = null, val description: Int? = null, val amount: Int? = null, val debit: Int? = null, val credit: Int? = null, val reference: Int? = null,
        val flip: Boolean = false, val category: Int? = null, val time: Int? = null,
    ) {
        val usable: Boolean get() = date != null && (amount != null || debit != null || credit != null)
    }

    enum class DateOrder(val label: String, val example: String) {
        YEAR_FIRST("Year first", "2026-11-05"), DAY_FIRST("Day first", "05/11/2026"), MONTH_FIRST("Month first", "11/05/2026"),
    }

    private val months = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private val weekdays = listOf("mon", "tue", "wed", "thu", "fri", "sat", "sun")
    private val isoTime = Regex("^(\\d{4}-\\d{2}-\\d{2})T")

    fun guess(header: List<String>): Columns {
        val words = header.map { h -> h.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() } }
        // A keyword is whole words ("id" is not in "paid"); a long one may be the start of a word ("withdraw" in "withdrawal").
        fun has(col: List<String>, key: String): Boolean {
            val k = key.split(' ')
            fun same(w: String, p: String) = if (p.length <= 3) w == p else w.startsWith(p)
            return (0..col.size - k.size).any { i -> k.indices.all { j -> same(col[i + j], k[j]) } }
        }
        val taken = HashSet<Int>()
        // Stronger keywords first, an exact header before one that only contains it, and never a column twice.
        fun find(vararg keys: String, not: List<String> = emptyList()): Int? {
            val free = header.indices.filter { it !in taken && not.none { n -> has(words[it], n) } }
            val at = keys.firstNotNullOfOrNull { k -> free.firstOrNull { words[it] == k.split(' ') } }
                ?: keys.firstNotNullOfOrNull { k -> free.firstOrNull { has(words[it], k) } }
            return at?.also { taken += it }
        }
        val date = find("date", "posted", "time")
        val time = find("time")
        val debit = find("debit", "withdraw", "money out", "paid out", "outflow")
        val credit = find("credit", "deposit", "money in", "paid in", "inflow", not = listOf("card"))
        val pair = debit != null && credit != null
        if (!pair) { debit?.let(taken::remove); credit?.let(taken::remove) }
        val amount = if (pair) null else find("amount", "value", not = listOf("balance"))
        return Columns(
            date = date,
            description = find("description", "details", "payee", "merchant", "narrative", "particulars", "memo", "transaction"),
            amount = amount,
            debit = if (pair) debit else null,
            credit = if (pair) credit else null,
            reference = find("reference", "ref", "id", "trace", "confirmation"),
            category = find("category"),
            time = time,
        )
    }

    private val clockTime = Regex("(\\d{1,2}):(\\d{2})(?::(\\d{2}))?(?:\\.\\d+)?(?:\\s*([AaPp])\\.?[Mm]\\.?)?")

    /**
     * The time of day written in a cell, in seconds from midnight: "14:32", "14:32:10", "2026-11-05T14:32:10", "2:32 PM". A time zone
     * suffix is ignored (the time is read as the phone's own). Null when the cell holds no clock time.
     */
    fun parseTime(text: String): Int? {
        val m = clockTime.find(text.trim()) ?: return null
        var hour = m.groupValues[1].toIntOrNull() ?: return null
        val minute = m.groupValues[2].toIntOrNull() ?: return null
        val second = m.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
        val meridiem = m.groupValues[4].lowercase()
        if (minute > 59 || second > 59) return null
        if (meridiem.isNotEmpty()) { if (hour !in 1..12) return null; hour = hour % 12 + if (meridiem == "p") 12 else 0 }
        else if (hour > 23) return null
        return hour * 3600 + minute * 60 + second
    }

    fun detectOrder(samples: List<String>): DateOrder? {
        var first = false; var second = false
        for (s in samples) {
            val parts = s.trim().split('/', '-', '.', ' ').filter { it.isNotEmpty() }
            if (parts.size < 3) continue
            val a = parts[0].toIntOrNull() ?: continue
            val b = parts[1].toIntOrNull() ?: continue
            if (a > 31) return DateOrder.YEAR_FIRST
            if (a > 12) first = true
            if (b > 12) second = true
        }
        return when { first && !second -> DateOrder.DAY_FIRST; second && !first -> DateOrder.MONTH_FIRST; else -> null }
    }

    fun parseDate(text: String, order: DateOrder): LocalDate? {
        val t = text.trim().let { s -> isoTime.find(s)?.groupValues?.get(1) ?: s }.let { if (it.length > 10 && it.contains(' ') && it.first().isDigit() && it.indexOf(' ') in 8..10) it.substringBefore(' ') else it }
        val named = t.split('/', '-', '.', ' ', ',').filter { it.isNotEmpty() }
            .let { w -> if (w.size == 4 && w[0].all { it.isLetter() } && w[0].lowercase().take(3) in weekdays) w.drop(1) else w }
        if (named.size == 3 && named.any { w -> w.length >= 3 && w.all { it.isLetter() } }) {
            val monthIndex = named.indexOfFirst { w -> w.length >= 3 && w.all { it.isLetter() } }
            val month = months.indexOf(named[monthIndex].lowercase().take(3)) + 1
            if (month == 0) return null
            val others = named.filterIndexed { i, _ -> i != monthIndex }
            val numbers = others.map { it.toIntOrNull() ?: return null }
            val y = if (others[0].length == 4 || numbers[0] > 31) 0 else 1
            return date(year(numbers[y], others[y].length), month, numbers[1 - y])
        }
        val p = t.split('/', '-', '.').map { it.trim() }
        if (p.size != 3 || p.any { it.isEmpty() || !it.all(Char::isDigit) }) return null
        val n = p.map { it.toInt() }
        return when {
            p[0].length == 4 -> date(n[0], n[1], n[2])
            order == DateOrder.YEAR_FIRST -> null
            order == DateOrder.DAY_FIRST -> date(year(n[2], p[2].length), n[1], n[0])
            else -> date(year(n[2], p[2].length), n[0], n[1])
        }
    }

    private fun year(y: Int, digits: Int) = if (digits <= 2) 2000 + y else y

    private fun date(y: Int, m: Int, d: Int): LocalDate? =
        if (y !in 1990..2100 || m !in 1..12 || d !in 1..31) null else runCatching { LocalDate(y, m, d) }.getOrNull()

    fun parseSigned(cell: String, currency: String): Long? {
        var s = cell.trim()
        if (s.isEmpty()) return null
        var negative = false
        if (s.startsWith("(") && s.endsWith(")")) { negative = true; s = s.substring(1, s.length - 1) }
        val upper = s.uppercase().trim()
        if (upper.endsWith("DR")) { negative = true; s = s.dropLast(2) } else if (upper.endsWith("CR")) s = s.dropLast(2)
        s = s.trim()
        if (s.startsWith("-") || s.startsWith("−")) { negative = true; s = s.drop(1) } else if (s.endsWith("-")) { negative = true; s = s.dropLast(1) } else if (s.startsWith("+")) s = s.drop(1)
        val digits = s.filter { it.isDigit() || it == '.' || it == ',' }
        if (digits.isEmpty()) return null
        val rest = s.filterNot { it.isDigit() || it == '.' || it == ',' || it.isWhitespace() }
        if (rest.isNotEmpty() && rest.uppercase() != currency && rest.uppercase() != "PHP" && rest != "₱" && rest != "$" && rest != "€" && rest != "£" && rest != "¥" && rest.uppercase() != "P") return null
        val minor = Money.parse(digits, currency) ?: return null
        return if (negative) -minor else minor
    }

    enum class RowState { NEW, DUPLICATE, POSSIBLE, PROBLEM }

    data class Row(
        val line: Int, val state: RowState, val day: LocalDate? = null, val signedMinor: Long = 0, val description: String = "", val reference: String = "",
        val fingerprint: String = "", val problem: String = "", val categoryId: String? = null, val categoryName: String = "",
        /** The time of day the file gave, in seconds from midnight; null when it gave none (the record is saved at noon). */
        val secondOfDay: Int? = null,
    ) {
        val type: TxType get() = if (signedMinor < 0) TxType.EXPENSE else TxType.INCOME
        val amountMinor: Long get() = kotlin.math.abs(signedMinor)
        val keptByDefault: Boolean get() = state == RowState.NEW
    }

    data class Preview(val account: FinancialAccount, val columns: Columns, val order: DateOrder, val rows: List<Row>) {
        /** Rows whose file named a category that no open category of the right kind matches; they come in uncategorised. */
        val unmatchedCategories: Int get() = rows.count { it.state != RowState.PROBLEM && it.categoryName.isNotEmpty() && it.categoryId == null }
        val new: Int get() = rows.count { it.state == RowState.NEW }
        val duplicates: Int get() = rows.count { it.state == RowState.DUPLICATE }
        val possible: Int get() = rows.count { it.state == RowState.POSSIBLE }
        val problems: Int get() = rows.count { it.state == RowState.PROBLEM }
        val firstDay: LocalDate? get() = rows.mapNotNull { it.day }.minOrNull()
        val lastDay: LocalDate? get() = rows.mapNotNull { it.day }.maxOrNull()
    }

    fun normalised(text: String): String = text.lowercase().split(' ', '\t', '\n').filter { it.isNotEmpty() }.joinToString(" ")

    fun preview(table: List<List<String>>, account: FinancialAccount, columns: Columns, order: DateOrder, data: MintData): Preview {
        val body = table.drop(1)
        val known = data.transactions.mapNotNull { it.fingerprint }.toHashSet()
        val own = data.transactions.filter { (it.accountId == account.id || it.toAccountId == account.id) && it.status != TxStatus.VOIDED }.groupBy { it.day }
        // Same account, day, amount and direction; a transfer is money in on its destination and out on its source.
        fun looksLike(t: Transaction, signed: Long): Boolean {
            val amount = kotlin.math.abs(signed)
            return when {
                t.type == TxType.ADJUSTMENT -> false
                t.type == TxType.TRANSFER && t.toAccountId == account.id -> signed > 0 && t.amountMinor == amount
                t.accountId != account.id -> false
                t.type == TxType.TRANSFER -> signed < 0 && (t.amountMinor == amount || t.amountMinor + t.feeMinor == amount)
                else -> t.amountMinor == amount && (t.type == TxType.EXPENSE || t.type == TxType.FEE) == (signed < 0)
            }
        }
        val seen = HashMap<String, Int>()
        val rows = body.take(MAX_ROWS).mapIndexed { index, cells ->
            val line = index + 2
            fun cell(i: Int?) = i?.let { cells.getOrNull(it) }?.trim().orEmpty()
            val day = parseDate(cell(columns.date), order)
                ?: return@mapIndexed Row(line, RowState.PROBLEM, problem = if (cell(columns.date).isEmpty()) "No date." else "The date \"${cell(columns.date).take(20)}\" could not be read.")
            val signed: Long? = if (columns.amount != null) {
                parseSigned(cell(columns.amount), account.currency)?.let { if (columns.flip) -it else it }
            } else {
                val out = parseSigned(cell(columns.debit), account.currency)?.let { -kotlin.math.abs(it) }
                val inn = parseSigned(cell(columns.credit), account.currency)?.let { kotlin.math.abs(it) }
                when { out != null && inn != null && out != 0L && inn != 0L -> null; out != null && out != 0L -> out; inn != null && inn != 0L -> inn; else -> null }
            }
            if (signed == null) return@mapIndexed Row(line, RowState.PROBLEM, day, problem = "The amount could not be read.")
            if (signed == 0L) return@mapIndexed Row(line, RowState.PROBLEM, day, problem = "The amount is zero.")
            if (kotlin.math.abs(signed) > Money.MAX_MINOR) return@mapIndexed Row(line, RowState.PROBLEM, day, problem = "That amount looks wrong.")
            val description = cell(columns.description).take(MintRules.NAME_MAX * 2)
            val ref = cell(columns.reference).take(40)
            val base = "${account.id}|$day|$signed|${normalised(description)}|${ref}"
            val count = (seen[base] ?: 0) + 1
            seen[base] = count
            val fingerprint = "$base|#$count"
            val state = when {
                fingerprint in known -> RowState.DUPLICATE
                own[day].orEmpty().any { looksLike(it, signed) } -> RowState.POSSIBLE
                else -> RowState.NEW
            }
            val named = cell(columns.category).take(MintRules.NAME_MAX)
            val wanted = if (signed < 0) CategoryKind.EXPENSE else CategoryKind.INCOME
            val category = named.takeIf { it.isNotEmpty() }?.let { n -> data.categories.firstOrNull { !it.archived && it.kind == wanted && it.name.trim().equals(n, ignoreCase = true) } }
            val clock = (if (columns.time != null) parseTime(cell(columns.time)) else null) ?: parseTime(cell(columns.date))
            Row(line, state, day, signed, description, ref, fingerprint, categoryId = category?.id, categoryName = named, secondOfDay = clock)
        }
        return Preview(account, columns, order, rows)
    }

    /**
     * The text the player copies into a chat assistant together with screenshots of a statement. One sign rule for every account type
     * (money leaving or owed is negative), so a card or pay-later statement never needs "charges are plus". The player's own category
     * names are listed so the assistant picks from them; a name that matches none comes in uncategorised, nothing is created.
     */
    fun prompt(account: FinancialAccount, expenseCategories: List<String>, incomeCategories: List<String>): String {
        val owed = account.type.liability
        fun list(names: List<String>) = if (names.isEmpty()) "(none yet: leave the category empty)" else names.joinToString(", ")
        return buildString {
            appendLine("Read every transaction in the attached screenshots of my ${account.type.label.lowercase()} \"${account.name}\" (${account.currency}) and reply with ONLY a CSV, no other text.")
            appendLine()
            appendLine("Header exactly: date,description,amount,category")
            appendLine("- date: YYYY-MM-DD, then a space and the time as HH:MM (24-hour) when the screenshot shows a time. If the year is not shown, ask me instead of guessing.")
            appendLine("- description: the merchant or payee as shown, in double quotes if it contains a comma.")
            appendLine("- amount: a plain number with a minus sign or none, 2 decimals, no currency symbol and no thousands separator.")
            if (owed) appendLine("  A purchase, fee, interest or instalment charge is NEGATIVE. A payment to the account, a refund or a reversal is POSITIVE. Ignore how the statement shows the sign.")
            else appendLine("  Money that left the account is NEGATIVE. Money that came in is POSITIVE.")
            appendLine("- category: pick exactly one name from these lists, spelled the same, or leave it empty if none fits. Never invent one.")
            appendLine("  For negative rows use: ${list(expenseCategories)}")
            appendLine("  For positive rows use: ${list(incomeCategories)}")
            appendLine("- One row per transaction, oldest first. Do not merge, skip or total rows. Leave out balance, running total and pending-authorisation lines.")
            appendLine("- If a row is hard to read, still include it and end its description with \" CHECK\".")
            appendLine()
            append("After the CSV, on its own line outside it, give the row count and the sum of all amounts so I can check them.")
        }
    }

    /**
     * The prompt for the in-app AI reader (REP-137): the same rules as [prompt], but there is no chat to ask, so a missing
     * year is taken from [today] and the reply must be the CSV alone.
     */
    fun agentPrompt(account: FinancialAccount, expenseCategories: List<String>, incomeCategories: List<String>, today: LocalDate): String =
        prompt(account, expenseCategories, incomeCategories)
            .replace("If the year is not shown, ask me instead of guessing.", "If the year is not shown, use the year of today's date ($today), or the year before when that would put the date after today.")
            .substringBefore("\nAfter the CSV, on its own line")
            .trimEnd() + "\n\nReply with the CSV only: the header line, then the rows. No code fence, no row count, no other text."

    /** The CSV inside an assistant reply: from the `date,description,amount` header to the first blank line, code fences removed. Null when there is none. */
    fun csvFromReply(reply: String): String? {
        val lines = reply.lines().map { it.trimEnd('\r') }.filter { !it.trimStart().startsWith("```") }
        val start = lines.indexOfFirst { it.trim().lowercase().startsWith("date,description,amount") }
        if (start < 0) return null
        val rows = lines.drop(start).takeWhile { it.isNotBlank() }
        return rows.takeIf { it.size > 1 }?.joinToString("\n")
    }
}
