package app.pokeplan.ui.world

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import app.pokeplan.app.world.stadiumAct
import app.pokeplan.app.world.stadiumStart
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.quietClickable
import app.pokeplan.world.Stadium
import app.pokeplan.world.StadiumCareer
import app.pokeplan.world.StadiumGym
import app.pokeplan.world.StadiumSkill
import app.pokeplan.world.StadiumState
import app.pokeplan.world.StadiumSupporter
import app.pokeplan.world.StadiumTactic
import app.pokeplan.world.StadiumTrainee
import kotlinx.coroutines.delay

private const val SCENE_WIDE = 480
private const val SCENE_HIGH = 270
private const val SCENE_PER_SCALE = 150
private const val ROUND_MILLIS = 1_400L

private fun formOf(species: Int): Int = Dex.defaultForm(species).id

private fun speciesName(species: Int): String = Dex.species(species).name

@Composable
internal fun StadiumView(model: AppModel, onBack: () -> Unit) {
    var state by remember { mutableStateOf(model.store.stadiumAct { it }) }
    var tactic by remember { mutableStateOf(StadiumTactic.STEADY) }
    val career = state.career
    val subtitle = when {
        career == null -> "New season"
        career.over -> "Season over"
        else -> "Turn ${career.turn} of ${Stadium.TURNS}"
    }
    SectionScaffold("Stadium League", subtitle, onBack = onBack, color = Module.WORLD.look.header, trailing = { Honours(state) }, region = true) {
        val act: (Sfx, (StadiumState) -> StadiumState) -> Unit = { sound, edit ->
            model.tap(sound)
            state = model.store.stadiumAct(edit)
        }
        val battle = career?.battle
        when {
            career == null -> SetUp(model, state) { trainee, supporters, mentors ->
                model.tap(Sfx.ITEM_GET)
                tactic = StadiumTactic.STEADY
                state = model.store.stadiumStart(trainee, supporters, mentors)
            }
            battle != null -> BattleStage(model, career, act)
            else -> {
                Scene("galar/stadium", trainingCast(model, career), model.stillMotion())
                if (career.note.isNotEmpty()) Text(career.note, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
                when {
                    career.over -> Season(career) { act(Sfx.ITEM_GET, Stadium::graduate) }
                    career.event != null -> EventPanel(career) { second -> act(Sfx.SELECT) { Stadium.choose(it, second) } }
                    else -> {
                        NextGoal(career)
                        Condition(career)
                        val tactics = Stadium.tactics(career)
                        val picked = tactic.takeIf { it in tactics } ?: StadiumTactic.STEADY
                        val choose = { one: StadiumTactic -> model.tap(Sfx.CURSOR); tactic = one }
                        if (Stadium.goalDue(career)) {
                            if (tactics.size > 1) Tactics(tactics, picked, choose)
                            PixelButton("Start the battle", { act(Sfx.CONFIRM) { Stadium.enter(it, false, picked) } }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
                        } else {
                            Training(career) { skill -> act(Sfx.SELECT) { Stadium.train(it, skill) } }
                            if (tactics.size > 1) Tactics(tactics, picked, choose)
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                PixelButton("Rest", { act(Sfx.SELECT, Stadium::rest) }, Modifier.weight(1f), color = Pixel.InkSoft)
                                PixelButton("Outing", { act(Sfx.SELECT, Stadium::outing) }, Modifier.weight(1f), color = Pixel.InkSoft)
                                PixelButton("Enter a cup", { act(Sfx.CONFIRM) { Stadium.enter(it, true, picked) } }, Modifier.weight(1f), color = Pixel.Gold, enabled = career.stamina >= Stadium.CUP_COST)
                            }
                        }
                        Knacks(career)
                    }
                }
            }
        }
    }
}

@Composable
private fun Honours(state: StadiumState) = Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
    val badges = state.career?.badges ?: state.bestBadges
    Purse("$badges/${Stadium.GYMS}", "badges")
    Purse("★ ${state.champions}", "Champion Cups")
}

private fun trainingCast(model: AppModel, career: StadiumCareer): List<SceneSpot> = buildList {
    add(SceneSpot(formOf(career.species), false, speciesName(career.species), 200, 240))
    model.data.player.buddy?.let { add(SceneSpot(it.shownForm.id, it.isShiny, it.nickname, 300, 250)) }
}

@Composable
private fun Scene(plate: String, cast: List<SceneSpot>, still: Boolean) =
    GameScene(gamePicture(plate), null, SCENE_WIDE, SCENE_HIGH, cast, still) { wide -> (wide / SCENE_PER_SCALE).coerceAtLeast(2) }

@Composable
private fun SetUp(model: AppModel, state: StadiumState, start: (StadiumTrainee, List<StadiumSupporter>, List<Int>) -> Unit) {
    var trainee by remember { mutableStateOf(StadiumTrainee.GROOKEY) }
    val unlocked = Stadium.unlocked(state)
    var team by remember { mutableStateOf(unlocked.take(Stadium.SUPPORTERS)) }
    var mentors by remember { mutableStateOf(emptyList<Int>()) }
    Scene("galar/stadium", listOf(SceneSpot(formOf(trainee.stages.first()), false, speciesName(trainee.stages.first()), 240, 240)), model.stillMotion())
    if (state.careers > 0) GamePanel(Modifier.fillMaxWidth()) {
        BookLine("Seasons", "${state.careers}")
        BookLine("Best", "${state.bestBadges} badges")
        BookLine("Champion Cups", "${state.champions}")
    }
    Text("Trainee", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
    StadiumTrainee.entries.forEach { one ->
        GamePokemonRow(formOf(one.stages.first()), false, speciesName(one.stages.first()), "Strong in ${one.best.label}", picked = one == trainee) {
            model.tap(Sfx.CURSOR)
            trainee = one
        }
    }
    if (state.graduates.isNotEmpty()) {
        Text("Mentors, ${mentors.size} of ${Stadium.MENTORS}", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
        state.graduates.asReversed().forEach { graduate ->
            val note = "Grade ${graduate.grade.name}, ${graduate.best.label} +${graduate.grade.mentor}" + (graduate.move?.let { ", ${it.label}" } ?: "")
            GamePokemonRow(formOf(graduate.species), false, speciesName(graduate.species), note, picked = graduate.id in mentors) {
                model.tap(Sfx.CURSOR)
                mentors = if (graduate.id in mentors) mentors - graduate.id else (mentors + graduate.id).takeLast(Stadium.MENTORS)
            }
        }
    }
    Text("Supporters, ${team.size} of ${Stadium.SUPPORTERS}", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
    unlocked.forEach { one ->
        GamePokemonRow(formOf(one.species), false, speciesName(one.species), "${one.favourite.label}, teaches ${one.knack.label}", picked = one in team) {
            model.tap(Sfx.CURSOR)
            team = if (one in team) team - one else if (team.size < Stadium.SUPPORTERS) team + one else team
        }
    }
    PixelButton("Start the season", { start(trainee, team, mentors) }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, enabled = team.size == Stadium.SUPPORTERS, main = true)
}

@Composable
private fun NextGoal(career: StadiumCareer) {
    val gym = Stadium.gym(career)
    val left = Stadium.turnsToGoal(career)
    GamePanel(Modifier.fillMaxWidth(), edge = if (left == 0) Pixel.Gold else Pixel.Border) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
            if (gym != StadiumGym.CHAMPION) gamePicture("galar/badge-${career.badges + 1}")?.let { Image(it, null, Modifier.size(Sizes.SpriteS)) }
            Column(Modifier.weight(1f)) {
                val title = gym.type?.let { "Gym ${career.badges + 1}: ${it.label}" } ?: "Champion Cup"
                Text(title, style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
                val wait = if (left == 0) "Now" else if (left == 1) "In 1 turn" else "In $left turns"
                Text(wait, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    gym.team.forEach { Portrait(formOf(it), false, speciesName(it), size = Sizes.SpriteS) }
                }
            }
        }
    }
}

@Composable
private fun Condition(career: StadiumCareer) {
    GamePanel(Modifier.fillMaxWidth()) {
        BookLine("Stamina", "${career.stamina} of ${Stadium.STAMINA}")
        PixelBar(career.stamina / Stadium.STAMINA.toFloat(), label = "Stamina ${career.stamina}")
        BookLine("Mood", Stadium.moods[career.mood])
    }
}

@Composable
private fun Tactics(open: List<StadiumTactic>, picked: StadiumTactic, pick: (StadiumTactic) -> Unit) {
    open.forEach { one ->
        KeyFrame(one == picked, Modifier.fillMaxWidth().quietClickable { pick(one) }.semantics(mergeDescendants = true) { selected = one == picked }) {
            Column {
                Text(one.label, style = MaterialTheme.typography.titleSmall, color = Pixel.Ink)
                Text(one.does, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            }
        }
    }
}

@Composable
private fun Training(career: StadiumCareer, train: (StadiumSkill) -> Unit) {
    val spots = Stadium.spots(career)
    val fail = Stadium.failPercent(career)
    Column {
        StadiumSkill.entries.forEach { skill ->
            val detail = "Train +${Stadium.gain(career, skill)}" + if (fail > 0) ", fails $fail%" else ""
            FactRow("${skill.label} ${career.stat(skill)}", detail, trail = {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    spots.getValue(skill).forEach {
                        val close = if (Stadium.close(career, it)) ", close" else ""
                        Portrait(formOf(it.species), false, speciesName(it.species) + close, size = Sizes.SpriteS)
                    }
                }
            }) { train(skill) }
        }
    }
}

@Composable
private fun Knacks(career: StadiumCareer) {
    if (career.knacks.isEmpty()) return
    GamePanel(Modifier.fillMaxWidth()) {
        Text("Learned", style = MaterialTheme.typography.titleSmall, color = Pixel.Ink)
        Text(career.knacks.joinToString { it.label }, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
private fun EventPanel(career: StadiumCareer, choose: (Boolean) -> Unit) {
    val event = career.event ?: return
    GamePanel(Modifier.fillMaxWidth(), edge = Pixel.Gold) {
        Text(event.title, style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
        Text(event.text, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
    }
    PixelButton(event.first.label, { choose(false) }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, maxLines = 2)
    PixelButton(event.second.label, { choose(true) }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, maxLines = 2)
}

@Composable
private fun Season(career: StadiumCareer, graduate: () -> Unit) {
    GamePanel(Modifier.fillMaxWidth(), edge = Pixel.Gold) {
        Text("Grade ${Stadium.grade(career).name}", style = MaterialTheme.typography.titleLarge, color = Pixel.Ink)
        BookLine("Badges", "${career.badges}")
        BookLine("Champion Cup", if (career.champion) "Won" else "Not won")
        StadiumSkill.entries.forEach { BookLine(it.label, "${career.stat(it)}") }
        BookLine("Score", "${Stadium.score(career)}", total = true)
    }
    PixelButton("Graduate", graduate, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
}

@Composable
private fun BattleStage(model: AppModel, career: StadiumCareer, act: (Sfx, (StadiumState) -> StadiumState) -> Unit) {
    val battle = career.battle ?: return
    val fight = remember(career) { Stadium.fight(career) } ?: return
    val done = battle.shown >= fight.rounds.size
    val foreground = rememberInForeground()
    LaunchedEffect(foreground, battle.shown, done) {
        if (foreground && !done) {
            delay(ROUND_MILLIS)
            act(Sfx.CURSOR, Stadium::step)
        }
    }
    val round = fight.rounds.getOrNull(battle.shown - 1)
    val foe = fight.team[round?.foe ?: 0]
    val times = if (round?.dynamaxed == true) 2 else 1
    Scene(
        "galar/field",
        listOf(
            SceneSpot(formOf(career.species), false, speciesName(career.species), 130, 250, times),
            SceneSpot(formOf(foe), false, speciesName(foe), 350, 180),
        ),
        model.stillMotion(),
    )
    GamePanel(Modifier.fillMaxWidth()) {
        val full = fight.rounds.first()
        BookLine(speciesName(foe), if (round == null) "Ready" else "${round.foeHp} of ${round.foeMax}")
        PixelBar(if (round == null) 1f else round.foeHp / round.foeMax.toFloat(), color = Pixel.Danger, label = "${speciesName(foe)} health")
        BookLine(speciesName(career.species), "${round?.hp ?: full.hpMax} of ${round?.hpMax ?: full.hpMax}")
        PixelBar(if (round == null) 1f else round.hp / round.hpMax.toFloat(), label = "${speciesName(career.species)} health")
    }
    round?.let { Text(it.words, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink) }
    if (done) {
        Text(if (fight.won) "Won" else "Lost", style = MaterialTheme.typography.titleLarge, color = if (fight.won) Pixel.Green else Pixel.Danger)
        PixelButton("Continue", { act(if (fight.won) Sfx.ITEM_GET else Sfx.SELECT, Stadium::finish) }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
    } else {
        val used = battle.dynamaxAt != null
        PixelButton(if (used) "Dynamax used" else "Dynamax now", { act(Sfx.CONFIRM, Stadium::dynamax) }, Modifier.fillMaxWidth(), color = Pixel.Danger, enabled = !used, main = true)
    }
}
