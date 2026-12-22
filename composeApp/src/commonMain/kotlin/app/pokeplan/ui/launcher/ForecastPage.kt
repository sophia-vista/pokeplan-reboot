package app.pokeplan.ui.launcher

import app.pokeplan.ui.titleCased
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.AppFormats
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PmdText
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** The town under today's sky with the temperature over it, then the days as plain lines. */
@Composable
internal fun ForecastPage(forecast: Forecast?, prefs: LauncherPrefs, pixel: Int, calm: Boolean, onPlace: () -> Unit, onClose: () -> Unit) {
    val density = LocalDensity.current.density
    val pad = pmdRowPad(pixel, density)
    val band = Pixel.Night.copy(alpha = 0.72f)
    val weather = forecast?.let { WeatherCodes.town(it.code) } ?: Weather.CLEAR
    Box(Modifier.fillMaxSize().background(Pixel.Night)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(SKY_HEIGHT)) {
                TownBackdrop(prefs.scene, Modifier.fillMaxSize())
                WeatherLayer(weather, pixel, TownScenes.isDungeon(prefs.scene), calm, Modifier.fillMaxSize())
                Box(Modifier.align(Alignment.TopStart).fillMaxWidth().background(band).statusBarsPadding().padding(horizontal = Spacing.Page - pad)) {
                    PmdMenuLine("Back", pixel, onClick = onClose)
                }
                if (forecast != null) Column(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth().background(band).padding(horizontal = Spacing.Page, vertical = Spacing.L),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    PmdText(degrees(forecast.temperature, prefs.fahrenheit), pixel * 2)
                    PmdText("${WeatherCodes.label(forecast.code)}, ${forecast.place}", pixel)
                }
            }
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = Spacing.Page - pad, end = Spacing.Page - pad, top = Spacing.L, bottom = Spacing.XXL)) {
                if (forecast == null) {
                    PmdText(if (prefs.place == null) "No place chosen yet" else "No forecast yet: check the connection", pixel, Modifier.padding(horizontal = pad, vertical = Spacing.M), alpha = 0.8f)
                } else {
                    forecast.days.forEachIndexed { i, day ->
                        Row(Modifier.fillMaxWidth().height(Spacing.Target + Spacing.S).padding(horizontal = pad), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                            PmdText(dayLabel(day.date, i), pixel, Modifier.weight(0.8f))
                            PmdText(WeatherCodes.label(day.code), pixel, Modifier.weight(1.4f), alpha = 0.85f)
                            PmdText("${degreesShort(day.max, prefs.fahrenheit)} ${degreesShort(day.min, prefs.fahrenheit)}", pixel, Modifier.weight(0.8f), alpha = 0.75f)
                        }
                        PmdRule(pixel, Modifier.padding(horizontal = pad))
                    }
                    PmdText("Updated ${updatedAt(forecast.fetchedAt)}", pixel, Modifier.padding(horizontal = pad, vertical = Spacing.L), alpha = 0.6f)
                }
                PmdMenuLine(prefs.place?.let { "Place: ${it.name}" } ?: "Choose a place", pixel, onClick = onPlace)
            }
        }
    }
}

private val SKY_HEIGHT = 320.dp

private fun updatedAt(millis: Long): String =
    AppFormats.time(Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault()).time)

private fun dayLabel(date: String, index: Int): String =
    if (index == 0) "Today" else runCatching { (LocalDate.parse(date).dayOfWeek).titleCased.take(3) }.getOrDefault(date)

@Composable
internal fun PlacePage(prefs: LauncherPrefs, onPrefs: (LauncherPrefs) -> Unit, host: LauncherHost, pixel: Int, onClose: () -> Unit) {
    val density = LocalDensity.current.density
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<GeoPlace>?>(null) }
    var searching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun search() {
        if (query.isBlank() || searching) return
        searching = true
        scope.launch { results = host.searchPlaces(query.trim()); searching = false }
    }
    Box(Modifier.fillMaxSize().background(Pixel.Night).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = Spacing.Page, end = Spacing.Page, top = Spacing.XL, bottom = Spacing.XXL), verticalArrangement = Arrangement.spacedBy(Spacing.XL)) {
            PmdBox(pixel, Modifier.fillMaxWidth()) {
                Column {
                    PmdMenuLine("Back", pixel, onClick = onClose)
                    PmdRule(pixel)
                    PmdTitle(prefs.place?.let { "Place: ${it.name}" } ?: "Choose a place", pixel)
                }
            }
            PmdBox(pixel, Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PmdField(query, { query = it }, "Town or city")
                    PmdMenuLine(if (searching) "Searching" else "Search", pixel, dim = query.isBlank() || searching) { search() }
                }
            }
            results?.let { found ->
                PmdBox(pixel, Modifier.fillMaxWidth()) {
                    Column {
                        if (found.isEmpty()) PmdText("No place found: check the spelling and the connection", pixel, Modifier.padding(horizontal = pmdRowPad(pixel, density), vertical = Spacing.M), alpha = 0.8f)
                        found.forEach { place -> PmdMenuLine(place.name, pixel) { onPrefs(prefs.withPlace(place)); onClose() } }
                    }
                }
            }
            if (prefs.place != null) PmdBox(pixel, Modifier.fillMaxWidth()) { PmdMenuLine("Forget the place", pixel, dim = true) { onPrefs(prefs.withPlace(null)); onClose() } }
        }
    }
}

@Composable
internal fun PmdField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(Spacing.Target).background(Color.White.copy(alpha = 0.14f), PixelShape).padding(horizontal = Spacing.L), contentAlignment = Alignment.CenterStart) {
        if (value.isEmpty()) Text(hint, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.7f))
        BasicTextField(
            value, onChange, singleLine = true, modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White), cursorBrush = SolidColor(Color.White),
        )
    }
}
