package app.pokeplan.app.gear

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.Egg
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.CandyRules
import app.pokeplan.core.pokemon.EvolutionContext
import app.pokeplan.core.pokemon.EvolutionOption
import app.pokeplan.core.pokemon.EvolutionRules
import app.pokeplan.core.pokemon.FriendshipRules
import app.pokeplan.core.pokemon.Guardians
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.ItemCategory
import app.pokeplan.core.pokemon.ItemEffects
import app.pokeplan.core.pokemon.ItemUse
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.GearTool
import app.pokeplan.world.Missions
import app.pokeplan.world.WorldReport
import app.pokeplan.world.ReportSummary
import app.pokeplan.world.WorldSim
import app.pokeplan.core.pokemon.Moveset
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.PerkBonuses
import app.pokeplan.core.pokemon.PerkSource
import app.pokeplan.core.pokemon.Perks
import app.pokeplan.core.pokemon.Transfer
import app.pokeplan.core.pokemon.TransferBlock
import app.pokeplan.core.reward.CandyType
import app.pokeplan.core.reward.RewardRules
import app.pokeplan.core.reward.TownFinds
import app.pokeplan.core.pokemon.Inventory
import app.pokeplan.core.pokemon.Shop
import app.pokeplan.core.reward.AchievementEvent
import app.pokeplan.core.reward.BefriendEvent
import app.pokeplan.core.reward.CareEvent
import app.pokeplan.core.reward.CareKind
import app.pokeplan.core.reward.HealEvent
import app.pokeplan.core.reward.HealKind
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.BaseKind
import app.pokeplan.core.reward.LinkEvent
import app.pokeplan.core.reward.LinkMoment
import app.pokeplan.core.reward.MintEvent
import app.pokeplan.core.reward.MintKind
import app.pokeplan.heal.HealRules
import app.pokeplan.core.reward.EffortEvent
import app.pokeplan.core.reward.Feature
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.plan.LinkKind
import app.pokeplan.plan.TaskLink
import app.pokeplan.plan.FailReason
import app.pokeplan.plan.FocusEvent
import app.pokeplan.plan.FocusRecord
import app.pokeplan.plan.FocusRules
import app.pokeplan.plan.FocusSession
import app.pokeplan.plan.PlanInsights
import app.pokeplan.plan.Habit
import app.pokeplan.plan.EventRepeat
import app.pokeplan.plan.PlanCalendar
import app.pokeplan.plan.PlanEvent
import app.pokeplan.plan.MiniQuest
import app.pokeplan.plan.MiniQuests
import app.pokeplan.plan.PickForMe
import app.pokeplan.plan.Reviews
import app.pokeplan.plan.FrequencyProgress
import app.pokeplan.plan.FrequencyTarget
import app.pokeplan.plan.Frequency
import app.pokeplan.plan.HabitTarget
import app.pokeplan.plan.Phase
import app.pokeplan.plan.Rank
import app.pokeplan.plan.Recurrence
import app.pokeplan.plan.Repeat
import app.pokeplan.plan.DueReminder
import app.pokeplan.plan.ReminderOffset
import app.pokeplan.plan.Reminders
import app.pokeplan.plan.RecurringTasks
import app.pokeplan.plan.Streaks
import app.pokeplan.plan.Subtask
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskList
import app.pokeplan.plan.TaskRules
import app.pokeplan.plan.TaskState
import app.pokeplan.plan.TaskViews
import app.pokeplan.plan.toEpochMillis
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlin.random.Random
import app.pokeplan.app.gear.GearTimers
import app.pokeplan.app.plan.LinkOwner
import app.pokeplan.app.plan.LinkState
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.storage.SavedDocument
import app.pokeplan.app.storage.Storage
import app.pokeplan.kit.newId
import app.pokeplan.app.GameStore
import app.pokeplan.app.CameraPrefs
import app.pokeplan.app.GearData
import app.pokeplan.app.GearHelper
import app.pokeplan.app.GearRates
import app.pokeplan.app.GearTimer
import app.pokeplan.app.Places
import app.pokeplan.app.moveTo

fun GameStore.gearCandidates(tool: GearTool): List<OwnedPokemon> =
    data.player.pokemon.filter { tool.helps(it.speciesId) && Places.movable(data, it.id) }.sortedWith(compareByDescending<OwnedPokemon> { it.friendship }.thenByDescending { it.level }.thenBy { it.id })

fun GameStore.gearHelper(tool: GearTool): GearHelper {
    val owned = data.gearHelpers[tool.name]?.let { id -> data.player.pokemon.firstOrNull { it.id == id && tool.helps(it.speciesId) } }
    return when {
        owned != null -> GearHelper.Owned(owned)
        else -> GearHelper.None
    }
}

fun GameStore.assignGearHelper(tool: GearTool, pokemonId: String): Boolean {
    val mon = data.player.pokemon.firstOrNull { it.id == pokemonId } ?: return false
    if (!tool.helps(mon.speciesId)) return false
    return moveTo(pokemonId) { d -> d.copy(gearHelpers = d.gearHelpers - tool.name + (tool.name to pokemonId)) }
}

fun GameStore.clearGearHelper(tool: GearTool) = update { it.copy(gearHelpers = it.gearHelpers - tool.name) }

fun GameStore.setPickerOptions(options: List<String>) = update { it.copy(pickerOptions = options.map { o -> o.trim() }.filter { o -> o.isNotEmpty() }.distinct().take(GameStore.MAX_PICKER_OPTIONS)) }

fun GameStore.saveGearRates(rates: GearRates) = update { it.copy(gearRates = rates) }

fun GameStore.changeGear(change: (GearData) -> GearData) = update { it.copy(gear = change(it.gear)) }

/** The Composition Camera's remembered choices (GEAR 5.24). */
fun GameStore.changeCamera(change: (CameraPrefs) -> CameraPrefs) = changeGear { it.copy(camera = change(it.camera)) }

fun GameStore.timerAdd(label: String, durationMs: Long): GearTimer? {
    val id = newId()
    val next = GearTimers.add(data.gear, id, label, durationMs) ?: return null
    update { it.copy(gear = next) }
    return next.timers.first { it.id == id }
}

fun GameStore.timerStart(id: String) = changeGear { GearTimers.start(it, id, nowMillis) }
fun GameStore.timerPause(id: String) = changeGear { GearTimers.pause(it, id, nowMillis) }
fun GameStore.timerAddTime(id: String, ms: Long) = changeGear { GearTimers.addTime(it, id, ms, nowMillis) }
fun GameStore.timerReset(id: String) = changeGear { GearTimers.reset(it, id) }
fun GameStore.timerEdit(id: String, label: String, durationMs: Long) = changeGear { GearTimers.edit(it, id, label, durationMs) }
fun GameStore.timerRemove(id: String) = changeGear { GearTimers.remove(it, id) }
fun GameStore.timersDismissFinished() = changeGear { GearTimers.dismissFinished(it) }

fun GameStore.timersTick(): List<GearTimer> {
    val (next, ran) = GearTimers.tick(data.gear, nowMillis)
    if (ran.isNotEmpty()) update { it.copy(gear = next) }
    return ran
}

fun GameStore.stopwatchStart() = changeGear { GearTimers.stopwatchStart(it, nowMillis) }
fun GameStore.stopwatchPause() = changeGear { GearTimers.stopwatchPause(it, nowMillis) }
fun GameStore.stopwatchLap() = changeGear { GearTimers.stopwatchLap(it, nowMillis) }
fun GameStore.stopwatchReset() = changeGear { GearTimers.stopwatchReset(it) }

fun GameStore.alarmSet(alarm: WakeAlarm): Boolean {
    val next = WakeAlarms.set(data.gear.alarms, alarm, nowMillis, zone) ?: return false
    changeGear { it.copy(alarms = next) }
    return true
}

private fun GameStore.changeAlarm(id: String, change: (WakeAlarm) -> WakeAlarm) =
    changeGear { g -> g.copy(alarms = g.alarms.map { if (it.id == id) change(it) else it }) }

fun GameStore.alarmTurn(id: String, on: Boolean) = changeAlarm(id) { WakeAlarms.turned(it, on, nowMillis, zone) }
fun GameStore.alarmSkipNext(id: String) = changeAlarm(id) { WakeAlarms.skipNext(it, nowMillis, zone) }
fun GameStore.alarmKeepNext(id: String) = changeAlarm(id) { it.copy(skip = null) }
val GameStore.clockZone: TimeZone get() = zone
fun GameStore.alarmNew(time: LocalTime): WakeAlarm = WakeAlarm(newId(), time)
fun GameStore.alarmPutBack(alarm: WakeAlarm) = changeGear { g -> if (g.alarms.any { it.id == alarm.id }) g else g.copy(alarms = (g.alarms + alarm).sortedWith(WakeAlarms.ORDER)) }
fun GameStore.alarmRemove(id: String) = changeGear { g -> g.copy(alarms = g.alarms.filter { it.id != id }) }

fun GameStore.alarmsSettle() {
    val next = WakeAlarms.settle(data.gear.alarms, nowMillis, zone)
    if (next != data.gear.alarms) changeGear { it.copy(alarms = next) }
}

fun GameStore.gearUsed(tool: GearTool) = changeGear { g -> g.copy(recents = (listOf(tool.name) + g.recents.filter { it != tool.name }).take(GearData.MAX_RECENTS)) }

fun GameStore.gearKept(tool: GearTool): List<app.pokeplan.core.reward.Reward>? =
    kept(app.pokeplan.core.reward.KeptEvent("gear:${tool.name}:$streakDay", app.pokeplan.core.reward.KeptModule.GEAR, nowMillis))

fun GameStore.gearRemove(tool: GearTool, removed: Boolean) = changeGear { g ->
    g.copy(removed = if (removed) g.removed.filter { it != tool.name } + tool.name else g.removed - tool.name)
}

fun GameStore.gearFavorite(tool: GearTool, on: Boolean) = changeGear { g -> g.copy(favorites = if (on) (g.favorites.filter { it != tool.name } + tool.name) else g.favorites - tool.name) }
