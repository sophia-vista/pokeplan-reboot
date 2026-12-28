package app.pokeplan.world

object TimeAway {
    fun counted(since: Long, now: Long, most: Long): Long = (now - since).coerceIn(0, most)

    fun tooFarAhead(settled: Long, now: Long, most: Long): Long = (settled - now - most).coerceAtLeast(0)
}
