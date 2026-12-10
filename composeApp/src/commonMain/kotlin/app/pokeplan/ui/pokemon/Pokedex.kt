package app.pokeplan.ui.pokemon

import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.Place
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import app.pokeplan.ui.ItemIcon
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
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.PullRevealSlot
import app.pokeplan.ui.screens.pullReveal
import app.pokeplan.ui.screens.rememberPullReveal
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.label

private val generations = listOf(
    "Gen 1" to 1..151, "Gen 2" to 152..251, "Gen 3" to 252..386, "Gen 4" to 387..493, "Gen 5" to 494..649,
    "Gen 6" to 650..721, "Gen 7" to 722..809, "Gen 8" to 810..905, "Gen 9" to 906..1025,
)

internal enum class DexFilter(val label: String) { ALL("All"), CAUGHT("Caught"), MISSING("Not caught") }

internal data class DexView(val region: Region = Region.PLAN, val national: Boolean = false, val generation: Int = 0, val filter: DexFilter = DexFilter.ALL, val search: String = "") {
    fun rows(): List<Pair<Int, SpeciesInfo>> =
        if (national) Dex.species.filter { it.id in generations[generation].second }.map { it.id to it }
        else Dex.regionDex(region).mapIndexed { i, s -> (i + 1) to s }

    val title: String get() = if (national) "National Dex, ${generations[generation].first}" else region.label
}

private fun dexNumber(n: Int) = "#" + n.toString().padStart(3, '0')

@Composable
internal fun PokedexView(model: AppModel, view: DexView, change: (DexView) -> Unit, open: (Int) -> Unit) {
    val player = model.data.player
    val regions = TrainerRank.unlockedRegions(player.trainerPoints)
    val rows = remember(view.region, view.national, view.generation) { view.rows() }
    // The state of every species, built from the player's lists once: DexState.of scans the owned Pokémon, so asking it per
    // row on every keystroke was O(rows x owned).
    val states = remember(rows, player.pokemon, player.caught, model.data.seenSpecies) {
        rows.associate { (_, s) -> s.id to DexState.of(model.data, s.id) }
    }
    val caught = states.values.count { it.caught }
    val text = view.search.trim().lowercase().removePrefix("#")
    val shown = remember(rows, states, text, view.filter) {
        rows.filter { (number, s) ->
            val state = states.getValue(s.id)
            val byFilter = when (view.filter) {
                DexFilter.ALL -> true
                DexFilter.CAUGHT -> state.caught
                DexFilter.MISSING -> !state.caught
            }
            // A species not found yet matches by number only: its name would give it away.
            byFilter && (text.isEmpty() || dexNumber(number).removePrefix("#").contains(text) || (state != DexState.UNKNOWN && s.name.lowercase().contains(text)))
        }
    }
    // The index is a lazy list with no ScrollState: a state that never moves stands in, so the pull opens when the list is at its top.
    val reveal = rememberPullReveal(rememberScrollState(), keepOpen = { view.search.isNotBlank() || view.filter != DexFilter.ALL }, onClose = { change(view.copy(search = "", filter = DexFilter.ALL)) })
    Column(Modifier.fillMaxSize().pullReveal(reveal)) {
        Column(
            Modifier.fillMaxWidth().pageFrame(),
            verticalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            // The National Dex is the null entry; a region is itself.
            PixelDropdown(
                listOf<Region?>(null) + regions, if (view.national) null else view.region,
                { it?.label ?: "National" },
                { r -> change(if (r == null) view.copy(national = true) else view.copy(national = false, region = r)) },
                Modifier.fillMaxWidth(),
            )
            if (view.national) PixelDropdown(
                generations.indices.toList(), view.generation,
                { i -> if (i == null) "" else generations[i].first },
                { i -> if (i != null) change(view.copy(generation = i)) },
                Modifier.fillMaxWidth(),
            )
            TextBox {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    Text("${view.title}: $caught of ${rows.size} caught", style = MaterialTheme.typography.titleMedium)
                    PixelBar(caught.toFloat() / rows.size.coerceAtLeast(1), color = if (caught == rows.size) Pixel.Warning else Pixel.Red)
                }
            }
            VariantsProgress(player.pokemon)
            PullRevealSlot(reveal, model.data.settings.reduceMotion) {
                PixelField(
                    view.search, { change(view.copy(search = it.take(20))) }, Modifier.fillMaxWidth(), singleLine = true,
                    label = "Search by name or number",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    DexFilter.entries.forEach { f -> TabButton(f.label, f == view.filter, { change(view.copy(filter = f)) }, Modifier) }
                }
            }
        }
        if (shown.isEmpty()) {
            when {
                text.isNotEmpty() -> EmptyState("Nothing matches", action = "Clear the search" to { change(view.copy(search = "")) })
                view.filter == DexFilter.CAUGHT -> EmptyState("None caught here yet", action = "Start a focus session" to { model.open(Place.FOCUS, true) })
                else -> EmptyState("All caught!", action = "Show them all" to { change(view.copy(filter = DexFilter.entries.first())) })
            }
        } else {
            // An index, not a wall of cards: number, sprite, name and one quiet line per row, with a hairline between rows.
            // A lazy list: only the rows on screen are composed and only their sprites are read.
            val shape = PixelShape
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.Page).clip(shape)
                    .background(Pixel.Panel, shape).border(Sizes.Hairline, Pixel.Border, shape),
            ) {
                itemsIndexed(shown, key = { _, (_, s) -> s.id }) { i, (number, s) ->
                    val state = states.getValue(s.id)
                    // A seen species is named; one not found yet stays a mystery, so its name would give it away.
                    val name = if (state == DexState.UNKNOWN) "???" else s.name
                    val isShiny = s.id in model.data.shinySpecies
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Pixel.Border))
                    Row(
                        Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp)
                            .quietClickable(enabled = state != DexState.UNKNOWN, onClickLabel = "Open entry") { open(s.id) }
                            .semantics(mergeDescendants = true) {
                                contentDescription = "Number $number, ${if (state == DexState.UNKNOWN) "Unknown" else s.name}, ${state.label}" + if (isShiny) ", shiny found" else ""
                            }
                            .padding(horizontal = Spacing.S, vertical = Spacing.XS),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        Text(dexNumber(number), Modifier.widthIn(min = 52.dp), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
                        // Species not caught yet show as a grey shape: the real sprite, tinted.
                        Sprite(Dex.defaultForm(s.id).id, false, "", size = Spacing.Target, silhouette = if (state.caught) null else Pixel.Shade)
                        Column(Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (state == DexState.UNKNOWN) Pixel.InkSoft else Pixel.Ink)
                            // Words, not just the sprite's colour, tell the states apart.
                            Text(if (state == DexState.UNKNOWN) "Not found yet" else state.label, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1)
                        }
                        if (isShiny) Glyph("star", Pixel.Warning, size = 18.dp, description = "Shiny")
                        if (state == DexState.OWNED) ItemIcon("poke-ball", size = 20.dp, description = null)
                    }
                }
            }
        }
    }
}

/** The side collection's bar (docs/pokelife/FEATURES/POKEMON_ECOSYSTEM.md 3.3.2): every cosmetic variant the player owns, of all there are. */
@Composable
private fun VariantsProgress(owned: List<app.pokeplan.core.pokemon.OwnedPokemon>) {
    val have = remember(owned) { CosmeticForms.held(owned).size }
    val all = CosmeticForms.total
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text("Variants: $have of $all collected", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (have == all) Glyph("star", Pixel.Warning, size = 18.dp, description = "Every variant collected")
            }
            PixelBar(have.toFloat() / all.coerceAtLeast(1), color = if (have == all) Pixel.Warning else Pixel.Red)
        }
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
    val form = picked?.let { p -> Dex.formsOf(id).firstOrNull { it.id == p } } ?: Dex.defaultForm(id)
    val shiny = shinyView && FormDex.shiny(model.data, form)
    val state = DexState.of(model.data, id)
    val number = rows.firstOrNull { it.second.id == id }?.first ?: id
    val found = rows.map { it.second.id }.filter { DexState.of(model.data, it) != DexState.UNKNOWN }
    val at = found.indexOf(id)

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("${dexNumber(number)} ${s.name}", subtitle = if (state.caught) s.genus else state.label, icon = "great-ball", onBack = back)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame(),
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.caught) SceneStage(BuddyScene.of(form.types), 232.dp) {
                AnimatedSprite(
                    form.id, shiny, form.name,
                    Modifier.align(Alignment.TopCenter).padding(top = Spacing.M).quietClickable(onClickLabel = "Hear its cry") { model.cry(id) },
                    size = 160.dp, animate = !model.data.settings.reduceMotion,
                )
                Row(Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.M), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    form.types.forEach { TypePlate(it, width = 84.dp) }
                }
            } else Stage("bw08", 232.dp) {
                Sprite(form.id, false, s.name, Modifier.align(Alignment.Center), size = 160.dp, silhouette = Pixel.Shade)
            }
            if (at >= 0 && found.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                PixelIconButton("arrow-left", "Previous", { open(found[at - 1]) }, Pixel.InkSoft, enabled = at > 0)
                PixelIconButton("arrow-right", "Next", { open(found[at + 1]) }, Pixel.InkSoft, enabled = at < found.size - 1)
            }

            if (state.caught) {
                FormsBox(model, id, form.id, shinyView, { shinyView = it }) { picked = it }
                VariantsBox(model, id, shinyView)
                CaughtEntry(model, s, form, open)
            } else if (state != DexState.UNKNOWN) LocationBox(id)
        }
    }
}

@Composable
private fun FormsBox(model: AppModel, speciesId: Int, shownId: Int, shiny: Boolean, setShiny: (Boolean) -> Unit, pick: (Int) -> Unit) {
    val forms = Dex.formsOf(speciesId)
    val counted = forms.filter { FormDex.counts(it) }
    val owned = remember(model.data.player.pokemon) { FormDex.ownedSets(model.data.player.pokemon) }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle(if (forms.size == 1) "Form" else "Forms")
            if (counted.size > 1) Text("${counted.count { FormDex.caught(model.data, it, owned) }} of ${counted.size} caught", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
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
                            .border(Sizes.Line, if (f.id == shownId && caught) Pixel.Red else Pixel.Border, shape)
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

/** A species' cosmetic variants, plain form first: each one owned, or a shape until it is (3.3.2). */
@Composable
private fun VariantsBox(model: AppModel, speciesId: Int, shiny: Boolean) {
    val variants = CosmeticForms.variants(speciesId)
    if (variants.isEmpty()) return
    val owned = model.data.player.pokemon
    val held = remember(owned) { CosmeticForms.held(owned) }
    val heldShiny = remember(owned) { CosmeticForms.held(owned.filter { it.isShiny }) }
    val all = listOf<String?>(null) + variants
    val formId = Dex.defaultForm(speciesId).id
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Variants")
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
private fun CaughtEntry(model: AppModel, s: SpeciesInfo, form: FormInfo, open: (Int) -> Unit) {
    val id = s.id
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(s.genus, style = MaterialTheme.typography.titleMedium)
            Text("Height ${tenths(s.heightDm, "m")}, weight ${tenths(s.weightHg, "kg")}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text(Dex.entry(id), style = MaterialTheme.typography.bodyLarge)
        }
    }
    LocationBox(id)
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Abilities")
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
    val line = Dex.lineEvolutions(id)
    if (line.isNotEmpty()) TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Evolution")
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
    val credit by produceState<String?>(null, form.id) {
        val sprite = spriteCredit(form.id)
        val portrait = portraitCredit(form.id)
        value = when {
            sprite != null && sprite == portrait -> "Sprite and portrait by $sprite"
            else -> listOfNotNull(sprite?.let { "Sprite by $it" }, portrait?.let { "portrait by $it" }).joinToString(", ").ifEmpty { null }?.replaceFirstChar { it.uppercase() }
        }
    }
    credit?.let { CreditLine(it) }
}

/** Where to find the species: its egg region, the WORLD floors it is wild on, its rescue and its legend quest. */
@Composable
private fun LocationBox(speciesId: Int) {
    val spots = remember(speciesId) { DexLocations.of(speciesId) }
    if (spots.isEmpty()) return
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Where to find")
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
        Sprite(Dex.defaultForm(speciesId).id, false, name, size = 52.dp, silhouette = if (state.caught) null else Pixel.Shade)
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
