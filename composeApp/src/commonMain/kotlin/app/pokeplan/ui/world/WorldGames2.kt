package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.Items
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.BallMerge
import app.pokeplan.world.BerrySort
import app.pokeplan.world.GuessThePokemon
import app.pokeplan.world.SlidePuzzle
import app.pokeplan.world.SoundMemory
import app.pokeplan.world.SpriteMemory
import app.pokeplan.world.Sudoku
import app.pokeplan.world.WordGuess
import kotlinx.coroutines.delay

private val Gold = Color(0xFFE0B341)

@Composable
private fun Tile(modifier: Modifier = Modifier, fill: Color = Pixel.Panel, label: String? = null, enabled: Boolean = true, onClick: () -> Unit = {}, content: @Composable () -> Unit = {}) {
    Box(
        modifier.background(fill).border(2.dp, Pixel.Ink).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (label != null) contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Readable text on [fill]: dark on light fills, white on dark ones, in either theme. */
private fun onFill(fill: Color): Color = if (fill.luminance() > 0.35f) Color(0xFF14151F) else Color.White

/** The Pokémon's picture filling a tile, at the tile's own size. */
@Composable
private fun FitSprite(id: Int, share: Float = 0.9f) = BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ShowdownSprite(id, null, minOf(maxWidth, maxHeight) * share, "") }

/** Sound Memory: repeat the cries of four Pokémon, one note longer each round. */
@Composable
internal fun SoundMemoryGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    val pads = remember(seed) { SoundMemory.pads(seed, model.data.seenSpecies) }
    val seq = remember(seed) { SoundMemory.sequence(seed) }
    var round by remember(seed) { mutableStateOf(1) }
    var done by remember(seed) { mutableStateOf(0) }
    var tapped by remember(seed) { mutableStateOf(emptyList<Int>()) }
    var lit by remember(seed) { mutableStateOf(-1) }
    var listening by remember(seed) { mutableStateOf(true) }
    var replay by remember(seed) { mutableStateOf(0) }
    var over by remember(seed) { mutableStateOf(false) }
    Stands(SoundMemory.points(done).takeIf { done > 0 || tapped.isNotEmpty() })
    LaunchedEffect(seed, round, replay) {
        listening = true
        delay(500)
        for (i in 0 until SoundMemory.length(round)) {
            lit = seq[i]; model.cry(pads[seq[i]]); delay(800); lit = -1; delay(250)
        }
        tapped = emptyList(); listening = false
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(if (over) "Rounds repeated: $done" else if (listening) "Round $round of ${SoundMemory.ROUNDS}: listen" else "Round $round of ${SoundMemory.ROUNDS}: your turn, ${tapped.size} of ${SoundMemory.length(round)}", style = MaterialTheme.typography.bodyMedium)
        for (row in 0 until 2) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            for (col in 0 until 2) {
                val pad = row * 2 + col
                Tile(Modifier.weight(1f).aspectRatio(1f), if (lit == pad) Gold else Pixel.Panel, "Pokémon ${pad + 1}", enabled = !listening && !over, onClick = {
                    model.cry(pads[pad])
                    val next = tapped + pad
                    when (SoundMemory.check(seq, round, next)) {
                        SoundMemory.Check.WRONG -> over = true
                        SoundMemory.Check.MORE -> tapped = next
                        SoundMemory.Check.DONE -> { done++; if (round >= SoundMemory.ROUNDS) over = true else { round++ } }
                    }
                }) { FitSprite(pads[pad]) }
            }
        }
        if (over) ResultCard(model, roundId, teamId, SoundMemory.points(done), onDone)
        else {
            PixelButton("Hear it again", { replay++ }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = !listening, compact = true)
            PixelButton("Stop here", { over = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
}

/** Sprite Memory: twelve face-down cards, six pairs. */
@Composable
internal fun SpriteMemoryGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    var board by remember(seed) { mutableStateOf(SpriteMemory.Board(SpriteMemory.deal(seed, model.data.seenSpecies))) }
    var stopped by remember(seed) { mutableStateOf(false) }
    Stands(board.points.takeIf { board.flips > 0 })
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Pairs found ${board.matched.size / 2} of ${SpriteMemory.PAIRS}, flips ${board.flips}", style = MaterialTheme.typography.bodyMedium)
        for (row in 0 until 3) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            for (col in 0 until 4) {
                val i = row * 4 + col
                val up = i in board.open || i in board.matched
                Tile(Modifier.weight(1f).aspectRatio(1f), if (up) Pixel.Panel else Pixel.Blue, if (up) Dex.speciesOrNull(board.cards[i])?.name else "Face-down card", enabled = !up && !stopped, onClick = { board = board.flip(i) }) {
                    if (up) FitSprite(board.cards[i])
                }
            }
        }
        if (board.cleared || stopped) ResultCard(model, roundId, teamId, board.points, onDone)
        else PixelButton("Stop here", { stopped = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

/**
 * The Ball Merge board. Balls glide to their squares, a merged ball pops and a new one grows in; with Reduce motion the board just updates.
 * Balls are placed by offset in one box, so each is drawn once per frame; a swipe on the board moves it.
 */
@Composable
private fun BallBoard(board: BallMerge.Board, seed: Long, reduce: Boolean, go: (BallMerge.Dir) -> Unit) {
    val glide = remember(seed) { androidx.compose.animation.core.Animatable(1f) }
    val pop = remember(seed) { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(board.moves, reduce) {
        if (board.moves == 0 || reduce) { glide.snapTo(1f); pop.snapTo(1f) }
        else {
            glide.snapTo(0f); pop.snapTo(0f)
            glide.animateTo(1f, androidx.compose.animation.core.tween(120, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.4f, stiffness = androidx.compose.animation.core.Spring.StiffnessMedium))
        }
    }
    val gap = 6.dp
    val merged = remember(board) { board.slides.filter { it.merged }.map { it.to }.toSet() }
    BoxWithConstraints(
        Modifier.fillMaxWidth().aspectRatio(1f).background(Pixel.Ink.copy(alpha = 0.18f).compositeOver(Pixel.Paper)).border(2.dp, Pixel.Ink).padding(gap)
            .pointerInput(seed) {
                var total = Offset.Zero
                detectDragGestures(onDragStart = { total = Offset.Zero }, onDragEnd = {
                    val (x, y) = total.x to total.y
                    if (maxOf(kotlin.math.abs(x), kotlin.math.abs(y)) > 40) go(if (kotlin.math.abs(x) > kotlin.math.abs(y)) (if (x > 0) BallMerge.Dir.RIGHT else BallMerge.Dir.LEFT) else (if (y > 0) BallMerge.Dir.DOWN else BallMerge.Dir.UP))
                }) { _, drag -> total += drag }
            },
    ) {
        val n = BallMerge.SIZE
        val cell = (maxWidth - gap * (n - 1)) / n
        fun x(i: Int) = (cell + gap) * (i % n)
        fun y(i: Int) = (cell + gap) * (i / n)
        @Composable
        fun Ball(tier: Int, left: Dp, top: Dp, scale: Float, alpha: Float = 1f) {
            val fill = Gold.copy(alpha = 0.55f * tier / BallMerge.tiers.size).compositeOver(Pixel.Panel)
            Box(
                Modifier.offset(left, top).size(cell).graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }.background(fill).border(2.dp, Pixel.Ink)
                    .semantics { contentDescription = Items.name(BallMerge.tiers[tier - 1]) },
                contentAlignment = Alignment.Center,
            ) { ItemIcon(BallMerge.tiers[tier - 1], size = cell * 0.7f, description = null) }
        }
        for (i in 0 until n * n) Box(Modifier.offset(x(i), y(i)).size(cell).background(Pixel.Paper).border(1.dp, Pixel.InkSoft.copy(alpha = 0.4f)))
        if (glide.value < 1f && board.slides.isNotEmpty()) {
            board.slides.forEach { sl ->
                val t = glide.value
                Ball(sl.tier, x(sl.from) + (x(sl.to) - x(sl.from)) * t, y(sl.from) + (y(sl.to) - y(sl.from)) * t, 1f)
            }
        } else board.cells.forEachIndexed { i, tier ->
            if (tier > 0) {
                val scale = when {
                    i == board.spawned -> pop.value.coerceAtLeast(0f)
                    i in merged -> 0.7f + 0.3f * pop.value
                    else -> 1f
                }
                Ball(tier, x(i), y(i), scale, if (i == board.spawned) pop.value.coerceIn(0f, 1f) else 1f)
            }
        }
    }
}

/** Ball Merge: 2048 with Poké Balls; swipe or use the arrows. */
@Composable
internal fun BallMergeGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    var board by remember(seed) { mutableStateOf(BallMerge.start(seed)) }
    Stands(board.points.takeIf { board != BallMerge.start(seed) })
    var stopped by remember(seed) { mutableStateOf(false) }
    val over = board.over || stopped
    val reduce = app.pokeplan.ui.screens.LocalReduceMotion.current
    fun go(d: BallMerge.Dir) { if (!over) board = board.move(d) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Best: ${Items.name(BallMerge.tiers[board.best - 1])}, moves ${board.moves}", style = MaterialTheme.typography.bodyMedium)
        BallBoard(board, seed, reduce, ::go)
        if (over) ResultCard(model, roundId, teamId, board.points, onDone)
        else {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                PixelButton("Left", { go(BallMerge.Dir.LEFT) }, Modifier.weight(1f), compact = true)
                PixelButton("Up", { go(BallMerge.Dir.UP) }, Modifier.weight(1f), compact = true)
                PixelButton("Down", { go(BallMerge.Dir.DOWN) }, Modifier.weight(1f), compact = true)
                PixelButton("Right", { go(BallMerge.Dir.RIGHT) }, Modifier.weight(1f), compact = true)
            }
            PixelButton("Stop here", { stopped = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
}

/** Word Guess: a five-letter Pokémon name in six tries, on an on-screen keyboard. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WordGuessGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    val answer = remember(seed) { WordGuess.answer(seed, model.data.seenSpecies) }
    var guesses by remember(seed) { mutableStateOf(emptyList<String>()) }
    var typed by remember(seed) { mutableStateOf("") }
    var note by remember(seed) { mutableStateOf("") }
    var stopped by remember(seed) { mutableStateOf(false) }
    val solved = guesses.lastOrNull() == answer
    Stands(WordGuess.points(if (solved) guesses.size else null).takeIf { guesses.isNotEmpty() })
    val over = solved || guesses.size >= WordGuess.TRIES || stopped
    val marks = listOf("×", "~", "✓")
    val absent = Pixel.InkSoft.copy(alpha = 0.4f).compositeOver(Pixel.Panel)
    fun fillFor(mark: Int?): Color = when (mark) { 2 -> Pixel.Green; 1 -> Gold; 0 -> absent; else -> Pixel.Panel }
    // The best thing each guess has said about a letter: right place beats wrong place beats not in the name.
    val keyMark = remember(guesses) {
        val best = HashMap<Char, Int>()
        guesses.forEach { g -> WordGuess.feedback(answer, g).forEachIndexed { i, m -> if (m > (best[g[i]] ?: -1)) best[g[i]] = m } }
        best
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        for (row in 0 until WordGuess.TRIES) {
            val g = guesses.getOrNull(row)
            val fb = g?.let { WordGuess.feedback(answer, it) }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                for (i in 0 until WordGuess.LENGTH) {
                    val ch = g?.getOrNull(i) ?: if (row == guesses.size) typed.getOrNull(i) else null
                    val fill = fillFor(fb?.get(i))
                    Tile(Modifier.weight(1f).aspectRatio(1f), fill, if (ch == null) "Empty" else "$ch" + (fb?.get(i)?.let { ", " + listOf("not in the name", "in the name, wrong place", "right place")[it] } ?: ""), enabled = false) {
                        Text(listOfNotNull(ch?.uppercase(), fb?.get(i)?.let { marks[it] }).joinToString(" "), style = MaterialTheme.typography.titleMedium, color = if (fb == null) Pixel.Ink else onFill(fill), textAlign = TextAlign.Center)
                    }
                }
            }
        }
        if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (over) {
            Text("It was ${Dex.species(WordGuess.words.first { it.second == answer }.first).name}.", style = MaterialTheme.typography.bodyMedium)
            ResultCard(model, roundId, teamId, WordGuess.points(if (solved) guesses.size else null), onDone)
        } else {
            listOf("qwertyuiop", "asdfghjkl", "zxcvbnm").forEachIndexed { r, letters ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    if (r == 1) Spacer(Modifier.weight(0.5f))
                    if (r == 2) Box(Modifier.weight(1.5f).height(KEY_HEIGHT).background(Pixel.Panel).border(2.dp, Pixel.Ink).clickable(role = Role.Button) {
                        if (typed.length < WordGuess.LENGTH) note = "Five letters needed."
                        else if (!WordGuess.valid(typed)) note = "That is not a Pokémon name."
                        else { guesses = guesses + typed.lowercase(); typed = ""; note = "" }
                    }.semantics { contentDescription = "Guess" }, contentAlignment = Alignment.Center) { Text("Go", style = MaterialTheme.typography.labelMedium, color = Pixel.Blue) }
                    letters.forEach { ch ->
                        val fill = fillFor(keyMark[ch])
                        Tile(Modifier.weight(1f).height(KEY_HEIGHT), fill, "Letter $ch", onClick = { if (typed.length < WordGuess.LENGTH) { typed += ch; note = "" } }) {
                            Text("$ch".uppercase(), style = MaterialTheme.typography.labelLarge, color = if (keyMark[ch] == null) Pixel.Ink else onFill(fill))
                        }
                    }
                    if (r == 1) Spacer(Modifier.weight(0.5f))
                    if (r == 2) Tile(Modifier.weight(1.5f).height(KEY_HEIGHT), label = "Delete", onClick = { typed = typed.dropLast(1) }) { Text("Del", style = MaterialTheme.typography.labelMedium) }
                }
            }
            PixelButton("Stop here", { stopped = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
}

private val KEY_HEIGHT = 48.dp

/** Guess the Pokémon: ask about types and evolution, then name it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GuessGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    var round by remember(seed) { mutableStateOf(GuessThePokemon.start(seed, model.data.seenSpecies)) }
    Stands(round.points.takeIf { round != GuessThePokemon.start(seed, model.data.seenSpecies) })
    var chosen by remember(seed) { mutableStateOf<Int?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Questions asked: ${round.asked.size}", style = MaterialTheme.typography.bodyMedium)
        for (row in 0 until 4) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            for (col in 0 until 4) {
                val id = round.candidates[row * 4 + col]
                val out = id in round.out
                Tile(Modifier.weight(1f).aspectRatio(1f).alpha(if (out) 0.25f else 1f), if (chosen == id) Gold else Pixel.Panel, Dex.speciesOrNull(id)?.name + if (out) ", ruled out" else "", enabled = !round.over && !out, onClick = { chosen = id }) {
                    FitSprite(id)
                }
            }
        }
        if (round.over) {
            Text(if (round.won) "Yes, it was ${Dex.species(round.target).name}!" else "It was ${Dex.species(round.target).name}.", style = MaterialTheme.typography.bodyMedium)
            ResultCard(model, roundId, teamId, round.points, onDone)
        } else {
            Text("Ask a question", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                round.questions.forEach { q ->
                    val said = round.asked.indexOf(q).takeIf { it >= 0 }?.let { GuessThePokemon.answer(q, round.target) }
                    val text = when (q) { is GuessThePokemon.Question.OfType -> "${q.type.name.lowercase().replaceFirstChar { it.uppercase() }} type?"; GuessThePokemon.Question.TwoTypes -> "Two types?"; GuessThePokemon.Question.CanEvolve -> "Can evolve?" }
                    app.pokeplan.ui.screens.TabButton(text + (said?.let { if (it) " Yes" else " No" } ?: ""), said != null, { round = round.ask(q) }, enabled = said == null)
                }
            }
            chosen?.let { id -> PixelButton("Guess ${Dex.species(id).name}", { round = round.guess(id) }, Modifier.fillMaxWidth(), compact = true) }
        }
    }
}

/** Slide Puzzle: slide a Pokémon's picture back together. */
@Composable
internal fun SlidePuzzleGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    val species = remember(seed) { (model.data.seenSpecies.filter { it in 1..app.pokeplan.world.SilhouetteQuiz.LAST }.ifEmpty { (1..app.pokeplan.world.SilhouetteQuiz.LAST).toSet() }).sorted().let { it[kotlin.random.Random(seed).nextInt(it.size)] } }
    val picture = rememberShowdown(species)
    var cells by remember(seed) { mutableStateOf(SlidePuzzle.start(seed)) }
    var moves by remember(seed) { mutableStateOf(0) }
    var stopped by remember(seed) { mutableStateOf(false) }
    val solved = cells == SlidePuzzle.solved
    Stands((if (solved) SlidePuzzle.points(moves) else 0).takeIf { moves > 0 })
    // Showdown sprites sit in a 96 by 96 transparent frame: cut to the Pokémon's own bounds and fit that to the square board.
    val bounds = remember(picture) { picture?.opaqueBounds() }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Moves $moves", style = MaterialTheme.typography.bodyMedium)
        for (r in 0 until SlidePuzzle.SIZE) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Tight)) {
            for (c in 0 until SlidePuzzle.SIZE) {
                val i = r * SlidePuzzle.SIZE + c
                val n = cells[i]
                Box(Modifier.weight(1f).aspectRatio(1f).background(if (n == 0) Pixel.Paper else Pixel.Panel).border(1.dp, Pixel.Ink)
                    .clickable(enabled = n != 0 && !solved && !stopped, role = Role.Button, onClickLabel = "Slide") { val next = SlidePuzzle.tap(cells, i); if (next != cells) { cells = next; moves++ } }
                    .semantics { contentDescription = if (n == 0) "Gap" else "Piece $n" }) {
                    val bmp = picture
                    if (n != 0 && bmp != null && bounds != null) Canvas(Modifier.fillMaxSize().clipToBounds()) {
                        // The board is the cropped sprite scaled to fit a square of tiles; piece n shows its own ninth of that square.
                        val side = size.width * SlidePuzzle.SIZE
                        val scale = side / maxOf(bounds.width, bounds.height)
                        val dw = bounds.width * scale
                        val dh = bounds.height * scale
                        val left = (side - dw) / 2f - ((n - 1) % SlidePuzzle.SIZE) * size.width
                        val top = (side - dh) / 2f - ((n - 1) / SlidePuzzle.SIZE) * size.height
                        drawImage(bmp, IntOffset(bounds.left, bounds.top), IntSize(bounds.width, bounds.height), IntOffset(left.roundToInt(), top.roundToInt()), IntSize(dw.roundToInt(), dh.roundToInt()), filterQuality = FilterQuality.None)
                    }
                    if (n != 0) Text("$n", style = MaterialTheme.typography.labelSmall, color = Pixel.InkSoft, modifier = Modifier.align(Alignment.TopStart).padding(Spacing.Tight))
                }
            }
        }
        if (solved || stopped) ResultCard(model, roundId, teamId, if (solved) SlidePuzzle.points(moves) else 0, onDone)
        else PixelButton("Stop here", { stopped = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

private val BerryColors = listOf(Color(0xFFE4638A), Color(0xFF4F9FE0), Color(0xFFE8D24A), Color(0xFFE5602F))

/** Berry Sort: tap a tube, then the tube to pour into. Big tubes, three to a row; each berry is a colour block with its picture on it. */
@Composable
internal fun BerrySortGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    var tubes by remember(seed) { mutableStateOf(BerrySort.start(seed)) }
    var history by remember(seed) { mutableStateOf(emptyList<List<List<Int>>>()) }
    var from by remember(seed) { mutableStateOf<Int?>(null) }
    var moves by remember(seed) { mutableStateOf(0) }
    var stopped by remember(seed) { mutableStateOf(false) }
    val solved = BerrySort.solved(tubes)
    Stands((if (solved) BerrySort.points(moves) else 0).takeIf { moves > 0 })
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(if (from == null) "Moves $moves. Tap a tube to pick up from." else "Moves $moves. Now tap where to pour.", style = MaterialTheme.typography.bodyMedium)
        tubes.chunked(3).forEachIndexed { row, group ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                group.forEachIndexed { k, tube ->
                    val t = row * 3 + k
                    BoxWithConstraints(Modifier.weight(1f)) {
                        val seg = maxWidth * 0.42f
                        Column(
                            Modifier.fillMaxWidth().background(if (from == t) Gold.copy(alpha = 0.3f).compositeOver(Pixel.Paper) else Pixel.Paper).border(Sizes.Frame, if (from == t) Gold else Pixel.Ink).padding(Sizes.Frame)
                                .clickable(enabled = !solved && !stopped, role = Role.Button, onClickLabel = "Tube ${t + 1}") {
                                    val f = from
                                    if (f == null) { if (tube.isNotEmpty()) from = t }
                                    else { val next = BerrySort.pour(tubes, f, t); if (next != tubes) { history = history + listOf(tubes); tubes = next; moves++ }; from = null }
                                }
                                .semantics { contentDescription = "Tube ${t + 1}: " + (if (tube.isEmpty()) "empty" else tube.joinToString(", ") { BerrySort.flavours[it] }) },
                            verticalArrangement = Arrangement.spacedBy(Spacing.Tight),
                        ) {
                            repeat(BerrySort.CAPACITY - tube.size) { Box(Modifier.fillMaxWidth().height(seg)) }
                            tube.reversed().forEach { f ->
                                Box(Modifier.fillMaxWidth().height(seg).background(BerryColors[f]), contentAlignment = Alignment.Center) {
                                    ItemIcon(Items.berry(BerrySort.flavours[f]), size = seg * 0.8f, description = null)
                                }
                            }
                        }
                    }
                }
                repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (solved || stopped) ResultCard(model, roundId, teamId, if (solved) BerrySort.points(moves) else 0, onDone)
        else Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Undo", { history.lastOrNull()?.let { tubes = it; history = history.dropLast(1); moves = (moves - 1).coerceAtLeast(0); from = null } }, Modifier.weight(1f), Pixel.Blue, enabled = history.isNotEmpty(), compact = true)
            PixelButton("Stop here", { stopped = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
}

private val HEART = listOf("0110110", "1111111", "1111111", "0111110", "0011100", "0001000")

/** A heart drawn from squares, so it needs no font glyph or art file. */
@Composable
private fun PixelHeart(full: Boolean, width: Dp) {
    val color = if (full) Pixel.Red else Pixel.InkSoft.copy(alpha = 0.35f)
    Canvas(Modifier.size(width, width * 6 / 7)) {
        val u = this.size.width / 7f
        HEART.forEachIndexed { y, row -> row.forEachIndexed { x, ch -> if (ch == '1') drawRect(color, Offset(x * u, y * u), Size(u + 0.5f, u + 0.5f)) } }
    }
}

/** Sudoku: the real 9 by 9 game. Tap a square, then a number. A wrong number costs a heart and is not placed. */
@Composable
internal fun SudokuGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    val puzzle = remember(seed) { Sudoku.start(seed) }
    var placed by remember(seed) { mutableStateOf(puzzle.given.associateWith { puzzle.solution[it] }) }
    var notes by remember(seed) { mutableStateOf(emptyMap<Int, Set<Int>>()) }
    var history by remember(seed) { mutableStateOf(emptyList<Pair<Map<Int, Int>, Map<Int, Set<Int>>>>()) }
    var pick by remember(seed) { mutableStateOf<Int?>(null) }
    var lives by remember(seed) { mutableStateOf(Sudoku.LIVES) }
    var mistakes by remember(seed) { mutableStateOf(0) }
    var hints by remember(seed) { mutableStateOf(0) }
    var noting by remember(seed) { mutableStateOf(false) }
    var stopped by remember(seed) { mutableStateOf(false) }
    val blanks = Sudoku.CELLS - puzzle.given.size
    val solved = placed.size == Sudoku.CELLS
    Stands(Sudoku.points(solved, mistakes, hints, placed.size - puzzle.given.size, blanks).takeIf { placed.size > puzzle.given.size || mistakes > 0 })
    val over = solved || lives <= 0 || stopped

    fun place(cell: Int, d: Int) {
        history = history + (placed to notes)
        placed = placed + (cell to d)
        val peers = Sudoku.peers(cell).toSet()
        notes = (notes - cell).mapValues { (k, v) -> if (k in peers) v - d else v }.filterValues { it.isNotEmpty() }
    }
    fun enter(d: Int) {
        val c = pick ?: return
        if (c in placed || over) return
        if (noting) {
            history = history + (placed to notes)
            val now = notes[c].orEmpty()
            notes = notes + (c to if (d in now) now - d else now + d)
        } else if (puzzle.solution[c] == d) place(c, d)
        else { mistakes++; lives-- }
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Mistakes $mistakes", style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.semantics { contentDescription = "$lives of ${Sudoku.LIVES} hearts left" }, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                repeat(Sudoku.LIVES) { PixelHeart(it < lives, 24.dp) }
            }
        }
        val line = Pixel.InkSoft.copy(alpha = 0.7f).compositeOver(Pixel.Panel)
        val selected = pick
        val selectedValue = selected?.let { placed[it] }
        val peerSet = remember(selected) { selected?.let { Sudoku.peers(it).toSet() }.orEmpty() }
        Column(Modifier.fillMaxWidth().background(line).border(Sizes.Line, Pixel.Ink).padding(Spacing.Tight)) {
            for (r in 0 until Sudoku.SIZE) {
                if (r > 0) Spacer(Modifier.height(if (r % 3 == 0) 3.dp else 1.dp))
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0 until Sudoku.SIZE) {
                        if (c > 0) Spacer(Modifier.width(if (c % 3 == 0) 3.dp else 1.dp))
                        val i = r * Sudoku.SIZE + c
                        val v = placed[i]
                        val fill = when {
                            i == selected -> Pixel.Blue.copy(alpha = 0.55f).compositeOver(Pixel.Panel)
                            selectedValue != null && v == selectedValue -> Pixel.Blue.copy(alpha = 0.32f).compositeOver(Pixel.Panel)
                            i in peerSet -> Pixel.Blue.copy(alpha = 0.12f).compositeOver(Pixel.Panel)
                            else -> Pixel.Panel
                        }
                        BoxWithConstraints(
                            Modifier.weight(1f).aspectRatio(1f).background(fill)
                                .clickable(enabled = !over, role = Role.Button, onClickLabel = "Select") { pick = i }
                                .semantics { contentDescription = "Row ${r + 1}, column ${c + 1}: " + (v?.toString() ?: "empty") },
                            contentAlignment = Alignment.Center,
                        ) {
                            val cellWidth = maxWidth
                            if (v != null) Text("$v", fontSize = (cellWidth.value * 0.62f).sp, color = if (i in puzzle.given) Pixel.Ink else Pixel.Blue)
                            else notes[i]?.let { ns ->
                                Column(Modifier.fillMaxSize().padding(Sizes.Hairline)) {
                                    for (nr in 0 until 3) Row(Modifier.weight(1f)) {
                                        for (nc in 0 until 3) {
                                            val d = nr * 3 + nc + 1
                                            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                                if (d in ns) Text("$d", fontSize = (cellWidth.value * 0.24f).sp, color = Pixel.InkSoft)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (over) {
            Text(if (solved) "Solved!" else if (lives <= 0) "Out of hearts." else "You stopped here.", style = MaterialTheme.typography.bodyMedium)
            ResultCard(model, roundId, teamId, Sudoku.points(solved, mistakes, hints, placed.size - puzzle.given.size, blanks), onDone)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                PixelButton("Undo", { history.lastOrNull()?.let { (p, n) -> placed = p; notes = n; history = history.dropLast(1) } }, Modifier.weight(1f), Pixel.InkSoft, enabled = history.isNotEmpty(), compact = true)
                PixelButton("Erase", { pick?.let { c -> if (notes[c] != null) { history = history + (placed to notes); notes = notes - c } } }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton(if (noting) "Notes on" else "Notes", { noting = !noting }, Modifier.weight(1f), if (noting) Pixel.Green else Pixel.InkSoft, compact = true)
                PixelButton("Hint", {
                    val target = pick?.takeIf { it !in placed } ?: (0 until Sudoku.CELLS).firstOrNull { it !in placed }
                    if (target != null) { place(target, puzzle.solution[target]); hints++; pick = target }
                }, Modifier.weight(1f), Pixel.Blue, compact = true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.Tight)) {
                for (d in 1..9) {
                    val left = Sudoku.SIZE - placed.values.count { it == d }
                    Tile(Modifier.weight(1f).height(56.dp).alpha(if (left == 0) 0.3f else 1f), label = "Number $d, $left left", enabled = left > 0, onClick = { enter(d) }) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$d", style = MaterialTheme.typography.titleMedium, color = Pixel.Blue)
                            Text("$left", style = MaterialTheme.typography.labelSmall, color = Pixel.InkSoft)
                        }
                    }
                }
            }
            PixelButton("Stop here", { stopped = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
}

/** The smallest rectangle holding every visible pixel, or null while the picture has none. */
internal fun ImageBitmap.opaqueBounds(): androidx.compose.ui.unit.IntRect? {
    val pixels = IntArray(width * height)
    readPixels(pixels, 0, 0, width, height)
    var l = width; var t = height; var r = -1; var b = -1
    for (i in pixels.indices) if (pixels[i] ushr 24 != 0) {
        val x = i % width; val y = i / width
        if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > b) b = y
    }
    return if (r < 0) null else androidx.compose.ui.unit.IntRect(l, t, r + 1, b + 1)
}
