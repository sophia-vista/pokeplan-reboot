package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.dex.PokemonType

object DailyBoard {
    const val OFFERS = 8
    const val POKEMON_ONE_IN = 10
    private const val PREFIX = "daily"

    private val askers = listOf(25, 39, 52, 54, 79, 113, 133, 143, 175, 183, 216, 231, 280, 300, 311, 403, 427, 440, 506, 572, 661, 702, 742, 831, 926)
    private val rareOnes = listOf(131, 137, 147, 246, 371, 374, 443, 447, 570, 633)
    private val kinds = listOf(MissionKind.EXPLORE, MissionKind.ESCORT, MissionKind.DEFEAT, MissionKind.CHALLENGE, MissionKind.COLLECT)
    private val wanted = listOf(PokemonType.FIRE, PokemonType.WATER, PokemonType.GRASS, PokemonType.ELECTRIC, PokemonType.FIGHTING, PokemonType.FLYING, PokemonType.PSYCHIC, PokemonType.ROCK, PokemonType.GROUND, PokemonType.NORMAL)

    fun dungeons(data: WorldData): List<DungeonDef> = Dungeons.all.filter { data.rank >= it.needs && Story.opened(data, it.layer) >= it.chapter && (!it.postStory || data.layerDone(it.layer)) }

    private fun mix(day: Long, serial: Int, salt: Int): Int {
        var x = day * 1_000_003L + serial * 7_919L + salt * 104_729L
        x = x xor (x ushr 17)
        x *= -0x40a7b892e31b1a47L
        return ((x ushr 33) and 0x7fffffff).toInt()
    }

    private fun prizeOf(day: Long, serial: Int): String {
        if (mix(day, serial, 5) % POKEMON_ONE_IN == 0) return "mon" + rareOnes[mix(day, serial, 6) % rareOnes.size]
        val pick = mix(day, serial, 7)
        return when (mix(day, serial, 8) % 5) {
            0 -> Items.RARE_CANDY
            1 -> Items.vitamins.keys.toList()[pick % Items.vitamins.size]
            2 -> Items.NATURE_MINT
            3 -> Items.ABILITY_CAPSULE
            else -> Items.evolutionItems[pick % Items.evolutionItems.size]
        }
    }

    fun offer(data: WorldData, day: Long, serial: Int): String? {
        val open = dungeons(data)
        if (open.isEmpty()) return null
        val dungeon = open[mix(day, serial, 1) % open.size]
        val floor = (dungeon.floors / 2 + mix(day, serial, 2) % (dungeon.floors - dungeon.floors / 2) + 1).coerceIn(1, dungeon.floors)
        val kind = kinds[mix(day, serial, 3) % kinds.size]
        val asker = askers[mix(day, serial, 4) % askers.size]
        val type = if (mix(day, serial, 9) % 2 == 0) wanted[mix(day, serial, 10) % wanted.size].name else "-"
        return listOf(PREFIX, day, serial, dungeon.id, floor, kind.name, asker, type, prizeOf(day, serial)).joinToString(":")
    }

    fun poke(dungeon: DungeonDef, floor: Int): Int = floor * (30 + 15 * dungeon.needs.ordinal)

    fun mission(id: String): MissionDef? {
        val parts = id.split(":")
        if (parts.size != 9 || parts[0] != PREFIX) return null
        val dungeon = Dungeons.byId(parts[3]) ?: return null
        val floor = parts[4].toIntOrNull() ?: return null
        val kind = kinds.firstOrNull { it.name == parts[5] } ?: return null
        val asker = parts[6].toIntOrNull() ?: return null
        val wants = PokemonType.entries.firstOrNull { it.name == parts[7] }
        val prize = parts[8]
        val species = prize.removePrefix("mon").toIntOrNull()
        val count = when (kind) {
            MissionKind.ESCORT -> 3
            MissionKind.CHALLENGE -> 2
            MissionKind.COLLECT -> 10 + 5 * dungeon.needs.ordinal
            MissionKind.DEFEAT -> Outcomes.recommended(dungeon.needs)
            else -> 0
        }
        val name = Dex.species(asker).name
        val title = when (kind) {
            MissionKind.ESCORT -> "Walk with me, ${dungeon.name}"
            MissionKind.CHALLENGE -> "Go light, ${dungeon.name}"
            MissionKind.COLLECT -> "Gather berries"
            MissionKind.DEFEAT -> "Drive them off, ${dungeon.name}"
            else -> "Find the way, ${dungeon.name}"
        }
        val poke = poke(dungeon, floor)
        return MissionDef(
            id, title, "$name asks for help.", kind, dungeon.needs, false,
            if (kind == MissionKind.COLLECT) null else dungeon.id, if (kind == MissionKind.COLLECT) 0 else floor, count,
            poke = poke, xp = poke / 2, itemId = prize.takeIf { species == null }, itemCount = if (species == null) 1 else 0,
            asker = asker, wants = wants, pokemon = species,
        )
    }

    fun refill(data: WorldData, day: Long): WorldData {
        if (!Missions.boardOpen(data) || day <= data.offerDay) return data
        var next = data.copy(offerDay = day)
        var serial = next.offerSerial
        while (next.offers.size < OFFERS) {
            val id = offer(next, day, serial++) ?: break
            next = next.copy(offers = next.offers + id)
        }
        return next.copy(offerSerial = serial)
    }

    fun redraw(data: WorldData, day: Long): WorldData? {
        if (day <= data.redrawDay || data.offers.isEmpty()) return null
        val fresh = offer(data, day, data.offerSerial) ?: return null
        return data.copy(offers = data.offers.drop(1) + fresh, offerSerial = data.offerSerial + 1, redrawDay = day)
    }
}

object Chains {
    const val STEPS = 3
    private const val PREFIX = "chain"

    private class Tale(val layer: WorldLayer, val title: String, val asker: Int, val prize: Int)

    private val tales = listOf(
        Tale(WorldLayer.RESCUE, "the worried mother", 36, 133),
        Tale(WorldLayer.EXPLORERS, "the missing scarf", 440, 447),
        Tale(WorldLayer.KANTO, "the lost Ditto", 132, 131),
        Tale(WorldLayer.JOHTO, "the silent bell", 163, 246),
        Tale(WorldLayer.HOENN, "the drifting bottle", 278, 374),
        Tale(WorldLayer.SINNOH, "the old lantern", 425, 443),
        Tale(WorldLayer.UNOVA, "the broken statue", 562, 570),
        Tale(WorldLayer.KALOS, "the faded painting", 677, 704),
        Tale(WorldLayer.ALOLA, "the island delivery", 731, 778),
        Tale(WorldLayer.GALAR, "the empty stadium", 827, 885),
        Tale(WorldLayer.PALDEA, "the school picnic", 928, 996),
        Tale(WorldLayer.HISUI, "the torn map", 399, 234),
    )

    fun id(layer: WorldLayer, step: Int): String = "$PREFIX:${layer.id}:$step"

    private fun places(layer: WorldLayer): List<DungeonDef>? {
        val all = Dungeons.of(layer).filter { !it.postStory }.sortedBy { it.needs.ordinal * 100 + it.floors }
        if (all.isEmpty()) return null
        return listOf(all.first(), all[all.size / 2], all.last())
    }

    fun mission(id: String): MissionDef? {
        val parts = id.split(":")
        if (parts.size != 3 || parts[0] != PREFIX) return null
        val layer = WorldLayer.byId(parts[1]) ?: return null
        val step = parts[2].toIntOrNull()?.takeIf { it in 1..STEPS } ?: return null
        val tale = tales.firstOrNull { it.layer == layer } ?: return null
        val dungeon = places(layer)?.get(step - 1) ?: return null
        val floor = if (step == 1) (dungeon.floors / 2).coerceAtLeast(1) else dungeon.floors
        val last = step == STEPS
        val poke = DailyBoard.poke(dungeon, floor)
        val name = Dex.species(tale.asker).name
        return MissionDef(
            id, "${layer.label}: ${tale.title}", "$name asks. Step $step of $STEPS.", MissionKind.EXPLORE, dungeon.needs, true,
            dungeon.id, floor, poke = poke, xp = poke / 2,
            itemId = if (last) Items.ABILITY_PATCH else Items.RARE_CANDY, itemCount = 1,
            asker = tale.asker, pokemon = tale.prize.takeIf { last }, box = if (last) 3 else 0,
        )
    }

    fun next(data: WorldData): List<MissionDef> = if (!Missions.boardOpen(data)) emptyList() else tales.mapNotNull { tale ->
        val step = (1..STEPS).firstOrNull { id(tale.layer, it) !in data.missionsDone } ?: return@mapNotNull null
        if (data.missions.any { it.id == id(tale.layer, step) }) return@mapNotNull null
        mission(id(tale.layer, step))?.takeIf { data.rank >= it.needs && Missions.dungeonOpen(data, it) }
    }
}
