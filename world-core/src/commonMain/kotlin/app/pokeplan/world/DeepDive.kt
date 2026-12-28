package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.world.grid.GridAction
import app.pokeplan.world.grid.GridEvent
import app.pokeplan.world.grid.GridMap
import app.pokeplan.world.grid.REGULAR
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class DiveSpot(val x: Int, val y: Int)

@Serializable
data class DiveUnit(
    val species: Int, val spot: DiveSpot, val hp: Int, val maxHp: Int, val id: Int = 0, val boss: Boolean = false,
    val asleep: Boolean = false, val ailment: DiveAilment? = null, val ailing: Int = 0,
    val lastSeen: DiveSpot? = null, val facing: DiveSpot? = null,
) {
    val strong: Boolean get() = boss || id == DeepDive.KEEPER_ID
}

enum class DiveStatus { PLAYING, CLEARED, FAINTED, LEFT }

enum class DiveKind(val title: String, val does: String) {
    APPLE("Apple", "Heals 20 and fills the belly"),
    PEBBLE("Geo Pebble", "Hits the nearest foe for 12"),
    TREASURE("Treasure", "Yours to keep"),
    GUMMI("Gummi", "1 IQ to keep"),
    POKE("Poké", "Spend it at a shop"),
    CHEST("Chest", "Holds an upgrade"),
}

enum class DiveHeed { ASK, FIGHT, PASS }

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
    val unlocked: Set<Int> = emptySet(),
    val fresh: Int = 0,
    val deepest: Int = 0,
    val lastStart: Int = -1,
    val fast: Boolean = false,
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
    SHOP_WELCOME, SHOP_TAB, SHOP_PAID, SHOP_SHORT, SHOP_THIEF, SHOP_RETURNED, HOUSE, HUNGRY, STARVING, EVOLVED, JOINED, VAULT, EVENT,
}

@Serializable
data class DiveState(
    val floor: Int,
    val map: List<String>,
    val stairs: DiveSpot,
    val hero: DiveUnit,
    val allies: List<DiveAlly> = emptyList(),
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
    val moves: List<Int> = emptyList(),
    val seen: Set<Int> = emptySet(),
    val beaten: Int = 0,
    val gummis: Int = 0,
    val saved: Boolean = false,
    val settled: Boolean = false,
    val shop: DiveRoom? = null,
    val keeper: DiveSpot? = null,
    val owed: List<DiveItem> = emptyList(),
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
    val after: Int = -1,
    val exp: Int = 0,
    val asks: List<DiveAsk> = emptyList(),
    val lane: Int = 0,
    val stance: DiveStance = DiveStance.CLOSE,
    val first: Int = 0,
    val heed: DiveHeed = DiveHeed.ASK,
    val alarmed: Boolean = false,
    val fleeing: Boolean = false,
    val shopped: Boolean = false,
    val arrived: Int = -1,
    val leftAt: Long = 0,
    @Transient val acts: List<DiveAct> = emptyList(),
)

data class DiveHit(val id: Int, val species: Int, val spot: DiveSpot, val damage: Int, val left: Int, val maxHp: Int, val boss: Boolean = false)

data class DiveAct(val by: Int, val move: Int, val from: DiveSpot, val way: DiveSpot, val hits: List<DiveHit> = emptyList())

object DeepDive {
    const val PARTNER_HP = 30
    const val VAULT_RICHES = 6
    const val REGEN_EVERY = 2
    const val STAIRS_HEAL = 14
    const val VIEW = 4
    const val SHARP = 1.4
    const val MASTER_SHARP = 1.6
    const val SAFE_DISTANCE = 6
    const val APPLE_HEAL = 20
    const val PEBBLE_DAMAGE = 12
    const val PEBBLE_RANGE = 4
    const val AILMENT_DAMAGE = 2
    const val SLEEPERS = 4
    const val HOUSE_GAP = 3
    const val POISON_DAMAGE = 8
    const val TRAPS = 3
    const val SKILLS_ON = 3
    const val BELLY = 100
    const val PECKISH = 20
    const val BELLY_TURNS = 2
    const val RUN_VERSION = 2
    const val KECLEON = 352
    const val APPLE_PRICE = 50
    const val PEBBLE_PRICE = 30
    const val GUMMI_PRICE = 150
    const val GUARDS = 3
    const val MOST_GUARDS = 8
    const val GUARD_EVERY = 4
    const val KEEPER_ID = 900
    private const val KEEPER_HEALTH = 1.5
    private const val KEEPER_ODDS = 2
    private const val KEEPER_FROM = 3
    private const val QUIET_FEWER = 2
    private const val QUIET_HEAL = 3
    private const val SWAP_ODDS = 97

    fun level(state: DiveState): Int = DiveStats.level(state.exp)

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

    fun open(map: List<String>, s: DiveSpot): Boolean = map.getOrNull(s.y)?.getOrNull(s.x) == DiveFloors.GROUND

    fun canStep(map: List<String>, from: DiveSpot, to: DiveSpot, swims: Boolean = false): Boolean =
        (open(map, to) || (swims && map.getOrNull(to.y)?.getOrNull(to.x) == DiveFloors.WATER)) && abs(to.x - from.x) <= 1 && abs(to.y - from.y) <= 1 &&
            (to.x == from.x || to.y == from.y || (passes(map, DiveSpot(to.x, from.y)) && passes(map, DiveSpot(from.x, to.y))))

    private fun passes(map: List<String>, s: DiveSpot): Boolean = (map.getOrNull(s.y)?.getOrNull(s.x) ?: DiveFloors.WALL) != DiveFloors.WALL

    internal fun around(map: List<String>, from: DiveSpot, swims: Boolean = false): List<DiveSpot> =
        (-1..1).flatMap { dy -> (-1..1).map { dx -> DiveSpot(from.x + dx, from.y + dy) } }.filter { it != from && canStep(map, from, it, swims) }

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
        val health = DiveStats.heroHp(hero, 1) + 5 * rank(progress, DiveUpgrade.HEALTH)
        val lead = DiveUnit(hero, stairs, health, health)
        val friend = ally?.let { DiveAlly(DiveUnit(it, stairs, PARTNER_HP, PARTNER_HP)) }
        val state = DiveState(
            1, map, stairs, lead, listOfNotNull(friend), emptyList(), seed, skills = active(progress), version = RUN_VERSION,
            bagSize = 4 + rank(progress, DiveUpgrade.BAG),
            bag = if (rank(progress, DiveUpgrade.PACKED) > 0) listOf(DiveKind.APPLE) else emptyList(),
            after = progress.lastStart,
        )
        return lay(state.copy(rooms = rooms), 1, map, stairs, shop, house, DiveDoor.PLAIN)
    }

    fun descend(
        state: DiveState, map: List<String>, stairs: DiveSpot, shop: DiveRoom? = null, house: DiveRoom? = null, rooms: List<DiveRoom> = emptyList(),
        door: DiveDoor = DiveDoor.PLAIN, lane: Int = 0, prep: DivePrep? = null,
    ): DiveState {
        if (!state.atStairs || state.status != DiveStatus.PLAYING || DivePerks.waiting(state) || state.asks.isNotEmpty()) return state
        val rest = STAIRS_HEAL + if (door == DiveDoor.PLAIN) state.hero.maxHp / QUIET_HEAL else 0
        val rested = state.copy(hero = state.hero.copy(hp = (state.hero.hp + rest).coerceAtMost(state.hero.maxHp)), rooms = rooms, lane = lane)
        val there = lay(rested, state.floor + 1, map, stairs, shop, house, door)
        return prep?.let { DivePlan.ready(there, it) } ?: there
    }

    private fun uses(state: DiveState, moves: List<Int>) =
        moves.map {
            (DiveMoves.attack(it)?.uses ?: 3) + (if (DiveSkill.PP_SAVER in state.skills) 2 else 0) + DivePerks.DEEP_USES * DivePerks.rank(state, DivePerk.DEEP_PP)
        }

    fun attacks(state: DiveState): List<DiveAttack> = state.moves.mapNotNull { DiveMoves.attack(it) }

    fun prepared(state: DiveState): DiveState {
        if (state.version < RUN_VERSION && state.status == DiveStatus.PLAYING) return end(state, DiveStatus.LEFT)
        val paid = if (state.owed.isEmpty()) state else state.copy(
            bag = state.owed.fold(state.bag) { bag, item -> bag - item.kind }, gummis = (state.gummis - state.owed.count { it.kind == DiveKind.GUMMI }).coerceAtLeast(0), owed = emptyList(),
        )
        if (paid.moves.isNotEmpty()) return paid
        return look(relearn(paid))
    }

    fun relearn(state: DiveState): DiveState {
        val moves = DiveMoves.known(state.hero.species)
        return state.copy(moves = moves, pp = uses(state, moves), allies = state.allies.map { taught(state, it) })
    }

    private fun taught(state: DiveState, ally: DiveAlly): DiveAlly {
        val moves = ally.moves.ifEmpty { DiveMoves.known(ally.unit.species) }
        return ally.copy(moves = moves, pp = uses(state, moves))
    }

    fun join(state: DiveState, species: Int): DiveState {
        if (state.allies.size >= DiveEvents.MOST_ALLIES) return state
        val taken = state.foes.map { it.spot }.toSet() + state.hero.spot + state.allies.map { it.unit.spot } + listOfNotNull(state.keeper)
        val spot = distances(state.map, state.hero.spot).entries.filter { it.key !in taken }.minByOrNull { it.value }?.key ?: return state
        val health = maxOf(PARTNER_HP, DiveStats.foeHp(species, state.floor))
        val ally = taught(state, DiveAlly(DiveUnit(species, spot, health, health)))
        return state.copy(allies = state.allies + ally, note = DiveNote.JOINED, noteSpecies = species)
    }

    private fun sight(state: DiveState): DiveRoom = DiveFloors.sight(state.rooms, state.hero.spot, if (state.rooms.isEmpty()) VIEW else DiveFloors.HALL_VIEW)

    private fun look(state: DiveState): DiveState {
        val wide = state.map.first().length
        val area = sight(state)
        val near = (area.y until area.y + area.h).flatMap { y -> (area.x until area.x + area.w).map { x -> x to y } }
            .filter { (x, y) -> x in 0 until wide && y in state.map.indices }.map { (x, y) -> y * wide + x }
        return if (state.seen.containsAll(near)) state else state.copy(seen = state.seen + near)
    }

    fun visible(state: DiveState, spot: DiveSpot): Boolean = spot in sight(state)

    private fun lay(state: DiveState, floor: Int, map: List<String>, stairs: DiveSpot, store: DiveRoom?, nest: DiveRoom?, door: DiveDoor): DiveState {
        val place = DiveRun.place(state.seed, floor, state.after)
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
        val count = (3 + depth / 4).coerceAtMost(10) - if (door == DiveDoor.PLAIN && depth > 1) QUIET_FEWER else 0
        val pack = room.take(count).mapIndexed { i, spot ->
            val species = dungeon.foes.random(random)
            val hp = DiveStats.foeHp(species, DiveGrid.foeLevel(depth, false))
            DiveUnit(species, spot, hp, hp, i + 1, asleep = random.nextInt(SLEEPERS) == 0)
        }
        val chief = if (DiveRun.bossFloor(floor)) {
            val hp = DiveStats.foeHp(dungeon.boss, DiveGrid.foeLevel(depth, true)) * BOSS_HEALTH
            room.drop(count).firstOrNull()?.let { DiveUnit(dungeon.boss, it, hp, hp, BOSS_ID, true) }
        } else null
        val foes = pack + listOfNotNull(chief)
        val seats = (listOf(beside) + around(map, entry).filter { it != stairs && it != beside }).ifEmpty { listOf(beside) }
        val allies = state.allies.mapIndexed { i, ally ->
            val unit = ally.unit
            ally.copy(unit = unit.copy(spot = seats[i.coerceAtMost(seats.lastIndex)], hp = if (unit.hp <= 0) unit.maxHp else unit.hp, ailment = null, ailing = 0))
        }
        val taken = foes.map { it.spot }.toSet() + entry + allies.map { it.unit.spot } + stairs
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
        val vault = door == DiveDoor.VAULT
        val riches = inside.take(if (vault) VAULT_RICHES else 3).map {
            when (if (vault) 1 + random.nextInt(2) else random.nextInt(3)) {
                0 -> DiveItem(DiveKind.APPLE, it)
                1 -> DiveItem(DiveKind.TREASURE, it, depth * 6 + random.nextInt(10))
                else -> DiveItem(DiveKind.POKE, it, poke(depth, random))
            }
        }
        val snares = inside.drop(if (vault) VAULT_RICHES else 3).take(3).map { DiveTrap(DiveSnare.entries.random(random), it, DiveSkill.TRAP_SEER in state.skills) }
        val next = state.copy(
            floor = floor, dungeon = place, raided = false, map = map, stairs = stairs, hero = state.hero.copy(spot = entry), allies = allies, foes = foes,
            atStairs = false, note = DiveNote.NONE, items = items + riches + wares, traps = traps + snares, seen = emptySet(),
            shop = shop.takeIf { keeper != null }, keeper = keeper, owed = emptyList(), thief = false, house = nest.takeIf { !vault },
            heed = DiveHeed.ASK, alarmed = false, fleeing = false, shopped = false, arrived = state.turn, acts = emptyList(),
        ).let { if (door == DiveDoor.PLAIN || door == DiveDoor.EVENT || door == DiveDoor.VAULT) guarded(it) else it }
        val moves = next.moves.ifEmpty { DiveMoves.known(next.hero.species) }
        val met = when (door) {
            DiveDoor.EVENT -> next.copy(asks = next.asks + DiveEvents.meet(next.seed, floor, dungeon.foes), note = DiveNote.EVENT)
            DiveDoor.VAULT -> next.copy(note = DiveNote.VAULT)
            else -> next
        }
        return look(met.copy(moves = moves, pp = uses(met, moves), allies = met.allies.map { taught(met, it) }, hero = met.hero.copy(ailment = null, ailing = 0)))
    }

    private fun guarded(state: DiveState): DiveState {
        val random = Random(state.seed * 59 + state.floor)
        if (state.floor < KEEPER_FROM || random.nextInt(KEEPER_ODDS) != 0) return state
        val species = DiveRun.places[state.dungeon].foes.mapNotNull { DiveEvents.evolutions(it).firstOrNull() }.randomOrNull(random) ?: return state
        val taken = (state.foes.map { it.spot } + state.items.map { it.spot } + state.traps.map { it.spot } + state.allies.map { it.unit.spot } + state.hero.spot).toSet()
        val far = distances(state.map, state.hero.spot)
        val spot = far.keys.sortedWith(compareBy({ it.y }, { it.x })).shuffled(random).firstOrNull { at ->
            at !in taken && far.getValue(at) >= SAFE_DISTANCE && apart(at, state.stairs) > 2 && state.rooms.any { at in it } && around(state.map, at).any { it !in taken } &&
                DivePilot.passable(state, at)
        } ?: return state
        val chest = around(state.map, spot).filter { it !in taken }.random(random)
        val hp = (DiveStats.foeHp(species, DiveGrid.foeLevel(state.floor, true)) * KEEPER_HEALTH).toInt()
        return state.copy(foes = state.foes + DiveUnit(species, spot, hp, hp, KEEPER_ID, asleep = true), items = state.items + DiveItem(DiveKind.CHEST, chest))
    }

    private fun poke(depth: Int, random: Random) = 20 + depth * 3 + random.nextInt(10)

    private fun dice(state: DiveState) = Random(state.seed * 7919 + state.floor * 100_000L + state.turn)

    private fun ready(state: DiveState) = state.status == DiveStatus.PLAYING && !state.atStairs && !DivePerks.waiting(state) && state.asks.isEmpty()

    fun targets(state: DiveState, slot: Int): List<DiveUnit> =
        DiveGrid.battle(state).let { battle ->
            val me = battle.fighters.first()
            val move = me.moves.getOrNull(slot) ?: return emptyList()
            val hit = DiveGrid.aim(battle, me, move)?.second.orEmpty().map { it.id }
            state.foes.filter { it.id in hit }
        }

    fun step(state: DiveState, to: DiveSpot): DiveState {
        if (!ready(state)) return state
        val from = state.hero.spot
        if (!canStep(state.map, from, to, DivePerks.swims(state))) return state
        val random = dice(state)
        var now = state.copy(note = DiveNote.NONE, acts = emptyList())
        if (to == now.keeper) return now.copy(note = DiveNote.SHOP_WELCOME)
        val foe = now.foes.firstOrNull { it.spot == to }
        if (foe != null) now = blow(now, foe, regular(now, foe) + DivePerks.POWER_DAMAGE * DivePerks.rank(now, DivePerk.POWER))
        else {
            val allies = now.allies.map { if (it.unit.spot == to && it.unit.hp > 0) it.copy(unit = it.unit.copy(spot = from)) else it }
            now = look(now.copy(hero = now.hero.copy(spot = to), allies = allies))
            if (to == now.stairs) {
                if (now.foes.any { it.boss }) return others(now.copy(note = DiveNote.BOSS_FIRST), random)
                return now.copy(atStairs = true, note = DiveNote.STAIRS, turn = now.turn + 1)
            }
            now = pickUp(now)
            val trap = now.traps.firstOrNull { it.spot == to }
            if (trap != null) return spring(now, trap, random)
        }
        return others(now, random)
    }

    fun cast(state: DiveState, slot: Int): DiveState {
        if (!ready(state)) return state
        if (state.moves.getOrNull(slot) == null) return state
        if ((state.pp.getOrNull(slot) ?: 0) <= 0) return state.copy(note = DiveNote.NO_PP)
        val battle = DiveGrid.battle(state)
        val me = battle.fighters.first()
        val move = me.moves.getOrNull(slot) ?: return state
        val (dir, hit) = DiveGrid.aim(battle, me, move) ?: return state.copy(note = DiveNote.NO_TARGET)
        val types = DiveMoves.against(move.type, hit.first().species)
        val spent = state.copy(note = DiveNote.NONE, acts = emptyList(), pp = state.pp.mapIndexed { i, n -> if (i == slot) n - 1 else n })
        val bonus = DivePerks.POWER_DAMAGE * DivePerks.rank(state, DivePerk.POWER)
        val after = apply(spent, battle.act(me, GridAction.Use(slot, dir)), bonus)
        val note = when {
            after.note != DiveNote.HIT -> after.note
            move.ailment != null && after.foes.any { foe -> foe.ailment != null && hit.any { it.id == foe.id } } -> DiveNote.AILMENT
            types > 1.05 -> DiveNote.SUPER
            types < 0.95 -> DiveNote.RESISTED
            else -> DiveNote.HIT
        }
        return others(after.copy(note = note), dice(state))
    }

    private fun apply(state: DiveState, events: List<GridEvent>, bonus: Int = 0): DiveState {
        var now = state
        var striker: Int? = null
        fun change(id: Int, edit: (DiveUnit) -> DiveUnit) {
            now = when (id) {
                DiveGrid.HERO -> now.copy(hero = edit(now.hero))
                in DiveGrid.FRIENDS -> now.copy(allies = now.allies.mapIndexed { i, a -> if (i == DiveGrid.seat(id)) a.copy(unit = edit(a.unit)) else a })
                else -> now.copy(foes = now.foes.map { if (it.id == id) edit(it) else it })
            }
        }
        for (event in events) {
            if (now.status != DiveStatus.PLAYING) break
            when (event) {
                is GridEvent.Used -> {
                    striker = event.id
                    spotOf(now, event.id)?.let { now = now.copy(acts = now.acts + DiveAct(event.id, event.move, it, DiveGrid.spot(event.facing))) }
                }
                is GridEvent.Moved -> change(event.id) { it.copy(spot = DiveGrid.spot(event.to)) }
                is GridEvent.Woke -> change(event.id) { it.copy(asleep = false) }
                is GridEvent.Ailed -> if (event.id !in DiveGrid.FRIENDS && (event.id != DiveGrid.HERO || event.ailment != DiveAilment.PARALYSE)) {
                    change(event.id) { it.copy(ailment = event.ailment, ailing = event.turns) }
                }
                is GridEvent.Fainted -> Unit
                is GridEvent.Hurt -> {
                    if (striker != null && striker != event.id) now = landed(now, event.id, event.damage + if (event.id > 0) bonus else 0)
                    when (event.id) {
                        DiveGrid.HERO -> {
                            val by = now.foes.firstOrNull { it.id == striker }
                            val shield = if (by == null) null else cover(now)
                            if (shield != null) {
                                change(shield) { it.copy(hp = (it.hp - event.damage).coerceAtLeast(0)) }
                                continue
                            }
                            now = harm(now, event.damage, DiveNote.HURT, by?.species ?: 0)
                            if (by != null) now = thorns(now, by)
                        }
                        in DiveGrid.FRIENDS -> {
                            change(event.id) { it.copy(hp = (it.hp - event.damage).coerceAtLeast(0)) }
                            val fallen = now.allies.getOrNull(DiveGrid.seat(event.id))?.unit
                            if (fallen?.hp == 0) now = now.copy(note = DiveNote.PARTNER_DOWN, noteSpecies = fallen.species)
                        }
                        else -> now.foes.firstOrNull { it.id == event.id }?.let {
                            val worn = striker == null || striker == event.id
                            val next = strike(now, it, event.damage + if (worn) 0 else bonus)
                            now = if (worn && next.foes.any { foe -> foe.id == it.id }) next.copy(note = now.note, noteSpecies = now.noteSpecies) else next
                        }
                    }
                }
            }
        }
        return now
    }

    private fun cover(state: DiveState): Int? {
        val rank = DivePerks.rank(state, DivePerk.COVER)
        if (rank == 0 || Random(state.seed * SWAP_ODDS + state.turn).nextInt(DivePerks.COVER_ODDS) >= rank) return null
        val seat = state.allies.indexOfFirst { it.unit.hp > 0 && apart(it.unit.spot, state.hero.spot) <= 1 }
        return if (seat < 0) null else DiveGrid.FRIENDS.first - seat
    }

    private fun unit(state: DiveState, id: Int): DiveUnit? = when (id) {
        DiveGrid.HERO -> state.hero
        in DiveGrid.FRIENDS -> state.allies.getOrNull(DiveGrid.seat(id))?.unit
        else -> state.foes.firstOrNull { it.id == id }
    }

    private fun spotOf(state: DiveState, id: Int): DiveSpot? = unit(state, id)?.spot

    private fun landed(state: DiveState, id: Int, damage: Int): DiveState {
        val act = state.acts.lastOrNull() ?: return state
        val hit = unit(state, id) ?: return state
        val shown = DiveHit(id, hit.species, hit.spot, damage, (hit.hp - damage).coerceAtLeast(0), hit.maxHp, hit.boss)
        return state.copy(acts = state.acts.dropLast(1) + act.copy(hits = act.hits + shown))
    }

    private fun blow(state: DiveState, foe: DiveUnit, damage: Int): DiveState {
        val here = state.hero.spot
        val way = DiveSpot((foe.spot.x - here.x).coerceIn(-1, 1), (foe.spot.y - here.y).coerceIn(-1, 1))
        return strike(landed(state.copy(acts = state.acts + DiveAct(DiveGrid.HERO, REGULAR, here, way)), foe.id, damage), foe, damage)
    }

    private fun regular(state: DiveState, foe: DiveUnit): Int {
        val battle = DiveGrid.battle(state)
        return battle.damage(battle.fighters.first(), battle.fighters.first { it.id == foe.id }, DiveGrid.regular)
    }

    fun hits(state: DiveState, foe: DiveUnit): Int = (foe.hp + regular(state, foe) - 1) / regular(state, foe).coerceAtLeast(1)

    private fun guard(state: DiveState, id: Int, spot: DiveSpot): DiveUnit {
        val hp = 40 + 6 * state.floor
        return DiveUnit(KECLEON, spot, hp, hp, id)
    }

    private fun free(state: DiveState): List<DiveSpot> {
        val taken = state.foes.map { it.spot }.toSet() + state.hero.spot + state.allies.map { it.unit.spot } + listOfNotNull(state.keeper)
        return distances(state.map, state.stairs).keys.filter { it !in taken }.sortedWith(compareBy({ it.y }, { it.x }))
    }

    internal fun steal(state: DiveState): DiveState {
        val keeper = state.keeper ?: return state
        val shop = state.shop ?: return state
        val near = free(state).filter { it !in shop }.sortedBy { apart(it, keeper) }.take(GUARDS - 1)
        val guards = (listOf(keeper) + near).mapIndexed { i, spot -> guard(state, GUARD_ID + i, spot) }
        return state.copy(foes = state.foes + guards, items = state.items.map { it.copy(price = 0) }, keeper = null, thief = true, note = DiveNote.SHOP_THIEF)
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
        val crowd = free(state).filter { it in house && apart(it, state.hero.spot) >= HOUSE_GAP }.shuffled(random).take((3 + depth / 6).coerceAtMost(5))
        val pack = crowd.mapIndexed { i, spot ->
            val species = DiveRun.places[state.dungeon].foes.random(random)
            val hp = DiveStats.foeHp(species, depth) * 2 / 3
            DiveUnit(species, spot, hp, hp, HOUSE_ID + i, asleep = true)
        }
        return state.copy(foes = state.foes + pack, house = null, raided = pack.isNotEmpty(), note = DiveNote.HOUSE)
    }

    private fun pickUp(state: DiveState): DiveState {
        val item = state.items.firstOrNull { it.spot == state.hero.spot } ?: return state
        val rest = state.items - item
        return when {
            item.price > 0 -> state
            item.kind == DiveKind.CHEST -> state.copy(items = rest, picks = state.picks + 1, note = DiveNote.VAULT)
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
                val taken = shown.foes.map { it.spot }.toSet() + shown.stairs + shown.hero.spot + shown.allies.map { it.unit.spot } + listOfNotNull(shown.keeper)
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
        return state.copy(status = status, atStairs = false, treasure = kept)
    }

    fun leave(state: DiveState): DiveState =
        if (!state.atStairs || state.status != DiveStatus.PLAYING) state else end(state, if (DiveRun.won(state)) DiveStatus.CLEARED else DiveStatus.LEFT)

    fun use(state: DiveState, slot: Int, at: Int? = null): DiveState {
        if (!ready(state)) return state
        val kind = state.bag.getOrNull(slot) ?: return state
        val random = dice(state)
        val bag = state.bag.filterIndexed { i, _ -> i != slot }
        val fresh = state.copy(bag = bag, acts = emptyList())
        return when (kind) {
            DiveKind.APPLE -> others(fresh.copy(belly = BELLY, hero = state.hero.copy(hp = (state.hero.hp + APPLE_HEAL).coerceAtMost(state.hero.maxHp)), note = DiveNote.ATE), random)
            DiveKind.PEBBLE -> {
                val foe = state.foes.firstOrNull { it.id == at }
                    ?: state.foes.filter { apart(it.spot, state.hero.spot) <= PEBBLE_RANGE }.minByOrNull { apart(it.spot, state.hero.spot) }
                    ?: return state.copy(note = DiveNote.NO_TARGET)
                val hit = blow(fresh, foe, PEBBLE_DAMAGE)
                others(hit.copy(note = if (hit.note == DiveNote.HIT) DiveNote.THREW else hit.note), random)
            }
            DiveKind.TREASURE, DiveKind.GUMMI, DiveKind.POKE, DiveKind.CHEST -> state
        }
    }

    fun wait(state: DiveState): DiveState =
        if (!ready(state)) state else others(state.copy(note = DiveNote.NONE, acts = emptyList()), dice(state))

    private fun strike(state: DiveState, foe: DiveUnit, damage: Int): DiveState {
        val left = foe.hp - damage
        if (left > 0) return state.copy(foes = state.foes.map { if (it.id == foe.id) it.copy(hp = left, asleep = false) else it }, note = DiveNote.HIT, noteSpecies = foe.species)
        val beaten = state.beaten + 1
        val exp = state.exp + DiveStats.foeExp(DiveGrid.foeLevel(state, foe)) * if (foe.boss) BOSS_EXP else if (foe.strong) KEEPER_EXP else 1
        val gained = DiveStats.level(exp) - level(state)
        val grew = gained > 0
        val health = DiveStats.heroHp(state.hero.species, DiveStats.level(exp)) - DiveStats.heroHp(state.hero.species, level(state))
        val grown = state.hero.copy(hp = state.hero.hp + health, maxHp = state.hero.maxHp + health)
        val hero = grown.copy(hp = (grown.hp + DivePerks.LEECH_HP * DivePerks.rank(state, DivePerk.LEECH)).coerceAtMost(grown.maxHp))
        val rest = state.foes.filter { it.id != foe.id }
        val swept = state.raided && rest.none { it.id in HOUSE_ID until BOSS_ID }
        val picks = listOf(grew, foe.boss, swept).count { it }
        val asks = state.asks +
            listOfNotNull(
                DiveAsk(DiveAskKind.EVOLVE).takeIf { foe.boss && state.floor <= DiveEvents.EVOLVE_UNTIL },
                DiveAsk(DiveAskKind.JOIN, foe.species).takeIf { !foe.strong && DiveEvents.joins(state, foe.species) },
            )
        return state.copy(
            asks = asks, foes = rest, beaten = beaten, exp = exp, hero = hero, picks = state.picks + picks, raided = state.raided && !swept,
            bosses = if (foe.boss) state.bosses + state.dungeon else state.bosses,
            note = if (grew) DiveNote.LEVEL else DiveNote.BEAT, noteSpecies = foe.species,
        )
    }

    private fun adjacent(map: List<String>, a: DiveSpot, b: DiveSpot) = a != b && canStep(map, a, b)

    private fun apart(a: DiveSpot, b: DiveSpot) = max(abs(a.x - b.x), abs(a.y - b.y))

    private fun allyTurn(state: DiveState, seat: Int, map: GridMap): DiveState {
        val ally = state.allies.getOrNull(seat)?.takeIf { it.unit.hp > 0 } ?: return state
        val friend = ally.unit
        val battle = DiveGrid.battle(state, map)
        val me = battle.fighters.first { it.id == DiveGrid.FRIENDS.first - seat }
        val choice = battle.choose(me)
        if (choice is GridAction.Use) {
            val spent = state.copy(allies = state.allies.mapIndexed { a, other ->
                if (a != seat) other else other.copy(pp = other.pp.mapIndexed { i, n -> if (i == choice.slot) n - 1 else n })
            })
            val acted = apply(spent, battle.act(me, choice))
            return if (state.note == DiveNote.NONE) acted else acted.copy(note = state.note, noteSpecies = state.noteSpecies)
        }
        if (apart(friend.spot, state.hero.spot) <= 1) return state
        val others = state.foes.map { it.spot } + state.allies.filterIndexed { a, _ -> a != seat }.map { it.unit.spot }
        val step = map.firstStep(DiveGrid.cell(friend.spot), DiveGrid.cell(state.hero.spot), others.map { DiveGrid.cell(it) }.toSet()) ?: return state
        val next = DiveGrid.spot(DiveGrid.cell(friend.spot) + step)
        if (next in others || next == state.hero.spot) return state
        return state.copy(allies = state.allies.mapIndexed { a, other -> if (a != seat) other else other.copy(unit = friend.copy(spot = next)) })
    }

    private fun ail(state: DiveState): DiveState {
        val hero = state.hero
        val mine = hero.ailment ?: return state
        return state.copy(
            hero = hero.copy(
                hp = if (mine == DiveAilment.PARALYSE) hero.hp else (hero.hp - AILMENT_DAMAGE).coerceAtLeast(1),
                ailing = hero.ailing - 1, ailment = mine.takeIf { hero.ailing > 1 },
            ),
        )
    }

    private fun foeTurn(state: DiveState, id: Int, map: GridMap): DiveState {
        val foe = state.foes.firstOrNull { it.id == id } ?: return state
        val guard = state.thief && foe.species == KECLEON
        var now = state
        if (foe.asleep) {
            val near = (listOf(now.hero) + now.allies.map { it.unit }.filter { it.hp > 0 }).any { apart(foe.spot, it.spot) <= 1 }
            if (!near) return now
            now = now.copy(foes = now.foes.map { if (it.id == id) it.copy(asleep = false) else it })
        }
        if (guard) now = now.copy(foes = now.foes.map { if (it.id == id) it.copy(lastSeen = now.hero.spot) else it })
        val battle = DiveGrid.battle(now, map)
        val me = battle.fighters.first { it.id == id }
        val action = battle.choose(me)
        val events = battle.act(me, action)
        now = now.copy(
            foes = now.foes.map {
                if (it.id != id) it else it.copy(
                    lastSeen = me.lastSeen?.let(DiveGrid::spot), facing = DiveGrid.spot(me.facing), ailment = me.ailment, ailing = me.ailmentTurns,
                )
            },
        )
        return apply(now, events)
    }

    private fun others(state: DiveState, random: Random): DiveState {
        val map = DiveGrid.map(state)
        var now = state
        for (seat in now.allies.indices) now = allyTurn(now, seat, map)
        now = ail(now)
        for (id in now.foes.map { it.id }) {
            if (now.status != DiveStatus.PLAYING) return now
            now = foeTurn(now, id, map)
            if (now.thief && now.status == DiveStatus.PLAYING && now.foes.any { it.id == id && it.species == KECLEON && apart(it.spot, now.hero.spot) > 1 }) now = foeTurn(now, id, map)
        }
        if (now.status != DiveStatus.PLAYING) return now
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
    private const val BOSS_HEALTH = 2
    private const val BOSS_EXP = 5
    private const val KEEPER_EXP = 2
    private const val GUARD_ID = 1000
    private const val HOUSE_ID = 100
}
