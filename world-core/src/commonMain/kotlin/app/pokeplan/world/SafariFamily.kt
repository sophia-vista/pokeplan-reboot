package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormInfo
import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
data class SafariAnimal(
    val species: Int,
    val shiny: Boolean = false,
    val founder: Boolean = false,
    val available: Boolean = false,
    val happyMillis: Long = 0,
    val eggMillis: Long? = null,
    val form: String? = null,
) {
    val look: FormInfo get() = form?.let(Dex::form) ?: Dex.defaultForm(species)
    val name: String get() = if (form == null) Dex.species(species).name else look.name
    val special: Boolean get() = !founder && (shiny || form != null)
}

@Serializable
data class SafariFamily(
    val animals: List<SafariAnimal>,
    val fed: Int = 3,
    val clean: Int = 3,
    val cared: Int = 3,
    val enriched: Int = 3,
    val careMillis: Long = 0,
    val breedingMillis: Long = 0,
    val litters: Int = 0,
)

enum class SafariCare(val worker: SafariWorker) {
    FEED(SafariWorker.CHANSEY), CLEAN(SafariWorker.MACHOP), CARE(SafariWorker.CHANSEY), ENRICH(SafariWorker.GROWLITHE),
}

data class SafariConversion(
    val park: SafariPark,
    val day: SafariDay?,
    val families: Map<Int, SafariFamily>,
)

object SafariFamilies {
    private val VISITORS = mapOf(
        27 to listOf("sandshrew-alola"), 37 to listOf("vulpix-alola"), 102 to listOf("exeggutor-alola"), 104 to listOf("marowak-alola"),
        77 to listOf("ponyta-galar"), 79 to listOf("slowpoke-galar"),
        128 to listOf("tauros-paldea-combat-breed", "tauros-paldea-blaze-breed", "tauros-paldea-aqua-breed"),
    )
    const val VISITOR_PRICE = 20_000
    const val MOST = 10
    const val SHINY_ODDS = 100

    private fun region(form: String): String = form.substringAfter('-')

    private fun evolved(form: String, to: Int): FormInfo? = Dex.form("${Dex.species(to).identifier}-${region(form)}")

    private val guideForms by lazy {
        VISITORS.values.flatten().mapNotNull(Dex::form).flatMap { form -> listOf(form) + Dex.evolutionsFrom(form.speciesId).mapNotNull { evolved(form.identifier, it.to) } }.associateBy { it.id }
    }

    fun guideName(id: Int): String = guideForms[id]?.name ?: Dex.species(id).name

    fun regional(family: SafariFamily): Boolean = family.animals.firstOrNull()?.let { Dex.lineRoot(it.species) in VISITORS } ?: false

    fun visitors(family: SafariFamily): List<FormInfo> {
        val first = family.animals.firstOrNull() ?: return emptyList()
        return VISITORS[Dex.lineRoot(first.species)].orEmpty()
            .filter { wanted -> family.animals.none { it.form?.let(::region) == region(wanted) } }.mapNotNull(Dex::form)
    }

    fun canWelcome(family: SafariFamily, level: Int, form: String): Boolean =
        level >= Safari.LEVEL_MOST && family.animals.size < MOST && visitors(family).any { it.identifier == form }

    fun welcome(family: SafariFamily, level: Int, form: String): SafariFamily =
        if (!canWelcome(family, level, form)) family else family.copy(animals = family.animals + SafariAnimal(Dex.form(form)!!.speciesId, form = form))

    fun stages(animal: SafariAnimal): List<Int> =
        Dex.evolutionsFrom(animal.species).map { it.to }.distinct().filter { animal.form == null || evolved(animal.form, it) != null }

    val guideSpecies by lazy {
        buildSet {
            for (resident in SafariResident.entries) {
                add(Dex.lineRoot(resident.species))
                Dex.lineEvolutions(resident.species).forEach { add(it.to) }
            }
            add(Safari.MEW_SPECIES)
            addAll(guideForms.keys)
        }
    }

    fun missing(family: SafariFamily): Int? {
        val here = family.animals.filter { it.form == null }.map { it.species }.toSet()
        fun walk(species: Int): Int? {
            if (species !in here) return species
            val next = Dex.evolutionsFrom(species).map { walk(it.to) }
            return if (null in next) null else next.firstOrNull()
        }
        return here.firstOrNull()?.let { walk(Dex.lineRoot(it)) }
    }

    fun complete(family: SafariFamily): Boolean = family.animals.isNotEmpty() && missing(family) == null

    fun roster(family: SafariFamily?) = family?.animals?.map { it.copy(happyMillis = 0, eggMillis = null) }

    fun record(park: SafariPark, families: Map<Int, SafariFamily>): SafariPark {
        val seen = park.discovered.toMutableSet()
        if (park.mew) seen.add(Safari.MEW_SPECIES)
        park.team.mapTo(seen) { it.species }
        families.values.forEach { family -> family.animals.mapTo(seen) { if (it.form == null) it.species else it.look.id } }
        val homes = families.entries.mapNotNull { (plot, family) -> park.plots[plot]?.resident?.let { it to family } }
        val whole = park.whole - homes.map { it.first }.toSet() + homes.filter { SafariComforts.whole(it.second) }.map { it.first }
        return if (seen.size == park.discovered.size && whole == park.whole) park else park.copy(discovered = seen, whole = whole)
    }

    const val CARE_INTERVAL = 10 * 60_000L
    const val BREEDING_INTERVAL = 5 * 60_000L
    const val EVOLUTION_INTERVAL = 30 * 60_000L
    const val CARE_MAX = 3
    const val CARE_GOOD = 2

    fun fromPark(park: SafariPark, plot: Int): SafariFamily? {
        val resident = park.plots[plot]?.resident ?: return null
        return SafariFamily(listOf(SafariAnimal(Safari.species(park, resident), resident in park.shiny, founder = true)))
    }

    fun convert(park: SafariPark, day: SafariDay?, week: Long, date: Long): SafariConversion? {
        if (day != null && day.books == null && day.day != park.day) return null
        val (settledPark, settledDay) = if (day != null && day.books == null) {
            Safari.close(park, day.copy(millis = Safari.OPEN_MILLIS), week, date)
        } else {
            park to day
        }
        val families = settledPark.plots.keys.mapNotNull { plot -> fromPark(settledPark, plot)?.let { plot to it } }.toMap()
        return SafariConversion(record(settledPark, families), settledDay, families)
    }

    fun capacity(level: Int): Int = when {
        level <= 0 -> 3
        level == 1 -> 5
        else -> 8
    }

    private fun alike(a: SafariAnimal, b: SafariAnimal): Boolean = !a.special && !b.special && a.species == b.species && a.shiny == b.shiny

    fun faces(family: SafariFamily): List<Pair<SafariAnimal, Int>> = family.animals
        .filterIndexed { i, animal -> family.animals.take(i).none { alike(it, animal) } }
        .map { animal -> animal to if (animal.special) 1 else family.animals.count { alike(it, animal) } }

    fun most(level: Int): Int = if (level >= Safari.LEVEL_MOST) MOST else capacity(level)

    private fun canBear(family: SafariFamily, level: Int, shiny: Boolean): Boolean {
        val kept = if (level >= Safari.LEVEL_MOST && regional(family) && family.animals.none { it.form != null }) 1 else 0
        return family.animals.size < most(level) - kept && (shiny || family.animals.count { !it.special } < capacity(level))
    }

    fun breeds(family: SafariFamily, level: Int, active: Boolean): Boolean =
        family.animals.isNotEmpty() && (canBear(family, level, false) || active && canBear(family, level, true))

    fun addOffspring(family: SafariFamily, level: Int, shiny: Boolean = false): SafariFamily {
        val first = family.animals.firstOrNull() ?: return family
        if (!canBear(family, level, shiny)) return family
        return family.copy(animals = family.animals + SafariAnimal(Dex.lineRoot(first.species), shiny = shiny))
    }

    private fun bear(family: SafariFamily, level: Int, seed: Long): SafariFamily {
        val litter = family.litters + 1
        val shiny = Random(seed * 1_000_003 + Dex.lineRoot(family.animals.first().species) * 7_919L + litter).nextInt(SHINY_ODDS) == 0
        return addOffspring(family, level, shiny).copy(breedingMillis = 0, litters = litter)
    }

    fun tend(family: SafariFamily, care: SafariCare): SafariFamily = when (care) {
        SafariCare.FEED -> family.copy(fed = CARE_MAX)
        SafariCare.CLEAN -> family.copy(clean = CARE_MAX)
        SafariCare.CARE -> family.copy(cared = CARE_MAX)
        SafariCare.ENRICH -> family.copy(enriched = CARE_MAX)
    }

    fun evolve(family: SafariFamily, index: Int, species: Int): SafariFamily {
        val animal = family.animals.getOrNull(index) ?: return family
        if (animal.happyMillis < EVOLUTION_INTERVAL || species !in stages(animal)) return family
        return safeOffers(family.copy(animals = family.animals.mapIndexed { i, it ->
            if (i == index) it.copy(species = species, form = it.form?.let { form -> evolved(form, species)?.identifier }, available = false, happyMillis = 0, eggMillis = it.eggMillis?.let { 0L }) else it
        }))
    }

    internal fun automate(family: SafariFamily, automatic: Set<SafariCare>): SafariFamily {
        var state = family
        if (SafariCare.FEED in automatic && state.fed < CARE_GOOD) state = tend(state, SafariCare.FEED)
        if (SafariCare.CLEAN in automatic && state.clean < CARE_GOOD) state = tend(state, SafariCare.CLEAN)
        if (SafariCare.CARE in automatic && state.cared < CARE_GOOD) state = tend(state, SafariCare.CARE)
        if (SafariCare.ENRICH in automatic && state.enriched < CARE_GOOD) state = tend(state, SafariCare.ENRICH)
        return state
    }

    fun eggProgress(animal: SafariAnimal): Long = minOf(animal.eggMillis ?: animal.happyMillis, SafariContinuous.EGG_CARE_MILLIS)

    fun advance(family: SafariFamily, level: Int, millis: Long, active: Boolean, automatic: Set<SafariCare> = emptySet(), countsForEgg: Boolean = active, seed: Long = 0, birthMillis: Long = BREEDING_INTERVAL): SafariFamily {
        if (!active || millis <= 0) return family
        var state = automate(family, automatic)
        var left = millis
        while (left > 0) {
            if (state.fed == 0 && state.clean == 0 && state.cared == 0 && state.enriched == 0) {
                return state.copy(careMillis = (state.careMillis + left % CARE_INTERVAL) % CARE_INTERVAL)
            }
            val happy = minOf(state.fed, state.clean, state.cared, state.enriched) >= CARE_GOOD
            val breeding = happy && breeds(state, level, countsForEgg)
            val toCare = CARE_INTERVAL - state.careMillis
            val toBirth = if (breeding) (birthMillis - state.breedingMillis).coerceAtLeast(0) else Long.MAX_VALUE
            val step = minOf(left, toCare, toBirth)
            state = state.copy(
                animals = if (happy) state.animals.map { animal ->
                    val kept = animal.happyMillis.coerceIn(0, EVOLUTION_INTERVAL)
                    val egg = eggProgress(animal)
                    animal.copy(
                        happyMillis = kept + minOf(step, EVOLUTION_INTERVAL - kept),
                        eggMillis = if (countsForEgg) egg + minOf(step, SafariContinuous.EGG_CARE_MILLIS - egg) else egg,
                    )
                } else state.animals,
                careMillis = state.careMillis + step,
                breedingMillis = state.breedingMillis + if (breeding) step else 0,
            )
            left -= step
            if (breeding && state.breedingMillis >= birthMillis) {
                state = bear(state, level, seed)
            }
            if (state.careMillis == CARE_INTERVAL) {
                state = state.copy(
                    fed = (state.fed - 1).coerceAtLeast(0),
                    clean = (state.clean - 1).coerceAtLeast(0),
                    cared = (state.cared - 1).coerceAtLeast(0),
                    enriched = (state.enriched - 1).coerceAtLeast(0),
                    careMillis = 0,
                )
                state = automate(state, automatic)
            }
        }
        return state
    }

    fun canOffer(family: SafariFamily, index: Int): Boolean {
        val animal = family.animals.getOrNull(index) ?: return false
        return !animal.founder && !animal.special && family.animals.withIndex().any { (i, other) ->
            i != index && other.form == null && other.species == animal.species && (!other.available || other.founder || other.shiny)
        }
    }

    fun safeOffers(family: SafariFamily): SafariFamily {
        var result = family
        for ((i, animal) in family.animals.withIndex()) {
            if (animal.available && !canOffer(result, i)) result = designate(result, i, false)
        }
        return result
    }

    fun offerExtras(family: SafariFamily): SafariFamily {
        var result = safeOffers(family)
        for (i in family.animals.indices.reversed()) result = designate(result, i, true)
        return result
    }

    fun designate(family: SafariFamily, index: Int, available: Boolean): SafariFamily {
        val animal = family.animals.getOrNull(index) ?: return family
        if (animal.available == available || available && !canOffer(family, index)) return family
        return family.copy(animals = family.animals.mapIndexed { i, it -> if (i == index) it.copy(available = available) else it })
    }

    fun catch(family: SafariFamily, index: Int): SafariFamily {
        val animal = family.animals.getOrNull(index) ?: return family
        if (!animal.available || !canOffer(family, index)) return family
        return family.copy(animals = family.animals.filterIndexed { i, _ -> i != index })
    }
}
