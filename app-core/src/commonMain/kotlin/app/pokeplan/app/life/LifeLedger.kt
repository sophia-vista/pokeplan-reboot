package app.pokeplan.app.life

import app.pokeplan.app.AppData
import app.pokeplan.app.Origin
import app.pokeplan.app.special.SpecialFinds
import app.pokeplan.core.life.Encounter
import app.pokeplan.core.life.FindPace
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.LifeWeight
import app.pokeplan.core.life.Methods
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.plan.Streaks
import app.pokeplan.plan.toLocalDateTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.random.Random

enum class LifeOrigin { TYPED, READ, BULK }

data class LifeEvent(
    val id: String,
    val module: LifeModule,
    val kind: String,
    val weight: LifeWeight,
    val doneAtMillis: Long,
    val ref: String = "",
    val origin: LifeOrigin = LifeOrigin.TYPED,
    val methodActions: Int = 0,
    val eggPoints: Int = 0,
    val method: PokemonMethod? = null,
)

internal data class ModuleLoop(val meterKey: String, val meterSize: Int, val eggOrigin: Origin.How, val methodOrigin: Origin.How, val logPrefix: String)

internal object ModuleLoops {
    private val loops = mapOf(
        LifeModule.CARE to ModuleLoop("care-egg-meter", RewardEngine.CARE_EGG_METER_SIZE, Origin.How.CARE_EGG, Origin.How.HONEY_TREE, "Care: "),
        LifeModule.HEAL to ModuleLoop("heal-egg-meter", RewardEngine.HEAL_EGG_METER_SIZE, Origin.How.FIELD_EGG, Origin.How.POKE_RADAR, "Heal: "),
        LifeModule.MINT to ModuleLoop("mint-egg-meter", RewardEngine.MINT_EGG_METER_SIZE, Origin.How.LEDGER_EGG, Origin.How.GIMMIGHOUL_COINS, "Mint: "),
        LifeModule.BASE to ModuleLoop("home-egg-meter", RewardEngine.HOME_EGG_METER_SIZE, Origin.How.HABITAT_EGG, Origin.How.SECRET_BASE, "Base: "),
        LifeModule.LINK to ModuleLoop("link-egg-meter", RewardEngine.LINK_EGG_METER_SIZE, Origin.How.POSTCARD_EGG, Origin.How.SNAP, "Link: "),
        LifeModule.PLAN to ModuleLoop("", RewardEngine.EGG_METER_SIZE, Origin.How.TASK_EGG, Origin.How.MYSTERY_GIFT, ""),
    )

    fun of(module: LifeModule): ModuleLoop = loops.getValue(module)

    fun originOf(method: PokemonMethod): Origin.How = when (method) {
        PokemonMethod.UNOWN -> Origin.How.UNOWN
        PokemonMethod.ROTOM -> Origin.How.ROTOM
        PokemonMethod.POKEBLOCK -> Origin.How.POKEBLOCK
        PokemonMethod.SAFARI_ZONE -> Origin.How.SAFARI_ZONE
        PokemonMethod.POKEMON_SLEEP -> Origin.How.POKEMON_SLEEP
        PokemonMethod.FISHING_ROD -> Origin.How.FISHING_ROD
        PokemonMethod.POKEMON_CENTER -> Origin.How.POKEMON_CENTER
        PokemonMethod.BILL_TRADE -> Origin.How.BILL_TRADE
        else -> of(method.module).methodOrigin
    }
}

object LifeLedger {
    const val DAYS_KEPT = 730

    fun gameDay(atMillis: Long, zone: TimeZone): LocalDate = Streaks.streakDay(atMillis.toLocalDateTime(zone))

    fun key(module: LifeModule, kind: String, weight: LifeWeight): String = "${module.id}:$kind:${weight.id}"

    fun lived(d: AppData, event: LifeEvent, zone: TimeZone): AppData {
        if (event.origin == LifeOrigin.BULK) return d
        val day = gameDay(event.doneAtMillis, zone)
        val key = key(event.module, event.kind, event.weight)
        val counts = d.lifeDays[day].orEmpty()
        var days = d.lifeDays + (day to counts + (key to (counts[key] ?: 0) + 1))
        if (days.size > DAYS_KEPT) days = days.entries.sortedBy { it.key }.takeLast(DAYS_KEPT).associate { it.key to it.value }
        return d.copy(activeDays = d.activeDays + day, lifeDays = days)
    }

    fun waiting(d: AppData, module: LifeModule): List<Encounter> = d.encounters.filter { it.method.module == module }

    fun progress(d: AppData, method: PokemonMethod): Int = d.methodProgress[method.name] ?: 0

    fun advance(d: AppData, method: PokemonMethod, added: Int, nowMillis: Long, rng: Random, bulk: Boolean = false, newId: () -> String): AppData {
        if (added <= 0 && progress(d, method) < method.needed) return d
        val key = "pace-${method.module.id}"
        val paced = if (bulk || method.module == LifeModule.PLAN) FindPace.Paced(added, d.counters[key] ?: 0) else FindPace.scale(method.module, added, d.counters[key] ?: 0)
        val step = Methods.advance(method, progress(d, method), paced.points, waiting(d, method.module).count { it.method != PokemonMethod.BILL_TRADE }, bulk)
        val region = if (method.module == LifeModule.PLAN) d.settings.region.open else method.module.region
        val opened = mutableListOf<Encounter>()
        var player = d.player
        repeat(step.opened) {
            val taken = (d.encounters + opened).filter { it.method == method }.flatMap { e -> e.options.map { it.formIdentifier } }.toSet()
            val found = Methods.openFound(player, method, region, newId(), nowMillis, rng, taken)
            player = found.state
            found.encounter?.let(opened::add)
        }
        val next = d.copy(player = player, methodProgress = d.methodProgress + (method.name to step.progress), encounters = d.encounters + opened, counters = d.counters + (key to paced.carry))
        return if (bulk) next else SpecialFinds.found(next, method.module, opened.size, rng)
    }

    fun offerTrade(d: AppData, id: String, nowMillis: Long, rng: Random): AppData {
        if (d.encounters.count { it.method == PokemonMethod.BILL_TRADE } >= Methods.MAX_WAITING) return d
        val offer = Methods.open(d.player, PokemonMethod.BILL_TRADE, LifeModule.MINT.region, id, nowMillis, rng) ?: return d
        return d.copy(encounters = d.encounters + offer)
    }
}
