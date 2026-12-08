package app.pokeplan.ui.world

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
import app.pokeplan.ui.BitmapCache
import app.pokeplan.ui.CacheBudget
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.rememberCachedImage
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.world.GameCorner
import app.pokeplan.world.SilhouetteQuiz
import app.pokeplan.world.VoltorbFlip

private enum class Game(val title: String, val text: String, val button: String) {
    MENU("", "", ""),
    FLIP("Voltorb Flip", "Flip cards on a 5 by 5 board. The numbers beside each row and column say what is hidden there. A Voltorb ends the round, and you keep what you banked.", "Play Voltorb Flip"),
    QUIZ("Who's That Pokémon?", "Five silhouettes, four names each, from the Pokémon you have met.", "Play the quiz"),
    SOUND("Sound Memory", "Four Pokémon call out. Repeat their cries in order, one longer each round.", "Play Sound Memory"),
    MEMORY("Sprite Memory", "Find the six matching pairs of Pokémon. A mismatch turns back over on the next flip.", "Play Sprite Memory"),
    BALLS("Ball Merge", "Slide the board. Two of the same Poké Ball merge into the next kind, up to the Master Ball.", "Play Ball Merge"),
    WORD("Word Guess", "Guess a five-letter Pokémon name in six tries. Only Pokémon names count.", "Play Word Guess"),
    GUESS("Guess the Pokémon", "Sixteen Pokémon, one hidden. Ask about types and evolution, then name it.", "Play Guess the Pokémon"),
    SLIDE("Slide Puzzle", "Slide the pieces back into a Pokémon's picture.", "Play Slide Puzzle"),
    BERRY("Berry Sort", "Pour berries between tubes until every tube holds one kind.", "Play Berry Sort"),
    SUDOKU("Sudoku", "Fill the 9 by 9 grid so every row, column and box holds 1 to 9 once. Three hearts: a wrong number costs one. Notes and hints help.", "Play Sudoku"),
}

private val showdownCache = BitmapCache(CacheBudget.STILL_SPRITES)

/** WORLD 3.8: the Game Corner. Two optional games; a finished round credits extra elapsed time to the chosen team, once. */
@Composable
internal fun WorldGameCornerView(model: AppModel) {
    var game by remember { mutableStateOf(Game.MENU) }
    var seed by remember { mutableStateOf(0L) }
    val out = model.data.world.teams.filter { it.expedition != null && it.members.isNotEmpty() }
    var teamId by remember { mutableStateOf(out.firstOrNull()?.id) }
    if (teamId != null && out.none { it.id == teamId }) teamId = out.firstOrNull()?.id

    fun start(g: Game) { seed = model.store.nowMillis; game = g }
    // The screen gives this view the full width and height: it scrolls and pads itself, so a board can use nearly the whole width.
    val scroll = rememberScrollState()
    LaunchedEffect(game) { scroll.scrollTo(0) }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = Spacing.S, vertical = Spacing.S)) {
    when (game) {
        Game.MENU -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.L), modifier = Modifier.padding(horizontal = Spacing.M)) {
            SectionGroup {
            TextBox {
                Text(
                    if (out.isEmpty()) "No team is out on a trip, so a round is just for fun. Send a team out, exploring, gathering or battling, and a round shortens its trip by 3 to 18 minutes."
                    else "A round shortens a trip by 3 to 18 minutes. Nothing runs out, and playing is never required.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (out.size > 1) {
                Text("Credit goes to", style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    out.forEach { t -> TabButton(t.title, t.id == teamId, { teamId = t.id }, Modifier.fillMaxWidth()) }
                }
            }
            }
            SectionGroup { Game.entries.drop(1).forEach { g -> GameCard(g.title, g.text, g.button) { start(g) } } }
        }
        Game.FLIP -> VoltorbFlipGame(model, seed, teamId, "flip:$seed") { game = Game.MENU }
        Game.QUIZ -> QuizGame(model, seed, teamId, "quiz:$seed") { game = Game.MENU }
        Game.SOUND -> SoundMemoryGame(model, seed, teamId, "sound:$seed") { game = Game.MENU }
        Game.MEMORY -> SpriteMemoryGame(model, seed, teamId, "memory:$seed") { game = Game.MENU }
        Game.BALLS -> BallMergeGame(model, seed, teamId, "balls:$seed") { game = Game.MENU }
        Game.WORD -> WordGuessGame(model, seed, teamId, "word:$seed") { game = Game.MENU }
        Game.GUESS -> GuessGame(model, seed, teamId, "guess:$seed") { game = Game.MENU }
        Game.SLIDE -> SlidePuzzleGame(model, seed, teamId, "slide:$seed") { game = Game.MENU }
        Game.BERRY -> BerrySortGame(model, seed, teamId, "berry:$seed") { game = Game.MENU }
        Game.SUDOKU -> SudokuGame(model, seed, teamId, "sudoku:$seed") { game = Game.MENU }
    }
    }
}

@Composable
private fun GameCard(title: String, text: String, button: String, onPlay: () -> Unit) {
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelButton(button, onPlay, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
}

/** Credits [points] to [teamId] once for [roundId] and says what happened. */
@Composable
internal fun ResultCard(model: AppModel, roundId: String, teamId: Int?, points: Int, onDone: () -> Unit) {
    val minutes = remember(roundId) { teamId?.let { model.store.worldGameCredit(roundId, it, points) } }
    LaunchedEffect(roundId) { model.worldNow = model.store.nowMillis }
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
    val board = round.board
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Banked ${round.banked}. Row and column hints: points, Voltorbs.", style = MaterialTheme.typography.bodySmall)
        for (r in 0 until VoltorbFlip.SIZE) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
                for (c in 0 until VoltorbFlip.SIZE) {
                    val i = r * VoltorbFlip.SIZE + c
                    FlipCard(board.cells[i], i in round.flipped || round.over, Modifier.weight(1f)) { round = round.flip(i) }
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
                { if (!answered) { picked = id; if (id == q.answer) correct++ } },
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
