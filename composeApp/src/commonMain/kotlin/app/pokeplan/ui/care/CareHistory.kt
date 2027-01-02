package app.pokeplan.ui.care

import app.pokeplan.ui.theme.LocalPageActive
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.dayMonth
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

@Composable
internal fun RoutineHistoryPage(model: AppModel, page: CarePage.History) {
    val routine = model.careData.routines.firstOrNull { it.id == page.id }
    if (routine == null) {
        val active = LocalPageActive.current
        LaunchedEffect(Unit) { if (active) model.carePage = page.from }
        return
    }
    val today = model.care.today
    val thisMonth = LocalDate(today.year, today.monthNumber, 1)
    var first by remember(page.id) { mutableStateOf(thisMonth) }
    val start = first
    val days = generateSequence(start) { it.plus(DatePeriod(days = 1)) }.takeWhile { it.monthNumber == start.monthNumber }.toList()
    val done = days.count { it in routine.completions }
    CareScroll {
        Text(routine.title, style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PixelIconButton("chevron-left", "Earlier month", { first = start.minus(DatePeriod(months = 1)) }, Pixel.InkSoft)
            Text(
                AppFormats.monthYear(start),
                Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
            )
            PixelIconButton("chevron-right", "Later month", { first = start.plus(DatePeriod(months = 1)) }, Pixel.InkSoft, enabled = start < thisMonth)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                app.pokeplan.ui.AppFormats.display.week().map { dayNames[it.ordinal] }.forEach { Text(it.take(2), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, textAlign = TextAlign.Center) }
            }
            val cells: List<LocalDate?> = List(app.pokeplan.ui.AppFormats.display.leadingBlanks(start)) { null } + days
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    for (i in 0 until 7) {
                        val day = week.getOrNull(i)
                        if (day == null) Box(Modifier.weight(1f)) else {
                            val did = day in routine.completions
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).clip(PixelShape)
                                    .let { if (did) it.background(ModuleAccent.CARE.accent) else it.border(Sizes.Hairline, Pixel.Border, PixelShape) }
                                    .clearAndSetSemantics { contentDescription = day.dayMonth() + if (did) ", done" else "" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${day.dayOfMonth}", style = MaterialTheme.typography.labelMedium, color = if (did) Color.White else Pixel.InkSoft)
                            }
                        }
                    }
                }
            }
        }
        if (done > 0) Text("Done on $done ${if (done == 1) "day" else "days"} this month.".let { if (start == thisMonth) it else it.replace("this month", "that month") }, style = MaterialTheme.typography.bodyMedium)
    }
}
