package app.pokeplan.ui.world

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import app.pokeplan.app.world.aceAct
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.TypePlate
import app.pokeplan.ui.battle.BattleSounds
import app.pokeplan.ui.orNull
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.theme.LoadingDots
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.AceEngine
import app.pokeplan.world.AceFoe
import app.pokeplan.world.AceFoes
import app.pokeplan.world.AceMon
import app.pokeplan.world.AceSide
import app.pokeplan.world.AceState
import app.pokeplan.world.AceTournament
import app.pokeplan.world.AceView
import app.pokeplan.world.Maison
import kotlinx.coroutines.launch

private const val COURT_WIDE = 180
private const val SPRITE_BOX = 72
private const val FOE_FOOT = 0.44f
private const val MINE_FOOT = 0.96f
private const val COURT_SHAPE = 400f / 280f
private const val LEAGUE_SHAPE = 2.4f

private enum class AceStep { BRACKET, TEAM, BATTLE }

@Composable
internal fun AceTournamentView(model: AppModel, onBack: () -> Unit, engine: AceEngine = ShowdownEngine) {
    var state by remember {
        mutableStateOf(model.store.aceAct { if (it.foes.isEmpty()) AceTournament.draw(it, model.store.nowMillis) else it })
    }
    var step by remember { mutableStateOf(if (state.battle != null) AceStep.BATTLE else AceStep.BRACKET) }
    var picks by remember { mutableStateOf(firstPicks(state, model.data.player.pokemon)) }
    var view by remember { mutableStateOf<AceView?>(null) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var strike by remember { mutableIntStateOf(0) }
    var prize by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    DisposableEffect(engine) { onDispose { if (engine === ShowdownEngine) ShowdownEngine.release() } }

    suspend fun ask(choices: List<String>): AceView? {
        val request = AceTournament.request(state, choices) ?: return null
        return orNull { AceTournament.run(engine, request) }?.takeIf { it.error == null && it.accepted }
    }
    fun keep(edit: (AceState) -> AceState) {
        val had = state.prized
        state = model.store.aceAct(edit)
        if (state.prized && !had) prize = true
    }
    fun choose(choice: String) {
        if (busy) return
        busy = true
        scope.launch {
            val next = ask(state.battle?.choices.orEmpty() + choice)
            if (next == null) failed = true
            else {
                val sound = BattleSounds.of(view, next) ?: Sfx.SELECT
                keep { AceTournament.record(it, choice, next) }
                view = next
                strike += 1
                model.tap(sound)
            }
            busy = false
        }
    }
    fun leave() {
        keep(AceTournament::leave)
        view = null
        failed = false
        step = AceStep.BRACKET
    }

    LaunchedEffect(step, state.battle?.seed) {
        val battle = state.battle
        if (step != AceStep.BATTLE || battle == null || view != null) return@LaunchedEffect
        val opened = ask(battle.choices)
        if (opened == null) failed = true else view = opened
    }

    val foe = state.battle?.let { AceFoes.get(it.foe) } ?: AceTournament.opponent(state)
    val subtitle = when (step) {
        AceStep.BRACKET -> "Paldea   Eight-team draw"
        AceStep.TEAM -> "Round ${state.round + 1} of ${AceTournament.ROUNDS}"
        AceStep.BATTLE -> foe?.teamName ?: "Battle"
    }
    val start: (@Composable RowScope.() -> Unit)? = if (step != AceStep.TEAM) null else {
        {
            PixelButton("Start the battle", {
                val own = model.data.player.pokemon.associateBy { it.id }
                keep { AceTournament.start(it, picks.mapNotNull(own::get).map(AceTournament::copy)) }
                view = null
                failed = false
                step = AceStep.BATTLE
                model.tap(Sfx.CONFIRM)
            }, Modifier.weight(1f), color = Module.WORLD.look.accent, main = true)
        }
    }
    val titles = if (state.titles == 1) "1 title" else "${state.titles} titles"
    SectionScaffold("Ace Tournament", subtitle, onBack = onBack, color = Module.WORLD.look.header, trailing = { Purse(titles, "won") }, scroll = false, foot = start, region = true) {
        if (step != AceStep.BRACKET) UpTo { step = AceStep.BRACKET }
        when (step) {
            AceStep.BRACKET -> Bracket(
                state, model, prize,
                onBattle = { model.tap(Sfx.CONFIRM); step = if (state.battle != null) AceStep.BATTLE else AceStep.TEAM },
                onNew = { model.tap(Sfx.CONFIRM); prize = false; view = null; keep { AceTournament.draw(it, model.store.nowMillis) } },
            )
            AceStep.TEAM -> if (foe != null) TeamPick(foe, model.data.player.pokemon, model.data.battleBox, picks) { id ->
                model.tap(Sfx.CURSOR)
                picks = if (id in picks) picks - id else if (picks.size < AceTournament.TEAM) picks + id else picks
            }
            AceStep.BATTLE -> {
                val battle = state.battle
                val shown = view
                if (battle == null || foe == null) Unit
                else if (failed) Page {
                    Text("This battle could not load.", style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
                    PixelButton("Back to the bracket", ::leave, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
                } else if (shown == null) Page {
                    Text("Setting up the court", style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
                    LoadingDots()
                } else Battle(
                    state, foe, battle.team, shown, strike, busy, prize, model.stillMotion(),
                    onChoose = ::choose,
                    onGiveUp = { model.tap(Sfx.BACK); keep { AceTournament.settle(it, false) }; leave() },
                    onDone = ::leave,
                )
            }
        }
    }
}

private fun firstPicks(state: AceState, roster: List<OwnedPokemon>): List<String> {
    val ids = roster.mapTo(HashSet()) { it.id }
    return state.last.filter { it in ids }.ifEmpty { ordered(roster).take(AceTournament.TEAM).map { it.id } }
}

private fun ordered(roster: List<OwnedPokemon>): List<OwnedPokemon> =
    roster.sortedWith(compareByDescending<OwnedPokemon> { it.inParty }.thenByDescending { it.level })

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { Body(content) }

@Composable
private fun Body(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S), content = content)

@Composable
private fun Face(formId: Int) = Portrait(formId, false, "", size = Sizes.SpriteS)

@Composable
private fun MatchRow(state: AceState, pair: List<Int>, roster: List<OwnedPokemon>, winner: Int?) {
    fun name(slot: Int): String = if (slot == AceTournament.YOU) "You" else AceTournament.foe(state, slot).label
    val mine = roster.firstOrNull { it.id == state.last.firstOrNull() } ?: ordered(roster).firstOrNull()
    fun face(slot: Int): Int = if (slot == AceTournament.YOU) mine?.shownForm?.id ?: Dex.defaultForm(Maison.RENTALS.first()).id else AceTournament.foe(state, slot).forms.last().id
    Row(
        Modifier.fillMaxWidth().pickFrame(AceTournament.YOU in pair).padding(Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
    ) {
        Face(face(pair[0]))
        Text(name(pair[0]), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = if (winner == null || winner == pair[0]) Pixel.Ink else Pixel.InkSoft)
        Text("vs", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        Text(name(pair[1]), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = if (winner == null || winner == pair[1]) Pixel.Ink else Pixel.InkSoft, textAlign = TextAlign.End)
        Face(face(pair[1]))
    }
}

@Composable
private fun Bracket(state: AceState, model: AppModel, prize: Boolean, onBattle: () -> Unit, onNew: () -> Unit) {
    var asking by remember(state.draws) { mutableStateOf(false) }
    val league = gamePicture("paldea/league")
    val last = state.rounds.size - 1
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        league?.let { Image(it, null, Modifier.fillMaxWidth().aspectRatio(LEAGUE_SHAPE), contentScale = ContentScale.Crop) }
        Body {
            if (state.champion) GamePanel(Modifier.fillMaxWidth(), edge = Pixel.Gold) {
                Text("You are the champion!", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
                Text(
                    if (prize) "${Items.name(AceTournament.PRIZE)} and a ribbon." else "A title for the record.",
                    style = MaterialTheme.typography.bodyMedium, color = if (prize) Pixel.Green else Pixel.InkSoft,
                )
            }
            val round = if (state.running) state.round else last
            Text(
                if (state.out) "Out in round ${state.rounds.size}" else if (state.champion) "The final" else "Round ${round + 1} of ${AceTournament.ROUNDS}",
                style = MaterialTheme.typography.titleMedium, color = Pixel.Ink,
            )
            AceTournament.matches(state, round).forEach { pair ->
                MatchRow(state, pair, model.data.player.pokemon, state.rounds.getOrNull(round)?.firstOrNull { it in pair })
            }
            AceTournament.opponent(state)?.let {
                val label = if (state.battle?.won == null && state.battle != null) "Back to ${it.label}" else "Battle ${it.label}"
                PixelButton(label, onBattle, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true, maxLines = 2)
            }
            if (asking) Confirm("Start a new draw? This bracket ends.", "New draw", "Keep it", onNew) { asking = false }
            else PixelButton(
                "New tournament", { if (state.running && state.round > 0) asking = true else onNew() },
                Modifier.fillMaxWidth(), color = if (state.running) Pixel.InkSoft else Module.WORLD.look.accent, main = !state.running,
            )
        }
    }
}

@Composable
private fun TeamPick(foe: AceFoe, roster: List<OwnedPokemon>, battleBox: Set<String>, picks: List<String>, onPick: (String) -> Unit) {
    val faces = remember(roster) { ordered(roster).map { teamFace(it) } }
    val team = picks.mapNotNull { id -> faces.firstOrNull { it.id == id } }
    Page {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(foe.teamName, style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
                AceTournament.type(foe)?.let { TypePlate(it) }
            }
            foe.forms.forEach { Portrait(it.id, false, Dex.species(it.speciesId).name, size = pagePortraitSize()) }
        }
        TeamSlots(team, AceTournament.TEAM, free = "Rental") { onPick(it.id) }
        var boxedOnly by remember { mutableStateOf(false) }
        val boxed = remember(faces, battleBox) { faces.filter { it.id in battleBox } }
        if (boxed.isNotEmpty()) {
            PixelButton(if (boxedOnly) "Show all Pokémon" else "Battle Box (${boxed.size})", {
                boxedOnly = !boxedOnly
            }, Modifier.fillMaxWidth(), compact = true)
        }
        TeamGrid(if (boxedOnly && boxed.isNotEmpty()) boxed else faces, picks) { onPick(it.id) }
    }
}

@Composable
private fun Court(foe: FormInfo, mine: FormInfo, shiny: Boolean, strike: Int, still: Boolean) {
    val court = gamePicture("paldea/court")
    var rested by remember { mutableIntStateOf(strike) }
    val striking = strike != rested && !still
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(COURT_SHAPE)) {
        val scale = (constraints.maxWidth / COURT_WIDE).coerceAtLeast(1)
        val box = pixelsDp(SPRITE_BOX * scale)
        val middle = (maxWidth - box) / 2
        court?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.High) }
        Box(Modifier.offset(middle, maxHeight * FOE_FOOT - box)) {
            AnimatedSprite(
                foe.id, false, Dex.species(foe.speciesId).name, size = box, animate = !still, ground = pixelsDp(0), fixedScale = scale,
                action = if (striking) SpriteAction.ATTACK else SpriteAction.IDLE, actionKey = strike,
            )
        }
        Box(Modifier.offset(middle, maxHeight * MINE_FOOT - box)) {
            AnimatedSprite(
                mine.id, shiny, Dex.species(mine.speciesId).name, size = box, animate = !still, ground = pixelsDp(0), fixedScale = scale,
                action = if (striking) SpriteAction.ATTACK_UP else SpriteAction.IDLE_UP, actionKey = strike, onActionDone = { rested = strike },
            )
        }
    }
}

private fun label(name: String, level: Int, side: AceSide): String =
    "$name  Lv $level" + (if (side.status.isEmpty()) "" else "  ${side.status.uppercase()}") + if (side.tera.isEmpty()) "" else "  Tera ${side.tera}"

private fun share(side: AceSide): Float = side.hp / side.maxhp.coerceAtLeast(1).toFloat()

@Composable
private fun Battle(
    state: AceState, foe: AceFoe, team: List<AceMon>, view: AceView, strike: Int, busy: Boolean, prize: Boolean, still: Boolean,
    onChoose: (String) -> Unit, onGiveUp: () -> Unit, onDone: () -> Unit,
) {
    var switching by remember(view.turn, view.mustSwitch) { mutableStateOf(false) }
    var tera by remember(view.turn) { mutableStateOf(false) }
    var quitting by remember(view.turn) { mutableStateOf(false) }
    val mine = view.mine.firstOrNull { it.active } ?: view.mine.firstOrNull() ?: return
    val theirs = view.foe.firstOrNull { it.active } ?: view.foe.firstOrNull() ?: return
    val mineMon = team.getOrNull(mine.slot) ?: return
    val foeForm = foe.forms.getOrNull(theirs.slot) ?: return
    val accent = Module.WORLD.look.accent
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Court(foeForm, mineMon.info, mineMon.shiny, strike, still)
        Body {
            BattleBlock(
                { BattleHealth(label(Dex.species(foeForm.speciesId).name, AceTournament.LEVEL, theirs), share(theirs), view.foe.map { !it.fainted }) },
                { BattleHealth(label(mineMon.set.name, mineMon.set.level, mine), share(mine), "${mine.hp}/${mine.maxhp}") },
            )
            if (view.told.isNotEmpty()) Text(view.told.joinToString(" "), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            if (view.over) {
                GamePanel(Modifier.fillMaxWidth(), edge = Pixel.Gold) {
                    Text(
                        if (state.champion) "You are the champion!" else if (view.won) "You won!" else "${foe.label} won",
                        style = MaterialTheme.typography.titleMedium, color = Pixel.Ink,
                    )
                    if (prize) Text("${Items.name(AceTournament.PRIZE)} and a ribbon.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
                }
                PixelButton("Back to the bracket", onDone, Modifier.fillMaxWidth(), color = accent, main = true)
            } else if (view.mustSwitch || switching) {
                view.mine.filter { !it.active && !it.fainted }.forEach { side ->
                    team.getOrNull(side.slot)?.let { mon ->
                        GamePokemonRow(mon.info.id, mon.shiny, mon.set.name, "${side.hp}/${side.maxhp}") { if (!busy) onChoose("switch ${side.order}") }
                    }
                }
                if (!view.mustSwitch) PixelButton("Stay", { switching = false }, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
            } else {
                MoveKeys(view.moves.size) { at, modifier ->
                    val move = view.moves[at]
                    val open = !busy && !move.disabled && move.pp > 0
                    MoveKey(
                        move.name, AceTournament.type(mineMon, move), modifier, uses = "${move.pp}/${move.maxpp}", ready = !move.disabled && move.pp > 0,
                        state = if (move.pp == 0) "Used up" else if (move.disabled) "Cannot be used now" else "", enabled = open,
                    ) { onChoose("move ${at + 1}" + if (tera) " terastallize" else "") }
                }
                if (quitting) Confirm("Give up? Your tournament ends.", "Give up", "Battle on", onGiveUp) { quitting = false }
                else {
                    val extra = buildList<@Composable (Modifier) -> Unit> {
                        if (view.canTera) add { modifier ->
                            PixelButton(
                                "Terastallize", { tera = !tera }, modifier.semantics { stateDescription = if (tera) "On, pick a move" else "Once a battle" },
                                color = Pixel.Violet, compact = true, main = tera,
                            )
                        }
                        add { modifier -> PixelButton("Switch", { switching = true }, modifier, color = Pixel.InkSoft, enabled = !busy && !view.trapped && view.mine.any { !it.active && !it.fainted }, compact = true) }
                        add { modifier -> PixelButton("Give up", { quitting = true }, modifier, color = Pixel.InkSoft, compact = true) }
                    }
                    if (wideText()) extra.forEach { it(Modifier.fillMaxWidth()) }
                    else Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) { extra.forEach { it(Modifier.weight(1f)) } }
                }
            }
        }
    }
}
