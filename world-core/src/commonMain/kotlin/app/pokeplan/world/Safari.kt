package app.pokeplan.world

import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Shiny
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.serialization.Serializable

enum class SafariPlace(val label: String, val home: Boolean, val price: Int, val stars: Int, val most: Int) {
    TALL_GRASS("Tall grass", true, 0, 0, 0),
    WOODS("Woods", true, 0, 0, 0),
    MEADOW("Meadow", true, 0, 0, 0),
    POND("Pond", true, 0, 0, 0),
    ROCKS("Rocks", true, 0, 0, 0),
    STALL("Food stall", false, 60, 0, 2),
    PHOTO("Photo spot", false, 250, 1, 1),
    LOOKOUT("Lookout", false, 700, 2, 1);

    companion object { val homes = entries.filter { it.home } }
}

enum class SafariResident(
    val species: Int, val home: SafariPlace, val stars: Int, val price: Int, val draw: Int, private val friendSpecies: Int, val foe: SafariPlace, val grows: Int? = null,
) {
    NIDORAN_M(32, SafariPlace.TALL_GRASS, 0, 40, 2, 29, SafariPlace.POND, 33),
    NIDORAN_F(29, SafariPlace.TALL_GRASS, 0, 40, 2, 32, SafariPlace.ROCKS, 30),
    DODUO(84, SafariPlace.MEADOW, 0, 50, 2, 32, SafariPlace.WOODS, 85),
    MAGIKARP(129, SafariPlace.POND, 0, 50, 2, 118, SafariPlace.WOODS, 130),
    PARAS(46, SafariPlace.WOODS, 0, 60, 2, 48, SafariPlace.MEADOW, 47),
    CUBONE(104, SafariPlace.ROCKS, 0, 80, 3, 84, SafariPlace.STALL, 105),
    GOLDEEN(118, SafariPlace.POND, 1, 260, 3, 129, SafariPlace.ROCKS, 119),
    VENONAT(48, SafariPlace.WOODS, 1, 280, 3, 46, SafariPlace.PHOTO, 49),
    PSYDUCK(54, SafariPlace.POND, 1, 360, 3, 79, SafariPlace.STALL, 55),
    NIDORINO(33, SafariPlace.TALL_GRASS, 1, 400, 3, 30, SafariPlace.WOODS, 34),
    NIDORINA(30, SafariPlace.MEADOW, 1, 400, 3, 33, SafariPlace.WOODS, 31),
    RHYHORN(111, SafariPlace.ROCKS, 1, 520, 4, 104, SafariPlace.POND, 112),
    EXEGGCUTE(102, SafariPlace.WOODS, 2, 1_020, 4, 114, SafariPlace.MEADOW, 103),
    SLOWPOKE(79, SafariPlace.POND, 2, 1_080, 4, 54, SafariPlace.LOOKOUT, 80),
    TANGELA(114, SafariPlace.TALL_GRASS, 2, 1_140, 4, 102, SafariPlace.ROCKS),
    PINSIR(127, SafariPlace.WOODS, 3, 2_600, 5, 111, SafariPlace.POND),
    TAUROS(128, SafariPlace.ROCKS, 3, 2_800, 5, 115, SafariPlace.STALL),
    SCYTHER(123, SafariPlace.WOODS, 3, 3_200, 6, 127, SafariPlace.POND),
    KANGASKHAN(115, SafariPlace.MEADOW, 3, 3_600, 6, 29, SafariPlace.POND),
    DRATINI(147, SafariPlace.POND, 3, 4_800, 7, 115, SafariPlace.ROCKS, 148),
    SANDSHREW(27, SafariPlace.ROCKS, 1, 300, 3, 104, SafariPlace.POND, 28),
    ODDISH(43, SafariPlace.TALL_GRASS, 1, 340, 3, 46, SafariPlace.ROCKS, 44),
    POLIWAG(60, SafariPlace.POND, 2, 1_200, 4, 54, SafariPlace.ROCKS, 61),
    BELLSPROUT(69, SafariPlace.TALL_GRASS, 2, 1_350, 4, 43, SafariPlace.STALL, 70),
    VULPIX(37, SafariPlace.WOODS, 4, 6_500, 6, 77, SafariPlace.POND, 38),
    PONYTA(77, SafariPlace.MEADOW, 4, 7_000, 6, 84, SafariPlace.POND, 78),
    HORSEA(116, SafariPlace.POND, 4, 7_500, 6, 118, SafariPlace.ROCKS, 117),
    ONIX(95, SafariPlace.ROCKS, 4, 8_000, 7, 111, SafariPlace.POND, 208),
    SEEL(86, SafariPlace.POND, 5, 10_800, 7, 116, SafariPlace.STALL, 87),
    EEVEE(133, SafariPlace.MEADOW, 5, 12_000, 7, 37, SafariPlace.ROCKS),
    LAPRAS(131, SafariPlace.POND, 5, 13_200, 7, 86, SafariPlace.STALL),
    AERODACTYL(142, SafariPlace.ROCKS, 5, 14_400, 7, 95, SafariPlace.WOODS);

    val friend: SafariResident get() = entries.first { it.species == friendSpecies }

    val line: SafariResident get() = when (this) {
        NIDORINO -> NIDORAN_M
        NIDORINA -> NIDORAN_F
        else -> this
    }

    companion object {
        val invitations = entries.filter { it.line == it }.sortedWith(compareBy({ it.stars }, { it.price }))
    }
}

enum class SafariWorker(val stages: List<Int>, val job: String) {
    CHANSEY(listOf(113, 242, 242), "Serve"),
    MACHOP(listOf(66, 67, 68), "Tidy"),
    GROWLITHE(listOf(58, 59, 59), "Fetch"),
    PIDGEY(SafariCourier.PIDGEY.stages, "Deliver"),
}

enum class ParkEvent(val line: String) {
    RAIN("Rain: ponds are happier, fewer visitors"),
    FESTIVAL("Festival: half as many visitors again"),
    PICNIC("Market day: food stalls earn half again"),
}

enum class ParkVisitor(val species: Int, val line: String) {
    MEW(151, "Mew was watching from the trees"),
    DITTO(132, "That was Ditto all along"),
    SNORLAX(143, "Snorlax woke up and ambled off"),
}

enum class SafariJob(val label: String, val worker: SafariWorker) {
    MEAL("Meal break", SafariWorker.CHANSEY),
    QUEUE("Long queue", SafariWorker.CHANSEY),
    TIDY("Litter on the path", SafariWorker.MACHOP),
    WANDER("On a long break", SafariWorker.GROWLITHE),
    ORDER("Lunch order", SafariWorker.PIDGEY),
}

@Serializable
data class SafariPlot(val place: SafariPlace, val resident: SafariResident? = null)

enum class SafariWishKind { MEET, NEAR, HAPPY }

@Serializable
data class SafariWish(val kind: SafariWishKind, val resident: SafariResident? = null, val place: SafariPlace? = null, val near: SafariPlace? = null, val count: Int = 0)

@Serializable
data class SafariEgg(val resident: SafariResident, val plot: Int, val week: Long)

@Serializable
data class SafariPark(
    val seed: Long = 0,
    val day: Int = 1,
    val money: Int = Safari.START_MONEY,
    val fame: Int = 0,
    val plots: Map<Int, SafariPlot> = Safari.opening,
    val team: Set<SafariResident> = setOf(SafariResident.NIDORAN_M, SafariResident.DODUO),
    val shiny: Set<SafariResident> = emptySet(),
    val sinceShiny: Int = 0,
    val built: Map<SafariPlace, Int> = emptyMap(),
    val levels: Map<SafariPlace, Int> = emptyMap(),
    val streaks: Map<SafariResident, Int> = emptyMap(),
    val wish: SafariWish = SafariWish(SafariWishKind.HAPPY, count = 1),
    val egg: SafariEgg? = null,
    val eggWeek: Long = 0,
    val eggDate: Long = 0,
    val eggsToday: Int = 0,
    val eggPlot: Int = -1,
    val jobs: Map<SafariWorker, Int> = emptyMap(),
    val grown: Set<SafariResident> = emptySet(),
    val happyDays: Map<SafariResident, Int> = emptyMap(),
    val lastNet: Int = 0,
    val idled: Int = 0,
    val till: Int = 0,
    val takenFrom: Long = 0,
    val giftsFrom: Long = 0,
    val gifted: Int = 0,
    val trips: Map<SafariCourier, SafariTrip> = emptyMap(),
    val flights: Map<SafariCourier, Int> = emptyMap(),
    val album: Map<SafariKeepsake, Int> = emptyMap(),
    val prizeDate: Long = 0,
    val rides: Set<SafariResident> = emptySet(),
    val mew: Boolean = false,
    val discovered: Set<Int> = emptySet(),
    val idleRetired: Boolean = false,
    val care: Map<SafariResident, SafariComfort> = emptyMap(),
    val things: Set<SafariThing> = setOf(SafariThing.TIRE),
    val whole: Set<SafariResident> = emptySet(),
    val picnic: SafariResident? = null,
    val picnicMillis: Long = 0,
) {
    val stars: Int get() = Safari.STAR_FAME.count { fame >= it }
    fun level(place: SafariPlace): Int = levels[place] ?: 0
}

@Serializable
data class SafariTrouble(val job: SafariJob, val plot: Int, val spot: Int, val at: Int, val sentAt: Int? = null)

@Serializable
data class SafariBooks(
    val tickets: Int, val stalls: Int, val wish: Int, val shiny: Int, val pay: Int, val upkeep: Int, val net: Int,
    val helped: Int, val troubles: Int, val rating: Int, val star: Int? = null, val egg: SafariResident? = null,
    val evolved: List<SafariWorker> = emptyList(),
    val prize: String? = null,
    val rides: Int = 0,
    val mew: Boolean = false,
)

@Serializable
data class SafariDay(
    val seed: Long, val day: Int, val guests: Int, val troubles: List<SafariTrouble>, val millis: Int = 0, val books: SafariBooks? = null,
    val work: Map<SafariWorker, Int> = emptyMap(),
) {
    val over: Boolean get() = millis >= Safari.OPEN_MILLIS
    fun waits(t: SafariTrouble): Boolean = t.sentAt == null && millis in t.at until t.at + Safari.PATIENCE_MILLIS
    fun workMillis(worker: SafariWorker): Int = work[worker] ?: Safari.WORK_MILLIS
    fun helping(t: SafariTrouble): Boolean = t.sentAt != null && millis < t.sentAt + workMillis(t.job.worker)
    fun busy(worker: SafariWorker): Boolean = troubles.any { it.job.worker == worker && helping(it) }
}

object Safari {
    const val PRIZE_RATING = 3
    val PRIZE_STONES = listOf("moon-stone", "sun-stone", "fire-stone", "water-stone", "thunder-stone", "leaf-stone")
    const val PLOTS = 8
    const val ZONE_PLOTS = 4
    val ZONE_STARS = listOf(0, 0, 2, 3, 4, 5)
    val ZONES = ZONE_STARS.size
    val ALL_PLOTS = ZONES * ZONE_PLOTS
    val PAGES = ALL_PLOTS / PLOTS
    val PAGE_NAMES = listOf("Park", "North", "Peak")
    const val ZONE_GUESTS = 4
    const val TROUBLES_MOST = 12
    const val RATING_MOST = 3
    const val PAID_STARS = 3
    const val RIDE_PRICE = 4_000
    const val RIDE_STARS = 2
    const val RIDE_FARE = 1
    const val MEW_SPECIES = 151
    val RIDERS = setOf(SafariResident.DODUO, SafariResident.RHYHORN, SafariResident.TAUROS, SafariResident.KANGASKHAN)
    const val START_MONEY = 120
    const val OPEN_MILLIS = 60_000
    const val PATIENCE_MILLIS = 12_000
    const val WORK_MILLIS = 5_000
    const val MOOD_MOST = 8
    const val HAPPY = 6
    const val LEVEL_MOST = 2
    const val GUESTS_LEAST = 4
    const val GUESTS_MOST = 20
    const val EGG_DAYS = 3
    const val EGGS_A_DAY = 6
    const val WEEK_DAYS = 7
    const val SHINY_MINUTES = 60
    const val SHINY_GROWTH = 0.005
    const val SHINY_GUESTS = 2
    const val SHINY_TAKINGS_PERCENT = 10
    const val SHINY_TAKINGS_MOST = 30
    const val GROW_DAYS = 5
    const val EVENT_ODDS = 12
    const val VISITOR_ODDS = 20
    val STAGE_JOBS = listOf(40, 150)
    private val STAGE_MILLIS = listOf(WORK_MILLIS, 4_000, 3_200)
    val STAR_FAME = listOf(6, 24, 60, 120, 200)
    private val LEVEL_PRICES = listOf(1_000, 8_000)
    private const val FIRST_TROUBLE = 4_000
    private const val LAST_TROUBLE = 47_000
    private const val MOOD_START = 4
    private const val FOE_COSTS = 2
    private const val SPOTS = 100

    val opening = mapOf(0 to SafariPlot(SafariPlace.TALL_GRASS, SafariResident.NIDORAN_M), 3 to SafariPlot(SafariPlace.MEADOW, SafariResident.DODUO))

    fun neighbours(plot: Int): List<Int> = (plot / PLOTS * PLOTS until plot / PLOTS * PLOTS + PLOTS).filter { it != plot && ((it / 2 == plot / 2) || (it % 2 == plot % 2 && abs(it / 2 - plot / 2) == 1)) }

    fun zoneStars(plot: Int): Int = ZONE_STARS[plot / ZONE_PLOTS]

    fun isOpen(park: SafariPark, plot: Int): Boolean = plot in 0 until ALL_PLOTS && park.stars >= zoneStars(plot)

    fun page(park: SafariPark, page: Int): SafariPark = park.copy(
        plots = park.plots.filterKeys { it / PLOTS == page }.mapKeys { it.key % PLOTS },
        egg = park.egg?.takeIf { it.plot / PLOTS == page }?.let { it.copy(plot = it.plot % PLOTS) },
    )

    fun page(day: SafariDay, page: Int): SafariDay = day.copy(troubles = day.troubles.map { it.copy(plot = if (it.plot / PLOTS == page) it.plot % PLOTS else -1) })

    private fun around(park: SafariPark, plot: Int): List<SafariPlot> = neighbours(plot).mapNotNull { park.plots[it] }

    fun hasFriend(park: SafariPark, plot: Int): Boolean = park.plots[plot]?.resident?.let { r -> around(park, plot).any { it.resident == r.friend } } ?: false

    fun hasFoe(park: SafariPark, plot: Int): Boolean = park.plots[plot]?.resident?.let { r -> around(park, plot).any { it.place == r.foe } } ?: false

    fun stage(park: SafariPark, worker: SafariWorker): Int =
        if (worker == SafariWorker.PIDGEY) SafariCourier.PIDGEY.steps.count { (park.flights[SafariCourier.PIDGEY] ?: 0) >= it }
        else STAGE_JOBS.count { (park.jobs[worker] ?: 0) >= it }

    fun species(park: SafariPark, worker: SafariWorker): Int = worker.stages[stage(park, worker)]

    fun species(park: SafariPark, resident: SafariResident): Int = resident.grows?.takeIf { resident in park.grown } ?: resident.species

    fun draw(park: SafariPark, resident: SafariResident): Int = resident.draw + if (resident in park.grown) 1 else 0

    fun canGrow(park: SafariPark, resident: SafariResident): Boolean =
        resident.grows != null && resident !in park.grown && resident in park.team && (park.happyDays[resident] ?: 0) >= GROW_DAYS

    fun grow(park: SafariPark, resident: SafariResident): SafariPark = if (canGrow(park, resident)) park.copy(grown = park.grown + resident) else park

    fun event(park: SafariPark): ParkEvent? =
        if (park.seed == 0L || park.day <= 1) null else ParkEvent.entries.getOrNull(Random(park.seed * 53 + park.day * 7_919L).nextInt(EVENT_ODDS))

    fun visitor(park: SafariPark): ParkVisitor? =
        if (park.seed == 0L || park.day <= 1) null else ParkVisitor.entries.getOrNull(Random(park.seed * 97 + park.day * 6_151L).nextInt(VISITOR_ODDS))

    fun moodAt(park: SafariPark, resident: SafariResident, plot: Int): Int =
        mood(park.copy(plots = park.plots.filterValues { it.resident != resident } + (plot to SafariPlot(resident.home, resident))), plot)

    fun mood(park: SafariPark, plot: Int): Int {
        val here = park.plots[plot] ?: return 0
        if (here.resident == null) return 0
        val rain = if (here.place == SafariPlace.POND && event(park) == ParkEvent.RAIN) 1 else 0
        val mood = MOOD_START + rain + SafariComforts.great(park, plot).size - (if (hasFoe(park, plot)) FOE_COSTS else 0)
        return mood.coerceIn(0, MOOD_MOST)
    }

    fun pull(park: SafariPark, plot: Int): Double = (MOOD_START + mood(park, plot)) / (MOOD_START + MOOD_MOST).toDouble()

    fun homes(park: SafariPark): List<Int> = (0 until ALL_PLOTS).filter { park.plots[it]?.resident != null }

    fun canOpen(park: SafariPark): Boolean = homes(park).isNotEmpty()

    fun guests(park: SafariPark): Int {
        val draw = homes(park).sumOf { plot ->
            val here = park.plots.getValue(plot)
            val resident = here.resident ?: return@sumOf 0.0
            draw(park, resident) * pull(park, plot) * (1.0 + 0.1 * park.level(here.place))
        }
        val shows = park.plots.values.count { it.place == SafariPlace.PHOTO || it.place == SafariPlace.LOOKOUT }
        val weather = when (event(park)) {
            ParkEvent.RAIN -> -2
            ParkEvent.FESTIVAL -> 4
            else -> 0
        }
        return (GUESTS_LEAST + draw / 4 + shows * 2 + shinies(park) * SHINY_GUESTS + weather).roundToInt().coerceIn(GUESTS_LEAST, guestsMost(park))
    }

    fun guestsMost(park: SafariPark): Int {
        val homes = homes(park)
        return GUESTS_MOST + ZONE_GUESTS * (PLOTS / ZONE_PLOTS until ZONES).count { zone -> homes.any { it / ZONE_PLOTS == zone } }
    }

    fun offersRides(park: SafariPark, resident: SafariResident): Boolean =
        resident in park.rides && homes(park).any { park.plots.getValue(it).resident == resident && mood(park, it) >= HAPPY }

    fun canAddRides(park: SafariPark, resident: SafariResident): Boolean =
        resident in RIDERS && resident in park.team && resident !in park.rides && park.stars >= RIDE_STARS && park.money >= RIDE_PRICE

    fun addRides(park: SafariPark, resident: SafariResident): SafariPark =
        if (!canAddRides(park, resident)) park else park.copy(money = park.money - RIDE_PRICE, rides = park.rides + resident)

    fun working(park: SafariPark): Int = homes(park).mapNotNull { park.plots.getValue(it).resident }.distinct().size

    fun unhappy(park: SafariPark): Int = homes(park).count { mood(park, it) < HAPPY }

    fun nicest(park: SafariPark): Int = SafariPlace.homes.count { park.level(it) == LEVEL_MOST }

    const val PERFECT_RESIDENTS = 20

    fun perfect(park: SafariPark): Boolean =
        park.stars == STAR_FAME.size && working(park) >= PERFECT_RESIDENTS && unhappy(park) == 0 && nicest(park) == SafariPlace.homes.size

    fun shinies(park: SafariPark): Int = homes(park).count { park.plots.getValue(it).resident in park.shiny }

    fun ticket(park: SafariPark): Int = 6 + 2 * minOf(park.stars, PAID_STARS)

    fun wishPays(park: SafariPark): Int = 20 + 10 * minOf(park.stars, PAID_STARS)

    fun pay(park: SafariPark): Int = homes(park).sumOf { plot -> park.plots.getValue(plot).resident?.let { draw(park, it) } ?: 0 }

    fun upkeep(park: SafariPark): Int = park.plots.values.sumOf { if (it.place.home) 2 + 2 * park.level(it.place) else 4 }

    fun placePrice(park: SafariPark, place: SafariPlace): Int? {
        val have = park.built[place] ?: 0
        return if (place.home || have >= place.most) null else if (have == 0) place.price else place.price * 8
    }

    fun levelPrice(park: SafariPark, place: SafariPlace): Int? = if (place.home) LEVEL_PRICES.getOrNull(park.level(place)) else null

    fun levelStars(park: SafariPark, place: SafariPlace): Int = park.level(place) + 1

    fun invite(park: SafariPark, resident: SafariResident, plot: Int): SafariPark {
        if (resident.line != resident || park.team.any { it.line == resident } || park.money < resident.price || park.stars < resident.stars || !isOpen(park, plot)) return park
        val shiny = Random(park.seed * 31 + resident.ordinal).nextDouble() < Shiny.chance(SHINY_MINUTES, growth = SHINY_GROWTH * park.sinceShiny)
        val joined = park.copy(
            money = park.money - resident.price, team = park.team + resident,
            shiny = if (shiny) park.shiny + resident else park.shiny, sinceShiny = if (shiny) 0 else park.sinceShiny + 1,
        )
        return settleIn(joined, resident, plot)
    }

    fun settleIn(park: SafariPark, resident: SafariResident, plot: Int): SafariPark {
        if (resident !in park.team || !isOpen(park, plot)) return park
        return put(park.copy(plots = park.plots.filterValues { it.resident != resident }), plot, SafariPlot(resident.home, resident))
    }

    fun build(park: SafariPark, place: SafariPlace, plot: Int): SafariPark {
        val price = placePrice(park, place) ?: return park
        if (park.money < price || park.stars < place.stars || !isOpen(park, plot)) return park
        return put(park.copy(money = park.money - price, built = park.built + (place to (park.built[place] ?: 0) + 1)), plot, SafariPlot(place))
    }

    fun setUp(park: SafariPark, place: SafariPlace, plot: Int): SafariPark {
        val have = park.built[place] ?: 0
        if (place.home || have == 0 || !isOpen(park, plot) || park.plots[plot]?.place == place) return park
        val used = park.plots.filterValues { it.place == place }.keys.sorted()
        return put(if (used.size < have) park else park.copy(plots = park.plots - used.first()), plot, SafariPlot(place))
    }

    fun clear(park: SafariPark, plot: Int): SafariPark = park.copy(plots = park.plots - plot)

    private fun put(park: SafariPark, plot: Int, what: SafariPlot): SafariPark = park.copy(plots = park.plots + (plot to what))

    fun swap(park: SafariPark, from: Int, to: Int): SafariPark {
        if (from == to || !isOpen(park, from) || !isOpen(park, to)) return park
        val plots = (park.plots - from - to).toMutableMap()
        park.plots[from]?.let { plots[to] = it }
        park.plots[to]?.let { plots[from] = it }
        val egg = park.egg?.let { it.copy(plot = when (it.plot) { from -> to; to -> from; else -> it.plot }) }
        return park.copy(plots = plots, egg = egg)
    }

    fun improve(park: SafariPark, place: SafariPlace): SafariPark {
        val price = levelPrice(park, place) ?: return park
        if (park.money < price || park.stars < levelStars(park, place)) return park
        return park.copy(money = park.money - price, levels = park.levels + (place to park.level(place) + 1))
    }

    fun met(park: SafariPark, wish: SafariWish = park.wish): Boolean = when (wish.kind) {
        SafariWishKind.MEET -> park.plots.values.any { it.resident == wish.resident }
        SafariWishKind.NEAR -> park.plots.any { (plot, here) -> here.place == wish.place && around(park, plot).any { it.place == wish.near } }
        SafariWishKind.HAPPY -> homes(park).count { mood(park, it) >= HAPPY } >= wish.count
    }

    internal fun nextWish(park: SafariPark): SafariWish {
        val random = Random(park.seed * 131 + park.day)
        val grounds = park.team.map { it.home }.distinct()
        fun one(): SafariWish = when (random.nextInt(10)) {
            0, 1, 2 -> SafariWish(SafariWishKind.MEET, resident = park.team.toList().random(random))
            3 -> SafariWish(SafariWishKind.MEET, resident = SafariResident.invitations.filter { it.stars <= park.stars }.random(random))
            4, 5, 6 -> if ((park.built[SafariPlace.STALL] ?: 0) > 0) SafariWish(SafariWishKind.NEAR, place = grounds.random(random), near = SafariPlace.STALL)
                else SafariWish(SafariWishKind.HAPPY, count = 1)
            7 -> grounds.shuffled(random).let { if (it.size > 1) SafariWish(SafariWishKind.NEAR, place = it[0], near = it[1]) else SafariWish(SafariWishKind.HAPPY, count = 1) }
            else -> SafariWish(SafariWishKind.HAPPY, count = random.nextInt(1, minOf(5, park.team.size) + 1))
        }
        val drawn = List(3) { one() }
        return drawn.firstOrNull { it != park.wish && !met(park, it) } ?: drawn.first()
    }

    fun open(park: SafariPark, seed: Long): SafariDay {
        val random = Random(seed)
        val homes = homes(park)
        val stalls = park.plots.filterValues { it.place == SafariPlace.STALL }.keys.toList()
        val event = event(park)
        val count = minOf(5 + park.plots.size / 2 + park.stars, TROUBLES_MOST) + if (event == ParkEvent.FESTIVAL) 2 else 0
        val ground = PLOTS * (1 + (park.plots.keys.maxOrNull() ?: 0) / PLOTS)
        val gap = (LAST_TROUBLE - FIRST_TROUBLE) / count
        val troubles = List(count) { i ->
            val kinds = buildList {
                add(SafariJob.TIDY)
                if (homes.isNotEmpty()) { add(SafariJob.MEAL); add(SafariJob.WANDER) }
                if (homes.isNotEmpty() && event == ParkEvent.PICNIC) { add(SafariJob.MEAL); add(SafariJob.MEAL) }
                if (stalls.isNotEmpty()) add(SafariJob.QUEUE)
                if (stalls.isNotEmpty() && homes.isNotEmpty() && SafariCourier.PIDGEY !in park.trips) add(SafariJob.ORDER)
            }
            val job = kinds.random(random)
            val restless = homes.filter { mood(park, it) < HAPPY }
            val plot = when (job) {
                SafariJob.TIDY -> random.nextInt(ground)
                SafariJob.MEAL, SafariJob.ORDER -> homes.random(random)
                SafariJob.WANDER -> (restless.ifEmpty { homes }).random(random)
                SafariJob.QUEUE -> stalls.random(random)
            }
            SafariTrouble(job, plot, random.nextInt(SPOTS), FIRST_TROUBLE + gap * i + random.nextInt(gap))
        }
        val apart = troubles.fold(emptyList<SafariTrouble>()) { kept, t ->
            if (kept.any { it.job == t.job && it.plot == t.plot && t.at < it.at + PATIENCE_MILLIS + WORK_MILLIS }) kept + t.copy(job = SafariJob.TIDY, plot = t.plot / PLOTS * PLOTS + (t.plot % PLOTS + kept.size) % PLOTS) else kept + t
        }
        return SafariDay(seed, park.day, guests(park), apart, work = SafariWorker.entries.associateWith { STAGE_MILLIS[stage(park, it)] })
    }

    fun tick(day: SafariDay, millis: Int): SafariDay = if (day.over || millis <= 0) day else day.copy(millis = (day.millis + millis).coerceAtMost(OPEN_MILLIS))

    fun send(day: SafariDay, index: Int): SafariDay {
        val trouble = day.troubles.getOrNull(index) ?: return day
        if (!day.waits(trouble) || day.busy(trouble.job.worker)) return day
        return day.copy(troubles = day.troubles.mapIndexed { i, t -> if (i == index) t.copy(sentAt = day.millis) else t })
    }

    fun next(day: SafariDay, worker: SafariWorker): Int = day.troubles.withIndex().filter { (_, t) -> t.job.worker == worker && day.waits(t) }.minByOrNull { it.value.at }?.index ?: -1

    fun score(park: SafariPark, day: SafariDay): Int {
        val homes = homes(park)
        val mood = if (homes.isEmpty()) 0.0 else homes.sumOf { mood(park, it) } / (homes.size * MOOD_MOST).toDouble()
        val care = if (day.troubles.isEmpty()) 1.0 else day.troubles.count { it.sentAt != null } / day.troubles.size.toDouble()
        return (40 * mood + 40 * care + 20 * minOf(park.plots.size, PLOTS) / PLOTS).roundToInt()
    }

    fun prize(park: SafariPark, key: Long = park.day.toLong()): String {
        val random = Random(park.seed * 31 + key)
        val roll = random.nextInt(100)
        return when {
            roll < 70 -> PRIZE_STONES.random(random)
            roll < 95 -> Items.vitamins.keys.toList().random(random)
            else -> Items.NATURE_MINT
        }
    }

    private fun rating(score: Int): Int = if (score >= 80) 3 else if (score >= 55) 2 else 1

    fun close(park: SafariPark, day: SafariDay, week: Long, date: Long): Pair<SafariPark, SafariDay> {
        if (!day.over || day.books != null || day.day != park.day) return park to day
        val door = day.guests * ticket(park)
        val lunches = park.plots.values.count { it.place == SafariPlace.STALL } * day.guests * 2
        val stalls = if (event(park) == ParkEvent.PICNIC) lunches * 3 / 2 else lunches
        val sparkle = (shinies(park) * SHINY_TAKINGS_PERCENT).coerceAtMost(SHINY_TAKINGS_MOST)
        val shiny = ((door + stalls) * sparkle / 100.0).roundToInt()
        val wish = if (met(park)) wishPays(park) else 0
        val rides = day.guests * RIDE_FARE * park.rides.count { offersRides(park, it) }
        val taken = door + stalls + shiny + wish + rides
        val pay = pay(park).coerceAtMost(taken)
        val upkeep = upkeep(park).coerceAtMost(taken - pay)
        val rating = rating(score(park, day))
        val streaks = homes(park).mapNotNull { plot -> park.plots.getValue(plot).resident?.takeIf { mood(park, plot) >= HAPPY }?.let { it to (park.streaks[it] ?: 0) + 1 } }.toMap()
        val layer = if (park.egg == null && week >= park.eggWeek + WEEK_DAYS) streaks.filterValues { it >= EGG_DAYS }.maxByOrNull { it.value }?.key else null
        val happy = homes(park).filter { mood(park, it) >= HAPPY }.mapNotNull { park.plots.getValue(it).resident }
        val jobs = SafariWorker.entries.associateWith { worker -> (park.jobs[worker] ?: 0) + day.troubles.count { it.job.worker == worker && it.sentAt != null } }
        val prize = if (rating == PRIZE_RATING && date > park.prizeDate) prize(park) else null
        val mew = !park.mew && perfect(park.copy(fame = park.fame + rating))
        val after = park.copy(
            mew = park.mew || mew,
            prizeDate = if (prize != null) date else park.prizeDate,
            jobs = jobs, happyDays = park.happyDays + happy.associateWith { (park.happyDays[it] ?: 0) + 1 },
            lastNet = taken - pay - upkeep, idled = 0, day = park.day + 1, money = park.money + taken - pay - upkeep, fame = park.fame + rating,
            streaks = if (layer != null) streaks - layer else streaks,
            egg = layer?.let { r -> SafariEgg(r, homes(park).first { park.plots.getValue(it).resident == r }, week) } ?: park.egg,
        )
        val books = SafariBooks(
            tickets = door, stalls = stalls, wish = wish, shiny = shiny, pay = pay, upkeep = upkeep, net = taken - pay - upkeep,
            helped = day.troubles.count { it.sentAt != null }, troubles = day.troubles.size, rating = rating,
            star = after.stars.takeIf { it > park.stars }, egg = layer,
            evolved = SafariWorker.entries.filter { species(after, it) != species(park, it) },
            prize = prize, rides = rides, mew = mew,
        )
        return after.copy(wish = nextWish(after)) to day.copy(books = books)
    }

    fun eggsLeft(park: SafariPark, date: Long): Int = when {
        date > park.eggDate -> EGGS_A_DAY
        date < park.eggDate -> 0
        else -> (EGGS_A_DAY - park.eggsToday).coerceAtLeast(0)
    }

    fun takeEgg(park: SafariPark, week: Long): SafariPark = park.egg?.let { park.copy(egg = null, eggWeek = maxOf(it.week, week, park.eggWeek)) } ?: park
}
