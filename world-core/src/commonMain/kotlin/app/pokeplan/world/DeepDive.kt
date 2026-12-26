package app.pokeplan.world

import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
data class DiveSpot(val x: Int, val y: Int)

@Serializable
data class DiveUnit(val species: Int, val spot: DiveSpot, val hp: Int, val maxHp: Int, val id: Int = 0, val boss: Boolean = false)

enum class DiveStatus { PLAYING, CLEARED, FAINTED, LEFT }

enum class DiveKind { APPLE, PEBBLE, TREASURE, GUMMI }

enum class DiveSnare { POISON, WARP, SLUMBER, TRIP }

enum class DiveMove(val pp: Int) { SHOT(5), BURST(3) }

enum class DiveSkill(val title: String, val does: String, val iq: Int) {
    TRAP_SEER("Trap Seer", "Traps are always visible", 3),
    TYPE_MASTER("Type Master", "Attacks hit 25% harder", 6),
    SURVIVOR("Survivor", "Survive one knockout per run", 10),
    PP_SAVER("PP Saver", "Moves get 2 more uses", 15),
}

enum class DiveUpgrade(val title: String, val does: String, val most: Int, val price: Int) {
    HEALTH("Hearty", "Start with 5 more health", 4, 80),
    BAG("Bigger Bag", "Carry 1 more thing", 2, 150),
    PACKED("Packed Lunch", "Start with an Apple", 1, 120),
}

class DiveDungeon(val title: String, val tiles: String, val floors: Int, val depth: Int, val foes: List<Int>, val boss: Int, val recruit: Int)

@Serializable
data class DiveProgress(
    val treasure: Int = 0,
    val iq: Int = 0,
    val off: Set<DiveSkill> = emptySet(),
    val upgrades: Map<DiveUpgrade, Int> = emptyMap(),
    val cleared: Set<Int> = emptySet(),
)

@Serializable
data class DiveItem(val kind: DiveKind, val spot: DiveSpot, val amount: Int = 0)

@Serializable
data class DiveTrap(val kind: DiveSnare, val spot: DiveSpot, val seen: Boolean = false)

enum class DiveNote {
    NONE, HIT, HURT, BEAT, PARTNER_DOWN, STAIRS, FOUND, BAG_FULL, ATE, THREW, NO_TARGET, POISON, WARP, SLUMBER, TRIP,
    BOSS_FIRST, LEVEL, SURVIVED, NO_PP,
}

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
    val items: List<DiveItem> = emptyList(),
    val traps: List<DiveTrap> = emptyList(),
    val bag: List<DiveKind> = emptyList(),
    val treasure: Int = 0,
    val dungeon: Int = 0,
    val skills: Set<DiveSkill> = emptySet(),
    val bagSize: Int = 4,
    val pp: List<Int> = listOf(5, 3),
    val partnerPp: List<Int> = listOf(4, 2),
    val beaten: Int = 0,
    val gummis: Int = 0,
    val saved: Boolean = false,
    val settled: Boolean = false,
)

object DeepDive {
    const val HERO_HP = 40
    const val PARTNER_HP = 30
    const val REGEN_EVERY = 2
    const val STAIRS_HEAL = 12
    const val SIGHT = 6
    const val SAFE_DISTANCE = 6
    const val APPLE_HEAL = 20
    const val PEBBLE_DAMAGE = 12
    const val PEBBLE_RANGE = 4
    const val SHOT_RANGE = 4
    const val POISON_DAMAGE = 8
    const val TRAPS = 3
    const val SKILLS_ON = 3
    const val BEATS_PER_LEVEL = 3
    const val LEVEL_HP = 4
    const val ENDLESS = 3
    val heroes = listOf(393, 390, 387)

    val dungeons = listOf(
        DiveDungeon("Beach Cave", "beach-cave", 5, 0, listOf(422, 98, 90, 140, 222), 99, 298),
        DiveDungeon("Drenched Bluff", "drenched-bluff", 10, 2, listOf(72, 116, 138, 194, 339), 139, 399),
        DiveDungeon("Apple Woods", "apple-woods", 15, 4, listOf(10, 13, 43, 69, 273), 275, 192),
        DiveDungeon("Crystal Cave", "crystal-cave", 0, 6, listOf(41, 74, 95, 302, 304), 0, 0),
    )

    fun partnerFor(hero: Int): Int = if (hero == 390) 393 else 390

    fun level(state: DiveState): Int = 1 + state.beaten / BEATS_PER_LEVEL

    fun unlocked(progress: DiveProgress, dungeon: Int): Boolean =
        dungeon == 0 || (dungeon in dungeons.indices && dungeon - 1 in progress.cleared)

    fun known(progress: DiveProgress): List<DiveSkill> = DiveSkill.entries.filter { progress.iq >= it.iq }

    fun active(progress: DiveProgress): Set<DiveSkill> = known(progress).filter { it !in progress.off }.take(SKILLS_ON).toSet()

    fun toggle(progress: DiveProgress, skill: DiveSkill): DiveProgress = when {
        skill !in known(progress) -> progress
        skill in active(progress) -> progress.copy(off = progress.off + skill)
        else -> {
            val on = active(progress)
            val drop = if (on.size >= SKILLS_ON) setOf(on.first()) else emptySet()
            progress.copy(off = progress.off - skill + drop)
        }
    }

    fun rank(progress: DiveProgress, upgrade: DiveUpgrade): Int = progress.upgrades[upgrade] ?: 0

    fun price(progress: DiveProgress, upgrade: DiveUpgrade): Int? =
        if (rank(progress, upgrade) >= upgrade.most) null else upgrade.price * (rank(progress, upgrade) + 1)

    fun buy(progress: DiveProgress, upgrade: DiveUpgrade): DiveProgress {
        val price = price(progress, upgrade) ?: return progress
        if (progress.treasure < price) return progress
        return progress.copy(treasure = progress.treasure - price, upgrades = progress.upgrades + (upgrade to rank(progress, upgrade) + 1))
    }

    fun settle(progress: DiveProgress, state: DiveState): Pair<DiveProgress, DiveState> {
        if (state.status == DiveStatus.PLAYING || state.settled) return progress to state
        val won = state.status == DiveStatus.CLEARED
        return progress.copy(
            treasure = progress.treasure + state.treasure,
            iq = progress.iq + state.gummis,
            cleared = if (won) progress.cleared + state.dungeon else progress.cleared,
        ) to state.copy(settled = true)
    }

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

    fun start(map: List<String>, stairs: DiveSpot, seed: Long, hero: Int, dungeon: Int = 0, progress: DiveProgress = DiveProgress()): DiveState {
        val health = HERO_HP + 5 * rank(progress, DiveUpgrade.HEALTH)
        val lead = DiveUnit(hero, stairs, health, health)
        val friend = DiveUnit(partnerFor(hero), stairs, PARTNER_HP, PARTNER_HP)
        val state = DiveState(
            1, map, stairs, lead, friend, emptyList(), seed, dungeon = dungeon, skills = active(progress),
            bagSize = 4 + rank(progress, DiveUpgrade.BAG),
            bag = if (rank(progress, DiveUpgrade.PACKED) > 0) listOf(DiveKind.APPLE) else emptyList(),
        )
        return lay(state, 1, map, stairs)
    }

    fun descend(state: DiveState, map: List<String>, stairs: DiveSpot): DiveState =
        if (!state.atStairs || state.status != DiveStatus.PLAYING) state
        else lay(state.copy(hero = state.hero.copy(hp = (state.hero.hp + STAIRS_HEAL).coerceAtMost(state.hero.maxHp))), state.floor + 1, map, stairs)

    private fun uses(state: DiveState, move: DiveMove) = move.pp + if (DiveSkill.PP_SAVER in state.skills) 2 else 0

    private fun lay(state: DiveState, floor: Int, map: List<String>, stairs: DiveSpot): DiveState {
        val dungeon = dungeons[state.dungeon]
        val random = Random(state.seed * 31 + floor)
        val far = distances(map, stairs)
        val cells = far.keys.sortedWith(compareBy({ far.getValue(it) }, { it.y }, { it.x }))
        val entry = cells.drop(cells.size * 3 / 4).random(random)
        val from = distances(map, entry)
        val beside = around(map, entry).firstOrNull { it != stairs } ?: entry
        val room = cells.filter { (from[it] ?: 0) >= SAFE_DISTANCE && it != stairs }.shuffled(random)
        val depth = dungeon.depth + floor
        val hp = 11 + 3 * depth
        val count = (3 + depth / 3).coerceAtMost(8)
        val pack = room.take(count).mapIndexed { i, spot -> DiveUnit(dungeon.foes.random(random), spot, hp, hp, i + 1) }
        val chief = if (floor == dungeon.floors && dungeon.boss > 0) {
            room.drop(count).firstOrNull()?.let { DiveUnit(dungeon.boss, it, 40 + 4 * depth, 40 + 4 * depth, BOSS_ID, true) }
        } else null
        val foes = pack + listOfNotNull(chief)
        val partner = state.partner.copy(spot = beside, hp = if (state.partner.hp <= 0) PARTNER_HP else state.partner.hp)
        val taken = foes.map { it.spot }.toSet() + entry + beside + stairs
        val spots = cells.filter { it !in taken && around(map, it).size >= 5 }.shuffled(random).toMutableList()
        fun spot(): DiveSpot? = spots.removeFirstOrNull()
        val kinds = listOfNotNull(
            DiveKind.TREASURE, DiveKind.TREASURE, DiveKind.APPLE,
            DiveKind.PEBBLE.takeIf { random.nextBoolean() }, DiveKind.GUMMI.takeIf { random.nextInt(5) < 2 },
        )
        val items = kinds.mapNotNull { kind ->
            spot()?.let { DiveItem(kind, it, if (kind == DiveKind.TREASURE) depth * 6 + random.nextInt(10) else 0) }
        }
        val traps = (1..TRAPS).mapNotNull {
            spot()?.let { DiveTrap(DiveSnare.entries.random(random), it, DiveSkill.TRAP_SEER in state.skills) }
        }
        val next = state.copy(
            floor = floor, map = map, stairs = stairs, hero = state.hero.copy(spot = entry), partner = partner, foes = foes,
            atStairs = false, note = DiveNote.NONE, items = items, traps = traps, partnerPp = listOf(4, 2),
        )
        return next.copy(pp = DiveMove.entries.map { uses(next, it) })
    }

    private fun dice(state: DiveState) = Random(state.seed * 7919 + state.floor * 100_000L + state.turn)

    private fun ready(state: DiveState) = state.status == DiveStatus.PLAYING && !state.atStairs

    private fun power(state: DiveState, base: Int): Int {
        val grown = base + level(state) - 1
        return if (DiveSkill.TYPE_MASTER in state.skills) grown * 5 / 4 else grown
    }

    fun step(state: DiveState, to: DiveSpot): DiveState {
        if (!ready(state)) return state
        val from = state.hero.spot
        if (!canStep(state.map, from, to)) return state
        val random = dice(state)
        var now = state.copy(note = DiveNote.NONE)
        val foe = now.foes.firstOrNull { it.spot == to }
        if (foe != null) now = strike(now, foe, power(now, 6 + random.nextInt(4)))
        else {
            val partner = if (now.partner.spot == to && now.partner.hp > 0) now.partner.copy(spot = from) else now.partner
            now = now.copy(hero = now.hero.copy(spot = to), partner = partner)
            if (to == now.stairs) {
                val dungeon = dungeons[now.dungeon]
                if (now.foes.any { it.boss }) return others(now.copy(note = DiveNote.BOSS_FIRST), random)
                return if (now.floor == dungeon.floors) end(now.copy(turn = now.turn + 1), DiveStatus.CLEARED)
                else now.copy(atStairs = true, note = DiveNote.STAIRS, turn = now.turn + 1)
            }
            now = pickUp(now)
            val trap = now.traps.firstOrNull { it.spot == to }
            if (trap != null) return spring(now, trap, random)
        }
        return others(now, random)
    }

    fun cast(state: DiveState, move: DiveMove): DiveState {
        if (!ready(state)) return state
        if (state.pp[move.ordinal] <= 0) return state.copy(note = DiveNote.NO_PP)
        val here = state.hero.spot
        val targets = when (move) {
            DiveMove.SHOT -> listOfNotNull(state.foes.filter { apart(it.spot, here) <= SHOT_RANGE }.minByOrNull { apart(it.spot, here) })
            DiveMove.BURST -> state.foes.filter { apart(it.spot, here) <= 1 }
        }
        if (targets.isEmpty()) return state.copy(note = DiveNote.NO_TARGET)
        val random = dice(state)
        val damage = power(state, if (move == DiveMove.SHOT) 11 else 9)
        val spent = state.copy(pp = state.pp.mapIndexed { i, n -> if (i == move.ordinal) n - 1 else n })
        return others(targets.fold(spent) { at, foe -> strike(at, foe, damage) }, random)
    }

    private fun pickUp(state: DiveState): DiveState {
        val item = state.items.firstOrNull { it.spot == state.hero.spot } ?: return state
        val rest = state.items - item
        return when {
            item.kind == DiveKind.TREASURE -> state.copy(items = rest, treasure = state.treasure + item.amount, note = DiveNote.FOUND)
            item.kind == DiveKind.GUMMI -> state.copy(items = rest, gummis = state.gummis + 1, note = DiveNote.FOUND)
            state.bag.size >= state.bagSize -> state.copy(note = DiveNote.BAG_FULL)
            else -> state.copy(items = rest, bag = state.bag + item.kind, note = DiveNote.FOUND)
        }
    }

    private fun spring(state: DiveState, trap: DiveTrap, random: Random): DiveState {
        val shown = state.copy(traps = state.traps.map { if (it.spot == trap.spot) it.copy(seen = true) else it })
        return when (trap.kind) {
            DiveSnare.POISON -> others(shown.copy(hero = shown.hero.copy(hp = (shown.hero.hp - POISON_DAMAGE).coerceAtLeast(1))), random)
                .let { it.copy(note = if (it.status == DiveStatus.PLAYING) DiveNote.POISON else it.note) }
            DiveSnare.WARP -> {
                val taken = shown.foes.map { it.spot }.toSet() + shown.partner.spot + shown.stairs + shown.hero.spot
                val to = distances(shown.map, shown.stairs).keys.filter { it !in taken }.sortedWith(compareBy({ it.y }, { it.x })).random(random)
                others(shown.copy(hero = shown.hero.copy(spot = to)), random).let { it.copy(note = DiveNote.WARP) }
            }
            DiveSnare.SLUMBER -> {
                var asleep = shown
                repeat(3) { if (asleep.status == DiveStatus.PLAYING) asleep = others(asleep, random) }
                if (asleep.status == DiveStatus.PLAYING) asleep.copy(note = DiveNote.SLUMBER) else asleep
            }
            DiveSnare.TRIP -> others(shown.copy(bag = shown.bag.dropLast(1)), random).let { it.copy(note = DiveNote.TRIP) }
        }
    }

    private fun end(state: DiveState, status: DiveStatus): DiveState {
        val kept = if (status == DiveStatus.FAINTED) state.treasure / 2 else state.treasure
        return state.copy(status = status, atStairs = false, treasure = kept)
    }

    fun leave(state: DiveState): DiveState =
        if (!state.atStairs || state.status != DiveStatus.PLAYING) state else end(state, DiveStatus.LEFT)

    fun use(state: DiveState, slot: Int): DiveState {
        if (!ready(state)) return state
        val kind = state.bag.getOrNull(slot) ?: return state
        val random = dice(state)
        val bag = state.bag.filterIndexed { i, _ -> i != slot }
        return when (kind) {
            DiveKind.APPLE -> others(state.copy(bag = bag, hero = state.hero.copy(hp = (state.hero.hp + APPLE_HEAL).coerceAtMost(state.hero.maxHp)), note = DiveNote.ATE), random)
            DiveKind.PEBBLE -> {
                val foe = state.foes.filter { apart(it.spot, state.hero.spot) <= PEBBLE_RANGE }.minByOrNull { apart(it.spot, state.hero.spot) }
                    ?: return state.copy(note = DiveNote.NO_TARGET)
                val hit = strike(state.copy(bag = bag), foe, PEBBLE_DAMAGE)
                others(hit.copy(note = if (hit.note == DiveNote.HIT) DiveNote.THREW else hit.note), random)
            }
            DiveKind.TREASURE, DiveKind.GUMMI -> state
        }
    }

    fun next(state: DiveState, target: DiveSpot): DiveSpot? {
        val from = state.hero.spot
        val straight = DiveSpot(from.x + (target.x - from.x).coerceIn(-1, 1), from.y + (target.y - from.y).coerceIn(-1, 1))
        if (straight == target || !open(state.map, target)) return straight.takeIf { canStep(state.map, from, it) }
        val far = distances(state.map, target)
        return around(state.map, from).filter { it in far }.minByOrNull { far.getValue(it) * 10 + apart(it, straight) }
    }

    fun wait(state: DiveState): DiveState =
        if (!ready(state)) state else others(state.copy(note = DiveNote.NONE), dice(state))

    private fun strike(state: DiveState, foe: DiveUnit, damage: Int): DiveState {
        val left = foe.hp - damage
        if (left > 0) return state.copy(foes = state.foes.map { if (it.id == foe.id) it.copy(hp = left) else it }, note = DiveNote.HIT, noteSpecies = foe.species)
        val beaten = state.beaten + 1
        val grew = beaten % BEATS_PER_LEVEL == 0
        val hero = if (grew) state.hero.copy(hp = state.hero.hp + LEVEL_HP, maxHp = state.hero.maxHp + LEVEL_HP) else state.hero
        return state.copy(
            foes = state.foes.filter { it.id != foe.id }, beaten = beaten, hero = hero,
            note = if (grew) DiveNote.LEVEL else DiveNote.BEAT, noteSpecies = foe.species,
        )
    }

    private fun adjacent(map: List<String>, a: DiveSpot, b: DiveSpot) = a != b && canStep(map, a, b)

    private fun toward(map: List<String>, from: DiveSpot, goal: DiveSpot, taken: Set<DiveSpot>): DiveSpot {
        val far = distances(map, goal)
        return around(map, from).filter { it !in taken && it in far }.minByOrNull { far.getValue(it) }
            ?.takeIf { far.getValue(it) < (far[from] ?: Int.MAX_VALUE) } ?: from
    }

    private fun apart(a: DiveSpot, b: DiveSpot) = max(abs(a.x - b.x), abs(a.y - b.y))

    private fun partnerTurn(state: DiveState, random: Random): DiveState {
        if (state.partner.hp <= 0) return state
        val here = state.partner.spot
        val close = state.foes.filter { adjacent(state.map, here, it.spot) }
        fun spend(move: DiveMove, from: DiveState) = from.copy(partnerPp = from.partnerPp.mapIndexed { i, n -> if (i == move.ordinal) n - 1 else n })
        val acted = when {
            close.size >= 2 && state.partnerPp[DiveMove.BURST.ordinal] > 0 ->
                close.fold(spend(DiveMove.BURST, state)) { at, foe -> strike(at, foe, 6 + level(state)) }
            close.isNotEmpty() -> strike(state, close.first(), 3 + level(state) + random.nextInt(4))
            else -> {
                val far = state.foes.filter { apart(it.spot, here) <= 3 }.minByOrNull { apart(it.spot, here) }
                if (far != null && state.partnerPp[DiveMove.SHOT.ordinal] > 0) strike(spend(DiveMove.SHOT, state), far, 6 + level(state))
                else if (apart(here, state.hero.spot) > 1) {
                    val taken = state.foes.map { it.spot }.toSet() + state.hero.spot
                    return state.copy(partner = state.partner.copy(spot = toward(state.map, here, state.hero.spot, taken)))
                } else return state
            }
        }
        return if (state.note == DiveNote.NONE) acted else acted.copy(note = state.note, noteSpecies = state.noteSpecies)
    }

    private fun others(state: DiveState, random: Random): DiveState {
        var now = partnerTurn(state, random)
        val depth = dungeons[now.dungeon].depth + now.floor
        for (id in now.foes.map { it.id }) {
            val foe = now.foes.first { it.id == id }
            val partnerUp = now.partner.hp > 0
            val damage = 3 + random.nextInt(1 + depth / 4) + if (foe.boss) 2 else 0
            if (adjacent(now.map, foe.spot, now.hero.spot)) {
                val hp = (now.hero.hp - damage).coerceAtLeast(0)
                now = now.copy(hero = now.hero.copy(hp = hp), note = DiveNote.HURT, noteSpecies = foe.species)
                if (hp == 0) {
                    if (DiveSkill.SURVIVOR in now.skills && !now.saved) {
                        now = now.copy(hero = now.hero.copy(hp = now.hero.maxHp / 2), saved = true, note = DiveNote.SURVIVED)
                    } else return end(now.copy(turn = now.turn + 1), DiveStatus.FAINTED)
                }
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

    private const val BOSS_ID = 999
}
