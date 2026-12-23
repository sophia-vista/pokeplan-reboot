package app.pokeplan.ui.world

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.app.world.worldAthlon
import app.pokeplan.app.world.worldBuy
import app.pokeplan.app.world.worldContest
import app.pokeplan.app.world.worldCook
import app.pokeplan.app.world.worldRaid
import app.pokeplan.app.world.worldRevive
import app.pokeplan.app.world.worldUpgrade
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.AthlonEvent
import app.pokeplan.world.BattleIdentity
import app.pokeplan.world.ContestKind
import app.pokeplan.world.ContestShow
import app.pokeplan.world.Contests
import app.pokeplan.world.Cooking
import app.pokeplan.world.Facility
import app.pokeplan.world.Fossils
import app.pokeplan.world.Pokeathlon
import app.pokeplan.world.Raids
import app.pokeplan.world.WorldLayer
import kotlinx.coroutines.delay

private const val CAMP_GUESTS = 3

private val accent get() = Module.WORLD.look.accent

@Composable
private fun Note(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)

@Composable
private fun Face(p: OwnedPokemon) = Portrait(p.form.id, p.isShiny, p.nickname, size = pagePortraitSize())

@Composable
private fun SpeciesFace(species: Int) = Portrait(Dex.defaultForm(species).id, false, Dex.species(species).name, size = pagePortraitSize())

@Composable
internal fun TransformRow(change: BattleIdentity.Transformation) =
    FactRow(change.title, change.detail, lead = { ItemIcon(change.member.heldItem.orEmpty(), size = Sizes.IconL, description = null) })

@Composable
internal fun PowerSection(model: AppModel, members: List<OwnedPokemon>, favoured: Set<PokemonType>) {
    val change = BattleIdentity.transformation(members, favoured)
    val bag = model.data.player.inventory
    val wantsOrb = bag[Items.TERA_ORB] == 0 && members.any { it.teraType != null } && members.none { it.heldItem == Items.TERA_ORB }
    if (change == null && !wantsOrb) return
    Column {
        Heading("Power")
        change?.let { TransformRow(it) }
        if (wantsOrb) FactRow(
            "Tera Orb", "Kecleon, 1,000 Poké. Must be held",
            lead = { ItemIcon(Items.TERA_ORB, size = Sizes.IconL, description = null) },
            action = if (model.data.player.coins >= 1_000) "Buy" else null,
            onClick = { if (model.store.worldBuy(Items.TERA_ORB)) model.effect(Sfx.CONFIRM) },
        )
        if (change?.change == BattleIdentity.Change.Z_MOVE) Note("Z-Crystals turn up in silver and gold treasure boxes. One transformation a fight: Mega, then Z-Move, then Terastal.")
    }
}

@Composable
private fun FacilityRow(model: AppModel, facility: Facility) {
    val world = model.data.world
    val level = world.facilityLevel(facility)
    val cost = facility.cost(level)
    FactRow(
        "${facility.label} level $level of ${Facility.MAX_LEVEL}", "${facility.blurb} ${facility.bonus}.",
        action = if (level < Facility.MAX_LEVEL && model.data.player.coins >= cost) "$cost Poké" else null,
        value = if (level < Facility.MAX_LEVEL && model.data.player.coins < cost) "Next $cost Poké" else "",
        onClick = { if (model.store.worldUpgrade(facility)) model.effect(Sfx.UNLOCK) },
    )
}

@Composable
internal fun WorldCampView(model: AppModel) {
    val data = model.data
    val residents = data.player.pokemon.filter { data.origins[it.id]?.how == app.pokeplan.app.Origin.How.WORLD }
    val around = residents.ifEmpty { data.world.teams.flatMap { it.members }.mapNotNull { id -> data.player.pokemon.firstOrNull { it.id == id } } }.ifEmpty { data.player.pokemon }.take(CAMP_GUESTS)
    CampYard(data.world.facilityLevel(Facility.CAMP), around.map { TileWalker(it.form.id, it.isShiny, it.nickname) }, animate = !data.settings.reduceMotion)
    val berries = data.player.inventory.counts.entries.filter { it.key.startsWith("berry-") }.sumOf { it.value }
    Column {
        Heading("Cook a meal")
        FactRow("Berry curry", "${Cooking.BERRIES} berries. ${Cooking.XP_BONUS_PERCENT}% more Pokémon XP on one team's next ${Cooking.MEAL_FLOORS} floors.", lead = { ItemIcon("curry-powder", size = Sizes.IconL, description = null) })
        Note("You have $berries ${if (berries == 1) "berry" else "berries"}.")
        data.world.teams.filter { it.members.isNotEmpty() }.forEach { team ->
            val waiting = team.id in data.world.meals
            val eating = team.expedition?.mealFloors ?: 0
            FactRow(
                team.title,
                if (waiting) "Curry waiting for its next trip" else if (eating > 0) "Curry for $eating more floors" else "No meal yet",
                action = if (!waiting && berries >= Cooking.BERRIES) "Cook" else null,
                value = if (waiting) "Ready" else "",
                onClick = { if (model.store.worldCook(team.id)) model.effect(Sfx.EATING) },
            )
        }
    }
    Column { FacilityRow(model, Facility.CAMP) }
}

@Composable
internal fun WorldLabView(model: AppModel) {
    val bag = model.data.player.inventory
    val held = Items.fossils.keys.filter { bag[it] > 0 }
    var revived by remember { mutableStateOf<OwnedPokemon?>(null) }
    Column {
        Heading("Fossils")
        revived?.let { FactRow("${it.nickname} woke up", "It is in your PC.", lead = { Face(it) }) }
        if (held.isEmpty()) Note("No fossil yet. Silver and gold treasure boxes can hold one.")
        held.forEach { fossil ->
            val species = Items.fossils.getValue(fossil)
            FactRow(
                Items.name(fossil), "${Dex.species(species).name}, you have ${bag[fossil]}",
                lead = { ItemIcon(fossil, size = Sizes.IconL, description = null) },
                action = if (model.data.player.coins >= Fossils.REVIVE_COST) "Revive" else null,
                onClick = { model.store.worldRevive(fossil)?.let { revived = it; model.effect(Sfx.UNLOCK) } },
            )
        }
        Note("Reviving costs ${Fossils.REVIVE_COST} Poké. No wait.")
    }
    Column {
        Heading("Lab")
        FacilityRow(model, Facility.LAB)
    }
}

@Composable
internal fun WorldRaidView(model: AppModel, layer: WorldLayer) {
    val data = model.data
    val world = data.world
    val den = Raids.of(layer)
    val boss = Dex.species(den.speciesId).name
    TileBox("mt-steel", listOf(TileWalker(Dex.defaultForm(den.speciesId).id, false, boss)), animate = !data.settings.reduceMotion, framed = false)
    val run = world.raid
    val teams = Raids.free(world)
    val members = teams.flatMap { it.members }.mapNotNull { id -> data.player.pokemon.firstOrNull { it.id == id } }
    val power = Raids.power(world, data.player.pokemon, den)
    Column {
        Heading(boss)
        Note("${layer.label} den. Always open. All your free teams fight together.")
        if (run == null) {
            FactRow("Your power", "${teams.size} ${if (teams.size == 1) "team" else "teams"}, ${members.size} Pokémon", value = "$power of ${den.strength}")
            PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { members.forEach { Face(it) } }
            BattleIdentity.transformation(members, den.favoured)?.let { TransformRow(it) }
        }
        if (layer.id !in world.raidsWon) FactRow("First win", "$boss joins as a Find, ${Raids.FIRST_POKE} Poké, a gold box")
        FactRow("Later wins", "${Raids.LATER_POKE} Poké, a silver box")
    }
    if (run != null) {
        val left = (run.startedAt + Raids.MILLIS - (model.worldNow.takeIf { it > 0 } ?: model.store.nowMillis)).coerceAtLeast(0)
        Note(if (run.layer == layer.id) "Fighting now, ${duration(left)} left." else "Your teams are at another den, ${duration(left)} left.")
    } else {
        PixelButton("Fight, 1 h", { if (model.store.worldRaid(layer)) model.effect(Sfx.CONFIRM) }, Modifier.fillMaxWidth(), accent, enabled = teams.isNotEmpty() && power >= den.strength, main = true)
        if (teams.isEmpty()) Note("Every team is out. Recall one or wait for it to come home.")
    }
}

private fun mascot(kind: ContestKind): Int = when (kind) {
    ContestKind.COOL -> 448
    ContestKind.BEAUTY -> 350
    ContestKind.CUTE -> 25
    ContestKind.SMART -> 65
    ContestKind.TOUGH -> 68
}

private fun candidates(model: AppModel) = model.data.player.pokemon.sortedByDescending { it.level }.take(20)

@Composable
internal fun WorldContestView(model: AppModel) {
    var kind by remember { mutableStateOf<ContestKind?>(null) }
    var show by remember { mutableStateOf<Triple<ContestShow, Int, OwnedPokemon>?>(null) }
    val open = kind
    val playing = show
    if (open == null) {
        Column {
            Heading("Five contests")
            ContestKind.entries.forEach { k ->
                val won = Contests.rank(model.data.world, k)
                FactRow(k.label, if (won == 0) "No ribbon yet" else "Ribbons: ${Contests.RANKS.take(won).joinToString()}", lead = { SpeciesFace(mascot(k)) }, chevron = true, onClick = { kind = k })
            }
            Note("Pick one Pokémon and watch. Its moves decide the hearts.")
        }
        return
    }
    UpTo { if (show != null) show = null else kind = null }
    if (playing == null) {
        val rank = Contests.rank(model.data.world, open).coerceAtMost(Contests.RANKS.lastIndex)
        Column {
            Heading("${open.label}, ${Contests.RANKS[rank]} rank")
            candidates(model).forEach { p ->
                val fits = p.activeMoves.count { it.type in open.types }
                FactRow(p.nickname, "Level ${p.level}, $fits ${if (fits == 1) "move suits" else "moves suit"}", lead = { Face(p) }, chevron = true, onClick = {
                    model.store.worldContest(open, p.id)?.let { show = Triple(it.first, it.second, p) }
                })
            }
        }
        return
    }
    ContestStage(model, open, playing.first, playing.second, playing.third) { show = null }
}

@Composable
private fun ContestStage(model: AppModel, kind: ContestKind, show: ContestShow, prize: Int, entrant: OwnedPokemon, done: () -> Unit) {
    val still = model.data.settings.reduceMotion
    var turn by remember(show) { mutableStateOf(if (still) Contests.TURNS else 1) }
    LaunchedEffect(show) { while (turn < Contests.TURNS) { delay(1500); turn = minOf(turn + 1, Contests.TURNS) } }
    val over = turn >= Contests.TURNS
    val ids = listOf(entrant.form.id) + show.rivals.map { Dex.defaultForm(it).id }
    TileBox("tiny-woods", ids.map { TileWalker(it, false, "") }, animate = !still, framed = false)
    val hearts = show.turns.take(turn)
    Column {
        Heading("${Contests.RANKS[show.rank]} rank, turn $turn of ${Contests.TURNS}")
        FactRow(entrant.nickname, hearts.last().move, lead = { Face(entrant) }, value = "♥ ${hearts.sumOf { it.hearts[0] }}")
        show.rivals.forEachIndexed { i, species ->
            FactRow(Dex.species(species).name, lead = { SpeciesFace(species) }, value = "♥ ${hearts.sumOf { it.hearts[i + 1] }}")
        }
    }
    if (over) Note(if (prize > 0) "${entrant.nickname} won the ${Contests.RANKS[show.rank]} ribbon and $prize Poké." else if (show.won) "${entrant.nickname} won." else "Not this time. Try another Pokémon or come back stronger.")
    PixelButton(if (over) "Done" else "Skip", { if (over) done() else turn = Contests.TURNS }, Modifier.fillMaxWidth(), accent, main = over)
}

@Composable
internal fun WorldAthlonView(model: AppModel) {
    val picked = remember { mutableStateListOf<String>() }
    var run by remember { mutableStateOf<Pair<List<AthlonEvent>, Int>?>(null) }
    val best = model.data.world.medal
    val playing = run
    if (playing == null) {
        Column {
            Heading("Pick ${Pokeathlon.ENTRANTS} Pokémon")
            Note("Three events, scored from base stats and level. " + if (best == 0) "No medal yet." else "Best medal: ${Pokeathlon.MEDALS[best - 1]}.")
            candidates(model).forEach { p ->
                val on = p.id in picked
                FactRow(p.nickname, "Level ${p.level}", lead = { Face(p) }, value = if (on) "Picked" else "", onClick = {
                    if (on) picked.remove(p.id) else if (picked.size < Pokeathlon.ENTRANTS) picked.add(p.id)
                })
            }
        }
        PixelButton("Start", { run = model.store.worldAthlon(picked.toList()) }, Modifier.fillMaxWidth(), accent, enabled = picked.size == Pokeathlon.ENTRANTS, main = true)
        return
    }
    UpTo { run = null }
    val (events, prize) = playing
    val still = model.data.settings.reduceMotion
    var at by remember(playing) { mutableStateOf(if (still) events.size else 0) }
    LaunchedEffect(playing) { while (at < events.size) { delay(2000); at = minOf(at + 1, events.size) } }
    val team = picked.mapNotNull { id -> model.data.player.pokemon.firstOrNull { it.id == id } }
    PillFlow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { team.forEach { Face(it) } }
    Heading(if (at < events.size) "Event ${at + 1} of ${events.size}: ${events[at].name}" else "Finished")
    TileBox("mt-steel", team.map { TileWalker(it.form.id, it.isShiny, it.nickname) }, animate = !still, framed = false)
    val total = events.take(at).sumOf { it.total }
    Column {
        events.forEachIndexed { i, e -> FactRow(e.name, e.stat, value = if (i < at) "${e.total}" else if (i == at) "Now" else "Next") }
        val medal = Pokeathlon.medalFor(total)
        val next = Pokeathlon.MARKS.getOrNull(medal)
        FactRow("Total", if (next != null) "${Pokeathlon.MEDALS[medal]} medal at $next" else "Gold medal", value = "$total")
    }
    if (at >= events.size && prize > 0) Note("New medal, $prize Poké.")
    PixelButton(if (at >= events.size) "Done" else "Skip", { if (at >= events.size) run = null else at = events.size }, Modifier.fillMaxWidth(), accent, main = at >= events.size)
}
