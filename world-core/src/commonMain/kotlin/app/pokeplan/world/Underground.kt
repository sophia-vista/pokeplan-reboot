package app.pokeplan.world

import kotlin.math.abs
import kotlin.random.Random
import kotlinx.serialization.Serializable

enum class DigSort(val label: String) { SPHERE("Spheres"), STONE("Stones"), FOSSIL("Fossils"), PLATE("Plates"), TREASURE("Treasure") }

enum class DigFind(val label: String, val sort: DigSort, val art: String, val worth: Int, shape: String, val bag: Boolean = false) {
    SMALL_RED("Small Red Sphere", DigSort.SPHERE, "small_red_sphere", 2, "XX/XX"),
    SMALL_BLUE("Small Blue Sphere", DigSort.SPHERE, "small_blue_sphere", 2, "XX/XX"),
    SMALL_GREEN("Small Green Sphere", DigSort.SPHERE, "small_green_sphere", 2, "XX/XX"),
    SMALL_PALE("Small Pale Sphere", DigSort.SPHERE, "small_pale_sphere", 4, "XX/XX"),
    SMALL_PRISM("Small Prism Sphere", DigSort.SPHERE, "small_prism_sphere", 5, "XX/XX"),
    LARGE_RED("Large Red Sphere", DigSort.SPHERE, "large_red_sphere", 6, "XXX/XXX/XXX"),
    LARGE_BLUE("Large Blue Sphere", DigSort.SPHERE, "large_blue_sphere", 6, "XXX/XXX/XXX"),
    LARGE_GREEN("Large Green Sphere", DigSort.SPHERE, "large_green_sphere", 6, "XXX/XXX/XXX"),
    LARGE_PALE("Large Pale Sphere", DigSort.SPHERE, "large_pale_sphere", 10, "XXX/XXX/XXX"),
    LARGE_PRISM("Large Prism Sphere", DigSort.SPHERE, "large_prism_sphere", 14, "XXX/XXX/XX."),
    FIRE_STONE("Fire Stone", DigSort.STONE, "fire_stone", 0, "XXX/XXX/XXX"),
    WATER_STONE("Water Stone", DigSort.STONE, "water_stone", 0, "XXX/XXX/XX."),
    THUNDER_STONE("Thunder Stone", DigSort.STONE, "thunderstone", 0, ".XX/XXX/XX."),
    LEAF_STONE("Leaf Stone", DigSort.STONE, "leaf_stone", 0, ".X./XXX/XXX/.X."),
    MOON_STONE("Moon Stone", DigSort.STONE, "moon_stone", 0, ".XXX/XXX."),
    SUN_STONE("Sun Stone", DigSort.STONE, "sun_stone", 0, ".X./XXX/XXX"),
    EVERSTONE("Everstone", DigSort.STONE, "everstone", 0, "XXXX/XXXX"),
    OVAL_STONE("Oval Stone", DigSort.STONE, "oval_stone", 0, "XXX/XXX/XXX"),
    HARD_STONE("Hard Stone", DigSort.STONE, "hard_stone", 0, "XX/XX"),
    HEAT_ROCK("Heat Rock", DigSort.STONE, "heat_rock", 0, "X.X./XXXX/XXXX"),
    DAMP_ROCK("Damp Rock", DigSort.STONE, "damp_rock", 0, "XXX/XXX/X.X"),
    ICY_ROCK("Icy Rock", DigSort.STONE, "icy_rock", 0, ".XX./XXXX/XXXX/X..X"),
    SMOOTH_ROCK("Smooth Rock", DigSort.STONE, "smooth_rock", 0, "..X./XXX./.XXX/.X.."),
    DUSK_STONE("Dusk Stone", DigSort.STONE, "dusk_stone", 0, "XXX/XXX/XXX", true),
    DAWN_STONE("Dawn Stone", DigSort.STONE, "dawn_stone", 0, ".X./XXX/XXX", true),
    SHINY_STONE("Shiny Stone", DigSort.STONE, "shiny_stone", 0, "XXX/XXX/XXX", true),
    ICE_STONE("Ice Stone", DigSort.STONE, "ice_stone", 0, "XXX/XXX/XX.", true),
    FLOAT_STONE("Float Stone", DigSort.STONE, "float_stone", 0, "XX/XX", true),
    HELIX("Helix Fossil", DigSort.FOSSIL, "helix_fossil", 0, ".XXX/XXXX/XXXX/XXX."),
    DOME("Dome Fossil", DigSort.FOSSIL, "dome_fossil", 0, "XXXXX/XXXXX/XXXXX/.XXX."),
    OLD_AMBER("Old Amber", DigSort.FOSSIL, "old_amber", 0, ".XXX/XXXX/XXXX/XXX."),
    ROOT("Root Fossil", DigSort.FOSSIL, "root_fossil", 0, "XXXX./XXXXX/XX.XX/...XX/..XX."),
    CLAW("Claw Fossil", DigSort.FOSSIL, "claw_fossil", 0, "..XX/.XXX/.XXX/XXX./XX.."),
    SKULL("Skull Fossil", DigSort.FOSSIL, "skull_fossil", 0, "XXXX/XXXX/XXXX/.XX."),
    ARMOR("Armor Fossil", DigSort.FOSSIL, "armor_fossil", 0, ".XXX./.XXX./XXXXX/.XXX."),
    COVER("Cover Fossil", DigSort.FOSSIL, "cover_fossil", 0, "XXX/XXX/XXX", true),
    PLUME("Plume Fossil", DigSort.FOSSIL, "plume_fossil", 0, ".XX/XXX/XX.", true),
    JAW("Jaw Fossil", DigSort.FOSSIL, "jaw_fossil", 0, ".XXX/XXXX/XXXX/XXX.", true),
    SAIL("Sail Fossil", DigSort.FOSSIL, "sail_fossil", 0, "XXX./XXXX/XXXX/.XXX", true),
    BIRD("Fossilized Bird", DigSort.FOSSIL, "fossilized_bird", 0, ".XX./XXXX/XXXX/.XX.", true),
    FISH("Fossilized Fish", DigSort.FOSSIL, "fossilized_fish", 0, "XXX./XXXX/XXXX/.XXX", true),
    DRAKE("Fossilized Drake", DigSort.FOSSIL, "fossilized_drake", 0, ".XXX/XXXX/XXXX/XXX.", true),
    DINO("Fossilized Dino", DigSort.FOSSIL, "fossilized_dino", 0, "XXXX/XXXX/XXXX/.XX.", true),
    RED_SHARD("Red Shard", DigSort.TREASURE, "red_shard", 0, "XXX/XX./XXX"),
    BLUE_SHARD("Blue Shard", DigSort.TREASURE, "blue_shard", 0, "XXX/XXX/XX."),
    YELLOW_SHARD("Yellow Shard", DigSort.TREASURE, "yellow_shard", 0, "X.X./XXX./XXXX"),
    GREEN_SHARD("Green Shard", DigSort.TREASURE, "green_shard", 0, "XXXX/XXXX/X..X"),
    HEART_SCALE("Heart Scale", DigSort.TREASURE, "heart_scale", 0, "X./XX"),
    STAR_PIECE("Star Piece", DigSort.TREASURE, "star_piece", 0, ".X./XXX/.X."),
    RARE_BONE("Rare Bone", DigSort.TREASURE, "rare_bone", 0, "XXX/.X./.X./.X./.X./XXX"),
    REVIVE("Revive", DigSort.TREASURE, "revive", 0, ".X./.X./.X."),
    MAX_REVIVE("Max Revive", DigSort.TREASURE, "max_revive", 0, ".X./XXX/.X."),
    IRON_BALL("Iron Ball", DigSort.TREASURE, "iron_ball", 0, "XXX/XXX/XXX"),
    LIGHT_CLAY("Light Clay", DigSort.TREASURE, "light_clay", 0, "X.X./XXX./XXXX/.X.X"),
    ODD_KEYSTONE("Odd Keystone", DigSort.TREASURE, "odd_keystone", 0, ".XX./XXXX/XXXX/XXXX"),
    ROCKY_HELMET("Rocky Helmet", DigSort.TREASURE, "rocky_helmet", 0, "XXX/XXX/XXX", true),
    COMET_SHARD("Comet Shard", DigSort.TREASURE, "comet_shard", 0, "XX/XX", true),
    NUGGET("Nugget", DigSort.TREASURE, "nugget", 0, "XX/XX", true),
    BIG_NUGGET("Big Nugget", DigSort.TREASURE, "big_nugget", 0, "XXX/XXX/XXX", true),
    RELIC_COPPER("Relic Copper", DigSort.TREASURE, "relic_copper", 0, "XX/XX", true),
    RELIC_SILVER("Relic Silver", DigSort.TREASURE, "relic_silver", 0, "XX/XX", true),
    RELIC_GOLD("Relic Gold", DigSort.TREASURE, "relic_gold", 0, "XX/XX", true),
    RELIC_VASE("Relic Vase", DigSort.TREASURE, "relic_vase", 0, "XX/XX", true),
    RELIC_STATUE("Relic Statue", DigSort.TREASURE, "relic_statue", 0, "XX/XX/XX", true),
    RELIC_CROWN("Relic Crown", DigSort.TREASURE, "relic_crown", 0, "XXX/XXX", true),
    FLAME_PLATE("Flame Plate", DigSort.PLATE, "flame_plate", 0, "XXXX/XXXX/XXXX"),
    SPLASH_PLATE("Splash Plate", DigSort.PLATE, "splash_plate", 0, "XXXX/XXXX/XXXX"),
    ZAP_PLATE("Zap Plate", DigSort.PLATE, "zap_plate", 0, "XXXX/XXXX/XXXX"),
    MEADOW_PLATE("Meadow Plate", DigSort.PLATE, "meadow_plate", 0, "XXXX/XXXX/XXXX"),
    ICICLE_PLATE("Icicle Plate", DigSort.PLATE, "icicle_plate", 0, "XXXX/XXXX/XXXX"),
    FIST_PLATE("Fist Plate", DigSort.PLATE, "fist_plate", 0, "XXXX/XXXX/XXXX"),
    TOXIC_PLATE("Toxic Plate", DigSort.PLATE, "toxic_plate", 0, "XXXX/XXXX/XXXX"),
    EARTH_PLATE("Earth Plate", DigSort.PLATE, "earth_plate", 0, "XXXX/XXXX/XXXX"),
    SKY_PLATE("Sky Plate", DigSort.PLATE, "sky_plate", 0, "XXXX/XXXX/XXXX"),
    MIND_PLATE("Mind Plate", DigSort.PLATE, "mind_plate", 0, "XXXX/XXXX/XXXX"),
    INSECT_PLATE("Insect Plate", DigSort.PLATE, "insect_plate", 0, "XXXX/XXXX/XXXX"),
    STONE_PLATE("Stone Plate", DigSort.PLATE, "stone_plate", 0, "XXXX/XXXX/XXXX"),
    SPOOKY_PLATE("Spooky Plate", DigSort.PLATE, "spooky_plate", 0, "XXXX/XXXX/XXXX"),
    DRACO_PLATE("Draco Plate", DigSort.PLATE, "draco_plate", 0, "XXXX/XXXX/XXXX"),
    DREAD_PLATE("Dread Plate", DigSort.PLATE, "dread_plate", 0, "XXXX/XXXX/XXXX"),
    IRON_PLATE("Iron Plate", DigSort.PLATE, "iron_plate", 0, "XXXX/XXXX/XXXX"),
    ;

    val rows: List<String> = shape.split('/')
    val item: String get() = if (this == THUNDER_STONE) "thunder-stone" else art.replace('_', '-')
}

enum class DigRock(val art: String, shape: String) {
    LINE("rock_horizontal_line", "XXXX"),
    POST("rock_vertical_line", "X/X/X/X"),
    SQUARE("rock_square", "XX/XX"),
    BLOCK("rock_large_square", "XXX/XXX/XXX"),
    SLAB("rock_horizontal_rectangle", "XXXX/XXXX"),
    TALL("rock_vertical_rectangle", "XX/XX/XX/XX"),
    TEE("rock_T_shape", "XXX/.X."),
    ESS("rock_s_shape", ".XX/XX."),
    ZED("rock_z_shape", "XX./.XX"),
    ;

    val rows: List<String> = shape.split('/')
}

enum class DigTool(val label: String, val wear: Int, val cost: Int, val detail: String, val art: String) {
    PICK("Pick", 4, 0, "Small, gentle", "tool_pick"),
    HAMMER("Hammer", 8, 0, "Wide, rough", "tool_hammer"),
    DRILL("Drill", 12, 250, "Bores one square, breaks rock", "explorer-kit"),
    DOWSER("Dowser", 6, 150, "Finds what is near, no digging", "dowsing-machine"),
}

enum class DigUpgrade(val label: String, val detail: String, val max: Int, val cost: Int) {
    WALL("Props", "Walls hold longer", 6, 20),
    PICK("Light pick", "The pick wears walls less", 1, 120),
    HAMMER("Soft hammer", "The hammer wears walls less", 3, 50),
    RADAR("Radar", "Shows where finds lie", 2, 60),
}

enum class DigHelper(val species: Int, val move: String, val detail: String, val wall: Int) {
    CRANIDOS(408, "Headbutt", "Breaks a wide patch, no wear", 0),
    SHIELDON(410, "Iron Defense", "Steadies the wall", 0),
    BRONZOR(436, "Extrasensory", "Shows one hidden find", 0),
    BIDOOF(399, "Hyper Fang", "Clears a whole row a little", 4),
    GIBLE(443, "Dig", "Uncovers one shown find", 7),
}

enum class DigCave(val label: String, val catch: String, val from: Int, val bonus: Int, val wear: Int) {
    EARTH("Earth", "", 1, 0, 0),
    CRYSTAL("Crystal", "Hits mirror across, a bit more wear", 3, 0, 1),
    FOSSIL_BED("Fossil bed", "One more fossil, more rock", 4, 0, 0),
    ICE("Ice", "Radar sees nothing, spheres x1.5", 5, 50, 0),
    LAVA("Lava", "Walls wear fast, spheres x2", 6, 100, 2),
    RUINS("Ruins", "A plate or keystone for sure", 8, 0, 0),
}

enum class DigStatus { DIGGING, CLEARED, FALLEN }

enum class DigNote { NONE, DIRT, ROCK, FOUND, CLEARED, FALLEN, HELPED }

@Serializable
data class DigSpot(val x: Int, val y: Int)

@Serializable
data class DigBuried(val find: DigFind, val at: DigSpot, val found: Boolean = false, val shown: Boolean = false)

@Serializable
data class DigStone(val rock: DigRock, val at: DigSpot)

@Serializable
data class DigTunnel(val sort: DigSort, val rocky: Boolean, val cave: DigCave = DigCave.EARTH)

@Serializable
data class DigState(
    val seed: Long,
    val wall: Int,
    val layers: List<String>,
    val buried: List<DigBuried>,
    val rocks: List<DigStone>,
    val holds: Int,
    val holdsMax: Int,
    val tool: DigTool = DigTool.PICK,
    val haul: List<DigFind> = emptyList(),
    val crew: List<DigHelper> = emptyList(),
    val used: Set<DigHelper> = emptySet(),
    val tunnels: List<DigTunnel> = emptyList(),
    val status: DigStatus = DigStatus.DIGGING,
    val note: DigNote = DigNote.NONE,
    val paid: Int = 0,
    val cave: DigCave = DigCave.EARTH,
    val bonus: Int = 0,
    val bonusPaid: Int = 0,
    val deep: Boolean = false,
    val mods: Set<DigMod> = emptySet(),
)

@Serializable
data class DigProgress(
    val spheres: Int = 0,
    val best: Int = 0,
    val finds: Map<DigFind, Int> = emptyMap(),
    val upgrades: Map<DigUpgrade, Int> = emptyMap(),
    val crew: List<DigHelper> = listOf(DigHelper.CRANIDOS, DigHelper.SHIELDON),
    val bagged: Map<DigFind, Int>? = null,
    val tools: Set<DigTool> = emptySet(),
    val shown: Set<Int> = emptySet(),
    val deepBest: Int = 0,
    val giant: Boolean = false,
    val base: Map<Int, DigFind> = emptyMap(),
) {
    fun has(tool: DigTool): Boolean = tool.cost == 0 || tool in tools

    fun level(u: DigUpgrade): Int = upgrades[u] ?: 0
}

object Underground {
    const val WIDTH = 11
    const val HEIGHT = 13
    const val CREW = 2
    const val HOLDS = 260
    const val DEEPER = 10
    const val WEAKEST = 60
    const val EASY_START = 120
    const val BRACE = 40
    private const val DEEPEST = 6
    private const val THIN_PERCENT = 60

    fun cells(rows: List<String>, at: DigSpot): List<DigSpot> =
        rows.flatMapIndexed { y, row -> row.mapIndexedNotNull { x, c -> if (c == 'X') DigSpot(at.x + x, at.y + y) else null } }

    fun layer(state: DigState, at: DigSpot): Int = state.layers.getOrNull(at.y)?.getOrNull(at.x)?.digitToInt() ?: 0

    fun start(progress: DigProgress, seed: Long): DigState = wall(progress, seed, 1, DigTunnel(DigSort.SPHERE, false), emptyList())

    fun dive(progress: DigProgress, seed: Long, mods: Set<DigMod>): DigState {
        val cave = DigCave.entries.random(Random(seed))
        return wall(progress, seed, 1, DigTunnel(DigSort.TREASURE, false, cave), emptyList(), deep = true, mods = mods)
    }

    fun next(state: DigState, progress: DigProgress, choice: Int): DigState {
        val tunnel = state.tunnels.getOrNull(choice)
        if (state.status != DigStatus.CLEARED || tunnel == null) return state
        return wall(progress, state.seed, state.wall + 1, tunnel, state.haul, state.deep, state.mods).copy(tool = state.tool, paid = state.paid, bonus = state.bonus, bonusPaid = state.bonusPaid)
    }

    private fun wall(progress: DigProgress, seed: Long, number: Int, tunnel: DigTunnel, haul: List<DigFind>, deep: Boolean = false, mods: Set<DigMod> = emptySet()): DigState {
        val depth = if (deep) number + DeepSeam.DEPTH else number
        val random = Random(seed * 1_000_003 + number)
        val taken = mutableSetOf<DigSpot>()
        fun place(rows: List<String>): DigSpot? {
            repeat(60) {
                val at = DigSpot(random.nextInt(WIDTH - rows.maxOf { it.length } + 1), random.nextInt(HEIGHT - rows.size + 1))
                val cells = cells(rows, at)
                if (cells.none { it in taken }) {
                    taken += cells
                    return at
                }
            }
            return null
        }
        val count = if (depth == 1) 2 else 2 + random.nextInt(2) + if (tunnel.rocky) 1 else 0
        val rolled = List(count) { i -> pick(random, if (i == 0 || random.nextInt(3) == 0) tunnel.sort else null, depth) }.sortedByDescending { it.rows.sumOf(String::length) }
        val promised = when (tunnel.cave) {
            DigCave.FOSSIL_BED -> DigFind.entries.filter { it.sort == DigSort.FOSSIL }.random(random)
            DigCave.RUINS -> DigFind.entries.filter { it.sort == DigSort.PLATE || it == DigFind.ODD_KEYSTONE }.random(random)
            else -> null
        }
        val wanted = listOfNotNull(promised) + rolled
        val buried = wanted.mapNotNull { find -> place(find.rows)?.let { DigBuried(find, it) } }
        val rocks = List((1 + depth / 3 + if (tunnel.rocky) 2 else 0).coerceAtMost(6) + (if (tunnel.cave == DigCave.FOSSIL_BED) 2 else 0) + if (DigMod.ROCKY in mods) 3 else 0) { DigRock.entries.random(random) }
            .mapNotNull { rock -> place(rock.rows)?.let { DigStone(rock, it) } }
        val grid = Array(HEIGHT) { IntArray(WIDTH) { 2 } }
        fun heap(depth: Int, size: Int) {
            val cx = random.nextInt(WIDTH)
            val cy = random.nextInt(HEIGHT)
            for (y in cy - size..cy + size) for (x in cx - size..cx + size) {
                val corner = kotlin.math.abs(x - cx) == size && kotlin.math.abs(y - cy) == size
                if (!corner && y in 0 until HEIGHT && x in 0 until WIDTH) grid[y][x] = depth
            }
        }
        repeat(if (depth == 1) 2 else 4 + depth / 2) { heap(4, 3) }
        repeat(minOf(8, depth / 2)) { heap(DEEPEST, 2) }
        val firm = (HOLDS + progress.level(DigUpgrade.WALL) * 12 - DEEPER * (depth - 1)).coerceAtLeast(WEAKEST) + if (depth == 1) EASY_START else 0
        val holds = if (DigMod.THIN in mods) firm * THIN_PERCENT / 100 else firm
        val radar = buried.indices.shuffled(random).take(if (tunnel.cave == DigCave.ICE) 0 else progress.level(DigUpgrade.RADAR)).toSet()
        return DigState(
            seed = seed, wall = number, layers = grid.map { row -> row.joinToString("") }, rocks = rocks, holds = holds, holdsMax = holds,
            buried = buried.mapIndexed { i, b -> b.copy(shown = i in radar) }, haul = haul, crew = if (DigMod.ALONE in mods) emptyList() else progress.crew.take(CREW), cave = tunnel.cave, deep = deep, mods = mods,
        )
    }

    private fun pick(random: Random, sort: DigSort?, number: Int): DigFind {
        val kind = sort ?: when (random.nextInt(100)) {
            in 0 until 50 -> DigSort.SPHERE
            in 50 until 74 -> DigSort.STONE
            in 74 until 94 -> DigSort.TREASURE
            else -> if (number >= 4) DigSort.FOSSIL else DigSort.STONE
        }
        val pool = DigFind.entries.filter { it.sort == kind }
        if (kind != DigSort.SPHERE) return pool.random(random)
        return pool.filter { if (random.nextInt(10) < 3 + number) it.worth >= 5 else it.worth < 5 }.ifEmpty { pool }.random(random)
    }

    fun wear(progress: DigProgress, tool: DigTool): Int = tool.wear - when (tool) {
        DigTool.PICK -> progress.level(DigUpgrade.PICK)
        DigTool.HAMMER -> progress.level(DigUpgrade.HAMMER)
        DigTool.DRILL, DigTool.DOWSER -> 0
    }

    fun hit(state: DigState, progress: DigProgress, at: DigSpot): DigState {
        if (state.status != DigStatus.DIGGING || at.x !in 0 until WIDTH || at.y !in 0 until HEIGHT) return state
        val grid = grid(state)
        val cost = wear(progress, state.tool) + state.cave.wear
        if (state.tool == DigTool.DOWSER) {
            val near = state.buried.map { b ->
                val close = state.cave != DigCave.ICE && !b.found && cells(b.find.rows, b.at).any { abs(it.x - at.x) <= 1 && abs(it.y - at.y) <= 1 }
                if (close) b.copy(shown = true) else b
            }
            return settle(state.copy(buried = near), grid, cost, DigNote.HELPED)
        }
        if (state.tool == DigTool.DRILL) {
            grid.lower(at.x, at.y, DEEPEST)
            return settle(state.copy(rocks = state.rocks.filterNot { at in cells(it.rock.rows, it.at) }), grid, cost, DigNote.DIRT)
        }
        grid.lower(at.x, at.y, 2)
        val rock = grid[at.y][at.x] == 0 && state.rocks.any { at in cells(it.rock.rows, it.at) }
        if (!rock) {
            val side = if (state.tool == DigTool.HAMMER) 2 else 1
            for ((dx, dy) in SIDES) grid.lower(at.x + dx, at.y + dy, side)
            if (state.tool == DigTool.HAMMER) for ((dx, dy) in CORNERS) grid.lower(at.x + dx, at.y + dy, 1)
            val mirror = WIDTH - 1 - at.x
            if (state.cave == DigCave.CRYSTAL && mirror != at.x) grid.lower(mirror, at.y, 1)
        }
        return settle(state, grid, cost, if (rock) DigNote.ROCK else DigNote.DIRT)
    }

    fun help(state: DigState, helper: DigHelper, at: DigSpot = DigSpot(WIDTH / 2, HEIGHT / 2)): DigState {
        if (state.status != DigStatus.DIGGING || helper !in state.crew || helper in state.used) return state
        val hidden = if (state.cave == DigCave.ICE) -1 else state.buried.indexOfFirst { !it.found && !it.shown }
        val ready = state.copy(used = state.used + helper)
        val grid = grid(state)
        return when (helper) {
            DigHelper.SHIELDON -> ready.copy(holds = (state.holds + BRACE).coerceAtMost(state.holdsMax), note = DigNote.HELPED)
            DigHelper.BRONZOR -> if (hidden < 0) state else ready.copy(buried = state.buried.mapIndexed { i, b -> if (i == hidden) b.copy(shown = true) else b }, note = DigNote.HELPED)
            DigHelper.CRANIDOS -> {
                for (y in at.y - 1..at.y + 1) for (x in at.x - 1..at.x + 1) grid.lower(x, y, 4)
                settle(ready, grid, 0, DigNote.HELPED)
            }
            DigHelper.BIDOOF -> {
                for (x in 0 until WIDTH) grid.lower(x, at.y, 3)
                settle(ready, grid, 0, DigNote.HELPED)
            }
            DigHelper.GIBLE -> {
                val target = state.buried.firstOrNull { it.shown && !it.found } ?: state.buried.takeIf { state.cave == DigCave.ICE }?.firstOrNull { !it.found } ?: return state
                cells(target.find.rows, target.at).forEach { grid.lower(it.x, it.y, DEEPEST) }
                settle(ready, grid, 0, DigNote.HELPED)
            }
        }
    }

    fun aims(helper: DigHelper): Boolean = helper == DigHelper.CRANIDOS || helper == DigHelper.BIDOOF

    private fun settle(state: DigState, grid: Array<IntArray>, wear: Int, note: DigNote): DigState {
        val buried = state.buried.map { b -> if (b.found || cells(b.find.rows, b.at).any { grid[it.y][it.x] > 0 }) b else b.copy(found = true) }
        val fresh = buried.filterIndexed { i, b -> b.found && !state.buried[i].found }.map { it.find }
        val holds = (state.holds - wear).coerceAtLeast(0)
        val status = when {
            buried.all { it.found } -> DigStatus.CLEARED
            holds == 0 -> DigStatus.FALLEN
            else -> DigStatus.DIGGING
        }
        val next = state.copy(
            layers = grid.map { row -> row.joinToString("") }, buried = buried, holds = holds, haul = state.haul + fresh, status = status,
            bonus = state.bonus + fresh.sumOf { it.worth } * (state.cave.bonus + state.mods.sumOf { it.bonus }) / 100,
            note = when { status == DigStatus.CLEARED -> DigNote.CLEARED; status == DigStatus.FALLEN -> DigNote.FALLEN; fresh.isNotEmpty() -> DigNote.FOUND; else -> note },
        )
        return if (status == DigStatus.CLEARED) next.copy(tunnels = tunnels(state.seed, state.wall)) else next
    }

    private fun tunnels(seed: Long, wall: Int): List<DigTunnel> {
        val random = Random(seed * 31 + wall * 7_919)
        val open = DigSort.entries.filter { it != DigSort.FOSSIL || wall >= 2 }.filter { it != DigSort.PLATE || wall >= 4 }.shuffled(random)
        val caves = cavesFor(wall + 1).shuffled(random)
        return listOf(DigTunnel(open[0], false, caves.first()), DigTunnel(open[1], true, caves.getOrElse(1) { caves.first() }))
    }

    fun collect(progress: DigProgress, state: DigState): Pair<DigProgress, DigState> {
        val fresh = state.haul.drop(state.paid)
        val cleared = state.status == DigStatus.CLEARED
        val best = if (cleared && !state.deep) maxOf(progress.best, state.wall) else progress.best
        val deepBest = if (cleared && state.deep) maxOf(progress.deepBest, state.wall) else progress.deepBest
        if (fresh.isEmpty() && best == progress.best && deepBest == progress.deepBest) return progress to state
        val finds = progress.finds.toMutableMap()
        fresh.forEach { finds[it] = (finds[it] ?: 0) + 1 }
        val spheres = progress.spheres + fresh.sumOf { it.worth } + (state.bonus - state.bonusPaid).coerceAtLeast(0)
        return Museum.reward(progress.copy(spheres = spheres, finds = finds, best = best, deepBest = deepBest)) to state.copy(paid = state.haul.size, bonusPaid = state.bonus)
    }

    fun cavesFor(wall: Int): List<DigCave> = DigCave.entries.filter { it.from <= wall }

    fun price(progress: DigProgress, upgrade: DigUpgrade): Int = upgrade.cost * (progress.level(upgrade) + 1)

    fun buy(progress: DigProgress, upgrade: DigUpgrade): DigProgress {
        val price = price(progress, upgrade)
        if (progress.level(upgrade) >= upgrade.max || progress.spheres < price) return progress
        return progress.copy(spheres = progress.spheres - price, upgrades = progress.upgrades + (upgrade to progress.level(upgrade) + 1))
    }

    fun buyTool(progress: DigProgress, tool: DigTool): DigProgress =
        if (progress.has(tool) || progress.spheres < tool.cost) progress
        else progress.copy(spheres = progress.spheres - tool.cost, tools = progress.tools + tool)

    fun joined(progress: DigProgress): List<DigHelper> = DigHelper.entries.filter { it.wall <= progress.best }

    fun swap(progress: DigProgress, helper: DigHelper): DigProgress = when {
        helper !in joined(progress) -> progress
        helper in progress.crew -> progress.copy(crew = progress.crew - helper)
        else -> progress.copy(crew = (progress.crew + helper).takeLast(CREW))
    }

    private val SIDES = listOf(0 to 1, 0 to -1, -1 to 0, 1 to 0)
    private val CORNERS = listOf(1 to 1, -1 to -1, -1 to 1, 1 to -1)

    private fun grid(state: DigState) = Array(HEIGHT) { y -> IntArray(WIDTH) { x -> state.layers[y][x].digitToInt() } }

    private fun Array<IntArray>.lower(x: Int, y: Int, by: Int) {
        if (y in indices && x in this[y].indices) this[y][x] = (this[y][x] - by).coerceAtLeast(0)
    }
}
