package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
data class DiveSpot(val x: Int, val y: Int)

@Serializable
data class DiveUnit(
    val species: Int, val spot: DiveSpot, val hp: Int, val maxHp: Int, val id: Int = 0, val boss: Boolean = false,
    val asleep: Boolean = false, val ailment: DiveAilment? = null, val ailing: Int = 0,
)

enum class DiveStatus { PLAYING, CLEARED, FAINTED, LEFT }

enum class DiveKind { APPLE, PEBBLE, TREASURE, GUMMI, POKE }

enum class DiveSnare { POISON, WARP, SLUMBER, TRIP }

enum class DiveSkill(val title: String, val does: String, val iq: Int) {
    TRAP_SEER("Trap Seer", "Traps are always visible", 3),
    TYPE_MASTER("Type Master", "Super effective hits harder", 6),
    SURVIVOR("Survivor", "Survive one knockout per run", 10),
    PP_SAVER("PP Saver", "Moves get 2 more uses", 15),
}

enum class DiveUpgrade(val title: String, val does: String, val most: Int, val price: Int) {
    HEALTH("Hearty", "Start with 5 more health", 4, 80),
    BAG("Bigger Bag", "Carry 1 more thing", 2, 150),
    PACKED("Packed Lunch", "Start with an Apple", 1, 120),
}

@Serializable
data class DiveProgress(
    val treasure: Int = 0,
    val iq: Int = 0,
    val off: Set<DiveSkill> = emptySet(),
    val upgrades: Map<DiveUpgrade, Int> = emptyMap(),
    val cleared: Set<Int> = emptySet(),
    val offer: List<Int> = emptyList(),
    val deepest: Int = 0,
)

@Serializable
data class DiveItem(val kind: DiveKind, val spot: DiveSpot, val amount: Int = 0, val price: Int = 0)

@Serializable
data class DiveRoom(val x: Int, val y: Int, val w: Int, val h: Int) {
    operator fun contains(spot: DiveSpot): Boolean = spot.x in x until x + w && spot.y in y until y + h
}

@Serializable
data class DiveTrap(val kind: DiveSnare, val spot: DiveSpot, val seen: Boolean = false)

enum class DiveNote {
    NONE, HIT, HURT, BEAT, PARTNER_DOWN, STAIRS, FOUND, BAG_FULL, ATE, THREW, NO_TARGET, POISON, WARP, SLUMBER, TRIP,
    BOSS_FIRST, LEVEL, SURVIVED, NO_PP, SUPER, RESISTED, AILMENT,
    SHOP_WELCOME, SHOP_TAB, SHOP_PAID, SHOP_SHORT, SHOP_THIEF, SHOP_RETURNED, HOUSE, HUNGRY, STARVING,
}

@Serializable
data class DiveState(
    val floor: Int,
    val map: List<String>,
    val stairs: DiveSpot,
    val hero: DiveUnit,
    val partner: DiveUnit? = null,
    val foes: List<DiveUnit> = emptyList(),
    val seed: Long = 0,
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
    val pp: List<Int> = emptyList(),
    val partnerPp: List<Int> = emptyList(),
    val moves: List<Int> = emptyList(),
    val partnerMoves: List<Int> = emptyList(),
    val seen: Set<Int> = emptySet(),
    val beaten: Int = 0,
    val gummis: Int = 0,
    val saved: Boolean = false,
    val settled: Boolean = false,
    val shop: DiveRoom? = null,
    val keeper: DiveSpot? = null,
    val owed: List<DiveItem> = emptyList(),
    val warned: Boolean = false,
    val thief: Boolean = false,
    val house: DiveRoom? = null,
    val rooms: List<DiveRoom> = emptyList(),
    val version: Int = 0,
    val poke: Int = 0,
    val belly: Int = 100,
    val perks: List<DivePerk> = emptyList(),
    val picks: Int = 0,
    val bosses: Set<Int> = emptySet(),
    val raided: Boolean = false,
)

object DeepDive {
    const val HERO_HP = 50
    const val PARTNER_HP = 30
    const val REGEN_EVERY = 2
    const val STAIRS_HEAL = 14
    const val SIGHT = 6
    const val VIEW = 4
    const val HALL_VIEW = 2
    const val SHARP = 1.4
    const val MASTER_SHARP = 1.6
    const val SAFE_DISTANCE = 6
    const val APPLE_HEAL = 20
    const val PEBBLE_DAMAGE = 12
    const val PEBBLE_RANGE = 4
    const val AILMENT_DAMAGE = 2
    const val AILMENT_CHANCE = 30
    const val SLEEPERS = 4
    const val WAKE = 2
    const val HOUSE_GAP = 3
    const val POISON_DAMAGE = 8
    const val TRAPS = 3
    const val SKILLS_ON = 3
    const val BEATS_PER_LEVEL = 5
    const val LEVEL_HP = 4
    const val BELLY = 100
    const val PECKISH = 20
    const val BELLY_TURNS = 2
    const val RUN_VERSION = 1
    const val KECLEON = 352
    const val APPLE_PRICE = 50
    const val PEBBLE_PRICE = 30
    const val GUMMI_PRICE = 150
    const val GUARDS = 3
    const val MOST_GUARDS = 8
    const val GUARD_EVERY = 4
    const val GUARD_EXTRA = 4

    fun level(state: DiveState): Int = 1 + state.beaten / BEATS_PER_LEVEL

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
        return progress.copy(
            treasure = progress.treasure + state.treasure,
            iq = progress.iq + state.gummis,
            cleared = progress.cleared + state.bosses,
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

    fun start(
        map: List<String>, stairs: DiveSpot, seed: Long, hero: Int, progress: DiveProgress = DiveProgress(),
        shop: DiveRoom? = null, house: DiveRoom? = null, rooms: List<DiveRoom> = emptyList(), ally: Int? = null,
    ): DiveState {
        val health = HERO_HP + 5 * rank(progress, DiveUpgrade.HEALTH)
        val lead = DiveUnit(hero, stairs, health, health)
        val friend = ally?.let { DiveUnit(it, stairs, PARTNER_HP, PARTNER_HP) }
        val state = DiveState(
            1, map, stairs, lead, friend, emptyList(), seed, skills = active(progress), version = RUN_VERSION,
            bagSize = 4 + rank(progress, DiveUpgrade.BAG),
            bag = if (rank(progress, DiveUpgrade.PACKED) > 0) listOf(DiveKind.APPLE) else emptyList(),
        )
        return lay(state.copy(rooms = rooms), 1, map, stairs, shop, house)
    }

    fun descend(
        state: DiveState, map: List<String>, stairs: DiveSpot, shop: DiveRoom? = null, house: DiveRoom? = null, rooms: List<DiveRoom> = emptyList(),
    ): DiveState =
        if (!state.atStairs || state.status != DiveStatus.PLAYING || DivePerks.waiting(state)) state
        else lay(state.copy(hero = state.hero.copy(hp = (state.hero.hp + STAIRS_HEAL).coerceAtMost(state.hero.maxHp)), rooms = rooms), state.floor + 1, map, stairs, shop, house)

    private fun uses(state: DiveState, moves: List<Int>) =
        moves.map {
            (DiveMoves.attack(it)?.uses ?: 3) + (if (DiveSkill.PP_SAVER in state.skills) 2 else 0) + DivePerks.DEEP_USES * DivePerks.rank(state, DivePerk.DEEP_PP)
        }

    fun attacks(state: DiveState): List<DiveAttack> = state.moves.mapNotNull { DiveMoves.attack(it) }

    fun prepared(state: DiveState): DiveState {
        if (state.version < RUN_VERSION && state.status == DiveStatus.PLAYING) return end(state, DiveStatus.LEFT)
        if (state.moves.isNotEmpty()) return state
        val moves = DiveMoves.known(state.hero.species)
        val friend = state.partner?.let { DiveMoves.known(it.species) }.orEmpty()
        return look(state.copy(moves = moves, partnerMoves = friend, pp = uses(state, moves), partnerPp = uses(state, friend)))
    }

    private fun sight(state: DiveState): DiveRoom {
        val here = state.hero.spot
        val room = state.rooms.firstOrNull { here in it }
        if (room != null) return DiveRoom(room.x - 1, room.y - 1, room.w + 2, room.h + 2)
        val far = if (state.rooms.isEmpty()) VIEW else HALL_VIEW
        return DiveRoom(here.x - far, here.y - far, far * 2 + 1, far * 2 + 1)
    }

    private fun look(state: DiveState): DiveState {
        val wide = state.map.first().length
        val area = sight(state)
        val near = (area.y until area.y + area.h).flatMap { y -> (area.x until area.x + area.w).map { x -> x to y } }
            .filter { (x, y) -> x in 0 until wide && y in state.map.indices }.map { (x, y) -> y * wide + x }
        return if (state.seen.containsAll(near)) state else state.copy(seen = state.seen + near)
    }

    fun visible(state: DiveState, spot: DiveSpot): Boolean = spot in sight(state)

    private fun lay(state: DiveState, floor: Int, map: List<String>, stairs: DiveSpot, store: DiveRoom?, nest: DiveRoom?): DiveState {
        val place = DiveRun.place(state.seed, floor)
        val dungeon = DiveRun.places[place]
        val random = Random(state.seed * 31 + floor)
        val far = distances(map, stairs)
        val cells = far.keys.sortedWith(compareBy({ far.getValue(it) }, { it.y }, { it.x }))
        val shop = store?.takeIf { stairs !in it }
        val entry = cells.drop(cells.size * 3 / 4).let { deep -> deep.filter { shop?.contains(it) != true && nest?.contains(it) != true }.ifEmpty { deep } }.random(random)
        val from = distances(map, entry)
        val beside = around(map, entry).firstOrNull { it != stairs } ?: entry
        val room = cells.filter { (from[it] ?: 0) >= SAFE_DISTANCE && it != stairs && shop?.contains(it) != true }.shuffled(random)
        val depth = floor
        val hp = 12 + 4 * depth
        val count = (2 + depth / 4).coerceAtMost(8)
        val pack = room.take(count).mapIndexed { i, spot -> DiveUnit(dungeon.foes.random(random), spot, hp, hp, i + 1, asleep = random.nextInt(SLEEPERS) == 0) }
        val chief = if (DiveRun.bossFloor(floor)) {
            room.drop(count).firstOrNull()?.let { DiveUnit(dungeon.boss, it, 40 + 4 * depth, 40 + 4 * depth, BOSS_ID, true) }
        } else null
        val foes = pack + listOfNotNull(chief)
        val partner = state.partner?.let { it.copy(spot = beside, hp = if (it.hp <= 0) PARTNER_HP else it.hp, ailment = null, ailing = 0) }
        val taken = foes.map { it.spot }.toSet() + entry + listOfNotNull(partner?.spot) + stairs
        val spots = cells.filter { it !in taken && shop?.contains(it) != true && around(map, it).size >= 5 }.shuffled(random).toMutableList()
        fun spot(): DiveSpot? = spots.removeFirstOrNull()
        val kinds = listOfNotNull(
            DiveKind.TREASURE, DiveKind.TREASURE, DiveKind.POKE, DiveKind.APPLE,
            DiveKind.PEBBLE.takeIf { random.nextBoolean() }, DiveKind.GUMMI.takeIf { random.nextInt(5) < 2 },
        )
        val items = kinds.mapNotNull { kind ->
            spot()?.let {
                DiveItem(kind, it, when (kind) {
                    DiveKind.TREASURE -> depth * 6 + random.nextInt(10)
                    DiveKind.POKE -> poke(depth, random)
                    else -> 0
                })
            }
        }
        val traps = (1..TRAPS).mapNotNull {
            spot()?.let { DiveTrap(DiveSnare.entries.random(random), it, DiveSkill.TRAP_SEER in state.skills) }
        }
        val floorOf = shop?.let { area -> cells.filter { it in area && it != entry && it !in foes.map { foe -> foe.spot } }.shuffled(random) }.orEmpty()
        val keeper = floorOf.firstOrNull()
        val stock = listOfNotNull(
            DiveKind.APPLE to APPLE_PRICE, DiveKind.PEBBLE to PEBBLE_PRICE,
            if (random.nextInt(3) == 0) DiveKind.GUMMI to GUMMI_PRICE else DiveKind.APPLE to APPLE_PRICE,
        )
        val wares = stock.zip(floorOf.drop(1)) { (kind, price), spot -> DiveItem(kind, spot, price = price) }
        val inside = nest?.let { area -> spots.filter { it in area } }.orEmpty()
        val riches = inside.take(3).map {
            when (random.nextInt(3)) {
                0 -> DiveItem(DiveKind.APPLE, it)
                1 -> DiveItem(DiveKind.TREASURE, it, depth * 6 + random.nextInt(10))
                else -> DiveItem(DiveKind.POKE, it, poke(depth, random))
            }
        }
        val snares = inside.drop(3).take(3).map { DiveTrap(DiveSnare.entries.random(random), it, DiveSkill.TRAP_SEER in state.skills) }
        val next = state.copy(
            floor = floor, dungeon = place, raided = false, map = map, stairs = stairs, hero = state.hero.copy(spot = entry), partner = partner, foes = foes,
            atStairs = false, note = DiveNote.NONE, items = items + riches + wares, traps = traps + snares, seen = emptySet(),
            shop = shop.takeIf { keeper != null }, keeper = keeper, owed = emptyList(), warned = false, thief = false, house = nest,
        )
        val moves = next.moves.ifEmpty { DiveMoves.known(next.hero.species) }
        val friend = next.partnerMoves.ifEmpty { next.partner?.let { DiveMoves.known(it.species) }.orEmpty() }
        return look(next.copy(moves = moves, partnerMoves = friend, pp = uses(next, moves), partnerPp = uses(next, friend), hero = next.hero.copy(ailment = null, ailing = 0)))
    }

    private fun poke(depth: Int, random: Random) = 20 + depth * 3 + random.nextInt(10)

    private fun dice(state: DiveState) = Random(state.seed * 7919 + state.floor * 100_000L + state.turn)

    private fun ready(state: DiveState) = state.status == DiveStatus.PLAYING && !state.atStairs && !DivePerks.waiting(state)

    private fun power(state: DiveState, base: Int): Int = base + level(state) - 1 + DivePerks.POWER_DAMAGE * DivePerks.rank(state, DivePerk.POWER)

    private fun damage(state: DiveState, attack: DiveAttack, foe: DiveUnit, base: Int): Pair<Int, Double> {
        val sharp = if (DiveSkill.TYPE_MASTER in state.skills) MASTER_SHARP else SHARP
        val types = DiveMoves.against(attack.type, foe.species, sharp)
        val own = if (attack.type in Dex.defaultForm(state.hero.species).types) 1 + DivePerks.FOCUS_SHARE * DivePerks.rank(state, DivePerk.FOCUS) else 1.0
        val spread = when (attack.range) { DiveRange.ROOM -> 0.7; DiveRange.AROUND -> 0.85; DiveRange.FRONT -> 1.15; else -> 1.0 }
        return ((base + minOf(attack.power, 95) / 10) * types * spread * own).roundToInt().coerceAtLeast(1) to types
    }

    private fun aim(map: List<String>, from: DiveSpot, attack: DiveAttack, foes: List<DiveUnit>, reach: Int = attack.range.reach): List<DiveUnit> = when (attack.range) {
        DiveRange.AROUND -> foes.filter { adjacent(map, from, it.spot) }
        DiveRange.ROOM -> foes.filter { apart(from, it.spot) <= reach }
        DiveRange.FRONT -> listOfNotNull(foes.filter { adjacent(map, from, it.spot) }.maxByOrNull { DiveMoves.against(attack.type, it.species) * 1000 - it.hp })
        else -> listOfNotNull(
            foes.filter { inLine(map, from, it.spot, reach, foes) }
                .maxByOrNull { DiveMoves.against(attack.type, it.species) * 1000 - apart(from, it.spot) },
        )
    }

    private fun inLine(map: List<String>, from: DiveSpot, to: DiveSpot, reach: Int, others: List<DiveUnit>): Boolean {
        val dx = to.x - from.x
        val dy = to.y - from.y
        val far = apart(from, to)
        if (far == 0 || far > reach || (dx != 0 && dy != 0 && abs(dx) != abs(dy))) return false
        var at = from
        repeat(far) {
            val next = DiveSpot(at.x + dx.coerceIn(-1, 1), at.y + dy.coerceIn(-1, 1))
            if (!canStep(map, at, next) || (next != to && others.any { it.spot == next })) return false
            at = next
        }
        return true
    }

    fun targets(state: DiveState, slot: Int): List<DiveUnit> =
        state.moves.getOrNull(slot)?.let { DiveMoves.attack(it) }?.let { aim(state.map, state.hero.spot, it, state.foes, reach(state, it)) }.orEmpty()

    private fun reach(state: DiveState, attack: DiveAttack): Int =
        attack.range.reach + if (attack.range == DiveRange.LINE || attack.range == DiveRange.ROOM) DivePerks.rank(state, DivePerk.REACH) else 0

    fun step(state: DiveState, to: DiveSpot): DiveState {
        if (!ready(state)) return state
        val from = state.hero.spot
        if (!canStep(state.map, from, to)) return state
        val random = dice(state)
        var now = state.copy(note = DiveNote.NONE)
        if (to == now.keeper) return now.copy(note = DiveNote.SHOP_WELCOME)
        val foe = now.foes.firstOrNull { it.spot == to }
        if (foe == null && leavingShop(now, to)) {
            val tab = tab(now)
            now = when {
                now.poke >= tab -> now.copy(poke = now.poke - tab, owed = emptyList(), warned = false, note = DiveNote.SHOP_PAID)
                !now.warned -> return now.copy(warned = true, note = DiveNote.SHOP_SHORT)
                else -> steal(now)
            }
        }
        if (foe != null) now = strike(now, foe, power(now, 6 + random.nextInt(4)))
        else {
            val partner = now.partner?.let { if (it.spot == to && it.hp > 0) it.copy(spot = from) else it }
            now = look(now.copy(hero = now.hero.copy(spot = to), partner = partner))
            if (to == now.stairs) {
                if (now.foes.any { it.boss }) return others(now.copy(note = DiveNote.BOSS_FIRST), random)
                return now.copy(atStairs = true, note = DiveNote.STAIRS, turn = now.turn + 1)
            }
            now = pickUp(now)
            if (now.note == DiveNote.NONE && now.shop?.contains(to) == true && now.shop?.contains(from) != true && !now.thief) now = now.copy(note = DiveNote.SHOP_WELCOME)
            val trap = now.traps.firstOrNull { it.spot == to }
            if (trap != null) return spring(now, trap, random)
        }
        return others(now, random)
    }

    fun cast(state: DiveState, slot: Int): DiveState {
        if (!ready(state)) return state
        val attack = state.moves.getOrNull(slot)?.let { DiveMoves.attack(it) } ?: return state
        if ((state.pp.getOrNull(slot) ?: 0) <= 0) return state.copy(note = DiveNote.NO_PP)
        val targets = aim(state.map, state.hero.spot, attack, state.foes, reach(state, attack))
        if (targets.isEmpty()) return state.copy(note = DiveNote.NO_TARGET)
        val random = dice(state)
        val spent = state.copy(note = DiveNote.NONE, pp = state.pp.mapIndexed { i, n -> if (i == slot) n - 1 else n })
        return others(targets.fold(spent) { at, foe -> use(at, attack, foe, power(at, 5), random) }, random)
    }

    private fun use(state: DiveState, attack: DiveAttack, foe: DiveUnit, base: Int, random: Random): DiveState {
        val (dealt, types) = damage(state, attack, foe, base)
        val hit = strike(state, foe, dealt)
        val left = hit.foes.firstOrNull { it.id == foe.id }
        val catches = left != null && attack.ailment != null && left.ailment == null && random.nextInt(100) < AILMENT_CHANCE
        val marked = if (!catches) hit else hit.copy(foes = hit.foes.map { if (it.id == foe.id) it.copy(ailment = attack.ailment, ailing = attack.ailment.turns) else it })
        val note = when {
            marked.note != DiveNote.HIT -> marked.note
            catches -> DiveNote.AILMENT
            types > 1.05 -> DiveNote.SUPER
            types < 0.95 -> DiveNote.RESISTED
            else -> DiveNote.HIT
        }
        return marked.copy(note = note)
    }

    fun tab(state: DiveState): Int = state.owed.sumOf { it.price }

    private fun leavingShop(state: DiveState, to: DiveSpot): Boolean {
        val shop = state.shop ?: return false
        return state.owed.isNotEmpty() && state.hero.spot in shop && to !in shop
    }

    fun putBack(state: DiveState): DiveState {
        if (!ready(state) || state.shop?.contains(state.hero.spot) != true) return state
        var now = state
        for (item in state.owed) {
            now = when {
                item.kind == DiveKind.GUMMI && now.gummis > 0 -> now.copy(gummis = now.gummis - 1, owed = now.owed - item, items = now.items + item)
                item.kind in now.bag -> now.copy(bag = now.bag - item.kind, owed = now.owed - item, items = now.items + item)
                else -> now
            }
        }
        return if (now.owed.size == state.owed.size) state else now.copy(warned = false, note = DiveNote.SHOP_RETURNED)
    }

    private fun guard(state: DiveState, id: Int, spot: DiveSpot): DiveUnit {
        val hp = 40 + 6 * state.floor
        return DiveUnit(KECLEON, spot, hp, hp, id)
    }

    private fun free(state: DiveState): List<DiveSpot> {
        val taken = state.foes.map { it.spot }.toSet() + state.hero.spot + listOfNotNull(state.partner?.spot, state.keeper)
        return distances(state.map, state.stairs).keys.filter { it !in taken }.sortedWith(compareBy({ it.y }, { it.x }))
    }

    private fun steal(state: DiveState): DiveState {
        val keeper = state.keeper ?: return state
        val shop = state.shop ?: return state
        val near = free(state).filter { it !in shop }.sortedBy { apart(it, keeper) }.take(GUARDS - 1)
        val guards = (listOf(keeper) + near).mapIndexed { i, spot -> guard(state, GUARD_ID + i, spot) }
        return state.copy(foes = state.foes + guards, items = state.items.map { it.copy(price = 0) }, keeper = null, owed = emptyList(), warned = false, thief = true, note = DiveNote.SHOP_THIEF)
    }

    private fun reinforce(state: DiveState, random: Random): DiveState {
        if (!state.thief || state.turn % GUARD_EVERY != 0 || state.foes.count { it.species == KECLEON } >= MOST_GUARDS) return state
        val spot = free(state).filter { apart(it, state.hero.spot) >= SAFE_DISTANCE }.randomOrNull(random) ?: return state
        val id = maxOf(GUARD_ID, (state.foes.maxOfOrNull { it.id.takeIf { id -> id != BOSS_ID } ?: 0 } ?: 0) + 1)
        return state.copy(foes = state.foes + guard(state, id, spot))
    }

    private fun spring(state: DiveState, random: Random): DiveState {
        val house = state.house ?: return state
        if (state.hero.spot !in house) return state
        val depth = state.floor
        val hp = (12 + 3 * depth) * 2 / 3
        val crowd = free(state).filter { it in house && apart(it, state.hero.spot) >= HOUSE_GAP }.shuffled(random).take((3 + depth / 6).coerceAtMost(5))
        val pack = crowd.mapIndexed { i, spot -> DiveUnit(DiveRun.places[state.dungeon].foes.random(random), spot, hp, hp, HOUSE_ID + i, asleep = true) }
        return state.copy(foes = state.foes + pack, house = null, raided = pack.isNotEmpty(), note = DiveNote.HOUSE)
    }

    private fun pickUp(state: DiveState): DiveState {
        val item = state.items.firstOrNull { it.spot == state.hero.spot } ?: return state
        val rest = state.items - item
        if (item.price > 0) {
            if (item.kind != DiveKind.GUMMI && state.bag.size >= state.bagSize) return state.copy(note = DiveNote.BAG_FULL)
            val bought = state.copy(items = rest, owed = state.owed + item, note = DiveNote.SHOP_TAB)
            return if (item.kind == DiveKind.GUMMI) bought.copy(gummis = bought.gummis + 1) else bought.copy(bag = bought.bag + item.kind)
        }
        return when {
            item.kind == DiveKind.TREASURE -> state.copy(items = rest, treasure = state.treasure + item.amount, note = DiveNote.FOUND)
            item.kind == DiveKind.POKE -> state.copy(items = rest, poke = state.poke + item.amount, note = DiveNote.FOUND)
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
                val taken = shown.foes.map { it.spot }.toSet() + shown.stairs + shown.hero.spot + listOfNotNull(shown.partner?.spot, shown.keeper)
                val to = distances(shown.map, shown.stairs).keys.filter { it !in taken && shown.shop?.contains(it) != true }.sortedWith(compareBy({ it.y }, { it.x })).random(random)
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
        val unpaid = if (status == DiveStatus.FAINTED) state.owed.count { it.kind == DiveKind.GUMMI } else 0
        return state.copy(status = status, atStairs = false, treasure = kept, gummis = (state.gummis - unpaid).coerceAtLeast(0))
    }

    fun leave(state: DiveState): DiveState =
        if (!state.atStairs || state.status != DiveStatus.PLAYING) state else end(state, if (DiveRun.won(state)) DiveStatus.CLEARED else DiveStatus.LEFT)

    fun use(state: DiveState, slot: Int): DiveState {
        if (!ready(state)) return state
        val kind = state.bag.getOrNull(slot) ?: return state
        val random = dice(state)
        val bag = state.bag.filterIndexed { i, _ -> i != slot }
        return when (kind) {
            DiveKind.APPLE -> others(state.copy(bag = bag, belly = BELLY, hero = state.hero.copy(hp = (state.hero.hp + APPLE_HEAL).coerceAtMost(state.hero.maxHp)), note = DiveNote.ATE), random)
            DiveKind.PEBBLE -> {
                val foe = state.foes.filter { apart(it.spot, state.hero.spot) <= PEBBLE_RANGE }.minByOrNull { apart(it.spot, state.hero.spot) }
                    ?: return state.copy(note = DiveNote.NO_TARGET)
                val hit = strike(state.copy(bag = bag), foe, PEBBLE_DAMAGE)
                others(hit.copy(note = if (hit.note == DiveNote.HIT) DiveNote.THREW else hit.note), random)
            }
            DiveKind.TREASURE, DiveKind.GUMMI, DiveKind.POKE -> state
        }
    }

    fun next(state: DiveState, target: DiveSpot): DiveSpot? {
        val from = state.hero.spot
        val straight = DiveSpot(from.x + (target.x - from.x).coerceIn(-1, 1), from.y + (target.y - from.y).coerceIn(-1, 1))
        if (straight == target || !open(state.map, target)) return straight.takeIf { canStep(state.map, from, it) }
        val far = distances(state.map, target)
        return around(state.map, from).filter { it in far && it != state.keeper }.minByOrNull { far.getValue(it) * 10 + apart(it, straight) }
    }

    fun wait(state: DiveState): DiveState =
        if (!ready(state)) state else others(state.copy(note = DiveNote.NONE), dice(state))

    private fun strike(state: DiveState, foe: DiveUnit, damage: Int): DiveState {
        val left = foe.hp - damage
        if (left > 0) return state.copy(foes = state.foes.map { if (it.id == foe.id) it.copy(hp = left, asleep = false) else it }, note = DiveNote.HIT, noteSpecies = foe.species)
        val beaten = state.beaten + 1
        val grew = beaten % BEATS_PER_LEVEL == 0
        val grown = if (grew) state.hero.copy(hp = state.hero.hp + LEVEL_HP, maxHp = state.hero.maxHp + LEVEL_HP) else state.hero
        val hero = grown.copy(hp = (grown.hp + DivePerks.LEECH_HP * DivePerks.rank(state, DivePerk.LEECH)).coerceAtMost(grown.maxHp))
        val rest = state.foes.filter { it.id != foe.id }
        val swept = state.raided && rest.none { it.id in HOUSE_ID until BOSS_ID }
        val picks = listOf(grew, foe.boss, swept).count { it }
        return state.copy(
            foes = rest, beaten = beaten, hero = hero, picks = state.picks + picks, raided = state.raided && !swept,
            bosses = if (foe.boss) state.bosses + state.dungeon else state.bosses,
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
        val friend = state.partner?.takeIf { it.hp > 0 } ?: return state
        val here = friend.spot
        val awake = state.foes.filter { !it.asleep }
        val best = state.partnerMoves.indices
            .filter { (state.partnerPp.getOrNull(it) ?: 0) > 0 }
            .mapNotNull { slot -> DiveMoves.attack(state.partnerMoves[slot])?.let { attack -> Triple(slot, attack, aim(state.map, here, attack, awake)) } }
            .filter { it.third.isNotEmpty() }
            .maxByOrNull { (_, attack, hit) -> hit.sumOf { damage(state, attack, it, 3).first } }
        val close = awake.filter { adjacent(state.map, here, it.spot) }
        val acted = when {
            best != null && (close.isEmpty() || random.nextBoolean()) -> {
                val (slot, attack, hit) = best
                val spent = state.copy(partnerPp = state.partnerPp.mapIndexed { i, n -> if (i == slot) n - 1 else n })
                hit.fold(spent) { at, foe -> use(at, attack, foe, 2 + level(at), random) }
            }
            close.isNotEmpty() -> strike(state, close.first(), 3 + level(state) + random.nextInt(4))
            apart(here, state.hero.spot) > 1 -> {
                val taken = state.foes.map { it.spot }.toSet() + state.hero.spot + listOfNotNull(state.keeper)
                return state.copy(partner = friend.copy(spot = toward(state.map, here, state.hero.spot, taken)))
            }
            else -> return state
        }
        return if (state.note == DiveNote.NONE) acted else acted.copy(note = state.note, noteSpecies = state.noteSpecies)
    }

    private fun ail(state: DiveState): DiveState {
        var now = state
        for (id in now.foes.map { it.id }) {
            val foe = now.foes.firstOrNull { it.id == id } ?: continue
            val ailment = foe.ailment ?: continue
            val after = foe.copy(ailing = foe.ailing - 1, ailment = ailment.takeIf { foe.ailing > 1 })
            now = now.copy(foes = now.foes.map { if (it.id == id) after else it })
            if (ailment != DiveAilment.PARALYSE) {
                val note = now.note
                val species = now.noteSpecies
                now = strike(now, after, AILMENT_DAMAGE)
                if (now.foes.any { it.id == id }) now = now.copy(note = note, noteSpecies = species)
            }
        }
        val hero = now.hero
        val mine = hero.ailment ?: return now
        return now.copy(
            hero = hero.copy(
                hp = if (mine == DiveAilment.PARALYSE) hero.hp else (hero.hp - AILMENT_DAMAGE).coerceAtLeast(1),
                ailing = hero.ailing - 1, ailment = mine.takeIf { hero.ailing > 1 },
            ),
        )
    }

    private fun others(state: DiveState, random: Random): DiveState {
        var now = ail(partnerTurn(state, random))
        val depth = now.floor
        for (id in now.foes.map { it.id }) {
            val foe = now.foes.firstOrNull { it.id == id } ?: continue
            if (foe.asleep) {
                if (apart(foe.spot, now.hero.spot) <= WAKE) now = now.copy(foes = now.foes.map { if (it.id == id) it.copy(asleep = false) else it })
                continue
            }
            if (foe.ailment == DiveAilment.PARALYSE && foe.ailing % 2 == 0) continue
            val friend = now.partner?.takeIf { it.hp > 0 }
            val guard = now.thief && foe.species == KECLEON
            val damage = 3 + random.nextInt(1 + depth / 3) + depth / 6 + (if (foe.boss) 2 else 0) + if (guard) GUARD_EXTRA else 0
            val attack = DiveMoves.attack(DiveMoves.signature(foe.species))
            val beside = adjacent(now.map, foe.spot, now.hero.spot)
            val ranged = attack != null && when (attack.range) {
                DiveRange.ROOM -> apart(foe.spot, now.hero.spot) <= attack.range.reach
                DiveRange.LINE, DiveRange.LUNGE -> inLine(now.map, foe.spot, now.hero.spot, attack.range.reach, now.foes.filter { it.id != id })
                else -> beside
            }
            if (ranged && random.nextInt(if (beside) 3 else 2) == 0) {
                val types = DiveMoves.against(attack!!.type, now.hero.species)
                val dealt = ((damage + 1) * types).roundToInt().coerceAtLeast(1)
                val mine = attack.ailment?.takeIf { it != DiveAilment.PARALYSE && now.hero.ailment == null && random.nextInt(100) < AILMENT_CHANCE }
                now = thorns(hurt(now, foe, dealt), foe)
                if (mine != null) now = now.copy(hero = now.hero.copy(ailment = mine, ailing = mine.turns))
                if (now.status != DiveStatus.PLAYING) return now
            } else if (beside) {
                now = thorns(hurt(now, foe, damage), foe)
                if (now.status != DiveStatus.PLAYING) return now
            } else if (friend != null && adjacent(now.map, foe.spot, friend.spot)) {
                val hp = (friend.hp - damage).coerceAtLeast(0)
                now = now.copy(partner = friend.copy(hp = hp), note = if (hp == 0) DiveNote.PARTNER_DOWN else now.note)
            } else {
                val taken = now.foes.map { it.spot }.toSet() + now.hero.spot + listOfNotNull(friend?.spot, now.keeper)
                var next = if (guard || apart(foe.spot, now.hero.spot) <= SIGHT) toward(now.map, foe.spot, now.hero.spot, taken)
                else around(now.map, foe.spot).filter { it !in taken }.randomOrNull(random) ?: foe.spot
                if (guard && !adjacent(now.map, next, now.hero.spot)) next = toward(now.map, next, now.hero.spot, taken)
                now = now.copy(foes = now.foes.map { if (it.id == id) it.copy(spot = next) else it })
            }
        }
        val turn = now.turn + 1
        val every = if (DivePerks.rank(now, DivePerk.MEND) > 0) 1 else REGEN_EVERY
        val healed = if (now.belly > 0 && turn % every == 0) now.hero.copy(hp = (now.hero.hp + 1).coerceAtMost(now.hero.maxHp)) else now.hero
        val fed = hunger(now.copy(hero = healed, turn = turn))
        return if (fed.status != DiveStatus.PLAYING) fed else look(spring(reinforce(fed, random), random))
    }

    private fun hunger(state: DiveState): DiveState {
        if (state.belly <= 0) return harm(state, 1, DiveNote.STARVING, 0)
        if (state.turn % (BELLY_TURNS + DivePerks.rank(state, DivePerk.SNACK)) != 0) return state
        val belly = state.belly - 1
        val note = when (belly) {
            PECKISH -> DiveNote.HUNGRY
            0 -> DiveNote.STARVING
            else -> state.note
        }
        return state.copy(belly = belly, note = note)
    }

    private fun thorns(state: DiveState, foe: DiveUnit): DiveState {
        val sharp = DivePerks.THORN_DAMAGE * DivePerks.rank(state, DivePerk.THORNS)
        val there = state.foes.firstOrNull { it.id == foe.id }
        if (sharp == 0 || there == null || state.status != DiveStatus.PLAYING) return state
        val hit = strike(state, there, sharp)
        return if (hit.foes.any { it.id == foe.id }) hit.copy(note = state.note, noteSpecies = state.noteSpecies) else hit
    }

    private fun hurt(state: DiveState, foe: DiveUnit, damage: Int): DiveState = harm(state, damage, DiveNote.HURT, foe.species)

    private fun harm(state: DiveState, damage: Int, note: DiveNote, species: Int): DiveState {
        val hp = (state.hero.hp - damage).coerceAtLeast(0)
        val now = state.copy(hero = state.hero.copy(hp = hp), note = note, noteSpecies = species)
        return when {
            hp > 0 -> now
            DiveSkill.SURVIVOR in now.skills && !now.saved -> now.copy(hero = now.hero.copy(hp = now.hero.maxHp / 2), saved = true, note = DiveNote.SURVIVED)
            else -> end(now.copy(turn = now.turn + 1), DiveStatus.FAINTED)
        }
    }

    private const val BOSS_ID = 999
    private const val GUARD_ID = 1000
    private const val HOUSE_ID = 100
}
