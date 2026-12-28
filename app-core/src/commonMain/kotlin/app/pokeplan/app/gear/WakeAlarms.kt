package app.pokeplan.app.gear

import app.pokeplan.app.AppData
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.kit.DatePattern
import app.pokeplan.kit.DisplayFormat
import app.pokeplan.kit.Names
import app.pokeplan.plan.toEpochMillis
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
enum class WakeSound { CRY, TUNE, PHONE }

@Serializable
enum class WakeTune(val file: String, val label: String) {
    MISSION("jingle-mission-success", "Mission done"),
    SENTRY("jingle-decent-sentry-duty", "Sentry duty"),
    TEAM_CHARM("jingle-team-charm-jingle", "Team Charm"),
    EVOLUTION("evolution", "Evolution"),
}

@Serializable
data class WakeAlarm(
    val id: String,
    val time: LocalTime,
    val days: Set<DayOfWeek> = emptySet(),
    val name: String = "",
    val on: Boolean = true,
    val pokemonId: String? = null,
    val sound: WakeSound = WakeSound.CRY,
    val tune: WakeTune = WakeTune.MISSION,
    val growSeconds: Int = 30,
    val snoozeMinutes: Int = 10,
    val snoozeTimes: Int = 3,
    val vibrate: Boolean = true,
    val since: Long = 0,
    val onceOn: LocalDate? = null,
    val skip: LocalDate? = null,
) {
    val once: Boolean get() = days.isEmpty()
}

@Serializable
data class Waker(val pokemonId: String, val speciesId: Int, val formId: Int, val cosmetic: String? = null, val shiny: Boolean = false, val name: String = "")

@Serializable
data class ShelvedAlarm(val alarm: WakeAlarm, val waker: Waker? = null)

@Serializable
data class Snoozed(val shelved: ShelvedAlarm, val at: Long, val used: Int)

@Serializable
data class WakeShelf(
    val alarms: List<ShelvedAlarm> = emptyList(),
    val snoozed: List<Snoozed> = emptyList(),
    val handledAt: Long = 0,
    val rung: Map<String, Long> = emptyMap(),
    val datePattern: String = DatePattern.DEFAULT,
    val clock12Hour: Boolean = false,
) {
    val display: DisplayFormat get() = DisplayFormat(datePattern, clock12Hour)

    fun encode(): String = json.encodeToString(serializer(), this)

    companion object {
        private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

        fun decode(text: String?): WakeShelf = text?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() } ?: WakeShelf()
    }
}

@Serializable
data class WakeRing(val shelved: ShelvedAlarm, val at: Long, val used: Int = 0) {
    val alarm: WakeAlarm get() = shelved.alarm
    val snoozesLeft: Int get() = if (alarm.snoozeMinutes > 0) (alarm.snoozeTimes - used).coerceAtLeast(0) else 0
}

object WakeAlarms {
    const val MAX_ALARMS = 20
    const val MAX_NAME = 24
    const val RING_MILLIS = 10 * 60_000L
    const val LATE_MILLIS = 10 * 60_000L
    const val QUIETEST = 0.08f
    val GROW_SECONDS = listOf(0, 15, 30, 60)
    val SNOOZE_MINUTES = listOf(0, 5, 10, 15, 20)
    val SNOOZE_TIMES = listOf(1, 2, 3, 5)

    fun set(alarms: List<WakeAlarm>, alarm: WakeAlarm, now: Long, zone: TimeZone): List<WakeAlarm>? {
        val known = alarms.any { it.id == alarm.id }
        if (!known && alarms.size >= MAX_ALARMS) return null
        val next = turned(tidy(alarm), on = true, now, zone)
        return (if (known) alarms.map { if (it.id == alarm.id) next else it } else alarms + next).sortedWith(ORDER)
    }

    internal val ORDER = compareBy<WakeAlarm>({ it.time }, { it.name }, { it.id })

    private fun tidy(alarm: WakeAlarm): WakeAlarm = alarm.copy(
        time = LocalTime(alarm.time.hour, alarm.time.minute),
        name = Names.tidy(alarm.name, MAX_NAME),
        growSeconds = alarm.growSeconds.coerceIn(0, 120),
        snoozeMinutes = alarm.snoozeMinutes.coerceIn(0, 60),
        snoozeTimes = alarm.snoozeTimes.coerceIn(1, 10),
    )

    fun turned(alarm: WakeAlarm, on: Boolean, now: Long, zone: TimeZone): WakeAlarm {
        if (!on) return alarm.copy(on = false, skip = null, onceOn = null)
        val fresh = alarm.copy(on = true, since = now, skip = null, onceOn = null)
        if (!alarm.once) return fresh
        val today = now.toLocalDateTime(zone).date
        val day = if (moment(today, alarm.time, zone) > now) today else today.plus(1, DateTimeUnit.DAY)
        return fresh.copy(onceOn = day)
    }

    private fun moment(day: LocalDate, time: LocalTime, zone: TimeZone): Long = LocalDateTime(day, time).toEpochMillis(zone)

    private fun moments(alarm: WakeAlarm, after: Long, zone: TimeZone, skipping: Boolean = true): Sequence<Pair<LocalDate, Long>> {
        if (!alarm.on) return emptySequence()
        val floor = maxOf(after, alarm.since)
        if (alarm.once) {
            val day = alarm.onceOn ?: return emptySequence()
            return sequenceOf(day to moment(day, alarm.time, zone)).filter { it.second > floor }
        }
        val from = floor.toLocalDateTime(zone).date
        return (0..SEARCH_DAYS).asSequence().map { from.plus(it, DateTimeUnit.DAY) }
            .filter { it.dayOfWeek in alarm.days && !(skipping && it == alarm.skip) }
            .map { it to moment(it, alarm.time, zone) }
            .filter { it.second > floor }
    }

    private const val SEARCH_DAYS = 15

    fun next(alarm: WakeAlarm, after: Long, zone: TimeZone): Long? = moments(alarm, after, zone).firstOrNull()?.second

    fun skipNext(alarm: WakeAlarm, now: Long, zone: TimeZone): WakeAlarm {
        if (alarm.once) return turned(alarm, on = false, now, zone)
        val day = moments(alarm, now, zone, skipping = false).firstOrNull()?.first ?: return alarm
        return alarm.copy(skip = day)
    }

    fun skipping(alarm: WakeAlarm, now: Long, zone: TimeZone): Boolean =
        alarm.skip != null && moments(alarm, now, zone, skipping = false).firstOrNull()?.first == alarm.skip

    fun settle(alarms: List<WakeAlarm>, now: Long, zone: TimeZone): List<WakeAlarm> = alarms.map { alarm ->
        when {
            !alarm.on -> alarm
            alarm.once -> if (next(alarm, now, zone) == null) turned(alarm, on = false, now, zone) else alarm
            alarm.skip != null && moment(alarm.skip, alarm.time, zone) <= now -> alarm.copy(skip = null)
            else -> alarm
        }
    }

    fun waker(alarm: WakeAlarm, data: AppData): Waker? {
        val mine = data.player.pokemon
        val found = mine.firstOrNull { it.id == alarm.pokemonId } ?: mine.firstOrNull { it.id == data.player.buddyId }
        return found?.let(::waker)
    }

    private fun waker(p: OwnedPokemon) = Waker(p.id, p.speciesId, p.shownForm.id, CosmeticForms.artKey(p), p.isShiny, p.nickname)

    fun shelve(data: AppData, old: WakeShelf): WakeShelf {
        val all = data.gear.alarms
        val fresh = all.associateBy({ it.id }, { ShelvedAlarm(it, waker(it, data)) })
        return old.copy(
            alarms = all.filter { it.on }.map { fresh.getValue(it.id) },
            snoozed = old.snoozed.mapNotNull { s ->
                val now = fresh[s.shelved.alarm.id]?.takeIf { it.alarm.since == s.shelved.alarm.since && (it.alarm.on || it.alarm.once) }
                now?.let { s.copy(shelved = s.shelved.copy(waker = it.waker)) }
            },
            rung = old.rung.filterKeys { it in fresh },
            datePattern = data.settings.display.pattern,
            clock12Hour = data.settings.clock12Hour,
        )
    }

    data class Tick(val shelf: WakeShelf, val ringing: List<WakeRing>, val missed: List<WakeRing>)

    fun tick(shelf: WakeShelf, now: Long, zone: TimeZone): Tick {
        val floor = if (shelf.handledAt in 1..now) shelf.handledAt else now - 1
        val due = shelf.alarms.mapNotNull { s ->
            moments(s.alarm, floor, zone).map { it.second }.takeWhile { it <= now }.lastOrNull { it != shelf.rung[s.alarm.id] }?.let { WakeRing(s, it) }
        } + shelf.snoozed.filter { it.at <= now }.map { WakeRing(it.shelved, it.at, it.used) }
        val (ringing, missed) = due.distinctBy { it.alarm.id }.sortedBy { it.at }.partition { now - it.at <= LATE_MILLIS }
        return Tick(
            shelf.copy(
                snoozed = shelf.snoozed.filter { it.at > now && due.none { r -> r.alarm.id == it.shelved.alarm.id } },
                handledAt = now,
                rung = shelf.rung + due.filter { it.used == 0 }.associate { it.alarm.id to it.at },
            ),
            ringing, missed,
        )
    }

    fun nextAt(shelf: WakeShelf, now: Long, zone: TimeZone): Long? {
        val planned = shelf.alarms.mapNotNull { s -> moments(s.alarm, now, zone).map { it.second }.firstOrNull { it != shelf.rung[s.alarm.id] } }
        return (planned + shelf.snoozed.map { it.at.coerceAtLeast(now + 1) }).minOrNull()
    }

    fun snooze(shelf: WakeShelf, rings: List<WakeRing>, now: Long): WakeShelf {
        val again = rings.filter { it.snoozesLeft > 0 }.map { Snoozed(it.shelved, now + it.alarm.snoozeMinutes * 60_000L, it.used + 1) }
        val ids = again.map { it.shelved.alarm.id }.toSet()
        return shelf.copy(snoozed = shelf.snoozed.filter { it.shelved.alarm.id !in ids } + again)
    }

    fun stop(shelf: WakeShelf, ids: Collection<String>): WakeShelf = shelf.copy(snoozed = shelf.snoozed.filter { it.shelved.alarm.id !in ids })

    fun loudness(elapsedMillis: Long, growSeconds: Int): Float {
        if (growSeconds <= 0) return 1f
        val part = (elapsedMillis.coerceAtLeast(0) / (growSeconds * 1000f)).coerceAtMost(1f)
        return QUIETEST + (1f - QUIETEST) * part * part
    }

    fun title(rings: List<WakeRing>): String = rings.map { it.alarm.name }.filter { it.isNotEmpty() }.distinct().joinToString(", ").ifEmpty { "Alarm" }
}
