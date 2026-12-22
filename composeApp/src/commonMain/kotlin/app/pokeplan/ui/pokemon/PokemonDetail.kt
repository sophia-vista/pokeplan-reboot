package app.pokeplan.ui.pokemon

import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.titleCased
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.app.Origin
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.BondStyle
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.Stat
import app.pokeplan.core.pokemon.CandyRules
import app.pokeplan.core.pokemon.ItemGuides
import app.pokeplan.core.pokemon.ItemUseKind
import app.pokeplan.core.pokemon.Guardians
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.Transfer
import app.pokeplan.core.reward.Feature
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.BackHandler
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Stage
import app.pokeplan.ui.TypePlate
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.HoldToConfirm
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.quietClickable
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.screens.Cutscene
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.label

private fun judge(total: Int) = when {
    total >= 186 -> "Can't be better"
    total >= 150 -> "Fantastic"
    total >= 120 -> "Very good"
    total >= 90 -> "Pretty good"
    total >= 60 -> "Decent"
    else -> "Not great, but loved all the same"
}

private fun natureEffect(p: OwnedPokemon): String {
    val up = p.nature.raised
    val down = p.nature.lowered
    return if (up == null || down == null) "No stat changes" else "▲ ${up.label}, ▼ ${down.label}"
}

private fun bestStats(p: OwnedPokemon): String {
    val best = p.ivs.values.max()
    return Stat.entries.filter { p.ivs[it] == best }.joinToString(" and ") { it.label }
}

private fun originText(origin: Origin): String {
    val egg = origin.how == Origin.How.FOCUS_EGG || origin.how == Origin.How.TASK_EGG
    return origin.how.label + (origin.region?.takeIf { egg }?.let { " in the ${it.label}" } ?: "")
}

/** The ordinary (secondary) card: a dialogue box with a title and one rhythm inside it (DESIGN_SYSTEM 5.2, POKEMON_ECOSYSTEM 6.5). */
@Composable
private fun DetailBox(title: String, content: @Composable () -> Unit) = TextBox {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        app.pokeplan.ui.theme.PixelTitle(title, Modifier.semantics { heading() })
        content()
    }
}

/** The primary card: the same box with a tinted frame, so the page has one place the eye lands first. */
@Composable
private fun PrimaryBox(title: String, tone: androidx.compose.ui.graphics.Color, content: @Composable () -> Unit) =
    androidx.compose.runtime.CompositionLocalProvider(app.pokeplan.ui.theme.LocalFrameTone provides app.pokeplan.ui.theme.frameToneOf(tone)) { DetailBox(title, content) }

/** A fact in a grid: its name above, its value below, an optional quiet note under that. */
private class FactData(val label: String, val value: String, val note: String? = null, val wide: Boolean = false, val noteBeside: Boolean = false)

@Composable
private fun Fact(f: FactData, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Text(f.label, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (f.noteBeside && f.note != null) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
            Text(f.value, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
            Text(f.note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        } else {
            Text(f.value, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
            f.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
        }
    }
}

/** Facts two to a row, a wide fact on a row of its own. */
@Composable
private fun FactGrid(facts: List<FactData>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        facts.filter { !it.wide }.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                row.forEach { Fact(it, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        facts.filter { it.wide }.forEach { Fact(it, Modifier.fillMaxWidth()) }
    }
}

/** A quiet heading for a group inside a card, so it never rivals the card's own title. */
@Composable
internal fun GroupLabel(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = Pixel.InkSoft)
}

/** A small plate on the hero's scene: dark with white letters, so it reads on any backdrop. */
@Composable
private fun HeroChip(text: String) {
    Text(
        text, Modifier.background(Pixel.Chrome.copy(alpha = 0.88f), PixelShape).padding(horizontal = Spacing.S, vertical = Spacing.XS),
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = androidx.compose.ui.graphics.Color.White,
    )
}

@Composable
internal fun PokemonDetail(model: AppModel, p: OwnedPokemon, back: () -> Unit) {
    // The page draws a Back key, so the system Back gesture goes the same way (it used to leave the app).
    BackHandler(enabled = true, onBack = back)
    val store = model.store
    val isGuardian = Guardians.canBe(p)
    val stats = store.sees(Feature.STATS_DETAIL)

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(p.nickname, subtitle = p.species.name.takeIf { it != p.nickname }, onBack = back)
        Column(
            // One gap between cards, and room under the last one so it scrolls clear of the bottom bar and any toast.
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Spacing.Page, end = Spacing.Page, top = Spacing.L, bottom = Spacing.XXL + Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            var spin by remember(p.id) { mutableStateOf(false) }
            var spinKey by remember(p.id) { mutableIntStateOf(0) }
            var shownLevel by remember(p.id) { mutableIntStateOf(p.level) }
            LaunchedEffect(p.level) {
                if (p.level > shownLevel && !model.data.settings.reduceMotion) { spin = true; spinKey++ }
                shownLevel = p.level
            }
            // Identity is said once, here: the sprite, its types, the level, the number and a Shiny mark.
            Stage("bw08", 252.dp) {
                Column(Modifier.align(Alignment.TopStart).padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    HeroChip("Lv. ${p.level}")
                    if (p.isShiny) HeroChip("Shiny")
                }
                Box(Modifier.align(Alignment.TopEnd).padding(Spacing.M)) { HeroChip("No. ${p.speciesId.toString().padStart(4, '0')}") }
                AnimatedSprite(
                    p.form.id, p.isShiny, p.nickname,
                    Modifier.align(Alignment.TopCenter).padding(top = Spacing.L).quietClickable(onClickLabel = "Hear ${p.nickname}") { model.cry(p) },
                    size = 176.dp, animate = !model.data.settings.reduceMotion,
                    action = if (spin) SpriteAction.ROTATE else SpriteAction.IDLE, actionKey = spinKey, onActionDone = { spin = false }, cosmetic = CosmeticForms.artKey(p),
                )
                Row(Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.M), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    p.form.types.forEach { TypePlate(it, width = 84.dp) }
                }
            }
            // Growth and what comes next first; the reference cards fold away (REP-158).
            GrowthBox(model, p, isGuardian, stats)
            EvolutionBox(model, p)
            app.pokeplan.ui.theme.Accordion("Traits, moves and role") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                    TraitsBox(p, stats)
                    MovesBox(model, p)
                    RoleBox(model, p, isGuardian)
                    if (!isGuardian && store.sees(Feature.HELD_ITEMS)) PokemonPerksBox(model, p)
                }
            }
            OriginLine(model, p)
            MoreBox(model, p, back)
        }
    }
}

/** The rare actions in one collapsed place, Transfer last. */
@Composable
private fun MoreBox(model: AppModel, p: OwnedPokemon, back: () -> Unit) {
    val store = model.store
    var renaming by remember(p.id) { mutableStateOf(false) }
    var nickname by remember(p.id) { mutableStateOf(p.nickname) }
    app.pokeplan.ui.theme.Accordion("More") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            TextBox {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PixelButton(if (renaming) "Cancel" else "Rename", { renaming = !renaming }, color = Pixel.InkSoft, compact = true)
                        if (p.moves.isNotEmpty()) PixelButton("Natural moves", { store.setMoves(p.id, emptyList()) }, color = Pixel.InkSoft, compact = true)
                        if (!p.species.isSpecial) {
                            val starred = store.isFavorite(p.id)
                            PixelButton(if (starred) "Starred" else "Star", { store.toggleFavorite(p.id) }, color = if (starred) Pixel.Gold else Pixel.InkSoft, compact = true)
                        }
                    }
                    if (renaming) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                        val save = { store.rename(p.id, nickname); renaming = false }
                        PixelField(
                            nickname, { nickname = it.take(20) }, Modifier.weight(1f), singleLine = true,
                            label = "Nickname", placeholder = p.species.name,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { save() }),
                        )
                        PixelIconButton("check", "Save", { save() }, Pixel.Tone)
                    }
                }
            }
            TransferBox(model, p, back)
        }
    }
}

private fun moveText(m: app.pokeplan.core.dex.MoveInfo): String =
    m.name + ", " + m.category.titleCased + (m.power?.let { ", power $it" } ?: "")

@Composable
private fun MovesBox(model: AppModel, p: OwnedPokemon) = DetailBox("Moves") {
    val store = model.store
    var choosing by remember(p.id) { mutableStateOf(false) }
    val active = p.activeMoves
    // The equipped moves first, as plain rows: this is what the Pokémon knows.
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        active.forEach { m ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                TypePlate(m.type, width = 56.dp)
                Text(moveText(m), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    // Changing them is a separate step behind one key, set off by a rule, so picking never looks like reading.
    if (!choosing) PixelButton("Change moves", { choosing = true }, Modifier.fillMaxWidth(), Pixel.Tone, compact = true)
    else {
        HorizontalDivider(color = Pixel.Border)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Choose up to ${app.pokeplan.core.pokemon.Moveset.MAX}", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
            PixelButton("Done", { choosing = false }, color = Pixel.Tone, compact = true)
        }
        val chosen = active.map { it.identifier }
        app.pokeplan.core.pokemon.Moveset.learnable(p).forEach { m ->
            val on = m.identifier in chosen
            ListRow(
                lead = { TypePlate(m.type, width = 56.dp) },
                onClick = {
                    val next = if (on) chosen - m.identifier else if (chosen.size < app.pokeplan.core.pokemon.Moveset.MAX) chosen + m.identifier else chosen
                    if (next.isNotEmpty() && next != chosen) store.setMoves(p.id, next)
                },
                onClickLabel = if (on) "Remove ${m.name}" else "Add ${m.name}",
            ) {
                Text(moveText(m) + if (on) " (chosen)" else "", style = MaterialTheme.typography.bodyLarge, color = if (on) Pixel.Green else Pixel.Ink)
            }
        }
    }
}

@Composable
private fun TraitsBox(p: OwnedPokemon, stats: Boolean) = DetailBox("Traits") {
    // The specimen as a grid of facts (a Shiny mark lives on the hero, not here).
    FactGrid(buildList {
        add(FactData("Ability", p.ability))
        p.gender?.let { add(FactData("Gender", it.titleCased)) }
        if (stats) {
            add(FactData("Best stat", bestStats(p)))
            add(FactData("Judge", judge(p.ivs.values.sum())))
        }
        add(FactData("Nature", p.nature.titleCased, natureEffect(p), wide = true, noteBeside = true))
    })
}

@Composable
private fun GrowthBox(model: AppModel, p: OwnedPokemon, isGuardian: Boolean, stats: Boolean) = PrimaryBox("Growth", Pixel.Yellow) {
    val store = model.store
    val player = model.data.player
    when {
        p.canFeed -> {
            val partner = player.party.maxOfOrNull { it.level } ?: p.level
            val need = CandyRules.candiesNeeded(p.level, partner)
            val have = player.inventory[Items.RARE_CANDY]
            val remaining = (need - p.candyProgress).coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Next level", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text("${p.candyProgress} of $need", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                }
                PixelBar(p.candyProgress.toFloat() / need, color = Pixel.Yellow, label = "${p.candyProgress} of $need Exp. Candies to the next level") // copy-ok: confirmation
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                ItemIcon("rare-candy", size = Sizes.Icon, description = null)
                Text("$have Exp. Candies", style = MaterialTheme.typography.bodyLarge)
            }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                // "Level up" feeds exactly what the next level needs; it is the main key when that is more than one candy.
                if (remaining > 1) PixelButton("Level up ($remaining)", { feedCandy(model, p, remaining) }, Modifier.fillMaxWidth(), enabled = have >= remaining, compact = true, main = true)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    val quiet = if (remaining > 1) Pixel.InkSoft else Pixel.Blue
                    PixelButton("Feed 1", { feedCandy(model, p, 1) }, Modifier.weight(1f), quiet, enabled = have >= 1, compact = true)
                    PixelButton("Feed 10", { feedCandy(model, p, 10) }, Modifier.weight(1f), Pixel.InkSoft, enabled = have >= 10, compact = true)
                }
            }
        }
        else -> Text("Max level!", style = MaterialTheme.typography.bodyLarge)
    }
    if (!isGuardian) {
        val pct = p.friendship * 100 / 255
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Friendship", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text("$pct%", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
            }
            PixelBar(p.friendship / 255f, color = Pixel.Pink, label = "Friendship $pct%")
        }
    }
    UseItems(model, p)
    if (stats) {
        val values = p.stats.values
        HorizontalDivider(color = Pixel.Border)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Stat.entries.forEachIndexed { i, stat ->
                // The nature's effect is a sign and a word for TalkBack, with colour only as a second cue.
                val raised = stat == p.nature.raised
                val lowered = stat == p.nature.lowered
                val mark = if (raised) " ▲" else if (lowered) " ▼" else ""
                val spoken = statNames[i] + " ${values[i]}" + if (raised) ", raised by its nature" else if (lowered) ", lowered by its nature" else ""
                Row(Modifier.semantics(mergeDescendants = true) { contentDescription = spoken }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(statNames[i] + mark, Modifier.widthIn(min = 92.dp), style = MaterialTheme.typography.bodyMedium, color = if (raised) Pixel.Green else if (lowered) Pixel.InkSoft else Pixel.Ink)
                    Box(Modifier.weight(1f)) { PixelBar(values[i] / 300f, color = if (i == 0) Pixel.Green else Pixel.Tone) }
                    Text("${values[i]}", Modifier.widthIn(min = 44.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
                }
            }
        }
    }
}

/** The Bag's items that can be used on this Pokémon, so a player can pick the Pokémon first and the item second. */
@Composable
private fun UseItems(model: AppModel, p: OwnedPokemon) {
    val store = model.store
    if (!store.sees(Feature.BAG)) return
    val ids = model.data.player.inventory.counts.filter { it.value > 0 && ItemGuides.of(it.key).kind == ItemUseKind.USE && fitsPokemon(store, it.key, p) }
        .keys.sortedWith(compareBy({ Items.category(it)?.ordinal ?: 99 }, { it }))
    if (ids.isEmpty()) return
    var choosing by remember(p.id) { mutableStateOf<String?>(null) }
    var open by remember(p.id) { mutableStateOf(false) }
    val groups = ids.groupBy { Items.category(it) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton(if (open) "Hide items" else "Use an item (${ids.size})", { open = !open }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (open) groups.forEach { (category, group) ->
            // Grouped by kind, one dense row each; what an item does shows when it is opened, and TalkBack hears it always.
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (groups.size > 1 && category != null) GroupLabel(category.titleCased)
                group.forEach { id ->
                    val action = if (choosing == id) "Close" else "Use"
                    val press = {
                        if (needsChoice(id)) choosing = if (choosing == id) null else id
                        else useOn(model, id, p)
                        Unit
                    }
                    Row(
                        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "${Items.name(id)}, ${model.data.player.inventory[id]} held. ${ItemGuides.of(id).how}" },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        ItemIcon(id, size = Sizes.Icon)
                        Text("${Items.name(id)} x${model.data.player.inventory[id]}", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        PixelButton(action, press, color = Pixel.Tone, compact = true)
                    }
                    if (choosing == id) {
                        Text(ItemGuides.of(id).how, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        ItemChoice(model, id, p) { choosing = null }
                    }
                }
            }
        }
    }
}

/** One species in the line: its sprite and name; the current one is bold. */
@Composable
private fun LineageNode(formId: Int, shiny: Boolean, name: String, current: Boolean, modifier: Modifier = Modifier, cosmetic: String? = null) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Sprite(formId, shiny, name, size = Sizes.SpriteS, cosmetic = cosmetic)
        Text(
            name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (current) FontWeight.Bold else FontWeight.Normal),
            color = if (current) Pixel.Ink else Pixel.InkSoft, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LineageArrow() = app.pokeplan.ui.Glyph("arrow-right", Pixel.InkSoft, Modifier.padding(horizontal = Spacing.XS), size = 20.dp)

/** The whole evolution line as stages from the first form to the last: every species before this one and every one after (a branch is a stage of several). */
internal fun lineageStages(speciesId: Int): List<List<Int>> {
    val root = Dex.lineRoot(speciesId)
    val stages = mutableListOf<List<Int>>()
    var stage = listOf(root)
    val seen = HashSet<Int>()
    while (stage.isNotEmpty() && seen.addAll(stage)) {
        stages += stage
        stage = stage.flatMap { id -> Dex.evolutionsFrom(id).map { it.to } }.distinct().filter { it !in seen }
    }
    return stages
}

@Composable
private fun EvolutionBox(model: AppModel, p: OwnedPokemon) {
    val store = model.store
    if (!store.sees(Feature.EVOLUTION)) return
    val options = store.evolutionOptions(p.id)
    val from = Dex.evolutionsInto(p.speciesId).firstOrNull()?.let { Dex.species(it.from) }
    if (options.isEmpty() && from == null) return
    DetailBox("Evolution") {
        val soft = MaterialTheme.typography.bodyMedium
        // The whole line as sprites, first form to last, with this Pokémon marked. The keys for its next step follow below.
        val stages = lineageStages(p.speciesId)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            stages.forEachIndexed { i, ids ->
                if (i > 0) LineageArrow()
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.S), horizontalAlignment = Alignment.CenterHorizontally) {
                    ids.forEach { id ->
                        val species = Dex.species(id)
                        val here = id == p.speciesId
                        LineageNode(if (here) p.form.id else id, here && p.isShiny, species.name, here, Modifier.fillMaxWidth(), cosmetic = if (here) CosmeticForms.artKey(p) else null)
                    }
                }
            }
        }
        if (p.heldItem == app.pokeplan.core.pokemon.Items.EVERSTONE && options.isNotEmpty()) Text("Holds an Everstone: it will not evolve.", style = soft, color = Pixel.InkSoft)
        var asking by remember(p.id) { mutableStateOf<app.pokeplan.core.pokemon.EvolutionOption?>(null) }
        val worldDone = model.data.world.evolutionTrials + model.data.completedTrials
        options.forEach { o ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Column(Modifier.weight(1f)) {
                    Text(o.target.name, style = MaterialTheme.typography.bodyLarge)
                    if (!o.available) Text("Needs ${o.missing.joinToString()}", style = soft, color = Pixel.InkSoft)
                }
                PixelButton("Evolve", { asking = o }, color = Pixel.Green, enabled = o.available && asking == null, compact = true)
            }
            val key = app.pokeplan.core.pokemon.EvolutionTrials.doneKey(o.evolution, p.id)
            val noStone = p.heldItem != app.pokeplan.core.pokemon.Items.EVERSTONE
            app.pokeplan.world.EvolutionTrialSites.of(o.evolution)?.takeIf { noStone }?.let { site ->
                WorldTrial(model, p, o.evolution, site, done = key in worldDone)
            }
            app.pokeplan.core.pokemon.EvolutionTrials.device(o.evolution)?.takeIf { noStone }?.let { action ->
                if (key in worldDone) Text("Trial done", style = soft, color = Pixel.Green) else DeviceTrial(model, p, o, action)
            }
            if (asking == o) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text("Evolve ${p.nickname} into ${o.target.name}?", style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton("Cancel", { asking = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    PixelButton("Evolve", {
                        asking = null
                        val after = app.pokeplan.core.pokemon.EvolutionRules.evolve(p, o).pokemon
                        model.cutscene = Cutscene.Evolve(p, after, o)
                    }, Modifier.weight(1f), Pixel.Green, compact = true, main = true)
                }
            }
        }
    }
}

@Composable
private fun RoleBox(model: AppModel, p: OwnedPokemon, isGuardian: Boolean) = DetailBox(if (isGuardian) "Guardian" else "Role") {
    val store = model.store
    val player = model.data.player
    val isBuddy = p.id == player.buddyId
    Fact(FactData("Now in", app.pokeplan.app.Places.label(model.data, p.id)), Modifier.fillMaxWidth())
    if (isGuardian) GuardianChoice(model, p)
    var moving by remember(p.id) { mutableStateOf(false) }
    val movable = app.pokeplan.app.Places.movable(model.data, p.id)
    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton(if (isBuddy) "Is your buddy" else "Make buddy", { store.setBuddy(p.id); model.cry(p) }, color = Pixel.InkSoft, enabled = !isBuddy && !isGuardian && movable, compact = true)
        PixelButton(if (moving) "Close" else "Move to...", { moving = !moving }, color = Pixel.InkSoft, enabled = movable || moving, compact = true)
    }
    if (moving && movable) PlacePicker(model, p)
}

/** The tertiary weight: where it came from, one quiet line of text with no box (POKEMON_ECOSYSTEM 6.5). */
@Composable
private fun OriginLine(model: AppModel, p: OwnedPokemon) {
    val day = model.store.dayOf(p.caughtAtMillis)
    val origin = model.data.origins[p.id]
    val line = listOfNotNull(origin?.let { originText(it) }, "Met ${day.dayMonth()} ${day.year}").joinToString(", ")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Text(line, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        origin?.visitor?.takeIf { v -> v.note.isNotBlank() }?.let { v -> Text(v.note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
    }
}

@Composable
private fun TransferBox(model: AppModel, p: OwnedPokemon, back: () -> Unit) {
    val store = model.store
    var confirm by remember(p.id) { mutableStateOf(false) }
    val block = store.transferBlock(p.id)
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val soft = MaterialTheme.typography.bodyMedium
            when {
                block != null -> Text(block.reason, style = soft, color = Pixel.InkSoft)
                store.isFavorite(p.id) -> Text("Starred Pokémon cannot be transferred. Unstar it first.", style = soft, color = Pixel.InkSoft) // copy-ok: confirmation
                !confirm -> PixelButton("Transfer", { confirm = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                else -> {
                    val quote = Transfer.quote(p)
                    Text("Send ${p.nickname} away for ${quote.rareCandies} Exp. Candies and ${quote.coins} Poké?", style = MaterialTheme.typography.bodyLarge) // copy-ok: confirmation
                    quote.warnings.forEach { Text(it, style = soft, color = Pixel.Red) }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        HoldToConfirm("Hold to transfer", { if (store.transfer(p.id)) { model.effect(Sfx.ESCAPE); back() } }, Modifier.weight(1f))
                        PixelButton("Keep ${p.nickname}", { confirm = false }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlacePicker(model: AppModel, p: OwnedPokemon) {
    val store = model.store
    val player = model.data.player
    val place = store.placeOf(p.id)
    val here = (place as? app.pokeplan.app.Place.Party)?.partyId
    class Slot(val label: String, val partyId: String, val accent: androidx.compose.ui.graphics.Color, val lead: String?, val makeLead: () -> Unit)
    val slots = listOfNotNull(
        Slot("Plan party", PartyIds.PLAN, app.pokeplan.ui.theme.ModuleAccent.PLAN.accent, player.planLead?.id) { store.setPlanLead(p.id) },
        Slot("Care party", PartyIds.CARE, app.pokeplan.ui.theme.ModuleAccent.CARE.accent, player.careLead?.id) { store.setCareLead(p.id) },
        Slot("Heal party", PartyIds.HEAL, app.pokeplan.ui.theme.ModuleAccent.HEAL.accent, player.healLead?.id) { store.setHealLead(p.id) },
        Slot("Mint party", PartyIds.MINT, app.pokeplan.ui.theme.ModuleAccent.MINT.accent, player.mintLead?.id) { store.setMintLead(p.id) },
        Slot("Base party", PartyIds.BASE, app.pokeplan.ui.theme.ModuleAccent.BASE.accent, player.baseLead?.id) { store.setBaseLead(p.id) },
        Slot("Link party", PartyIds.LINK, app.pokeplan.ui.theme.ModuleAccent.LINK.accent, player.linkLead?.id) { store.setLinkLead(p.id) },
    )
    fun moved(ok: Boolean, toPc: Boolean) { if (ok) model.effect(if (toPc) Sfx.MOVE_DROP else Sfx.RECRUIT) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("PC", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            if (place == app.pokeplan.app.Place.Pc) Text("Here", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            else PixelButton("Move here", { moved(store.sendToPc(p.id), true) }, Modifier.semantics { contentDescription = "Move ${p.nickname} to the PC" }, color = Pixel.InkSoft, enabled = place != app.pokeplan.app.Place.Buddy, compact = true)
        }
        slots.forEach { slot ->
            val count = player.partyOf(slot.partyId).size
            val full = count >= OwnedPokemon.PARTY_SIZE
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text("${slot.label}, $count of ${OwnedPokemon.PARTY_SIZE}", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (full && here != slot.partyId) Pixel.InkSoft else Pixel.Ink)
                if (here == slot.partyId) PixelButton(if (slot.lead == p.id) "Is lead" else "Make lead", slot.makeLead, Modifier.semantics { contentDescription = (if (slot.lead == p.id) "Lead of the " else "Make lead of the ") + slot.label }, color = slot.accent, enabled = slot.lead != p.id, compact = true)
                else PixelButton("Move here", { moved(store.setInParty(p.id, true, slot.partyId), false) }, Modifier.semantics { contentDescription = "Move ${p.nickname} to the ${slot.label}" }, color = Pixel.InkSoft, enabled = !full, compact = true)
            }
        }
    }
}
