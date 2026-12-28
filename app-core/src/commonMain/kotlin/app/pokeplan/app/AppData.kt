package app.pokeplan.app

import app.pokeplan.world.WorldData
import app.pokeplan.core.dex.Region
import app.pokeplan.core.reward.PlayerState
import app.pokeplan.core.reward.Reward
import app.pokeplan.plan.FailReason
import app.pokeplan.plan.FocusRecord
import app.pokeplan.plan.FocusSession
import app.pokeplan.plan.Goal
import app.pokeplan.plan.FrequencyTarget
import app.pokeplan.plan.Habit
import app.pokeplan.plan.QuietHours
import app.pokeplan.plan.DueReminder
import app.pokeplan.plan.Reminders
import app.pokeplan.plan.Recurrence
import app.pokeplan.plan.PlanEvent
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskList
import app.pokeplan.plan.WeeklyReview
import app.pokeplan.core.pokemon.PerkBonuses
import app.pokeplan.core.pokemon.Perks
import app.pokeplan.plan.FocusRules
import app.pokeplan.plan.Streaks
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RockFind(val itemId: String, val day: LocalDate)

@Serializable
data class AppData(
    val schema: Int = SCHEMA,
    val trainerName: String = "",
    val onboarded: Boolean = false,
    val player: PlayerState = PlayerState(),
    val settings: Settings = Settings(),
    val tasks: List<Task> = emptyList(),
    val lists: List<TaskList> = emptyList(),
    /** Tasks the player makes again and again (PLAN 3.5B). No day, deadline or reminder; never paid for. */
    val taskTemplates: List<app.pokeplan.plan.TaskTemplate> = emptyList(),
    /** Repeats the player sets again and again (PLAN 5.1A). Just the repeat; never paid for. */
    val repeatPresets: List<app.pokeplan.plan.RepeatPreset> = emptyList(),
    val events: List<PlanEvent> = emptyList(),
    val series: List<TaskSeries> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val legacyHabits: List<Habit> = emptyList(),
    val habitsMergedAtMillis: Long? = null,
    val goals: List<Goal> = emptyList(),
    val reviews: List<WeeklyReview> = emptyList(),
    val restDays: Set<LocalDate> = emptySet(),
    val activeDays: Set<LocalDate> = emptySet(),
    /** Game days on which something was written in a note, paid or not. For the quests that ask for note days. */
    val noteDays: Set<LocalDate> = emptySet(),
    /** What was done each game day, as counts of `module:kind:weight` (`LifeLedger`). Never a title, a name or a value. */
    val lifeDays: Map<LocalDate, Map<String, Int>> = emptyMap(),
    /** Actions counted toward each Pokémon method, by its name, and the Pokémon the methods brought that nobody has met yet. */
    val methodProgress: Map<String, Int> = emptyMap(),
    val encounters: List<app.pokeplan.core.life.Encounter> = emptyList(),
    val rockFind: RockFind? = null,
    /** One-off events seen while still ahead, and those whose day came and brought a Mystery Gift. */
    val countdowns: Set<String> = emptySet(),
    val dayCounts: List<app.pokeplan.plan.Countdown> = emptyList(),
    val trackers: List<app.pokeplan.plan.Tracker> = emptyList(),
    val giftsGiven: List<String> = emptyList(),
    val focusHistory: List<FocusRecord> = emptyList(),
    val focus: FocusSession? = null,
    val lastFocusEnd: FocusEnd? = null,
    /** When the break offered after a hatch ends (PLAN 6.3A); null when no break is running. A plain countdown that pays nothing. */
    val focusBreakEndsAt: Long? = null,
    val pending: List<PendingCompletion> = emptyList(),
    val rewardLog: List<RewardEntry> = emptyList(),
    val quests: Map<String, QuestState> = emptyMap(),
    val special: app.pokeplan.app.special.SpecialState = app.pokeplan.app.special.SpecialState(),
    val completedTrials: Set<String> = emptySet(),
    val stepWalks: Map<String, StepWalk> = emptyMap(),
    val emergencyPausesDay: LocalDate? = null,
    val emergencyPausesUsed: Int = 0,
    val pickedTaskId: String? = null,
    val seenRank: Int = 0,
    val lastSeenVersion: String = "0.1.0",
    val favorites: Set<String> = emptySet(),
    val world: WorldData = WorldData(),
    val gearHelpers: Map<String, String> = emptyMap(),
    val pickerOptions: List<String> = emptyList(),
    val gear: GearData = GearData(),
    val gearRates: GearRates? = null,
    val origins: Map<String, Origin> = emptyMap(),
    val transfers: TransferTally = TransferTally(),
    val shinySpecies: Set<Int> = emptySet(),
    val caughtForms: Set<Int> = emptySet(),
    val shinyForms: Set<Int> = emptySet(),
    val seenSpecies: Set<Int> = emptySet(),
    val counters: Map<String, Int> = emptyMap(),
    val shownCalendars: Set<Long> = emptySet(),
    val pokeMigration: PokeMigration? = null,
    val placesVersion: Int = 0,
    val tutorials: Set<String> = emptySet(),
    val healPaid: List<String> = emptyList(),
    val mintPaid: List<String> = emptyList(),
    val tradePaid: List<String> = emptyList(),
    val outbreaks: List<app.pokeplan.core.reward.Outbreak> = emptyList(),
    val outbreakPaid: List<String> = emptyList(),
    @SerialName("homePaid") val basePaid: List<String> = emptyList(),
    val linkPaid: List<String> = emptyList(),
    val teamGrowth: Map<String, app.pokeplan.core.pokemon.TeamGrowth> = emptyMap(),
    /** Ids of records that earned the flat "record kept" reward (4A), so each pays once. */
    val keptPaid: List<String> = emptyList(),
    val ledgerNotes: List<LedgerNote> = emptyList(),
    val marksPaid: List<String> = emptyList(),
    val decorations: List<String> = emptyList(),
    val houses: List<String> = emptyList(),
    val house: String? = null,
) {
    companion object {
        const val SCHEMA = 1
    }
}

@Serializable
data class LedgerNote(
    val eventId: String,
    val module: String,
    val ref: String,
    val kind: String,
    val atMillis: Long,
    val poke: Long = 0,
    val items: Map<String, Long> = emptyMap(),
)

@Serializable
data class PokeMigration(val legacyCoins: Int, val legacyWorldPoke: Int, val migratedAtMillis: Long, val rulesVersion: Int)

object Tutorials {
    const val PLAN_FOCUS = "plan-focus"

    const val CARE_BREATH = "care-breath"

    const val HEAL_WALK = "heal-walk"

    const val MINT_TALLY = "mint-tally"

    const val BASE_TIDY = "home-tidy"

    const val LINK_POSTCARD = "link-postcard"
}

@Serializable
enum class ThemeMode(val label: String) { SYSTEM("Match phone"), LIGHT("Light"), DARK("Dark") }

@Serializable
data class GearTimer(
    val id: String,
    val label: String,
    val durationMs: Long,
    val endsAt: Long = 0,
    val pausedLeftMs: Long = -1,
    val finished: Boolean = false,
) {
    val running: Boolean get() = endsAt > 0 && !finished
    val paused: Boolean get() = pausedLeftMs >= 0 && !finished

    fun leftAt(now: Long): Long = when {
        finished -> 0
        running -> (endsAt - now).coerceAtLeast(0)
        paused -> pausedLeftMs
        else -> durationMs
    }
}

@Serializable
data class GearStopwatch(
    val accumulatedMs: Long = 0,
    val runningSince: Long = 0,
    val laps: List<Long> = emptyList(),
) {
    val running: Boolean get() = runningSince > 0

    fun elapsedAt(now: Long): Long = accumulatedMs + if (running) (now - runningSince).coerceAtLeast(0) else 0
}

@Serializable
data class GearData(
    val removed: List<String> = emptyList(),
    val favorites: List<String> = emptyList(),
    val recents: List<String> = emptyList(),
    val homeCurrency: String = "PHP",
    val currencyBoard: List<String> = listOf("USD", "JPY", "EUR", "KRW", "CNY"),
    val manualRates: Map<String, Double> = emptyMap(),
    val feePercent: Double = 0.0,
    val feeFixed: Double = 0.0,
    val unitFavorites: List<String> = emptyList(),
    val unitCategory: String = "length",
    val unitDecimals: Int = 6,
    val calcHistory: List<String> = emptyList(),
    val calcHistoryOn: Boolean = false,
    val calcMemory: Double = 0.0,
    val calcDegrees: Boolean = true,
    val timers: List<GearTimer> = emptyList(),
    val stopwatch: GearStopwatch = GearStopwatch(),
    val alarms: List<app.pokeplan.app.gear.WakeAlarm> = emptyList(),
    val pickerWeights: Map<String, Int> = emptyMap(),
    val pickerHistory: List<String> = emptyList(),
    val pickerHistoryOn: Boolean = false,
    val diceHistory: List<String> = emptyList(),
    val diceHistoryOn: Boolean = false,
    val lightColor: String = "white",
    val lightBrightness: Float = 1f,
    val clockZones: List<String> = emptyList(),
    val seaLevelHpa: Float = 1013.25f,
    val waypoints: List<Waypoint> = emptyList(),
    val soundOffsetDb: Float = 90f,
    val camera: CameraPrefs = CameraPrefs(),
) {
    companion object {
        const val MAX_RECENTS = 6
        const val MAX_HISTORY = 30
    }
}

/**
 * What the Composition Camera remembers (GEAR 5.24), device-only like the rest of [GearData]: the guide and its orientation, the
 * starred guides, the picture shape and flash by name, and the switches. [levelLine] null means "as the guide says" (Horizon starts it on).
 */
@Serializable
data class CameraPrefs(
    val template: String = "",
    val orientation: Int = 0,
    val favourites: List<String> = emptyList(),
    val shape: String = "R4_3",
    val flash: String = "OFF",
    val levelLine: Boolean? = null,
    val suggestZoom: Boolean = true,
    /** GEAR 5.24A: the haptics and the blink on a photo (default on); the shutter sound follows the phone's silent mode (default on). */
    val feedback: Boolean = true,
    val shutterSound: Boolean = true,
    /** "OFF", "HDR" or "NIGHT": only offered when the phone's camera extensions report it. */
    val enhance: String = "OFF",
    /** Adds the phone's last known location to a photo; off by default and never in locked mode. */
    val location: Boolean = false,
    /** The last scene chosen (a scene id, or empty for all guides). */
    val scene: String = "",
)

@Serializable
data class Waypoint(val id: String, val name: String, val latitude: Double, val longitude: Double, val accuracyMeters: Float, val atMillis: Long) {
    companion object { const val MAX = 30 }
}

@Serializable
data class GearRates(val date: String, val perUsd: Map<String, Double>, val fetchedAtMillis: Long = 0, val source: String = "")

@Serializable
data class Settings(
    /** How the PC marks spare duplicates (`POKEMON_ECOSYSTEM.md` 6.5.1); kept so it is still on next visit. */
    val pcHighlight: PcHighlight = PcHighlight.OFF,
    val pcView: PcView = PcView(),
    val region: Region = Region.PLAN,
    val defaultFocusMinutes: Int = 25,
    val deepFocus: Boolean = false,
    val focusCountUp: Boolean = false,
    val sound: Boolean = true,
    val effectsVolume: Int = 100,
    val criesVolume: Int = -1,
    val townCalls: Boolean = true,
    val reduceMotion: Boolean = false,
    val stillOnBatterySaver: Boolean = true,
    val storyAutoAdvance: Boolean = false,
    val plainLongText: Boolean = false,
    val haptics: Boolean = true,
    val weekStartsOnMonday: Boolean = true,
    val weekStartDay: String = "",
    val dateFormat: String = app.pokeplan.kit.DatePattern.DEFAULT,
    val clock12Hour: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val appBackground: String = "day",
    val reminders: Boolean = true,
    val quietHours: QuietHours = QuietHours(),
    val repeatReminders: Boolean = true,
    val focusHalfway: Boolean = true,
    /** Package names of the apps the player may open from Focus without failing the session (PLAN 6.3A). */
    val focusAllowedApps: List<String> = emptyList(),
    val focusEnd: Boolean = true,
    val focusSilence: Boolean = false,
    val worldJobAlerts: Boolean = true,
    val worldNewsAlerts: Boolean = false,
    val lockedModules: Set<String> = emptySet(),
    /**
     * Modules the player does not use (owner, 12 December 2026, review question 9A): Home, the Modules menu and its search
     * leave them out; what they saved, their reminders and their widgets stay. Plan cannot be hidden. Module names.
     */
    val hiddenModules: Set<String> = emptySet(),
    val mutedModules: Set<String> = emptySet(),
    /** Life modules whose Pokémon rewards the player turned off here (PLAN and CARE; the others keep the switch in their own settings). Module ids. */
    val rewardsOff: Set<String> = emptySet(),
    /** Blocks of Home the player switched off (REP-158), by name. Today and the module cards cannot be hidden. */
    val hiddenHomeBlocks: Set<String> = emptySet(),
    val streakReminder: Boolean = false,
    val streakReminderHour: Int = 20,
    val weeklyRecap: Boolean = true,
    val worldScroll: Boolean = true,
    val defaultReward: app.pokeplan.core.reward.RewardFocus = app.pokeplan.core.reward.RewardFocus.EXP,
    val calendarHintDismissed: Boolean = false,
    val eventsView: String = "",
    val monthTracker: String? = null,
    val widgetCountdown: String? = null,
) {
    val effectsLevel: Float get() = if (sound) effectsVolume / 100f else 0f

    val criesLevel: Float get() = if (sound) (if (criesVolume < 0) effectsVolume else criesVolume) / 100f else 0f

    val weekStart: DayOfWeek
        get() = DayOfWeek.entries.firstOrNull { it.name == weekStartDay }
            ?: if (weekStartsOnMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY

    fun withWeekStart(day: DayOfWeek): Settings =
        copy(weekStartDay = day.name, weekStartsOnMonday = day == DayOfWeek.MONDAY)

    val display: app.pokeplan.kit.DisplayFormat
        get() = app.pokeplan.kit.DisplayFormat(app.pokeplan.kit.DatePattern.resolve(dateFormat), clock12Hour, weekStart)

    fun clamped(): Settings = copy(
        defaultFocusMinutes = defaultFocusMinutes.coerceIn(FocusRules.RETRY_MINUTES, FocusRules.MAX_MINUTES),
        effectsVolume = effectsVolume.coerceIn(0, 100),
        criesVolume = criesVolume.coerceIn(-1, 100),
        streakReminderHour = streakReminderHour.coerceIn(0, 23),
    )
}

@Serializable
data class TaskSeries(
    val template: Task,
    val recurrence: Recurrence? = null,
    val firstTaskId: String? = null,
    val target: FrequencyTarget? = null,
    val createdOn: LocalDate? = null,
    val completions: Set<LocalDate> = emptySet(),
    val paidOn: LocalDate? = null,
) {
    init {
        require((recurrence != null) != (target != null)) { "a recurring task has a calendar rule or a frequency target, not both" }
    }

    fun asHabit(): Habit? = target?.let { Habit(template.id, template.title, template.rank, it, createdOn ?: LocalDate(1970, 1, 1), completions, paidOn) }

    companion object {
        fun of(h: Habit, createdAtMillis: Long): TaskSeries = TaskSeries(
            template = Task(id = h.id, seriesId = h.id, title = h.title, rank = h.rank, createdAtMillis = createdAtMillis),
            target = h.target, createdOn = h.createdOn, completions = h.completions, paidOn = h.paidOn,
        )
    }
}

@Serializable
data class PendingCompletion(
    val original: Task,
    val done: Task,
    val pays: Boolean,
    val tier: Int,
    val onTime: Boolean,
    val focusedOnIt: Boolean,
    val finalAtMillis: Long,
)

@Serializable
data class VisitorOrigin(val speciesId: Int, val visitorId: String, val epochDay: Long, val inherited: List<String> = emptyList(), val note: String = "")

@Serializable
data class Origin(val how: How, val region: Region? = null, val visitor: VisitorOrigin? = null) {
    enum class How(val label: String, val module: String? = null) {
        STARTER("Your first partner"),
        FOCUS_EGG("Hatched from a Focus Egg", "Plan"),
        TASK_EGG("Hatched from a Task Egg", "Plan"),
        CARE_EGG("Arrived through Care", "Care"),
        FIELD_EGG("Found by Field Research", "Heal"),
        LEDGER_EGG("Found by Ledger Research", "Mint"),
        HABITAT_EGG("Found by Habitat Discovery", "Base"),
        POSTCARD_EGG("Brought by Delibird mail", "Link"),
        SAFARI("Found in a Friend Safari", "Link"),
        MYSTERY_GIFT("From a Mystery Gift", "Plan"),
        HONEY_TREE("Met at the Honey Tree", "Care"),
        POKE_RADAR("Caught with the Poké Radar", "Heal"),
        SAFARI_ZONE("Met on a Safari walk", "Heal"),
        POKEMON_SLEEP("Came to sleep beside you", "Heal"),
        FISHING_ROD("Hooked with the fishing rod", "Heal"),
        POKEMON_CENTER("Hatched from the nurse's egg", "Heal"),
        GIMMIGHOUL_COINS("Drawn in by Gimmighoul coins", "Mint"),
        BILL_TRADE("From an in-game trade", "Mint"),
        SECRET_BASE("Dropped into your Secret Base", "Base"),
        SNAP("Met through a photo", "Link"),
        UNOWN("Spelled out of your notes", "Plan"),
        ROTOM("Came out of an appliance", "Base"),
        POKEBLOCK("Drawn to a Pokéblock", "Base"),
        BEFRIENDED("Befriended on a Care visit", "Care"),
        QUEST("Earned on a quest"),
        WORLD("Found in the World"),
        SPECIAL("Came by a way of its own"),
        RESCUE_BASE("Joined at the Rescue Base"),
        DEEP_DIVE("Joined in Guild Expedition"),
        SAFARI_EGG("Hatched from a Safari Zone egg"),
        CHALLENGER("Won from a Battle Maison challenger"),
        POKEATHLON("Won at the Pokéathlon", "World"),
    }
}

@Serializable
data class RewardEntry(
    val atMillis: Long,
    val source: String,
    val rewards: List<Reward>,
    val seen: Boolean = false,
    /** The arrival cutscene for a Pokémon in this entry has played; `seen` still waits for the reward card's OK, so a restart does not replay it. */
    val scenePlayed: Boolean = false,
    /** What the party added, ready to show: "Machop added 2 Exp. Candy". */
    val help: String? = null,
)

@Serializable
data class FocusEnd(
    val atMillis: Long,
    val completed: Boolean,
    val failReason: FailReason? = null,
    val guarded: Boolean = false,
    val minutes: Int = 0,
    val plannedMinutes: Int = 0,
    val taskId: String? = null,
    val deepFocus: Boolean = false,
    val candies: Int = 0,
)


@Serializable
data class QuestState(
    val acceptedAtMillis: Long,
    val completedAtMillis: Long? = null,
    /** What was already done on the day the quest was accepted, so only what follows counts. */
    val before: Map<String, Int> = emptyMap(),
)

fun AppData.upcomingReminders(nowMillis: Long, zone: TimeZone): List<DueReminder> {
    if (!settings.reminders) return emptyList()
    val focusEnd = focus?.takeIf { !it.isFinished }?.let { it.startedAtMillis + it.durationMillis + it.pausedMillis }
    return Reminders.upcoming(tasks, nowMillis, zone, settings.quietHours, restDays, focusEnd)
}

enum class DexState(val label: String) {
    OWNED("Owned"),
    CAUGHT("Caught"),
    SEEN("Seen"),
    UNKNOWN("Not found yet");

    val caught: Boolean get() = this == OWNED || this == CAUGHT

    companion object {
        fun of(data: AppData, speciesId: Int): DexState = when {
            data.player.pokemon.any { it.speciesId == speciesId } -> OWNED
            speciesId in data.player.caught -> CAUGHT
            speciesId in data.seenSpecies -> SEEN
            else -> UNKNOWN
        }
    }
}

val AppData.caughtSpecies: Set<Int> get() = player.caught + player.pokemon.map { it.speciesId }

fun AppData.worldMissing(): app.pokeplan.world.Missing = app.pokeplan.world.Missing.of(player.pokemon, world.finds, caughtSpecies)

val AppData.perks: PerkBonuses get() = player.let { Perks.total(it.planLead, it.party, guardians = listOfNotNull(it.guardianOf(app.pokeplan.core.pokemon.PartyIds.PLAN)), companion = it.buddy) }

fun AppData.streakAt(now: LocalDateTime): Streaks.Result =
    Streaks.daily(activeDays, restDays, Streaks.streakDay(now), 0, settings.weekStart)

@Serializable
data class StepWalk(val lastCounter: Long, val walked: Int = 0) {
    fun reading(counter: Long): StepWalk = copy(lastCounter = counter, walked = walked + (if (counter >= lastCounter) (counter - lastCounter) else counter).toInt().coerceAtLeast(0))
}
