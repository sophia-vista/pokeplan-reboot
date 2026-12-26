package app.pokeplan.world

import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
data class DiveSpot(val x: Int, val y: Int)

@Serializable
data class DiveUnit(val species: Int, val spot: DiveSpot, val hp: Int, val maxHp: Int, val id: Int = 0)

enum class DiveStatus { PLAYING, CLEARED, FAINTED }

enum class DiveNote { NONE, HIT, HURT, BEAT, PARTNER_DOWN, STAIRS }

@Serializable
data class DiveState(
    val floor: Int,
    val map: List<String>,
    val stairs: DiveSpot,
    val hero: DiveUnit,
    val partner: DiveUnit,
    val foes: List<DiveUnit>,
    val seed: Long,
    val turn: Int = 0,
    val status: DiveStatus = DiveStatus.PLAYING,
    val note: DiveNote = DiveNote.NONE,
    val noteSpecies: Int = 0,
    val atStairs: Boolean = false,
)

object DeepDive {
    const val FLOORS = 5
    const val HERO_HP = 40
    const val PARTNER_HP = 30
    const val REGEN_EVERY = 2
    const val STAIRS_HEAL = 12
    const val SIGHT = 6
    const val SAFE_DISTANCE = 6
    val heroes = listOf(393, 390, 387)
    val foeSpecies = listOf(422, 98, 90, 140, 222)

    fun partnerFor(hero: Int): Int = if (hero == 390) 393 else 390

    fun open(map: List<String>, s: DiveSpot): Boolean = map.getOrNull(s.y)?.getOrNull(s.x) == '.'

    fun canStep(map: List<String>, from: DiveSpot, to: DiveSpot): Boolean =
        open(map, to) && abs(to.x - from.x) <= 1 && abs(to.y - from.y) <= 1 &&
            (to.x == from.x || to.y == from.y || (open(map, DiveSpot(to.x, from.y)) && open(map, DiveSpot(from.x, to.y))))

    private fun around(map: List<String>, from: DiveSpot): List<DiveSpot> =
        (-1..1).flatMap { dy -> (-1..1).map { dx -> DiveSpot(from.x + dx, from.y + dy) } }.filter { it != from && canStep(map, from, it) }

    fun distances(map: List<String>, from: DiveSpot): Map<DiveSpot, Int> {
        val far = hashMapOf(from to 0)
        val queue = ArrayDeque(listOf(from))
        while (queue.isNotEmpty()) {
            val at = queue.removeFirst()
            around(map, at).forEach { next -> if (next !in far) { far[next] = far.getValue(at) + 1; queue.add(next) } }
        }
        return far
    }

    fun start(map: List<String>, stairs: DiveSpot, seed: Long, hero: Int): DiveState {
        val lead = DiveUnit(hero, stairs, HERO_HP, HERO_HP)
        val friend = DiveUnit(partnerFor(hero), stairs, PARTNER_HP, PARTNER_HP)
        return lay(DiveState(1, map, stairs, lead, friend, emptyList(), seed), 1, map, stairs)
    }

    fun descend(state: DiveState, map: List<String>, stairs: DiveSpot): DiveState =
        if (!state.atStairs || state.status != DiveStatus.PLAYING) state
        else lay(state.copy(hero = state.hero.copy(hp = (state.hero.hp + STAIRS_HEAL).coerceAtMost(state.hero.maxHp))), state.floor + 1, map, stairs)

    private fun lay(state: DiveState, floor: Int, map: List<String>, stairs: DiveSpot): DiveState {
        val random = Random(state.seed * 31 + floor)
        val far = distances(map, stairs)
        val cells = far.keys.sortedWith(compareBy({ far.getValue(it) }, { it.y }, { it.x }))
        val entry = cells.drop(cells.size * 3 / 4).random(random)
        val from = distances(map, entry)
        val beside = around(map, entry).firstOrNull { it != stairs } ?: entry
        val room = cells.filter { (from[it] ?: 0) >= SAFE_DISTANCE && it != stairs }.shuffled(random)
        val hp = 8 + 3 * floor
        val foes = room.take(2 + floor / 2).mapIndexed { i, spot -> DiveUnit(foeSpecies.random(random), spot, hp, hp, i + 1) }
        val partner = state.partner.copy(spot = beside, hp = if (state.partner.hp <= 0) PARTNER_HP else state.partner.hp)
        return state.copy(
            floor = floor, map = map, stairs = stairs, hero = state.hero.copy(spot = entry), partner = partner, foes = foes,
            atStairs = false, note = DiveNote.NONE,
        )
    }

    fun step(state: DiveState, to: DiveSpot): DiveState {
        if (state.status != DiveStatus.PLAYING || state.atStairs) return state
        val from = state.hero.spot
        if (!canStep(state.map, from, to)) return state
        val random = Random(state.seed * 7919 + state.floor * 100_000L + state.turn)
        var now = state.copy(note = DiveNote.NONE)
        val foe = now.foes.firstOrNull { it.spot == to }
        if (foe != null) now = strike(now, foe, 6 + random.nextInt(4), random)
        else {
            val partner = if (now.partner.spot == to && now.partner.hp > 0) now.partner.copy(spot = from) else now.partner
            now = now.copy(hero = now.hero.copy(spot = to), partner = partner)
            if (to == now.stairs) {
                return if (now.floor >= FLOORS) now.copy(status = DiveStatus.CLEARED, turn = now.turn + 1)
                else now.copy(atStairs = true, note = DiveNote.STAIRS, turn = now.turn + 1)
            }
        }
        return others(now, random)
    }

    fun next(state: DiveState, target: DiveSpot): DiveSpot? {
        val from = state.hero.spot
        val straight = DiveSpot(from.x + (target.x - from.x).coerceIn(-1, 1), from.y + (target.y - from.y).coerceIn(-1, 1))
        if (straight == target || !open(state.map, target)) return straight.takeIf { canStep(state.map, from, it) }
        val far = distances(state.map, target)
        return around(state.map, from).filter { it in far }.minByOrNull { far.getValue(it) * 10 + apart(it, straight) }
    }

    fun wait(state: DiveState): DiveState =
        if (state.status != DiveStatus.PLAYING || state.atStairs) state
        else others(state.copy(note = DiveNote.NONE), Random(state.seed * 7919 + state.floor * 100_000L + state.turn))

    private fun strike(state: DiveState, foe: DiveUnit, damage: Int, random: Random): DiveState {
        val left = foe.hp - damage
        return state.copy(
            foes = if (left <= 0) state.foes.filter { it.id != foe.id } else state.foes.map { if (it.id == foe.id) it.copy(hp = left) else it },
            note = if (left <= 0) DiveNote.BEAT else DiveNote.HIT, noteSpecies = foe.species,
        )
    }

    private fun adjacent(map: List<String>, a: DiveSpot, b: DiveSpot) = a != b && canStep(map, a, b)

    private fun toward(map: List<String>, from: DiveSpot, goal: DiveSpot, taken: Set<DiveSpot>): DiveSpot {
        val far = distances(map, goal)
        return around(map, from).filter { it !in taken && it in far }.minByOrNull { far.getValue(it) }
            ?.takeIf { far.getValue(it) < (far[from] ?: Int.MAX_VALUE) } ?: from
    }

    private fun apart(a: DiveSpot, b: DiveSpot) = max(abs(a.x - b.x), abs(a.y - b.y))

    private fun others(state: DiveState, random: Random): DiveState {
        var now = state
        if (now.partner.hp > 0) {
            val target = now.foes.firstOrNull { adjacent(now.map, now.partner.spot, it.spot) }
            now = if (target != null) strike(now, target, 4 + random.nextInt(4), random).let { if (now.note == DiveNote.NONE) it else it.copy(note = now.note, noteSpecies = now.noteSpecies) }
            else if (apart(now.partner.spot, now.hero.spot) > 1) {
                val taken = now.foes.map { it.spot }.toSet() + now.hero.spot
                now.copy(partner = now.partner.copy(spot = toward(now.map, now.partner.spot, now.hero.spot, taken)))
            } else now
        }
        for (id in now.foes.map { it.id }) {
            val foe = now.foes.first { it.id == id }
            val partnerUp = now.partner.hp > 0
            val damage = 1 + random.nextInt(2 + now.floor / 2)
            if (adjacent(now.map, foe.spot, now.hero.spot)) {
                val hp = (now.hero.hp - damage).coerceAtLeast(0)
                now = now.copy(hero = now.hero.copy(hp = hp), note = DiveNote.HURT, noteSpecies = foe.species)
                if (hp == 0) return now.copy(status = DiveStatus.FAINTED, turn = now.turn + 1)
            } else if (partnerUp && adjacent(now.map, foe.spot, now.partner.spot)) {
                val hp = (now.partner.hp - damage).coerceAtLeast(0)
                now = now.copy(partner = now.partner.copy(hp = hp), note = if (hp == 0) DiveNote.PARTNER_DOWN else now.note)
            } else {
                val taken = now.foes.map { it.spot }.toSet() + now.hero.spot + if (partnerUp) setOf(now.partner.spot) else emptySet()
                val next = if (apart(foe.spot, now.hero.spot) <= SIGHT) toward(now.map, foe.spot, now.hero.spot, taken)
                else around(now.map, foe.spot).filter { it !in taken }.randomOrNull(random) ?: foe.spot
                now = now.copy(foes = now.foes.map { if (it.id == id) it.copy(spot = next) else it })
            }
        }
        val turn = now.turn + 1
        val healed = if (turn % REGEN_EVERY == 0) now.hero.copy(hp = (now.hero.hp + 1).coerceAtMost(now.hero.maxHp)) else now.hero
        return now.copy(hero = healed, turn = turn)
    }
}
