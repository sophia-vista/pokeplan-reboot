package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.unit.dp
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.Items
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.TypePlate
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.BallMerge
import app.pokeplan.world.BerrySort
import app.pokeplan.world.GuessThePokemon
import app.pokeplan.world.SlidePuzzle
import app.pokeplan.world.SoundMemory
import app.pokeplan.world.SpriteMemory
import app.pokeplan.world.TypeSudoku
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
                }) { ShowdownSprite(pads[pad], null, 96.dp, "") }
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
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Pairs found ${board.matched.size / 2} of ${SpriteMemory.PAIRS}, flips ${board.flips}", style = MaterialTheme.typography.bodyMedium)
        for (row in 0 until 3) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            for (col in 0 until 4) {
                val i = row * 4 + col
                val up = i in board.open || i in board.matched
                Tile(Modifier.weight(1f).aspectRatio(1f), if (up) Pixel.Panel else Pixel.Blue, if (up) Dex.speciesOrNull(board.cards[i])?.name else "Face-down card", enabled = !up && !stopped, onClick = { board = board.flip(i) }) {
                    if (up) ShowdownSprite(board.cards[i], null, 64.dp, "")
                }
            }
        }
        if (board.cleared || stopped) ResultCard(model, roundId, teamId, board.points, onDone)
        else PixelButton("Stop here", { stopped = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

/** Ball Merge: 2048 with Poké Balls; swipe or use the arrows. */
@Composable
internal fun BallMergeGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    var board by remember(seed) { mutableStateOf(BallMerge.start(seed)) }
    var stopped by remember(seed) { mutableStateOf(false) }
    val over = board.over || stopped
    fun go(d: BallMerge.Dir) { if (!over) board = board.move(d) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Best: ${Items.name(BallMerge.tiers[board.best - 1])}, moves ${board.moves}", style = MaterialTheme.typography.bodyMedium)
        Column(
            Modifier.pointerInput(seed) {
                var total = Offset.Zero
                detectDragGestures(onDragStart = { total = Offset.Zero }, onDragEnd = {
                    val (x, y) = total.x to total.y
                    if (maxOf(kotlin.math.abs(x), kotlin.math.abs(y)) > 40) go(if (kotlin.math.abs(x) > kotlin.math.abs(y)) (if (x > 0) BallMerge.Dir.RIGHT else BallMerge.Dir.LEFT) else (if (y > 0) BallMerge.Dir.DOWN else BallMerge.Dir.UP))
                }) { _, drag -> total += drag }
            },
            verticalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            for (r in 0 until BallMerge.SIZE) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                for (c in 0 until BallMerge.SIZE) {
                    val t = board.cells[r * BallMerge.SIZE + c]
                    Tile(Modifier.weight(1f).aspectRatio(1f), if (t == 0) Pixel.Paper else Pixel.Panel, if (t == 0) "Empty" else Items.name(BallMerge.tiers[t - 1]), enabled = false) {
                        if (t > 0) ItemIcon(BallMerge.tiers[t - 1], size = 40.dp)
                    }
                }
            }
        }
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
    val over = solved || guesses.size >= WordGuess.TRIES || stopped
    val marks = listOf("×", "~", "✓")
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        for (row in 0 until WordGuess.TRIES) {
            val g = guesses.getOrNull(row)
            val fb = g?.let { WordGuess.feedback(answer, it) }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                for (i in 0 until WordGuess.LENGTH) {
                    val ch = g?.getOrNull(i) ?: if (row == guesses.size) typed.getOrNull(i) else null
                    val fill = when (fb?.get(i)) { 2 -> Pixel.Green; 1 -> Gold; 0 -> Pixel.InkSoft; else -> Pixel.Panel }
                    Tile(Modifier.weight(1f).aspectRatio(1f), fill, if (ch == null) "Empty" else "$ch" + (fb?.get(i)?.let { ", " + listOf("not in the name", "in the name, wrong place", "right place")[it] } ?: ""), enabled = false) {
                        Text(listOfNotNull(ch?.uppercase(), fb?.get(i)?.let { marks[it] }).joinToString(" "), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (over) {
            Text("It was ${Dex.species(WordGuess.words.first { it.second == answer }.first).name}.", style = MaterialTheme.typography.bodyMedium)
            ResultCard(model, roundId, teamId, WordGuess.points(if (solved) guesses.size else null), onDone)
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                ('a'..'z').forEach { ch -> Tile(Modifier.size(34.dp), label = "Letter $ch", onClick = { if (typed.length < WordGuess.LENGTH) { typed += ch; note = "" } }) { Text("$ch".uppercase(), style = MaterialTheme.typography.labelMedium) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                PixelButton("Delete", { typed = typed.dropLast(1) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Guess", {
                    if (typed.length < WordGuess.LENGTH) note = "Five letters needed."
                    else if (!WordGuess.valid(typed)) note = "That is not a Pokémon name."
                    else { guesses = guesses + typed.lowercase(); typed = ""; note = "" }
                }, Modifier.weight(1f), compact = true)
            }
            PixelButton("Stop here", { stopped = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
}

/** Guess the Pokémon: ask about types and evolution, then name it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GuessGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    var round by remember(seed) { mutableStateOf(GuessThePokemon.start(seed, model.data.seenSpecies)) }
    var chosen by remember(seed) { mutableStateOf<Int?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Questions asked: ${round.asked.size}", style = MaterialTheme.typography.bodyMedium)
        for (row in 0 until 4) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            for (col in 0 until 4) {
                val id = round.candidates[row * 4 + col]
                val out = id in round.out
                Tile(Modifier.weight(1f).aspectRatio(1f).alpha(if (out) 0.25f else 1f), if (chosen == id) Gold else Pixel.Panel, Dex.speciesOrNull(id)?.name + if (out) ", ruled out" else "", enabled = !round.over && !out, onClick = { chosen = id }) {
                    ShowdownSprite(id, null, 56.dp, "")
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
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Moves $moves", style = MaterialTheme.typography.bodyMedium)
        for (r in 0 until SlidePuzzle.SIZE) Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (c in 0 until SlidePuzzle.SIZE) {
                val i = r * SlidePuzzle.SIZE + c
                val n = cells[i]
                Box(Modifier.weight(1f).aspectRatio(1f).background(if (n == 0) Pixel.Paper else Pixel.Panel).border(1.dp, Pixel.Ink)
                    .clickable(enabled = n != 0 && !solved && !stopped, role = Role.Button, onClickLabel = "Slide") { val next = SlidePuzzle.tap(cells, i); if (next != cells) { cells = next; moves++ } }
                    .semantics { contentDescription = if (n == 0) "Gap" else "Piece $n" }) {
                    val bmp = picture
                    if (n != 0 && bmp != null) Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                        val w = bmp.width / SlidePuzzle.SIZE
                        val h = bmp.height / SlidePuzzle.SIZE
                        drawImage(bmp, IntOffset(((n - 1) % SlidePuzzle.SIZE) * w, ((n - 1) / SlidePuzzle.SIZE) * h), IntSize(w, h), IntOffset.Zero, IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.None)
                    }
                }
            }
        }
        if (solved || stopped) ResultCard(model, roundId, teamId, if (solved) SlidePuzzle.points(moves) else 0, onDone)
        else PixelButton("Stop here", { stopped = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

/** Berry Sort: tap a tube, then the tube to pour into. */
@Composable
internal fun BerrySortGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    var tubes by remember(seed) { mutableStateOf(BerrySort.start(seed)) }
    var from by remember(seed) { mutableStateOf<Int?>(null) }
    var moves by remember(seed) { mutableStateOf(0) }
    var stopped by remember(seed) { mutableStateOf(false) }
    val solved = BerrySort.solved(tubes)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(if (from == null) "Moves $moves. Tap a tube to pick up from." else "Moves $moves. Now tap where to pour.", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            tubes.forEachIndexed { t, tube ->
                Column(
                    Modifier.weight(1f).background(if (from == t) Gold else Pixel.Panel).border(2.dp, Pixel.Ink).padding(vertical = Spacing.XS)
                        .clickable(enabled = !solved && !stopped, role = Role.Button, onClickLabel = "Tube ${t + 1}") {
                            val f = from
                            if (f == null) { if (tube.isNotEmpty()) from = t }
                            else { val next = BerrySort.pour(tubes, f, t); if (next != tubes) { tubes = next; moves++ }; from = null }
                        }
                        .semantics { contentDescription = "Tube ${t + 1}: " + (if (tube.isEmpty()) "empty" else tube.joinToString(", ") { BerrySort.flavours[it] }) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    repeat(BerrySort.CAPACITY - tube.size) { Box(Modifier.size(28.dp)) }
                    tube.reversed().forEach { f -> ItemIcon(Items.berry(BerrySort.flavours[f]), size = 28.dp, description = null) }
                }
            }
        }
        if (solved || stopped) ResultCard(model, roundId, teamId, if (solved) BerrySort.points(moves) else 0, onDone)
        else PixelButton("Stop here", { stopped = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

/** Type Sudoku: 4 by 4, pick a cell then a type. A wrong type is not placed and counts as a mistake. */
@Composable
internal fun TypeSudokuGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit) {
    val puzzle = remember(seed) { TypeSudoku.start(seed) }
    var filled by remember(seed) { mutableStateOf(puzzle.given) }
    var pick by remember(seed) { mutableStateOf<Int?>(null) }
    var mistakes by remember(seed) { mutableStateOf(0) }
    var stopped by remember(seed) { mutableStateOf(false) }
    val solved = filled.size == TypeSudoku.SIZE * TypeSudoku.SIZE
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Mistakes $mistakes. Tap an empty square, then a type.", style = MaterialTheme.typography.bodyMedium)
        for (r in 0 until TypeSudoku.SIZE) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            for (c in 0 until TypeSudoku.SIZE) {
                val i = r * TypeSudoku.SIZE + c
                val has = i in filled
                Tile(Modifier.weight(1f).aspectRatio(1f), if (pick == i) Gold else Pixel.Panel, if (has) TypeSudoku.types[puzzle.solution[i]].name.lowercase() else "Empty square", enabled = !has && !solved && !stopped, onClick = { pick = i }) {
                    if (has) TypePlate(TypeSudoku.types[puzzle.solution[i]], width = 56.dp)
                }
            }
        }
        if (solved || stopped) ResultCard(model, roundId, teamId, if (solved) TypeSudoku.points(mistakes) else 0, onDone)
        else {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                TypeSudoku.types.forEachIndexed { t, type ->
                    Tile(Modifier.weight(1f).padding(vertical = Spacing.XS), label = type.name.lowercase(), onClick = {
                        val p = pick ?: return@Tile
                        if (puzzle.solution[p] == t) { filled = filled + p; pick = null } else mistakes++
                    }) { TypePlate(type, width = 56.dp) }
                }
            }
            PixelButton("Stop here", { stopped = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
}
