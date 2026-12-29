package app.pokeplan.ui.pokemon

import app.pokeplan.ui.screens.Rule
import app.pokeplan.app.transferQuote
import app.pokeplan.ui.world.FactRow
import app.pokeplan.world.SpeciesResearch
import app.pokeplan.world.Growth
import app.pokeplan.app.rename
import kotlinx.coroutines.delay
import app.pokeplan.ui.Emotion
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.titleCased
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import app.pokeplan.ui.screens.PageTabs
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.app.Origin
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.theme.GlyphKey
import app.pokeplan.ui.theme.LocalOpenSections
import app.pokeplan.ui.theme.typeWash
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.CompositionLocalProvider
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.EvolutionRules
import app.pokeplan.core.pokemon.BondStyle
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.Stat
import app.pokeplan.core.pokemon.CandyRules
import app.pokeplan.core.pokemon.ItemGuides
import app.pokeplan.core.pokemon.ItemUseKind
import app.pokeplan.core.pokemon.Guardians
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Moveset
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.reward.Feature
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.BackHandler
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.hasPortrait
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.SpriteAction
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
import app.pokeplan.app.candiesNeeded
import app.pokeplan.app.undoItemUse
import app.pokeplan.app.evolutionOptions
import app.pokeplan.app.isFavorite
import app.pokeplan.app.placeOf
import app.pokeplan.app.sendToPc
import app.pokeplan.app.setBaseLead
import app.pokeplan.app.setBuddy
import app.pokeplan.app.setCareLead
import app.pokeplan.app.setHealLead
import app.pokeplan.app.setInParty
import app.pokeplan.app.setLinkLead
import app.pokeplan.app.setMintLead
import app.pokeplan.app.setMoves
import app.pokeplan.app.setPlanLead
import app.pokeplan.app.toggleBattleBox
import app.pokeplan.app.toggleFavorite
import app.pokeplan.app.transfer
import app.pokeplan.app.transferBlock
import app.pokeplan.app.undoFeed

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
    val how = when (origin.how) {
        Origin.How.FIELD_EGG -> "Found with the Poké Radar"
        Origin.How.LEDGER_EGG -> "Drawn by Gimmighoul coins"
        Origin.How.HABITAT_EGG -> "Visited your Secret Base"
        else -> origin.how.label
    }
    return how + (origin.region?.takeIf { egg }?.let { " in the ${it.label}" } ?: "")
}

@Composable
private fun DetailBox(title: String, content: @Composable () -> Unit) = TextBox {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        app.pokeplan.ui.theme.PixelTitle(title, Modifier.semantics { heading() })
        content()
    }
}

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

@Composable
internal fun GroupLabel(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = Pixel.InkSoft)
}

private const val MOOD_MILLIS = 2_500L

private enum class DetailTab(val label: String) { GROWTH("Growth"), STATS("Stats"), MOVES("Moves"), ABOUT("About") }

private enum class Sheet(val title: String) { MENU("Menu"), MOVES("Change moves"), HELD("Held item"), LEVEL("Level up"), ITEM("Use item"), EVOLVE("Evolve");

    val picker get() = this == MOVES || this == HELD
}

@Composable
internal fun PokemonDetail(model: AppModel, p: OwnedPokemon, back: () -> Unit) {
    var sheet by remember(p.id) { mutableStateOf<Sheet?>(null) }
    BackHandler(enabled = true, onBack = back)
    BackHandler(enabled = sheet != null) { sheet = if (sheet?.picker == true) Sheet.MENU else null }
    DetailPage(model, p, back, sheet) { sheet = it }
}

@Composable
private fun DetailPage(model: AppModel, p: OwnedPokemon, back: () -> Unit, sheet: Sheet?, show: (Sheet?) -> Unit) {
    val store = model.store
    var spin by remember(p.id) { mutableStateOf(false) }
    var spinKey by remember(p.id) { mutableIntStateOf(0) }
    var shownLevel by remember(p.id) { mutableIntStateOf(p.level) }
    val still = model.stillMotion()
    var mood by remember(p.id) { mutableStateOf(Emotion.NORMAL) }
    var seen by remember(p.id) { mutableStateOf(Triple(p.level, p.candyProgress, p.shownForm.id)) }
    LaunchedEffect(p.level, p.candyProgress, p.shownForm.id) {
        val (level, candy, form) = seen
        seen = Triple(p.level, p.candyProgress, p.shownForm.id)
        mood = when {
            p.level > level || p.shownForm.id != form -> Emotion.JOYOUS
            p.candyProgress > candy -> Emotion.HAPPY
            else -> return@LaunchedEffect
        }
        delay(MOOD_MILLIS)
        mood = Emotion.NORMAL
    }
    LaunchedEffect(p.level) {
        if (p.level > shownLevel && !still) { spin = true; spinKey++ }
        shownLevel = p.level
    }
    val evolves = store.sees(Feature.EVOLUTION)
    val options = if (evolves) store.evolutionOptions(p.id) else emptyList()
    val items = usableItems(model, p)
    val ready = options.filter { it.available }

    Column(Modifier.fillMaxSize().background(Pixel.Paper)) {
        ScreenHeader(
            p.nickname, subtitle = model.data.world.honours[p.id]?.title?.ifEmpty { null }, onBack = back,
            trailing = { GlyphKey("menu", "Menu", { show(Sheet.MENU) }) },
        )
        TextBox(Modifier.padding(start = Spacing.Page, end = Spacing.Page, top = Spacing.L)) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Row(
                    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.L, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val portrait by produceState(false, p.shownForm.id, p.isShiny, p.heldItem, p.cosmeticForm) { value = hasPortrait(p.shownForm.id, p.isShiny, CosmeticForms.artKey(p)) }
                    if (portrait) Portrait(p.shownForm.id, p.isShiny, "${p.nickname}'s portrait", emotion = mood, size = 96.dp, cosmetic = CosmeticForms.artKey(p))
                    AnimatedSprite(
                        p.shownForm.id, p.isShiny, p.nickname,
                        Modifier.quietClickable(onClickLabel = "Hear ${p.nickname}") { model.cry(p) },
                        size = 96.dp, animate = !model.stillMotion(),
                        action = if (spin) SpriteAction.ROTATE else SpriteAction.IDLE, actionKey = spinKey, onActionDone = { spin = false }, cosmetic = CosmeticForms.artKey(p),
                    )
                }
                Summary(model, p)
            }
        }
        val tabs = DetailTab.entries.filter { it != DetailTab.STATS || store.sees(Feature.STATS_DETAIL) }
        var picked by rememberSaveable(p.id) { mutableStateOf(DetailTab.GROWTH) }
        val tab = picked.takeIf { it in tabs } ?: DetailTab.GROWTH
        PageTabs(tabs, tab, { it.label }, app.pokeplan.ui.screens.TabsUnderHeader) { picked = it }
        Column(
            Modifier.weight(1f).verticalScroll(key(tab) { rememberScrollState() }).padding(horizontal = Spacing.Page, vertical = Spacing.L),
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
        ) {
            when (tab) {
                DetailTab.GROWTH -> TextBox { Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) { Growth(model, p, options, evolves) } }
                DetailTab.STATS -> TextBox {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                        StatTable(p)
                        Fact(FactData("Best stat", bestStats(p)), Modifier.fillMaxWidth())
                    }
                }
                DetailTab.MOVES -> TextBox {
                    val mastered = Growth.mastered(model.data.world.growth[p.id], p)
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) { p.activeMoves.forEach { MoveStrip(it, it.identifier in mastered) } }
                }
                DetailTab.ABOUT -> {
                    TextBox { Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) { About(model, p) } }
                    if ((!Guardians.canBe(p) || p.heldItem != null) && store.sees(Feature.HELD_ITEMS)) DetailBox("Party help") {
                        PokemonPerks(p, eggs = listOf(PartyIds.CARE, PartyIds.HEAL, PartyIds.MINT, PartyIds.BASE, PartyIds.LINK).none { id -> model.data.player.partyOf(id).any { it.id == p.id } })
                    }
                    if (!Guardians.canBe(p) && model.data.world.discovered.isNotEmpty()) DetailBox("Research") {
                        Column { SpeciesResearch.of(p.speciesId, model.data.world, model.data.player.pokemon).forEach { FactRow(it.label, if (it.done) "Done" else "Not yet") } }
                    }
                }
            }
        }
        PageFoot {
            PixelButton("Level up", { show(Sheet.LEVEL) }, Modifier.weight(1f), enabled = p.canFeed, main = ready.isEmpty(), maxLines = 2)
            if (store.sees(Feature.BAG)) PixelButton("Use item", { show(Sheet.ITEM) }, Modifier.weight(1f), Pixel.InkSoft, enabled = items.isNotEmpty(), maxLines = 2)
            if (evolves) PixelButton("Evolve", { show(Sheet.EVOLVE) }, Modifier.weight(1f), if (ready.isEmpty()) Pixel.InkSoft else Pixel.Gold, enabled = options.isNotEmpty(), main = ready.isNotEmpty(), maxLines = 2)
        }
    }
    val close = { show(if (sheet?.picker == true) Sheet.MENU else null) }
    if (sheet != null) NavSheet(sheet.title, close, scroll = !sheet.picker) {
        when (sheet) {
            Sheet.MENU -> CompositionLocalProvider(LocalOpenSections provides true) { DetailMenu(model, p, back, { show(Sheet.MOVES) }, { show(Sheet.HELD) }) }
            Sheet.MOVES -> MovePicker(model, p, close)
            Sheet.HELD -> HeldItemPicker(model, p, close)
            Sheet.LEVEL -> LevelUp(model, p, ready, { show(Sheet.EVOLVE) }, close)
            Sheet.ITEM -> UseItems(model, p, items, close)
            Sheet.EVOLVE -> EvolutionChoices(model, p, options, close)
        }
    }
}

@Composable
private fun Summary(model: AppModel, p: OwnedPokemon) {
    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Lv. ${p.level}", Modifier.align(Alignment.CenterVertically), style = MaterialTheme.typography.titleLarge)
        p.form.types.forEach { TypePlate(it, width = 84.dp) }
    }
    Text(app.pokeplan.app.Places.label(model.data, p.id), style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink)
}

@Composable
private fun Growth(model: AppModel, p: OwnedPokemon, options: List<app.pokeplan.core.pokemon.EvolutionOption>, evolves: Boolean) {
    CandyFacts(model, p)
    if (!Guardians.canBe(p)) {
        val pct = p.friendship * 100 / 255
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Friendship", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text("$pct%", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
            }
            PixelBar(p.friendship / 255f, color = Pixel.Pink, label = "Friendship $pct%")
        }
    }
    if (!evolves) return
    if (p.heldItem == Items.EVERSTONE && options.isNotEmpty()) EverstoneNote()
    options.filter { !it.available }.forEach {
        Text("${it.target.name} needs ${it.missing.joinToString()}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
    EvolutionLine(p, options)
}

@Composable
private fun EverstoneNote() = Text("Holds an Everstone: it will not evolve.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)

@Composable
private fun About(model: AppModel, p: OwnedPokemon) {
    FactGrid(buildList {
        add(FactData("Dex", "No. ${p.speciesId.toString().padStart(4, '0')}"))
        add(FactData("Species", p.species.name))
        add(FactData("Ability", p.ability))
        p.gender?.let { add(FactData("Gender", it.titleCased)) }
        if (p.isShiny) add(FactData("Colour", "Shiny"))
        add(FactData("Nature", p.nature.titleCased, natureEffect(p), wide = true, noteBeside = true))
    })
    OriginLine(model, p)
}

@Composable
private fun StatTable(p: OwnedPokemon) {
    var numbers by remember(p.id) { mutableStateOf(false) }
    val values = p.stats.values
    val born = p.ivs.values
    val top = values.max().coerceAtLeast(1)
    val soft = MaterialTheme.typography.bodyMedium
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Spacing.Target).quietClickable(onClickLabel = if (numbers) "Hide numbers" else "Show numbers") { numbers = !numbers },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text("Stat", style = soft, color = Pixel.InkSoft)
            Text(if (numbers) "Born with, of 31" else "Born with: ${judge(born.sum())}", Modifier.weight(1f), style = soft, color = Pixel.InkSoft, textAlign = TextAlign.End)
        }
        Stat.entries.forEachIndexed { i, stat ->
            val raised = stat == p.nature.raised
            val lowered = stat == p.nature.lowered
            val mark = if (raised) " ▲" else if (lowered) " ▼" else ""
            val spoken = statNames[i] + " ${values[i]}" + (if (raised) ", raised by its nature" else if (lowered) ", lowered by its nature" else "") +
                if (numbers) ", born with ${born[i]} of 31" else ""
            Row(Modifier.semantics(mergeDescendants = true) { contentDescription = spoken }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(statNames[i] + mark, Modifier.widthIn(min = 92.dp), style = soft, color = if (raised) Pixel.Green else if (lowered) Pixel.InkSoft else Pixel.Ink)
                Text("${values[i]}", Modifier.widthIn(min = 44.dp), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                Box(Modifier.weight(1f)) {
                    if (numbers) PixelBar(born[i] / 31f, color = if (born[i] == 31) Pixel.Yellow else if (born[i] >= 16) Pixel.Green else Pixel.Amber)
                    else PixelBar(values[i].toFloat() / top, color = Pixel.Blue)
                }
                if (numbers) Text("${born[i]}", Modifier.widthIn(min = 28.dp), style = soft, color = Pixel.Ink, textAlign = TextAlign.End)
            }
        }
    }
}

@Composable
private fun MoveStrip(m: app.pokeplan.core.dex.MoveInfo, mastered: Boolean) {
    Row(
        Modifier.fillMaxWidth().background(typeWash(m.type), PixelShape).heightIn(min = Spacing.Target).padding(horizontal = Spacing.M, vertical = Spacing.S)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        TypePlate(m.type, width = 72.dp)
        Column(Modifier.weight(1f)) {
            Text(m.name, style = MaterialTheme.typography.bodyLarge, color = Pixel.PickInk)
            Text(m.category.titleCased + (m.power?.let { ", power $it" } ?: ""), style = MaterialTheme.typography.bodyMedium, color = Pixel.PickInk)
        }
        if (mastered) app.pokeplan.ui.Glyph("star", Pixel.PickInk, size = 20.dp, description = "Mastered")
    }
}

@Composable
private fun DetailMenu(model: AppModel, p: OwnedPokemon, back: () -> Unit, changeMoves: () -> Unit, pickHeldItem: () -> Unit) {
    val isGuardian = Guardians.canBe(p)
    NameBox(model, p)
    DetailBox("Moves") {
        if (p.moves.isNotEmpty()) PixelButton("Natural moves", { model.store.setMoves(p.id, emptyList()) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        PixelButton("Change moves", changeMoves, Modifier.fillMaxWidth(), Pixel.Tone, compact = true)
    }
    RoleBox(model, p, isGuardian)
    if (model.data.world.honours[p.id] != null) {
        Rule()
        HonoursBox(model, p)
    }
    if (model.store.sees(Feature.HELD_ITEMS)) DetailBox("Held item") { HeldItemKeys(model, p, pickHeldItem) }
    TransferBox(model, p, back)
}

@Composable
private fun NameBox(model: AppModel, p: OwnedPokemon) = DetailBox("Name") {
    val store = model.store
    var renaming by remember(p.id) { mutableStateOf(false) }
    var nickname by remember(p.id) { mutableStateOf(p.nickname) }
    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton("Hear cry", { model.cry(p) }, color = Pixel.InkSoft, compact = true)
        PixelButton(if (renaming) "Cancel" else "Rename", { renaming = !renaming }, color = Pixel.InkSoft, compact = true)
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

private fun moveText(m: app.pokeplan.core.dex.MoveInfo): String =
    m.name + ", " + m.category.titleCased + (m.power?.let { ", power $it" } ?: "")

@Composable
internal fun MovePicker(model: AppModel, p: OwnedPokemon, done: () -> Unit) {
    val store = model.store
    val active = p.activeMoves
    val chosen = active.map { it.identifier }
    val available = remember(p.form, p.level) { Moveset.learnable(p) }
    var replace by remember(p.id, chosen) { mutableStateOf<app.pokeplan.core.dex.MoveInfo?>(null) }
    var notice by remember(p.id, chosen) { mutableStateOf<Pair<String, String>?>(null) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Chosen ${chosen.size} / ${Moveset.MAX}", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
        PixelButton("Done", done, color = Pixel.Tone, compact = true)
    }
    if (available.isEmpty()) Text("No moves available at this level.", style = MaterialTheme.typography.bodyMedium)
    LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        items(available, key = { it.identifier }) { m ->
            val on = m.identifier in chosen
            ListRow(
                lead = { TypePlate(m.type, width = 56.dp) },
                onClick = {
                    notice = null
                    replace = null
                    when {
                        on && chosen.size == 1 -> notice = m.identifier to "Keep one move. Add another first."
                        !on && chosen.size >= Moveset.MAX -> replace = m
                        else -> {
                            val next = if (on) chosen - m.identifier else chosen + m.identifier
                            if (!store.setMoves(p.id, next)) notice = m.identifier to "Try resetting to natural moves first."
                        }
                    }
                },
                onClickLabel = if (on) "Remove ${m.name}" else "Add ${m.name}",
            ) {
                Text(moveText(m) + if (on) " (chosen)" else "", style = MaterialTheme.typography.bodyLarge, color = if (on) Pixel.Green else Pixel.Ink)
                notice?.takeIf { it.first == m.identifier }?.let { Text(it.second, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
    replace?.let { move ->
        NavSheet("Teach ${move.name}", { replace = null }) {
            Text("Which move should it replace?", style = MaterialTheme.typography.bodyLarge)
            active.forEach { old ->
                PixelButton(old.name, {
                    val next = chosen.map { if (it == old.identifier) move.identifier else it }
                    if (!store.setMoves(p.id, next)) notice = move.identifier to "Try resetting to natural moves first."
                    replace = null
                }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
            }
            PixelButton("Cancel", { replace = null }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun CandyFacts(model: AppModel, p: OwnedPokemon) {
    if (!p.canFeed) {
        Text("Max level!", style = MaterialTheme.typography.bodyLarge)
        return
    }
    val need = model.store.candiesNeeded(p)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Next level", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text("${p.candyProgress.coerceAtMost(need - 1)} of $need", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
    }
    PixelBar(p.candyProgress.toFloat() / need, color = Pixel.Blue)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        ItemIcon("rare-candy", size = Sizes.Icon, description = null)
        Text("${model.data.player.inventory[Items.RARE_CANDY]} Exp. Candies", style = MaterialTheme.typography.bodyLarge)
    }
}

private class Fed(val before: OwnedPokemon, val candies: Int, val presses: Int, val rare: Boolean = false)

@Composable
private fun LevelUp(model: AppModel, p: OwnedPokemon, ready: List<app.pokeplan.core.pokemon.EvolutionOption>, evolve: () -> Unit, close: () -> Unit) {
    var fed by remember(p.id) { mutableStateOf<Fed?>(null) }
    var refused by remember(p.id) { mutableStateOf(false) }
    var presses by remember(p.id) { mutableIntStateOf(0) }
    val last = fed
    if (last != null) FedResult(model, p, last)
    if (refused) Text("${p.nickname} has changed since, so that cannot be undone.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    if (p.canFeed || last == null) CandyFacts(model, p)
    val have = model.data.player.inventory[Items.RARE_CANDY]
    val remaining = if (p.canFeed) (model.store.candiesNeeded(p) - p.candyProgress).coerceAtLeast(1) else 0
    val feed = { count: Int ->
        val used = feedCandy(model, p, count, offerUndo = false)
        if (used > 0) {
            presses++
            fed = Fed(p, used, presses)
            refused = false
        }
    }
    if (remaining > 1) PixelButton(if (last == null) "Level up ($remaining)" else "Level up again ($remaining)", { feed(remaining) }, Modifier.fillMaxWidth(), enabled = have >= remaining, compact = true, main = ready.isEmpty())
    val rare = model.data.player.inventory[Items.LEVEL_CANDY]
    if (p.canFeed && rare > 0) PixelButton("Use a Rare Candy ($rare)", {
        if (useOn(model, Items.LEVEL_CANDY, p, offerUndo = false)) {
            presses++
            fed = Fed(p, 1, presses, rare = true)
            refused = false
        }
    }, Modifier.fillMaxWidth(), Pixel.Tone, compact = true)
    if (p.canFeed) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        val quiet = if (remaining > 1) Pixel.InkSoft else Pixel.Blue
        PixelButton("Feed 1", { feed(1) }, Modifier.weight(1f), quiet, enabled = have >= 1, compact = true)
        PixelButton("Feed 10", { feed(10) }, Modifier.weight(1f), Pixel.InkSoft, enabled = have >= 10, compact = true)
    }
    if (last == null) return
    if (ready.isNotEmpty()) PixelButton(evolveLabel(ready), evolve, Modifier.fillMaxWidth(), Pixel.Gold, compact = true, main = true, maxLines = 2)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        PixelButton("Undo", { if (if (last.rare) model.store.undoItemUse(Items.LEVEL_CANDY, last.before) else model.store.undoFeed(p.id)) fed = null else refused = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        PixelButton("Done", close, Modifier.weight(1f), Pixel.InkSoft, compact = true)
    }
}

private fun evolveLabel(ready: List<app.pokeplan.core.pokemon.EvolutionOption>) =
    if (ready.size == 1) "Evolve into ${ready.single().target.name}" else "Evolve"

@Composable
private fun FedResult(model: AppModel, p: OwnedPokemon, fed: Fed) {
    val gain = app.pokeplan.core.pokemon.LevelGain.between(fed.before, p)
    val still = model.stillMotion()
    var spin by remember(fed.presses) { mutableStateOf(!still && gain.levels > 0) }
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        AnimatedSprite(
            p.shownForm.id, p.isShiny, p.nickname, size = 96.dp, animate = !still,
            action = if (spin) SpriteAction.ROTATE else SpriteAction.IDLE, actionKey = fed.presses, onActionDone = { spin = false }, cosmetic = CosmeticForms.artKey(p),
        )
        val bold = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
        if (gain.levels > 0) Text("${p.nickname} grew to Lv. ${p.level}!", style = bold, textAlign = TextAlign.Center)
        else Text(if (fed.candies == 1) "${p.nickname} ate an Exp. Candy" else "${p.nickname} ate ${fed.candies} Exp. Candies", style = bold, textAlign = TextAlign.Center)
        gain.stats.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                pair.forEach { Text("${it.stat.label} ${it.before} > ${it.after} (+${it.after - it.before})", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        val ready = remember(fed.presses, p) { model.data.world.nowReady(model.data.player.pokemon, fed.before, p) }
        ready.firstOrNull()?.let { (team, dungeon) ->
            val who = team.name.ifBlank { "Team ${team.id}" }
            Text("$who is ready for all of ${dungeon.name}!", style = bold, color = Pixel.Gold, textAlign = TextAlign.Center)
        }
        gain.learned.forEach { Text("Learned ${it.name}", style = bold, color = Pixel.Green) }
        if (gain.learnable.isNotEmpty()) Text("Can now learn ${gain.learnable.joinToString { it.name }}", style = bold, color = Pixel.Green, textAlign = TextAlign.Center)
    }
}

private fun usableItems(model: AppModel, p: OwnedPokemon): List<String> {
    val store = model.store
    if (!store.sees(Feature.BAG)) return emptyList()
    return model.data.player.inventory.counts.filter { it.value > 0 && ItemGuides.of(it.key).kind == ItemUseKind.USE && fitsPokemon(store, it.key, p) }
        .keys.sortedWith(compareBy({ Items.category(it)?.ordinal ?: 99 }, { it }))
}

@Composable
private fun UseItems(model: AppModel, p: OwnedPokemon, ids: List<String>, close: () -> Unit) {
    var choosing by remember(p.id) { mutableStateOf<String?>(null) }
    val groups = ids.groupBy { Items.category(it) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        groups.forEach { (category, group) ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (groups.size > 1 && category != null) GroupLabel(category.titleCased)
                group.forEach { id ->
                    val action = if (choosing == id) "Close" else "Use"
                    val press = {
                        if (needsChoice(id)) choosing = if (choosing == id) null else id
                        else { useOn(model, id, p); close() }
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
                        ItemChoice(model, id, p) { choosing = null; close() }
                    }
                }
            }
        }
    }
}

@Composable
private fun LineageArrow() = app.pokeplan.ui.Glyph("arrow-right", Pixel.InkSoft, Modifier.padding(horizontal = Spacing.XS), size = 20.dp)

@Composable
private fun EvolutionLine(p: OwnedPokemon, options: List<app.pokeplan.core.pokemon.EvolutionOption>) {
    if (options.isEmpty() && Dex.evolutionsInto(p.speciesId).isEmpty()) return
    val ready = options.filter { it.available }
    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val line = EvolutionRules.line(p.form)
            val listed = line.any { p.form in it }
            line.forEachIndexed { i, forms ->
                if (i > 0) LineageArrow()
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    forms.chunked(if (forms.size > 3) 2 else 1).forEach { row ->
                        Row {
                            row.forEach { form ->
                                val here = if (listed) form == p.form else form.speciesId == p.speciesId
                                Sprite(if (here) p.shownForm.id else form.id, p.isShiny, form.name, size = Sizes.SpriteS, cosmetic = if (here) CosmeticForms.artKey(p) else null)
                            }
                        }
                    }
                }
            }
        }
        if (ready.isNotEmpty()) Text(
            if (ready.size == 1) "${ready.single().target.name} is ready" else "Ready to evolve",
            Modifier.align(Alignment.CenterVertically), style = MaterialTheme.typography.bodyLarge, color = Pixel.Gold,
        )
    }
}

@Composable
private fun EvolutionChoices(model: AppModel, p: OwnedPokemon, options: List<app.pokeplan.core.pokemon.EvolutionOption>, close: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        val soft = MaterialTheme.typography.bodyMedium
        if (p.heldItem == app.pokeplan.core.pokemon.Items.EVERSTONE && options.isNotEmpty()) EverstoneNote()
        val only = options.singleOrNull()?.takeIf { it.available }
        var asking by remember(p.id) { mutableStateOf(only) }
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
                    PixelButton("Cancel", { if (only != null) close() else asking = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    PixelButton("Evolve", {
                        asking = null
                        close()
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
    if (isGuardian) GuardianChoice(model, p)
    var moving by remember(p.id) { mutableStateOf(false) }
    val movable = app.pokeplan.app.Places.movable(model.data, p.id)
    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton(if (isBuddy) "Is your buddy" else "Make buddy", { store.setBuddy(p.id); model.cry(p) }, color = Pixel.InkSoft, enabled = !isBuddy && movable, compact = true)
        PixelButton(if (moving) "Close" else "Move to...", { moving = !moving }, color = Pixel.InkSoft, enabled = movable || moving, compact = true)
    }
    val boxed = p.id in model.data.battleBox
    PixelButton(if (boxed) "Remove from Battle Box" else "Add to Battle Box", {
        store.toggleBattleBox(p.id)
    }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    if (moving && movable) PlacePicker(model, p)
}

@Composable
private fun OriginLine(model: AppModel, p: OwnedPokemon) {
    val day = model.store.dayOf(p.caughtAtMillis)
    val origin = model.data.origins[p.id]
    val how = origin?.let { o -> listOfNotNull(originText(o), o.how.module?.takeIf { it !in o.how.label }?.let { "($it)" }).joinToString(" ") }
    val caughtIn = app.pokeplan.core.pokemon.ApricornBall.of(p.ball)?.let { "In a ${it.label}" }
    val line = listOfNotNull(how, "Met ${day.dayMonth()} ${day.year}", caughtIn).joinToString(", ")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Text(line, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        p.evolutions.forEach { e ->
            val on = model.store.dayOf(e.atMillis)
            Text("Evolved from ${Dex.species(e.fromSpeciesId).name} into ${Dex.species(e.toSpeciesId).name}, ${on.dayMonth()} ${on.year}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        p.originalNature?.let { Text("Original nature: ${it.label}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
        origin?.visitor?.takeIf { v -> v.note.isNotBlank() }?.let { v -> Text(v.note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
    }
}

@Composable
private fun TransferBox(model: AppModel, p: OwnedPokemon, back: () -> Unit) {
    val store = model.store
    var confirm by remember(p.id) { mutableStateOf(false) }
    val block = store.transferBlock(p.id)
    DetailBox("Transfer") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val soft = MaterialTheme.typography.bodyMedium
            when {
                block != null -> Text(block.reason, style = soft, color = Pixel.InkSoft)
                store.isFavorite(p.id) -> Text("Starred Pokémon cannot be transferred. Unstar it first.", style = soft, color = Pixel.InkSoft) // copy-ok: confirmation
                !confirm -> PixelButton("Transfer", { confirm = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                else -> {
                    val quote = store.data.transferQuote(p)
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
    fun moved(ok: Boolean, toPc: Boolean) { if (ok) model.effect(if (toPc) Sfx.TO_PC else Sfx.RECRUIT) }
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
