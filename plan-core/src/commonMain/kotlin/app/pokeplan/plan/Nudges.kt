package app.pokeplan.plan

import kotlinx.datetime.LocalDate
import kotlin.random.Random

object PickForMe {
    data class Pick(val task: Task)

    fun choose(candidates: List<Task>, rng: Random): Pick? {
        val open = candidates.filter { it.isOpen }
        if (open.isEmpty()) return null
        return Pick(open[rng.nextInt(open.size)])
    }
}

data class MiniQuest(val id: String, val text: String, val kind: Kind = Kind.PLAIN, val record: Record? = null, val from: String? = null) {
    data class Record(val module: String, val kinds: Set<String>)

    enum class Kind { PLAIN, AVOIDED_TASK }
}

object MiniQuests {
    const val PER_DAY = 3
    const val REROLLS_PER_DAY = 1

    const val ALL_THREE_BONUS_BERRIES = 1

    const val RARE_CANDIES = 2
    const val ALL_THREE_BONUS_CANDIES = 5

    const val PET_QUEST = "pet"

    private val planOnly = setOf("avoided", "plan")

    val pool: List<MiniQuest> = listOf(
        MiniQuest("water", "Drink a glass of water", record = MiniQuest.Record("HEAL", setOf("participation"))),
        MiniQuest("stretch", "Stand up and stretch for a minute", record = MiniQuest.Record("HEAL", setOf("activity"))),
        MiniQuest("tidy", "Tidy one spot for 2 minutes", record = MiniQuest.Record("BASE", setOf("chore"))),
        MiniQuest("text-friend", "Send a friend a quick message", record = MiniQuest.Record("LINK", setOf("follow_up"))),
        MiniQuest("avoided", "Open the task you have been avoiding", MiniQuest.Kind.AVOIDED_TASK),
        MiniQuest("window", "Look out of a window for a minute"),
        MiniQuest("breathe", "Take five slow breaths", record = MiniQuest.Record("CARE", setOf("calm_break"))),
        MiniQuest("walk", "Walk around for 3 minutes", record = MiniQuest.Record("HEAL", setOf("activity"))),
        MiniQuest("fruit", "Eat something fresh"),
        MiniQuest("bed", "Make your bed or smooth the sheets"),
        MiniQuest("dishes", "Wash or put away three dishes", record = MiniQuest.Record("BASE", setOf("chore"))),
        MiniQuest("inbox", "Clear three emails or messages"),
        MiniQuest("plan", "Write down tomorrow's top task"),
        MiniQuest("desk", "Clear your desk of one thing"),
        MiniQuest("sunlight", "Step outside for fresh air"),
        MiniQuest("posture", "Roll your shoulders and fix your posture"),
        MiniQuest("thanks", "Thank someone for something", record = MiniQuest.Record("LINK", setOf("follow_up"))),
        MiniQuest("song", "Listen to one song you love"),
        MiniQuest("laundry", "Start or put away a load of laundry", record = MiniQuest.Record("BASE", setOf("chore"))),
        MiniQuest("one-line", "Write one line about your day", record = MiniQuest.Record("CARE", setOf("kept"))),
        MiniQuest("phone-away", "Put your phone in another room for 10 minutes"),
        MiniQuest("eyes", "Rest your eyes: look far away for 20 seconds"),
        MiniQuest("small-step", "Do the first two minutes of something you are putting off"),
        MiniQuest(PET_QUEST, "Pet your buddy"),
        MiniQuest("snack", "Plan a healthy snack"),
        MiniQuest("bag", "Pack your bag for tomorrow"),
        MiniQuest("call", "Call or voice-message someone you miss", record = MiniQuest.Record("LINK", setOf("follow_up"))),
        MiniQuest("plants", "Water a plant or check on it", record = MiniQuest.Record("BASE", setOf("chore"))),
        MiniQuest("receipt", "File or bin one old receipt or paper"),
        MiniQuest("smile", "Do something that makes you smile"),
    )

    fun forDay(date: LocalDate, rerolled: Boolean = false, hidden: Set<String> = emptySet()): List<MiniQuest> {
        val off = if ("PLAN" in hidden) planOnly else emptySet()
        val first = pick(date, 0, emptySet(), off)
        val day = if (rerolled) pick(date, 17, first.map { it.id }.toSet(), off) else first
        return day.map { if (it.record != null && it.record.module in hidden) it.copy(record = null) else it }
    }

    private fun pick(date: LocalDate, salt: Int, not: Set<String>, off: Set<String>): List<MiniQuest> =
        pool.filter { it.id !in not }.shuffled(Random(date.toString().hashCode() * 31 + salt)).filter { it.id !in off }.take(PER_DAY)

    private val recordTexts = mapOf(
        "PLAN" to "Finish a task that is due",
        "CARE" to "Do a routine in Care",
        "HEAL" to "Log a drink in Heal",
        "MINT" to "Pay a bill that is due",
        "BASE" to "Do a chore that is due",
        "LINK" to "Do a to do that is due in Link",
    )

    const val MINT_CHECK = "check"
    const val MINT_BILL = "bill"
    private const val CHECK_TEXT = "Check an account balance in Mint"

    fun recordQuest(module: String, ref: String): MiniQuest =
        MiniQuest("record-" + module.lowercase(), if (module == "MINT" && ref == MINT_CHECK) CHECK_TEXT else recordTexts.getValue(module), from = module)

    fun chooseRecords(date: LocalDate, available: Map<String, String>, slots: Int): List<Pair<String, String>> =
        recordTexts.keys.shuffled(Random(date.toString().hashCode() * 31 + 5)).mapNotNull { m -> available[m]?.let { m to it } }.take(slots)

    fun withRecords(date: LocalDate, rerolled: Boolean, hidden: Set<String>, records: List<MiniQuest>): List<MiniQuest> {
        val tips = forDay(date, rerolled, hidden)
        if (records.isEmpty()) return tips
        val taken = records.mapNotNull { it.from }
        val sameAction = pool.filter { tip -> tip.record?.let { r -> r.module in taken && recordKinds[r.module].orEmpty().any { it in r.kinds } } == true }.map { it.id }.toSet()
        val firstThree = if (rerolled) forDay(date, false, hidden).map { it.id }.toSet() else emptySet()
        val off = if ("PLAN" in hidden) planOnly else emptySet()
        val spare = pool.filter { it.id !in firstThree && it.id !in off }.shuffled(Random(date.toString().hashCode() * 31 + 29))
        val filler = (tips + spare).distinctBy { it.id }.filter { it.id !in sameAction }
        return records.take(PER_DAY) + filler.take((PER_DAY - records.size).coerceAtLeast(0))
    }

    private val recordKinds = mapOf("HEAL" to setOf("participation"), "BASE" to setOf("chore"), "LINK" to setOf("follow_up"))
}
