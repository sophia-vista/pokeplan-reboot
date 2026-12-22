package app.pokeplan.ui.launcher

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.LocalUiSound
import app.pokeplan.ui.Place
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.PmdText
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.focusRing
import app.pokeplan.ui.titleCased

internal fun bandColor(shade: BandShade): Color = Pixel.Night.copy(alpha = shade.alpha)

/** The clock, the date and the next thing, in a plain dark band at the top of the home page. */
@Composable
internal fun ClockBand(env: WidgetEnv, modifier: Modifier = Modifier) {
    val model = env.model
    val style = env.prefs.clockStyle
    val seconds = env.prefs.showSeconds && !env.saver
    val stamp by remember(seconds) { androidx.compose.runtime.derivedStateOf { if (seconds) model.now else model.now / 60_000L } }
    stamp
    val now = model.store.now
    val date = "${now.date.dayOfWeek.titleCased} ${AppFormats.dayMonth(now.date)}"
    val time = AppFormats.time(now.hour, now.minute, if (seconds) now.second else null)
    val next = if (model.data.onboarded) nextUp(model) else null
    Box(
        modifier.fillMaxWidth().background(bandColor(env.prefs.shade)).statusBarsPadding()
            .pointerInput(Unit) { detectTapGestures(onLongPress = { env.onEdit() }) }.padding(horizontal = Spacing.Page, vertical = Spacing.L),
    ) {
        if (style == ClockStyle.DATE_ONLY) PmdText(date, env.pixel) else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.L)) {
            PmdText(time, if (style == ClockStyle.LARGE) env.pixel * 2 else env.pixel)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Box(Modifier.align(Alignment.End)) { PmdText(date, env.pixel) }
                if (next != null) Box(Modifier.align(Alignment.End)) { PmdText(if (next.time == "Task") next.title else "${next.time} ${next.title}", env.pixel, alpha = 0.75f) }
            }
        }
    }
}

private class DockItem(val label: String, val item: String, val key: String?, val open: () -> Unit)

/** Four apps in a plain dark band at the bottom: the phone's own dialer, messages and camera, and PokéLife. */
@Composable
internal fun AppBand(env: WidgetEnv, modifier: Modifier = Modifier) {
    val roles = remember(env.apps) { env.host.dockApps() }
    fun app(at: Int, label: String, item: String): DockItem {
        val key = roles.getOrNull(at)?.let { pkg -> env.apps.firstOrNull { it.key.startsWith("$pkg/") }?.key }
        return DockItem(label, key?.let { env.prefs.icons[it] } ?: item, key) { if (key != null) env.host.open(key) else env.onAllApps() }
    }
    val items = listOf(
        app(0, "Phone", "xtransceiver--red"), app(1, "Messages", "oaks-letter"), app(2, "Camera", "zoom-lens"),
        DockItem("PokéLife", "poke-ball", null) { env.host.openApp(if (env.model.data.focus != null) Place.FOCUS else Place.HOME) },
    )
    Row(modifier.fillMaxWidth().background(bandColor(env.prefs.shade)).navigationBarsPadding().padding(horizontal = Spacing.L, vertical = Spacing.M)) {
        items.forEach { item -> DockKey(item, env, Modifier.weight(1f)) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockKey(item: DockItem, env: WidgetEnv, modifier: Modifier) {
    val ui = LocalUiSound.current
    val size = if (env.prefs.bigIcons) 56.dp else 48.dp
    val missing = item.key == null && item.label != "PokéLife"
    Column(
        modifier.focusRing(PixelShape, Color.White).combinedClickable(
            role = Role.Button,
            onLongClick = { ui(Sfx.LONG_PRESS); env.apps.firstOrNull { it.key == item.key }?.let { env.onHold(it) } ?: env.onEdit() },
            onClick = { ui(Sfx.CONFIRM); item.open() },
        ).semantics(mergeDescendants = true) { contentDescription = if (missing) "${item.label}, not found, opens all apps" else item.label },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Box(Modifier.size(size).alpha(if (missing) 0.5f else 1f).background(Color.White, PixelShape), contentAlignment = Alignment.Center) {
            ItemIcon(item.item, size = size - 12.dp, description = null)
        }
        if (env.prefs.appNames) PmdText(item.label, env.pixel)
    }
}
