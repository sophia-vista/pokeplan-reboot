package app.pokeplan.ui.gear

/** `h:mm:ss`, or `m:ss` under an hour, for [totalSeconds]. */
internal fun formatHms(totalSeconds: Long): String {
    val h = totalSeconds / 3600
    val m = totalSeconds % 3600 / 60
    val s = totalSeconds % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}" else "$m:${s.toString().padStart(2, '0')}"
}

internal fun formatClock(totalSeconds: Long): String = (totalSeconds / 60).toString().padStart(2, '0') + ":" + (totalSeconds % 60).toString().padStart(2, '0')

/** A countdown's reading: whole seconds rounded up, so it never shows 0:00 while time is left. */
fun formatTimer(ms: Long): String = formatHms((ms.coerceAtLeast(0) + 999) / 1000)

fun formatStopwatch(ms: Long): String {
    val t = ms.coerceAtLeast(0)
    val cs = (t % 1000) / 10
    val total = t / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    val tail = s.toString().padStart(2, '0') + "." + cs.toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$tail" else "$m:$tail"
}

val QUICK_TIMER_MINUTES = listOf(1, 3, 5, 10, 15, 30, 60)
