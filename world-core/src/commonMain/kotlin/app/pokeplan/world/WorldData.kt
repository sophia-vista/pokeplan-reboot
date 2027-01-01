package app.pokeplan.world

import kotlin.random.Random
import app.pokeplan.core.pokemon.Shiny
import app.pokeplan.core.pokemon.LegendPower
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class JournalLine(val at: Long, val text: String, val kind: String = KIND_NOTE, val place: String = "") {
    companion object {
        const val KIND_NOTE = "note"
        const val KIND_FIND = "find"
        const val KIND_MILESTONE = "milestone"
        const val KIND_CLEAR = "clear"
        const val KIND_JOB = "job"
        const val KIND_EVENT = "event"
        const val KIND_GUARDIAN = "guardian"
        const val KIND_SETBACK = "setback"
        val KINDS = listOf(KIND_FIND, KIND_CLEAR, KIND_MILESTONE, KIND_EVENT, KIND_JOB, KIND_GUARDIAN, KIND_SETBACK)
    }
}

@Serializable
data class GameRound(val id: String, val at: Long)

@Serializable
data class TeamPreset(val name: String, val members: List<String>)

@Serializable
data class Expedition(val dungeonId: String, val startedAt: Long, val settledTo: Long, val floorsClimbed: Int = 0, val creditMillis: Long = 0, val job: Pursuit = Pursuit.EXPLORE, val rank: Int = 1, val mealFloors: Int = 0, val style: String = "", val mastery: Int = 1)

@Serializable
data class WorldTeam(
    val id: Int, val members: List<String> = emptyList(), val expedition: Expedition? = null,
    val name: String = "", val accent: Int = 0, val last: String = "", val style: String = "FARM",
) {
    val pursuit: Pursuit get() = Pursuit.ofTeam(id)

    val title: String get() = name.ifBlank { if (pursuit == Pursuit.EXPLORE) "Team $id" else "${pursuit.label} team ${id - pursuit.base}" }

    companion object {
        const val MAX_MEMBERS = 4
        const val NAME_MAX = 16
        const val ACCENTS = 6
    }
}

@Serializable
data class Find(val speciesId: Int, val dungeonId: String, val floor: Int, val at: Long, val formIdentifier: String? = null, val shinyChance: Double? = null) {
    val name: String get() = RegionalForms.displayName(speciesId, formIdentifier)
    val shiny: Boolean get() = Random(listOf(speciesId, dungeonId, floor, at, formIdentifier).hashCode()).nextDouble() < (shinyChance ?: Shiny.chance(SHINY_MINUTES))

    companion object {
        const val SHINY_MINUTES = 60
    }
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class WorldData(
    val teams: List<WorldTeam> = emptyList(),
    val deepest: Map<String, Int> = emptyMap(),
    val clears: Map<String, Int> = emptyMap(),
    val xp: Int = 0,
    @Transient val pokeEarned: Int = 0,
    @SerialName("poke") @EncodeDefault(EncodeDefault.Mode.NEVER) val legacyPoke: Int = 0,
    val finds: List<Find> = emptyList(),
    val items: Map<String, Int> = emptyMap(),
    val treasure: Map<Int, Int> = emptyMap(),
    val milestonesPaid: Set<String> = emptySet(),
    val discovered: Set<Int> = emptySet(),
    val storyChapter: Int = 0,
    val brewUntil: Long = 0,
    val guardianDone: Boolean = false,
    val guardianGranted: Boolean = false,
    val missionClaimedDay: Map<String, Long> = emptyMap(),
    val journal: List<JournalLine> = emptyList(),
    val skillXp: Map<String, Int> = emptyMap(),
    val facilities: Map<String, Int> = emptyMap(),
    val researchClaimed: Set<Int> = emptySet(),
    val missions: List<MissionProgress> = emptyList(),
    val missionsDone: Set<String> = emptySet(),
    val lastSeenAt: Long = 0,
    val rewoundFrom: Long = 0,
    val gameRounds: List<GameRound> = emptyList(),
    val gatherXp: Int = 0,
    val battleXp: Int = 0,
    val ladderWins: Map<String, Int> = emptyMap(),
    val ladderBest: Map<String, Int> = emptyMap(),
    val layersDone: Set<String> = emptySet(),
    val legends: Set<String> = emptySet(),
    val evolutionTrials: Set<String> = emptySet(),
    val presets: List<TeamPreset> = emptyList(),
    val seenRank: Int = -1,
    val seenChapters: Map<String, Int> = emptyMap(),
    val choices: List<PendingChoice> = emptyList(),
    val legendsSeen: Set<String>? = null,
    val scenesDone: Set<String> = emptySet(),
    val episodesDone: Set<String> = emptySet(),
    val storyFlags: Set<String> = emptySet(),
    val storyResume: Map<String, Int> = emptyMap(),
    val gameBest: Map<String, Int> = emptyMap(),
    val meals: Set<Int> = emptySet(),
    val bigMeals: Set<Int> = emptySet(),
    val photos: Set<Int> = emptySet(),
    val transforms: Map<String, String> = emptyMap(),
    val raid: RaidRun? = null,
    val lair: RaidRun? = null,
    val lairAt: Long = 0,
    val invitationAt: Long = 0,
    val legendClears: Map<String, Int> = emptyMap(),
    val raidsWon: Set<String> = emptySet(),
    val ribbons: Map<String, Int> = emptyMap(),
    val medal: Int = 0,
    val jobsDone: Int = 0,
    val gatherHauls: Map<String, Int> = emptyMap(),
    val honours: Map<String, Honours> = emptyMap(),
    val courseMedals: Map<String, Int> = emptyMap(),
    val offers: List<String> = emptyList(),
    val offerDay: Long = 0,
    val offerSerial: Int = 0,
    val redrawDay: Long = 0,
    val raidWins: Map<String, Int> = emptyMap(),
    val growth: Map<String, Growing> = emptyMap(),
    val rescue: RescueState = RescueState(),
    val dive: DiveState? = null,
    val diveProgress: DiveProgress = DiveProgress(),
    val dig: DigState? = null,
    val digProgress: DigProgress = DigProgress(),
    val contest: ContestShow? = null,
    val contestSets: Map<String, List<String>> = emptyMap(),
    val contestLast: Map<String, String> = emptyMap(),
    val condition: Map<String, Int> = emptyMap(),
    val winners: List<ContestWin> = emptyList(),
    val festivalWins: Int = 0,
    val safari: SafariPark = SafariPark(),
    val safariDay: SafariDay? = null,
    val avenue: AvenueState = AvenueState(),
    val avenueDay: AvenueDay? = null,
    val athlon: AthlonRun? = null,
    val athlonProgress: AthlonProgress = AthlonProgress(),
    val maison: MaisonState = MaisonState(),
    val pelago: PelagoState = PelagoState(),
    val ace: AceState = AceState(),
    val village: VillageState = VillageState(),
    val stadium: StadiumState = StadiumState(),
    val battlePoints: Long = 0,
    val prizes: Map<ShopPrize, Int> = emptyMap(),
    val lookouts: Map<String, Int> = emptyMap(),
    val regions: List<String>? = null,
    val safariFamilies: Map<Int, SafariFamily>? = null,
    val safariLive: SafariLive? = null,
    val safariSpareFamilies: Map<SafariResident, SafariFamily> = emptyMap(),
) {
    val rank: ExplorerRank get() = ExplorerRank.at(xp)

    fun opens(dungeon: DungeonDef): Boolean =
        rank >= dungeon.needs && Story.opened(this, dungeon.layer) >= dungeon.chapter && (!dungeon.postStory || layerDone(dungeon.layer))

    fun here(dungeon: DungeonDef): DungeonDef = dungeon.copy(grade = WorldRegions.grade(this, dungeon.layer))

    fun layerDone(layer: WorldLayer): Boolean = if (layer == WorldLayer.EXPLORERS) guardianDone else layer.id in layersDone

    fun hasLegend(id: String): Boolean = id in legends

    private fun given(layer: WorldLayer): List<LegendQuest> = Legends.of(layer).filter { it.id in legends }

    fun legendFaster(dungeon: DungeonDef, roster: List<OwnedPokemon> = emptyList()): Int =
        given(dungeon.layer).filter { q -> q.types.any { it in dungeon.favored } }.sumOf { LegendPower.scaled(Legends.FASTER_PERCENT, it.levelIn(roster)) }

    fun legendFindPercent(dungeon: DungeonDef, roster: List<OwnedPokemon> = emptyList()): Int =
        given(dungeon.layer).sumOf { LegendPower.scaled(it.findPercent, it.levelIn(roster)) }

    fun legendTreasurePercent(dungeon: DungeonDef, roster: List<OwnedPokemon> = emptyList()): Int =
        given(dungeon.layer).sumOf { LegendPower.scaled(it.treasurePercent, it.levelIn(roster)) }

    companion object { const val JOURNAL_SIZE = 40; const val MAX_PRESETS = 12; const val RAID_KEY = "raid"; fun teamKey(id: Int): String = "team:$id" }

    fun pickFor(trip: Expedition): String? = teams.firstOrNull { it.expedition == trip }?.let { transforms[teamKey(it.id)] }

    fun pickTransformation(slot: String, key: String): WorldData = copy(transforms = transforms + (slot to key))

    fun renameTeam(id: Int, name: String): WorldData? {
        if (id !in slotIds(Pursuit.ofTeam(id))) return null
        val clean = name.trim().replace(Regex("\\s+"), " ").take(WorldTeam.NAME_MAX)
        return replace((team(id) ?: WorldTeam(id)).copy(name = clean))
    }

    fun recolourTeam(id: Int, accent: Int): WorldData? {
        if (id !in slotIds(Pursuit.ofTeam(id)) || accent !in 0 until WorldTeam.ACCENTS) return null
        return replace((team(id) ?: WorldTeam(id)).copy(accent = accent))
    }

    fun savePreset(name: String, members: List<String>): WorldData? {
        val clean = name.trim().replace(Regex("\\s+"), " ").take(WorldTeam.NAME_MAX)
        if (clean.isEmpty() || members.isEmpty()) return null
        return copy(presets = (presets.filter { it.name != clean } + TeamPreset(clean, members.distinct().take(WorldTeam.MAX_MEMBERS))).takeLast(MAX_PRESETS))
    }

    fun pickTitle(id: String, title: String): WorldData? {
        val own = honours[id] ?: return null
        if (title.isNotEmpty() && title !in own.titles()) return null
        return copy(honours = honours + (id to own.copy(title = title)))
    }

    fun boost(members: List<OwnedPokemon>): Double = Honours.boost(honours, members.map { it.id }) +
        if (members.isEmpty()) 0.0 else members.sumOf { Growth.percent(growth[it.id], it) } / 100.0 / members.size

    fun power(members: List<OwnedPokemon>, dungeon: DungeonDef): Double = WorldSim.power(members, dungeon) * boost(members)

    fun nowReady(roster: List<OwnedPokemon>, before: OwnedPokemon, after: OwnedPokemon): List<Pair<WorldTeam, DungeonDef>> =
        teams.filter { after.id in it.members }.flatMap { team ->
            val members = team.members.mapNotNull { id -> roster.firstOrNull { it.id == id } }
            val old = members.map { if (it.id == before.id) before else it }
            val new = members.map { if (it.id == after.id) after else it }
            Dungeons.all.map(::here).filter { it.id in deepest && Outcomes.clearsUpTo(power(old, it), it) < it.floors && Outcomes.clearsUpTo(power(new, it), it) >= it.floors }
                .map { team to it }
        }

    fun honour(ids: List<String>, change: (Honours) -> Honours): WorldData = copy(honours = honours + ids.associateWith { change(honours[it] ?: Honours()) })

    fun resolveChoice(id: String, option: Int, now: Long): WorldData? = choices.firstOrNull { it.id == id }?.let { Choices.answer(this, it, option, now) }

    fun deletePreset(name: String): WorldData = copy(presets = presets.filter { it.name != name })

    fun applyPreset(id: Int, name: String, owned: Set<String>): WorldData? {
        val preset = presets.firstOrNull { it.name == name } ?: return null
        val others = teams.filter { it.id != id }.flatMap { it.members }.toSet()
        val usable = preset.members.filter { it in owned && it !in others }
        return if (usable.isEmpty()) null else assign(id, usable)
    }

    val teamSlots: Int get() = rank.teamSlots

    fun team(id: Int): WorldTeam? = teams.firstOrNull { it.id == id }

    fun slotIds(pursuit: Pursuit): List<Int> = when (pursuit) {
        Pursuit.EXPLORE -> (1..teamSlots).toList()
        Pursuit.GATHER -> (1..Pursuits.teamSlots(gatherXp)).map { pursuit.base + it }
        Pursuit.BATTLE -> (1..Pursuits.teamSlots(battleXp)).map { pursuit.base + it }
    }

    fun slots(pursuit: Pursuit = Pursuit.EXPLORE): List<WorldTeam> = slotIds(pursuit).map { id -> team(id) ?: WorldTeam(id) }

    val assigned: Set<String> get() = teams.flatMap { it.members }.toSet()

    fun benched(ids: Set<String>): WorldData =
        if (teams.none { it.expedition == null && !raiding(it.id) && it.members.any { m -> m in ids } }) this
        else copy(teams = teams.map { if (it.expedition == null && !raiding(it.id)) it.copy(members = it.members - ids) else it })

    private fun replace(team: WorldTeam) = copy(teams = (teams.filter { it.id != team.id } + team).sortedBy { it.id })

    fun assign(id: Int, members: List<String>): WorldData? {
        if (id !in slotIds(Pursuit.ofTeam(id)) || members.size > WorldTeam.MAX_MEMBERS || members.distinct().size != members.size) return null
        val current = team(id) ?: WorldTeam(id)
        if (current.expedition != null) return null
        val others = teams.filter { it.id != id }.flatMap { it.members }.toSet()
        if (members.any { it in others }) return null
        return replace(current.copy(members = members))
    }

    fun raiding(id: Int): Boolean = raid?.teams?.contains(id) == true || lair?.teams?.contains(id) == true

    private fun served(id: Int, trip: Expedition): Expedition = if (id in meals) trip.copy(mealFloors = if (id in bigMeals) Cooking.BIG_MEAL_FLOORS else Cooking.MEAL_FLOORS) else trip

    fun start(id: Int, dungeonId: String, now: Long): WorldData? {
        val team = team(id)?.takeUnless { raiding(id) } ?: return null
        val dungeon = Dungeons.byId(dungeonId) ?: return null
        if (team.pursuit != Pursuit.EXPLORE || team.members.isEmpty() || team.expedition != null || !opens(dungeon)) return null
        return replace(team.copy(last = dungeonId, expedition = served(id, Expedition(dungeonId, now, now)))).copy(meals = meals - id, bigMeals = bigMeals - id)
    }

    fun mastery(style: GatherStyle): Int = Gathering.mastery(gatherHauls[style.name] ?: 0)

    fun startGather(id: Int, siteId: String, now: Long, style: GatherStyle? = null): WorldData? {
        val team = team(id)?.takeUnless { raiding(id) } ?: return null
        if (team.pursuit != Pursuit.GATHER || team.members.isEmpty() || team.expedition != null || !Pursuits.gatherOpen(this) || Gathering.sites(this).none { it.id == siteId }) return null
        val chosen = style ?: GatherStyle.of(team.style)
        return replace(team.copy(last = siteId, style = chosen.name, expedition = served(id, Expedition(siteId, now, now, job = Pursuit.GATHER, rank = PursuitRank.level(gatherXp), style = chosen.name, mastery = mastery(chosen))))).copy(meals = meals - id, bigMeals = bigMeals - id)
    }

    fun startBattle(id: Int, ladderId: String, now: Long): WorldData? {
        val team = team(id)?.takeUnless { raiding(id) } ?: return null
        val ladder = Ladders.byId(ladderId) ?: return null
        if (team.pursuit != Pursuit.BATTLE || team.members.isEmpty() || team.expedition != null || !Pursuits.battleOpen(this) || Battling.lockReason(this, ladder) != null) return null
        return replace(team.copy(last = ladderId, expedition = served(id, Expedition(ladderId, now, now, job = Pursuit.BATTLE)))).copy(meals = meals - id, bigMeals = bigMeals - id)
    }

    fun startPursuit(id: Int, placeId: String, now: Long, style: GatherStyle? = null): WorldData? = when (Pursuit.ofTeam(id)) {
        Pursuit.EXPLORE -> start(id, placeId, now)
        Pursuit.GATHER -> startGather(id, placeId, now, style)
        Pursuit.BATTLE -> startBattle(id, placeId, now)
    }

    fun bestPlace(pursuit: Pursuit, members: List<OwnedPokemon>, pick: String? = null): String? = when (pursuit) {
        Pursuit.EXPLORE -> {
            val open = Dungeons.all.filter(::opens).map(::here)
            val power = power(members, open.firstOrNull() ?: Dungeons.all.first())
            open.filter { Outcomes.of(power, it, it.floors) == Outcomes.Outcome.CLEARED }.maxByOrNull { FloorPay.pokePerHour(it) * 100 + it.floors }?.id ?: open.firstOrNull()?.id
        }
        Pursuit.GATHER -> Gathering.sites(this).maxByOrNull { it.needs.ordinal * 100 + it.floors }?.id
        Pursuit.BATTLE -> {
            val open = (Ladders.all + Tower.ladder).filter { Battling.lockReason(this, it) == null }
            open.filter { l -> Battling.next(this, l)?.let { Battling.win(Pursuits.power(members, it.favoured, pick) * boost(members), it) } == true }
                .maxByOrNull { Battling.next(this, it)?.strength ?: 0.0 }?.id ?: open.firstOrNull()?.id
        }
    }

    fun recall(id: Int): WorldData? {
        val team = team(id) ?: return null
        if (team.expedition == null) return null
        return replace(team.copy(expedition = null))
    }

    fun withoutFind(index: Int): WorldData = copy(finds = finds.filterIndexed { i, _ -> i != index })

    fun acceptMission(id: String, utcOffsetMillis: Long = 0): WorldData? {
        if (missions.size >= Missions.MAX_ACTIVE || missions.any { it.id == id }) return null
        val known = id in offers || Chains.next(this).any { it.id == id } || Missions.available(this, utcOffsetMillis = utcOffsetMillis).any { it.id == id }
        if (!known) return null
        return copy(missions = missions + MissionProgress(id), offers = offers - id)
    }

    fun dismissOffer(id: String): WorldData = copy(offers = offers - id)

    fun abandonMission(id: String): WorldData? {
        val p = missions.firstOrNull { it.id == id } ?: return null
        if (p.done) return null
        return copy(missions = missions - p)
    }

    fun claimMission(id: String, utcOffsetMillis: Long = 0): WorldData? {
        val p = missions.firstOrNull { it.id == id && it.done } ?: return null
        val m = Missions.byId(id) ?: return copy(missions = missions - p)
        val bag = m.itemId?.let { items + (it to (items[it] ?: 0) + m.itemCount) } ?: items
        val poke = if (p.bonus) m.poke + m.poke / 2 else m.poke
        val newcomer = m.pokemon?.let { Find(it, m.dungeonId ?: "tiny-woods", m.floor.coerceAtLeast(1), lastSeenAt) }
        return copy(
            treasure = if (m.box > 0) treasure + (m.box to (treasure[m.box] ?: 0) + 1) else treasure,
            finds = finds + listOfNotNull(newcomer), discovered = discovered + listOfNotNull(m.pokemon),
            missions = missions - p, pokeEarned = pokeEarned + poke, xp = xp + m.xp, items = bag, photos = photos + listOfNotNull(m.subject),
            missionsDone = if (m.once) missionsDone + m.id else missionsDone,
            jobsDone = maxOf(jobsDone, missionsDone.size) + 1,
            missionClaimedDay = if (m.period > 0) missionClaimedDay + (m.id to Missions.day(lastSeenAt, utcOffsetMillis)) else missionClaimedDay,
        )
    }

    fun skillLevel(skill: WorldSkill): Int = WorldSkill.levelAt(skillXp[skill.name] ?: 0)

    fun facilityLevel(facility: Facility): Int = facilities[facility.name] ?: 0

    internal fun withSkillXp(skill: WorldSkill, amount: Int) = copy(skillXp = skillXp + (skill.name to (skillXp[skill.name] ?: 0) + amount))

    fun upgradeCost(facility: Facility): Int = facility.cost(facilityLevel(facility))

    fun upgrade(facility: Facility, balance: Int): WorldData? {
        val level = facilityLevel(facility)
        if (level >= Facility.MAX_LEVEL || balance < facility.cost(level)) return null
        return copy(facilities = facilities + (facility.name to level + 1))
    }

    fun researchReady(): List<ResearchStep> = Research.steps.filter { discovered.size >= it.species && it.species !in researchClaimed }

    fun claimResearch(species: Int): WorldData? {
        val step = researchReady().firstOrNull { it.species == species } ?: return null
        val bag = step.itemId?.let { items + (it to (items[it] ?: 0) + step.count) } ?: items
        return copy(pokeEarned = pokeEarned + step.poke, items = bag, researchClaimed = researchClaimed + species)
    }


    fun brew(now: Long): WorldData? = if (now < brewUntil) null else copy(brewUntil = now + Cafe.HOURS * 3_600_000L)

    fun train(skill: WorldSkill, balance: Int): WorldData? {
        if (balance < Dojo.COST || skillLevel(skill) >= WorldSkill.MAX_LEVEL) return null
        return withSkillXp(skill, Dojo.SKILL_XP)
    }

    fun pruned(roster: Set<String>): WorldData {
        if (teams.all { t -> t.members.all { it in roster } }) return this
        return copy(teams = teams.map { t ->
            val left = t.members.filter { it in roster }
            t.copy(members = left, expedition = if (left.isEmpty()) null else t.expedition)
        })
    }

    internal fun withTeam(team: WorldTeam) = replace(team)

    fun withCredit(teamId: Int, millis: Long, roundId: String, at: Long): WorldData? {
        if (gameRounds.any { it.id == roundId }) return null
        val team = team(teamId) ?: return null
        val trip = team.expedition ?: return null
        return replace(team.copy(expedition = trip.copy(creditMillis = trip.creditMillis + millis)))
            .copy(gameRounds = (gameRounds + GameRound(roundId, at)).takeLast(GameCorner.KEPT_ROUNDS))
    }
}
