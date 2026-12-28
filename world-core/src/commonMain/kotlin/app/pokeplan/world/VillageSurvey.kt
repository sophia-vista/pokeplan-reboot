package app.pokeplan.world

enum class VillageAsk { TURN_BACK, AGILE, GUEST }

data class VillageTask(val foe: VillageFoe, val ask: VillageAsk, val goal: Int) {
    val words: String get() = when (ask) {
        VillageAsk.TURN_BACK -> "Turn back $goal ${foe.label}"
        VillageAsk.AGILE -> "$goal ${foe.label}, agile style"
        VillageAsk.GUEST -> "$goal ${foe.label} with a guest"
    }

    fun count(state: VillageState): Int = when (ask) {
        VillageAsk.TURN_BACK -> state.turned
        VillageAsk.AGILE -> state.agile
        VillageAsk.GUEST -> state.guest
    }[foe] ?: 0

    fun done(state: VillageState): Boolean = count(state) >= goal
}

object VillageSurvey {
    const val ENAMORUS = 905
    private const val TURN_BACK = 50
    private const val AGILE = 20
    private const val GUEST = 10

    val foes: List<VillageFoe> = VillageFoe.entries.filter { !it.noble }
    val tasks: List<VillageTask> = foes.flatMap { listOf(VillageTask(it, VillageAsk.TURN_BACK, TURN_BACK), VillageTask(it, VillageAsk.AGILE, AGILE), VillageTask(it, VillageAsk.GUEST, GUEST)) }

    fun done(state: VillageState): Int = tasks.count { it.done(state) }

    fun next(state: VillageState, most: Int): List<VillageTask> =
        tasks.filter { !it.done(state) && it.count(state) > 0 }.sortedByDescending { it.count(state).toDouble() / it.goal }.take(most)

    fun complete(state: VillageState): Boolean = state.placesHeld == VillagePlace.entries.size && done(state) == tasks.size
}
