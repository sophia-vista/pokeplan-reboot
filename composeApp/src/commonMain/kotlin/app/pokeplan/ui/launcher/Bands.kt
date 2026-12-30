package app.pokeplan.ui.launcher

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.LocalUiSound
import app.pokeplan.ui.Place
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.LocalPmdOnLight
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelDisc
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.StairShape
import app.pokeplan.ui.theme.pixelRound
import app.pokeplan.ui.theme.PmdText
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.focusRing
import app.pokeplan.ui.titleCased

internal fun bandColor(shade: BandShade): Color = when (shade) {
    BandShade.DARK -> Pixel.Paper.copy(alpha = 0.94f)
    BandShade.LIGHT -> Pixel.Paper.copy(alpha = 0.86f)
    BandShade.NONE -> Color.Transparent
}

@Composable
private fun SurfaceInk(shade: BandShade, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalPmdOnLight provides (!Pixel.dark && shade != BandShade.NONE), content = content)

private val homePanelShape = StairShape(pixelRound(12))
private val dockIconShape = StairShape(pixelRound(6))
private val pageDotShape = StairShape(pixelRound(2))
internal val launcherPanelWidth = 480.dp
internal val launcherClockWidth = 280.dp

internal fun Modifier.launcherSurface(shade: BandShade): Modifier =
    if (shade == BandShade.NONE) this
    else clip(homePanelShape).background(bandColor(shade)).border(Spacing.Tight, Pixel.Border, homePanelShape)

@Composable
internal fun ClockBand(env: WidgetEnv, modifier: Modifier = Modifier) {
    val edit by rememberUpdatedState(env.onEdit)
    Box(
        modifier.fillMaxWidth().homeInsets(underClock = true, overApps = true).statusBarsPadding().padding(horizontal = Spacing.Page, vertical = Spacing.S),
        contentAlignment = Alignment.Center,
    ) {
        LauncherClock(env.model, env.prefs, env.pixel, seconds = env.prefs.showSeconds && !env.saver,
            modifier = Modifier.widthIn(max = launcherClockWidth).fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures(onLongPress = { edit() }) },
        )
    }
}

@Composable
internal fun LauncherClock(model: AppModel, prefs: LauncherPrefs, pixel: Int, seconds: Boolean, modifier: Modifier = Modifier) {
    val stamp by remember(model, seconds) { androidx.compose.runtime.derivedStateOf { if (seconds) model.now else model.now / 60_000L } }
    val now = remember(stamp, model) { model.store.now }
    val date = "${now.date.dayOfWeek.titleCased} ${AppFormats.dayMonth(now.date)}"
    val time = AppFormats.time(now.hour, now.minute, if (seconds) now.second else null)
    val next = if (model.data.onboarded) nextUp(model) else null
    SurfaceInk(prefs.shade) {
        Column(
            modifier.launcherSurface(prefs.shade).padding(horizontal = Spacing.Page, vertical = Spacing.M),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            PmdText(date, pixel, alpha = 0.78f)
            when (prefs.clockStyle) {
                ClockStyle.LARGE -> PmdText(time, if (time.length <= 8) pixel * 3 else pixel * 2)
                ClockStyle.SMALL -> PmdText(time, pixel)
                ClockStyle.DATE_ONLY -> Unit
            }
            if (next != null && prefs.clockStyle != ClockStyle.DATE_ONLY) {
                PmdText(if (next.time == "Task") next.title else "${next.time} ${next.title}", pixel, alpha = 0.8f)
            }
        }
    }
}

private class DockItem(val label: String, val item: String?, val key: String?, val open: () -> Unit)

private val dockApps = listOf("Phone" to "xtransceiver--red", "Messages" to "oaks-letter", "Camera" to "zoom-lens")

private const val DOCK_LIFE_ICON = "poke-ball"

private fun dockTint(icon: String?): Color = when (icon) {
    "xtransceiver--red" -> Pixel.Green
    "oaks-letter" -> Pixel.Blue
    "zoom-lens" -> Pixel.Violet
    DOCK_LIFE_ICON -> Pixel.Red
    else -> Pixel.InkSoft
}

@Composable
internal fun AppBand(env: WidgetEnv, selectedPage: Int, modifier: Modifier = Modifier) {
    val roles = remember(env.apps) { env.host.dockApps() }
    fun app(at: Int, label: String, item: String): DockItem {
        val key = roles.getOrNull(at)?.let { pkg -> env.apps.firstOrNull { it.key.startsWith("$pkg/") }?.key }
        return DockItem(label, key?.let { env.prefs.icons[it] } ?: item, key) { if (key != null) env.host.open(key) else env.onAllApps() }
    }
    val items = dockApps.mapIndexed { index, (label, icon) -> app(index, label, icon) } + listOf(
        DockItem("PokéLife", DOCK_LIFE_ICON, null) { env.host.openApp(if (env.model.data.focus != null) Place.FOCUS else Place.HOME) },
        DockItem("All apps", null, null, env.onAllApps),
    )
    Column(
        modifier.fillMaxWidth().homeInsets(underClock = true, overApps = true).navigationBarsPadding().padding(horizontal = Spacing.Page).padding(bottom = Spacing.S),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        LauncherPageTrack(env.prefs.pageOrder, selectedPage, env.prefs.shade, env.goToPage)
        Row(
            Modifier.widthIn(max = launcherPanelWidth).fillMaxWidth().launcherSurface(env.prefs.shade).padding(Spacing.S),
            horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Top,
        ) {
            SurfaceInk(env.prefs.shade) {
                items.forEach { item -> DockKey(item, env, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun LauncherPageTrack(pages: List<WidgetPage>, selectedPage: Int, shade: BandShade, onPick: (Int) -> Unit) {
    val ui = LocalUiSound.current
    val ink = if (shade == BandShade.NONE) Color.White else Pixel.Ink
    Box(contentAlignment = Alignment.Center) {
        if (shade != BandShade.NONE) {
            Box(Modifier.matchParentSize().padding(vertical = Spacing.M).background(bandColor(shade), dockIconShape))
        }
        Row(horizontalArrangement = Arrangement.Center) {
            pages.forEachIndexed { index, page ->
                val selected = selectedPage == index
                Box(
                    Modifier.size(Spacing.Target).focusRing(dockIconShape, ink)
                        .selectable(selected, role = Role.Tab) { ui(Sfx.CURSOR); onPick(index) }
                        .semantics { contentDescription = page.label },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(if (selected) Spacing.M else Spacing.S).background(ink.copy(alpha = if (selected) 1f else 0.35f), pageDotShape))
                }
            }
        }
    }
}

@Composable
internal fun DockPreview(prefs: LauncherPrefs, pixel: Int, modifier: Modifier = Modifier) {
    val items = dockApps + listOf("PokéLife" to DOCK_LIFE_ICON, "All apps" to null)
    Row(
        modifier.launcherSurface(prefs.shade).padding(Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Top,
    ) {
        SurfaceInk(prefs.shade) {
            items.forEach { (label, icon) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    DockIcon(icon, prefs.bigIcons)
                    if (prefs.appNames) PmdText(label, pixel, maxLines = 2, center = true)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockKey(item: DockItem, env: WidgetEnv, modifier: Modifier) {
    val ui = LocalUiSound.current
    val missing = item.key == null && item.label != "PokéLife" && item.item != null
    Column(
        modifier.defaultMinSize(minHeight = Spacing.Target).focusRing(dockIconShape, Pixel.Blue).combinedClickable(
            role = Role.Button,
            onLongClick = if (item.item == null) null else ({
                ui(Sfx.LONG_PRESS)
                env.apps.firstOrNull { it.key == item.key }?.let(env.onHold) ?: env.onEdit()
            }),
            onClick = { ui(Sfx.CONFIRM); item.open() },
        ).semantics(mergeDescendants = true) { contentDescription = if (missing) "${item.label}, not found, opens all apps" else item.label },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS, Alignment.CenterVertically),
    ) {
        DockIcon(item.item, env.prefs.bigIcons, dim = missing)
        if (env.prefs.appNames) PmdText(item.label, env.pixel, maxLines = 2, center = true)
    }
}

@Composable
private fun DockIcon(icon: String?, big: Boolean, dim: Boolean = false) {
    val size = if (big) Spacing.Target + Spacing.XS else Spacing.Target - Spacing.XS
    val face = lerp(Pixel.Panel, dockTint(icon), if (Pixel.dark) 0.34f else 0.16f)
    Box(
        Modifier.size(size).alpha(if (dim) 0.72f else 1f)
            .background(face, if (icon == null) PixelDisc else dockIconShape),
        contentAlignment = Alignment.Center,
    ) {
        if (icon == null) Glyph("search", Pixel.Ink, size = Sizes.IconS)
        else ItemIcon(icon, size = size - Spacing.M, description = null)
    }
}
