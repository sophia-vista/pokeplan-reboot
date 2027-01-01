package app.pokeplan.ui.pokemon

import app.pokeplan.ui.theme.OnBand
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.focusAction
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.defaultMinSize
import app.pokeplan.ui.screens.PageTabs
import app.pokeplan.ui.theme.ToggleRow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import app.pokeplan.ui.BackHandler
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.Glyph
import app.pokeplan.app.AppData
import app.pokeplan.app.BuddyScene
import app.pokeplan.app.DexLocations
import app.pokeplan.app.DexState
import app.pokeplan.app.FormDex
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Region
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.dex.SpeciesInfo
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.EvolutionRules
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.grouped
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.spriteCredit
import app.pokeplan.ui.portraitCredit
import app.pokeplan.ui.SceneStage
import app.pokeplan.ui.Stage
import app.pokeplan.ui.TypePlate
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.quietClickable
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.PullRevealSlot
import app.pokeplan.ui.screens.pullReveal
import app.pokeplan.ui.screens.rememberPullReveal
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.label

internal enum class DexFilter(val label: String) { ALL("All"), CAUGHT("Caught"), MISSING("Not caught") }

internal data class DexView(val region: Region? = null, val filter: DexFilter = DexFilter.ALL, val search: String = "") {
    fun rows(): List<Pair<Int, SpeciesInfo>> =
        region?.let { r -> Dex.regionDex(r).mapIndexed { i, s -> (i + 1) to s } } ?: Dex.species.map { it.id to it }
}

private enum class DexTab(val label: String) { ABOUT("About"), STATS("Stats"), EVOLUTION("Evolution") }

private fun dexNumber(n: Int) = "#" + n.toString().padStart(3, '0')

@Composable
internal fun DexRegionKey(model: AppModel, view: DexView, icon: String? = null, change: (DexView) -> Unit) {
    PixelDropdown(
        listOf<Region?>(null) + TrainerRank.unlockedRegions(model.data.player.trainerPoints), view.region,
        { it?.label ?: "Region" },
        { change(view.copy(region = it)) },
        if (icon == null) Modifier.width(Sizes.DexRegionKey) else Modifier,
        placeholder = "Region", icon = icon,
    )
}

private class DexCounts(val species: Int, val speciesAll: Int, val forms: Int, val shinyForms: Int, val formsAll: Int)

private fun dexCounts(data: AppData, rows: List<Pair<Int, SpeciesInfo>>): DexCounts {
    val sets = FormDex.ownedSets(data.player.pokemon)
    val forms = rows.flatMap { (_, s) -> Dex.formsOf(s.id).filter(FormDex::counts) }
    return DexCounts(
        rows.count { (_, s) -> DexState.of(data, s.id).caught }, rows.size,
        forms.count { FormDex.caught(data, it, sets) }, forms.count { FormDex.shiny(data, it, sets) }, forms.size,
    )
}

@Composable
private fun DexBar(label: String, have: Int, all: Int, color: Color) {
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text("${grouped(have)} of ${grouped(all)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        PixelBar(have.toFloat() / all.coerceAtLeast(1), color = if (have == all) Pixel.Gold else color)
    }
}

@Composable
private fun DexMark(on: Boolean) {
    Box(Modifier.size(Spacing.S).background(if (on) Pixel.Blue else Color.Transparent).border(Sizes.Hairline, if (on) Pixel.Blue else Pixel.InkSoft))
}

private const val DEX_ACROSS = 5
internal const val LARGE_TEXT = 1.3f

@Composable
internal fun PokedexView(model: AppModel, view: DexView, change: (DexView) -> Unit, open: (Int) -> Unit) {
    val data = model.data
    val player = data.player
    val rows = remember(view.region) { view.rows() }
    val states = remember(rows, player.pokemon, player.caught, data.seenSpecies) {
        rows.associate { (_, s) -> s.id to DexState.of(data, s.id) }
    }
    val counts = remember(rows, player.pokemon, player.caught, data.caughtForms, data.shinyForms, data.shinySpecies) { dexCounts(data, rows) }
    val text = view.search.trim().lowercase().removePrefix("#")
    val shown = remember(rows, states, text, view.filter) {
        rows.filter { (number, s) ->
            val state = states.getValue(s.id)
            val byFilter = when (view.filter) {
                DexFilter.ALL -> true
                DexFilter.CAUGHT -> state.caught
                DexFilter.MISSING -> !state.caught
            }
            byFilter && (text.isEmpty() || dexNumber(number).removePrefix("#").contains(text) || (state != DexState.UNKNOWN && s.name.lowercase().contains(text)))
        }
    }
    val grid = rememberLazyGridState()
    val reveal = rememberPullReveal(grid, keepOpen = { view.search.isNotBlank() || view.filter != DexFilter.ALL }, onClose = { change(view.copy(search = "", filter = DexFilter.ALL)) })
    Column(Modifier.fillMaxSize().pullReveal(reveal)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.Page)) {
            PullRevealSlot(reveal, model.stillMotion()) {
                PixelField(
                    view.search, { change(view.copy(search = it.take(20))) }, Modifier.fillMaxWidth(), singleLine = true,
                    label = "Search by name or number",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    DexFilter.entries.forEach { f -> TabButton(f.label, f == view.filter, { change(view.copy(filter = f)) }, Modifier) }
                }
            }
        }
        LazyVerticalGrid(
            GridCells.Fixed(DEX_ACROSS), Modifier.weight(1f).fillMaxWidth(), state = grid,
            contentPadding = PaddingValues(horizontal = Spacing.Page, vertical = Spacing.L),
            horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
            verticalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth().padding(bottom = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    if (LocalDensity.current.fontScale > LARGE_TEXT) DexRegionKey(model, view, change = change)
                    var totals by rememberSaveable { mutableStateOf(false) }
                    Row(
                        Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).quietClickable(onClickLabel = if (totals) "Hide totals" else "Show totals") { totals = !totals },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        Box(Modifier.weight(1f)) { DexBar("Every Pokémon", counts.species, counts.speciesAll, Pixel.Blue) }
                        Glyph(if (totals) "chevron-up" else "chevron-down", Pixel.InkSoft, size = 18.dp)
                    }
                    if (totals) {
                        DexBar("Every form", counts.forms, counts.formsAll, Pixel.Blue)
                        DexBar("Every shiny form", counts.shinyForms, counts.formsAll, Pixel.Gold)
                        VariantsProgress(player.pokemon)
                    }
                }
            }
            if (shown.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                when {
                    text.isNotEmpty() -> EmptyState("Nothing matches", action = "Clear the search" to { change(view.copy(search = "")) })
                    view.filter == DexFilter.CAUGHT -> EmptyState("None caught here yet", action = model.focusAction(view.region?.takeIf { it.isModule }?.let { Module.valueOf(it.name) } ?: model.module))
                    else -> EmptyState("All caught!", action = "Show them all" to { change(view.copy(filter = DexFilter.ALL)) })
                }
            }
            items(shown, key = { (_, s) -> s.id }) { (number, s) ->
                val state = states.getValue(s.id)
                val isShiny = s.id in data.shinySpecies
                Column(
                    Modifier.fillMaxWidth().background(Pixel.Panel, PixelShape)
                        .quietClickable(enabled = state != DexState.UNKNOWN, onClickLabel = "Open entry") { open(s.id) }
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Number $number, ${if (state == DexState.UNKNOWN) "Unknown" else s.name}, ${state.label}" + if (isShiny) ", shiny found" else ""
                        }
                        .padding(vertical = Spacing.XS),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
                ) {
                    Sprite(Dex.defaultForm(s.id).id, false, "", size = Sizes.SpriteS, silhouette = if (state.caught) null else Pixel.InkSoft.copy(alpha = 0.35f))
                    Text(dexNumber(number).removePrefix("#"), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                        DexMark(state.caught)
                        DexMark(isShiny)
                    }
                }
            }
        }
    }
}

@Composable
private fun VariantsProgress(owned: List<OwnedPokemon>) {
    val have = remember(owned) { CosmeticForms.held(owned).size }
    val all = CosmeticForms.total
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Text("Variants: $have of $all collected", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (have == all) Glyph("star", Pixel.Gold, size = 18.dp, description = "Every variant collected")
    }
}

private fun tenths(value: Int, unit: String) = "${value / 10}.${value % 10} $unit"

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun DexEntryScreen(model: AppModel, rows: List<Pair<Int, SpeciesInfo>>, id: Int, open: (Int) -> Unit, back: () -> Unit) {
    BackHandler(enabled = true, onBack = back)
    val s = Dex.species(id)
    var picked by remember(id) { mutableStateOf<Int?>(null) }
    var shinyView by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(DexTab.ABOUT) }
    val form = picked?.let { p -> Dex.formsOf(id).firstOrNull { it.id == p } } ?: Dex.defaultForm(id)
    val shiny = shinyView && FormDex.shiny(model.data, form)
    val state = DexState.of(model.data, id)
    val number = rows.firstOrNull { it.second.id == id }?.first ?: id
    val found = rows.map { it.second.id }.filter { DexState.of(model.data, it) != DexState.UNKNOWN }
    val at = found.indexOf(id)

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("${dexNumber(number)} ${s.name}", subtitle = if (state.caught) s.genus else state.label, onBack = back)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame(),
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box {
                if (state.caught) SceneStage(BuddyScene.of(form.types), 232.dp) {
                    AnimatedSprite(
                        form.id, shiny, form.name,
                        Modifier.align(Alignment.TopCenter).padding(top = Spacing.M).quietClickable(onClickLabel = "Hear its cry") { model.cry(id) },
                        size = 160.dp, animate = !model.stillMotion(), featured = true, scene = true,
                        cosmetic = dexHeaderLook(model.data.player.pokemon, model.data.player.buddyId, id, form.id, shiny),
                    )
                    Row(Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.M), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        form.types.forEach { TypePlate(it, width = 84.dp) }
                    }
                } else Stage("bw08", 232.dp) {
                    Sprite(form.id, false, s.name, Modifier.align(Alignment.Center), size = 160.dp, silhouette = Pixel.Shade, featured = true)
                }
                if (at >= 0 && found.size > 1) OnBand(Color.Black) {
                    PixelIconButton("arrow-left", "Previous", { open(found[at - 1]) }, enabled = at > 0, modifier = Modifier.align(Alignment.CenterStart).padding(start = Spacing.XS))
                    PixelIconButton("arrow-right", "Next", { open(found[at + 1]) }, enabled = at < found.size - 1, modifier = Modifier.align(Alignment.CenterEnd).padding(end = Spacing.XS))
                }
            }

            if (state.caught) {
                val tabs = DexTab.entries.filter { it != DexTab.EVOLUTION || Dex.lineEvolutions(id).isNotEmpty() }
                val current = tab.takeIf { it in tabs } ?: DexTab.ABOUT
                PageTabs(tabs, current, { it.label }) { tab = it }
                when (current) {
                    DexTab.ABOUT -> {
                        FormsBox(model, id, form.id, shinyView, { shinyView = it }) { picked = it }
                        VariantsBox(model, id, shinyView)
                        CaughtAbout(s, form, dexHeaderLook(model.data.player.pokemon, model.data.player.buddyId, id, form.id, shinyView))
                    }
                    DexTab.STATS -> CaughtStats(form)
                    DexTab.EVOLUTION -> CaughtLine(model, id, open)
                }
            } else if (state != DexState.UNKNOWN) LocationBox(id)
        }
    }
}

internal fun dexHeaderLook(owned: List<OwnedPokemon>, buddyId: String?, speciesId: Int, formId: Int, shiny: Boolean): String? {
    val here = owned.filter { it.speciesId == speciesId && it.shownForm.id == formId && (!shiny || it.isShiny) }
    val buddy = here.firstOrNull { it.id == buddyId }
    return if (buddy != null) CosmeticForms.artKey(buddy) else here.firstNotNullOfOrNull { CosmeticForms.artKey(it) }
}

@Composable
private fun FormsBox(model: AppModel, speciesId: Int, shownId: Int, shiny: Boolean, setShiny: (Boolean) -> Unit, pick: (Int) -> Unit) {
    val forms = Dex.formsOf(speciesId)
    val counted = forms.filter { FormDex.counts(it) }
    val owned = remember(model.data.player.pokemon) { FormDex.ownedSets(model.data.player.pokemon) }
    if (forms.size == 1) {
        GroupBox { ToggleRow("Shiny", shiny, detail = if (FormDex.shiny(model.data, forms.single(), owned)) null else "Not caught yet", onChange = setShiny) }
        return
    }
    GroupBox("Forms") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (counted.size > 1) Text("${counted.count { FormDex.caught(model.data, it, owned) }} of ${counted.size} caught", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                TabButton("Regular", !shiny, { setShiny(false) }, Modifier)
                TabButton("Shiny", shiny, { setShiny(true) }, Modifier)
            }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                forms.forEach { f ->
                    val caught = FormDex.caught(model.data, f, owned)
                    val found = if (shiny) FormDex.shiny(model.data, f, owned) else caught
                    val canHave = FormDex.counts(f)
                    val name = if (caught) f.name else "???"
                    val shape = PixelShape
                    Column(
                        Modifier.size(width = 92.dp, height = 104.dp).clip(shape).background(Pixel.Panel)
                            .border(Sizes.Line, if (f.id == shownId && caught) Pixel.Blue else Pixel.Border, shape)
                            .quietClickable(enabled = caught, onClickLabel = "Show this form") { pick(f.id) }
                            .alpha(if (canHave) 1f else 0.45f)
                            .semantics(mergeDescendants = true) {
                                contentDescription = (if (caught) f.name else "Unknown form") + ", " +
                                    (if (!canHave) "not in PokéLife yet" else if (found) "caught" else "not caught yet") + if (shiny) ", shiny" else ""
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Sprite(f.id, shiny && found, name, size = 64.dp, silhouette = if (found) null else Color.Black)
                        Text(
                            name, Modifier.padding(horizontal = Spacing.XS),
                            style = MaterialTheme.typography.labelMedium, color = if (found) Pixel.Ink else Pixel.InkSoft,
                            maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VariantsBox(model: AppModel, speciesId: Int, shiny: Boolean) {
    val variants = CosmeticForms.variants(speciesId)
    if (variants.isEmpty()) return
    val owned = model.data.player.pokemon
    val held = remember(owned) { CosmeticForms.held(owned) }
    val heldShiny = remember(owned) { CosmeticForms.held(owned.filter { it.isShiny }) }
    val all = listOf<String?>(null) + variants
    val formId = Dex.defaultForm(speciesId).id
    GroupBox("Variants") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("${all.count { (speciesId to it) in held }} of ${all.size} collected", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                all.forEach { v ->
                    val caught = (speciesId to v) in held
                    val found = if (shiny) (speciesId to v) in heldShiny else caught
                    val name = if (caught) CosmeticForms.label(speciesId, v) else "???"
                    val shape = PixelShape
                    Column(
                        Modifier.size(width = 80.dp, height = 92.dp).clip(shape).background(Pixel.Panel).border(Sizes.Line, Pixel.Border, shape)
                            .semantics(mergeDescendants = true) {
                                contentDescription = (if (caught) CosmeticForms.label(speciesId, v) else "Unknown variant") + ", " + (if (found) "collected" else "not collected yet") + if (shiny) ", shiny" else ""
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Sprite(
                            formId, shiny && found, name, size = 56.dp, silhouette = if (found) null else Color.Black,
                            cosmetic = v?.let { CosmeticForms.artKey(speciesId, it) },
                        )
                        Text(
                            name, Modifier.padding(horizontal = Spacing.XS),
                            style = MaterialTheme.typography.labelMedium, color = if (found) Pixel.Ink else Pixel.InkSoft,
                            maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CaughtAbout(s: SpeciesInfo, form: FormInfo, cosmetic: String?) {
    val id = s.id
    GroupBox {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(s.genus, style = MaterialTheme.typography.titleMedium)
            Text("Height ${tenths(s.heightDm, "m")}, weight ${tenths(s.weightHg, "kg")}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text(Dex.entry(id), style = MaterialTheme.typography.bodyLarge)
        }
    }
    LocationBox(id)
    val credit by produceState<String?>(null, form.id, cosmetic) {
        val sprite = spriteCredit(form.id, cosmetic)
        val portrait = portraitCredit(form.id, cosmetic)
        value = when {
            sprite != null && sprite == portrait -> "Sprite and portrait by $sprite"
            else -> listOfNotNull(sprite?.let { "Sprite by $it" }, portrait?.let { "portrait by $it" }).joinToString(", ").ifEmpty { null }?.replaceFirstChar { it.uppercase() }
        }
    }
    credit?.let { CreditLine(it) }
}

@Composable
private fun CaughtStats(form: FormInfo) {
    GroupBox("Abilities") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(
                (form.abilities + listOfNotNull(form.hiddenAbility?.let { "$it (hidden)" })).joinToString(", "),
                style = MaterialTheme.typography.bodyLarge,
            )
            PixelTitle("Base stats")
            val base = form.stats
            listOf(base.hp, base.attack, base.defense, base.spAttack, base.spDefense, base.speed).forEachIndexed { i, v ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(statNames[i], Modifier.size(width = 84.dp, height = 24.dp), style = MaterialTheme.typography.bodyMedium)
                    Box(Modifier.weight(1f)) { PixelBar(v / 200f, color = if (i == 0) Pixel.Green else Pixel.Tone) }
                    Text("$v", Modifier.size(width = 44.dp, height = 24.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
                }
            }
            Text("Total ${base.total}", Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun CaughtLine(model: AppModel, id: Int, open: (Int) -> Unit) {
    val line = Dex.lineEvolutions(id)
    if (line.isNotEmpty()) GroupBox("Evolution") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            line.forEach { e ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    LineMember(model, e.from, current = e.from == id, open)
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("▸", style = MaterialTheme.typography.titleMedium, color = Pixel.InkSoft)
                        Text(EvolutionRules.howTo(e), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, textAlign = TextAlign.Center)
                    }
                    LineMember(model, e.to, current = e.to == id, open)
                }
            }
        }
    }
}

@Composable
private fun LocationBox(speciesId: Int) {
    val spots = remember(speciesId) { DexLocations.of(speciesId) }
    if (spots.isEmpty()) return
    GroupBox("Where to find") {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            spots.forEach { spot ->
                Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    Text(spot.place, style = MaterialTheme.typography.titleMedium)
                    Text(spot.how, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
            }
        }
    }
}

@Composable
private fun LineMember(model: AppModel, speciesId: Int, current: Boolean, open: (Int) -> Unit) {
    val state = DexState.of(model.data, speciesId)
    val name = if (state == DexState.UNKNOWN) "???" else Dex.species(speciesId).name
    Column(
        Modifier.size(width = 92.dp, height = 76.dp).clip(PixelShape)
            .background(if (current) Pixel.Shade else Pixel.Panel)
            .quietClickable(enabled = !current && state != DexState.UNKNOWN, onClickLabel = "Open entry") { open(speciesId) }
            .semantics(mergeDescendants = true) { contentDescription = name },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Sprite(Dex.defaultForm(speciesId).id, false, name, size = 52.dp, silhouette = if (state.caught) null else Pixel.InkSoft.copy(alpha = 0.35f))
        Text(name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun CreditLine(credit: String) {
    Text(
        "$credit, PMD SpriteCollab (CC\u00A0BY\u2060-\u2060NC\u00A04.0)", Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyMedium,
        color = Pixel.InkSoft, textAlign = TextAlign.Center,
    )
}
