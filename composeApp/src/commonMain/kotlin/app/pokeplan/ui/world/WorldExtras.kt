package app.pokeplan.ui.world

import app.pokeplan.ui.theme.GroupBox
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
import app.pokeplan.app.world.worldBuy
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.app.world.worldCook
import app.pokeplan.app.world.worldLair
import app.pokeplan.app.world.worldRaid
import app.pokeplan.core.special.SpecialWays
import app.pokeplan.world.MaxLair
import app.pokeplan.app.world.worldRevive
import app.pokeplan.app.world.worldRevivePair
import app.pokeplan.app.world.worldUpgrade
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.CosmeticForms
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
import app.pokeplan.core.pokemon.ApricornBall
import app.pokeplan.core.pokemon.FriendshipRules
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.app.world.worldPicnic
import app.pokeplan.app.world.worldPickTransformation
import app.pokeplan.world.Picnic
import app.pokeplan.world.WorldData
import app.pokeplan.app.world.worldCraftBall
import app.pokeplan.ui.theme.ChoiceRow
import app.pokeplan.world.BattleIdentity
import app.pokeplan.world.Cooking
import app.pokeplan.world.Facility
import app.pokeplan.world.Fossils
import app.pokeplan.world.Raids
import app.pokeplan.world.WorldLayer
import kotlinx.coroutines.delay

private const val CAMP_GUESTS = 3

private val accent get() = Module.WORLD.look.accent

@Composable
private fun Note(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)

@Composable
internal fun TransformRow(change: BattleIdentity.Transformation) =
    FactRow(change.title, change.detail, lead = { ItemIcon(change.member.heldItem.orEmpty(), size = Sizes.IconL, description = null) })

@Composable
internal fun TransformChoice(model: AppModel, members: List<OwnedPokemon>, favoured: Set<PokemonType>, slot: String) {
    val options = BattleIdentity.transformations(members, favoured)
    val chosen = BattleIdentity.transformation(members, favoured, model.data.world.transforms[slot]) ?: return
    if (options.size == 1) {
        TransformRow(chosen)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Note("One transformation a fight. Choose it.")
        options.forEach { option ->
            ChoiceRow(option.key == chosen.key, { model.store.worldPickTransformation(slot, option.key) }, lead = { ItemIcon(option.member.heldItem.orEmpty(), size = Sizes.IconL, description = null) }) {
                Column {
                    Text(option.title, style = MaterialTheme.typography.bodyLarge)
                    Text(option.detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
            }
        }
    }
}

@Composable
internal fun PowerSection(model: AppModel, members: List<OwnedPokemon>, favoured: Set<PokemonType>, slot: String) {
    val change = BattleIdentity.transformation(members, favoured)
    val bag = model.data.player.inventory
    val wantsOrb = bag[Items.TERA_ORB] == 0 && members.any { it.teraType != null } && members.none { it.heldItem == Items.TERA_ORB }
    if (change == null && !wantsOrb) return
    GroupBox("Power") {
        TransformChoice(model, members, favoured, slot)
        if (wantsOrb) FactRow(
            "Tera Orb", "Kecleon, 1,000 Poké. Must be held",
            lead = { ItemIcon(Items.TERA_ORB, size = Sizes.IconL, description = null) },
            action = if (model.data.player.coins >= 1_000) "Buy" else null,
            onClick = { if (model.store.worldBuy(Items.TERA_ORB)) model.effect(Sfx.BOUGHT) },
        )
        if (change?.change == BattleIdentity.Change.Z_MOVE) Note("Z-Crystals turn up in silver and gold treasure boxes.")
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
    CampYard(data.world.facilityLevel(Facility.CAMP), around.map { TileWalker(it.shownForm.id, it.isShiny, it.nickname, cosmetic = CosmeticForms.artKey(it)) }, animate = !model.stillMotion())
    val berries = data.player.inventory.counts.entries.filter { it.key.startsWith("berry-") }.sumOf { it.value }
    var big by remember { mutableStateOf(false) }
    GroupBox("Cook a meal") {
        ChoiceRow(!big, { big = false }, lead = { ItemIcon("curry-powder", size = Sizes.IconL, description = null) }) {
            Text("Berry curry, ${Cooking.BERRIES} berries, ${Cooking.MEAL_FLOORS} floors", style = MaterialTheme.typography.bodyMedium)
        }
        ChoiceRow(big, { big = true }, lead = { ItemIcon("packaged-curry", size = Sizes.IconL, description = null) }) {
            Text("Big curry, ${Cooking.BIG_BERRIES} berries, ${Cooking.BIG_MEAL_FLOORS} floors", style = MaterialTheme.typography.bodyMedium)
        }
        Note("${Cooking.XP_BONUS_PERCENT}% more Pokémon XP on a team's next trip. You have $berries ${if (berries == 1) "berry" else "berries"}.")
        data.world.teams.filter { it.members.isNotEmpty() }.forEach { team ->
            val waiting = team.id in data.world.meals
            val eating = team.expedition?.mealFloors ?: 0
            FactRow(
                team.title,
                if (waiting) "Curry waiting for its next trip" else if (eating > 0) "Curry for $eating more floors" else "No meal yet",
                action = if (!waiting && berries >= Cooking.berries(big)) "Cook" else null,
                value = if (waiting) "Ready" else "",
                onClick = { if (model.store.worldCook(team.id, big)) model.effect(Sfx.EATING) },
            )
        }
    }
    GroupBox("Picnic") {
        Note("${Picnic.BERRIES} berries. Every Pokémon in the party grows friendlier. You have $berries.")
        listOf(PartyIds.PLAN to "Plan", PartyIds.CARE to "Care", PartyIds.HEAL to "Heal", PartyIds.MINT to "Mint", PartyIds.BASE to "Base", PartyIds.LINK to "Link").forEach { (party, name) ->
            val there = data.player.pokemon.filter { it.inParty && it.partyId == party }
            if (there.isNotEmpty()) FactRow(
                "$name party", there.joinToString(", ") { it.nickname }, lead = { OwnedFace(there.first()) },
                action = if (berries >= Picnic.BERRIES && there.any { it.friendship < FriendshipRules.MAX }) "Picnic" else null,
                onClick = { if (model.store.worldPicnic(party)) model.effect(Sfx.EATING) },
            )
        }
    }
    GroupBox("Apricorn Balls") {
        val bag = data.player.inventory
        ApricornBall.entries.filter { bag[it.apricorn] > 0 || bag[it.item] > 0 }.forEach { ball ->
            FactRow(
                ball.label, "${Items.name(ball.apricorn)}: ${bag[ball.apricorn]}. Balls held: ${bag[ball.item]}. Gives ${ball.gives}.",
                lead = { ItemIcon(ball.item, size = Sizes.IconL, description = null) },
                action = if (bag[ball.apricorn] > 0) "Make" else null,
                onClick = { if (model.store.worldCraftBall(ball)) model.effect(Sfx.CONFIRM) },
            )
        }
        if (ApricornBall.entries.none { bag[it.apricorn] > 0 || bag[it.item] > 0 }) Note("No apricorn yet. Apricorn trees, Farm trips and some jobs have them.")
    }
    Column { FacilityRow(model, Facility.CAMP) }
}

@Composable
internal fun WorldLabView(model: AppModel) {
    val bag = model.data.player.inventory
    val held = Items.fossils.keys.filter { bag[it] > 0 }
    var revived by remember { mutableStateOf<OwnedPokemon?>(null) }
    GroupBox("Fossils") {
        revived?.let { FactRow("${it.nickname} woke up", "It is in your PC.", lead = { OwnedFace(it) }) }
        val pairs = Items.fossilPairs.filterKeys { bag[it.first] > 0 || bag[it.second] > 0 }
        if (held.isEmpty() && pairs.isEmpty()) Note("No fossil yet. The Underground and silver or gold treasure boxes have them.")
        held.forEach { fossil ->
            val species = Items.fossils.getValue(fossil)
            FactRow(
                Items.name(fossil), "${Dex.species(species).name}, you have ${bag[fossil]}",
                lead = { ItemIcon(fossil, size = Sizes.IconL, description = null) },
                action = if (model.data.player.coins >= Fossils.REVIVE_COST) "Revive" else null,
                onClick = { model.store.worldRevive(fossil)?.let { revived = it; model.confirmFeel(Sfx.UNLOCK) } },
            )
        }
        pairs.forEach { (halves, species) ->
            val (first, second) = halves
            val missing = listOf(first, second).filter { bag[it] == 0 }
            FactRow(
                Dex.species(species).name,
                if (missing.isEmpty()) "${Items.name(first)} and ${Items.name(second)}" else "Needs ${Items.name(missing.first())}",
                lead = { ItemIcon(if (bag[first] > 0) first else second, size = Sizes.IconL, description = null) },
                action = if (missing.isEmpty() && model.data.player.coins >= Fossils.REVIVE_COST) "Revive" else null,
                onClick = { model.store.worldRevivePair(first, second)?.let { revived = it; model.confirmFeel(Sfx.UNLOCK) } },
            )
        }
    }
    Note("Reviving costs ${Fossils.REVIVE_COST} Poké. No wait.")
    GroupBox("Lab") {
        FacilityRow(model, Facility.LAB)
    }
}

@Composable
internal fun WorldRaidView(model: AppModel, layer: WorldLayer) {
    val data = model.data
    val world = data.world
    val den = Raids.of(layer)
    val boss = Dex.species(den.speciesId).name
    TileBox("mt-steel", listOf(TileWalker(Dex.defaultForm(den.speciesId).id, false, boss)), animate = !model.stillMotion(), framed = false)
    val run = world.raid
    val teams = Raids.free(world)
    val members = teams.flatMap { it.members }.mapNotNull { id -> data.player.pokemon.firstOrNull { it.id == id } }
    val power = Raids.power(world, data.player.pokemon, den)
    GroupBox(boss) {
        Note("${layer.label} den. Always open. All your free teams fight together.")
        if (run == null) {
            FactRow("Your power", "${teams.size} ${if (teams.size == 1) "team" else "teams"}, ${members.size} Pokémon", value = "$power of ${den.strength}")
            PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { members.forEach { OwnedFace(it) } }
            TransformChoice(model, members, den.favoured, WorldData.RAID_KEY)
        }
        if (layer.id !in world.raidsWon) FactRow("First win", "$boss joins as a Find, ${Raids.FIRST_POKE} Poké, a gold box")
        FactRow("Later wins", "${Raids.LATER_POKE} Poké, a silver box")
    }
    if (run != null) {
        val left = (run.startedAt + Raids.MILLIS - (model.worldNow.takeIf { it > 0 } ?: model.store.nowMillis)).coerceAtLeast(0)
        Note(if (run.layer == layer.id) "Fighting now, ${duration(left)} left." else "Your teams are at another den, ${duration(left)} left.")
    } else {
        PixelButton("Fight, 1 h", { if (model.store.worldRaid(layer)) model.confirmFeel(Sfx.CONFIRM) }, Modifier.fillMaxWidth(), accent, enabled = teams.isNotEmpty() && power >= den.strength, main = true)
        if (world.teams.none { it.members.isNotEmpty() }) Note("Put Pokémon in a team first.")
        else if (teams.isEmpty()) Note("Every team is out. Recall one or wait for it to come home.")
    }
    MaxLairView(model)
}

@Composable
private fun MaxLairView(model: AppModel) {
    val data = model.data
    val world = data.world
    val now = model.worldNow.takeIf { it > 0 } ?: model.store.nowMillis
    val power = MaxLair.power(world, data.player.pokemon)
    val run = world.lair
    val back = MaxLair.returnsAt(world) - now
    GroupBox("Max Lair") {
        Note("All your free teams go for a day and come back with a choice of three legendary Pokémon.")
        if (run == null && back <= 0) FactRow("Your power", value = "$power of ${SpecialWays.LAIR_POWER}")
    }
    when {
        run != null -> Note("In the lair, ${duration((run.startedAt + MaxLair.MILLIS - now).coerceAtLeast(0))} left.")
        back > 0 -> Note("The lair opens again in ${duration(back)}.")
        else -> PixelButton("Enter, 24 h", { if (model.store.worldLair()) model.confirmFeel(Sfx.CONFIRM) }, Modifier.fillMaxWidth(), accent, enabled = MaxLair.free(world).isNotEmpty() && power >= SpecialWays.LAIR_POWER)
    }
}
