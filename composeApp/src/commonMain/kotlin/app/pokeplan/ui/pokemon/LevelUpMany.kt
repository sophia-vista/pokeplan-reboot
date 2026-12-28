package app.pokeplan.ui.pokemon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import app.pokeplan.app.PcPlace
import app.pokeplan.app.PcSort
import app.pokeplan.app.PcView
import app.pokeplan.app.Places
import app.pokeplan.app.evolutionOptions
import app.pokeplan.app.levelUpMany
import app.pokeplan.app.undoLevelUps
import app.pokeplan.core.pokemon.CandyRules
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.LevelPlan
import app.pokeplan.core.pokemon.LevelRaise
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyBest
import app.pokeplan.core.reward.Feature
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.grouped
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.theme.GlyphKey
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelSlider
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PAGE = 20

private fun candies(n: Int): String = if (n == 1) "1 Exp. Candy" else "${grouped(n)} Exp. Candies"

@Composable
internal fun LevelUpMany(model: AppModel, start: Set<String> = emptySet(), onBack: () -> Unit, onOpen: (String) -> Unit) {
    val store = model.store
    val pokemon = model.data.player.pokemon
    val have = model.data.player.inventory[Items.RARE_CANDY]
    var view by remember { mutableStateOf(PcView(sort = PcSort.LEVEL, everyone = true)) }
    var levels by remember { mutableStateOf<IntRange?>(null) }
    var searching by remember { mutableStateOf(false) }
    var filtering by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(start) }
    var target by remember { mutableStateOf<Int?>(null) }
    var done by remember { mutableStateOf<LevelPlan?>(null) }

    val places = remember(model.data) { PcPlace.all(model.data) }
    val favorites = model.data.favorites
    val shown = remember(pokemon, places, favorites, view.copy(box = 0), levels) {
        view.apply(pokemon, { places[it] ?: PcPlace.PC }) { it in favorites }.filter { p -> levels?.contains(p.level) != false }
    }
    val highest = remember(pokemon, picked) { pokemon.filter { it.id in picked }.maxOfOrNull { it.level } }
    val level = target ?: ((highest ?: 1) + 1).coerceAtMost(CandyRules.MAX_LEVEL)
    val plan = remember(pokemon, picked, level) { LevelPlan.of(pokemon, picked, level) }
    val notes = remember(plan) {
        plan.raises.associate { it.before.id to if (it.candies == 1) "1 candy" else "${grouped(it.candies)} candies" } + plan.already.associate { it.id to "Already there" }
    }
    val toggle = { p: OwnedPokemon -> if (p.canFeed) picked = if (p.id in picked) picked - p.id else picked + p.id }

    SectionScaffold(
        "Level up", candies(have), onBack = onBack, icon = "rare-candy",
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                GlyphKey("search", "Search", { if (searching) view = view.copy(search = "", box = 0); searching = !searching })
                GlyphKey("sliders", "Sort and filters", { filtering = !filtering })
            }
        },
        foot = if (picked.isEmpty()) null else ({
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                LevelChoice(model, picked, level) { target = it }
                CandyTotal(plan, have)
                PixelButton("Level up ${plan.raises.size}", {
                    if (done == null) {
                        done = store.levelUpMany(plan)
                        if (done != null) model.effect(Sfx.LEVEL_UP) else model.say("Something changed just now, so no candies were used. Check the total and try again.")
                    }
                }, Modifier.fillMaxWidth(), enabled = plan.raises.isNotEmpty() && plan.candies <= have, main = true)
            }
        }),
    ) {
        if (picked.isNotEmpty() && picked != start) UpTo { picked = emptySet(); target = null }
        PcControls(view, { view = it }, shown.size, pokemon.size, searching, filtering)
        LevelRange(pokemon, levels) { levels = it; view = view.copy(box = 0) }
        QuickPicks(model, shown, picked) { picked = it; if (it.isEmpty()) target = null }
        if (shown.isEmpty()) EmptyState("Nothing matches", action = "Clear filters" to { view = view.cleared(); levels = null })
        else {
            val boxes = view.boxCount(shown.size)
            val at = view.box.coerceIn(0, boxes - 1)
            if (boxes > 1) PcBoxBar(at, boxes) { view = view.copy(box = it) }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                view.page(shown).forEach { p ->
                    PcTile(
                        p, p.id in favorites, Places.short(model.data, p.id, places[p.id] == PcPlace.LEAD), tall = true,
                        picked = p.id in picked, choosable = p.canFeed, note = notes[p.id].orEmpty(), refusal = "already at the highest level",
                        onLongClick = { model.haptic(); toggle(p) },
                    ) { toggle(p) }
                }
            }
            if (boxes > 1) PcBoxBar(at, boxes) { view = view.copy(box = it) }
        }
    }
    done?.let { result ->
        LevelledUp(model, result, undone = { done = null }, onOpen) { done = null; picked = emptySet(); target = null; levels = null }
    }
}

@Composable
private fun LevelRange(pokemon: List<OwnedPokemon>, range: IntRange?, onChange: (IntRange?) -> Unit) {
    val counts = remember(pokemon) { pokemon.groupingBy { it.level }.eachCount().toList().sortedBy { it.first } }
    val label = { at: Int? -> if (at == null) "Any" else "Lv. $at (${counts.firstOrNull { it.first == at }?.second ?: 0})" }
    val owned = counts.map { it.first }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelDropdown(listOf<Int?>(null) + owned, range?.first, label, { onChange(it?.let { low -> low..low }) }, Modifier.weight(1f), label = "From level")
        PixelDropdown(owned.filter { it >= (range?.first ?: 0) }, range?.last, label, { last -> if (last != null && range != null) onChange(range.first..last) }, Modifier.weight(1f), placeholder = "Any", enabled = range != null, label = "To level")
    }
}

@Composable
private fun QuickPicks(model: AppModel, shown: List<OwnedPokemon>, picked: Set<String>, onPick: (Set<String>) -> Unit) {
    val party = model.data.player.party.filter { it.canFeed }.map { it.id }
    val all = remember(shown) { shown.filter { it.canFeed }.map { it.id } }
    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton("Plan party", { onPick(picked + party) }, color = Pixel.InkSoft, compact = true, enabled = !picked.containsAll(party))
        PixelButton("All ${all.size} shown", { onPick(picked + all) }, color = Pixel.InkSoft, compact = true, enabled = !picked.containsAll(all))
        PixelButton("Clear", { onPick(emptySet()) }, color = Pixel.InkSoft, compact = true, enabled = picked.isNotEmpty())
    }
}

@Composable
private fun LevelChoice(model: AppModel, picked: Set<String>, level: Int, onLevel: (Int) -> Unit) {
    val pokemon = model.data.player.pokemon
    val have = model.data.player.inventory[Items.RARE_CANDY]
    val lowest = LevelPlan.LOWEST
    val best = remember(pokemon) { PartyBest.level(pokemon)?.takeIf { it >= lowest } }
    val most = remember(pokemon, picked, have) { LevelPlan.highest(pokemon, picked, have) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        PixelTitle("To Lv. $level", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        PixelIconButton("minus", "One level lower", { onLevel(level - 1) }, enabled = level > lowest)
        PixelSlider(
            level.toFloat(), { onLevel(it.roundToInt()) }, Modifier.weight(1f).semantics { contentDescription = "Level to reach" },
            steps = CandyRules.MAX_LEVEL - lowest - 1, valueRange = lowest.toFloat()..CandyRules.MAX_LEVEL.toFloat(),
        )
        PixelIconButton("plus", "One level higher", { onLevel(level + 1) }, enabled = level < CandyRules.MAX_LEVEL)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (best != null) PixelButton("Party best: $best", { onLevel(best) }, Modifier.weight(1f), Pixel.InkSoft, enabled = best != level, compact = true)
        PixelButton(if (most == null) "Most I can: none" else "Most I can: $most", { most?.let(onLevel) }, Modifier.weight(1f), Pixel.InkSoft, enabled = most != null && most != level, compact = true)
    }
}

@Composable
private fun CandyTotal(plan: LevelPlan, have: Int) {
    val left = have - plan.candies
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        ItemIcon("rare-candy", size = Sizes.Icon, description = null)
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Text(
                if (plan.raises.isEmpty()) "All chosen are already there" else "Needs ${candies(plan.candies)}",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                "You have ${grouped(have)}: " + if (left < 0) "${grouped(-left)} short" else "${grouped(left)} left after",
                style = MaterialTheme.typography.bodyMedium, color = if (left < 0) Pixel.Danger else Pixel.InkSoft,
            )
            if (plan.already.isNotEmpty() && plan.raises.isNotEmpty()) Text("${grouped(plan.already.size)} already there", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
}

@Composable
private fun LevelledUp(model: AppModel, plan: LevelPlan, undone: () -> Unit, onOpen: (String) -> Unit, close: () -> Unit) {
    val store = model.store
    var refused by remember(plan) { mutableStateOf(false) }
    var rows by remember(plan) { mutableIntStateOf(PAGE) }
    val ready by produceState(emptySet<String>(), plan) {
        if (store.sees(Feature.EVOLUTION)) value = withContext(Dispatchers.Default) {
            plan.raises.map { it.after.id }.filter { id -> store.data.player.pokemon.any { it.id == id } && store.evolutionOptions(id).any { it.available } }.toSet()
        }
    }
    val ordered = remember(plan, ready) { plan.raises.sortedByDescending { it.after.id in ready } }
    NavSheet("Level up", close) {
        Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(
                if (plan.raises.size == 1) "${plan.raises.single().after.nickname} grew to Lv. ${plan.level}!" else "${grouped(plan.raises.size)} Pokémon grew to Lv. ${plan.level}!",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            )
            Text("${candies(plan.candies)} used, ${grouped(model.data.player.inventory[Items.RARE_CANDY])} left", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (ready.isNotEmpty()) Text("${grouped(ready.size)} ready to evolve", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
        }
        if (refused) Text("Changed since, so it cannot be undone.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("Undo", { if (store.undoLevelUps(plan)) undone() else refused = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Done", close, Modifier.weight(1f), compact = true, main = true)
        }
        Column {
            ordered.take(rows).forEachIndexed { i, raise ->
                if (i > 0) Rule()
                RaiseRow(raise, raise.after.id in ready) { close(); onOpen(raise.after.id) }
            }
        }
        if (ordered.size > rows) PixelButton("Show ${minOf(PAGE, ordered.size - rows)} more", { rows += PAGE }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun RaiseRow(raise: LevelRaise, ready: Boolean, open: () -> Unit) {
    val p = raise.after
    RecordRow(
        p.nickname, "Lv. ${raise.before.level} > ${p.level}",
        lead = { Sprite(p.shownForm.id, p.isShiny, "", size = Sizes.SpriteS, cosmetic = CosmeticForms.artKey(p)) },
        trail = { if (ready) Text("Ready to evolve", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green) },
        onClick = open, onClickLabel = "Open ${p.nickname}",
    )
}
