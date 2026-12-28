package app.pokeplan.app

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.serialization.Serializable

@Serializable
data class TransferSum(val count: Int = 0, val rareCandies: Long = 0, val poke: Long = 0, val from: Map<String, Int> = emptyMap()) {
    fun plus(origin: String, rareCandies: Int, poke: Int): TransferSum =
        TransferSum(count + 1, this.rareCandies + rareCandies, this.poke + poke, from + (origin to (from[origin] ?: 0) + 1))
}

@Serializable
data class TransferTally(
    val since: LocalDate? = null,
    val months: Map<String, TransferSum> = emptyMap(),
    val days: Map<LocalDate, TransferSum> = emptyMap(),
) {
    val total: Int get() = months.values.sumOf { it.count }

    fun startedBy(day: LocalDate): TransferTally = if (since != null) this else copy(since = day)

    fun add(day: LocalDate, origin: Origin?, rareCandies: Int, poke: Int): TransferTally {
        val from = origin?.how?.name ?: UNKNOWN_ORIGIN
        val month = day.toString().take(MONTH_LENGTH)
        val oldest = day.minus(DatePeriod(days = DAYS_KEPT - 1))
        return startedBy(day).copy(
            months = months + (month to (months[month] ?: TransferSum()).plus(from, rareCandies, poke)),
            days = days.filterKeys { it >= oldest } + (day to (days[day] ?: TransferSum()).plus(from, rareCandies, poke)),
        )
    }

    companion object {
        const val DAYS_KEPT = 90
        const val UNKNOWN_ORIGIN = "UNKNOWN"
        private const val MONTH_LENGTH = 7
    }
}
