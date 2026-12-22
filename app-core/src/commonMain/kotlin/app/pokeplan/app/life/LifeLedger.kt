package app.pokeplan.app.life

import app.pokeplan.app.AppData
import app.pokeplan.app.Origin
import app.pokeplan.core.life.Encounter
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

/** How an action reached the app: typed by the player, read from Health or a watch, or one row of a bulk import. */
enum class LifeOrigin { TYPED, READ, BULK }

/**
 * One paid life action, the same shape from every module (`POKEMON_ECOSYSTEM.md` 10.1A). It carries no title, name, amount,
 * health value or note text: only the module, what kind of thing it was, how big, and when it was done.
 */
data class LifeEvent(
    val id: String,
    val module: LifeModule,
    val kind: String,
    val weight: LifeWeight,
    val doneAtMillis: Long,
    val ref: String = "",
    val origin: LifeOrigin = LifeOrigin.TYPED,
    /** How many times this counts for the module's Pokémon method; 0 when the feature has no method yet. */
    val methodActions: Int = 0,
    /** Points on the module's egg meter, for features that have no method yet. */
    val eggPoints: Int = 0,
)

/** What still differs between modules in the app: where the egg meter is kept and what a find is called. */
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
}

/** The day book of life actions and the methods' progress: pure `AppData` in, `AppData` out. */
object LifeLedger {
    /** Two years of days are kept; a quest looks back only to when it was accepted. */
    const val DAYS_KEPT = 730

    /** The game day of a moment: it turns at 4:00 (owner, 22 December 2026), while records keep their calendar date. */
    fun gameDay(atMillis: Long, zone: TimeZone): LocalDate = Streaks.streakDay(atMillis.toLocalDateTime(zone))

    fun key(module: LifeModule, kind: String, weight: LifeWeight): String = "${module.id}:$kind:${weight.id}"

    /** Counts [event] on the day it was done and marks that day active. A bulk row counts for neither. */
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

    /** Adds [added] actions to [method] and opens the encounters that are due. */
    fun advance(d: AppData, method: PokemonMethod, added: Int, nowMillis: Long, rng: Random, bulk: Boolean = false, newId: () -> String): AppData {
        if (added <= 0 && progress(d, method) < method.needed) return d
        val step = Methods.advance(method, progress(d, method), added, waiting(d, method.module).size, bulk)
        val region = if (method.module == LifeModule.PLAN) d.settings.region.open else method.module.region
        val opened = List(step.opened) { Methods.open(d.player, method, region, newId(), nowMillis, rng) }.filterNotNull()
        return d.copy(methodProgress = d.methodProgress + (method.name to step.progress), encounters = d.encounters + opened)
    }
}
