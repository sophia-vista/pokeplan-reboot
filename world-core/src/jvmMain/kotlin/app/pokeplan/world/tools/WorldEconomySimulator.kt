package app.pokeplan.world.tools

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.Items
import app.pokeplan.world.Cafe
import app.pokeplan.world.Battling
import app.pokeplan.world.Dungeons
import app.pokeplan.world.Gathering
import app.pokeplan.world.Ladders
import app.pokeplan.world.PursuitRank
import app.pokeplan.world.Pursuits
import app.pokeplan.world.Facility
import app.pokeplan.world.Dojo
import app.pokeplan.world.MissionKind
import app.pokeplan.world.Missions
import app.pokeplan.world.SwapShop
import app.pokeplan.world.Story
import app.pokeplan.world.WorldSkill
import app.pokeplan.world.ExplorerRank
import app.pokeplan.world.Outcomes
import app.pokeplan.world.WorldData
import app.pokeplan.world.WorldEvent
import app.pokeplan.world.WorldSim
import app.pokeplan.world.AceState
import app.pokeplan.world.AceTournament
import app.pokeplan.world.BattleShop
import app.pokeplan.world.KecleonShop
import app.pokeplan.world.Maison
import app.pokeplan.world.Stadium
import app.pokeplan.world.StadiumSkill
import app.pokeplan.world.StadiumState
import app.pokeplan.world.StadiumTactic
import app.pokeplan.world.StadiumTrainee
import app.pokeplan.world.Tower
import java.io.File
import kotlin.random.Random

private const val HOUR = 3_600_000L
private const val DAY = 24 * HOUR

private fun mon(id: String, species: Int, level: Int): OwnedPokemon =
    Hatching.create(id, HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(1)).copy(level = level)

private fun team(size: Int, level: Int, prefix: String = "t") = List(size) { mon("$prefix$it", if (it % 2 == 0) 25 else 74, level) }

private data class Totals(var floors: Int = 0, var setbacks: Int = 0, var retreats: Int = 0, var xp: Int = 0, var poke: Int = 0, var berries: Int = 0, var treasure: Int = 0, var finds: Int = 0, var candies: Int = 0)

private fun hourly(dungeonId: String, size: Int, level: Int): Pair<Double, Totals> {
    val roster = team(size, level)
    var data = WorldData().copy(xp = 1_000_000, clears = Dungeons.all.associate { it.id to 1 }, guardianDone = true).assign(1, roster.map { it.id })!!.start(1, dungeonId, 0L)!!
    val t = Totals()
    for (h in 1..24 * 7) {
        val r = WorldSim.settle(data, roster, h * HOUR)
        data = r.data
        if (data.team(1)?.expedition == null) data = data.start(1, dungeonId, h * HOUR) ?: data
        r.events.forEach { e ->
            when (e) {
                is WorldEvent.FloorCleared -> t.floors++
                is WorldEvent.Setback -> t.setbacks++
                is WorldEvent.Retreat -> t.retreats++
                is WorldEvent.Poke -> t.poke += e.amount
                is WorldEvent.Item -> t.berries += e.count
                is WorldEvent.Treasure -> t.treasure++
                is WorldEvent.Found -> t.finds++
                else -> {}
            }
        }
    }
    t.xp = data.xp - 1_000_000
    t.candies = data.items.filterKeys { it.contains("rare") }.values.sum()
    return 168.0 to t
}

private fun gatherHourly(siteId: String, size: Int, level: Int, rank: Int): Triple<Double, Double, Double> {
    val roster = team(size, level, "g")
    val xp0 = PursuitRank.thresholds[rank - 1]
    var data = WorldData().copy(xp = 1_000_000, clears = Dungeons.all.associate { it.id to 1 }, guardianDone = true, gatherXp = xp0).assign(101, roster.map { it.id })!!.startGather(101, siteId, 0L)!!
    var items = 0
    var hauls = 0
    for (h in 1..24 * 7) {
        val r = WorldSim.settle(data, roster, h * HOUR)
        data = r.data
        r.perTeam.values.flatten().forEach { e -> if (e is WorldEvent.Hauled) { hauls++; items += e.items.size } }
    }
    return Triple(hauls / 168.0, items / 168.0, (data.gatherXp - xp0) / 168.0)
}

private data class LadderRun(val wins: Int, val teams: Int, val poke: Int, val xp: Int, val hours: Double)

private fun ladderRun(ladderId: String, size: Int, level: Int): LadderRun {
    val roster = team(size, level, "b")
    var data = WorldData().copy(gatherXp = PursuitRank.thresholds[4], battleXp = PursuitRank.thresholds[4]).assign(201, roster.map { it.id })!!.startBattle(201, ladderId, 0L)!!
    var h = 0
    while (data.team(201)?.expedition != null && h < 24 * 30) { h++; data = WorldSim.settle(data, roster, h * HOUR).data }
    val ladder = Ladders.byId(ladderId)!!
    return LadderRun(data.ladderWins[ladderId] ?: 0, ladder.teams.size, data.pokeEarned, data.battleXp - PursuitRank.thresholds[4], h.toDouble())
}

private fun career(opens: Int, size: Int, level: Int, days: Int): List<String> {
    val roster = team(size, level)
    var data = WorldData().assign(1, roster.map { it.id })!!
    val gap = DAY / opens
    var now = 0L
    var dungeon = "tiny-woods"
    val rankDay = mutableMapOf<ExplorerRank, Int>()
    data = data.start(1, dungeon, 0L)!!
    val unlocked = mutableMapOf<String, Int>()
    var poke = 0
    repeat(days) { d ->
        repeat(opens) {
            now += gap
            data = WorldSim.settle(data, roster, now).data
            poke += data.pokeEarned; data = data.copy(pokeEarned = 0)
            val best = Dungeons.home.filter { data.rank >= it.needs && Outcomes.retreatsAt(WorldSim.power(roster, it), it) == null }.lastOrNull()?.id ?: "tiny-woods"
            if (best != dungeon || data.team(1)?.expedition == null) {
                dungeon = best
                data = (data.recall(1) ?: data).start(1, dungeon, now) ?: data
            }
        }
        rankDay.putIfAbsent(data.rank, d + 1)
        Dungeons.home.forEach { if (data.clears[it.id] != null) unlocked.putIfAbsent(it.id, d + 1) }
    }
    val lines = mutableListOf<String>()
    lines += "| ${opens}/day | $size × Lv $level | ${days} d | ${data.xp} | ${data.rank.label} | $poke | ${data.finds.size} | ${data.items.filterKeys { it.contains("rare") }.values.sum()} | ${data.treasure.values.sum()} |"
    lines += "|  | first reached |  | ${rankDay.entries.joinToString(", ") { "${it.key.label} d${it.value}" }} |  |  |  |  |  |"
    return lines
}


private class Journey(val label: String) {
    val milestoneDays = linkedMapOf<String, Int>()
    var balance = 0
    var spentFacilities = 0
    var spentShop = 0
    var candiesBought = 0
    var jobsClaimed = 0
    val jobsByKind = linkedMapOf<MissionKind, Int>()
    var jobPoke = 0
    var jobXp = 0
    var jobCandies = 0
    var deliveries = 0
    var deliveriesMissed = 0
    var swaps = 0
    var dojoSessions = 0
    var spentDojo = 0
    var brews = 0
    var data = WorldData()
    fun mark(key: String, day: Int) { milestoneDays.putIfAbsent(key, day) }
}

private fun journey(opens: Int, size: Int, level: Int, days: Int, cafe: Boolean, dojo: Boolean = false): Journey {
    val roster = team(size, level)
    val j = Journey("${opens}/day, $size × Lv $level${if (cafe) ", Café" else ""}${if (dojo) ", Dojo" else ""}")
    var data = WorldData().assign(1, roster.map { it.id })!!
    val gap = DAY / opens
    fun bank() { j.balance += data.pokeEarned; data = data.copy(pokeEarned = 0) }
    var now = 0L
    var current: String? = null
    fun bestDungeon(): String? = Dungeons.home.reversed().firstOrNull { (data.recall(1) ?: data).start(1, it.id, now) != null && Outcomes.retreatsAt(WorldSim.power(roster, it), it) == null }?.id
    repeat(days) { d ->
        repeat(opens) {
            now += gap
            data = WorldSim.settle(data, roster, now).data; bank()
            for (m in data.missions.filter { it.done }) {
                val def = Missions.byId(m.id) ?: continue
                val give = def.give
                if (give != null) {
                    if ((data.items[give] ?: 0) < def.giveCount) {
                        val other = SwapShop.flavors.map { Items.berry(it) }.filter { it != give }.firstOrNull { (data.items[it] ?: 0) >= SwapShop.GIVE }
                        if (other != null) {
                            data = data.copy(items = data.items + (other to data.items.getValue(other) - SwapShop.GIVE) + (give to (data.items[give] ?: 0) + 1)); j.swaps++
                        }
                    }
                    if ((data.items[give] ?: 0) < def.giveCount) { j.deliveriesMissed++; continue }
                    data = data.copy(items = data.items + (give to data.items.getValue(give) - def.giveCount)); j.deliveries++
                }
                val before = Triple(j.balance, data.xp, data.items[Items.RARE_CANDY] ?: 0)
                data.claimMission(m.id)?.let {
                    data = it; bank(); j.jobsClaimed++; j.jobsByKind[def.kind] = (j.jobsByKind[def.kind] ?: 0) + 1
                    j.jobPoke += j.balance - before.first; j.jobXp += data.xp - before.second; j.jobCandies += (data.items[Items.RARE_CANDY] ?: 0) - before.third
                }
            }
            data.researchReady().forEach { r -> data.claimResearch(r.species)?.let { data = it; bank() } }
            fun startable(id: String?) = id == null || (data.recall(1) ?: data).start(1, id, now) != null
            Missions.available(data).filter { m ->
                val dungeon = m.dungeonId?.let { Dungeons.byId(it) }
                startable(m.dungeonId) && (dungeon == null || m.floor <= 0 || Outcomes.of(WorldSim.power(roster, dungeon), dungeon, m.floor) == Outcomes.Outcome.CLEARED) && m.kind != MissionKind.INVESTIGATION && m.kind != MissionKind.CHALLENGE && m.kind != MissionKind.STORY && (m.kind != MissionKind.ESCORT || roster.size >= m.count) && (m.kind != MissionKind.DEFEAT || (dungeon != null && WorldSim.power(roster, dungeon) >= m.count))
            }.forEach { m -> data.acceptMission(m.id)?.let { data = it } }
            while (true) {
                val f = Facility.entries.sortedBy { data.facilityLevel(it) }.firstOrNull { data.facilityLevel(it) < Facility.MAX_LEVEL && j.balance >= it.cost(data.facilityLevel(it)) } ?: break
                val cost = f.cost(data.facilityLevel(f))
                data = data.upgrade(f, j.balance)!!; j.balance -= cost; j.spentFacilities += cost
            }
            val facilitiesDone = Facility.entries.all { data.facilityLevel(it) >= Facility.MAX_LEVEL }
            while (dojo && facilitiesDone && j.balance >= Dojo.COST) {
                val skill = WorldSkill.entries.minByOrNull { data.skillLevel(it) }!!
                data = data.train(skill, j.balance) ?: break; j.balance -= Dojo.COST; j.dojoSessions++; j.spentDojo += Dojo.COST
            }
            if (facilitiesDone) { val each = app.pokeplan.core.pokemon.Shop.COINS_PER_RARE_CANDY; val n = j.balance / each; j.spentShop += n * each; j.balance -= n * each; j.candiesBought += n }
            if (cafe) {
                val berryId = data.items.keys.firstOrNull { it.startsWith("berry-") && (data.items[it] ?: 0) >= Cafe.BERRIES }
                if (berryId != null && data.brewUntil <= now) { data = (data.brew(now) ?: data).copy(items = data.items + (berryId to data.items.getValue(berryId) - Cafe.BERRIES)); j.brews++ }
            }
            val errand = data.missions.firstOrNull { !it.done }?.let { Missions.byId(it.id)?.dungeonId }
            val best = if (errand != null && startable(errand)) errand else bestDungeon()
            if (best != null && (best != current || data.team(1)?.expedition == null)) {
                current = best
                data = (data.recall(1) ?: data).start(1, best, now) ?: data
            }
        }
        val day = d + 1
        j.mark("Rank ${data.rank.label}", day)
        j.mark("Story chapter ${Story.opened(data)}", day)
        if (data.guardianDone) j.mark("Guardian faced", day)
        if (WorldSkill.entries.all { data.skillLevel(it) >= WorldSkill.MAX_LEVEL }) j.mark("All skills at the top", day)
        Dungeons.home.forEach { dg -> if ((data.clears[dg.id] ?: 0) > 0) j.mark("${dg.name} cleared", day) }
        Facility.entries.forEach { f -> if (data.facilityLevel(f) >= Facility.MAX_LEVEL) j.mark("${f.label} maxed", day) }
    }
    j.data = data
    return j
}

private fun battlePace(out: StringBuilder) {
    val fixed = (KecleonShop.fixed + KecleonShop.formItems + KecleonShop.megaStones + KecleonShop.supplies).map { it.itemId }.toSet()
    val battle = BattleShop.stock.map { it.itemId }.toSet()
    out.appendLine("\n## Targeted stock")
    out.appendLine("${fixed.size} permanent Poké offers including ${Items.megaStones.size} Mega Stones, ${battle.size} BP offers, ${(fixed + battle).size} distinct items. Additional Bands require Dusty Bowl floor 9.")
    out.appendLine("\n## Shared BP (previously zero in every mode)")
    val rng = kotlin.random.Random(70)
    var matches = 0
    var points = 0
    var titles = 0
    repeat(1000) { seed ->
        var state = AceTournament.draw(AceState(), seed + 1L)
        while (state.running) {
            val started = AceTournament.start(state, emptyList())
            state = AceTournament.settle(started, rng.nextInt(100) < 75)
            points += BattleShop.ace(started, state)
            matches++
        }
        titles += state.titles
    }
    out.appendLine("Ace, assumed 75% win chance: $matches matches, $titles titles, $points BP (assume 3 minutes per match).")
    var badges = 0
    var champions = 0
    var turns = 0
    var battles = 0
    points = 0
    for (seed in 1L..60L) {
        var state = Stadium.start(StadiumState(), seed, StadiumTrainee.entries[(seed % 4).toInt()],
            Stadium.unlocked(StadiumState()).take(Stadium.SUPPORTERS), emptyList())
        while (true) {
            val career = checkNotNull(state.career)
            if (career.over) {
                badges += career.badges
                champions += state.champions
                turns += career.turn
                break
            }
            state = when {
                career.event != null -> Stadium.choose(state, false)
                career.battle != null -> {
                    battles++
                    var current = state
                    while (true) {
                        if (current.career!!.battle!!.shown == 2) current = Stadium.dynamax(current)
                        val step = Stadium.step(current)
                        if (step == current) break
                        current = step
                    }
                    Stadium.finish(current).also { points += BattleShop.stadium(current, it) }
                }
                Stadium.goalDue(career) -> Stadium.enter(state, false, StadiumTactic.STEADY)
                career.stamina < Stadium.SAFE_STAMINA -> Stadium.rest(state)
                career.mood < Stadium.MOOD_START -> Stadium.outing(state)
                else -> {
                    val lowest = StadiumSkill.entries.minOf { career.stat(it) }
                    Stadium.train(state, StadiumSkill.entries.maxBy { Stadium.gain(career, it) * if (career.stat(it) < lowest + 20) 14 else 10 })
                }
            }
        }
    }
    out.appendLine("Stadium, 60 trained seasons: $turns turns, $battles battles, $badges badges, $champions titles, $points BP (assume 10 s/turn and 45 s/battle).")
    for (id in listOf(Ladders.kanto.id, Tower.ID)) {
        val roster = team(4, 50)
        val start = WorldData(gatherXp = PursuitRank.thresholds[4], battleXp = PursuitRank.thresholds[4])
            .assign(201, roster.map { it.id })!!.startBattle(201, id, 0L)!!
        val result = WorldSim.settle(start, roster, 8 * HOUR).data
        out.appendLine("$id, four level 50 members, 8 hours: ${result.battlePoints} BP, ${result.pokeEarned} Poké.")
    }
    val away = (1L..60L).map { Maison.settle(Maison.start(it, HOUR), 9 * HOUR, away = true) }
    out.appendLine("Maison, 60 fresh rental teams over 8 hours each: ${away.sumOf { it.fought }} battles, ${away.sumOf { it.defencesWon } * BattleShop.MAISON_WIN} shared BP, ${away.sumOf { it.away?.bp ?: 0 }} local BP.")
}

fun main(args: Array<String>) {
    val out = StringBuilder("# World economy report\n\nGenerated by `./gradlew :world-core:simulateWorldEconomy`. The app settles items into the shared Bag and Poké into the player balance.\n\n")
    out.append("## Yield per team-hour (a team that stays out, measured over 7 days; one that turns back is sent again at the next hour)\n\n")
    out.append("| Dungeon | Team | Floors/h | Cleared/day | Setbacks/day | Turn-backs/day | XP/h | Poké/h | Berries/h | Boxes/h | Finds/day |\n|---|---|---|---|---|---|---|---|---|---|---|\n")
    for (dg in Dungeons.all) for ((size, lv) in listOf(2 to 5, 2 to 20, 4 to 20, 4 to 50)) {
        val (hours, t) = hourly(dg.id, size, lv)
        fun h(v: Int) = "%.1f".format(v / hours)
        out.append("| ${dg.name} (${dg.floors} fl) | $size × Lv $lv | ${h(t.floors)} | ${"%.1f".format(t.floors / hours * 24 / dg.floors)} | ${"%.1f".format(t.setbacks / hours * 24)} | ${"%.1f".format(t.retreats / hours * 24)} | ${h(t.xp)} | ${h(t.poke)} | ${h(t.berries)} | ${"%.2f".format(t.treasure / hours)} | ${"%.2f".format(t.finds / hours * 24)} |\n")
    }
    out.append("\nThe Kanto layer's dungeons are in the same table, so their Poké, XP and finds per hour can be compared with the home layer's at the same rank gate (Viridian Forest and Mt. Moon with Tiny Woods and Thunderwave Cave; Cerulean Cave with the Temporal Tower). The careers and the year below follow the home layer only.\n")
    out.append("\n## Gathering per team-hour (7 days out; Gathering pays items and Gathering XP only; compare the Exploring table above)\n\n")
    out.append("| Site | Team | Rank | Hauls/h | Items/h | Gathering XP/h |\n|---|---|---|---|---|---|\n")
    for (site in listOf("tiny-woods", "mt-steel", "temple-of-sinnoh")) for ((size, lv) in listOf(2 to 5, 4 to 20, 4 to 50)) for (rank in listOf(1, 3, 5)) {
        val (hauls, items, xp) = gatherHourly(site, size, lv, rank)
        out.append("| ${Dungeons.byId(site)?.name} | $size × Lv $lv | $rank | ${"%.1f".format(hauls)} | ${"%.1f".format(items)} | ${"%.1f".format(xp)} |\n")
    }
    battlePace(out)
    out.append("\n## Battling: one team climbing each ladder from its first team (at most 30 days; a loss resets the tier)\n\n")
    out.append("| Ladder | Team | Teams beaten | Hours | Poké | Poké/h | Battle XP | XP/h |\n|---|---|---|---|---|---|---|---|\n")
    for (l in Ladders.all) for ((size, lv) in listOf(2 to 10, 4 to 30, 4 to 50, 4 to 80)) {
        val r = ladderRun(l.id, size, lv)
        out.append("| ${l.name} | $size × Lv $lv | ${r.wins} of ${r.teams} | ${"%.0f".format(r.hours)} | ${r.poke} | ${"%.0f".format(r.poke / r.hours.coerceAtLeast(1.0))} | ${r.xp} | ${"%.0f".format(r.xp / r.hours.coerceAtLeast(1.0))} |\n")
    }
    out.append("\n## One team over a career (best open dungeon; the 24 h away cap applies per open)\n\n")
    out.append("| Opens | Team | Span | XP | Rank | Poké | Finds waiting | Rare Candies | Boxes |\n|---|---|---|---|---|---|---|---|---|\n")
    for (opens in listOf(1, 2, 4)) for ((size, lv) in listOf(2 to 10, 4 to 30)) for (d in listOf(30, 120)) career(opens, size, lv, d).forEach { out.append(it).append('\n') }
    out.append("\n## A year of play (one team; missions, research, facilities, Café, Swap Shop, Dojo and shop played)\n\n")
    out.append("Rare Candies: **free** is milestones, jobs and research; **boxes** is the expected value of the treasure boxes opened (silver 0.15, gold 0.35 each); **bought** is the shop.\n\n")
    out.append("| Player | Rank | XP | Species found | Free candies | Box candies | Bought | Poké earned | Facilities | Shop | Jobs claimed | Skills (E/F/S) |\n|---|---|---|---|---|---|---|---|---|---|---|---|\n")
    val journeys = listOf(
        journey(1, 2, 10, 365, false), journey(2, 4, 30, 365, false), journey(2, 4, 30, 365, true), journey(4, 4, 30, 365, true), journey(2, 4, 30, 365, true, dojo = true),
    )
    for (j in journeys) {
        val d = j.data
        val free = d.items[Items.RARE_CANDY] ?: 0
        val boxes = (d.treasure[2] ?: 0) * 0.15 + (d.treasure[3] ?: 0) * 0.35
        val earned = j.balance + j.spentFacilities + j.spentShop + j.spentDojo
        out.append("| ${j.label} | ${d.rank.label} | ${d.xp} | ${d.discovered.size} | $free | ${"%.0f".format(boxes)} | ${j.candiesBought} | $earned | ${j.spentFacilities} | ${j.spentShop} | ${j.jobsClaimed} | ${WorldSkill.entries.joinToString("/") { d.skillLevel(it).toString() }} |\n")
    }
    out.append("\n### Jobs, the Swap Shop and the Dojo over that year\n\n")
    out.append("Jobs: ordinary jobs wait 7 days, daily ones 1. **Job Poké and XP** are what claiming paid; **Share** is the part of all the Poké (or Exploration XP) earned that came from jobs. Deliver jobs hand over berries from the Bag; **missed** is the ones that could not be handed over for lack of berries after a swap.\n\n")
    out.append("| Player | Jobs claimed | Explore | Find items | Rescue | Deliver | Escort | Defeat | Job Poké | Poké share | Job XP | XP share | Job candies | Delivered | Missed | Swaps | Dojo sessions | Dojo Poké |\n|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|\n")
    for (j in journeys) {
        val d = j.data
        val earned = j.balance + j.spentFacilities + j.spentShop + j.spentDojo
        fun n(k: MissionKind) = j.jobsByKind[k] ?: 0
        out.append("| ${j.label} | ${j.jobsClaimed} | ${n(MissionKind.EXPLORE)} | ${n(MissionKind.COLLECT)} | ${n(MissionKind.RESCUE)} | ${n(MissionKind.DELIVER)} | ${n(MissionKind.ESCORT)} | ${n(MissionKind.DEFEAT)} | ${j.jobPoke} | ${"%.0f".format(100.0 * j.jobPoke / earned.coerceAtLeast(1))}% | ${j.jobXp} | ${"%.0f".format(100.0 * j.jobXp / d.xp.coerceAtLeast(1))}% | ${j.jobCandies} | ${j.deliveries} | ${j.deliveriesMissed} | ${j.swaps} | ${j.dojoSessions} | ${j.spentDojo} |\n")
    }
    out.append("\n### When things happen (day number)\n\n")
    for (j in journeys) out.append("- **${j.label}:** ${j.milestoneDays.entries.joinToString(", ") { "${it.key} d${it.value}" }}\n")
    out.append("\nRank XP: ${ExplorerRank.entries.joinToString(", ") { "${it.label} ${it.points}" }}.\n")
    File(args[0]).writeText(out.toString())
    println(out)
}
