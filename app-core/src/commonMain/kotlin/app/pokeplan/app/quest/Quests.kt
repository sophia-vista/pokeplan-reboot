package app.pokeplan.app.quest

import app.pokeplan.app.AppData
import app.pokeplan.app.QuestState
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Region
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.plan.Rank
import app.pokeplan.plan.TaskState
import app.pokeplan.app.life.LifeLedger
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.life.LifeModule
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

enum class RequirementKind(val describe: (Int) -> String) {
    FOCUS_SESSIONS({ "Finish $it focus sessions" }),
    DEEP_FOCUS_SESSIONS({ "Finish $it Deep Focus sessions" }),
    FOCUS_MINUTES({ "Focus for $it minutes" }),
    TASKS_DONE({ "Finish $it tasks" }),
    TASKS_DONE_HARD({ "Finish $it tasks of rank B or A" }),
    HABIT_DAYS({ "Finish a routine or a repeating task on $it days" }),
    NOTE_DAYS({ "Write a note on $it days" }),
    THINGS_DONE({ "Do $it things in any module" }),
    BIG_THINGS_DONE({ "Do $it bigger things: a B or A task, a workout, a chore, a calm break, a LINK to do" }),
    ACTIVE_DAYS({ "Be active in any module on $it days" }),
}

/**
 * One line of a quest. With [module] and [orThings], doing that many things outside Plan meets it as well, and things done in
 * [module] count double: every way of living can earn every legend, and one that suits it gets there sooner (audit L3).
 */
data class Requirement(val kind: RequirementKind, val target: Int, val module: LifeModule? = null, val orThings: Int = 0) {
    val text: String get() = kind.describe(target) + if (module == null) "" else ", or do $orThings things outside Plan (${module.label} counts double)"
}

data class Quest(
    val id: String,
    val speciesId: Int,
    val title: String,
    val story: String,
    val requirements: List<Requirement>,
    val unlockRank: Int,
    val dexRegion: Region? = null,
    val dexShare: Double = 0.0,
    val longTerm: Boolean = false,
)

object Quests {
    const val MAX_ACTIVE = 3

    private val lakeTrio = mapOf(
        "uxie" to Quest(
            "uxie", 0, "The Being of Knowledge",
            "Uxie rewards steady learning: show up to focus again and again, and write down what you find out.",
            listOf(Requirement(RequirementKind.FOCUS_SESSIONS, 15), Requirement(RequirementKind.NOTE_DAYS, 5)),
            unlockRank = 4,
        ),
        "mesprit" to Quest(
            "mesprit", 0, "The Being of Emotion",
            "Mesprit answers to care: small habits kept gently and days spent looking after yourself.",
            listOf(Requirement(RequirementKind.HABIT_DAYS, 21), Requirement(RequirementKind.ACTIVE_DAYS, 21)),
            unlockRank = 4,
        ),
        "azelf" to Quest(
            "azelf", 0, "The Being of Willpower",
            "Azelf respects effort that holds: deep, undisturbed focus, the harder tasks you have been putting off, and days of showing up that add up.",
            listOf(Requirement(RequirementKind.DEEP_FOCUS_SESSIONS, 10, LifeModule.HEAL, 30), Requirement(RequirementKind.BIG_THINGS_DONE, 10), Requirement(RequirementKind.ACTIVE_DAYS, 7)),
            unlockRank = 4,
        ),
    )

    val all: List<Quest> by lazy {
        val regionOf = mutableMapOf<Int, Region>()
        for (region in Region.entries.filter { it.released }) for (s in Dex.regionDex(region)) if (s.id !in regionOf) regionOf[s.id] = region
        Dex.species.filter { it.isSpecial && it.id !in app.pokeplan.world.Legends.coveredSpecies }.map { s ->
            val name = s.name
            lakeTrio[s.identifier]?.copy(speciesId = s.id, dexRegion = Region.PLAN)
                ?: if (s.isMythical) Quest(
                    s.identifier, s.id, "The long road to $name",
                    "$name is a rare friend, and it takes time. Keep showing up: steady days and the things you do in every part of your life add up.",
                    listOf(
                        Requirement(RequirementKind.ACTIVE_DAYS, 45), Requirement(RequirementKind.THINGS_DONE, 120),
                        Requirement(RequirementKind.FOCUS_MINUTES, 1200, suited(s.id), 120),
                    ),
                    unlockRank = 2, longTerm = true,
                ) else {
                    val strength = Dex.lineStrength(s.id)
                    val tier = when { strength >= 680 -> 3; strength >= 600 -> 2; else -> 1 }
                    val region = regionOf[s.id]
                    val (deep, hard, days, rank, share) = when (tier) {
                        3 -> Tier(12, 25, 30, 8, 0.7)
                        2 -> Tier(8, 15, 21, 6, 0.6)
                        else -> Tier(5, 8, 14, 4, 0.5)
                    }
                    Quest(
                        s.identifier, s.id, "Earn the trust of $name",
                        "$name watches from afar. Prove yourself with deep focus or a life well looked after, and the bigger things, over time.",
                        listOf(Requirement(RequirementKind.DEEP_FOCUS_SESSIONS, deep, suited(s.id), deep * 3), Requirement(RequirementKind.BIG_THINGS_DONE, hard), Requirement(RequirementKind.ACTIVE_DAYS, days)),
                        unlockRank = maxOf(rank, region?.let(TrainerRank::rankToUnlock) ?: 0), dexRegion = region, dexShare = if (region == null) 0.0 else share,
                    )
                }
        }
    }

    /** The module that suits a legend, by its first type. *(tune)* */
    private fun suited(speciesId: Int): LifeModule = when (Dex.defaultForm(speciesId).types.first()) {
        PokemonType.PSYCHIC, PokemonType.FAIRY, PokemonType.WATER, PokemonType.DARK -> LifeModule.CARE
        PokemonType.FIGHTING, PokemonType.GRASS, PokemonType.DRAGON, PokemonType.GROUND -> LifeModule.HEAL
        PokemonType.STEEL, PokemonType.GHOST, PokemonType.POISON -> LifeModule.MINT
        PokemonType.FIRE, PokemonType.ELECTRIC, PokemonType.ROCK, PokemonType.BUG -> LifeModule.BASE
        PokemonType.NORMAL, PokemonType.FLYING, PokemonType.ICE -> LifeModule.LINK
    }

    private data class Tier(val deep: Int, val hard: Int, val days: Int, val rank: Int, val share: Double)

    private val byId: Map<String, Quest> by lazy { all.associateBy { it.id } }

    fun get(id: String): Quest? = byId[id]

    fun forSpecies(speciesId: Int): Quest? = all.firstOrNull { it.speciesId == speciesId }

    fun lockedReason(quest: Quest, data: AppData): String? {
        val rank = TrainerRank.rankFor(data.player.trainerPoints)
        if (rank < quest.unlockRank) return "Reach rank ${TrainerRank.names[quest.unlockRank]}"
        val region = quest.dexRegion
        if (region != null && quest.dexShare > 0) {
            val dex = Dex.regionDex(region).filter { !it.isSpecial }
            val share = if (dex.isEmpty()) 1.0 else dex.count { it.id in data.player.caught }.toDouble() / dex.size
            if (share < quest.dexShare) return "Catch ${(quest.dexShare * 100).toInt()}% of the ${region.label} (now ${(share * 100).toInt()}%)"
        }
        return null
    }

    /**
     * How far [req] is since the quest was accepted. The day book counts paid actions, so deleting a finished task takes nothing
     * away; the live records are read too, for what was done before the day book existed.
     */
    fun current(req: Requirement, state: QuestState, data: AppData, zone: TimeZone): Int {
        val own = count(req.kind, state, data, zone)
        if (req.module == null || own >= req.target) return own
        val things = dayBook(state, data, zone).entries.sumOf { (key, n) ->
            when (key.substringBefore(':')) { LifeModule.PLAN.id -> 0; req.module.id -> n * 2; else -> n }
        }
        // Both ways are shown on the same bar: the share of the other way, in this way's units.
        return maxOf(own, minOf(req.target, things * req.target / req.orThings))
    }

    /** The day book since the quest was accepted: `module:kind:weight` to a count, without what the first day already held. */
    private fun dayBook(state: QuestState, data: AppData, zone: TimeZone): Map<String, Int> {
        val first = LifeLedger.gameDay(state.acceptedAtMillis, zone)
        val sums = mutableMapOf<String, Int>()
        for ((day, counts) in data.lifeDays) if (day >= first) for ((key, n) in counts) {
            sums[key] = (sums[key] ?: 0) + if (day == first) maxOf(0, n - (state.before[key] ?: 0)) else n
        }
        return sums
    }

    private fun daysWith(state: QuestState, data: AppData, zone: TimeZone, wanted: (String) -> Boolean): Set<LocalDate> {
        val first = LifeLedger.gameDay(state.acceptedAtMillis, zone)
        return data.lifeDays.filter { (day, counts) -> day >= first && counts.keys.any(wanted) }.keys
    }

    private fun count(kind: RequirementKind, state: QuestState, data: AppData, zone: TimeZone): Int {
        val since = state.acceptedAtMillis
        val sinceDay = LifeLedger.gameDay(since, zone)
        fun liveTasks(hard: Boolean) = data.tasks.count {
            it.state == TaskState.DONE && it.paid && (it.completedAtMillis ?: 0) >= since && (!hard || it.rank == Rank.B || it.rank == Rank.A)
        }
        fun loggedTasks(book: Map<String, Int>, hard: Boolean) = book.entries.sumOf { (key, n) -> if (key.startsWith("plan:task:") && (!hard || key.endsWith(":rare"))) n else 0 }
        return when (kind) {
            RequirementKind.FOCUS_SESSIONS -> data.focusHistory.count { it.completed && it.startedAtMillis >= since }
            RequirementKind.DEEP_FOCUS_SESSIONS -> data.focusHistory.count { it.completed && it.deepFocus && it.startedAtMillis >= since }
            RequirementKind.FOCUS_MINUTES -> data.focusHistory.filter { it.completed && it.startedAtMillis >= since }.sumOf { it.minutes }
            RequirementKind.TASKS_DONE -> maxOf(liveTasks(false), loggedTasks(dayBook(state, data, zone), false))
            RequirementKind.TASKS_DONE_HARD -> maxOf(liveTasks(true), loggedTasks(dayBook(state, data, zone), true))
            RequirementKind.THINGS_DONE -> {
                val book = dayBook(state, data, zone)
                maxOf(liveTasks(false), loggedTasks(book, false)) + book.entries.sumOf { (key, n) -> if (key.startsWith("plan:task:")) 0 else n }
            }
            RequirementKind.BIG_THINGS_DONE -> {
                val book = dayBook(state, data, zone)
                maxOf(liveTasks(true), loggedTasks(book, true)) + book.entries.sumOf { (key, n) -> if (key.startsWith("plan:") || key.endsWith(":quick")) 0 else n }
            }
            RequirementKind.HABIT_DAYS -> {
                val tasks = data.tasks.filter { it.seriesId != null && it.state == TaskState.DONE }.mapNotNull { t -> t.completedAtMillis?.let { LifeLedger.gameDay(it, zone) } }
                val done = data.series.flatMap { it.completions } + tasks
                (done.filter { it >= sinceDay } + daysWith(state, data, zone) { it.startsWith("care:routine:") }).toSet().size
            }
            RequirementKind.NOTE_DAYS -> (data.noteDays.filter { it >= sinceDay } + daysWith(state, data, zone) { it.startsWith("plan:kept:") }).toSet().size
            RequirementKind.ACTIVE_DAYS -> data.activeDays.count { it >= sinceDay }
        }
    }

    fun isComplete(quest: Quest, state: QuestState, data: AppData, zone: TimeZone): Boolean =
        quest.requirements.all { current(it, state, data, zone) >= it.target }
}
