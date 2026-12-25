package app.pokeplan.app

import app.pokeplan.core.life.FindPace
import app.pokeplan.core.pokemon.TeamGrowth
import app.pokeplan.core.pokemon.TeamRules
import kotlinx.datetime.Instant
import app.pokeplan.plan.Countdown
import app.pokeplan.plan.Tracker
import app.pokeplan.kit.Periods
import app.pokeplan.app.quest.Quest
import app.pokeplan.app.quest.Quests
import app.pokeplan.app.quest.Requirement
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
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
import app.pokeplan.world.ReportSummary
import app.pokeplan.core.pokemon.Moveset
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.PerkBonuses
import app.pokeplan.core.pokemon.PerkSource
import app.pokeplan.core.pokemon.Perks
import app.pokeplan.core.pokemon.Transfer
import app.pokeplan.core.pokemon.TransferBlock
import app.pokeplan.core.reward.CandyType
import app.pokeplan.core.reward.KeptEvent
import app.pokeplan.core.reward.KeptModule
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
import app.pokeplan.base.House
import app.pokeplan.core.reward.BaseKind
import app.pokeplan.core.reward.LinkEvent
import app.pokeplan.core.reward.SafariEvent
import app.pokeplan.core.reward.LinkMoment
import app.pokeplan.core.reward.MintEvent
import app.pokeplan.core.reward.MintKind
import app.pokeplan.heal.HealRules
import app.pokeplan.core.reward.Outcome
import app.pokeplan.core.life.Encounter
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.LifeWeight
import app.pokeplan.core.life.Methods
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.app.life.LifeEvent
import app.pokeplan.app.life.LifeLedger
import app.pokeplan.app.life.LifeOrigin
import app.pokeplan.app.life.ModuleLoops
import app.pokeplan.core.reward.Feature
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.RewardFocus
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.plan.LinkKind
import app.pokeplan.plan.FailReason
import app.pokeplan.plan.PlanInsights
import app.pokeplan.plan.PlanEvent
import app.pokeplan.plan.MiniQuest
import app.pokeplan.plan.MiniQuests
import app.pokeplan.plan.Rank
import app.pokeplan.plan.Streaks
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
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlin.random.Random
import app.pokeplan.app.plan.LinkOwner
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.storage.SavedDocument
import app.pokeplan.app.storage.Storage
import app.pokeplan.kit.newId
import app.pokeplan.app.world.worldSettle
import app.pokeplan.app.plan.advanceRepeats
import app.pokeplan.app.plan.convertFollowUp
import app.pokeplan.app.plan.linkedTask
import app.pokeplan.app.plan.settleEvents
import app.pokeplan.app.plan.settlePending
import app.pokeplan.app.plan.tickFocus

sealed interface FocusResult {
    data class Hatched(val rewards: List<Reward>) : FocusResult
    data class Failed(val reason: FailReason) : FocusResult
}

class GameStore(
    storage: Storage,
    private val clock: Clock,
    internal val zone: TimeZone = TimeZone.currentSystemDefault(),
    internal val rng: Random = Random,
) : World {
    override val display: app.pokeplan.kit.DisplayFormat get() = data.settings.display

    private val migrations = AppDataMigrations(nowMillis = { clock.nowMillis() }, today = { today })

    private val document = SavedDocument(storage, AppData.serializer(), json, tidy = migrations::tidy) { AppData() }

    val data: AppData get() = document.value

    fun observe(listener: (AppData) -> Unit): () -> Unit = document.observe(listener)

    fun reload() = document.reload()

    fun sync() = document.sync()

    internal fun update(change: (AppData) -> AppData) = document.update { before ->
        var after = migrations.renameBaseLock(migrations.foldPoke(before, change(before)))
        val shinyNow = FormDex.ownedSets(after.player.pokemon).shinySpecies
        if (!after.shinySpecies.containsAll(shinyNow)) after = after.copy(shinySpecies = after.shinySpecies + shinyNow)
        FormDex.record(after)
    }

    fun exportJson(): String {
        val pretty = Json(json) { prettyPrint = true }
        val full = json.encodeToJsonElement(AppData.serializer(), data.copy(shownCalendars = emptySet(), gearRates = null)) as JsonObject
        return pretty.encodeToString(JsonObject.serializer(), JsonObject(full.filterKeys { it !in EXPORT_LEFT_OUT }))
    }

    fun eraseDevice() = update { AppData() }

    fun setShownCalendars(ids: Set<Long>) = update { it.copy(shownCalendars = ids) }

    val nowMillis: Long get() = clock.nowMillis()
    val now: LocalDateTime get() = nowMillis.toLocalDateTime(zone)
    val today: LocalDate get() = now.date
    internal val epochDay: Long get() = streakDay.toEpochDays()

    val startOfTodayMillis: Long get() = LocalDateTime(today, kotlinx.datetime.LocalTime(0, 0)).toEpochMillis(zone)

    fun dayOf(millis: Long): LocalDate = millis.toLocalDateTime(zone).date

    val utcOffsetMillis: Long get() = zone.offsetAt(kotlin.time.Instant.fromEpochMilliseconds(nowMillis)).totalSeconds * 1000L

    internal fun newId(): String = newId(nowMillis, rng)

    fun tutorialOffered(id: String, careBreaks: Int = 0, healActivities: Int = 0, mintRecords: Int = 0, homeRecords: Int = 0, linkRecords: Int = 0): Boolean =
        TutorialEggs.offered(data, id, careBreaks, healActivities, mintRecords, homeRecords, linkRecords)

    fun completeTutorial(id: String): List<Reward>? {
        if (!data.onboarded || id in data.tutorials) return null
        val egg = TutorialEggs.eggFor(data, id) ?: return null
        val outcome = RewardEngine.tutorialEgg(data.player, egg.region, egg.party, newId(), nowMillis, rng)
        update { d -> log(egg.logPrefix + "first egg", outcome.rewards, d.copy(player = outcome.state, tutorials = d.tutorials + id), origin = Origin(egg.how, egg.region)) }
        return outcome.rewards
    }

    fun firstRecordEgg(id: String, records: Int): List<Reward>? = if (records > 0) completeTutorial(id) else null

    fun start(trainerName: String, starterSpeciesId: Int) {
        if (data.onboarded) return
        val option = HatchOption(starterSpeciesId, Dex.defaultForm(starterSpeciesId).identifier)
        val starter = Hatching.create(newId(), option, 0, nowMillis, 25, rng).copy(isShiny = false, inParty = false)
        val first = Task(
            id = newId(), title = "Finish your first task", rank = Rank.E, planned = today, tutorial = true, createdAtMillis = nowMillis,
        )
        update {
            it.copy(
                trainerName = trainerName.trim().ifEmpty { "Trainer" }, onboarded = true,
                player = it.player.copy(pokemon = listOf(starter), buddyId = starter.id, rolesVersion = ROLES_VERSION, caught = setOf(starter.speciesId)),
                placesVersion = Places.VERSION, tasks = listOf(first), origins = mapOf(starter.id to Origin(Origin.How.STARTER)),
            )
        }
    }

    fun rename(trainerName: String) = update { it.copy(trainerName = trainerName.trim().ifEmpty { it.trainerName }) }

    fun changeSettings(change: (Settings) -> Settings) = update { it.copy(settings = change(it.settings).clamped()) }

    internal fun log(source: String, rewards: List<Reward>, d: AppData, seen: Boolean = false, origin: Origin? = null, help: String? = null): AppData =
        RewardLog.add(d, nowMillis, source, rewards, seen, origin, help)

    internal fun noted(before: AppData, after: AppData, id: String, module: String, ref: String, kind: String, at: Long, extraPoke: Int = 0): AppData =
        RewardLog.noted(before, after, id, module, ref, kind, at, extraPoke)

    fun markRewardsSeen() = update { d -> d.copy(rewardLog = d.rewardLog.map { it.copy(seen = true) }) }

    /** Rewards not yet announced that a short message can carry. A hatch whose scene has not played waits for it, or the scene would be lost. */
    fun quietRewards(): List<RewardEntry> = data.rewardLog.filter { e -> !e.seen && (e.scenePlayed || e.source == WORLD_SOURCE || e.rewards.none { it is Reward.Hatched }) }

    /** Marks exactly [entries] announced. */
    fun markSeen(entries: List<RewardEntry>) = update { d -> d.copy(rewardLog = d.rewardLog.map { if (it in entries) it.copy(seen = true) else it }) }

    /** The arrival cutscene for [pokemonId] has started: saved, so opening the app again does not replay it. */
    fun markScenePlayed(pokemonId: String) = update { d ->
        d.copy(rewardLog = d.rewardLog.map { e -> if (e.rewards.any { it is Reward.Hatched && it.pokemon.id == pokemonId }) e.copy(scenePlayed = true) else e })
    }

    internal fun achieve(d: AppData, tier: Int, source: String, eventId: String, ref: String, onTime: Boolean = false, focusedOnIt: Boolean = false, picked: Boolean = false, focus: RewardFocus = RewardFocus.EXP, doneAtMillis: Long = nowMillis): AppData {
        val event = AchievementEvent(
            tier = tier, region = d.settings.region.open, onTime = onTime,
            focusedOnIt = focusedOnIt, picked = picked, newPokemonId = newId(), nowMillis = nowMillis, focus = focus,
        )
        val outcome = RewardEngine.achievement(d.player, event, rng)
        val lived = LifeLedger.lived(d.copy(player = outcome.state), LifeEvent(eventId, LifeModule.PLAN, "task", LifeWeight.ofTask(tier), doneAtMillis, ref), zone)
        return noted(d, log(source, outcome.rewards, lived, help = outcome.helpFrom(d.player.planLead)), eventId, "PLAN", ref, "task", nowMillis)
    }

    val careBuddy: OwnedPokemon? get() = data.player.careLead

    val streakDay: LocalDate get() = Streaks.streakDay(now)

    /** Whether [module] gives Pokémon rewards now. PLAN and CARE keep their switch here; the other stores check their own before they ask. */
    fun earns(module: LifeModule): Boolean = data.onboarded && module.id !in data.settings.rewardsOff

    fun setRewards(module: LifeModule, on: Boolean) = changeSettings { it.copy(rewardsOff = if (on) it.rewardsOff - module.id else it.rewardsOff + module.id) }

    private fun Outcome.helpFrom(lead: OwnedPokemon?): String? = if (helped > 0 && lead != null) "${lead.nickname} added $helped Exp. Candy" else null

    /**
     * Pays one life action, by the same steps for every module: the module's own payment [outcome], its egg meter where a feature
     * still has one, its Pokémon method, the day book, the log and the ledger. [extra] and [change] are what only one module adds.
     */
    private fun settle(
        d: AppData, event: LifeEvent, source: String, outcome: Outcome,
        extra: List<Reward> = emptyList(), advanceMethod: Boolean = true, change: (AppData) -> AppData = { it },
    ): Pair<AppData, List<Reward>> {
        val loop = ModuleLoops.of(event.module)
        val carryKey = "pace-egg-${event.module.id}"
        val paced = if (event.module == LifeModule.PLAN) FindPace.Paced(event.eggPoints, 0) else FindPace.scale(event.module, event.eggPoints, d.counters[carryKey] ?: 0)
        val meter = (d.counters[loop.meterKey] ?: 0) + paced.points
        var player = outcome.state
        val hatched = mutableListOf<Reward>()
        repeat(meter / loop.meterSize) {
            val egg = RewardEngine.moduleEgg(player, event.module, newId(), nowMillis, rng)
            player = egg.state
            hatched += egg.rewards
        }
        val rewards = outcome.rewards + hatched + extra
        var next = change(d.copy(player = player))
        next = next.copy(counters = next.counters + (loop.meterKey to meter % loop.meterSize) + (carryKey to paced.carry))
        next = LifeLedger.lived(next, event, zone)
        if (advanceMethod) next = LifeLedger.advance(next, event.method ?: PokemonMethod.of(event.module), event.methodActions, nowMillis, rng) { newId() }
        next = log(source, rewards, next, origin = Origin(loop.eggOrigin, event.module.region), help = outcome.helpFrom(d.player.lead(event.module.partyId)))
        return noted(d, next, event.id, event.module.id, event.ref, event.kind, event.doneAtMillis) to rewards
    }

    /** Runs [pay] in one save and ticks the mini-quest the action meets. */
    private fun settleNow(event: LifeEvent, pay: (AppData) -> Pair<AppData, List<Reward>>): List<Reward> {
        var rewards: List<Reward> = emptyList()
        update { d -> pay(d).also { rewards = it.second }.first }
        meetMiniQuest(event.module, event.kind)
        return rewards
    }

    override fun care(event: CareEvent): List<Reward>? {
        if (!earns(LifeModule.CARE)) return null
        val tally = Counters.care(event.kind)
        val day = streakDay
        val n = tally.get(data.counters, day) + 1
        val kind = event.kind.name.lowercase()
        val outcome = RewardEngine.care(data.player, event, rng)
        if (event.kind == CareKind.PLAY) {
            // Playing with a Pokémon is not a life action: it pays its small reward and marks no day.
            update { d -> noted(d, log(CARE_SOURCES.getValue(event.kind), outcome.rewards, d.copy(player = outcome.state, counters = tally.set(d.counters, day, n))), "care:$kind:${day.toEpochDays()}:$n", "CARE", "$kind:${day.toEpochDays()}", kind, event.nowMillis) }
            return outcome.rewards
        }
        val life = LifeEvent(
            "care:$kind:${day.toEpochDays()}:$n", LifeModule.CARE, kind, LifeWeight.of(event.kind), event.nowMillis, "$kind:${day.toEpochDays()}",
            methodActions = if (event.kind == CareKind.WEEKLY_RHYTHM) 0 else 1,
            method = if (event.kind == CareKind.ROUTINE) PokemonMethod.HONEY_TREE else PokemonMethod.HOT_SPRING,
        )
        return settleNow(life) { d -> settle(d, life, CARE_SOURCES.getValue(event.kind), outcome) { it.copy(counters = tally.set(it.counters, day, n)) } }
    }

    override fun heal(event: HealEvent): List<Reward>? {
        if (!earns(LifeModule.HEAL) || event.id in data.healPaid) return null
        val tally = Counters.heal(event.kind)
        val day = streakDay
        val paidToday = tally.get(data.counters, day)
        if (event.kind == HealKind.PARTICIPATION && paidToday >= HealRules.PARTICIPATION_PAID_PER_DAY) return null
        val outcome = RewardEngine.heal(data.player, event, rng)
        val life = LifeEvent(
            event.id, LifeModule.HEAL, event.kind.name.lowercase(), LifeWeight.of(event.kind), event.doneAtMillis ?: event.nowMillis, event.ref,
            methodActions = if (event.kind == HealKind.ACTIVITY || event.kind == HealKind.STEPS) 1 else 0, eggPoints = RewardEngine.HEAL_EGG_POINTS.getValue(event.kind),
            method = PokemonMethod.SAFARI_ZONE.takeIf { event.kind == HealKind.STEPS },
        )
        return settleNow(life) { d ->
            settle(d, life, HEAL_SOURCES.getValue(event.kind), outcome) {
                it.copy(counters = tally.set(it.counters, day, paidToday + 1), healPaid = (it.healPaid + event.id).takeLast(HEAL_PAID_KEPT))
            }
        }
    }

    private var importTraded: Boolean? = null

    fun <T> oneImport(block: () -> T): T {
        importTraded = false
        return try { block() } finally { importTraded = null }
    }

    override fun paid(occurrences: List<String>) {
        if (!earns(LifeModule.MINT)) return
        val fresh = occurrences.filter { it !in data.tradePaid }.distinct()
        if (fresh.isEmpty()) return
        val offer = importTraded != true
        if (importTraded != null) importTraded = true
        update { d ->
            val claimed = d.copy(tradePaid = (d.tradePaid + fresh).takeLast(TRADE_PAID_KEPT))
            if (offer) LifeLedger.offerTrade(claimed, newId(), nowMillis, rng) else claimed
        }
    }

    fun decline(encounterId: String) = update { d -> d.copy(encounters = d.encounters.filterNot { it.id == encounterId && it.method == PokemonMethod.BILL_TRADE }) }

    override fun mint(event: MintEvent): List<Reward>? = mintAll(listOf(event))

    /**
     * Pays several Mint events in one save; each event id pays once, in the order given. Rows of a bulk import each pay their candy
     * and Poké, but together they bring at most one Pokémon and mark no active day (owner, 22 December 2026).
     */
    override fun mintAll(events: List<MintEvent>): List<Reward>? {
        if (!earns(LifeModule.MINT)) return null
        val fresh = events.distinctBy { it.id }.filter { it.id !in data.mintPaid }
        if (fresh.isEmpty()) return null
        val paid = mutableListOf<Reward>()
        update { start ->
            paid.clear()
            var d = start
            for (event in fresh) {
                val tally = Counters.mint(event.kind)
                val period = if (event.kind == MintKind.REVIEW) weekStart else streakDay
                val outcome = RewardEngine.mint(d.player, event, rng)
                val life = LifeEvent(
                    event.id, LifeModule.MINT, event.kind.name.lowercase(), LifeWeight.of(event.kind), event.nowMillis, event.ref,
                    if (event.bulk) LifeOrigin.BULK else LifeOrigin.TYPED,
                    methodActions = if (event.kind == MintKind.LOGGED) 1 else 0, eggPoints = RewardEngine.MINT_EGG_POINTS.getValue(event.kind),
                )
                val (next, rewards) = settle(d, life, MINT_SOURCES.getValue(event.kind), outcome, advanceMethod = !event.bulk) {
                    it.copy(counters = tally.set(it.counters, period, tally.get(it.counters, period) + 1), mintPaid = (it.mintPaid + event.id).takeLast(MINT_PAID_KEPT))
                }
                val outbreak = RewardEngine.mintOutbreak(next.player, event, newId(), rng)
                d = next.copy(outbreaks = (next.outbreaks + listOfNotNull(outbreak)).takeLast(RewardEngine.MAX_PENDING_OUTBREAKS))
                paid += rewards
            }
            val rows = fresh.count { it.bulk && it.kind == MintKind.LOGGED }
            if (rows > 0) LifeLedger.advance(d, PokemonMethod.GIMMIGHOUL_COINS, rows, nowMillis, rng, bulk = true) { newId() } else d
        }
        fresh.filterNot { it.bulk }.map { it.kind }.distinct().forEach { meetMiniQuest(LifeModule.MINT, it.name.lowercase()) }
        return paid.toList()
    }

    /** The Pokémon [module]'s method brought, ready ones first. */
    fun encounters(module: LifeModule): List<Encounter> = LifeLedger.waiting(data, module).sortedBy { it.readyAtMillis }

    fun readyEncounters(): List<Encounter> = data.encounters.filter { it.isReady(nowMillis) }

    fun methodProgress(method: PokemonMethod): Int = LifeLedger.progress(data, method)

    /** Meets one of the Pokémon an encounter offers; it joins that module's party, or the PC when the party is full. */
    fun meet(encounterId: String, speciesId: Int): List<Reward>? {
        val encounter = data.encounters.firstOrNull { it.id == encounterId } ?: return null
        val outcome = Methods.claim(data.player, encounter, speciesId, newId(), nowMillis, rng) ?: return null
        val method = encounter.method
        val loop = ModuleLoops.of(method.module)
        update { d ->
            val met = d.copy(player = outcome.state, encounters = d.encounters.filterNot { it.id == encounterId })
            val next = LifeLedger.advance(met, method, 0, nowMillis, rng) { newId() }
            noted(d, log(loop.logPrefix + method.label, outcome.rewards, next, origin = Origin(ModuleLoops.originOf(method), method.module.region)), "${method.module.id}:encounter:$encounterId", method.module.id, encounterId, "encounter", nowMillis)
        }
        return outcome.rewards
    }

    // The two lists compared by identity: the save replaces them whole, and tick runs twice a second.
    private var giftCheck: Pair<List<PlanEvent>, LocalDate>? = null
    private var countsChecked: List<Countdown>? = null

    fun saveTracker(next: Tracker, titles: Map<LocalDate, List<String>> = emptyMap()) = update { d ->
        val old = d.trackers.firstOrNull { it.id == next.id }
        if (old == null) d.copy(trackers = d.trackers + next.copy(since = today), settings = d.settings.copy(monthTracker = next.id))
        else d.copy(trackers = d.trackers.map { if (it.id == next.id) old.changedTo(next, today, titles) else it })
    }

    fun deleteTracker(id: String) = update { d ->
        d.copy(trackers = d.trackers.filterNot { it.id == id }, settings = d.settings.copy(monthTracker = d.settings.monthTracker?.takeIf { it != id }))
    }

    fun restoreTracker(tracker: Tracker, shownOnMonth: Boolean) = update { d ->
        if (d.trackers.any { it.id == tracker.id }) d
        else d.copy(trackers = d.trackers + tracker, settings = if (shownOnMonth) d.settings.copy(monthTracker = tracker.id) else d.settings)
    }

    fun setTracked(trackerId: String, from: LocalDate, to: LocalDate, stateId: String?) = update { d ->
        d.copy(trackers = d.trackers.map { if (it.id == trackerId) it.setDays(from, maxOf(from, to), stateId) else it })
    }

    fun markPlaced(trackerId: String, day: LocalDate, stateId: String) = update { d ->
        d.copy(trackers = d.trackers.map { if (it.id == trackerId && day >= it.since) it.copy(placed = it.placed + (day to stateId)) else it })
    }

    fun saveCountdown(id: String?, title: String, date: LocalDate, everyMonths: Int, remindDays: Int?, since: Boolean, onWidget: Boolean? = null) {
        if (title.isBlank()) return
        val saved = Countdown(id ?: newId(), title.trim(), date, everyMonths.takeUnless { since } ?: 0, remindDays.takeUnless { since }, since)
        update { d ->
            val widget = when (onWidget) {
                true -> saved.id
                false -> d.settings.widgetCountdown.takeIf { it != saved.id }
                null -> d.settings.widgetCountdown
            }
            d.copy(dayCounts = if (id == null) d.dayCounts + saved else d.dayCounts.map { if (it.id == id) saved else it }, settings = d.settings.copy(widgetCountdown = widget))
        }
    }

    fun followNotes(notes: List<app.pokeplan.plan.notes.Note>) {
        val old = data.dayCounts.associateBy { it.id }
        val wanted = app.pokeplan.plan.notes.NoteCountdowns.of(notes).map { it.copy(remindDays = old[it.id]?.remindDays) }
        val next = data.dayCounts.filterNot { it.id.startsWith(app.pokeplan.plan.notes.NoteCountdowns.PREFIX) } + wanted
        if (next.toSet() != data.dayCounts.toSet()) update { it.copy(dayCounts = next) }
    }

    fun deleteCountdown(id: String) = update { d -> d.copy(dayCounts = d.dayCounts.filterNot { it.id == id }) }

    fun restoreCountdown(countdown: Countdown) = update { d -> if (d.dayCounts.any { it.id == countdown.id }) d else d.copy(dayCounts = d.dayCounts + countdown) }

    /** A one-off event seen while it was still ahead brings one Mystery Gift when its day comes (`MODULES/PLAN.md` 8.7). */
    private fun settleGifts() {
        val day = streakDay
        val checked = giftCheck
        if (checked != null && checked.first === data.events && checked.second == day && countsChecked === data.dayCounts) return
        val oneOff = data.events.filter { it.repeat == null }.map { it.id to it.day } +
            data.dayCounts.filter { it.everyMonths == 0 && !it.since }.map { it.id to it.date }
        val open = oneOff.filter { it.first !in data.giftsGiven }
        val ahead = open.filter { it.second > day }.map { it.first }
        val reached = open.filter { it.second <= day && it.first in data.countdowns }.map { it.first }
        val countdowns = ahead.toSet()
        if (countdowns != data.countdowns) update { d ->
            val next = d.copy(countdowns = countdowns, giftsGiven = (d.giftsGiven + reached).takeLast(GIFTS_KEPT))
            if (reached.isEmpty() || !earns(LifeModule.PLAN)) next else LifeLedger.advance(next, PokemonMethod.MYSTERY_GIFT, reached.size, nowMillis, rng) { newId() }
        }
        giftCheck = data.events to day
        countsChecked = data.dayCounts
    }

    fun claimOutbreak(outbreakId: String, speciesId: Int): List<Reward>? {
        val outbreak = data.outbreaks.firstOrNull { it.id == outbreakId } ?: return null
        val outcome = RewardEngine.claimMintOutbreak(data.player, outbreak, speciesId, newId(), nowMillis, rng) ?: return null
        update { d ->
            log(MINT_SOURCES.getValue(MintKind.REVIEW), outcome.rewards, d.copy(player = outcome.state, outbreaks = d.outbreaks.filterNot { it.id == outbreakId }), origin = Origin(Origin.How.LEDGER_EGG, Region.MINT))
        }
        return outcome.rewards
    }

    override fun baseFilled(recordId: String): List<Reward> {
        if (!data.onboarded || !earns(LifeModule.BASE)) return emptyList()
        val key = keptKey("base:fill:$recordId")
        var paid = emptyList<Reward>()
        update { d ->
            if (key in d.keptPaid) return@update d.also { paid = emptyList() }
            val outcome = RewardEngine.baseFill(d.player)
            paid = outcome.rewards
            log(BASE_LOG_PREFIX + "Quick fill", outcome.rewards, d.copy(player = outcome.state, keptPaid = (d.keptPaid + key).takeLast(KEPT_PAID_KEPT)))
        }
        return paid
    }

    override fun baseCooked(recipeId: String) {
        if (!data.onboarded || !earns(LifeModule.BASE)) return
        val key = keptKey("base:cook:$recipeId:$streakDay")
        if (key in data.keptPaid) return
        update { d -> LifeLedger.advance(d.copy(keptPaid = (d.keptPaid + key).takeLast(KEPT_PAID_KEPT)), PokemonMethod.POKEBLOCK, 1, nowMillis, rng) { newId() } }
    }

    fun rockDays(): Int = data.counters[Counters.ROCK_DAYS] ?: 0

    override fun baseRestocked() {
        if (!data.onboarded || !earns(LifeModule.BASE)) return
        val day = streakDay
        val today = day.toEpochDays().toInt()
        if (data.counters[Counters.ROCK_LAST_DAY] == today) return
        update { d ->
            val count = (d.counters[Counters.ROCK_DAYS] ?: 0) + 1
            val next = d.copy(counters = d.counters + (Counters.ROCK_DAYS to count % ROCK_DIG_DAYS) + (Counters.ROCK_LAST_DAY to today))
            if (count < ROCK_DIG_DAYS) return@update next
            val all = Items.fossils.keys.toList()
            val lacked = all.filter { d.player.inventory[it] == 0 && Items.fossils.getValue(it) !in d.player.caught }
            val fossil = lacked.ifEmpty { all }.random(rng)
            log(BASE_LOG_PREFIX + "Rock digging", listOf(Reward.ItemDrop(fossil, 1)), next.copy(player = next.player.copy(inventory = next.player.inventory.add(fossil, 1)), rockFind = RockFind(fossil, day)))
        }
    }

    override fun base(event: BaseEvent): List<Reward>? {
        if (!earns(LifeModule.BASE) || event.id in data.basePaid) return null
        val tally = Counters.base(event.kind)
        val day = streakDay
        val outcome = RewardEngine.base(data.player, event, rng)
        val life = LifeEvent(
            event.id, LifeModule.BASE, event.kind.name.lowercase(), LifeWeight.of(event.kind), event.nowMillis, event.ref,
            methodActions = 1, eggPoints = RewardEngine.HOME_EGG_POINTS.getValue(event.kind),
            method = PokemonMethod.ROTOM.takeIf { event.kind == BaseKind.MAINTENANCE },
        )
        return settleNow(life) { d ->
            settle(d, life, BASE_SOURCES.getValue(event.kind), outcome) {
                it.copy(
                    counters = tally.set(it.counters, day, tally.get(it.counters, day) + 1) +
                        (Counters.HOUSE_POINTS to (it.counters[Counters.HOUSE_POINTS] ?: 0) + if (event.kind == BaseKind.CHORE) House.CHORE_POINTS else House.UPKEEP_POINTS),
                    basePaid = (it.basePaid + event.id).takeLast(HOME_PAID_KEPT),
                )
            }
        }
    }

    override fun link(event: LinkEvent): List<Reward>? {
        if (!earns(LifeModule.LINK) || event.id in data.linkPaid) return null
        if (event.kind == LinkMoment.FOLLOW_UP && data.tasks.any { it.link?.kind == LinkKind.LINK_FOLLOW_UP && it.link?.ref == event.ref && (it.state != TaskState.DELETED || it.paid) }) return null
        val outcome = RewardEngine.link(data.player, event, rng)
        val life = LifeEvent(
            event.id, LifeModule.LINK, event.kind.name.lowercase(), LifeWeight.of(event.kind), event.nowMillis, event.ref,
            methodActions = if (event.kind == LinkMoment.FOLLOW_UP) 0 else 1, eggPoints = RewardEngine.LINK_EGG_POINTS.getValue(event.kind),
        )
        return settleNow(life) { d ->
            settle(d, life, LINK_SOURCES.getValue(event.kind), outcome) { it.copy(linkPaid = (it.linkPaid + event.id).takeLast(LINK_PAID_KEPT)) }
        }
    }

    override fun kept(event: KeptEvent): List<Reward>? {
        if (!data.onboarded) return null
        val module = LifeModule.of(event.module)
        if (module != null && !earns(module)) return null
        var paid: List<Reward>? = null
        // Read, pay and record in one update, so two calls for the same record cannot both pay.
        // The shared save keeps an opaque key, never the module's record id (13.1: no source record id leaves its module's store).
        val key = keptKey(event.id)
        update { d ->
            if (key in d.keptPaid) return@update d.also { paid = null }
            val outcome = RewardEngine.kept(d.player)
            paid = outcome.rewards
            var counted = d.copy(player = outcome.state, keptPaid = (d.keptPaid + key).takeLast(KEPT_PAID_KEPT))
            if (module != null) counted = LifeLedger.lived(counted, LifeEvent(key, module, "kept", LifeWeight.QUICK, event.nowMillis), zone)
            if (module == LifeModule.CARE && Counters.DREAM_DAY.get(counted.counters, streakDay) == 0) {
                counted = LifeLedger.advance(counted, PokemonMethod.DREAM_WORLD, 1, event.nowMillis, rng) { newId() }
                counted = counted.copy(counters = Counters.DREAM_DAY.set(counted.counters, streakDay, 1))
            }
            noted(d, log(KEPT_SOURCES.getValue(event.module), outcome.rewards, counted), key, event.module.name.lowercase(), key, "kept", event.nowMillis)
        }
        if (paid != null && module != null) meetMiniQuest(module, "kept")
        return paid
    }

    override fun wrote(nowMillis: Long) {
        val day = LifeLedger.gameDay(nowMillis, zone)
        if (!data.onboarded || !earns(LifeModule.PLAN) || day in data.noteDays) return
        update { LifeLedger.advance(it.copy(noteDays = it.noteDays + day), PokemonMethod.UNOWN, 1, nowMillis, rng) { newId() } }
    }

    override fun healFound(method: PokemonMethod) {
        if (!earns(LifeModule.HEAL)) return
        update { LifeLedger.advance(it, method, 1, nowMillis, rng) { newId() } }
    }

    override fun safari(event: SafariEvent): List<Reward>? {
        if (!earns(LifeModule.LINK) || event.id in data.linkPaid) return null
        val outcome = RewardEngine.safariVisit(data.player, event, newId(), rng) ?: return null
        update { d ->
            noted(d, log(SAFARI_SOURCE, outcome.rewards, d.copy(player = outcome.state, linkPaid = (d.linkPaid + event.id).takeLast(LINK_PAID_KEPT)), origin = Origin(Origin.How.SAFARI, Region.LINK)), event.id, event.module, event.ref, "safari", event.nowMillis)
        }
        return outcome.rewards
    }

    override fun growTeams(people: Set<String>, earns: Boolean, today: LocalDate, milestones: (String, LocalDate, LocalDate) -> List<LocalDate>) {
        val day = today.toEpochDays().toLong()
        var growth = data.teamGrowth
        var gains = emptyMap<String, Int>()
        for (person in people) {
            val partyId = PartyIds.person(person)
            val old = growth[person]
            if (data.player.partyOf(partyId).isEmpty()) continue
            if (old == null || !earns || !earns(LifeModule.LINK)) {
                if (old == null || day > old.day) growth = growth + (person to (old?.let { TeamRules.thisWeek(it.copy(day = day), day) } ?: TeamRules.start(day)))
                continue
            }
            val reached = milestones(person, LocalDate.fromEpochDays(old.day.toInt()), today).map { it.toEpochDays().toLong() }.toSet()
            val (next, points) = TeamRules.settle(old, day, reached)
            if (next != old) growth = growth + (person to next)
            if (points > 0) gains = gains + (partyId to points)
        }
        if (growth != data.teamGrowth) giveTeams(growth, gains)
    }

    override fun teamMemory(people: List<String>, today: LocalDate) {
        if (!earns(LifeModule.LINK)) return
        val day = today.toEpochDays().toLong()
        var growth = data.teamGrowth
        var gains = emptyMap<String, Int>()
        for (person in people) {
            val partyId = PartyIds.person(person)
            val old = growth[person] ?: continue
            if (data.player.partyOf(partyId).isEmpty()) continue
            val (next, points) = TeamRules.memory(old, day)
            growth = growth + (person to next)
            if (points > 0) gains = gains + (partyId to points)
        }
        if (growth != data.teamGrowth) giveTeams(growth, gains)
    }

    private fun giveTeams(growth: Map<String, TeamGrowth>, gains: Map<String, Int>) = update { d ->
        d.copy(
            teamGrowth = growth,
            player = d.player.copy(pokemon = d.player.pokemon.map { p -> p.partyId?.takeIf { p.inParty }?.let(gains::get)?.let { p.gainXp(it, partnerLevel(p, d)) } ?: p }),
        )
    }

    override fun joinTeam(personId: String, pokemonId: String, today: LocalDate): Boolean {
        val partyId = PartyIds.person(personId)
        val empty = data.player.partyOf(partyId).isEmpty()
        if (!setInParty(pokemonId, true, partyId)) return false
        if (empty || personId !in data.teamGrowth) {
            val day = today.toEpochDays().toLong()
            val next = data.teamGrowth[personId]?.let { TeamRules.thisWeek(it.copy(day = day), day) } ?: TeamRules.start(day)
            update { d -> d.copy(teamGrowth = d.teamGrowth + (personId to next)) }
        }
        return true
    }

    override fun dropTeams(people: Collection<String>) {
        val parties = people.map(PartyIds::person).toSet()
        val members = data.player.pokemon.filter { it.inParty && it.partyId in parties }.map { it.id }
        if (members.isEmpty() && people.none { it in data.teamGrowth }) return
        update { d -> members.fold(d) { acc, id -> Places.vacate(acc, id) }.copy(teamGrowth = d.teamGrowth - people.toSet()) }
    }

    override fun linkFill(personId: String): List<Reward> {
        if (!data.onboarded || !earns(LifeModule.LINK)) return emptyList()
        val key = keptKey("link:fill:$personId")
        var paid = emptyList<Reward>()
        update { d ->
            if (key in d.keptPaid) return@update d.also { paid = emptyList() }
            val outcome = RewardEngine.linkFill(d.player)
            paid = outcome.rewards
            log("Link: Quick fill", outcome.rewards, d.copy(player = outcome.state, keptPaid = (d.keptPaid + key).takeLast(KEPT_PAID_KEPT)))
        }
        return paid
    }

    override fun safariDay(eventId: String): SafariDay = SafariDay(eventId in data.linkPaid)

    fun linkEggMeter(): Int = data.counters[Counters.LINK_EGG_METER] ?: 0

    fun setLinkLead(id: String): Boolean {
        val p = pokemon(id)
        if (!p.inParty || p.partyId != PartyIds.LINK) return false
        update { d -> d.copy(player = d.player.copy(linkLeadId = id)) }
        return true
    }

    fun housePoints(): Int = data.counters[Counters.HOUSE_POINTS] ?: 0

    override fun seedHouse(points: Int) {
        if (points <= 0 || Counters.HOUSE_POINTS in data.counters) return
        update { d -> d.copy(counters = d.counters + (Counters.HOUSE_POINTS to points)) }
    }

    fun grantHouse(points: Int, houses: List<String>, standing: String?) {
        update { d -> d.copy(counters = d.counters + (Counters.HOUSE_POINTS to points), houses = houses, house = standing) }
    }

    fun chooseHouse(design: String): Boolean {
        val owned = House.choose(data.houses, housePoints(), design) ?: return false
        update { d -> d.copy(houses = owned, house = design) }
        return true
    }

    /** Berries gathered from the Berry plots (`MODULES/BASE.md` 9.6.4): into the Bag, and a berry the stack cannot hold pays 1 Poké, as the Mini-quest berries do. */
    override fun grantBerries(flavor: String, count: Int): Boolean {
        if (!data.onboarded || flavor !in app.pokeplan.base.Plots.FLAVORS || count <= 0) return false
        val berry = Items.berry(flavor)
        update { d ->
            val (bag, overflow) = d.player.inventory.addCapped(berry, count)
            log(BASE_PLOTS_SOURCE, listOf(Reward.ItemDrop(berry, count - overflow)), d.copy(player = d.player.copy(inventory = bag, coins = d.player.coins + overflow)), seen = true)
        }
        return true
    }

    fun homeEggMeter(): Int = data.counters[Counters.HOME_EGG_METER] ?: 0

    fun setBaseLead(id: String): Boolean {
        val p = pokemon(id)
        if (!p.inParty || p.partyId != PartyIds.BASE) return false
        update { d -> d.copy(player = d.player.copy(baseLeadId = id)) }
        return true
    }

    fun mintEggMeter(): Int = data.counters[Counters.MINT_EGG_METER] ?: 0

    fun setMintLead(id: String): Boolean {
        val p = pokemon(id)
        if (!p.inParty || p.partyId != PartyIds.MINT) return false
        update { d -> d.copy(player = d.player.copy(mintLeadId = id)) }
        return true
    }

    fun setHealLead(id: String): Boolean {
        val p = pokemon(id)
        if (!p.inParty || p.partyId != PartyIds.HEAL) return false
        update { d -> d.copy(player = d.player.copy(healLeadId = id)) }
        return true
    }

    fun martBuy(itemId: String, count: Int): Int {
        val each = Shop.price(itemId) ?: return 0
        val limit = if (Items.category(itemId) == ItemCategory.CANDY) Inventory.MAX_CANDIES else Inventory.MAX_STACK
        val room = limit - data.player.inventory[itemId]
        val n = minOf(count, data.player.coins / each, room)
        if (n <= 0) return 0
        update { d ->
            val player = d.player.copy(coins = d.player.coins - n * each, inventory = d.player.inventory.add(itemId, n))
            val reward = when (itemId) {
                Items.RARE_CANDY -> Reward.Candies(CandyType.RARE, n)
                Items.SUPER_CANDY -> Reward.Candies(CandyType.SUPER, n)
                else -> Reward.ItemDrop(itemId, n)
            }
            noted(d, log("Shop", listOf(reward), d.copy(player = player), seen = true), "app:shop:$nowMillis", "APP", "shop", "purchase", nowMillis)
        }
        return n
    }

    override fun visitorLuck(): Double =
        app.pokeplan.core.pokemon.CarePerks.total(data.player.careLead, data.player.partyOf(PartyIds.CARE), data.player.guardianOf(PartyIds.CARE), data.player.buddy)[app.pokeplan.core.pokemon.CareBucket.VISITOR_LUCK] ?: 0.0

    override fun berries(): Map<String, Int> =
        data.player.inventory.counts.filter { (id, n) -> n > 0 && Items.category(id) == ItemCategory.BERRY }

    override fun spendBerry(berry: String): Boolean {
        if (!data.onboarded || Items.category(berry) != ItemCategory.BERRY || !data.player.inventory.has(berry)) return false
        update { d -> d.copy(player = d.player.copy(inventory = d.player.inventory.remove(berry))) }
        return true
    }

    override fun befriendsLeft(): Int = if (!data.onboarded) 0 else Int.MAX_VALUE

    override fun befriend(event: BefriendEvent): List<Reward>? {
        if (!earns(LifeModule.CARE)) return null
        val outcome = RewardEngine.befriend(data.player, event, rng)
        update { d ->
            noted(d, log(CARE_FRIEND_SOURCE, outcome.rewards, d.copy(player = outcome.state),
                origin = Origin(Origin.How.BEFRIENDED, Region.CARE, visitor = visitorOrigin(event, outcome.rewards))), "care:befriend:${event.newPokemonId}", "CARE", event.visitorId.ifEmpty { event.newPokemonId }, "befriend", event.nowMillis)
        }
        return outcome.rewards
    }

    private fun visitorOrigin(event: BefriendEvent, rewards: List<Reward>): VisitorOrigin? {
        if (event.visitorId.isEmpty() || rewards.none { it is Reward.Hatched }) return null
        val name = Dex.species(event.speciesId).name
        return VisitorOrigin(event.speciesId, event.visitorId, today.toEpochDays(), emptyList(), "$name came to stay after a visit to Care.")
    }

    internal val linkOwners = mutableMapOf<LinkKind, LinkOwner>()

    fun reopen(id: String) {
        val task = data.tasks.firstOrNull { it.id == id } ?: return
        val link = task.link?.takeIf { task.ownedElsewhere }
        if (link != null) {
            if (task.state == TaskState.DONE || task.state == TaskState.WONT_DO) linkOwners[link.kind]?.undo(link)
            return
        }
        update { d -> d.copy(tasks = d.tasks.map { if (it.id == id) TaskRules.reopen(it) else it }) }
    }

    override fun followUpTask(followUpId: String): FollowUpTask? =
        linkedTask(LinkKind.LINK_FOLLOW_UP, followUpId)?.let { FollowUpTask(it.id, it.state == TaskState.DONE, it.completedAtMillis) }

    override fun planFollowUp(followUpId: String, title: String, planned: LocalDate?): FollowUpTask? =
        convertFollowUp(followUpId, title, planned)?.let { FollowUpTask(it.id, it.state == TaskState.DONE, it.completedAtMillis) }

    val activeLists: List<TaskList> get() = data.lists.filter { !it.archived }

    fun tick() {
        sync()
        // Most ticks have nothing to settle; checking the small lists first avoids building date/occurrence lists 2x a second.
        if (data.pending.isNotEmpty()) settlePending()
        advanceRepeats()
        if (data.events.any { it.companionId != null && !it.allDay }) settleEvents()
        settleGifts()
        tickFocus()
    }

    val weekStart: LocalDate
        get() = Periods.weekStartOf(today, firstDayOfWeek)

    fun miniQuests(): List<MiniQuest> {
        val hidden = ModulesInUse.hidden(data.settings.hiddenModules)
        return MiniQuests.withRecords(
            streakDay, rerolled = Counters.MINI_QUEST_REROLL.isSet(data.counters, streakDay), hidden = hidden,
            records = miniQuestPicks().filter { it.first !in hidden }.map { MiniQuests.recordQuest(it.first, it.second) },
        )
    }

    fun miniQuestPicks(): List<Pair<String, String>> {
        val prefix = "mq-pick-$streakDay-"
        return data.counters.entries.filter { it.key.startsWith(prefix) }.sortedBy { it.value }.map { it.key.removePrefix(prefix).substringBefore('=') to it.key.substringAfter('=') }
    }

    fun miniQuestDone(id: String): Boolean = Counters.MINI_QUEST.isSet(data.counters, streakDay, id)

    fun canRerollMiniQuests(): Boolean = !Counters.MINI_QUEST_REROLL.isSet(data.counters, streakDay) && miniQuests().let { quests -> quests.any { it.from == null } && quests.none { miniQuestDone(it.id) } }

    fun rerollMiniQuests() {
        if (!canRerollMiniQuests()) return
        update { d -> d.copy(counters = Counters.MINI_QUEST_REROLL.set(d.counters, streakDay, 1)) }
    }

    fun completeMiniQuest(id: String): Boolean {
        val quests = miniQuests()
        if (quests.none { it.id == id } || miniQuestDone(id)) return false
        val day = streakDay
        val berry = Items.randomBerry(rng)
        val allDone = quests.all { it.id == id || miniQuestDone(it.id) }
        val berries = 1 + if (allDone) MiniQuests.ALL_THREE_BONUS_BERRIES else 0
        val candies = MiniQuests.RARE_CANDIES + if (allDone) MiniQuests.ALL_THREE_BONUS_CANDIES else 0
        update { d ->
            val counters = Counters.MINI_QUEST.set(d.counters, day, 1, detail = id)
            val (withBerry, berryOverflow) = d.player.inventory.addCapped(berry, berries)
            val (bag, candyOverflow) = withBerry.addCapped(Items.RARE_CANDY, candies)
            noted(d, log(MINI_QUEST_SOURCE, listOf(Reward.ItemDrop(berry, berries), Reward.Candies(CandyType.RARE, candies)), d.copy(
                counters = counters, player = d.player.copy(inventory = bag, coins = d.player.coins + berryOverflow + candyOverflow),
            ), seen = true), "plan:quest:${day.toEpochDays()}:$id", "PLAN", id, "mini-quest", nowMillis)
        }
        return true
    }

    /** A record that is the very thing a mini-quest asks for ticks it: logged once, seen twice (audit L4). */
    private fun meetMiniQuest(module: LifeModule, kind: String) {
        if (!TrainerRank.isVisible(Feature.MINI_QUESTS, data.player.trainerPoints)) return
        miniQuests().filter { it.record?.let { r -> r.module == module.name && kind in r.kinds } == true }.forEach { completeMiniQuest(it.id) }
    }

    fun miniQuestRewards(): List<Reward> {
        val since = LocalDateTime(streakDay, kotlinx.datetime.LocalTime(Streaks.ROLLOVER_HOUR, 0)).toEpochMillis(zone)
        return data.rewardLog.filter { it.source == MINI_QUEST_SOURCE && it.atMillis >= since }.flatMap { it.rewards }
    }

    fun oldestOpenTask(): Task? = data.tasks.filter { it.isOpen && it.seriesId == null }.minByOrNull { it.createdAtMillis }

    private val lastActive: LocalDate? get() = data.activeDays.maxOrNull()

    fun welcomeBackDue(): Boolean {
        val last = lastActive ?: return false
        return Streaks.welcomeBack(last, streakDay) && !Counters.WELCOME.isSet(data.counters, last)
    }

    fun claimWelcomeBack(): List<Reward> {
        val last = lastActive?.takeIf { welcomeBackDue() } ?: return emptyList()
        val berry = Items.randomBerry(rng)
        val rewards = listOf(Reward.ItemDrop(Items.RARE_CANDY, WELCOME_BACK_RARE_CANDIES), Reward.ItemDrop(berry, WELCOME_BACK_BERRIES))
        update { d ->
            var bag = d.player.inventory
            var coins = d.player.coins
            listOf(Items.RARE_CANDY to WELCOME_BACK_RARE_CANDIES, berry to WELCOME_BACK_BERRIES).forEach { (item, n) ->
                bag.addCapped(item, n).let { (b, over) -> bag = b; coins += over }
            }
            val counters = Counters.WELCOME.set(d.counters, last, 1)
            noted(d, log("Welcome back", rewards, d.copy(counters = counters, player = d.player.copy(inventory = bag, coins = coins))), "plan:welcome:${last.toEpochDays()}", "PLAN", "absence:${last.toEpochDays()}", "welcome-back", nowMillis)
        }
        return rewards
    }

    fun toggleRestDay(date: LocalDate): Boolean {
        val days = data.restDays
        if (date in days) {
            update { it.copy(restDays = days - date) }
            return true
        }
        if (!Streaks.canAddRestDays(days, setOf(date))) return false
        update { it.copy(restDays = days + date) }
        return true
    }

    val activeQuests: List<Quest>
        get() = data.quests.filterValues { it.completedAtMillis == null }.keys.mapNotNull(Quests::get)

    val availableQuests: List<Quest>
        get() = Quests.all.filter { it.id !in data.quests && Quests.lockedReason(it, data) == null }

    fun questProgress(quest: Quest): List<Pair<Requirement, Int>> {
        val state = data.quests[quest.id] ?: return quest.requirements.map { it to 0 }
        return quest.requirements.map { it to Quests.current(it, state, data, zone) }
    }

    fun questReady(quest: Quest): Boolean {
        val state = data.quests[quest.id] ?: return false
        return state.completedAtMillis == null && Quests.isComplete(quest, state, data, zone)
    }

    fun acceptQuest(id: String): Boolean {
        val quest = Quests.get(id) ?: return false
        if (id in data.quests || Quests.lockedReason(quest, data) != null || activeQuests.size >= Quests.MAX_ACTIVE) return false
        update { it.copy(quests = it.quests + (id to QuestState(nowMillis, before = it.lifeDays[streakDay].orEmpty()))) }
        return true
    }

    fun claimQuest(id: String): OwnedPokemon? {
        val quest = Quests.get(id) ?: return null
        if (!questReady(quest)) return null
        val reward = grantPokemon(quest.speciesId, "Quest: ${quest.title}")
        update { d -> d.copy(quests = d.quests + (id to d.quests.getValue(id).copy(completedAtMillis = nowMillis))) }
        return reward
    }

    fun wheel(days: Int = 7): PlanInsights.Wheel =
        PlanInsights.balanceWheel(data.tasks, data.focusHistory, today.minus(DatePeriod(days = days - 1)), today, zone)

    fun trend(weeks: Int = 6): List<PlanInsights.WeekPoint> = PlanInsights.weeklyTrend(
        data.tasks, data.focusHistory, weeks, today, zone, firstDayOfWeek,
    )

    // --- streak -------------------------------------------------------------------------------------------------------

    // The answer only changes when the save does or the streak day rolls over, but Home and Me read it on every
    // recomposition (including the 2 Hz clock tick). AppData is immutable and replaced as a whole, so identity is enough.
    private var streakCache: Triple<AppData, LocalDate, Streaks.Result>? = null

    val streak: Streaks.Result
        get() {
            val d = data
            val day = streakDay
            streakCache?.let { (cachedData, cachedDay, result) -> if (cachedData === d && cachedDay == day) return result }
            return d.streakAt(now).also { streakCache = Triple(d, day, it) }
        }

    val firstDayOfWeek: DayOfWeek get() = data.settings.weekStart

    val perks: PerkBonuses get() = data.perks

    val perkSources: List<PerkSource> get() = data.player.let { Perks.sources(it.planLead, it.party, listOfNotNull(it.guardianOf(PartyIds.PLAN)), it.buddy) }

    private fun pokemon(id: String): OwnedPokemon = data.player.pokemon.first { it.id == id }

    private fun replace(p: OwnedPokemon) =
        update { d -> d.copy(player = d.player.copy(pokemon = d.player.pokemon.map { if (it.id == p.id) p else it })) }

    fun placeOf(id: String): Place = Places.of(data, id)

    internal fun moveTo(id: String, then: (AppData) -> AppData): Boolean {
        if (!Places.movable(data, id)) return false
        update { d -> then(Places.vacate(d, id)).let { r -> r.copy(player = Places.leads(r.player)) } }
        return true
    }

    fun setBuddy(id: String): Boolean = moveTo(id) { d -> d.copy(player = d.player.copy(buddyId = id)) }

    fun rename(id: String, nickname: String) = replace(pokemon(id).withNickname(nickname))

    fun setInParty(id: String, inParty: Boolean, partyId: String = PartyIds.PLAN): Boolean {
        val p = pokemon(id)
        val staying = inParty && p.inParty && p.partyId == partyId
        if (inParty && !staying && data.player.partyOf(partyId).size >= OwnedPokemon.PARTY_SIZE) return false
        val leavingPlan = p.inParty && p.partyId == PartyIds.PLAN && !(inParty && partyId == PartyIds.PLAN)
        if (leavingPlan && data.player.party.size <= 1) return false
        if (!inParty) return p.inParty && moveTo(id) { it }
        return moveTo(id) { d -> d.copy(player = d.player.copy(pokemon = d.player.pokemon.map { if (it.id == id) it.copy(inParty = true, partyId = partyId) else it })) }
    }

    fun sendToPc(id: String): Boolean = when (val place = Places.of(data, id)) {
        Place.Pc, Place.Buddy -> false
        is Place.Party -> setInParty(id, false)
        else -> moveTo(id) { it }
    }

    fun setPlanLead(id: String): Boolean {
        val p = pokemon(id)
        if (!p.inParty || p.partyId != PartyIds.PLAN) return false
        update { d -> d.copy(player = d.player.copy(planLeadId = id)) }
        return true
    }

    fun setCareLead(id: String): Boolean {
        val p = pokemon(id)
        if (!p.inParty || p.partyId != PartyIds.CARE) return false
        update { d -> d.copy(player = d.player.copy(careLeadId = id)) }
        return true
    }

    val guardianCandidates: List<OwnedPokemon> get() = data.player.pokemon.filter(Guardians::canBe)

    fun guardianOf(module: String): OwnedPokemon? = data.player.guardianOf(module)

    fun slotGuardian(id: String, module: String): Boolean {
        val p = pokemon(id)
        if (!Guardians.canBe(p) || module !in Guardians.MODULES) return false
        return moveTo(id) { d -> d.copy(player = d.player.copy(moduleGuardians = d.player.moduleGuardians - module + (module to id))) }
    }

    fun unslotGuardian(module: String) = update { d -> d.copy(player = d.player.copy(moduleGuardians = d.player.moduleGuardians - module)) }

    fun grantPokemon(speciesId: Int, source: String, how: Origin.How = Origin.How.QUEST, form: String? = null): OwnedPokemon {
        var granted: OwnedPokemon? = null
        update { d -> grantIn(d, speciesId, source, how, form).also { granted = it.second }.first }
        return granted!!
    }

    internal fun grantIn(d: AppData, speciesId: Int, source: String, how: Origin.How = Origin.How.QUEST, form: String? = null, shiny: Boolean? = null): Pair<AppData, OwnedPokemon> {
        val option = HatchOption(speciesId, form ?: Dex.defaultForm(speciesId).identifier)
        val p = Hatching.create(newId(), option, OwnedPokemon.PARTY_SIZE, nowMillis, 60, rng).let { it.copy(inParty = false, isShiny = shiny ?: it.isShiny) }
        val after = log(source, listOf(Reward.Hatched(p, fromTask = false)),
            d.copy(player = d.player.copy(pokemon = d.player.pokemon + p, caught = d.player.caught + p.speciesId)), origin = Origin(how))
        return after to p
    }

    /** The latest [feedRareCandy] as (Pokémon before, Pokémon after, candies used), so [undoFeed] can tell whether anything changed since. */
    private var lastFeed: Triple<OwnedPokemon, OwnedPokemon, Int>? = null

    /**
     * Takes back the latest [feedRareCandy] on [id]: the candies return to the bag and the Pokémon is put back as it was.
     * Refused (false) when that Pokémon changed in any other way since, the bag has no room, or it was already taken back.
     */
    fun undoFeed(id: String): Boolean {
        val (was, after, used) = lastFeed ?: return false
        if (was.id != id) return false
        var undone = false
        update { d ->
            if (d.player.pokemon.firstOrNull { it.id == id } != after || d.player.inventory.addCapped(Items.RARE_CANDY, used).second > 0) d
            else {
                undone = true
                d.copy(player = d.player.copy(inventory = d.player.inventory.add(Items.RARE_CANDY, used), pokemon = d.player.pokemon.map { if (it.id == id) was else it }))
            }
        }
        if (undone) lastFeed = null
        return undone
    }

    fun feedRareCandy(id: String, count: Int = 1): Int {
        val first = pokemon(id)
        var p = first
        val partnerLevel = partnerLevel(p)
        var used = 0
        while (used < count && p.canFeed && data.player.inventory.has(Items.RARE_CANDY, used + 1)) {
            p = p.feedRareCandy(partnerLevel)
            used++
        }
        if (used > 0) update { d ->
            val bag = d.player.inventory.remove(Items.RARE_CANDY, used)
            d.copy(player = d.player.copy(inventory = bag, pokemon = d.player.pokemon.map { if (it.id == id) p else it }))
        }
        if (used > 0) lastFeed = Triple(first, p, used)
        return used
    }

    fun evolutionOptions(id: String): List<EvolutionOption> {
        val p = pokemon(id)
        val mates = p.partyId?.let { party -> data.player.pokemon.filter { it.partyId == party && it.id != id } }.orEmpty()
        val ctx = EvolutionContext(now.hour, data.player.inventory.counts, data.completedTrials + data.world.evolutionTrials, mates)
        return EvolutionRules.options(p, ctx)
    }

    fun deviceTrialDone(id: String, option: EvolutionOption) {
        if (app.pokeplan.core.pokemon.EvolutionTrials.device(option.evolution) == null) return
        update { d -> d.copy(completedTrials = d.completedTrials + app.pokeplan.core.pokemon.EvolutionTrials.doneKey(option.evolution, id)) }
    }

    fun stepReading(id: String, option: EvolutionOption, counter: Long): Int {
        val walk = data.stepWalks[id]?.reading(counter) ?: StepWalk(counter)
        val key = app.pokeplan.core.pokemon.EvolutionTrials.doneKey(option.evolution, id)
        if (walk.walked >= app.pokeplan.core.pokemon.EvolutionTrials.STEPS) {
            update { d -> d.copy(stepWalks = d.stepWalks - id, completedTrials = d.completedTrials + key) }
        } else if (walk != data.stepWalks[id]) {
            update { d -> d.copy(stepWalks = d.stepWalks + (id to walk)) }
        }
        return walk.walked
    }

    fun evolve(id: String, option: EvolutionOption) {
        val result = EvolutionRules.evolve(pokemon(id), option)
        update { d ->
            var bag = d.player.inventory
            result.consumed.forEach { (item, n) -> bag = bag.remove(item, n) }
            d.copy(player = d.player.copy(
                inventory = bag, pokemon = d.player.pokemon.map { if (it.id == id) result.pokemon else it },
                caught = d.player.caught + result.pokemon.speciesId,
            ))
        }
    }

    fun transferBlock(id: String): TransferBlock? =
        pokemon(id).let { p ->
            Transfer.block(p, id == data.player.buddyId || id == data.player.planLead?.id || id == data.player.careLead?.id || id == data.player.healLead?.id || id == data.player.mintLead?.id || id == data.player.baseLead?.id || id == data.player.linkLead?.id, if (p.partyId == PartyIds.PLAN) data.player.party.size else OwnedPokemon.PARTY_SIZE)
        }

    fun sees(feature: Feature): Boolean =
        TrainerRank.isVisible(feature, data.player.trainerPoints) || (feature == Feature.GUARDIANS && guardianCandidates.isNotEmpty())

    fun newlyOpened(): List<Feature> = ((data.seenRank + 1)..data.player.rank).flatMap { Feature.at(it) }

    fun markRankSeen() = update { it.copy(seenRank = maxOf(it.seenRank, it.player.rank)) }

    fun markVersionSeen(version: String) = update { it.copy(lastSeenVersion = version) }

    fun markSeen(speciesIds: Collection<Int>) {
        if (data.seenSpecies.containsAll(speciesIds)) return
        update { it.copy(seenSpecies = it.seenSpecies + speciesIds) }
    }

    fun isFavorite(id: String): Boolean = id in data.favorites

    internal var worldSummary: ReportSummary? = null

    fun toggleFavorite(id: String) = update { d -> d.copy(favorites = if (id in d.favorites) d.favorites - id else d.favorites + id) }

    /** Whether [transfer] would send this Pokémon away now (not blocked, not starred, not out on an expedition). */
    fun canTransfer(id: String): Boolean = data.player.pokemon.any { it.id == id } && transferBlock(id) == null && id !in data.favorites && Places.movable(data, id)

    /** Transfers each in turn (each one checked against what the ones before it changed); how many went. */
    fun transferMany(ids: Collection<String>): Int {
        val before = data.player
        val sent = ids.distinct().count { canTransfer(it) && transfer(it) }
        if (sent > 1) update { d ->
            // One line in Recently for the batch, so thirty transfers leave a trace (each transfer pays as it goes).
            val candies = d.player.inventory[Items.RARE_CANDY] - before.inventory[Items.RARE_CANDY]
            val poke = d.player.coins - before.coins
            log(TRANSFER_SOURCE, listOfNotNull(Reward.ItemDrop(Items.RARE_CANDY, candies).takeIf { candies > 0 }, Reward.Poke(poke).takeIf { poke > 0 }), d, seen = true)
        }
        return sent
    }

    fun setPcHighlight(highlight: PcHighlight) = update { it.copy(settings = it.settings.copy(pcHighlight = highlight)) }

    fun transfer(id: String): Boolean {
        if (transferBlock(id) != null || id in data.favorites || !Places.movable(data, id)) return false
        val p = pokemon(id)
        val quote = Transfer.quote(p)
        update { before ->
            val d = Places.vacate(before, id)
            var (bag, overflow) = d.player.inventory.addCapped(Items.RARE_CANDY, quote.rareCandies)
            quote.returnedItem?.let { item -> bag.addCapped(item, 1).let { (b, over) -> bag = b; overflow += over } }
            d.copy(player = d.player.copy(
                pokemon = d.player.pokemon.filter { it.id != id }, inventory = bag, coins = d.player.coins + quote.coins + overflow,
            ), origins = d.origins - id)
        }
        return true
    }

    fun doneToday(): Int = data.tasks.count { it.state == TaskState.DONE && (it.completedAtMillis ?: 0L) >= startOfTodayMillis }

    fun buddyEvent(care: Boolean = false): BuddyEventNow? = eventWhere { !care || it.startsWith(CARE_LOG_PREFIX) }

    fun moduleEvent(prefix: String?): BuddyEventNow? = eventWhere { source ->
        if (prefix != null) source.startsWith(prefix)
        else MODULE_LOG_PREFIXES.none { source.startsWith(it) } && source != WORLD_SOURCE && source != MINI_QUEST_SOURCE && source != BASE_PLOTS_SOURCE
    }

    private fun eventWhere(counts: (String) -> Boolean): BuddyEventNow? {
        val recent = data.rewardLog.filter { nowMillis - it.atMillis < EVENT_MILLIS && counts(it.source) }
        val latest = recent.lastOrNull() ?: return null
        val hatches = recent.filter { it.source != WORLD_SOURCE }.flatMap { e -> e.rewards.filterIsInstance<Reward.Hatched>() }
        val event = when {
            hatches.any { it.pokemon.isShiny } -> BuddyEvent.SHINY
            hatches.isNotEmpty() -> BuddyEvent.HATCHED
            else -> BuddyEvent.DONE
        }
        return BuddyEventNow(event, latest.atMillis)
    }

    fun levelProgress(p: OwnedPokemon): Float {
        if (!p.canFeed) return 1f
        return ((p.candyProgress + p.xp.toFloat() / CandyRules.XP_PER_CANDY) / candiesNeeded(p)).coerceIn(0f, 1f)
    }

    fun candiesNeeded(p: OwnedPokemon): Int = CandyRules.candiesNeeded(p.level, partnerLevel(p))

    private fun partnerLevel(p: OwnedPokemon, d: AppData = data): Int =
        d.player.pokemon.filter { it.inParty && !PartyIds.isPerson(it.partyId) }.maxOfOrNull { it.level } ?: p.level

    fun pet(pokemonId: String? = null): Int {
        val buddy = (if (pokemonId == null) data.player.buddy else data.player.pokemon.firstOrNull { it.id == pokemonId }) ?: return 0
        completeMiniQuest(MiniQuests.PET_QUEST)
        if (buddy.friendship >= FriendshipRules.MAX) return 0
        val petted = buddy.gainFriendship(FriendshipRules.Source.PET)
        val gained = petted.friendship - buddy.friendship
        update { d ->
            d.copy(player = d.player.copy(pokemon = d.player.pokemon.map { if (it.id == buddy.id) petted else it }))
        }
        return gained
    }

    /** Whether [itemId] could be given to [pokemonId] to hold (the Bag having one is checked by [holdItem]). */
    fun canHold(pokemonId: String, itemId: String): Boolean {
        val p = data.player.pokemon.firstOrNull { it.id == pokemonId } ?: return false
        // The item it holds now goes back to the Bag, so a full stack of that item means no swap.
        return Items.holdable(itemId) && !Guardians.canBe(p) && p.heldItem != itemId && p.heldItem?.let { roomFor(it) } != false
    }

    fun holdItem(pokemonId: String, itemId: String): Boolean {
        val p = pokemon(pokemonId)
        if (!data.player.inventory.has(itemId) || !canHold(pokemonId, itemId)) return false
        if (p.heldItem?.let { roomFor(it) } == false) return false
        update { d ->
            var bag = d.player.inventory.remove(itemId)
            p.heldItem?.let { bag = bag.add(it) }
            d.copy(player = d.player.copy(inventory = bag, pokemon = d.player.pokemon.map { if (it.id == pokemonId) p.withHeldItem(itemId) else it }))
        }
        return true
    }

    fun setMoves(pokemonId: String, identifiers: List<String>): Boolean {
        val p = data.player.pokemon.firstOrNull { it.id == pokemonId } ?: return false
        if (!Moveset.canSet(p, identifiers)) return false
        worldSettle()
        update { d -> d.copy(player = d.player.copy(pokemon = d.player.pokemon.map { if (it.id == pokemonId) it.withMoves(identifiers) else it })) }
        return true
    }

    /** False when it holds nothing or the Bag has no room for its item. */
    fun takeItem(pokemonId: String): Boolean {
        val p = pokemon(pokemonId)
        val item = p.heldItem ?: return false
        if (!roomFor(item)) return false
        update { d ->
            d.copy(player = d.player.copy(
                inventory = d.player.inventory.add(item), pokemon = d.player.pokemon.map { if (it.id == pokemonId) p.withHeldItem(null) else it },
            ))
        }
        return true
    }

    /** Whether one more [itemId] fits its Bag stack: an item coming back from a Pokémon is never turned into Poké. */
    private fun roomFor(itemId: String): Boolean = data.player.inventory.addCapped(itemId, 1).second == 0

    fun canUse(itemId: String, p: OwnedPokemon): Boolean = ItemEffects.canUse(itemId, p)

    fun useItem(use: ItemUse, pokemonId: String): Boolean {
        if (!data.player.inventory.has(use.itemId)) return false
        val before = data.player.pokemon.firstOrNull { it.id == pokemonId } ?: return false
        val changed = ItemEffects.apply(before, use) ?: return false
        update { d ->
            d.copy(player = d.player.copy(
                inventory = d.player.inventory.remove(use.itemId), pokemon = d.player.pokemon.map { if (it.id == pokemonId) changed else it },
            ))
        }
        lastItemUse = Triple(use.itemId, before, changed)
        return true
    }

    fun useItem(itemId: String, pokemonId: String): Boolean = useItem(ItemUse.Plain(itemId), pokemonId)

    /** The latest [useItem] as (item, Pokémon before, Pokémon after), so [undoItemUse] can tell whether anything changed since. */
    private var lastItemUse: Triple<String, OwnedPokemon, OwnedPokemon>? = null

    /**
     * Takes back the latest [useItem]: the item returns to the bag and the Pokémon is put back as it was before.
     * Refused (false) when that Pokémon changed in any other way since, or the use was already taken back, so nothing is lost or doubled.
     */
    fun undoItemUse(itemId: String, before: OwnedPokemon): Boolean {
        val (item, was, after) = lastItemUse ?: return false
        if (item != itemId || was != before) return false
        var undone = false
        update { d ->
            if (d.player.pokemon.firstOrNull { it.id == before.id } != after || d.player.inventory.addCapped(itemId, 1).second > 0) d
            else {
                undone = true
                d.copy(player = d.player.copy(
                    inventory = d.player.inventory.add(itemId), pokemon = d.player.pokemon.map { if (it.id == before.id) before else it },
                ))
            }
        }
        if (undone) lastItemUse = null
        return undone
    }

    fun townFinds(): List<TownFinds.Find?> {
        val taken = Counters.TOWN_FINDS.get(data.counters, streakDay)
        return TownFinds.forDay(epochDay).mapIndexed { i, f -> f?.takeIf { taken and (1 shl i) == 0 } }
    }

    fun collectTownFind(index: Int): Reward? {
        val find = townFinds().getOrNull(index) ?: return null
        val reward = if (find.isPoke) Reward.Poke(find.amount) else Reward.ItemDrop(find.itemId, find.amount)
        update { d ->
            val taken = Counters.TOWN_FINDS.get(d.counters, streakDay)
            val counters = Counters.TOWN_FINDS.set(d.counters, streakDay, taken or (1 shl index))
            val player = if (find.isPoke) d.player.copy(coins = d.player.coins + find.amount) else {
                val (bag, over) = d.player.inventory.addCapped(find.itemId, find.amount)
                d.player.copy(inventory = bag, coins = d.player.coins + over)
            }
            noted(d, log("Town floor", listOf(reward), d.copy(counters = counters, player = player)), "town:find:$epochDay:$index", "WORLD", "town:$epochDay", "town-find", nowMillis)
        }
        return reward
    }

    fun grant(itemId: String, amount: Int) = update { d ->
        val (bag, overflow) = d.player.inventory.addCapped(itemId, amount)
        d.copy(player = d.player.copy(inventory = bag, coins = d.player.coins + overflow))
    }

    fun todayTasks(): List<Task> = TaskViews.today(data.tasks.filter { it.state != TaskState.DELETED }, now)

    fun openTodayTasks(): List<Task> {
        val pending = data.pending.map { it.original.id }.toSet()
        return todayTasks().filter { it.id !in pending }
    }

    fun buddyBerry(): String? = berries().keys.minOrNull()

    companion object {
        const val ROLES_VERSION = 1

        const val MAX_TEMPLATE_ITEMS = 60

        const val WORLD_SOURCE = "World"
        const val TRANSFER_SOURCE = "Transferred from the PC"
        const val MEW_GIFT = "gift-mew"

        const val MAX_PICKER_OPTIONS = 30

        const val WELCOME_BACK_RARE_CANDIES = 5
        const val WELCOME_BACK_BERRIES = 2

        const val MAX_SUBTASKS = 5

        const val EVENT_MILLIS = 5 * 60_000L

        const val GIFTS_KEPT = 500

        const val MINI_QUEST_SOURCE = "Mini-quest"

        const val LOG_SIZE = RewardLog.LOG_SIZE

        const val CARE_LOG_PREFIX = "Care: "

        const val CARE_FRIEND_SOURCE = CARE_LOG_PREFIX + "made a friend"

        const val HEAL_LOG_PREFIX = "Heal: "
        private val MODULE_LOG_PREFIXES by lazy { listOf(CARE_LOG_PREFIX, HEAL_LOG_PREFIX, MINT_LOG_PREFIX, BASE_LOG_PREFIX, OLD_BASE_LOG_PREFIX, LINK_LOG_PREFIX) }
        private val HEAL_SOURCES = mapOf(HealKind.ACTIVITY to "Field Research", HealKind.PARTICIPATION to "Field Research", HealKind.STEPS to "Field Research: steps", HealKind.IMPORT to "Field Research: records read").mapValues { HEAL_LOG_PREFIX + it.value }

        const val MINT_LOG_PREFIX = "Mint: "
        private val MINT_SOURCES = mapOf(MintKind.RECONCILED to "Ledger Research", MintKind.REVIEW to "Ledger Research", MintKind.LOGGED to "Ledger Research: records").mapValues { MINT_LOG_PREFIX + it.value }

        const val BASE_LOG_PREFIX = "Base: "

        const val BASE_PLOTS_SOURCE = "Berry plots"

        const val OLD_BASE_LOG_PREFIX = "Home: "
        const val ROCK_DIG_DAYS = 4
        private val BASE_SOURCES = mapOf(BaseKind.CHORE to "Habitat Discovery", BaseKind.MAINTENANCE to "Habitat Discovery").mapValues { BASE_LOG_PREFIX + it.value }

        const val LINK_LOG_PREFIX = "Link: "

        const val SAFARI_SOURCE = LINK_LOG_PREFIX + "Friend Safari"
        private val LINK_SOURCES = mapOf(
            LinkMoment.FOLLOW_UP to "Delibird mail", LinkMoment.MEMORY to "Memories", LinkMoment.MEMORY_RICH to "Memories", LinkMoment.MEMORY_VIVID to "Memories",
        ).mapValues { LINK_LOG_PREFIX + it.value }

        const val LINK_PAID_KEPT = 1000

        /** An opaque 128-bit key for a kept record's event id (two FNV-1a 64 passes with different offsets): not a secret, just not the id. */
        internal fun keptKey(id: String): String {
            fun fnv(seed: ULong): ULong { var h = seed; for (b in id.encodeToByteArray()) { h = h xor (b.toULong() and 0xffuL); h *= 0x100000001b3uL }; return h }
            return "kept:" + fnv(0xcbf29ce484222325uL).toString(16).padStart(16, '0') + fnv(0x84222325cbf29ce4uL).toString(16).padStart(16, '0')
        }

        /** Record ids are random and paid only when the record is made, so this list only stops a repeat call; kept long anyway. */
        const val KEPT_PAID_KEPT = 5000

        private val KEPT_SOURCES = mapOf(
            KeptModule.CARE to "Care: a record kept", KeptModule.HEAL to "Heal: a record kept", KeptModule.MINT to "Mint: a record kept",
            KeptModule.BASE to "Base: a record kept", KeptModule.LINK to "Link: a record kept", KeptModule.GEAR to "Gear: a tool used",
            KeptModule.PLAN to "Plan: notes and quizzes",
        )

        const val HOME_PAID_KEPT = 1000

        const val LEDGER_NOTES_KEPT = RewardLog.LEDGER_NOTES_KEPT

        const val MINT_PAID_KEPT = 1000
        const val TRADE_PAID_KEPT = 5000

        const val HEAL_PAID_KEPT = 1000

        private val CARE_SOURCES = mapOf(
            CareKind.ROUTINE to "a routine", CareKind.CALM_BREAK to "a calm break", CareKind.WEEKLY_RHYTHM to "kept a rhythm", CareKind.SKILL to "a skill practised", CareKind.PLAY to "time together",
        ).mapValues { CARE_LOG_PREFIX + it.value }

        internal val DEVICE_ONLY = setOf("shownCalendars", "pickerOptions", "gearRates", "gear")

        private val EXPORT_LEFT_OUT = DEVICE_ONLY - setOf("pickerOptions", "gear")

        fun normalizeDocument(text: String, nowMillis: Long): String {
            val storage = MemoryStorage(text)
            val store = GameStore(storage, { nowMillis })
            check(storage.keptAside == null) { "the save cannot be read" }
            return json.encodeToString(AppData.serializer(), store.data)
        }

        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true; classDiscriminator = "kind" }

        val starterGroups: List<Pair<String, List<Int>>> = listOf(
            "Kanto" to listOf(1, 4, 7), "Johto" to listOf(152, 155, 158), "Hoenn" to listOf(252, 255, 258),
            "Sinnoh" to listOf(387, 390, 393), "Unova" to listOf(495, 498, 501), "Kalos" to listOf(650, 653, 656),
            "Alola" to listOf(722, 725, 728), "Galar" to listOf(810, 813, 816), "Paldea" to listOf(906, 909, 912),
            "Partners" to listOf(25, 133),
        )

        val starters: List<Int> = starterGroups.flatMap { it.second }
    }
}

sealed interface GearHelper {
    data class Owned(val pokemon: OwnedPokemon) : GearHelper
    data object None : GearHelper
}
