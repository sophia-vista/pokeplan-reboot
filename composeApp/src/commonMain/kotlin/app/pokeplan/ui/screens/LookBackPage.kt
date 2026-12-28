package app.pokeplan.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.pokeplan.app.plan.LookBackWeek
import app.pokeplan.app.plan.lookBackWeek
import app.pokeplan.app.plan.weeksToLookBack
import app.pokeplan.care.CareTrends
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.kit.plural
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.care.MoodLegend
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val JOINED_SHOWN = 6
private const val MOST_DAYS = 31
private val dayLabels = listOf(1, 5, 10, 15, 20, 25, 30)

@Composable
internal fun LookBackPage(model: AppModel, openProgress: () -> Unit, openTrends: () -> Unit, startYear: Boolean = false) {
    var year by rememberSaveable { mutableStateOf(startYear) }
    val moods = model.uses(Module.CARE)
    if (moods) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        TabButton("Week", !year, { year = false }, Modifier.weight(1f), role = Role.RadioButton)
        TabButton("Year", year, { year = true }, Modifier.weight(1f), role = Role.RadioButton)
    }
    if (year && moods) {
        LaunchedEffect(Unit) { model.openModule(Module.CARE) }
        ModuleGate(model, Module.CARE, inPage = true) { YearOfMoods(model, openTrends) }
    } else WeekLook(model, openProgress)
}

@Composable
private fun Stepper(label: String, unit: String, earlier: (() -> Unit)?, later: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PixelIconButton("chevron-left", "Earlier $unit", { earlier?.invoke() }, Pixel.InkSoft, enabled = earlier != null)
        Text(label, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        PixelIconButton("chevron-right", "Later $unit", { later?.invoke() }, Pixel.InkSoft, enabled = later != null)
    }
}

@Composable
private fun WeekLook(model: AppModel, openProgress: () -> Unit) {
    val store = model.store
    var back by rememberSaveable { mutableStateOf(0) }
    val most = remember(model.data.tasks, model.data.focusHistory, model.data.player.pokemon, store.today) { store.weeksToLookBack() }
    val look = remember(model.data, back, store.today) { store.lookBackWeek(back) }
    val days = look.plan.days
    val dates = AppFormats.dayMonth(days.first()) + " to " + AppFormats.dayMonth(days.last())
    Stepper(if (back == 0) "This week" else dates, "week", if (back < most) ({ back++ }) else null, if (back > 0) ({ back-- }) else null)
    val finished = look.plan.finished
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        PixelTitle(if (finished.isEmpty()) "No tasks finished" else plural(finished.size, "task") + " finished")
        if (finished.isNotEmpty()) DayBars(days, look.plan.perDay)
    }
    Column {
        listOf("Focused" to focusWords(look.plan.focusMinutes), "Events" to "${look.events}").forEach { (label, value) ->
            Rule()
            Box(Modifier.padding(vertical = Spacing.M)) { LabelValueRow(label, value) }
        }
        Rule()
    }
    if (look.joined.isNotEmpty()) Joined(look.joined)
    if (finished.isNotEmpty()) FinishedTasks(look)
    Column { Rule(); MeLine("Plan progress", "", onClick = openProgress) }
}

internal fun focusWords(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

@Composable
private fun DayBars(days: List<LocalDate>, counts: List<Int>) {
    val top = counts.max()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
        days.zip(counts).forEach { (day, n) ->
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = "${AppFormats.weekday(day)}: $n" },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
            ) {
                if (n > 0) Text("$n", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                Box(Modifier.fillMaxWidth().height(if (n == 0) Sizes.Line else Sizes.SpriteS * n / top).background(if (n == 0) Pixel.Border else Pixel.Tone, PixelShape))
                Text(AppFormats.weekdayShort(day), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun Joined(joined: List<OwnedPokemon>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { PixelTitle("Joined you") }
            Text("${joined.size} Pokémon", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        Row(Modifier.fillMaxWidth()) {
            joined.take(JOINED_SHOWN).forEach { p ->
                Box(Modifier.weight(1f).wrapContentWidth(unbounded = true), contentAlignment = Alignment.Center) { Sprite(p.shownForm.id, p.isShiny, p.nickname, size = Sizes.SpriteS, cosmetic = CosmeticForms.artKey(p)) }
            }
            repeat(JOINED_SHOWN - joined.size) { Box(Modifier.weight(1f)) }
        }
        if (joined.size > JOINED_SHOWN) Text("And ${joined.size - JOINED_SHOWN} more", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
private fun FinishedTasks(look: LookBackWeek) {
    Accordion("Finished tasks", summary = "${look.plan.finished.size}") {
        Column {
            look.plan.finished.forEachIndexed { i, (day, task) ->
                if (i > 0) Rule()
                RecordRow(task.title, AppFormats.weekday(day))
            }
        }
    }
}

@Composable
private fun YearOfMoods(model: AppModel, openTrends: () -> Unit) {
    val today = model.store.today
    val data = model.careData
    var year by rememberSaveable { mutableStateOf(today.year) }
    val first = remember(data.diary) { CareTrends.firstMoodYear(data) ?: today.year }
    val moods = remember(data.diary, year) { CareTrends.yearMoods(data, year) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        Stepper("$year", "year", if (year > first) ({ year-- }) else null, if (year < today.year) ({ year++ }) else null)
        if (moods.isEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text("No moods saved in $year", style = MaterialTheme.typography.bodyLarge)
            Text("Add one with the Mood widget.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        } else {
            MoodYear(year, moods, today)
            MoodLegend()
            Text(plural(moods.size, "day") + " with a mood", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        Column { Rule(); MeLine("Care trends", "", onClick = openTrends) }
    }
}

private fun lastDay(year: Int, month: Int): Int = LocalDate(year, month, 1).plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1)).dayOfMonth

@Composable
private fun MoodYear(year: Int, moods: Map<LocalDate, Int>, today: LocalDate) {
    val blank = Pixel.Shade
    val colours = Pixel.MoodScale
    val step = Spacing.L
    val said = (1..12).mapNotNull { m -> moods.keys.count { it.monthNumber == m }.takeIf { it > 0 }?.let { "${AppFormats.month(LocalDate(year, m, 1))}, ${plural(it, "day")}" } }.joinToString(". ")
    Column(Modifier.clearAndSetSemantics { contentDescription = "Days with a mood in $year. $said" }, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Row {
            Box(Modifier.width(Sizes.Icon))
            (1..12).forEach { m -> Text(AppFormats.month(LocalDate(year, m, 1)).take(1), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, textAlign = TextAlign.Center) }
        }
        Row {
            Box(Modifier.width(Sizes.Icon).height(step * MOST_DAYS)) {
                dayLabels.forEach { d -> Text("$d", Modifier.offset(y = step * (d - 1)), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, maxLines = 1, softWrap = false) }
            }
            Canvas(Modifier.weight(1f).height(step * MOST_DAYS)) {
                val gap = Sizes.Line.toPx()
                val across = size.width / 12
                val down = size.height / MOST_DAYS
                for (m in 1..12) for (d in 1..lastDay(year, m)) {
                    val day = LocalDate(year, m, d)
                    if (day > today) continue
                    drawRect(moods[day]?.let { colours[it - 1] } ?: blank, Offset((m - 1) * across, (d - 1) * down), Size(across - gap, down - gap))
                }
            }
        }
    }
}
