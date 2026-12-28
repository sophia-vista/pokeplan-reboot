package app.pokeplan.ui.world

import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.ui.pagePortraitSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.app.world.worldGameCredit
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.Module
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import app.pokeplan.ui.BitmapCache
import app.pokeplan.ui.CacheBudget
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.rememberCachedImage
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.world.GameCorner
import app.pokeplan.world.SilhouetteQuiz
import app.pokeplan.world.VoltorbFlip

private enum class Game(val title: String, val face: Int, val short: String, val rules: String) {
    FLIP("Voltorb Flip", 100, "Flip cards, avoid Voltorb", "The numbers beside each row and column say what is hidden there. A Voltorb ends the round."),
    QUIZ("Who's That Pokémon?", 352, "Five silhouettes", "Name five silhouettes of Pokémon you have met."),
    SOUND("Sound Memory", 441, "Repeat the cries", "Repeat the cries in order, one longer each round."),
    MEMORY("Sprite Memory", 132, "Find six pairs", "Find the matching pairs."),
    BALLS("Ball Merge", 474, "2048 with Poké Balls", "Slide the board. Two of the same Poké Ball merge into the next kind."),
    WORD("Word Guess", 201, "Five letters, six tries", "Guess a five-letter Pokémon name in six tries."),
    GUESS("Guess the Pokémon", 65, "One of sixteen", "Ask about types and evolution, then name the hidden one."),
    SLIDE("Slide Puzzle", 479, "3 by 3", "Slide the pieces back into a Pokémon's picture."),
    BERRY("Berry Sort", 143, "Six tubes", "Pour berries between tubes until every tube holds one kind."),
    GATE("Gate Run", 25, "Steer your swarm", "Touch to steer, one lane at once."),
    SUDOKU("Sudoku", 54, "Three hearts", "Every row, column and box holds 1 to 9 once. A wrong number costs a heart."),
}

internal class Standing { var points: Int? = null }

private val LocalStanding = staticCompositionLocalOf { Standing() }

@Composable
internal fun Stands(points: Int?) {
    val standing = LocalStanding.current
    SideEffect { standing.points = points }
}

private val showdownCache = BitmapCache(CacheBudget.STILL_SPRITES)

@Composable
internal fun WorldGameCornerView(model: AppModel, onBack: () -> Unit) {
    var game by remember { mutableStateOf<Game?>(null) }
    var seed by remember { mutableStateOf(0L) }
    val world = model.data.world
    val out = world.teams.filter { it.expedition != null && it.members.isNotEmpty() }
    var teamId by remember { mutableStateOf(out.firstOrNull()?.id) }
    if (teamId != null && out.none { it.id == teamId }) teamId = out.firstOrNull()?.id
    val team = out.firstOrNull { it.id == teamId }
    val place = team?.expedition?.let { app.pokeplan.world.Pursuits.place(world, it.dungeonId) }
    val standing = remember(game, seed) { Standing() }
    val open = game
    val roundId = open?.let { "${it.name.lowercase()}:$seed" }.orEmpty()
    fun leave() {
        val points = standing.points
        val id = teamId
        if (points != null && id != null) { model.store.worldGameCredit(roundId, id, points); model.worldNow = model.store.nowMillis }
        game = null
    }
    val scroll = rememberScrollState()
    LaunchedEffect(game) { scroll.scrollTo(0) }
    SectionScaffold(
        open?.title ?: "Game Corner", if (open == null) "${Game.entries.size} games" else world.gameBest[open.name.lowercase()]?.takeIf { it > 0 }?.let { "Best $it" } ?: open.short,
        onBack = if (open == null) onBack else ::leave, color = Module.WORLD.look.header, scroll = false, region = true,
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = if (open == null) Spacing.L else Spacing.S, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (open == null) {
                if (team != null && place != null) FactRow("Helps", value = "${team.title}, ${place.name}", chevron = out.size > 1, onClick = if (out.size > 1) ({ teamId = out[(out.indexOf(team) + 1) % out.size].id }) else null)
                else Text("No team is out, so a round is just for fun. A round shortens a trip by 3 to 18 minutes.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                Column {
                    Game.entries.forEach { g -> val best = world.gameBest[g.name.lowercase()] ?: 0; FactRow(g.title, if (g == Game.FLIP && best > 0) "Best $best points" else g.short, lead = { Portrait(Dex.defaultForm(g.face).id, false, "", size = pagePortraitSize()) }, chevron = true) { seed = model.store.nowMillis; game = g } }
                }
            } else {
                if (team != null && place != null) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
                    model.data.player.pokemon.firstOrNull { it.id == team.members.first() }?.let { Portrait(it.shownForm.id, it.isShiny, it.nickname, size = pagePortraitSize(), cosmetic = CosmeticForms.artKey(it)) }
                    val trip = team.expedition
                    val left = trip?.let { t ->
                        val members = team.members.mapNotNull { id -> model.data.player.pokemon.firstOrNull { it.id == id } }
                        val each = if (t.job == app.pokeplan.world.Pursuit.EXPLORE) app.pokeplan.world.WorldSim.floorMillis(place, app.pokeplan.world.WorldSim.power(members, place), world.guardianDone, world.legendFaster(place, model.data.player.pokemon))
                        else app.pokeplan.world.Pursuits.unitMillis(t, members, world, model.data.player.pokemon)
                        app.pokeplan.world.Pursuits.position(world, t)?.let { (_, of) -> each?.let { ms -> (ms * (of - t.floorsClimbed) - (model.store.nowMillis - t.settledTo) - t.creditMillis).coerceAtLeast(0L) } }
                    }
                    Column {
                        Text("Helps ${team.title}", style = MaterialTheme.typography.bodyLarge)
                        Text(place.name + (left?.let { ", ${duration(it)} to go" } ?: ""), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                }
                CompositionLocalProvider(LocalStanding provides standing) {
                    val done = { game = null }
                    when (open) {
                        Game.FLIP -> VoltorbFlipGame(model, seed, teamId, roundId, done)
                        Game.QUIZ -> QuizGame(model, seed, teamId, roundId, done)
                        Game.SOUND -> SoundMemoryGame(model, seed, teamId, roundId, done)
                        Game.MEMORY -> SpriteMemoryGame(model, seed, teamId, roundId, done)
                        Game.BALLS -> BallMergeGame(model, seed, teamId, roundId, done)
                        Game.WORD -> WordGuessGame(model, seed, teamId, roundId, done)
                        Game.GUESS -> GuessGame(model, seed, teamId, roundId, done)
                        Game.SLIDE -> SlidePuzzleGame(model, seed, teamId, roundId, done)
                        Game.BERRY -> BerrySortGame(model, seed, teamId, roundId, done)
                        Game.GATE -> GateRunGame(model, seed, teamId, roundId, done)
                        Game.SUDOKU -> SudokuGame(model, seed, teamId, roundId, done)
                    }
                }
                Text("${open.rules} Going back still counts what you have.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
    }
}

/** Credits [points] to [teamId] once for [roundId] and says what happened. */
@Composable
internal fun ResultCard(model: AppModel, roundId: String, teamId: Int?, points: Int, onDone: () -> Unit) {
    val minutes = remember(roundId) { teamId?.let { model.store.worldGameCredit(roundId, it, points) } }
    LaunchedEffect(roundId) {
        model.worldNow = model.store.nowMillis
        if (points > 0) { delay(LAST_MOVE_MILLIS); model.effect(Sfx.MISSION_SUCCESS) }
    }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("$points of ${GameCorner.MAX_POINTS} points", style = MaterialTheme.typography.titleMedium)
            Text(
                when {
                    minutes != null -> "The trip is $minutes minutes closer to done."
                    teamId == null -> "No team is out, so nothing was credited. It was just for fun."
                    else -> "Already counted."
                },
                style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
            )
            PixelButton("Back to the Game Corner", onDone, Modifier.fillMaxWidth(), compact = true)
        }
    }
}

@Composable
private fun VoltorbFlipGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    var round by remember(seed) { mutableStateOf(VoltorbFlip.start(seed)) }
    Stands(round.points.takeIf { round.flipped != VoltorbFlip.start(seed).flipped })
    val board = round.board
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Banked ${round.banked}. Row and column hints: points, Voltorbs.", style = MaterialTheme.typography.bodySmall)
        for (r in 0 until VoltorbFlip.SIZE) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
                for (c in 0 until VoltorbFlip.SIZE) {
                    val i = r * VoltorbFlip.SIZE + c
                    FlipCard(board.cells[i], i in round.flipped || round.over, Modifier.weight(1f)) {
                        val next = round.flip(i)
                        ArcadeSounds.flip(round, next)?.let { model.tap(it) }
                        round = next
                    }
                }
                Hint("${board.rowSum(r)}", "${board.rowVoltorbs(r)}", Modifier.size(HINT_WIDTH))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            for (c in 0 until VoltorbFlip.SIZE) Hint("${board.colSum(c)}", "${board.colVoltorbs(c)}", Modifier.weight(1f))
            Box(Modifier.size(HINT_WIDTH))
        }
        if (round.over) {
            Text(if (round.hitVoltorb) "A Voltorb! You keep what you banked." else if (round.won) "Every big card found." else "You took it.", style = MaterialTheme.typography.bodyMedium)
            ResultCard(model, roundId, teamId, round.points, onDone)
        } else PixelButton("Take it (${round.points} points so far)", { round = round.takeIt() }, Modifier.fillMaxWidth(), compact = true)
    }
}

private val HINT_WIDTH = 44.dp

@Composable
private fun Hint(points: String, voltorbs: String, modifier: Modifier = Modifier) {
    Box(modifier.semantics { contentDescription = "$points points, $voltorbs Voltorbs" }, contentAlignment = Alignment.Center) {
        Text("$points·$voltorbs", style = MaterialTheme.typography.labelSmall, color = Pixel.InkSoft, textAlign = TextAlign.Center)
    }
}

@Composable
private fun FlipCard(value: Int, up: Boolean, modifier: Modifier, onFlip: () -> Unit) {
    Box(
        modifier.aspectRatio(1f).background(if (up) Pixel.Panel else Pixel.Blue).border(2.dp, Pixel.Ink)
            .clickable(enabled = !up, role = Role.Button, onClickLabel = "Flip") { onFlip() }
            .semantics { contentDescription = if (up) (if (value == 0) "Voltorb" else "times $value") else "Face-down card" },
        contentAlignment = Alignment.Center,
    ) {
        if (up) {
            if (value == 0) Sprite(Dex.defaultForm(VOLTORB).id, false, "", size = 32.dp) else Text("×$value", style = MaterialTheme.typography.titleMedium)
        }
    }
}

private const val VOLTORB = 100

@Composable
private fun QuizGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    val questions = remember(seed) { SilhouetteQuiz.questions(seed, model.data.seenSpecies) }
    var index by remember(seed) { mutableStateOf(0) }
    var correct by remember(seed) { mutableStateOf(0) }
    var picked by remember(seed) { mutableStateOf<Int?>(null) }
    Stands(SilhouetteQuiz.points(correct).takeIf { index > 0 || picked != null })
    if (index >= questions.size) {
        ResultCard(model, roundId, teamId, SilhouetteQuiz.points(correct), onDone)
        return
    }
    val q = questions[index]
    val answered = picked != null
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("Question ${index + 1} of ${questions.size}", style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
        ShowdownSprite(q.answer, if (answered) null else Pixel.Ink, 220.dp, if (answered) Dex.species(q.answer).name else "A silhouette")
        q.choices.forEach { id ->
            val label = Dex.species(id).name
            val state = when {
                !answered -> null
                id == q.answer -> true
                id == picked -> false
                else -> null
            }
            PixelButton(
                if (state == true) "$label ✓" else if (state == false) "$label ✗" else label,
                { if (!answered) { picked = id; if (id == q.answer) correct++; model.tap(ArcadeSounds.answer(id == q.answer)) } },
                Modifier.fillMaxWidth().alpha(if (answered && state == null) 0.45f else 1f), color = when (state) { true -> Pixel.Green; false -> Pixel.Red; null -> if (answered) Pixel.InkSoft else Pixel.Blue }, compact = true,
            )
        }
        if (answered) PixelButton(if (index + 1 < questions.size) "Next" else "Finish", { picked = null; index++ }, Modifier.fillMaxWidth(), compact = true)
    }
}

@Composable
internal fun rememberShowdown(speciesId: Int) = rememberCachedImage(showdownCache, "$speciesId") { decodeAsset("files/showdown/$speciesId.png") }

/**
 * The real Showdown Generation 5 front sprite of Dex number [speciesId], drawn in one flat [silhouette] colour when given (drawn at render
 * time; the art is untouched). The files are 96 by 96 with the Pokémon small in the middle, so it is cut to its own bounds and fitted to [size].
 */
@Composable
internal fun ShowdownSprite(speciesId: Int, silhouette: androidx.compose.ui.graphics.Color?, size: Dp, description: String) {
    val bitmap = rememberShowdown(speciesId)
    val bounds = remember(bitmap) { bitmap?.opaqueBounds() }
    Box(Modifier.size(size).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        if (bitmap != null && bounds != null) Canvas(Modifier.fillMaxSize()) {
            val box = this.size
            val scale = minOf(box.width / bounds.width, box.height / bounds.height)
            val dw = bounds.width * scale
            val dh = bounds.height * scale
            drawImage(
                bitmap, IntOffset(bounds.left, bounds.top), IntSize(bounds.width, bounds.height),
                IntOffset(((box.width - dw) / 2f).roundToInt(), ((box.height - dh) / 2f).roundToInt()), IntSize(dw.roundToInt(), dh.roundToInt()),
                colorFilter = silhouette?.let { c -> ColorFilter.tint(c, BlendMode.SrcIn) }, filterQuality = FilterQuality.None,
            )
        }
    }
}
