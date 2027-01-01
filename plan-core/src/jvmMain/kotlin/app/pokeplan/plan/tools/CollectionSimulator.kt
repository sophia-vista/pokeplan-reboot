package app.pokeplan.plan.tools

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormKind
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.Rarity
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.Methods
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.ActiveLure
import app.pokeplan.core.pokemon.LureKind
import app.pokeplan.core.pokemon.Lures
import app.pokeplan.core.pokemon.CollectionNeeds
import app.pokeplan.core.pokemon.CollectionRules
import app.pokeplan.core.pokemon.CollectionSlots
import app.pokeplan.core.pokemon.FormRoute
import app.pokeplan.core.pokemon.FormRoutes
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.Shiny
import app.pokeplan.core.dex.HatchRules
import app.pokeplan.core.dex.Egg
import app.pokeplan.core.reward.OutbreakOption
import app.pokeplan.core.reward.OutbreakTier
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.core.reward.outbreakOptions
import app.pokeplan.core.special.SpecialMeetings
import app.pokeplan.core.special.SpecialWays
import java.io.File
import kotlin.random.Random

private const val COLLECTION_SEEDS = 5
private const val MAX_DAYS = 365 * 8
private const val OUTBREAKS_PER_WEEK = 2
private const val METHOD_EVERY = 5
private const val EIGHTEEN_MONTHS = 547
private const val REGIONAL_SHARE = 0.07
private const val WORLD_MINUTES = 60

private class SpecialWay(val name: String, val species: Int, val activeDaysPerMeeting: Double, val chance: (Int) -> Double = SpecialMeetings::shinyChance)

private const val FINDS_A_DAY = 30.0
private const val MODULE_FINDS_A_DAY = 5.0
private const val PAST_POINTS_A_DAY = 0.83
private const val FUTURE_POINTS_A_DAY = 0.5
private const val GIFTS_A_DAY = 0.5
private const val ACTIVE_SHARE = 6.0 / 7.0

private fun keyWay(module: LifeModule): SpecialWay {
    val items = SpecialWays.keyItems.count { it.module == module }
    return SpecialWay("Key items, ${SpecialWays.KEY_ITEM_FINDS} finds, ${module.label}", items, SpecialWays.KEY_ITEM_FINDS / MODULE_FINDS_A_DAY)
}

private val SPECIAL_WAYS = listOf(
    SpecialWay("WORLD quests and Guardians (assumed)", SpecialWays.world.size, 3.0, SpecialMeetings::worldShinyChance),
    SpecialWay("Roamers, ${SpecialWays.ROAM_SIGHTINGS} sightings of ${SpecialWays.ROAM_FINDS} finds", SpecialWays.roamers.size, SpecialWays.ROAM_SIGHTINGS * SpecialWays.ROAM_FINDS / MODULE_FINDS_A_DAY),
    SpecialWay("Sealed ruins, ${SpecialWays.SEALS} seals of ${SpecialWays.SEAL_FINDS} finds", SpecialWays.ruins.sumOf { it.speciesIds.size }, SpecialWays.SEALS * SpecialWays.SEAL_FINDS / FINDS_A_DAY),
    SpecialWay("Complete the set (assumed)", SpecialWays.sets.size, 10.0),
    SpecialWay("Max Lair, ${SpecialWays.LAIR_RETURN_DAYS} day return", SpecialWays.lair.size, SpecialWays.LAIR_RETURN_DAYS * ACTIVE_SHARE + 1),
) + LifeModule.entries.filter { m -> SpecialWays.keyItems.any { it.module == m } }.map(::keyWay) + listOf(
    SpecialWay("WORLD invitations, every ${SpecialWays.INVITATION_DAYS} days", SpecialWays.invitations.size, SpecialWays.INVITATION_DAYS * ACTIVE_SHARE),
    SpecialWay("Ultra Wormholes, ${SpecialWays.WORMHOLE_FINDS} finds", SpecialWays.wormholes.size, SpecialWays.WORMHOLE_FINDS / FINDS_A_DAY),
    SpecialWay("Past, ${SpecialWays.PAST_POINTS} points", SpecialWays.past.size, SpecialWays.PAST_POINTS / PAST_POINTS_A_DAY),
    SpecialWay("Future, ${SpecialWays.FUTURE_POINTS} points", SpecialWays.future.size, SpecialWays.FUTURE_POINTS / FUTURE_POINTS_A_DAY),
    SpecialWay("Mystery Gift, every ${SpecialWays.GIFT_EVERY}th", SpecialWays.gifts.size, SpecialWays.GIFT_EVERY / GIFTS_A_DAY),
    SpecialWay("Master contest ribbons (assumed)", 1, 60.0),
    SpecialWay("Milestones, ${SpecialWays.MILESTONE_FINDS} finds", SpecialWays.milestones.size, SpecialWays.MILESTONE_FINDS / (MODULE_FINDS_A_DAY * SpecialWays.milestones.size)),
    SpecialWay("Evolves from one above (assumed)", SpecialWays.evolutions.size, 10.0),
    SpecialWay("Galarian birds (assumed)", 3, 10.0, SpecialMeetings::worldShinyChance),
)

private class CollectionProfile(val name: String, val modules: List<LifeModule>, val finds: Int, val regionLures: Boolean = false)

private val COLLECTION_PROFILES = listOf(
    CollectionProfile("6 modules, 5 finds a day each", LifeModule.entries, 5),
    CollectionProfile("6 modules, 3 finds a day each", LifeModule.entries, 3),
    CollectionProfile("3 modules, 5 finds a day each", LifeModule.entries.take(3), 5),
    CollectionProfile("3 modules, 5 finds a day each, always a region Lure", LifeModule.entries.take(3), 5, regionLures = true),
)

private class Extra(val speciesId: Int, val form: String, val from: Int)

private val allRegionalForms: List<Extra> = Dex.forms.filter { it.kind == FormKind.REGIONAL && !Dex.species(it.speciesId).isSpecial }
    .map { Extra(it.speciesId, it.identifier, Dex.species(it.speciesId).evolvesFrom ?: it.speciesId) }

private val regionalForms: List<Extra> = allRegionalForms.filter { it.from == it.speciesId }

private val evolvedRegionalForms: List<Extra> = allRegionalForms - regionalForms.toSet()

private val evolutionForms: List<Extra> = Dex.forms.filter { it.kind == FormKind.ALTERNATE && FormRoutes.route(it) == FormRoute.EVOLUTION && !Dex.species(it.speciesId).isSpecial }
    .map { Extra(it.speciesId, it.identifier, Dex.species(it.speciesId).evolvesFrom ?: it.speciesId) }

private val hatchSpecies: List<Int> = Dex.species.filter { !it.isSpecial }.map { it.id }

private val specialCount = SPECIAL_WAYS.sumOf { it.species }

private val ordinaryTotal = hatchSpecies.sumOf { CollectionSlots.of(it).ordinaryTotal } + allRegionalForms.size + evolutionForms.size + specialCount

private val shinyTotal = hatchSpecies.sumOf { CollectionSlots.of(it).shinyTotal } + allRegionalForms.size + evolutionForms.size + specialCount

private val SHARE_MARKS = listOf(50, 90, 95, 100)

private class CollectionRun(private val profile: CollectionProfile, seed: Int, private val evolveSpares: Boolean) {
    private val rng = Random(seed)
    private val since = HashMap<Int, Int>()
    private val needs = CollectionNeeds(since)
    private var ordinary = 0
    private var shiny = 0
    var shinies = 0
        private set
    val ordinaryAt = HashMap<Int, Int>()
    val shinyAt = HashMap<Int, Int>()
    val wayDone = HashMap<String, Int>()
    private val openRegional = listOf(regionalForms.toMutableList(), regionalForms.toMutableList())
    private val openEvolution = listOf((evolutionForms + evolvedRegionalForms).toMutableList(), (evolutionForms + evolvedRegionalForms).toMutableList())
    private val special = SPECIAL_WAYS.map { way -> Array(2) { BooleanArray(way.species) } }
    private val specialMet = SPECIAL_WAYS.map { IntArray(it.species) }
    private val progress = DoubleArray(SPECIAL_WAYS.size)
    private val specialSince = SPECIAL_WAYS.map { IntArray(it.species) }
    var days = 0
        private set

    private val successors: Map<Int, List<Int>> = hatchSpecies.filter { Dex.species(it).evolvesFrom != null }.groupBy { Dex.species(it).evolvesFrom!! }

    fun play(): CollectionRun {
        var active = 0
        var day = 0
        while (day < MAX_DAYS && shinyAt[100] == null) {
            day++
            if (day % 7 == 0) continue
            active++
            if (profile.regionLures) picked = mapOf(LureKind.REGION to ActiveLure(LureKind.REGION, neediestRegion().name))
            for (module in profile.modules) repeat(profile.finds) { i -> moduleFind(module, i) }
            if (active % (6 / OUTBREAKS_PER_WEEK) == 0) outbreak(profile.modules[rng.nextInt(profile.modules.size)])
            worldFind()
            specialDay(day)
            mark(ordinaryAt, ordinary, ordinaryTotal, day)
            mark(shinyAt, shiny, shinyTotal, day)
        }
        days = day
        return this
    }

    private var picked: Map<LureKind, ActiveLure> = emptyMap()

    private fun neediestRegion(): Region = Lures.regions.maxBy { region -> Dex.regionDex(region).count { !it.isSpecial && needs.missing(it.id, true) } }

    private fun mark(at: HashMap<Int, Int>, have: Int, total: Int, day: Int) {
        for (m in SHARE_MARKS) if (m !in at && have * 100 >= total * m) at[m] = day
    }

    private fun moduleFind(module: LifeModule, index: Int) {
        if (index % METHOD_EVERY == METHOD_EVERY - 1) {
            take(Methods.options(needs, PokemonMethod.of(module), module.region, rng, picked), 1.0)
            return
        }
        join(Lures.roll(picked, module.region, Egg.rates(RewardEngine.TASK_EGG_MINUTES, false).weights, rng, needs).option, 1.0)
    }

    private fun outbreak(module: LifeModule) {
        val tier = if (rng.nextInt(4) == 0) OutbreakTier.GREAT else OutbreakTier.GOOD
        take(RewardEngine.outbreakOptions(needs, module.region, tier, rng, picked), tier.shinyRolls.toDouble())
    }

    private fun take(options: List<OutbreakOption>, shinyRolls: Double) {
        val best = options.maxByOrNull { (if (needs.missing(it.speciesId, false)) 2 else 0) + (if (needs.missing(it.speciesId, true)) 1 else 0) } ?: return
        join(HatchOption(best.speciesId, best.formIdentifier), shinyRolls)
    }

    private fun join(option: HatchOption, shinyRolls: Double, minutes: Int = RewardEngine.TASK_EGG_MINUTES) {
        val p = Hatching.create("sim", option, OwnedPokemon.PARTY_SIZE, 0, minutes, rng, shinyRolls, needs)
        val before = needs.filled(p.speciesId, p.isShiny)
        needs.add(p)
        val gained = needs.filled(p.speciesId, p.isShiny) - before
        count(gained, p.isShiny)
        if (p.isShiny) {
            shinies++
            since.remove(p.speciesId)
        } else {
            since[p.speciesId] = (since[p.speciesId] ?: 0) + 1
        }
        if (gained == 0) spare(p.speciesId, p.isShiny)
    }

    private fun count(gained: Int, isShiny: Boolean) {
        if (isShiny) shiny += gained else ordinary += gained
    }

    private fun spare(speciesId: Int, isShiny: Boolean) {
        val colour = if (isShiny) 1 else 0
        val form = openEvolution[colour].firstOrNull { it.from == speciesId }
        if (form != null) {
            openEvolution[colour].remove(form)
            count(1, isShiny)
            return
        }
        if (!evolveSpares) return
        val next = successors[speciesId]?.firstOrNull { needs.missing(it, isShiny) } ?: return
        val before = needs.filled(next, isShiny)
        needs.add(next, Dex.defaultForm(next).identifier, null, false, isShiny)
        count(needs.filled(next, isShiny) - before, isShiny)
    }

    private fun worldFind() {
        if (rng.nextDouble() >= REGIONAL_SHARE) {
            val species = hatchSpecies[rng.nextInt(hatchSpecies.size)]
            join(HatchOption(species, Dex.defaultForm(species).identifier), 1.0, WORLD_MINUTES)
            return
        }
        val pick = openRegional[0].ifEmpty { openRegional[1] }.ifEmpty { regionalForms }.random(rng)
        val isShiny = Shiny.roll(rng, WORLD_MINUTES, growth = needs.formGrowth(pick.speciesId, pick.form))
        if (openRegional[if (isShiny) 1 else 0].remove(pick)) count(1, isShiny)
        if (isShiny) {
            shinies++
            needs.add(pick.speciesId, pick.form, null, false, true)
            since.remove(pick.speciesId)
        } else {
            since[pick.speciesId] = (since[pick.speciesId] ?: 0) + 1
        }
    }

    private fun specialDay(day: Int) {
        val share = profile.modules.size * profile.finds / 30.0
        SPECIAL_WAYS.forEachIndexed { w, way ->
            if (way.name in wayDone) return@forEachIndexed
            progress[w] += share / way.activeDaysPerMeeting
            while (progress[w] >= 1.0) {
                progress[w] -= 1.0
                meet(w)
            }
            if (special[w].all { colour -> colour.all { it } }) wayDone[way.name] = day
        }
    }

    private fun meet(w: Int) {
        val (have, shinyHave) = special[w]
        val target = have.indexOfFirst { !it }.takeIf { it >= 0 } ?: shinyHave.indexOfFirst { !it }.takeIf { it >= 0 } ?: return
        specialMet[w][target]++
        val isShiny = rng.nextDouble() < SPECIAL_WAYS[w].chance(specialSince[w][target])
        if (isShiny) {
            shinies++
            specialSince[w][target] = 0
            if (!shinyHave[target]) count(1, true)
            shinyHave[target] = true
        } else {
            specialSince[w][target]++
            if (!have[target]) count(1, false)
            have[target] = true
        }
    }

    fun openOrdinary(): String = "regional ${openRegional[0].size}, by evolution ${openEvolution[0].map { it.form }}, hatch ${hatchSpecies.filter { needs.missing(it, false) }.map { Dex.species(it).name }}, special ${specialCount - special.sumOf { way -> way[0].count { it } }}"

    fun missingByRarity(): String = Rarity.entries.joinToString(", ") { r ->
        "${r.label} ${hatchSpecies.count { HatchRules.rarity(it) == r && needs.missing(it, true) }}"
    }
}

private fun yearsTo(days: List<Int?>): String =
    if (days.any { it == null }) "never in 8 y" else "%.2f y".format(days.filterNotNull().average() / 365.0)

fun main(args: Array<String>) {
    val out = StringBuilder()
    fun line(text: String = "") {
        out.appendLine(text)
        println(text)
    }
    line("# Collection simulation")
    line()
    line("$ordinaryTotal ordinary and $shinyTotal shiny slots, of them $specialCount special species. Regional ${allRegionalForms.size} (${regionalForms.size} from WORLD finds), by evolution ${evolutionForms.size}.")
    line("Divisors: ${Rarity.entries.joinToString(", ") { "${it.label} ${CollectionRules.divisor(it)}" }}. Missing weight ${CollectionRules.MISSING_WEIGHT}.")
    line("6 of 7 days active, $COLLECTION_SEEDS seeds, one WORLD find a day (${(REGIONAL_SHARE * 100).toInt()}% of them a regional form, missing ones first), $OUTBREAKS_PER_WEEK outbreaks a week, one find in $METHOD_EVERY is the module's method. Special ways use the real thresholds. Lures only where a profile says so (a common region Lure for the region with most shinies missing), no perks.")
    for (profile in COLLECTION_PROFILES) for (evolve in listOf(false, true)) {
        val runs = (1..COLLECTION_SEEDS).map { CollectionRun(profile, it, evolve).play() }
        line()
        line("## ${profile.name}${if (evolve) ", spare Pokémon evolved" else ""}")
        line()
        line("| Share | Ordinary | Shiny |")
        line("|---|---|---|")
        for (m in SHARE_MARKS) line("| $m% | ${yearsTo(runs.map { it.ordinaryAt[m] })} | ${yearsTo(runs.map { it.shinyAt[m] })} |")
        line()
        line("Shinies a year: ${runs.map { it.shinies * 365.0 / it.days }.average().toInt()}. Species still short of a shiny at the end of seed 1: ${runs.first().missingByRarity()}.")
        if (profile.modules.size == 6 && profile.finds == 5 && !evolve) {
            line()
            line("| Special way (stand-in) | Days to finish | Inside 18 months |")
            line("|---|---|---|")
            for (way in SPECIAL_WAYS) {
                val days = runs.map { it.wayDone[way.name] }
                val average = if (days.any { it == null }) null else days.filterNotNull().average().toInt()
                line("| ${way.name} | ${average ?: "not finished"} | ${if (average != null && average <= EIGHTEEN_MONTHS) "yes" else "no"} |")
            }
        }
    }
    val left = CollectionRun(COLLECTION_PROFILES.first(), 1, true).play()
    line()
    line("Ordinary slots still open in seed 1: ${left.openOrdinary()}.")
    File(args.first()).writeText(out.toString())
}
