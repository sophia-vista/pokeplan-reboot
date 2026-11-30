package app.pokeplan.ui.gear

import app.pokeplan.app.GearRates
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

class CurrencyInfo(val code: String, val name: String, val aliases: List<String> = emptyList(), val minorUnits: Int = 2)

object Currencies {
    val all: List<CurrencyInfo> = listOf(
        CurrencyInfo("USD", "US dollar", listOf("dollar", "dollars", "buck")), CurrencyInfo("EUR", "Euro", listOf("euros")), CurrencyInfo("JPY", "Japanese yen", listOf("yen"), 0),
        CurrencyInfo("PHP", "Philippine peso", listOf("peso", "pesos", "piso")), CurrencyInfo("CNY", "Chinese yuan", listOf("yuan", "rmb", "renminbi")), CurrencyInfo("KRW", "South Korean won", listOf("won"), 0),
        CurrencyInfo("GBP", "Pound sterling", listOf("pound", "pounds", "british pound", "quid")), CurrencyInfo("AUD", "Australian dollar"), CurrencyInfo("CAD", "Canadian dollar"), CurrencyInfo("NZD", "New Zealand dollar", listOf("kiwi")),
        CurrencyInfo("SGD", "Singapore dollar"), CurrencyInfo("HKD", "Hong Kong dollar"), CurrencyInfo("CHF", "Swiss franc", listOf("franc")), CurrencyInfo("THB", "Thai baht", listOf("baht")),
        CurrencyInfo("IDR", "Indonesian rupiah", listOf("rupiah")), CurrencyInfo("MYR", "Malaysian ringgit", listOf("ringgit")), CurrencyInfo("INR", "Indian rupee", listOf("rupee", "rupees")),
        CurrencyInfo("BRL", "Brazilian real", listOf("real")), CurrencyInfo("MXN", "Mexican peso"), CurrencyInfo("ZAR", "South African rand", listOf("rand")), CurrencyInfo("TRY", "Turkish lira", listOf("lira")),
        CurrencyInfo("SEK", "Swedish krona", listOf("krona", "kronor")), CurrencyInfo("NOK", "Norwegian krone", listOf("krone", "kroner")), CurrencyInfo("DKK", "Danish krone"), CurrencyInfo("ISK", "Icelandic króna", listOf("krona"), 0),
        CurrencyInfo("PLN", "Polish złoty", listOf("zloty")), CurrencyInfo("CZK", "Czech koruna", listOf("koruna")), CurrencyInfo("HUF", "Hungarian forint", listOf("forint")), CurrencyInfo("RON", "Romanian leu", listOf("leu")),
        CurrencyInfo("BGN", "Bulgarian lev", listOf("lev")), CurrencyInfo("ILS", "Israeli shekel", listOf("shekel", "nis")),
    )

    private val byCode = all.associateBy { it.code }

    fun info(code: String): CurrencyInfo? = byCode[code]

    fun name(code: String): String = byCode[code]?.name ?: ""

    fun label(code: String): String = byCode[code]?.let { "$code, ${it.name}" } ?: code

    fun search(query: String, among: Collection<String>? = null): List<CurrencyInfo> {
        val q = query.trim().lowercase()
        val pool = (among ?: all.map { it.code }).mapNotNull { code -> byCode[code] ?: CurrencyInfo(code, code) }
        if (q.isEmpty()) return pool
        return pool.map { c ->
            val names = listOf(c.code.lowercase(), c.name.lowercase()) + c.aliases
            val score = names.maxOf { n ->
                when {
                    n == q -> 100
                    n.startsWith(q) -> 60
                    q.length >= 2 && n.contains(q) -> 40
                    q.length >= 4 && n.split(' ').any { w -> w.length >= 4 && closeTo(q, w) } -> 20
                    else -> 0
                }
            }
            score to c
        }.filter { it.first > 0 }.sortedByDescending { it.first }.map { it.second }
    }

    private fun closeTo(a: String, b: String): Boolean {
        if (abs(a.length - b.length) > 1) return false
        var i = 0; var j = 0; var edits = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) { i++; j++; continue }
            if (++edits > 1) return false
            when { a.length > b.length -> i++; a.length < b.length -> j++; else -> { i++; j++ } }
        }
        return edits + (a.length - i) + (b.length - j) <= 1
    }

    fun format(amount: Double, code: String): String {
        val places = byCode[code]?.minorUnits ?: 2
        val scale = 10.0.pow(places)
        val rounded = round(abs(amount) * scale) / scale
        val whole = rounded.toLong()
        val fraction = if (places == 0) "" else "." + round((rounded - whole) * scale).toLong().toString().padStart(places, '0')
        val grouped = whole.toString().reversed().chunked(3).joinToString(",").reversed()
        return (if (amount < 0 && rounded != 0.0) "-" else "") + grouped + fraction + " " + code
    }

    fun plain(amount: Double, code: String): String {
        val places = byCode[code]?.minorUnits ?: 2
        val scale = 10.0.pow(places)
        val rounded = round(abs(amount) * scale) / scale
        val whole = rounded.toLong()
        val fraction = if (places == 0) "" else round((rounded - whole) * scale).toLong().toString().padStart(places, '0').trimEnd('0')
        return (if (amount < 0 && rounded != 0.0) "-" else "") + whole + (if (fraction.isEmpty()) "" else ".$fraction")
    }

    fun rows(home: String, board: List<String>, known: Collection<String>): List<String> = (listOf(home) + board).distinct().filter { it in known }

    /** The most rows the board holds: the home row and eleven more. */
    const val MAX_ROWS = 12

    /** The board as saved: row 0 is the home currency, the rest are the board in order. */
    class Board(val home: String, val board: List<String>)

    private fun Board.rows() = listOf(home) + board

    private fun List<String>.asBoard() = Board(first(), drop(1).take(MAX_ROWS - 1))

    /**
     * Changes the currency of one row from its code button. A currency already on another row swaps places with it,
     * so no code is ever shown twice. Every row is equal: the top row is simply the home currency.
     */
    fun change(home: String, board: List<String>, row: String, to: String): Board {
        val rows = (listOf(home) + board).distinct().toMutableList()
        val at = rows.indexOf(row)
        if (at < 0 || row == to) return Board(home, board)
        val other = rows.indexOf(to)
        if (other >= 0) { rows[at] = to; rows[other] = row } else rows[at] = to
        return rows.asBoard()
    }

    /** Moves a row one place up or down; the row that reaches the top becomes the home currency. */
    fun move(home: String, board: List<String>, row: String, up: Boolean): Board {
        val rows = (listOf(home) + board).distinct().toMutableList()
        val at = rows.indexOf(row)
        val to = if (up) at - 1 else at + 1
        if (at < 0 || to !in rows.indices) return Board(home, board)
        rows[at] = rows[to].also { rows[to] = rows[at] }
        return rows.asBoard()
    }

    /** Takes a row off the board; the last row cannot be removed. */
    fun remove(home: String, board: List<String>, row: String): Board {
        val rows = (listOf(home) + board).distinct().filter { it != row }
        return if (rows.isEmpty()) Board(home, board) else rows.asBoard()
    }

    /** Adds a currency as the last row, up to [MAX_ROWS]; one already there is left where it is. */
    fun add(home: String, board: List<String>, code: String): Board {
        val rows = (listOf(home) + board).distinct()
        return if (code in rows || rows.size >= MAX_ROWS) Board(home, board) else (rows + code).asBoard()
    }

    fun rate(from: String, to: String, rates: GearRates?, home: String, manual: Map<String, Double>): Double? {
        if (from == to) return 1.0
        manual[to]?.takeIf { from == home && it.isFinite() && it > 0 }?.let { return it }
        manual[from]?.takeIf { to == home && it.isFinite() && it > 0 }?.let { return 1.0 / it }
        val a = rates?.perUsd?.get(from) ?: return null
        val b = rates.perUsd[to] ?: return null
        val r = b / a
        return if (r.isFinite() && r > 0) r else null
    }
}

data class TravelCost(val reference: Double, val atQuotedRate: Double, val fees: Double, val total: Double, val extra: Double, val extraPercent: Double)

object Travel {
    fun estimate(foreign: Double, referenceRate: Double, quotedRate: Double?, feePercent: Double, feeFixed: Double): TravelCost? {
        if (!foreign.isFinite() || foreign < 0 || !referenceRate.isFinite() || referenceRate <= 0) return null
        val quoted = quotedRate ?: referenceRate
        if (!quoted.isFinite() || quoted <= 0 || !feePercent.isFinite() || feePercent < 0 || !feeFixed.isFinite() || feeFixed < 0) return null
        val reference = foreign / referenceRate
        val atRate = foreign / quoted
        val fees = atRate * feePercent / 100.0 + feeFixed
        val total = atRate + fees
        val extra = total - reference
        return TravelCost(reference, atRate, fees, total, extra, if (reference == 0.0) 0.0 else extra / reference * 100.0)
    }
}
