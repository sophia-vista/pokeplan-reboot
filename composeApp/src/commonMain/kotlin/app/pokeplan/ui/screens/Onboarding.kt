package app.pokeplan.ui.screens

import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Spacing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import app.pokeplan.app.GameStore
import app.pokeplan.ui.BackHandler
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AppVersion
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.NpcPortrait
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.theme.GameBox
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.TextBox
import kotlinx.coroutines.delay

private enum class Step { GREETING, NAME, CONFIRM_NAME, STARTER, MODULES, FAREWELL }

private val greeting = listOf(
    "Hello there! Welcome to the world of PokéLife!",
    "I am Professor Oak. Finish your tasks and keep your focus, and the Pokémon who live beside us will grow with you.",
    "Eggs will hatch and friends will join your team. But first, tell me a little about yourself.",
)

@Composable
fun OnboardingScreen(store: GameStore, startStep: Int = 0) {
    var step by remember { mutableStateOf(Step.entries[startStep]) }
    var line by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf(if (startStep > 1) "Sophia" else "") }
    var starter by remember { mutableStateOf(GameStore.starters.first()) }
    var hidden by remember { mutableStateOf(emptySet<String>()) }
    // Back goes to the step before (the greeting line by line, then the step); on the very first line it leaves the app.
    BackHandler(enabled = step != Step.GREETING || line > 0) {
        when (step) {
            Step.GREETING -> if (line > 0) line--
            Step.NAME -> { line = greeting.lastIndex; step = Step.GREETING }
            Step.CONFIRM_NAME -> step = Step.NAME
            Step.STARTER -> step = Step.NAME
            Step.MODULES -> step = Step.STARTER
            Step.FAREWELL -> step = Step.MODULES
        }
    }

    // All the starters on one screen, with its own prompt and key, so it does not share the dialogue layout below.
    if (step == Step.STARTER) {
        StarterPicker("Now, ${name.trim()}, choose your first partner.", starter, { starter = it }) { step = Step.MODULES }
        return
    }

    Column(Modifier.fillMaxSize().padding(horizontal = Spacing.Page, vertical = Spacing.M), verticalArrangement = Arrangement.SpaceBetween) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            NpcPortrait("oak", size = 280.dp)
        }

        when (step) {
            Step.GREETING -> Dialogue(greeting[line]) {
                if (line < greeting.lastIndex) line++ else step = Step.NAME
            }
            Step.NAME -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                Dialogue("What is your name?") {}
                TextBox {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelField(
                            name, { name = it.take(24) }, Modifier.weight(1f), singleLine = true,
                            placeholder = "Your name",
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) step = Step.CONFIRM_NAME }),
                        )
                        PixelButton("OK", { step = Step.CONFIRM_NAME }, color = Pixel.Green, enabled = name.isNotBlank())
                    }
                }
            }
            Step.CONFIRM_NAME -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                Dialogue("So your name is ${name.trim()}. Is that right?") {}
                YesNo(onYes = { line = 0; step = Step.STARTER }, onNo = { step = Step.NAME })
            }
            Step.STARTER -> {}
            // "Modules I use" (owner, 12 December 2026, review question 9A): Plan always, the rest as the player picks; Settings changes it later.
            Step.MODULES -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                Dialogue("Which parts of your life shall we look after? Plan is always here. You can change this later in Settings.") {}
                TextBox {
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        hideableModules.forEach { m ->
                            TabButton(m.label, m.name !in hidden, { hidden = if (m.name in hidden) hidden - m.name else hidden + m.name })
                        }
                    }
                }
                PixelButton("Done", { step = Step.FAREWELL }, Modifier.fillMaxWidth(), Pixel.Green)
            }
            Step.FAREWELL -> Dialogue("Wonderful! Your first task is waiting. Finish it, and your adventure begins!") {
                store.start(name, starter)
                if (hidden.isNotEmpty()) store.changeSettings { s -> s.copy(hiddenModules = hidden) }
                store.markVersionSeen(AppVersion.NAME)
            }
        }
    }
}

@Composable
private fun YesNo(onYes: () -> Unit, onNo: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        PixelButton("Yes", onYes, Modifier.weight(1f), Pixel.Green)
        PixelButton("No", onNo, Modifier.weight(1f), Pixel.InkSoft)
    }
}

private const val STARTERS_ACROSS = 6

/** The first partner: every starter at once, the chosen one large below them, and one key that takes it. It scrolls only when the text is very large. */
@Composable
private fun StarterPicker(prompt: String, selected: Int, onSelect: (Int) -> Unit, onChoose: () -> Unit) {
    val name = Dex.species(selected).name
    val region = GameStore.starterGroups.first { selected in it.second }.first
    val types = Dex.defaultForm(selected).types.joinToString(" and ") { it.label }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Page, vertical = Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        TextBox { Text(prompt, style = MaterialTheme.typography.bodyLarge) }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            GameStore.starters.chunked(STARTERS_ACROSS).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    row.forEach { id ->
                        val chosen = id == selected
                        Box(
                            Modifier.weight(1f).defaultMinSize(minHeight = Spacing.Target).background(if (chosen) Pixel.Yellow else Pixel.Panel, PixelShape)
                                .selectable(selected = chosen, role = Role.RadioButton) { onSelect(id) }
                                .padding(vertical = Spacing.XS),
                            contentAlignment = Alignment.Center,
                        ) { Sprite(Dex.defaultForm(id).id, false, Dex.species(id).name, size = Sizes.SpriteS) }
                    }
                    repeat(STARTERS_ACROSS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        TextBox {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Sprite(Dex.defaultForm(selected).id, false, name, size = 96.dp)
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text("$region, $types", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                PixelButton("Choose $name", onChoose, Modifier.fillMaxWidth(), Pixel.Blue, main = true)
            }
        }
    }
}


@Composable
private fun Dialogue(text: String, onNext: () -> Unit) {
    val reduce = LocalReduceMotion.current
    var shown by remember(text) { mutableStateOf(if (reduce) text.length else 0) }
    val done = shown >= text.length
    LaunchedEffect(text) {
        while (shown < text.length) {
            delay(28)
            shown++
        }
    }
    val blink = if (reduce) 1f else rememberInfiniteTransition().animateFloat(0.2f, 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse)).value
    GameBox(Modifier.clickable(onClickLabel = if (done) "Next" else "Show all", role = Role.Button) { if (!done) shown = text.length else onNext() }) {
        Box(Modifier.fillMaxWidth().padding(bottom = Spacing.XS)) {
            Text(text.take(shown), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.fillMaxWidth().padding(end = Spacing.XXL, bottom = Spacing.M).semantics { contentDescription = text })
            if (done) ItemIcon("poke-ball", Modifier.align(Alignment.BottomEnd).alpha(blink), size = Sizes.IconS)
        }
    }
}
