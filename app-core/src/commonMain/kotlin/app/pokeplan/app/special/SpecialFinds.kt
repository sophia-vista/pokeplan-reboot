package app.pokeplan.app.special

import app.pokeplan.app.AppData
import app.pokeplan.app.uses
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.reward.Feature
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.core.special.SpecialMeetings
import app.pokeplan.core.special.SpecialWay
import app.pokeplan.core.special.SpecialWays
import kotlin.random.Random

object SpecialFinds {
    const val ROAM = "roam"
    const val WORMHOLE = "wormhole"
    const val PAST = "past"
    const val FUTURE = "future"
    const val GIFT = "gift"

    fun seal(module: LifeModule): String = "seal:${module.id}"

    fun key(module: LifeModule): String = "key:${module.id}"

    fun milestone(module: LifeModule): String = "mile:${module.id}"

    fun unlocked(d: AppData): Boolean = TrainerRank.isVisible(Feature.LEGENDARY_QUESTS, d.player.trainerPoints)

    fun modules(d: AppData): List<LifeModule> = LifeModule.entries.filter { d.uses(it.name) && it.id !in d.settings.rewardsOff }

    fun add(d: AppData, way: SpecialWay, speciesIds: List<Int>, module: String = ""): AppData {
        val serial = d.special.serial + 1
        val meeting = SpecialMeeting("special-$serial", way, speciesIds, module)
        return d.copy(special = d.special.copy(serial = serial, waiting = d.special.waiting + meeting))
    }

    fun caughtShare(d: AppData, module: LifeModule): Int {
        val all = Dex.regionDex(module.region).filter { !it.isSpecial }
        return if (all.isEmpty()) 0 else all.count { it.id in d.player.caught } * 100 / all.size
    }

    fun found(d: AppData, module: LifeModule, count: Int, rng: Random): AppData {
        if (count <= 0 || !unlocked(d) || module.id in d.settings.rewardsOff) return d
        var next = d
        repeat(count) { next = one(next, module, rng) }
        return sets(next)
    }

    private fun one(d: AppData, module: LifeModule, rng: Random): AppData {
        var next = roam(d, module, rng)
        next = seals(next, module)
        next = keyItems(next, module, rng)
        next = counted(next, WORMHOLE, SpecialWays.WORMHOLE_FINDS) { add(it, SpecialWay.WORMHOLE, SpecialWays.wormholes, module.id) }
        return milestones(next, module)
    }

    private fun counted(d: AppData, key: String, needed: Int, reached: (AppData) -> AppData): AppData {
        val now = (d.special.progress[key] ?: 0) + 1
        val full = now >= needed
        val progress = if (full) d.special.progress - key else d.special.progress + (key to now)
        val next = d.copy(special = d.special.copy(progress = progress))
        return if (full) reached(next) else next
    }

    private fun nextRoamer(d: AppData, rng: Random): Int {
        val waiting = d.special.waiting.filter { it.way == SpecialWay.ROAMER }.flatMap { it.speciesIds }.toSet()
        val open = SpecialWays.roamers.filter { it !in waiting && it != d.special.roamer }
        return SpecialMeetings.offer(d.player.pokemon, open, 1, rng).firstOrNull() ?: 0
    }

    private fun nextModule(d: AppData, rng: Random): String {
        val open = modules(d).map { it.id }
        return (open - d.special.roamerModule).ifEmpty { open }.let { if (it.isEmpty()) "" else it.random(rng) }
    }

    fun settledRoamer(d: AppData, rng: Random): AppData {
        var s = d.special
        if (s.roamer == 0) s = s.copy(roamer = nextRoamer(d, rng), sightings = 0, progress = s.progress - ROAM)
        if (modules(d).none { it.id == s.roamerModule }) s = s.copy(roamerModule = nextModule(d, rng))
        return if (s == d.special) d else d.copy(special = s)
    }

    private fun roam(d: AppData, module: LifeModule, rng: Random): AppData {
        val ready = settledRoamer(d, rng)
        if (ready.special.roamer == 0 || ready.special.roamerModule != module.id) return ready
        return counted(ready, ROAM, SpecialWays.ROAM_FINDS) { seen ->
            val sightings = seen.special.sightings + 1
            var next = seen.copy(special = seen.special.copy(sightings = sightings, roamerModule = nextModule(seen, rng)))
            if (sightings >= SpecialWays.ROAM_SIGHTINGS) {
                next = add(next, SpecialWay.ROAMER, listOf(next.special.roamer), module.id)
                next = next.copy(special = next.special.copy(roamer = nextRoamer(next, rng), sightings = 0))
            }
            next
        }
    }

    fun sealsOpened(d: AppData): Int {
        val share = SpecialWays.sealShare(modules(d).size)
        val finds = modules(d).sumOf { minOf(share, d.special.progress[seal(it)] ?: 0) }
        return (finds / SpecialWays.SEAL_FINDS).coerceAtMost(SpecialWays.SEALS)
    }

    private fun seals(d: AppData, module: LifeModule): AppData {
        val key = seal(module)
        val share = SpecialWays.sealShare(modules(d).size)
        val progress = d.special.progress + (key to minOf(share, (d.special.progress[key] ?: 0) + 1))
        val next = d.copy(special = d.special.copy(progress = progress))
        if (sealsOpened(next) < SpecialWays.SEALS) return next
        val cleared = next.copy(special = next.special.copy(progress = progress - LifeModule.entries.map { seal(it) }.toSet()))
        return add(cleared, SpecialWay.RUINS, SpecialWays.ruin(d.special.ruin).speciesIds)
    }

    private fun keyItems(d: AppData, module: LifeModule, rng: Random): AppData {
        val open = SpecialWays.keyItems.filter { it.module == module && it.speciesId !in d.special.keys }.map { it.speciesId }
        if (open.isEmpty()) return d
        return counted(d, key(module), SpecialWays.KEY_ITEM_FINDS) {
            it.copy(special = it.special.copy(keys = it.special.keys + SpecialMeetings.offer(it.player.pokemon, open, 1, rng)))
        }
    }

    private fun milestones(d: AppData, module: LifeModule): AppData {
        val species = SpecialWays.milestones[module] ?: return d
        if (module.id in d.special.milestones) {
            return counted(d, milestone(module), SpecialWays.MILESTONE_FINDS) { add(it, SpecialWay.MILESTONE, listOf(species), module.id) }
        }
        if (caughtShare(d, module) < SpecialWays.MILESTONE_PERCENT) return d
        return add(d.copy(special = d.special.copy(milestones = d.special.milestones + module.id)), SpecialWay.MILESTONE, listOf(species), module.id)
    }

    fun sets(d: AppData): AppData {
        if (!unlocked(d)) return d
        var next = d
        for (set in SpecialWays.sets) {
            if (next.special.waiting.any { it.way == SpecialWay.SET && set.speciesId in it.speciesIds }) continue
            val together = set.members.minOf { next.player.met[it] ?: 0 }
            if (together > (next.player.met[set.speciesId] ?: 0)) next = add(next, SpecialWay.SET, listOf(set.speciesId))
        }
        return next
    }

    fun points(d: AppData, key: String, count: Int, rng: Random): AppData {
        if (count <= 0 || !unlocked(d)) return d
        val needed = when (key) {
            PAST -> SpecialWays.PAST_POINTS
            FUTURE -> SpecialWays.FUTURE_POINTS
            else -> SpecialWays.GIFT_EVERY
        }
        var next = d
        repeat(count) {
            next = counted(next, key, needed) { full ->
                when (key) {
                    PAST -> add(full, SpecialWay.PAST, SpecialMeetings.offer(full.player.pokemon, SpecialWays.past, SpecialWays.CHOICES, rng))
                    FUTURE -> add(full, SpecialWay.FUTURE, SpecialMeetings.offer(full.player.pokemon, SpecialWays.future, SpecialWays.CHOICES, rng))
                    else -> add(full, SpecialWay.GIFT, SpecialWays.gifts)
                }
            }
        }
        return next
    }
}
