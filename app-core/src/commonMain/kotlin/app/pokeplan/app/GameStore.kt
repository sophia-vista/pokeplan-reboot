package app.pokeplan.app

import kotlinx.datetime.Instant
import app.pokeplan.app.world.FindColours
import app.pokeplan.app.world.safariSettleAway
import app.pokeplan.plan.Countdown
import app.pokeplan.kit.Periods
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.ItemCategory
import app.pokeplan.core.pokemon.Items
import app.pokeplan.world.ReportSummary
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.PerkBonuses
import app.pokeplan.core.reward.KeptEvent
import app.pokeplan.core.reward.KeptModule
import app.pokeplan.core.reward.BefriendEvent
import app.pokeplan.core.reward.CareEvent
import app.pokeplan.core.reward.CareKind
import app.pokeplan.core.reward.HealEvent
import app.pokeplan.core.reward.HealKind
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.BaseKind
import app.pokeplan.core.reward.LinkEvent
import app.pokeplan.core.reward.SafariEvent
import app.pokeplan.core.reward.LinkMoment
import app.pokeplan.core.reward.MintEvent
import app.pokeplan.core.reward.MintKind
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.core.reward.Feature
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.plan.LinkKind
import app.pokeplan.plan.FailReason
import app.pokeplan.plan.PlanEvent
import app.pokeplan.plan.Rank
import app.pokeplan.plan.Streaks
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskState
import app.pokeplan.plan.toEpochMillis
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlin.random.Random
import app.pokeplan.app.life.LifeLedger
import app.pokeplan.app.plan.LinkOwner
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.storage.SavedDocument
import app.pokeplan.app.storage.Storage
import app.pokeplan.kit.newId
import app.pokeplan.app.plan.advanceRepeats
import app.pokeplan.app.plan.convertFollowUp
import app.pokeplan.app.plan.linkedTask
import app.pokeplan.app.plan.settleEvents
import app.pokeplan.app.plan.settlePending
import app.pokeplan.app.plan.tickFocus
import app.pokeplan.core.reward.linkFill
import app.pokeplan.core.reward.befriend
import app.pokeplan.core.reward.care
import app.pokeplan.core.reward.heal
import app.pokeplan.core.reward.mint
import app.pokeplan.core.reward.base
import app.pokeplan.core.reward.kept
import app.pokeplan.core.reward.link
import app.pokeplan.app.plan.settleGifts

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
        if (!after.player.metSeeded) after = after.copy(player = after.player.seedMet())
        after = FindColours.stamp(before, after)
        val shinyNow = FormDex.ownedSets(after.player.pokemon).shinySpecies
        if (!after.shinySpecies.containsAll(shinyNow)) after = after.copy(shinySpecies = after.shinySpecies + shinyNow)
        FormDex.record(after)
    }

    internal fun <T> commit(change: (AppData) -> Pair<AppData, T>): T {
        val out = ArrayList<T>(1)
        update { d -> change(d).also { out.add(it.second) }.first }
        return out.single()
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

    fun start(trainerName: String, starterSpeciesId: Int) {
        if (data.onboarded) return
        val option = HatchOption(starterSpeciesId, Dex.defaultForm(starterSpeciesId).identifier)
        val starter = Hatching.create(newId(), option, 0, nowMillis, 25, rng).copy(isShiny = false, inParty = false)
        val first = Task(
            id = newId(), title = "Finish your first task", rank = Rank.E, planned = today, tutorial = true, createdAtMillis = nowMillis,
        )
        update {
            it.copy(
                trainerName = trainerName.trim().ifEmpty { "Trainer" }, onboarded = true, transfers = TransferTally(since = today),
                player = it.player.copy(pokemon = listOf(starter), buddyId = starter.id, rolesVersion = ROLES_VERSION, caught = setOf(starter.speciesId)).counted(starter),
                placesVersion = Places.VERSION, tasks = listOf(first), origins = mapOf(starter.id to Origin(Origin.How.STARTER)),
                world = if (it.world.clears.isEmpty() && it.world.teams.isEmpty()) it.world.copy(regions = app.pokeplan.world.WorldRegions.starting) else it.world,
            )
        }
    }

    fun rename(trainerName: String) = update { it.copy(trainerName = trainerName.trim().ifEmpty { it.trainerName }) }

    fun changeSettings(change: (Settings) -> Settings) = update { it.copy(settings = change(it.settings).clamped()) }

    val streakDay: LocalDate get() = Streaks.streakDay(now)

    /** Whether [module] gives Pokémon rewards now. PLAN and CARE keep their switch here; the other stores check their own before they ask. */
    fun earns(module: LifeModule): Boolean = data.onboarded && module.id !in data.settings.rewardsOff

    fun setRewards(module: LifeModule, on: Boolean) = changeSettings { it.copy(rewardsOff = if (on) it.rewardsOff - module.id else it.rewardsOff + module.id) }

    override fun care(event: CareEvent): List<Reward>? = payCare(event)

    override fun heal(event: HealEvent): List<Reward>? = payHeal(event)

    override fun healGoalReached(kind: String) = openHealOutbreak(kind)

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

    override fun mintAll(events: List<MintEvent>): List<Reward>? = payMintAll(events)

    // The two lists compared by identity: the save replaces them whole, and tick runs twice a second.
    internal var giftCheck: Pair<List<PlanEvent>, LocalDate>? = null

    internal var countsChecked: List<Countdown>? = null

    internal var marksChecked: Pair<Set<LocalDate>, Set<Int>>? = null

    override fun baseFilled(recordId: String): List<Reward> = fillBase(recordId)

    override fun baseCooked(recipeId: String) = cookBase(recipeId)

    override fun baseRestocked() = restockBase()

    override fun base(event: BaseEvent): List<Reward>? = payBase(event)

    override fun link(event: LinkEvent): List<Reward>? = payLink(event)

    override fun kept(event: KeptEvent): List<Reward>? = payKept(event)

    override fun wrote(nowMillis: Long) = noteWritten(nowMillis)

    override fun healFound(method: PokemonMethod) = foundForHeal(method)

    override fun safari(event: SafariEvent): List<Reward>? = paySafari(event)

    override fun growTeams(people: Set<String>, earns: Boolean, today: LocalDate, milestones: (String, LocalDate, LocalDate) -> List<LocalDate>) = growPeopleTeams(people, earns, today, milestones)

    override fun teamMemory(people: List<String>, today: LocalDate) = rememberWithTeams(people, today)

    override fun joinTeam(personId: String, pokemonId: String, today: LocalDate): Boolean = joinPersonTeam(personId, pokemonId, today)

    override fun dropTeams(people: Collection<String>) = dropPeopleTeams(people)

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

    override fun seedHouse(points: Int) = firstHouse(points)

    /** Berries gathered from the Berry plots (`MODULES/BASE.md` 9.6.4): into the Bag, and a berry the stack cannot hold pays 1 Poké, as the Mini-quest berries do. */
    override fun grantBerries(flavor: String, count: Int): Boolean = plotBerries(flavor, count)

    override fun visitorLuck(): Double =
        app.pokeplan.core.pokemon.CarePerks.total(data.player.careLead, data.player.partyOf(PartyIds.CARE), data.player.guardianOf(PartyIds.CARE), data.player.buddy)[app.pokeplan.core.pokemon.CareBucket.VISITOR_LUCK] ?: 0.0

    override fun berries(): Map<String, Int> =
        data.player.inventory.counts.filter { (id, n) -> n > 0 && Items.category(id) == ItemCategory.BERRY }

    override fun spendBerry(berry: String): Boolean {
        if (!data.onboarded || Items.category(berry) != ItemCategory.BERRY || !data.player.inventory.has(berry)) return false
        return commit { d ->
            if (!d.player.inventory.has(berry)) d to false
            else d.copy(player = d.player.copy(inventory = d.player.inventory.remove(berry))) to true
        }
    }

    override fun befriendsLeft(): Int = if (!data.onboarded) 0 else Int.MAX_VALUE

    override fun befriend(event: BefriendEvent): List<Reward>? = payBefriend(event)

    internal val linkOwners = mutableMapOf<LinkKind, LinkOwner>()

    override fun followUpTask(followUpId: String): FollowUpTask? =
        linkedTask(LinkKind.LINK_FOLLOW_UP, followUpId)?.let { FollowUpTask(it.id, it.state == TaskState.DONE, it.completedAtMillis) }

    override fun planFollowUp(followUpId: String, title: String, planned: LocalDate?): FollowUpTask? =
        convertFollowUp(followUpId, title, planned)?.let { FollowUpTask(it.id, it.state == TaskState.DONE, it.completedAtMillis) }

    fun tick() {
        sync()
        // Most ticks have nothing to settle; checking the small lists first avoids building date/occurrence lists 2x a second.
        if (data.pending.isNotEmpty()) settlePending()
        advanceRepeats()
        if (data.events.any { it.companionId != null && !it.allDay }) settleEvents()
        settleGifts()
        settleMarks()
        tickFocus()
        val safari = data.world.safariLive
        val now = nowMillis
        if (data.world.safariFamilies != null && (safari == null || safari.settledAt == 0L || now - safari.settledAt >= 60_000L)) safariSettleAway()
    }

    val weekStart: LocalDate
        get() = Periods.weekStartOf(today, firstDayOfWeek)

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

    internal var lastFeed: Feed? = null

    fun sees(feature: Feature): Boolean =
        TrainerRank.isVisible(feature, data.player.trainerPoints) || (feature == Feature.GUARDIANS && guardianCandidates.isNotEmpty())

    fun newlyOpened(): List<Feature> = ((data.seenRank + 1)..data.player.rank).flatMap { Feature.at(it) }

    fun markRankSeen() = update { it.copy(seenRank = maxOf(it.seenRank, it.player.rank)) }

    fun markVersionSeen(version: String) = update { it.copy(lastSeenVersion = version) }

    fun markSeen(speciesIds: Collection<Int>) {
        if (data.seenSpecies.containsAll(speciesIds)) return
        update { it.copy(seenSpecies = it.seenSpecies + speciesIds) }
    }

    internal var worldSummary: ReportSummary? = null

    /** The latest [useItem] as (item, Pokémon before, Pokémon after), so [undoItemUse] can tell whether anything changed since. */
    internal var lastItemUse: Triple<String, OwnedPokemon, OwnedPokemon>? = null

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
        internal val MODULE_LOG_PREFIXES by lazy { listOf(CARE_LOG_PREFIX, HEAL_LOG_PREFIX, MINT_LOG_PREFIX, BASE_LOG_PREFIX, OLD_BASE_LOG_PREFIX, LINK_LOG_PREFIX) }
        internal val HEAL_SOURCES = mapOf(HealKind.ACTIVITY to "Field Research", HealKind.PARTICIPATION to "Field Research", HealKind.STEPS to "Field Research: steps", HealKind.IMPORT to "Field Research: records read").mapValues { HEAL_LOG_PREFIX + it.value }

        const val MINT_LOG_PREFIX = "Mint: "
        internal val MINT_SOURCES = mapOf(MintKind.RECONCILED to "Ledger Research", MintKind.REVIEW to "Ledger Research", MintKind.LOGGED to "Ledger Research: records", MintKind.TARGET to "a target reached").mapValues { MINT_LOG_PREFIX + it.value }

        const val BASE_LOG_PREFIX = "Base: "

        const val BASE_PLOTS_SOURCE = "Berry plots"

        const val OLD_BASE_LOG_PREFIX = "Home: "
        const val ROCK_DIG_DAYS = 4
        internal val BASE_SOURCES = mapOf(BaseKind.CHORE to "Habitat Discovery", BaseKind.MAINTENANCE to "Habitat Discovery").mapValues { BASE_LOG_PREFIX + it.value }

        const val LINK_LOG_PREFIX = "Link: "

        const val SAFARI_SOURCE = LINK_LOG_PREFIX + "Friend Safari"
        internal val LINK_SOURCES = mapOf(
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

        internal val KEPT_SOURCES = mapOf(
            KeptModule.CARE to "Care: a record kept", KeptModule.HEAL to "Heal: a record kept", KeptModule.MINT to "Mint: a record kept",
            KeptModule.BASE to "Base: a record kept", KeptModule.LINK to "Link: a record kept", KeptModule.GEAR to "Gear: a tool used",
            KeptModule.PLAN to "Plan: notes and quizzes",
        )

        const val HOME_PAID_KEPT = 1000

        const val LEDGER_NOTES_KEPT = RewardLog.LEDGER_NOTES_KEPT

        const val MINT_PAID_KEPT = 1000
        internal const val MINT_TARGET_ID = "mint:target:"
        internal const val WHENEVER_ID = ":whenever"
        const val TRADE_PAID_KEPT = 5000

        const val HEAL_PAID_KEPT = 1000

        internal val CARE_SOURCES = mapOf(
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
