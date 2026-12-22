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

/** [record] is the module record that is the very thing the quest asks for: making it ticks the quest, and tapping the quest opens it. */
data class MiniQuest(val id: String, val text: String, val kind: Kind = Kind.PLAIN, val record: Record? = null) {
    /** A module by name and the kinds of its paid actions that meet the quest. */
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

    /** The day's three. A quest that belongs to a module in [hidden] keeps its words but loses its record: it is ticked by hand. */
    fun forDay(date: LocalDate, rerolled: Boolean = false, hidden: Set<String> = emptySet()): List<MiniQuest> {
        val first = pick(date, 0, emptySet())
        val day = if (rerolled) pick(date, 17, first.map { it.id }.toSet()) else first
        return day.map { if (it.record != null && it.record.module in hidden) it.copy(record = null) else it }
    }

    private fun pick(date: LocalDate, salt: Int, not: Set<String>): List<MiniQuest> =
        pool.filter { it.id !in not }.shuffled(Random(date.toString().hashCode() * 31 + salt)).take(PER_DAY)
}
