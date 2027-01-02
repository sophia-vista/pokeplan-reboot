package app.pokeplan.app.world

import app.pokeplan.core.dex.SpeciesInfo
import app.pokeplan.world.Avenue
import app.pokeplan.world.BattleShop
import app.pokeplan.world.KecleonShop
import app.pokeplan.world.ShopOffer
import app.pokeplan.world.ShopPrize
import app.pokeplan.world.award
import app.pokeplan.world.AvenueAway
import app.pokeplan.world.AvenueDay
import app.pokeplan.world.AvenueState
import app.pokeplan.world.Maison
import app.pokeplan.world.MaisonChallenge
import app.pokeplan.world.MaisonState
import app.pokeplan.world.DiveState
import app.pokeplan.world.DiveRun
import app.pokeplan.world.DiveProgress
import app.pokeplan.world.DeepDive
import app.pokeplan.world.DeepSeam
import app.pokeplan.world.DigProgress
import app.pokeplan.world.DigSort
import app.pokeplan.world.DigState
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariDay
import app.pokeplan.world.SafariFamilies
import app.pokeplan.world.SafariBooks
import app.pokeplan.world.SafariLive
import app.pokeplan.world.SafariIdle
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariReport
import app.pokeplan.world.Underground
import app.pokeplan.world.settle
import app.pokeplan.world.RescueState
import app.pokeplan.world.Picnic
import app.pokeplan.core.pokemon.ApricornBall
import app.pokeplan.world.TeamPreset
import app.pokeplan.app.special.SpecialFinds
import app.pokeplan.app.special.meetSpecial
import app.pokeplan.core.special.SpecialMeetings
import app.pokeplan.core.special.SpecialWay
import app.pokeplan.core.special.SpecialWays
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
import app.pokeplan.world.GameCorner
import app.pokeplan.world.Pursuit
import app.pokeplan.world.Pursuits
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
import app.pokeplan.app.AppData
import app.pokeplan.app.GAME_SHINY_ODDS
import app.pokeplan.app.GameStore
import app.pokeplan.app.LedgerNote
import app.pokeplan.app.Origin
import app.pokeplan.app.Place
import app.pokeplan.app.Places
import app.pokeplan.app.RewardEntry
import app.pokeplan.app.World
import app.pokeplan.app.caughtSpecies
import app.pokeplan.app.gameGrant
import app.pokeplan.app.grantIn
import app.pokeplan.app.noted

fun GameStore.worldReport(): ReportSummary? = worldSummary?.takeIf { !it.isEmpty }

fun GameStore.worldReportDismiss() { worldSummary = null }

fun GameStore.worldSettle(): WorldReport? {
    val report = worldSettleTrips()
    val legends = data.player.pokemon.filter { it.species.isLegend }.map { it.id }.toSet()
    val benched = data.world.benched(legends)
    if (benched !== data.world) update { it.copy(world = benched, player = Places.leads(it.player)) }
    return report
}

private fun GameStore.worldSettleTrips(): WorldReport? {
    worldClaimRaid()
    worldClaimLair()
    val kept = data.world.pruned(data.player.pokemon.map { it.id }.toSet())
    if (kept !== data.world) update { it.copy(world = kept) }
    if (data.world.digProgress.finds.isNotEmpty() && bagFinds(data) != data) update { bagFinds(it) }
    val before = data.world
    val report = WorldSim.settle(before, data.player.pokemon, nowMillis, data.caughtSpecies)
    val worked = !report.isEmpty || report.memberFloors.isNotEmpty() || report.data.gatherXp != before.gatherXp || report.data.battleXp != before.battleXp ||
        report.data.items != before.items || report.data.pokeEarned != before.pokeEarned
    if (!worked) {
        if (report.data.teams != before.teams || report.data.rewoundFrom != before.rewoundFrom) update { it.copy(world = report.data) }
        worldGuardian()
        worldLegends()
        worldPlaces()
        return null
    }
    val id = "world:expedition:" + before.teams.mapNotNull { b ->
        val from = b.expedition ?: return@mapNotNull null
        val to = report.data.team(b.id)?.expedition
        if (to != null && to.floorsClimbed == from.floorsClimbed) null else "${b.id}.${from.startedAt}.${from.floorsClimbed}-${to?.floorsClimbed}"
    }.joinToString("+")
    worldPay("World: exploring", id, "expedition", "expedition") { d ->
        val partner = d.player.pokemon.filter { it.inParty && !app.pokeplan.core.pokemon.PartyIds.isPerson(it.partyId) }.maxOfOrNull { it.level }
        var world = report.data
        val pokemon = d.player.pokemon.map { p ->
            val floors = report.memberFloors[p.id] ?: return@map p
            val taught = (report.training[p.id] ?: floors) * CandyRules.XP_PER_FLOOR
            val meal = if (floors == 0) 0 else taught * (report.mealFloors[p.id] ?: 0) * app.pokeplan.world.Cooking.XP_BONUS_PERCENT / (100 * floors)
            val (next, trained) = app.pokeplan.world.Growth.climbed(world, p, floors)
            world = next
            trained.gainXp(taught + meal, partner ?: p.level)
        }
        d.copy(world = world, player = d.player.copy(pokemon = pokemon))
    }
    worldSummary = (worldSummary ?: ReportSummary()) + ReportSummary.of(report, report.data.xp - before.xp, CandyRules.XP_PER_FLOOR)
    worldGuardian()
    worldLegends()
    worldPlaces()
    return report
}

fun GameStore.diveSave(state: DiveState): DiveState = commit { d ->
    val before = d.world.diveProgress
    val run = d.world.dive?.takeIf { it.settled && it.seed == state.seed } ?: state
    val (progress, settled) = DeepDive.settle(before, run)
    var after = d
    for (place in run.bosses - before.cleared) {
        val recruit = DiveRun.places[place].recruit
        if (recruit <= 0) continue
        after = gameGrant(after, recruit, "deep-dive", Origin.How.DEEP_DIVE)
        val (bag, overflow) = after.player.inventory.addCapped(Items.berry(DIVE_BERRY), DIVE_BERRIES)
        after = after.copy(player = after.player.copy(inventory = bag, coins = after.player.coins + overflow))
    }
    val grown = progress.copy(cleared = progress.cleared + run.bosses, deepest = maxOf(progress.deepest, run.floor), lastStart = DiveRun.place(run.seed, 1, run.after))
    after.copy(world = after.world.copy(dive = settled, diveProgress = grown)) to settled
}

fun GameStore.diveCamp(change: (DiveProgress) -> DiveProgress) {
    update { d -> d.copy(world = d.world.copy(diveProgress = change(d.world.diveProgress))) }
}

fun GameStore.digSave(state: DigState): DigState = commit { d ->
    val ready = bagFinds(d)
    val current = ready.world.dig
    if (current != null && current.seed != state.seed && state.haul.isNotEmpty()) return@commit ready to current
    val stored = current?.takeIf { it.seed == state.seed }
    if (stored != null && state.haul.size < stored.paid) return@commit ready to stored
    val owed = if (stored == null) state else state.copy(paid = maxOf(state.paid, stored.paid), bonusPaid = maxOf(state.bonusPaid, stored.bonusPaid))
    val (progress, paid) = Underground.collect(ready.world.digProgress, owed)
    val kept = bagFinds(ready.copy(world = ready.world.copy(dig = paid, digProgress = progress)), ready.world.digProgress)
    if (!DeepSeam.wakes(kept.world.digProgress, paid)) return@commit kept to paid
    val woken = kept.copy(world = kept.world.copy(digProgress = kept.world.digProgress.copy(giant = true)))
    grantIn(woken, DeepSeam.GIANT, GameStore.WORLD_SOURCE, Origin.How.WORLD).first to paid
}

private fun bagFinds(d: AppData, before: DigProgress = d.world.digProgress): AppData {
    val progress = d.world.digProgress
    val found = progress.finds.filterKeys {
        it.sort == DigSort.FOSSIL || it.item in Items.evolutionItems || it.item in Items.heldEvolutionItems ||
            it.item in Items.tradeItems || it.item == Items.EVERSTONE
    }
    var bag = d.player.inventory
    val bagged = progress.bagged?.toMutableMap() ?: mutableMapOf()
    found.forEach { (find, count) ->
        val prior = bagged[find] ?: when {
            find.sort != DigSort.FOSSIL -> before.finds[find] ?: 0
            progress.bagged == null -> count - 1
            else -> 0
        }
        val owed = count - prior
        if (owed <= 0) return@forEach
        val (next, overflow) = bag.addCapped(find.item, owed)
        bag = next
        bagged[find] = count - overflow
    }
    return d.copy(world = d.world.copy(digProgress = progress.copy(bagged = bagged)), player = d.player.copy(inventory = bag))
}

fun GameStore.digCamp(change: (DigProgress) -> DigProgress) {
    update { d -> d.copy(world = d.world.copy(digProgress = change(d.world.digProgress))) }
}

fun GameStore.safariCamp(change: (SafariPark) -> SafariPark) {
    val seed = nowMillis
    update { d ->
        val world = d.world
        val before = world.safari.let { if (it.seed == 0L) it.copy(seed = seed) else it }
        val after = change(before)
        val families = world.safariFamilies
        if (families == null) return@update d.copy(world = world.copy(safari = after))
        if (families.keys.any { before.plots[it]?.resident == null }) return@update d
        val held = world.safariSpareFamilies + families.map { (plot, family) -> before.plots.getValue(plot).resident!! to family }
        val placed = after.plots.mapNotNull { (plot, home) ->
            val resident = home.resident ?: return@mapNotNull null
            val family = held[resident]?.let(SafariFamilies::safeOffers) ?: SafariFamilies.fromPark(after, plot) ?: return@mapNotNull null
            plot to family
        }.toMap()
        val residents = after.plots.values.mapNotNull { it.resident }.toSet()
        val live = world.safariLive?.let { if (placed.isEmpty() && it.open) it.copy(open = false, arrivalMillis = 0) else it }
        d.copy(world = world.copy(safari = SafariFamilies.record(after, placed), safariFamilies = placed, safariSpareFamilies = held - residents, safariLive = live))
    }
}

fun GameStore.safariIdle(change: (SafariPark, Long) -> SafariPark) {
    val now = nowMillis
    safariCamp { change(SafariIdle.wake(it, now), now) }
}

fun GameStore.safariSave(day: SafariDay): SafariDay {
    val now = nowMillis
    val week = weekStart.toEpochDays().toLong()
    val date = today.toEpochDays().toLong()
    return commit { d ->
        val kept = d.world.safariDay?.takeIf { it.books != null && it.day == day.day } ?: day
        if (kept.books == null && kept.day != d.world.safari.day) return@commit d to kept
        val (park, settled) = Safari.close(SafariIdle.settle(d.world.safari, now), kept, week, date)
        val after = d.copy(world = d.world.copy(safari = park, safariDay = settled))
        safariAward(after, settled.books.takeIf { kept.books == null }) to settled
    }
}

private fun GameStore.safariAward(data: AppData, books: SafariBooks?): AppData {
    return safariAward(data, books?.prize, books?.mew == true)
}

internal fun GameStore.safariAward(data: AppData, prize: String?, mew: Boolean): AppData {
    val player = if (prize == null) data.player else data.player.copy(inventory = data.player.inventory.addCapped(prize, 1).first.addCapped(Items.berry("sweet"), 3).first)
    val after = data.copy(player = player)
    return if (mew) grantIn(after, Safari.MEW_SPECIES, SAFARI_EGG_SOURCE, Origin.How.WORLD).first else after
}

fun GameStore.safariConvert(): Boolean {
    val now = nowMillis
    val week = weekStart.toEpochDays().toLong()
    val date = today.toEpochDays().toLong()
    return commit { d ->
        if (d.world.safariFamilies != null) {
            val oldLive = (d.world.safariLive ?: SafariLive()).migrated()
            val (park, live) = legacyMigration(d.world.safari, oldLive, now)
            val families = d.world.safariFamilies.orEmpty().mapValues { SafariFamilies.safeOffers(it.value) }
            val world = d.world.copy(safari = SafariFamilies.record(park, families), safariFamilies = families, safariLive = live)
            return@commit d.copy(world = world) to true
        }
        val day = d.world.safariDay
        val (legacyPark, legacy) = SafariIdle.reconcile(d.world.safari, now)
        val conversion = SafariFamilies.convert(legacyPark, day, week, date) ?: return@commit d to false
        val report = if (legacy > 0) SafariReport(earned = legacy) else null
        val world = d.world.copy(safari = conversion.park, safariDay = conversion.day, safariFamilies = conversion.families, safariLive = SafariLive(settledAt = now, lastReport = report))
        val books = conversion.day?.books.takeIf { day != null && day.books == null }
        safariAward(d.copy(world = world), books) to true
    }
}

fun GameStore.safariNextDay() = update { d -> if (d.world.safariDay?.books == null) d else d.copy(world = d.world.copy(safariDay = null)) }

fun GameStore.safariEgg(): OwnedPokemon? {
    val week = weekStart.toEpochDays().toLong()
    return commit { d ->
        val egg = d.world.safari.egg ?: return@commit d to null
        val (after, hatched) = grantIn(d, Dex.lineRoot(egg.resident.species), SAFARI_EGG_SOURCE, Origin.How.SAFARI_EGG, shiny = rng.nextInt(GAME_SHINY_ODDS) == 0, pity = false)
        after.copy(world = after.world.copy(safari = Safari.takeEgg(after.world.safari, week))) to hatched
    }
}

fun GameStore.avenueCamp(change: (AvenueState) -> AvenueState) {
    val at = nowMillis
    val offset = utcOffsetMillis
    update { d ->
        val kept = d.world.avenue.let { if (it.seed == 0L) Avenue.start(at) else it }
        val rushing = d.world.avenueDay?.let { it.books == null } == true
        d.copy(world = d.world.copy(avenue = change(if (rushing) kept else Avenue.settle(kept, at, offset).first)))
    }
}

fun GameStore.avenueSave(day: AvenueDay): AvenueDay = commit { d ->
    val kept = d.world.avenueDay?.takeIf { it.day == day.day && (it.books != null || it.seed != day.seed) } ?: day
    if (kept.books == null && kept.day != d.world.avenue.day) return@commit d to kept
    val (avenue, settled) = Avenue.close(d.world.avenue, kept)
    d.copy(world = d.world.copy(avenue = avenue, avenueDay = settled)) to settled
}

fun GameStore.avenueNextDay() = update { d -> if (d.world.avenueDay?.books == null) d else d.copy(world = d.world.copy(avenueDay = null)) }

fun GameStore.avenueAway(): AvenueAway {
    val at = nowMillis
    val offset = utcOffsetMillis
    return commit { d ->
        val open = d.world.avenueDay?.let { it.books == null } == true
        if (open || d.world.avenue.seed == 0L) return@commit d to AvenueAway()
        val (avenue, away) = Avenue.settle(d.world.avenue, at, offset)
        d.copy(world = d.world.copy(avenue = avenue)) to away
    }
}

fun GameStore.maisonSettle(away: Boolean): MaisonState = maisonApply(away) { it }

fun GameStore.maisonAct(edit: (MaisonState) -> MaisonState): MaisonState = maisonApply(false, edit)

private fun GameStore.maisonApply(away: Boolean, edit: (MaisonState) -> MaisonState): MaisonState {
    val now = nowMillis
    return commit { d ->
        val started = d.world.maison.let { if (it.seed == 0L) Maison.start(now, now) else it }
        val settled = Maison.settle(started, now, away)
        val next = edit(settled)
        if (next == d.world.maison) return@commit d to next
        val due = Maison.diancieDue(next)
        val kept = if (due) next.copy(diancie = true) else next
        val duel = next.duel?.takeIf { it.won && !it.practice && next.duelWins > started.duelWins }
        val bp = (next.defencesWon - started.defencesWon).coerceAtLeast(0) * BattleShop.MAISON_WIN +
            if (duel == null) 0 else BattleShop.CHALLENGER_WIN
        val saved = d.copy(world = d.world.copy(maison = kept, battlePoints = d.world.battlePoints + bp))
        val owed = if (due) grantIn(saved, Maison.DIANCIE, MAISON_SOURCE, Origin.How.WORLD).first else saved
        if (duel == null) return@commit owed to kept
        val paid = owed.copy(player = owed.player.copy(inventory = owed.player.inventory.addCapped(duel.prize, 1).first))
        val recruit = MaisonChallenge.recruit(started, duel.challenger)
        (if (recruit == null) paid else gameGrant(paid, recruit, "maison-challenger", Origin.How.CHALLENGER)) to kept
    }
}

fun GameStore.maisonPrize(state: MaisonState): String {
    val item = MaisonChallenge.prize(MaisonChallenge.next(state), state.duelWins)
    return if (data.player.inventory.addCapped(item, 1).second == 0) item else Items.BOTTLE_CAP
}

private const val MAISON_SOURCE = "Battle Maison"
private const val SAFARI_EGG_SOURCE = "Safari Zone"
private const val DIVE_BERRY = "sweet"
private const val DIVE_BERRIES = 3

fun GameStore.rescueSave(state: RescueState): RescueState {
    val kept = state.copy(arrivals = emptyList())
    return commit { d ->
        val after = state.arrivals.fold(d) { at, species -> gameGrant(at, species, "rescue-base", Origin.How.RESCUE_BASE) }
        val bonus = kept.best > 10 && d.world.rescue.best <= 10 && "rescue:10" !in after.world.milestonesPaid
        val world = after.world.copy(rescue = kept)
        if (!bonus) after.copy(world = world) to kept
        else after.copy(world = world.copy(milestonesPaid = world.milestonesPaid + "rescue:10"),
            player = after.player.copy(inventory = after.player.inventory.addCapped(Items.berry("sweet"), 3).first)) to kept
    }
}

/** Credits a finished Game Corner round (WORLD 3.8) to [teamId]'s expedition once per [roundId]; returns the minutes credited, or null if nothing was. */
fun GameStore.worldGameCredit(roundId: String, teamId: Int, points: Int): Int? {
    val now = nowMillis
    val w = data.world
    if (w.gameRounds.any { it.id == roundId }) return null
    if (w.team(teamId)?.expedition == null) return null
    val credit = GameCorner.creditMillis(points, GameCorner.recentPlays(w.gameRounds, now))
    val game = roundId.substringBefore(':')
    update { d -> d.copy(world = d.world.withCredit(teamId, credit, roundId, now)?.let { it.copy(gameBest = it.gameBest + (game to maxOf(points, it.gameBest[game] ?: 0))) } ?: d.world) }
    worldSettle()
    return (credit / 60_000L).toInt()
}

private fun GameStore.worldGuardian() {
    val w = data.world
    if (!w.guardianDone || w.guardianGranted) return
    update { d ->
        if (!d.world.guardianDone || d.world.guardianGranted) d
        else grantIn(d.copy(world = d.world.copy(guardianGranted = true)), app.pokeplan.world.Story.GUARDIAN_SPECIES, GameStore.WORLD_SOURCE, form = app.pokeplan.world.Story.GUARDIAN_FORM).first
    }
}

private fun GameStore.worldLegends() {
    for (quest in app.pokeplan.world.Legends.all) {
        val form = quest.form ?: app.pokeplan.core.dex.Dex.defaultForm(quest.speciesId).identifier
        fun due(d: AppData): Boolean {
            val since = d.world.legendClears[quest.id]
            val clears = d.world.clears[quest.dungeonId] ?: 0
            return if (quest.id !in d.world.legends) app.pokeplan.world.Legends.isMet(d.world, quest)
            else since == null || clears - since >= SpecialWays.WORLD_AGAIN_CLEARS
        }
        while (due(data)) update { d ->
            if (!due(d)) return@update d
            val baseline = quest.id in d.world.legends && quest.id !in d.world.legendClears
            val clears = d.world.clears[quest.dungeonId] ?: 0
            val since = d.world.legendClears[quest.id]
            val mark = when {
                since != null -> since + SpecialWays.WORLD_AGAIN_CLEARS
                baseline || quest.afterGuardian -> clears
                else -> quest.clears
            }
            val marked = d.copy(world = d.world.copy(legends = d.world.legends + quest.id, legendClears = d.world.legendClears + (quest.id to mark)))
            if (baseline) marked else meetSpecial(marked, quest.speciesId, form, GameStore.WORLD_SOURCE, app.pokeplan.core.special.SpecialMeetings::worldShinyChance).first
        }
    }
}

private fun GameStore.worldPlaces() {
    worldPlace(app.pokeplan.world.WorldLayer.ALOLA, "ultra-megalopolis") { SpecialFinds.add(it, SpecialWay.WORMHOLE, SpecialWays.wormholes) }
    worldPlace(app.pokeplan.world.WorldLayer.PALDEA, "area-zero") {
        SpecialFinds.add(it, SpecialWay.AREA_ZERO, SpecialMeetings.offer(it.player.pokemon, SpecialWays.past + SpecialWays.future, SpecialWays.CHOICES, rng))
    }
}

private fun GameStore.worldPlace(layer: app.pokeplan.world.WorldLayer, dungeonId: String, open: (AppData) -> AppData) {
    val key = "place:$dungeonId"
    fun times(d: AppData) = (d.world.clears[dungeonId] ?: 0) / SpecialWays.PLACE_CLEARS
    fun due(d: AppData) = d.world.layerDone(layer) && d.world.legendClears[key].let { it == null || times(d) > it }
    while (due(data)) update { d ->
        if (!due(d)) return@update d
        val last = d.world.legendClears[key]
        val marked = d.copy(world = d.world.copy(legendClears = d.world.legendClears + (key to if (last == null) times(d) else last + 1)))
        if (last == null) marked else open(marked)
    }
}

private fun GameStore.worldClaimLair() {
    if (app.pokeplan.world.MaxLair.claim(data.world, nowMillis) == null) return
    update { d ->
        val back = app.pokeplan.world.MaxLair.claim(d.world, nowMillis) ?: return@update d
        SpecialFinds.add(d.copy(world = back), SpecialWay.LAIR, SpecialMeetings.offer(d.player.pokemon, SpecialWays.lair, SpecialWays.CHOICES, rng))
    }
}

fun GameStore.worldLair(): Boolean {
    worldSettle()
    val next = app.pokeplan.world.MaxLair.start(data.world, data.player.pokemon, nowMillis) ?: return false
    update { it.copy(world = next) }
    return true
}

private fun GameStore.worldPay(source: String, eventId: String, ref: String, kind: String, change: (AppData) -> AppData) {
    update { d ->
        val changed = change(d)
        val earned = changed.world.pokeEarned - d.world.pokeEarned
        val staged = changed.world.items
        val paid = mutableListOf<Reward>()
        earned.takeIf { it > 0 }?.let { paid += Reward.Poke(it) }
        staged.forEach { (id, n) -> (n - (d.world.items[id] ?: 0)).takeIf { it > 0 }?.let { paid += Reward.ItemDrop(id, it) } }
        var bag = changed.player.inventory
        var overflow = 0
        staged.forEach { (id, n) -> bag.addCapped(id, n).let { (b, over) -> bag = b; overflow += over } }
        val moved = changed.copy(
            player = changed.player.copy(inventory = bag, coins = changed.player.coins + overflow),
            world = changed.world.copy(items = emptyMap()),
        )
        val logged = if (paid.isEmpty()) moved else {
            val last = moved.rewardLog.lastOrNull()
            moved.copy(rewardLog = if (last != null && last.source == source && nowMillis - last.atMillis < 10 * 60_000L) {
                val poke = (last.rewards + paid).filterIsInstance<Reward.Poke>().sumOf { it.amount }
                val items = (last.rewards + paid).filterIsInstance<Reward.ItemDrop>().groupBy { it.itemId }.map { (id, l) -> Reward.ItemDrop(id, l.sumOf { it.amount }) }
                moved.rewardLog.dropLast(1) + last.copy(atMillis = nowMillis, rewards = listOfNotNull(poke.takeIf { it > 0 }?.let { Reward.Poke(it) }) + items)
            } else (moved.rewardLog + RewardEntry(nowMillis, source, paid, seen = true)).takeLast(GameStore.LOG_SIZE))
        }
        noted(d, logged, eventId, "WORLD", ref, kind, nowMillis, extraPoke = earned)
    }
}

fun GameStore.worldAssign(team: Int, members: List<String>): Boolean {
    if (members.any { id -> data.player.pokemon.none { it.id == id } }) return false
    val already = data.world.team(team)?.members.orEmpty().toSet()
    val incoming = members.filter { it !in already }
    if (incoming.any { !Places.movable(data, it) }) return false
    if (incoming.any { id -> data.player.pokemon.any { it.id == id && it.species.isLegend } }) return false
    if (incoming.fold(data) { d, id -> Places.vacate(d, id) }.world.assign(team, members) == null) return false
    update { d ->
        val moved = incoming.fold(d) { m, id -> Places.vacate(m, id) }
        moved.world.assign(team, members)?.let { moved.copy(player = Places.leads(moved.player), world = it) } ?: d
    }
    return true
}

fun GameStore.worldRenameTeam(team: Int, name: String): Boolean {
    val next = data.world.renameTeam(team, name) ?: return false
    update { it.copy(world = next) }
    return true
}

fun GameStore.worldRecolourTeam(team: Int, accent: Int): Boolean {
    val next = data.world.recolourTeam(team, accent) ?: return false
    update { it.copy(world = next) }
    return true
}

fun GameStore.worldSavePreset(team: Int, name: String): Boolean {
    val members = data.world.team(team)?.members ?: return false
    val next = data.world.savePreset(name, members) ?: return false
    update { it.copy(world = next) }
    return true
}

fun GameStore.worldDeletePreset(name: String) = update { it.copy(world = it.world.deletePreset(name)) }

fun GameStore.worldRestorePreset(preset: TeamPreset, index: Int) = update { d ->
    if (d.world.presets.any { it.name == preset.name }) d
    else d.copy(world = d.world.copy(presets = d.world.presets.toMutableList().apply { add(index.coerceIn(0, size), preset) }))
}

fun GameStore.worldApplyPreset(team: Int, name: String): Boolean {
    val onTeam = data.world.team(team)?.members.orEmpty().toSet()
    val owned = data.player.pokemon.filterNot { it.species.isLegend }.map { it.id }.filter { it in onTeam || Places.of(data, it) == Place.Pc }.toSet()
    val next = data.world.applyPreset(team, name, owned) ?: return false
    update { it.copy(world = next) }
    return true
}

private fun AppData.cloaked(team: Int, placeId: String): AppData {
    val members = world.team(team)?.members.orEmpty()
    val burmy = { p: OwnedPokemon -> p.speciesId == app.pokeplan.world.Cloaks.BURMY && p.id in members }
    if (player.pokemon.none(burmy)) return this
    val cloak = app.pokeplan.world.Cloaks.of(placeId)
    return copy(player = player.copy(pokemon = player.pokemon.map { if (burmy(it)) it.copy(cosmeticForm = cloak) else it }))
}

fun GameStore.worldStart(team: Int, dungeonId: String): Boolean {
    worldSettle()
    val next = data.world.start(team, dungeonId, nowMillis) ?: return false
    update { it.copy(world = next).cloaked(team, dungeonId) }
    return true
}

/** Sends the first free team of [pursuit] (Exploring by default) to [dungeonId], a dungeon, site or ladder, with the strongest Pokémon for it. */
fun GameStore.worldQuickSend(dungeonId: String, pursuit: Pursuit = Pursuit.EXPLORE, required: String? = null): Boolean {
    worldSettle()
    val dungeon = Pursuits.place(data.world, dungeonId) ?: return false
    val slot = data.world.slots(pursuit).firstOrNull { it.expedition == null } ?: return false
    val own = slot.members.mapNotNull { id -> data.player.pokemon.firstOrNull { it.id == id } }
    val pool = (own + worldIdle()).distinctBy { it.id }
    val best = if (required == null) WorldSim.bestTeam(dungeon, pool) else {
        if (!worldCanJoin(required)) return false
        val wanted = data.player.pokemon.firstOrNull { it.id == required } ?: return false
        listOf(wanted) + WorldSim.bestTeam(dungeon, pool.filter { it.id != required }, app.pokeplan.world.WorldTeam.MAX_MEMBERS - 1)
    }
    if (best.isEmpty()) return false
    if (best.map { it.id }.toSet() != slot.members.toSet() && !worldAssign(slot.id, best.map { it.id })) return false
    return worldStartPursuit(slot.id, dungeonId)
}

private fun GameStore.worldOpenTeams(): List<app.pokeplan.world.WorldTeam> = Pursuit.entries
    .filter { it == Pursuit.EXPLORE || (if (it == Pursuit.GATHER) Pursuits.gatherOpen(data.world) else Pursuits.battleOpen(data.world)) }
    .flatMap { data.world.slots(it) }

private fun GameStore.worldMembers(team: Int): List<OwnedPokemon> =
    data.world.team(team)?.members.orEmpty().mapNotNull { id -> data.player.pokemon.firstOrNull { it.id == id } }

private fun GameStore.worldFill(team: app.pokeplan.world.WorldTeam): Boolean {
    val pool = worldMembers(team.id).ifEmpty { worldIdle() }
    if (pool.isEmpty()) return false
    if (team.members.isNotEmpty()) return true
    val place = team.last.ifEmpty { data.world.bestPlace(team.pursuit, pool.take(app.pokeplan.world.WorldTeam.MAX_MEMBERS), data.world.transforms[app.pokeplan.world.WorldData.teamKey(team.id)]) ?: return false }
    val def = Pursuits.place(data.world, place) ?: return false
    return worldAssign(team.id, WorldSim.bestTeam(def, pool).map { it.id })
}

fun GameStore.worldSendAgain(team: Int): Boolean {
    worldSettle()
    val slot = worldOpenTeams().firstOrNull { it.id == team && it.expedition == null } ?: return false
    if (!worldFill(slot)) return false
    val last = data.world.team(team)?.last.orEmpty()
    if (last.isNotEmpty() && worldStartPursuit(team, last)) return true
    val best = data.world.bestPlace(slot.pursuit, worldMembers(team), data.world.transforms[app.pokeplan.world.WorldData.teamKey(slot.id)]) ?: return false
    return worldStartPursuit(team, best)
}

fun GameStore.worldSendIdle(): Int = worldOpenTeams().filter { it.expedition == null }.count { worldSendAgain(it.id) }

fun GameStore.worldFillTeams(): Int {
    worldSettle()
    return worldOpenTeams().filter { it.expedition == null && it.members.isEmpty() }.count { worldFill(it) }
}

fun GameStore.worldRecallAll(): Int {
    worldSettle()
    val out = data.world.teams.filter { it.expedition != null }.map { it.id }
    update { d -> d.copy(world = out.fold(d.world) { w, id -> w.recall(id) ?: w }) }
    return out.size
}

fun GameStore.worldCanJoin(id: String): Boolean = if (data.player.pokemon.any { it.id == id && it.species.isLegend }) false else when (Places.of(data, id)) {
    Place.Pc -> data.player.pokemon.any { it.id == id }
    is Place.WorldTeam -> Places.movable(data, id)
    else -> false
}

fun GameStore.worldIdle(): List<OwnedPokemon> = data.player.pokemon
    .filter { Places.of(data, it.id) == Place.Pc && !it.species.isLegend }
    .sortedWith(compareByDescending<OwnedPokemon> { it.level }.thenBy { it.id })

fun GameStore.worldChoose(id: String, option: Int): Boolean {
    worldSettle()
    val next = data.world.resolveChoice(id, option, nowMillis) ?: return false
    worldPay("World: exploring", "world:choice:$id", id, "choice") { it.copy(world = next) }
    return true
}

fun GameStore.worldSceneDone(id: String) { if (id !in data.world.scenesDone) update { it.copy(world = it.world.copy(scenesDone = it.world.scenesDone + id)) } }

fun GameStore.worldEpisodeDone(key: String, flags: Set<String> = emptySet()) {
    val before = data.world
    val merged = app.pokeplan.world.story.StoryCatalog.mergeFlags(before.storyFlags, flags)
    if (key !in before.episodesDone || key in before.storyResume || merged != before.storyFlags) update { it.copy(world = it.world.copy(episodesDone = it.world.episodesDone + key, storyResume = it.world.storyResume - key, storyFlags = merged)) }
    val world = data.world
    if (key == app.pokeplan.world.WorldMoments.INTRO_KEY && app.pokeplan.world.story.IntroMewChapter.MEW_JOINED in world.storyFlags && GameStore.MEW_GIFT !in world.storyFlags) {
        update { it.copy(world = it.world.copy(storyFlags = it.world.storyFlags + GameStore.MEW_GIFT, finds = it.world.finds + app.pokeplan.world.Find(151, "tiny-woods", 1, nowMillis))) }
    }
    // The optional Mythical follow-ups: one table in world-core says which finished episode hands over which Pokémon.
    // The join flag exists only after the first ending that sets it, so watching (or replaying) the episode again
    // grants nothing; the Find itself is consumed on recruit through the one shared path.
    val recruit = app.pokeplan.world.story.MythicalChapters.recruitFor(key) ?: return
    if (recruit.joinFlag !in flags || recruit.joinFlag in before.storyFlags) return
    val dungeonId = app.pokeplan.world.story.StoryCatalog.mythical(recruit.chapter)?.scenes?.firstNotNullOfOrNull { it.dungeonId } ?: "tiny-woods"
    update { d ->
        if (d.world.finds.any { it.speciesId == recruit.speciesId }) d
        else d.copy(world = d.world.copy(finds = d.world.finds + app.pokeplan.world.Find(recruit.speciesId, dungeonId, 1, nowMillis), invitationAt = nowMillis))
    }
}

fun GameStore.worldStoryProgress(key: String, nextScene: Int, flags: Set<String>) {
    val merged = app.pokeplan.world.story.StoryCatalog.mergeFlags(data.world.storyFlags, flags)
    if (data.world.storyResume[key] != nextScene || merged != data.world.storyFlags) update { it.copy(world = it.world.copy(storyResume = it.world.storyResume + (key to nextScene), storyFlags = merged)) }
}

fun GameStore.worldMoment(left: Set<app.pokeplan.world.WorldMoment> = emptySet()): app.pokeplan.world.WorldMoment? {
    val adopted = app.pokeplan.world.WorldMoments.adopted(data.world)
    if (adopted != data.world) update { it.copy(world = adopted) }
    return app.pokeplan.world.WorldMoments.pending(adopted).firstOrNull { it !in left }
}

fun GameStore.worldMomentSeen(moment: app.pokeplan.world.WorldMoment) = update { it.copy(world = app.pokeplan.world.WorldMoments.seen(it.world, moment)) }

/** Starts a trip for [team] at [placeId] by the team's own pursuit (Exploring, Gathering or Battling). */
fun GameStore.worldStartPursuit(team: Int, placeId: String, style: app.pokeplan.world.GatherStyle? = null): Boolean {
    worldSettle()
    val next = data.world.startPursuit(team, placeId, nowMillis, style) ?: return false
    update { it.copy(world = next).cloaked(team, placeId) }
    return true
}

fun GameStore.worldRecall(team: Int) {
    worldSettle()
    data.world.recall(team)?.let { next -> update { it.copy(world = next) } }
}

fun GameStore.worldRecruit(index: Int): OwnedPokemon? {
    val find = data.world.finds.getOrNull(index) ?: return null
    var mon: OwnedPokemon? = null
    update { d ->
        if (d.world.finds.getOrNull(index) != find) d
        else grantIn(d.copy(world = d.world.withoutFind(index)), find.speciesId, GameStore.WORLD_SOURCE, Origin.How.WORLD, form = find.formIdentifier, shiny = find.shiny).also { mon = it.second }.first
    }
    return mon
}

fun GameStore.worldAcceptMission(id: String): Boolean {
    worldSettle()
    val next = data.world.copy(lastSeenAt = nowMillis).acceptMission(id, utcOffsetMillis) ?: return false
    update { it.copy(world = next) }
    return true
}

fun GameStore.worldAbandonMission(id: String) {
    data.world.abandonMission(id)?.let { next -> update { it.copy(world = next) } }
}

fun GameStore.worldClaimMission(id: String): Boolean {
    worldSettle()
    val give = Missions.byId(id)?.takeIf { it.give != null }
    if (give != null && !data.player.inventory.has(give.give!!, give.giveCount)) return false
    val next = data.world.copy(lastSeenAt = nowMillis).claimMission(id, utcOffsetMillis) ?: return false
    worldPay("World: jobs", "world:job:$id:${(nowMillis + utcOffsetMillis).floorDiv(86_400_000L)}", id, "job") { d ->
        d.copy(world = next, player = if (give != null) d.player.copy(inventory = d.player.inventory.remove(give.give!!, give.giveCount)) else d.player)
    }
    return true
}

fun GameStore.worldRefillOffers() {
    val next = app.pokeplan.world.DailyBoard.refill(data.world, (nowMillis + utcOffsetMillis).floorDiv(86_400_000L))
    if (next !== data.world) update { it.copy(world = next) }
}

fun GameStore.worldRedrawOffer(): Boolean {
    val next = app.pokeplan.world.DailyBoard.redraw(data.world, (nowMillis + utcOffsetMillis).floorDiv(86_400_000L)) ?: return false
    update { it.copy(world = next) }
    return true
}

fun GameStore.worldClaimAll(): Int = data.world.missions.filter { it.done }.count { worldClaimMission(it.id) }

fun GameStore.worldUpgrade(facility: app.pokeplan.world.Facility): Boolean {
    worldSettle()
    val cost = data.world.upgradeCost(facility)
    val next = data.world.upgrade(facility, data.player.coins) ?: return false
    update { it.copy(world = next, player = it.player.copy(coins = it.player.coins - cost)) }
    return true
}

fun GameStore.worldBuildLookout(layer: app.pokeplan.world.WorldLayer): Boolean = commit { d ->
    val cost = app.pokeplan.world.Lookouts.cost(d.world, layer)
    val next = app.pokeplan.world.Lookouts.build(d.world, layer, d.player.coins)
    if (cost == null || next == null) d to false else d.copy(world = next, player = d.player.copy(coins = d.player.coins - cost)) to true
}

fun GameStore.worldOpenRegion(layer: app.pokeplan.world.WorldLayer): Boolean = commit { d ->
    val price = app.pokeplan.world.WorldRegions.price(d.world)
    val next = app.pokeplan.world.WorldRegions.unlock(d.world, d.player.pokemon, layer, d.player.coins)
    if (next == null) d to false else d.copy(world = next, player = d.player.copy(coins = d.player.coins - price.poke)) to true
}

fun GameStore.worldRestart() {
    worldSettle()
    worldClaimAll()
    worldPay("World: restart", "world:restart:$nowMillis", "restart", "restart") { d ->
        d.copy(world = app.pokeplan.world.WorldMoments.adopted(app.pokeplan.world.WorldRegions.restarted(d.world)))
    }
}

fun GameStore.worldClaimResearch(species: Int): Boolean {
    worldSettle()
    val next = data.world.claimResearch(species) ?: return false
    worldPay("World: research", "world:research:$species", "research:$species", "research") { it.copy(world = next) }
    return true
}

fun GameStore.worldBrew(): Boolean {
    worldSettle()
    val bag = data.player.inventory
    val berries = bag.counts.filterKeys { Items.category(it) == app.pokeplan.core.pokemon.ItemCategory.BERRY }.entries.sortedBy { it.key }
    if (berries.sumOf { it.value } < app.pokeplan.world.Cafe.BERRIES) return false
    val brewed = data.world.brew(nowMillis) ?: return false
    var need = app.pokeplan.world.Cafe.BERRIES
    var left = bag
    for ((id, n) in berries) { val take = minOf(n, need); left = left.remove(id, take); need -= take; if (need == 0) break }
    update { d -> d.copy(player = d.player.copy(inventory = left), world = brewed) }
    return true
}

val GameStore.shopDay: Long get() = (nowMillis + utcOffsetMillis).floorDiv(86_400_000L)

enum class Payment { POKE, BP, PRIZE }

fun AppData.canBuy(offer: ShopOffer, payment: Payment): Boolean {
    if (!BattleShop.unlocked(world, offer.itemId) || player.inventory.addCapped(offer.itemId, offer.count).second != 0) return false
    return when (payment) {
        Payment.POKE -> player.coins >= offer.price
        Payment.BP -> world.battlePoints >= offer.price
        Payment.PRIZE -> world.prizes.any { (prize, n) -> n > 0 && offer.itemId in prize.items }
    }
}

fun GameStore.worldBuy(itemId: String, payment: Payment = Payment.POKE): Boolean = commit { d ->
    val world = d.world
    val player = d.player
    val offer = when (payment) {
        Payment.POKE -> KecleonShop.offer(shopDay, itemId)
        Payment.BP -> BattleShop.stock.firstOrNull { it.itemId == itemId }
        Payment.PRIZE -> BattleShop.choices(world).firstOrNull { it.itemId == itemId }
    } ?: return@commit d to false
    if (!d.canBuy(offer, payment)) return@commit d to false
    val bought = d.copy(player = player.copy(inventory = player.inventory.add(itemId, offer.count)))
    when (payment) {
        Payment.POKE -> bought.copy(player = bought.player.copy(coins = player.coins - offer.price))
        Payment.BP -> bought.copy(world = world.copy(battlePoints = world.battlePoints - offer.price))
        Payment.PRIZE -> {
            val prize = world.prizes.keys.first { itemId in it.items }
            val left = world.prizes.getValue(prize) - 1
            bought.copy(world = world.copy(prizes = if (left == 0) world.prizes - prize else world.prizes + (prize to left)))
        }
    } to true
}

fun GameStore.worldSell(itemId: String): Boolean {
    val price = app.pokeplan.world.Gathering.salvage[itemId] ?: return false
    val held = data.player.inventory[itemId]
    if (held <= 0) return false
    update { d -> d.copy(player = d.player.copy(coins = d.player.coins + price * held, inventory = d.player.inventory.remove(itemId, held))) }
    return true
}

fun GameStore.worldSwap(from: String, to: String): Boolean {
    if (from == to || from !in app.pokeplan.world.SwapShop.flavors || to !in app.pokeplan.world.SwapShop.flavors) return false
    val give = Items.berry(from)
    if (!data.player.inventory.has(give, app.pokeplan.world.SwapShop.GIVE)) return false
    // A full stack of the berry asked for refuses the swap rather than take three berries for one Poké.
    if (data.player.inventory.addCapped(Items.berry(to), 1).second > 0) return false
    update { d -> d.copy(player = d.player.copy(inventory = d.player.inventory.remove(give, app.pokeplan.world.SwapShop.GIVE).add(Items.berry(to), 1))) }
    return true
}

fun GameStore.worldTrain(skill: app.pokeplan.world.WorldSkill): Boolean {
    val next = data.world.train(skill, data.player.coins) ?: return false
    update { it.copy(world = next, player = it.player.copy(coins = it.player.coins - app.pokeplan.world.Dojo.COST)) }
    return true
}

private const val BOX_LEVEL_CANDY_SILVER = 2
private const val BOX_LEVEL_CANDY_GOLD = 6

fun GameStore.worldOpenTreasure(tier: Int): Map<String, Int> {
    if ((data.world.treasure[tier] ?: 0) <= 0) return emptyMap()
    val random = Random(nowMillis xor (tier.toLong() shl 40) xor data.world.xp.toLong())
    val found = mutableMapOf<String, Int>()
    fun add(id: String, n: Int) { found[id] = (found[id] ?: 0) + n }
    repeat(1 + tier) { add(Items.berry(listOf("sweet", "dry", "sour", "spicy", "bitter").random(random)), 1) }
    if (tier >= 2 && random.nextInt(100) < (if (tier >= 3) 35 else 15)) add(Items.RARE_CANDY, 1)
    if (tier >= 2 && random.nextInt(100) < (if (tier >= 3) 10 else 3)) {
        val held = data.player.pokemon.mapNotNullTo(mutableSetOf()) { it.heldItem }
        val missing = Items.megaStones.filter { data.player.inventory[it] == 0 && it !in held }
        add((missing.ifEmpty { Items.megaStones }).random(random), 1)
    }
    app.pokeplan.world.Fossils.fromBox(tier, { data.player.inventory[it] }, random).forEach { add(it, 1) }
    if (tier >= 2 && random.nextInt(100) < (if (tier >= 3) BOX_LEVEL_CANDY_GOLD else BOX_LEVEL_CANDY_SILVER)) add(Items.LEVEL_CANDY, 1)
    if (tier >= 2 && random.nextInt(100) < (if (tier >= 3) 20 else 8)) {
        val missing = app.pokeplan.core.pokemon.CosmeticForms.items.filter { id -> data.player.inventory[id] == 0 && data.player.pokemon.none { it.heldItem == id } && (data.world.items[id] ?: 0) == 0 }
        add((missing.ifEmpty { app.pokeplan.core.pokemon.CosmeticForms.items }).random(random), 1)
    }
    if (tier >= 3) app.pokeplan.core.pokemon.Lures.rareDrop(random, 40, 10, 5)?.let { add(it, 1) }
    worldPay("World: treasure", "world:treasure:$tier:$nowMillis", "treasure:$tier", "treasure") { d ->
        d.copy(world = d.world.copy(
            treasure = d.world.treasure + (tier to d.world.treasure.getValue(tier) - 1),
            items = found.entries.fold(d.world.items) { m, (id, n) -> m + (id to (m[id] ?: 0) + n) },
        ))
    }
    return found
}

fun GameStore.worldRecommend(dungeonId: String, team: Int? = null): app.pokeplan.world.TeamRecommendation? {
    val dungeon = Pursuits.place(data.world, dungeonId) ?: return null
    val own = team?.let { data.world.team(it) }?.members.orEmpty().mapNotNull { id -> data.player.pokemon.firstOrNull { it.id == id } }
    return app.pokeplan.world.TeamAdvice.recommend(dungeon, (own + worldIdle()).distinctBy { it.id })
}

fun GameStore.worldReplaceTeam(team: Int, dungeonId: String): Boolean {
    worldSettle()
    val slot = data.world.team(team) ?: return false
    if (slot.expedition != null) return false
    val ids = worldRecommend(dungeonId, team)?.ids.orEmpty()
    if (ids.isEmpty()) return false
    return worldAssign(team, ids)
}

private fun GameStore.worldClaimRaid() {
    val (_, spoils) = app.pokeplan.world.Raids.claim(data.world, nowMillis) ?: return
    worldPay("World: raid", "world:raid:${data.world.raid?.startedAt}", "raid:${spoils.speciesId}", "raid") { d ->
        app.pokeplan.world.Raids.claim(d.world, nowMillis)?.let { d.copy(world = it.first) } ?: d
    }
}

fun GameStore.worldRaid(layer: app.pokeplan.world.WorldLayer): Boolean {
    worldSettle()
    val next = app.pokeplan.world.Raids.start(data.world, data.player.pokemon, layer, nowMillis) ?: return false
    update { it.copy(world = next) }
    return true
}

fun GameStore.worldRevive(fossil: String): OwnedPokemon? {
    val species = Items.fossils[fossil] ?: return null
    val cost = app.pokeplan.world.Fossils.REVIVE_COST
    if (data.player.inventory[fossil] <= 0 || data.player.coins < cost) return null
    var mon: OwnedPokemon? = null
    update { d ->
        if (!d.player.inventory.has(fossil)) return@update d
        val bag = d.player.inventory.remove(fossil)
        grantIn(d.copy(player = d.player.copy(inventory = bag, coins = d.player.coins - cost)), species, GameStore.WORLD_SOURCE, Origin.How.WORLD).also { mon = it.second }.first
    }
    return mon
}

fun GameStore.worldRevivePair(first: String, second: String): OwnedPokemon? {
    val species = Items.fossilPairs[first to second] ?: return null
    val cost = app.pokeplan.world.Fossils.REVIVE_COST
    var mon: OwnedPokemon? = null
    update { d ->
        if (!d.player.inventory.has(first) || !d.player.inventory.has(second) || d.player.coins < cost) return@update d
        val bag = d.player.inventory.remove(first).remove(second)
        grantIn(d.copy(player = d.player.copy(inventory = bag, coins = d.player.coins - cost)), species, GameStore.WORLD_SOURCE, Origin.How.WORLD).also { mon = it.second }.first
    }
    return mon
}

fun GameStore.worldCook(team: Int, big: Boolean = false): Boolean {
    val w = data.world
    if (team in w.meals || data.player.pokemon.isEmpty()) return false
    var bag = data.player.inventory
    repeat(app.pokeplan.world.Cooking.berries(big)) {
        val berry = bag.counts.entries.filter { it.key.startsWith("berry-") && it.value > 0 }.maxByOrNull { it.value }?.key ?: return false
        bag = bag.remove(berry)
    }
    update { it.copy(player = it.player.copy(inventory = bag), world = it.world.copy(meals = it.world.meals + team, bigMeals = if (big) it.world.bigMeals + team else it.world.bigMeals)) }
    return true
}

fun GameStore.worldContestStart(kind: app.pokeplan.world.ContestKind, entrantId: String): app.pokeplan.world.ContestShow? {
    val entrant = data.player.pokemon.firstOrNull { it.id == entrantId } ?: return null
    val show = app.pokeplan.world.Contests.start(data.world, kind, entrant, nowMillis)
    update { it.copy(world = it.world.copy(contest = show, contestLast = it.world.contestLast + (kind.name to entrantId))) }
    return show
}

fun GameStore.worldContestPlay(choice: Int): Pair<app.pokeplan.world.ContestShow, app.pokeplan.world.ContestPrize?>? {
    val show = app.pokeplan.world.Contests.running(data.world) ?: return null
    val entrant = data.player.pokemon.firstOrNull { it.id == show.entrantId } ?: return null
    val next = app.pokeplan.world.Contests.play(show, choice)
    if (!next.over) {
        update { it.copy(world = it.world.copy(contest = next)) }
        return next to null
    }
    if (next.between) {
        update { it.copy(world = it.world.copy(contest = app.pokeplan.world.Contests.nextShow(it.world, next, entrant))) }
        return next to null
    }
    val done = { d: AppData -> d.copy(world = app.pokeplan.world.Contests.recorded(d.world, next, entrant).copy(contest = null)) }
    val prize = app.pokeplan.world.Contests.prize(data.world, next)
    if (prize == null) {
        update { done(it) }
        return next to null
    }
    val event = if (next.festival) "world:festival:${next.season}" else "world:contest:${next.kind.name}:${next.entrantId}:${next.rank}"
    val ref = if (next.festival) "contest:festival" else "contest:${next.kind.name}"
    worldPay("World: contest", event, ref, "contest") { d ->
        val bag = d.player.inventory.addCapped(Items.berry(next.kind.flavor), 3).first.addCapped(Items.NATURE_MINT, 1).first
        val awarded = done(d.copy(world = app.pokeplan.world.Contests.awarded(d.world, next).award(ShopPrize.VITAMIN),
            player = d.player.copy(inventory = bag)))
        if (next.festival || next.rank != app.pokeplan.world.Contests.RANKS.lastIndex) awarded
        else SpecialFinds.add(awarded, SpecialWay.CONTEST, listOf(SpecialWays.contest))
    }
    return next to prize
}

fun GameStore.worldContestFestival(entrantId: String): app.pokeplan.world.ContestShow? {
    val entrant = data.player.pokemon.firstOrNull { it.id == entrantId } ?: return null
    val show = app.pokeplan.world.Contests.festival(data.world, entrant, nowMillis) ?: return null
    update { it.copy(world = it.world.copy(contest = show)) }
    return show
}

fun GameStore.worldContestBlend(kind: app.pokeplan.world.ContestKind, entrantId: String, perfect: Boolean): Boolean {
    if (data.player.pokemon.none { it.id == entrantId }) return false
    val berry = Items.berry(kind.flavor)
    if (!data.player.inventory.has(berry, app.pokeplan.world.Contests.BLOCK_BERRIES)) return false
    val next = app.pokeplan.world.Contests.blended(data.world, kind, entrantId, perfect) ?: return false
    update { it.copy(world = next, player = it.player.copy(inventory = it.player.inventory.remove(berry, app.pokeplan.world.Contests.BLOCK_BERRIES))) }
    return true
}

fun GameStore.worldContestQuit() {
    update { it.copy(world = it.world.copy(contest = null)) }
}

fun GameStore.worldContestSet(kind: app.pokeplan.world.ContestKind, entrantId: String, moves: List<String>) {
    val entrant = data.player.pokemon.firstOrNull { it.id == entrantId } ?: return
    app.pokeplan.world.Contests.withSet(data.world, kind, entrant, moves)?.let { next -> update { it.copy(world = next) } }
}

fun GameStore.worldCraftBall(ball: ApricornBall): Boolean {
    val bag = data.player.inventory
    if (!bag.has(ball.apricorn) || bag[ball.item] >= Inventory.MAX_STACK) return false
    update { d ->
        if (!d.player.inventory.has(ball.apricorn)) d
        else d.copy(player = d.player.copy(inventory = d.player.inventory.remove(ball.apricorn).add(ball.item)))
    }
    return true
}

fun GameStore.worldPickTransformation(slot: String, key: String) {
    worldSettle()
    update { it.copy(world = it.world.pickTransformation(slot, key)) }
}

fun GameStore.worldPicnic(partyId: String): Boolean {
    val bag = data.player.inventory
    val berries = bag.counts.filter { it.key.startsWith("berry-") }.entries.sortedByDescending { it.value }
    if (berries.sumOf { it.value } < Picnic.BERRIES || data.player.pokemon.none { it.inParty && it.partyId == partyId && it.friendship < FriendshipRules.MAX }) return false
    update { d ->
        var left = d.player.inventory
        var need = Picnic.BERRIES
        for ((id, n) in berries) { val take = minOf(n, need, left[id]); if (take > 0) left = left.remove(id, take); need -= take; if (need == 0) break }
        if (need > 0) return@update d
        val pokemon = d.player.pokemon.map { if (it.inParty && it.partyId == partyId) it.gainFriendship(FriendshipRules.Source.PICNIC) else it }
        d.copy(player = d.player.copy(inventory = left, pokemon = pokemon))
    }
    return true
}

fun GameStore.athlonStart(course: app.pokeplan.world.Course, entrants: List<String>, fed: Set<String> = emptySet(), seed: Long = nowMillis): Boolean = commit { d ->
    var bag = d.player.inventory
    val eaten = fed.filter { id ->
        val berry = bag.counts.entries.filter { it.key.startsWith("berry-") && it.value > 0 }.maxByOrNull { it.value }?.key
        if (berry == null || id !in entrants) false else { bag = bag.remove(berry, 1); true }
    }.toSet()
    val world = app.pokeplan.world.Pokeathlon.start(d.world, d.player.pokemon, course, entrants, seed, eaten)
    if (world == null) d to false else d.copy(player = d.player.copy(inventory = bag), world = world) to true
}

fun GameStore.athlonHeat(performance: Double, energy: List<Double>? = null): app.pokeplan.world.AthlonFinish? {
    val course = data.world.athlon?.course ?: return null
    val (next, finish) = app.pokeplan.world.Pokeathlon.heat(data.world, data.player.pokemon, performance, energy)
    if (finish == null) {
        update { it.copy(world = next) }
        return null
    }
    worldPay("World: Pokéathlon", "world:athlon:${course.name}:$nowMillis", "athlon:${course.name}", "athlon") { d ->
        val improved = (next.courseMedals[course.name] ?: 0) > (d.world.courseMedals[course.name] ?: 0)
        val bag = if (!improved) d.player.inventory else d.player.inventory
            .addCapped(Items.feathers.entries.first { it.value.label == course.stat }.key, 3).first
            .addCapped(Items.vitamins.entries.first { it.value.label == course.stat }.key, 1).first
        val after = d.copy(world = if (finish.celebi) next.award(ShopPrize.POWER) else next, player = d.player.copy(inventory = bag))
        if (finish.celebi) gameGrant(after, CELEBI, "World: Champion's relay", Origin.How.POKEATHLON) else after
    }
    return finish
}

private const val CELEBI = 251

fun GameStore.athlonJuice(course: app.pokeplan.world.Course, id: String): Boolean = commit { d ->
    val world = app.pokeplan.world.Pokeathlon.juice(d.world, course, id)
    if (world == null) d to false else d.copy(world = world) to true
}

fun GameStore.athlonChampion(entrants: List<String>): Boolean = commit { d ->
    val world = app.pokeplan.world.Pokeathlon.startChampion(d.world, d.player.pokemon, entrants, nowMillis)
    if (world == null) d to false else d.copy(world = world) to true
}

fun GameStore.athlonLeave() {
    update { it.copy(world = app.pokeplan.world.Pokeathlon.leave(it.world)) }
}

fun GameStore.worldPickTitle(id: String, title: String) {
    data.world.pickTitle(id, title)?.let { next -> update { it.copy(world = next) } }
}

private val SpeciesInfo.isLegend: Boolean get() = isLegendary || isMythical
