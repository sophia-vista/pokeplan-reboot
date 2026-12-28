package app.pokeplan.world

import kotlin.math.abs
import kotlin.math.max

object DivePilot {
    const val LOW_PERCENT = 30
    const val AWAY_MOST = 400
    private const val HURRY = 260
    private const val CHASE = 9
    private const val FIRING = 10
    private const val RETREAT = 5
    private const val SPARE_PERCENT = 50
    private const val SPARE_HITS = 3
    private val far = setOf(DiveRange.LINE, DiveRange.ROOM)
    private val compass = (-1..1).flatMap { y -> (-1..1).map { x -> DiveSpot(x, y) } }.filter { it.x != 0 || it.y != 0 }

    fun waits(state: DiveState): Boolean =
        state.status != DiveStatus.PLAYING || state.atStairs || state.asks.isNotEmpty() || DivePerks.waiting(state)

    fun low(state: DiveState): Boolean = state.hero.hp * 100 < state.hero.maxHp * LOW_PERCENT

    fun turn(state: DiveState): DiveState {
        if (waits(state)) return state
        question(state)?.let { return state.copy(asks = listOf(it), alarmed = state.alarmed || it.kind == DiveAskKind.LOW, shopped = state.shopped || it.kind == DiveAskKind.SHOP, note = DiveNote.NONE) }
        val now = act(state)
        return if (now === state || now.turn == state.turn && !waits(now)) DeepDive.wait(state) else now
    }

    fun away(state: DiveState, turns: Int): DiveState {
        var now = state
        repeat(turns.coerceIn(0, AWAY_MOST)) {
            if (waits(now) || low(now)) return now
            now = turn(now).takeIf { it.status == DiveStatus.PLAYING } ?: return now
        }
        return now
    }

    private fun question(state: DiveState): DiveAsk? {
        val seen = state.foes.filter { DeepDive.visible(state, it.spot) }
        if (!state.alarmed && !state.fleeing && low(state)) seen.firstOrNull { !it.asleep }?.let { return DiveAsk(DiveAskKind.LOW, it.species) }
        if (state.heed == DiveHeed.ASK) seen.firstOrNull { it.id == DeepDive.KEEPER_ID && it.asleep }?.let { return DiveAsk(DiveAskKind.GUARD, it.species) }
        return DiveAsk(DiveAskKind.SHOP, DeepDive.KECLEON).takeIf { !state.shopped && state.keeper?.let { DeepDive.visible(state, it) } == true }
    }

    private fun act(state: DiveState): DiveState {
        val apple = state.bag.indexOf(DiveKind.APPLE)
        if (apple >= 0 && state.belly <= DeepDive.PECKISH) return DeepDive.use(state, apple)
        val rushed = state.fleeing || hurried(state)
        val route = Route(state)
        val step = goal(state, route, rushed)
        if (!rushed || step == null || state.foes.any { it.spot == step }) strike(state)?.let { return it }
        return if (step == null || step == state.hero.spot) DeepDive.wait(state) else DeepDive.step(state, step)
    }

    private fun hurried(state: DiveState) = state.arrived >= 0 && state.turn - state.arrived > HURRY

    private fun spared(state: DiveState, foe: DiveUnit) = foe.id == DeepDive.KEEPER_ID && foe.asleep && state.heed != DiveHeed.FIGHT

    private fun strike(state: DiveState): DiveState? {
        val beside = state.foes.filter { !spared(state, it) && DeepDive.canStep(state.map, state.hero.spot, it.spot, DivePerks.swims(state)) }.minByOrNull { it.hp }
        val moves = DiveGrid.best(state) { !spared(state, it) }
        val chosen = moves.firstOrNull { state.moves[it.first] == state.first } ?: moves.maxByOrNull { it.second }
        if (beside != null && (chosen == null || saves(state, beside))) return DeepDive.step(state, beside.spot)
        return chosen?.let { DeepDive.cast(state, it.first) }
    }

    private fun saves(state: DiveState, foe: DiveUnit): Boolean =
        state.stance == DiveStance.SAVE && !foe.strong && foe.species != DeepDive.KECLEON &&
            state.hero.hp * 100 >= state.hero.maxHp * SPARE_PERCENT && DeepDive.hits(state, foe) <= SPARE_HITS

    private fun goal(state: DiveState, route: Route, rushed: Boolean): DiveSpot? {
        val boss = state.foes.firstOrNull { it.boss }
        val seen = { spot: DiveSpot -> spot.y * state.map.first().length + spot.x in state.seen }
        if (!rushed) hunt(state, route)?.let { return it }
        if (boss != null && seen(boss.spot)) route.toward(setOf(boss.spot))?.let { return it }
        if (!rushed) {
            val wanted = state.items.filter { wanted(state, it) && seen(it.spot) }.map { it.spot }.toSet()
            route.toward(wanted)?.let { return it }
        }
        if (boss == null && seen(state.stairs)) route.toward(setOf(state.stairs))?.let { return it }
        return route.unseen(seen) ?: route.toward(setOf(boss?.spot ?: state.stairs))
    }

    private fun wanted(state: DiveState, item: DiveItem): Boolean = item.price == 0 && when (item.kind) {
        DiveKind.APPLE, DiveKind.PEBBLE -> state.bag.size < state.bagSize
        DiveKind.CHEST -> state.foes.none { it.id == DeepDive.KEEPER_ID }
        else -> true
    }

    private fun hunt(state: DiveState, route: Route): DiveSpot? {
        val prey = state.foes.filter { !spared(state, it) && DeepDive.visible(state, it.spot) }
        if (prey.isEmpty()) return null
        if (state.stance != DiveStance.AWAY) return route.toward(prey.map { it.spot }.toSet(), CHASE)
        val awake = prey.filter { !it.asleep }
        if (awake.size > 1 && hall(state, state.hero.spot).not()) route.near(RETREAT) { hall(state, it) }?.let { return it }
        if (awake.any { comes(state, it) }) return state.hero.spot
        val targets = if (ranged(state)) prey.flatMap { firing(state, it.spot) } else awake.map { it.spot }
        return route.toward(targets.toSet(), CHASE) ?: route.toward(prey.filter { it.strong }.map { it.spot }.toSet(), CHASE)
    }

    private fun hall(state: DiveState, spot: DiveSpot) = state.rooms.isNotEmpty() && state.rooms.none { spot in it }

    private fun comes(state: DiveState, foe: DiveUnit): Boolean =
        foe.lastSeen == state.hero.spot && DiveMoves.attack(DiveMoves.signature(foe.species))?.range !in far

    private fun ranged(state: DiveState): Boolean = state.moves.indices.any { slot ->
        state.pp.getOrElse(slot) { 0 } > 0 && DiveMoves.attack(state.moves[slot])?.range == DiveRange.LINE
    }

    private fun firing(state: DiveState, foe: DiveSpot): List<DiveSpot> = compass.flatMap { dir ->
        (1..FIRING).map { DiveSpot(foe.x + dir.x * it, foe.y + dir.y * it) }
            .takeWhile { (state.map.getOrNull(it.y)?.getOrNull(it.x) ?: DiveFloors.WALL) != DiveFloors.WALL }
            .drop(1).filter { DeepDive.visible(state, it) }
    }

    fun passable(state: DiveState, guard: DiveSpot): Boolean =
        state.stairs in DeepDive.distances(state.map.mapIndexed { y, row -> row.mapIndexed { x, c -> if (apart(DiveSpot(x, y), guard) <= 1) DiveFloors.WALL else c }.joinToString("") }, state.hero.spot)

    private fun apart(a: DiveSpot, b: DiveSpot) = max(abs(a.x - b.x), abs(a.y - b.y))

    private class Route(private val state: DiveState) {
        private val from = state.hero.spot
        private val swims = DivePerks.swims(state)
        private val shut = (listOfNotNull(state.keeper) + state.items.filter { it.price > 0 }.map { it.spot }).toSet()
        private val careful = shut + state.traps.filter { it.seen }.map { it.spot } +
            state.foes.filter { spared(state, it) }.flatMap { foe -> compass.map { DiveSpot(foe.spot.x + it.x, foe.spot.y + it.y) } + foe.spot } +
            listOfNotNull(state.stairs.takeIf { state.foes.any { it.boss } })

        private fun search(closed: Set<DiveSpot>, most: Int, found: (DiveSpot) -> Boolean): DiveSpot? {
            val came = hashMapOf(from to from)
            var ring = listOf(from)
            repeat(most) {
                val next = mutableListOf<DiveSpot>()
                for (at in ring) for (spot in DeepDive.around(state.map, at, swims)) {
                    if (spot in came || (spot in closed && !found(spot))) continue
                    came[spot] = at
                    if (found(spot)) {
                        var back = spot
                        while (came.getValue(back) != from) back = came.getValue(back)
                        return back
                    }
                    next += spot
                }
                ring = next
                if (ring.isEmpty()) return null
            }
            return null
        }

        private fun either(most: Int, found: (DiveSpot) -> Boolean): DiveSpot? = search(careful, most, found) ?: search(shut, most, found)

        fun toward(goals: Set<DiveSpot>, most: Int = Int.MAX_VALUE): DiveSpot? =
            if (goals.isEmpty() || from in goals) null else if (most < Int.MAX_VALUE) search(careful, most) { it in goals } else either(most) { it in goals }

        fun near(most: Int, found: (DiveSpot) -> Boolean): DiveSpot? = search(careful, most, found)

        fun unseen(seen: (DiveSpot) -> Boolean): DiveSpot? = either(Int.MAX_VALUE) { it !in shut && !seen(it) }
    }
}
