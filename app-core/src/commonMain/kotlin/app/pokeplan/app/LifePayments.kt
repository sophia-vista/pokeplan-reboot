package app.pokeplan.app

import app.pokeplan.core.life.FindPace
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Region
import app.pokeplan.core.reward.KeptEvent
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
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.LifeWeight
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.app.life.LifeEvent
import app.pokeplan.app.life.LifeLedger
import app.pokeplan.app.life.LifeOrigin
import app.pokeplan.app.life.ModuleLoops
import app.pokeplan.app.special.SpecialFinds
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.plan.LinkKind
import app.pokeplan.plan.TaskState
import app.pokeplan.kit.newId
import app.pokeplan.core.reward.befriend
import app.pokeplan.core.reward.moduleEgg
import app.pokeplan.core.reward.care
import app.pokeplan.core.reward.heal
import app.pokeplan.core.reward.mint
import app.pokeplan.core.reward.OutbreakTier
import app.pokeplan.core.reward.safariVisit
import app.pokeplan.core.reward.base
import app.pokeplan.core.reward.kept
import app.pokeplan.core.reward.link
import app.pokeplan.app.GameStore.Companion.BASE_SOURCES
import app.pokeplan.app.GameStore.Companion.CARE_FRIEND_SOURCE
import app.pokeplan.app.GameStore.Companion.CARE_SOURCES
import app.pokeplan.app.GameStore.Companion.HEAL_PAID_KEPT
import app.pokeplan.app.GameStore.Companion.HEAL_SOURCES
import app.pokeplan.app.GameStore.Companion.HOME_PAID_KEPT
import app.pokeplan.app.GameStore.Companion.KEPT_PAID_KEPT
import app.pokeplan.app.GameStore.Companion.KEPT_SOURCES
import app.pokeplan.app.GameStore.Companion.LINK_PAID_KEPT
import app.pokeplan.app.GameStore.Companion.LINK_SOURCES
import app.pokeplan.app.GameStore.Companion.MINT_PAID_KEPT
import app.pokeplan.app.GameStore.Companion.MINT_SOURCES
import app.pokeplan.app.GameStore.Companion.MINT_TARGET_ID
import app.pokeplan.app.GameStore.Companion.SAFARI_SOURCE
import app.pokeplan.app.GameStore.Companion.WHENEVER_ID
import app.pokeplan.app.GameStore.Companion.keptKey
import app.pokeplan.app.plan.meetMiniQuest

private fun GameStore.settle(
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
    if (event.origin != LifeOrigin.BULK) next = SpecialFinds.found(next, event.module, hatched.size, rng)
    if (advanceMethod) next = LifeLedger.advance(next, event.method ?: PokemonMethod.of(event.module), event.methodActions, nowMillis, rng) { newId() }
    next = log(source, rewards, next, origin = Origin(loop.eggOrigin, event.module.region), help = outcome.helpFrom(d.player.lead(event.module.partyId)))
    return noted(d, next, event.id, event.module.id, event.ref, event.kind, event.doneAtMillis) to rewards
}

private fun GameStore.settleNow(module: LifeModule, kind: String, pay: (AppData) -> Pair<AppData, List<Reward>>?): List<Reward>? {
    val rewards = commit { d -> pay(d) ?: (d to null) }
    if (rewards != null) meetMiniQuest(module, kind)
    return rewards
}

internal fun GameStore.payCare(event: CareEvent): List<Reward>? {
    if (!earns(LifeModule.CARE)) return null
    val tally = Counters.care(event.kind)
    val day = streakDay
    val kind = event.kind.name.lowercase()
    if (event.kind == CareKind.PLAY) {
        return commit { d ->
            val n = tally.get(d.counters, day) + 1
            val outcome = RewardEngine.care(d.player, event, rng)
            noted(d, log(CARE_SOURCES.getValue(event.kind), outcome.rewards, d.copy(player = outcome.state, counters = tally.set(d.counters, day, n))), "care:$kind:${day.toEpochDays()}:$n", "CARE", "$kind:${day.toEpochDays()}", kind, event.nowMillis) to outcome.rewards
        }
    }
    return settleNow(LifeModule.CARE, kind) { d ->
        val n = tally.get(d.counters, day) + 1
        val outcome = RewardEngine.care(d.player, event, rng)
        val life = LifeEvent(
            "care:$kind:${day.toEpochDays()}:$n", LifeModule.CARE, kind, LifeWeight.of(event.kind), event.nowMillis, "$kind:${day.toEpochDays()}",
            methodActions = if (event.kind == CareKind.WEEKLY_RHYTHM) 0 else 1,
            method = if (event.kind == CareKind.ROUTINE) PokemonMethod.HONEY_TREE else PokemonMethod.HOT_SPRING,
        )
        val (next, rewards) = settle(d, life, CARE_SOURCES.getValue(event.kind), outcome) { it.copy(counters = tally.set(it.counters, day, n)) }
        val opened = if (event.kind == CareKind.WEEKLY_RHYTHM) withOutbreak(next, LifeModule.CARE, OutbreakTier.GREAT, "care:rhythm:${weekStart.toEpochDays()}") else next
        opened to rewards
    }
}

internal fun GameStore.payHeal(event: HealEvent): List<Reward>? {
    if (!earns(LifeModule.HEAL)) return null
    val tally = Counters.heal(event.kind)
    val day = streakDay
    fun spent(d: AppData) = event.id in d.healPaid || (event.kind == HealKind.PARTICIPATION && tally.get(d.counters, day) >= HealRules.PARTICIPATION_PAID_PER_DAY)
    if (spent(data)) return null
    val kind = event.kind.name.lowercase()
    return settleNow(LifeModule.HEAL, kind) { d ->
        if (spent(d)) return@settleNow null
        val paidToday = tally.get(d.counters, day)
        val outcome = RewardEngine.heal(d.player, event, rng)
        val life = LifeEvent(
            event.id, LifeModule.HEAL, kind, LifeWeight.of(event.kind), event.doneAtMillis ?: event.nowMillis, event.ref,
            methodActions = if (event.kind == HealKind.ACTIVITY || event.kind == HealKind.STEPS) 1 else 0, eggPoints = RewardEngine.HEAL_EGG_POINTS.getValue(event.kind),
            method = PokemonMethod.SAFARI_ZONE.takeIf { event.kind == HealKind.STEPS },
        )
        settle(d, life, HEAL_SOURCES.getValue(event.kind), outcome) {
            it.copy(counters = tally.set(it.counters, day, paidToday + 1), healPaid = (it.healPaid + event.id).takeLast(HEAL_PAID_KEPT))
        }
    }
}

private fun onceEver(id: String) = id.startsWith(MINT_TARGET_ID) || id.endsWith(WHENEVER_ID)

private fun paidWith(paid: List<String>, id: String, kept: Int): List<String> {
    val all = paid + id
    return all.dropLast(kept).filter(::onceEver) + all.takeLast(kept)
}

internal fun GameStore.payMintAll(events: List<MintEvent>): List<Reward>? {
    if (!earns(LifeModule.MINT)) return null
    fun unpaid(d: AppData) = events.distinctBy { it.id }.filter { it.id !in d.mintPaid }
    if (unpaid(data).isEmpty()) return null
    val (fresh, paid) = commit { start ->
        val fresh = unpaid(start)
        val paid = mutableListOf<Reward>()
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
                it.copy(counters = tally.set(it.counters, period, tally.get(it.counters, period) + 1), mintPaid = paidWith(it.mintPaid, event.id, MINT_PAID_KEPT))
            }
            val tier = when (event.kind) { MintKind.RECONCILED -> OutbreakTier.GOOD; MintKind.REVIEW, MintKind.TARGET -> OutbreakTier.GREAT; MintKind.LOGGED -> null }
            d = if (tier == null) next else withOutbreak(next, LifeModule.MINT, tier, event.id)
            paid += rewards
        }
        val rows = fresh.count { it.bulk && it.kind == MintKind.LOGGED }
        var next = if (rows > 0) LifeLedger.advance(d, PokemonMethod.GIMMIGHOUL_COINS, rows, nowMillis, rng, bulk = true) { newId() } else d
        if (rows > 0 && (next.encounters.size > start.encounters.size || next.player.pokemon.size > start.player.pokemon.size)) next = SpecialFinds.found(next, LifeModule.MINT, 1, rng)
        next to (fresh to paid.toList())
    }
    if (fresh.isEmpty()) return null
    fresh.filterNot { it.bulk }.map { it.kind }.distinct().forEach { meetMiniQuest(LifeModule.MINT, it.name.lowercase()) }
    return paid
}

internal fun GameStore.payBase(event: BaseEvent): List<Reward>? {
    if (!earns(LifeModule.BASE) || event.id in data.basePaid) return null
    val tally = Counters.base(event.kind)
    val day = streakDay
    val kind = event.kind.name.lowercase()
    return settleNow(LifeModule.BASE, kind) { d ->
        if (event.id in d.basePaid) return@settleNow null
        val outcome = RewardEngine.base(d.player, event, rng)
        val life = LifeEvent(
            event.id, LifeModule.BASE, kind, LifeWeight.of(event.kind), event.nowMillis, event.ref,
            methodActions = 1, eggPoints = RewardEngine.HOME_EGG_POINTS.getValue(event.kind),
            method = PokemonMethod.ROTOM.takeIf { event.kind == BaseKind.MAINTENANCE },
        )
        val (next, rewards) = settle(d, life, BASE_SOURCES.getValue(event.kind), outcome) {
            it.copy(
                counters = tally.set(it.counters, day, tally.get(it.counters, day) + 1) +
                    (Counters.HOUSE_POINTS to (it.counters[Counters.HOUSE_POINTS] ?: 0) + if (event.kind == BaseKind.CHORE) House.CHORE_POINTS else House.UPKEEP_POINTS),
                basePaid = paidWith(it.basePaid, event.id, HOME_PAID_KEPT),
            )
        }
        val oneOff = event.id.endsWith(":${event.ref}")
        val key = if (oneOff) "home:upkeep:${day.toEpochDays()}" else event.id
        val opened = if (event.kind == BaseKind.MAINTENANCE) withOutbreak(next, LifeModule.BASE, OutbreakTier.GOOD, key) else next
        opened to rewards
    }
}

internal fun GameStore.payLink(event: LinkEvent): List<Reward>? {
    if (!earns(LifeModule.LINK)) return null
    fun spent(d: AppData) = event.id in d.linkPaid ||
        (event.kind == LinkMoment.FOLLOW_UP && d.tasks.any { it.link?.kind == LinkKind.LINK_FOLLOW_UP && it.link?.ref == event.ref && (it.state != TaskState.DELETED || it.paid) })
    if (spent(data)) return null
    val kind = event.kind.name.lowercase()
    return settleNow(LifeModule.LINK, kind) { d ->
        if (spent(d)) return@settleNow null
        val outcome = RewardEngine.link(d.player, event, rng)
        val life = LifeEvent(
            event.id, LifeModule.LINK, kind, LifeWeight.of(event.kind), event.nowMillis, event.ref,
            methodActions = if (event.kind == LinkMoment.FOLLOW_UP) 0 else 1, eggPoints = RewardEngine.LINK_EGG_POINTS.getValue(event.kind),
        )
        val (settled, rewards) = settle(d, life, LINK_SOURCES.getValue(event.kind), outcome) { it.copy(linkPaid = (it.linkPaid + event.id).takeLast(LINK_PAID_KEPT)) }
        val next = when {
            event.kind != LinkMoment.FOLLOW_UP -> SpecialFinds.points(settled, SpecialFinds.PAST, 1, rng)
            event.plannedAhead -> SpecialFinds.points(settled, SpecialFinds.FUTURE, 1, rng)
            else -> settled
        }
        val opened = if (event.kind == LinkMoment.FOLLOW_UP && event.plannedAhead) withOutbreak(next, LifeModule.LINK, OutbreakTier.GOOD, event.id) else next
        opened to rewards
    }
}

internal fun GameStore.payKept(event: KeptEvent): List<Reward>? {
    if (!data.onboarded) return null
    val module = LifeModule.of(event.module)
    if (module != null && !earns(module)) return null
    var paid: List<Reward>? = null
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

internal fun GameStore.paySafari(event: SafariEvent): List<Reward>? {
    if (!earns(LifeModule.LINK) || event.id in data.linkPaid) return null
    return commit { d ->
        val outcome = if (event.id in d.linkPaid) null else RewardEngine.safariVisit(d.player, event, newId(), rng)
        if (outcome == null) d to null
        else noted(d, log(SAFARI_SOURCE, outcome.rewards, d.copy(player = outcome.state, linkPaid = (d.linkPaid + event.id).takeLast(LINK_PAID_KEPT)), origin = Origin(Origin.How.SAFARI, Region.LINK)), event.id, event.module, event.ref, "safari", event.nowMillis) to outcome.rewards
    }
}

internal fun GameStore.payBefriend(event: BefriendEvent): List<Reward>? {
    if (!earns(LifeModule.CARE)) return null
    return commit { d ->
        val outcome = RewardEngine.befriend(d.player, event, rng)
        noted(d, log(CARE_FRIEND_SOURCE, outcome.rewards, d.copy(player = outcome.state),
            origin = Origin(Origin.How.BEFRIENDED, Region.CARE, visitor = visitorOrigin(event, outcome.rewards))), "care:befriend:${event.newPokemonId}", "CARE", event.visitorId.ifEmpty { event.newPokemonId }, "befriend", event.nowMillis) to outcome.rewards
    }
}

private fun GameStore.visitorOrigin(event: BefriendEvent, rewards: List<Reward>): VisitorOrigin? {
    if (event.visitorId.isEmpty() || rewards.none { it is Reward.Hatched }) return null
    val name = Dex.species(event.speciesId).name
    return VisitorOrigin(event.speciesId, event.visitorId, today.toEpochDays(), emptyList(), "$name came to stay after a visit to Care.")
}
